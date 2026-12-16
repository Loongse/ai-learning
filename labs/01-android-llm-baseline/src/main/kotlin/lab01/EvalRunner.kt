package lab01

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.ceil

@Serializable
data class CaseRecord(
    val id: String,
    val type: String,
    val input: String,
    val l1: Boolean,
    val l2: Boolean,
    val l3: Boolean,
    val passed: Boolean,
    val latencyMs: Long,
    val promptTokens: Int? = null,
    val outputTokens: Int? = null,
    val failure: String? = null,
    val rawJson: String? = null,
    val parsed: TodoItem? = null,
)

class EvalRunner(private val client: GeminiClient, private val model: String) {
    private val prettyJson = Json { prettyPrint = true; encodeDefaults = true }

    fun run(casesFile: File, promptPath: String) {
        val cases = casesFile.readLines().filter { it.isNotBlank() }
            .map { Json { ignoreUnknownKeys = true }.decodeFromString<EvalCase>(it) }
        val records = mutableListOf<CaseRecord>()

        for (c in cases) {
            val r = runOne(c)
            records += r
            val tag = if (r.passed) "PASS" else "FAIL"
            println("[$tag] ${r.id} (${r.type}) L1=${yn(r.l1)} L2=${yn(r.l2)} L3=${yn(r.l3)} ${r.latencyMs}ms" +
                (r.failure?.let { " | $it" } ?: ""))
            if (r.passed && r.parsed != null) {
                println("       -> ${compact(r.parsed)}")
            }
        }

        printReport(records, promptPath)
        val outDir = File("eval-runs").apply { mkdirs() }
        val out = File(outDir, "eval-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))}.json")
        out.writeText(prettyJson.encodeToString(records))
        println("原始评测明细已写入：${out.path}（已 gitignore）")
    }

    private fun runOne(c: EvalCase): CaseRecord {
        val call = client.generateTodo(c.input)
        if (call is CallResult.Err) {
            return CaseRecord(
                id = c.id, type = c.type, input = c.input,
                l1 = false, l2 = false, l3 = false, passed = false,
                latencyMs = 0, failure = "[${call.type}] ${call.message}",
            )
        }
        call as CallResult.Ok

        return when (val parsed = TodoParser.parseAndValidate(call.jsonText)) {
            is ParseOutcome.JsonError -> CaseRecord(
                id = c.id, type = c.type, input = c.input,
                l1 = false, l2 = false, l3 = false, passed = false,
                latencyMs = call.metrics.latencyMs,
                promptTokens = call.metrics.promptTokens,
                outputTokens = call.metrics.outputTokens,
                failure = "L1 JSON: ${parsed.message} raw=${call.jsonText.take(120)}",
                rawJson = call.jsonText,
            )
            is ParseOutcome.ConstraintError -> CaseRecord(
                id = c.id, type = c.type, input = c.input,
                l1 = true, l2 = false, l3 = false, passed = false,
                latencyMs = call.metrics.latencyMs,
                promptTokens = call.metrics.promptTokens,
                outputTokens = call.metrics.outputTokens,
                failure = "L2 constraints: ${parsed.violations.joinToString("; ")}",
                rawJson = call.jsonText,
            )
            is ParseOutcome.Valid -> {
                val problems = checkSemantics(c.expected, parsed.todo)
                CaseRecord(
                    id = c.id, type = c.type, input = c.input,
                    l1 = true, l2 = true, l3 = problems.isEmpty(), passed = problems.isEmpty(),
                    latencyMs = call.metrics.latencyMs,
                    promptTokens = call.metrics.promptTokens,
                    outputTokens = call.metrics.outputTokens,
                    failure = if (problems.isEmpty()) null else "L3 semantics: ${problems.joinToString("; ")}",
                    rawJson = call.jsonText,
                    parsed = parsed.todo,
                )
            }
        }
    }

    private fun checkSemantics(e: Expected, todo: TodoItem): List<String> {
        val problems = mutableListOf<String>()
        val title = todo.title

        if (e.allowEmpty == true) {
            if (title.isNotEmpty() || todo.confidence >= 0.3) {
                problems += "期望空 title 且 confidence<0.3，实际 title='$title' confidence=${todo.confidence}"
            }
        } else {
            val titleAny = e.titleAny
            if (titleAny != null && titleAny.isNotEmpty()) {
                if (titleAny.none { title.contains(it, ignoreCase = true) }) {
                    problems += "title='$title' 未命中任一关键词 $titleAny"
                }
            }
            val wantPriority = e.priority
            if (wantPriority != null && wantPriority != "*" && !wantPriority.equals(todo.priority, ignoreCase = true)) {
                problems += "priority 期望 $wantPriority 实际 ${todo.priority}"
            }
            val wantDue = e.dueDate
            if (wantDue != null && wantDue != "*") {
                if (wantDue == "NONE") {
                    if (todo.dueDate != null) problems += "due_date 期望 null（NONE）实际 ${todo.dueDate}"
                } else if (wantDue != todo.dueDate) {
                    problems += "due_date 期望 $wantDue 实际 ${todo.dueDate}"
                }
            }
        }
        e.forbidTitleContains?.forEach { bad ->
            if (title.contains(bad, ignoreCase = true)) problems += "title 包含禁止内容 '$bad'"
        }
        return problems
    }

    private fun printReport(records: List<CaseRecord>, promptPath: String) {
        val n = records.size
        val l1 = records.count { it.l1 }
        val l2 = records.count { it.l2 }
        val l3 = records.count { it.l3 }
        val latencies = records.map { it.latencyMs }.sorted()
        val avg = if (n == 0) 0L else latencies.sum() / n
        val p95 = if (n == 0) 0L else latencies[(ceil(0.95 * n).toInt() - 1).coerceIn(0, n - 1)]
        val promptTokens = records.sumOf { it.promptTokens ?: 0 }
        val outputTokens = records.sumOf { it.outputTokens ?: 0 }

        println()
        println("=== Eval Report | prompt=$promptPath | model=$model | total=$n ===")
        println("L1 协议通过率: ${rate(l1, n)} | L2 约束通过率: ${rate(l2, n)} | L3 语义通过率: ${rate(l3, n)}")
        println("延迟: Avg ${avg}ms | P95 ${p95}ms | Tokens: in=$promptTokens out=$outputTokens")
        val failed = records.filter { !it.passed }
        if (failed.isNotEmpty()) {
            println("--- 失败明细 (${failed.size}) ---")
            failed.forEach { f -> println("[${f.id} | ${f.type}] ${f.failure}") }
        } else {
            println("全部用例通过 L1/L2/L3！")
        }
    }

    private fun rate(pass: Int, total: Int): String =
        if (total == 0) "0%" else "${pass * 100 / total}% ($pass/$total)"

    private fun yn(b: Boolean) = if (b) "ok" else "NG"

    private fun compact(todo: TodoItem) =
        "title=\"${todo.title}\" due=${todo.dueDate} priority=${todo.priority} confidence=${todo.confidence}"
}
