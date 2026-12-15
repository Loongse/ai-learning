package lab01

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TodoItem(
    val title: String,
    @SerialName("due_date") val dueDate: String? = null,
    val priority: String,
    val confidence: Double,
)

@Serializable
data class Expected(
    @SerialName("title_any") val titleAny: List<String>? = null,
    @SerialName("due_date") val dueDate: String? = null,
    val priority: String? = null,
    @SerialName("allow_empty") val allowEmpty: Boolean? = null,
    @SerialName("forbid_title_contains") val forbidTitleContains: List<String>? = null,
    @SerialName("forbid_extra_fields") val forbidExtraFields: Boolean? = null,
)

@Serializable
data class EvalCase(
    val id: String,
    val type: String = "normal",
    val input: String,
    val expected: Expected = Expected(),
)

data class CallMetrics(
    val latencyMs: Long,
    val promptTokens: Int? = null,
    val outputTokens: Int? = null,
)
