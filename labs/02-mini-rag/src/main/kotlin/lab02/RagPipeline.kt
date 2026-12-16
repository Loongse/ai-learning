package lab02

data class RagResult(
    val question: String,
    val hits: List<Hit>,
    val topHits: List<Hit>,
    val answer: RagAnswer? = null,
    val l1ParseError: String? = null,
    val l2ParseError: String? = null,
    val callError: String? = null,
    val shortCircuited: Boolean = false,
    val metrics: CallMetrics = CallMetrics(0),
    val rawJson: String? = null,
)

/**
 * 检索 → 阈值短路 → 拼装 <context> → 生成 → 解析。
 * 若没有任何片段达到 minScore，直接短路返回拒答结果，不调用生成模型。
 */
class RagPipeline(
    private val index: VectorIndexFile,
    private val embedClient: EmbeddingClient,
    private val generator: RagGenerator,
    private val promptTemplate: String,
    private val topK: Int = 3,
    private val minScore: Double = 0.0,
) {
    fun ask(question: String): RagResult {
        val qVec = try {
            embedClient.embedQuery(question)
        } catch (e: Exception) {
            return RagResult(
                question = question, hits = emptyList(), topHits = emptyList(),
                callError = "[EMBED] ${e.message ?: e.javaClass.simpleName}",
            )
        }
        val topHits = VectorStore.search(index.chunks, qVec, topK, minScore = -1.0)
        val hits = topHits.filter { it.score >= minScore }

        if (hits.isEmpty()) {
            val refusal = RagAnswer(
                answered = false,
                answer = "根据当前提供的文档无法回答该问题（未检索到足够相关的片段）。",
                citations = emptyList(),
                unanswerableReason = "no chunk above minScore=$minScore",
            )
            return RagResult(
                question = question,
                hits = emptyList(),
                topHits = topHits,
                answer = refusal,
                shortCircuited = true,
                metrics = CallMetrics(0),
            )
        }

        val context = hits.mapIndexed { i, h ->
            "[C${i + 1}] (来源: ${h.chunk.sourceFile} | 章节: ${h.chunk.section})\n${h.chunk.text}"
        }.joinToString("\n\n")
        val prompt = promptTemplate.replace("{{context}}", context).replace("{{question}}", question)

        return when (val res = generator.generate(prompt)) {
            is GenerateResult.Err -> RagResult(
                question = question, hits = hits, topHits = topHits,
                callError = "[${res.kind}] ${res.message}",
            )
            is GenerateResult.Ok -> when (val parsed = AnswerParser.parse(res.rawJson)) {
                is AnswerParse.Valid -> RagResult(
                    question = question, hits = hits, topHits = topHits,
                    answer = parsed.answer, metrics = res.metrics, rawJson = res.rawJson,
                )
                is AnswerParse.L1Error -> RagResult(
                    question = question, hits = hits, topHits = topHits,
                    l1ParseError = parsed.message, metrics = res.metrics, rawJson = res.rawJson,
                )
                is AnswerParse.L2Error -> RagResult(
                    question = question, hits = hits, topHits = topHits,
                    l2ParseError = parsed.message, metrics = res.metrics, rawJson = res.rawJson,
                )
            }
        }
    }
}
