package lab01

import java.io.File
import java.time.LocalDate
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val apiKey = System.getenv("GEMINI_API_KEY")?.takeIf { it.isNotBlank() } ?: run {
        System.err.println("错误：请先设置环境变量 GEMINI_API_KEY")
        exitProcess(1)
    }
    val model = System.getenv("GEMINI_MODEL")?.takeIf { it.isNotBlank() } ?: GeminiClient.DEFAULT_MODEL
    val mode = args.firstOrNull() ?: "eval"
    val promptFile = File(argValue(args, "--prompt") ?: "prompts/v1.txt")
    if (!promptFile.isFile) {
        System.err.println("找不到 Prompt 文件: ${promptFile.absolutePath}")
        exitProcess(1)
    }
    val today = argValue(args, "--today")?.let { raw ->
        runCatching { LocalDate.parse(raw) }.getOrElse {
            System.err.println("--today 需 YYYY-MM-DD，实际: $raw")
            exitProcess(1)
        }
    } ?: LocalDate.now()
    val systemPrompt = promptFile.readText().replace("{{today}}", today.toString())
    val client = GeminiClient(apiKey, model, systemPrompt)

    when (mode) {
        "single" -> {
            val text = argValue(args, "--text") ?: run {
                System.err.println("single 模式需要 --text \"待办内容\"")
                exitProcess(1)
            }
            when (val r = client.generateTodo(text)) {
                is CallResult.Err -> println("调用失败 [${r.type}] ${r.message}")
                is CallResult.Ok -> {
                    println("Raw JSON: ${r.jsonText}")
                    println("Metrics: ${r.metrics}")
                    when (val p = TodoParser.parseAndValidate(r.jsonText)) {
                        is ParseOutcome.Valid -> println("Parsed: ${p.todo}")
                        is ParseOutcome.ConstraintError -> println("L2失败: ${p.violations.joinToString("; ")}")
                        is ParseOutcome.JsonError -> println("L1失败: ${p.message}")
                    }
                }
            }
        }

        "eval" -> {
            val casesFile = File(argValue(args, "--cases") ?: "cases.jsonl")
            if (!casesFile.isFile) {
                System.err.println("找不到用例文件: ${casesFile.absolutePath}")
                exitProcess(1)
            }
            println("model=$model prompt=${promptFile.path} cases=${casesFile.path} today=$today")
            EvalRunner(client, model).run(casesFile, promptFile.path)
        }

        else -> println("用法: single --text \"...\" [--prompt prompts/v1.txt] [--today YYYY-MM-DD] | eval [--prompt prompts/v2.txt] [--cases cases.jsonl] [--today YYYY-MM-DD]")
    }
}

private fun argValue(args: Array<String>, flag: String): String? {
    val i = args.indexOf(flag)
    return if (i >= 0 && i + 1 < args.size) args[i + 1] else null
}
