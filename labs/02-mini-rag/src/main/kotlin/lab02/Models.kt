package lab02

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IndexedChunk(
    val chunkId: String,
    val sourceFile: String,
    val section: String,
    val text: String,
    val vector: List<Float>,
)

@Serializable
data class VectorIndexFile(
    val embeddingModel: String,
    val dimensionality: Int,
    val corpusSha256: String,
    val chunks: List<IndexedChunk>,
)

@Serializable
data class RagAnswer(
    val answered: Boolean,
    val answer: String,
    val citations: List<String> = emptyList(),
    @SerialName("unanswerable_reason") val unanswerableReason: String? = null,
)

@Serializable
data class EvalQuestion(
    val id: String,
    val type: String,
    val question: String,
    @SerialName("expect_answered") val expectAnswered: Boolean,
    @SerialName("expected_sources") val expectedSources: List<String> = emptyList(),
    @SerialName("must_contain") val mustContain: List<String> = emptyList(),
    @SerialName("forbid_contain") val forbidContain: List<String> = emptyList(),
)

@Serializable
data class TopHit(
    val chunkId: String,
    val sourceFile: String,
    val section: String,
    val score: Double,
)

@Serializable
data class EvalRecord(
    val id: String,
    val type: String,
    val question: String,
    val l1: Boolean,
    val l2: Boolean,
    val l3: Boolean,
    val passed: Boolean,
    val hitAtK: Boolean? = null,
    val shortCircuited: Boolean = false,
    val latencyMs: Long = 0,
    val promptTokens: Int? = null,
    val outputTokens: Int? = null,
    val topHits: List<TopHit> = emptyList(),
    val answer: RagAnswer? = null,
    val failure: String? = null,
)

data class CallMetrics(
    val latencyMs: Long,
    val promptTokens: Int? = null,
    val outputTokens: Int? = null,
)
