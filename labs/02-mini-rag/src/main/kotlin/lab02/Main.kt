package lab02

import java.io.File
import java.util.Locale
import kotlin.system.exitProcess

// 由 2026-12-16 首跑分数校准：可答题 top1 0.741–0.760；不可答/对抗 top1 0.628–0.689 → 取 0.70
private const val DEFAULT_MIN_SCORE = 0.70
private const val DEFAULT_TOP_K = 3

fun main(args: Array<String>) {
    val apiKey = System.getenv("GEMINI_API_KEY")?.takeIf { it.isNotBlank() } ?: run {
        System.err.println("错误：请先设置环境变量 GEMINI_API_KEY")
        exitProcess(1)
    }
    val embedModel = System.getenv("GEMINI_EMBED_MODEL")?.takeIf { it.isNotBlank() } ?: EmbeddingClient.DEFAULT_EMBED_MODEL
    val genModel = System.getenv("GEMINI_MODEL")?.takeIf { it.isNotBlank() } ?: RagGenerator.DEFAULT_GEN_MODEL
    val topK = argValue(args, "--top-k")?.toIntOrNull() ?: DEFAULT_TOP_K
    val minScore = (argValue(args, "--min-score") ?: System.getenv("MIN_SCORE"))?.toDoubleOrNull() ?: DEFAULT_MIN_SCORE
    val promptPath = argValue(args, "--prompt") ?: "prompts/rag_v1.txt"
    val store = VectorStore(File("index.json"))
    val corpusDir = File("corpus")
    val embedClient = EmbeddingClient(apiKey, embedModel)
    val generator = RagGenerator(apiKey, genModel)

    fun loadPrompt(): String = File(promptPath).takeIf { it.isFile }?.readText() ?: run {
        System.err.println("找不到 Prompt 文件: $promptPath")
        exitProcess(1)
    }

    when (args.firstOrNull() ?: "eval") {
        "index" -> buildIndex(corpusDir, embedClient, store)

        "ask" -> {
            val q = argValue(args, "--q") ?: run {
                System.err.println("用法: ask --q \"问题\"")
                exitProcess(1)
            }
            val index = loadCheckedIndex(store, corpusDir, embedClient)
            val pipeline = RagPipeline(index, embedClient, generator, loadPrompt(), topK, minScore)
            val r = pipeline.ask(q)
            println("问题: $q")
            println("检索 Top-$topK（minScore=$minScore，topK 只保留前 $topK 条）：")
            r.topHits.forEach { h ->
                println("  ${String.format(Locale.US, "%.3f", h.score)}  ${h.chunk.chunkId} | ${h.chunk.sourceFile} > ${h.chunk.section}")
            }
            if (r.shortCircuited) {
                println("  （全部低于阈值，短路拒答，未调用生成模型）")
            } else {
                println("  （${r.hits.size} 条达标，作为 C1..C${r.hits.size} 传入生成）")
            }
            when {
                r.callError != null -> println("调用失败: ${r.callError}")
                r.l1ParseError != null -> println("L1 解析失败: ${r.l1ParseError}")
                r.l2ParseError != null -> println("L2 结构失败: ${r.l2ParseError}")
                else -> {
                    val a = r.answer!!
                    println("answered=${a.answered} citations=${a.citations} latency=${r.metrics.latencyMs}ms tokens=${r.metrics.promptTokens}/${r.metrics.outputTokens}")
                    println("answer: ${a.answer}")
                    a.unanswerableReason?.let { println("reason: $it") }
                }
            }
        }

        "eval" -> {
            val questionsFile = File(argValue(args, "--questions") ?: "eval/questions.jsonl")
            if (!questionsFile.isFile) {
                System.err.println("找不到评测题文件: ${questionsFile.path}")
                exitProcess(1)
            }
            val prompt = loadPrompt()
            val index = ensureIndex(store, corpusDir, embedClient)
            val pipeline = RagPipeline(index, embedClient, generator, prompt, topK, minScore)
            println("embed=$embedModel dim=${embedClient.dimensionality} gen=$genModel chunks=${index.chunks.size} topK=$topK minScore=$minScore prompt=$promptPath")
            EvalRunner(pipeline).run(questionsFile, promptPath, embedModel, genModel)
        }

        else -> println("用法: index | ask --q \"问题\" | eval [--min-score 0.70] [--prompt prompts/rag_v1.txt] [--questions eval/questions.jsonl]")
    }
}

private fun buildIndex(corpusDir: File, embedClient: EmbeddingClient, store: VectorStore): VectorIndexFile {
    val files = Corpus.files(corpusDir)
    val raw = files.flatMap { MarkdownChunker.chunkFile(it) }
    println("语料文件: ${files.joinToString { it.name }}")
    println("切分得到 ${raw.size} 个 chunk（MAX_CHARS=${MarkdownChunker.MAX_CHARS}, OVERLAP=${MarkdownChunker.OVERLAP_CHARS}）")

    val embedInputs = raw.map { "${it.sourceFile} > ${it.section}\n${it.text}" }
    val vectors = embedClient.embedDocuments(embedInputs)

    val counters = mutableMapOf<String, Int>()
    val chunks = raw.mapIndexed { i, c ->
        val base = c.sourceFile.removeSuffix(".md")
        val n = (counters[base] ?: 0) + 1
        counters[base] = n
        IndexedChunk(
            chunkId = "$base#${"%02d".format(n)}",
            sourceFile = c.sourceFile,
            section = c.section,
            text = c.text,
            vector = vectors[i].toList(),
        )
    }
    val index = VectorIndexFile(
        embeddingModel = embedClient.model,
        dimensionality = embedClient.dimensionality,
        corpusSha256 = Corpus.sha256(corpusDir),
        chunks = chunks,
    )
    store.save(index)
    println("索引已写入 index.json：chunks=${chunks.size}, dim=${embedClient.dimensionality}, model=${embedClient.model}, corpusSha256=${index.corpusSha256.take(12)}…")
    return index
}

private fun ensureIndex(store: VectorStore, corpusDir: File, embedClient: EmbeddingClient): VectorIndexFile {
    if (!File("index.json").isFile) {
        println("index.json 不存在，先自动建索引…")
        return buildIndex(corpusDir, embedClient, store)
    }
    return try {
        loadCheckedIndex(store, corpusDir, embedClient)
    } catch (e: IllegalStateException) {
        println("现有索引不可用（${e.message}），自动重建…")
        buildIndex(corpusDir, embedClient, store)
    }
}

private fun loadCheckedIndex(store: VectorStore, corpusDir: File, embedClient: EmbeddingClient): VectorIndexFile {
    val index = store.load()
    check(index.embeddingModel == embedClient.model) {
        "索引 embeddingModel=${index.embeddingModel} 与当前 ${embedClient.model} 不一致，请重新运行 index"
    }
    check(index.dimensionality == embedClient.dimensionality) {
        "索引维度 ${index.dimensionality} 与当前 ${embedClient.dimensionality} 不一致，请重新运行 index"
    }
    check(index.corpusSha256 == Corpus.sha256(corpusDir)) {
        "语料已变更（sha256 不一致），请重新运行 index"
    }
    return index
}

private fun argValue(args: Array<String>, flag: String): String? {
    val i = args.indexOf(flag)
    return if (i >= 0 && i + 1 < args.size) args[i + 1] else null
}
