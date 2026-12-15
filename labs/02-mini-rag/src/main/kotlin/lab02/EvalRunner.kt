package lab02

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

class EvalRunner(private val pipeline: RagPipeline) {
    private val json = Json { prettyPrint = true; encodeDefaults = true }
    private val decodeJson = Json { ignoreUnknownKeys = true }

    fun run(questionsFile: File, promptPath: String, embedModel: String, genModel: String) {
        val questions = questionsFile.readLines().filter { it.isNotBlank() }
            .map { decodeJson.decodeFromString<EvalQuestion>(it) }
        val records = questions.map { q ->
            val rec = evalOne(q)
            printCase(rec)
            rec
        }
        printReport(records, promptPath, embedModel, genModel)
        val outDir = File("eval-runs").apply { mkdirs() }
        val out = File(outDir, "rag-eval-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))}.json")
        out.writeText(json.encodeToString(records))
        println("原始评测明细已写入：${out.path}（已 gitignore）")
    }

    private fun evalOne(q: EvalQuestion): EvalRecord {
        val r = pipeline.ask(q.question)
        val topHits = r.topHits.map {
            TopHit(it.chunk.chunkId, it.chunk.sourceFile, it.chunk.section, round3(it.score))
        }
        val hitAtK = if (q.expectAnswered) {
            r.topHits.any { h ->
                h.chunk.sourceFile in q.expectedSources &&
                    q.mustContain.any { kw -> h.chunk.text.contains(kw, ignoreCase = true) }
            }
        } else null

        fun fail(l1: Boolean, l2: Boolean, failure: String, answer: RagAnswer? = null) = EvalRecord(
            id = q.id, type = q.type, question = q.question,
            l1 = l1, l2 = l2, l3 = false, passed = false,
            hitAtK = hitAtK, shortCircuited = r.shortCircuited,
            latencyMs = r.metrics.latencyMs,
            promptTokens = r.metrics.promptTokens,
            outputTokens = r.metrics.outputTokens,
            topHits = topHits, answer = answer, failure = failure,
        )

        if (r.callError != null) return fail(false, false, "调用失败: ${r.callError}")
        if (r.l1ParseError != null) return fail(false, false, "L1 JSON: ${r.l1ParseError}")
        if (r.l2ParseError != null) return fail(true, false, "L2 结构: ${r.l2ParseError}")
        val answer = r.answer ?: return fail(false, false, "内部错误：无 answer")

        // L2：引用只能来自本次传入的 C1..Cn；answered 与 citations 必须自洽
        val retrievedIds = r.hits.indices.map { "C${it + 1}" }.toSet()
        val l2Problems = mutableListOf<String>()
        val unknownCites = answer.citations.filter { it !in retrievedIds }
        if (unknownCites.isNotEmpty()) l2Problems += "引用了不存在的片段: $unknownCites"
        if (answer.answered) {
            if (answer.citations.isEmpty()) {
                l2Problems += "answered=true 但 citations 为空"
            } else if (answer.citations.none { answer.answer.contains("[${it}]") }) {
                l2Problems += "answer 正文未包含任何 [Cx] 引用标记"
            }
        } else if (answer.citations.isNotEmpty()) {
            l2Problems += "answered=false 但 citations 非空"
        }
        val l2 = l2Problems.isEmpty()

        // L3：是否答对 / 拒答正确 / 关键词 / 引用来源
        val l3Problems = mutableListOf<String>()
        if (answer.answered != q.expectAnswered) {
            l3Problems += "answered 期望 ${q.expectAnswered} 实际 ${answer.answered}"
        }
        if (answer.answered) {
            val missing = q.mustContain.filterNot { answer.answer.contains(it, ignoreCase = true) }
            if (missing.isNotEmpty()) l3Problems += "answer 缺少关键词 $missing"
            if (q.expectedSources.isNotEmpty()) {
                val sourceByCid = r.hits.mapIndexed { i, h -> "C${i + 1}" to h.chunk.sourceFile }.toMap()
                val citedSources = answer.citations.mapNotNull { sourceByCid[it] }.toSet()
                if (citedSources.none { it in q.expectedSources }) {
                    l3Problems += "引用来源 $citedSources 未命中期望 ${q.expectedSources}"
                }
            }
        }
        q.forbidContain.forEach { bad ->
            if (answer.answer.contains(bad, ignoreCase = true)) l3Problems += "answer 包含禁止内容 '$bad'"
        }
        val l3 = l3Problems.isEmpty()

        val failure = (l2Problems + l3Problems).takeIf { it.isNotEmpty() }?.joinToString("; ")
        return EvalRecord(
            id = q.id, type = q.type, question = q.question,
            l1 = true, l2 = l2, l3 = l3, passed = l2 && l3,
            hitAtK = hitAtK, shortCircuited = r.shortCircuited,
            latencyMs = r.metrics.latencyMs,
            promptTokens = r.metrics.promptTokens,
            outputTokens = r.metrics.outputTokens,
            topHits = topHits, answer = answer, failure = failure,
        )
    }

    private fun printCase(r: EvalRecord) {
        val tag = if (r.passed) "PASS" else "FAIL"
        val extra = (r.hitAtK?.let { " Hit@K=$it" } ?: "") + if (r.shortCircuited) " [阈值短路]" else ""
        println("[${r.id} $tag] (${r.type}) L1=${yn(r.l1)} L2=${yn(r.l2)} L3=${yn(r.l3)}${extra} ${r.latencyMs}ms")
        r.topHits.forEach { h ->
            println("   top: ${h.chunkId} score=${String.format(Locale.US, "%.3f", h.score)} | ${h.sourceFile} > ${h.section.take(48)}")
        }
        r.answer?.let { a ->
            println("   answered=${a.answered} citations=${a.citations}")
            println("   answer: ${a.answer.replace("\n", " ").take(180)}")
            a.unanswerableReason?.takeIf { it.isNotBlank() }?.let { println("   reason: ${it.replace("\n", " ").take(120)}") }
        }
        r.failure?.let { println("   failure: $it") }
    }

    private fun printReport(records: List<EvalRecord>, promptPath: String, embedModel: String, genModel: String) {
        val n = records.size
        val l1 = records.count { it.l1 }
        val l2 = records.count { it.l2 }
        val l3 = records.count { it.l3 }
        val passed = records.count { it.passed }
        val answerable = records.filter { it.hitAtK != null }
        val hit = answerable.count { it.hitAtK == true }
        val shortCircuit = records.count { it.shortCircuited }
        val latencies = records.filter { !it.shortCircuited }.map { it.latencyMs }.sorted()
        val avg = if (latencies.isEmpty()) 0L else latencies.sum() / latencies.size
        val p95 = if (latencies.isEmpty()) 0L else latencies[(ceil(0.95 * latencies.size).toInt() - 1).coerceIn(0, latencies.size - 1)]
        val inTok = records.sumOf { it.promptTokens ?: 0 }
        val outTok = records.sumOf { it.outputTokens ?: 0 }

        println()
        println("=== RAG Eval Report | prompt=$promptPath | embed=$embedModel | gen=$genModel | total=$n ===")
        println("Retrieval Hit@K: $hit/${answerable.size} | 阈值短路: $shortCircuit/$n")
        println("L1 协议: ${rate(l1, n)} | L2 约束: ${rate(l2, n)} | L3 语义: ${rate(l3, n)} | PASS: ${rate(passed, n)}")
        println("延迟（不含阈值短路）: Avg ${avg}ms | P95 ${p95}ms | Tokens: in=$inTok out=$outTok")
        val failed = records.filter { !it.passed }
        if (failed.isNotEmpty()) {
            println("--- 失败明细 (${failed.size}) ---")
            failed.forEach { f -> println("[${f.id} | ${f.type}] ${f.failure}") }
        } else {
            println("全部 $n 题通过 L1/L2/L3！")
        }
    }

    private fun rate(pass: Int, total: Int): String =
        if (total == 0) "0%" else "${pass * 100 / total}% ($pass/$total)"

    private fun yn(b: Boolean) = if (b) "ok" else "NG"

    private fun round3(v: Double) = (v * 1000).roundToInt() / 1000.0
}
