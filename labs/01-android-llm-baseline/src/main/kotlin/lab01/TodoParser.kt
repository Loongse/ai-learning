package lab01

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate

sealed class ParseOutcome {
    data class Valid(val todo: TodoItem) : ParseOutcome()
    data class ConstraintError(val violations: List<String>) : ParseOutcome()
    data class JsonError(val message: String) : ParseOutcome()
}

/** L1 = 合法 JSON；L2 = 硬约束（多余键/类型/枚举/范围/日期格式）。 */
object TodoParser {
    private val allowedKeys = setOf("title", "due_date", "priority", "confidence")
    private val priorities = setOf("high", "medium", "low")
    private val datePattern = Regex("""^\d{4}-\d{2}-\d{2}$""")

    fun parseAndValidate(raw: String): ParseOutcome {
        val cleaned = raw.trim()
            .removePrefix("```json").removePrefix("```")
            .removeSuffix("```").trim()
        val obj = try {
            Json.parseToJsonElement(cleaned).jsonObject
        } catch (e: Exception) {
            return ParseOutcome.JsonError("invalid JSON: ${e.message?.take(120)}")
        }

        val violations = mutableListOf<String>()
        val keys = obj.keys
        if (keys != allowedKeys) {
            val extra = keys - allowedKeys
            val missing = allowedKeys - keys
            if (extra.isNotEmpty()) violations += "unexpected keys=$extra"
            if (missing.isNotEmpty()) violations += "missing keys=$missing"
        }

        val titleEl = obj["title"]
        val title = if (titleEl is JsonPrimitive && titleEl.isString) titleEl.content else null
        if (title == null) violations += "title 必须是字符串"

        val priorityEl = obj["priority"]
        val priority = if (priorityEl is JsonPrimitive && priorityEl.isString) priorityEl.content else null
        if (priority == null) {
            violations += "priority 必须是字符串"
        } else if (priority !in priorities) {
            violations += "priority 非法: $priority"
        }

        val dueEl = obj["due_date"]
        val due: String? = when {
            dueEl == null -> {
                violations += "缺少 due_date 字段"
                null
            }
            dueEl is JsonNull -> null
            dueEl is JsonPrimitive && dueEl.isString -> dueEl.content
            else -> {
                violations += "due_date 必须是字符串或 null"
                null
            }
        }
        if (due != null) {
            val validDate = datePattern.matches(due) && runCatching { LocalDate.parse(due) }.isSuccess
            if (!validDate) violations += "due_date 非法: $due"
        }

        val confEl = obj["confidence"]
        val confidence = if (confEl is JsonPrimitive && !confEl.isString) confEl.content.toDoubleOrNull() else null
        if (confidence == null) {
            violations += "confidence 必须是数字"
        } else if (confidence < 0.0 || confidence > 1.0) {
            violations += "confidence 越界: $confidence"
        }

        if (violations.isNotEmpty()) return ParseOutcome.ConstraintError(violations)
        return ParseOutcome.Valid(TodoItem(title!!, due, priority!!, confidence!!))
    }
}
