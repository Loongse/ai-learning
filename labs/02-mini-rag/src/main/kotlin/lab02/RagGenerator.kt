package lab02

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.random.Random

enum class ErrorKind { RETRYABLE, CONFIG, MODEL_BEHAVIOR }

sealed class GenerateResult {
    data class Ok(val rawJson: String, val metrics: CallMetrics) : GenerateResult()
    data class Err(val kind: ErrorKind, val message: String) : GenerateResult()
}

sealed class AnswerParse {
    data class Valid(val answer: RagAnswer) : AnswerParse()
    data class L1Error(val message: String) : AnswerParse()
    data class L2Error(val message: String) : AnswerParse()
}

/** 客户端二次校验：字段集合、类型、citations 为字符串数组；不合法则归为 L2 结构错误。 */
object AnswerParser {
    private val required = setOf("answered", "answer", "citations")
    private val allowed = required + "unanswerable_reason"

    fun parse(raw: String): AnswerParse {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val obj = try {
            Json.parseToJsonElement(cleaned).jsonObject
        } catch (e: Exception) {
            return AnswerParse.L1Error("invalid JSON: ${e.message?.take(120)}")
        }
        val extra = obj.keys - allowed
        val missing = required - obj.keys
        if (extra.isNotEmpty() || missing.isNotEmpty()) {
            return AnswerParse.L2Error("keys mismatch extra=$extra missing=$missing")
        }

        val answered = (obj["answered"] as? JsonPrimitive)?.booleanOrNull
            ?: return AnswerParse.L2Error("answered 必须是 boolean")
        val answerEl = obj["answer"]
        if (answerEl !is JsonPrimitive || !answerEl.isString) return AnswerParse.L2Error("answer 必须是字符串")

        val citationsEl = obj["citations"]
        if (citationsEl !is JsonArray) return AnswerParse.L2Error("citations 必须是数组")
        val citations = citationsEl.map {
            val p = it as? JsonPrimitive
            if (p == null || !p.isString) return AnswerParse.L2Error("citations 元素必须是字符串")
            p.content.trim().removePrefix("[").removeSuffix("]")
        }

        val reasonEl = obj["unanswerable_reason"]
        val reason = when {
            reasonEl == null || reasonEl is JsonNull -> null
            reasonEl is JsonPrimitive && reasonEl.isString -> reasonEl.content
            else -> return AnswerParse.L2Error("unanswerable_reason 必须是字符串或 null")
        }
        return AnswerParse.Valid(RagAnswer(answered, answerEl.content, citations, reason))
    }
}

/**
 * 生成端：OkHttp 直连 Gemini generateContent，responseSchema 强约束 RagAnswer。
 * 超时 connect 5s / read 20s / call 35s；重试 2 次（1s -> 3s + 抖动）。
 */
class RagGenerator(
    private val apiKey: String,
    private val model: String = DEFAULT_GEN_MODEL,
) {
    companion object {
        const val DEFAULT_GEN_MODEL = "gemini-3.5-flash-lite"
        private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models"

        private val answerSchema: JsonObject = buildJsonObject {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("answered") { put("type", "BOOLEAN") }
                putJsonObject("answer") { put("type", "STRING") }
                putJsonObject("citations") {
                    put("type", "ARRAY")
                    putJsonObject("items") { put("type", "STRING") }
                }
                putJsonObject("unanswerable_reason") {
                    put("type", "STRING")
                    put("nullable", true)
                }
            }
            putJsonArray("required") {
                add("answered")
                add("answer")
                add("citations")
                add("unanswerable_reason")
            }
        }
    }

    @Serializable
    private data class TextPart(val text: String)

    @Serializable
    private data class Content(val role: String? = null, val parts: List<TextPart>)

    @Serializable
    private data class GenerationConfig(
        val responseMimeType: String,
        val responseSchema: JsonObject,
        val temperature: Double,
        val maxOutputTokens: Int,
    )

    @Serializable
    private data class GenerateRequest(val contents: List<Content>, val generationConfig: GenerationConfig)

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .build()

    fun generate(promptText: String): GenerateResult {
        val payload = json.encodeToString(
            GenerateRequest(
                contents = listOf(Content(role = "user", parts = listOf(TextPart(promptText)))),
                generationConfig = GenerationConfig("application/json", answerSchema, temperature = 0.1, maxOutputTokens = 1024),
            ),
        )
        var lastError: GenerateResult.Err? = null

        for (attempt in 1..3) {
            if (attempt > 1) {
                val delay = if (attempt == 2) 1_000L else 3_000L
                Thread.sleep(delay + Random.nextLong(0, delay * 3 / 10 + 1))
            }
            val request = Request.Builder()
                .url("$ENDPOINT/$model:generateContent")
                .header("x-goog-api-key", apiKey)
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            val startedAt = System.currentTimeMillis()
            val response = try {
                http.newCall(request).execute()
            } catch (e: IOException) {
                lastError = GenerateResult.Err(ErrorKind.RETRYABLE, "network: ${e.javaClass.simpleName}: ${e.message}")
                if (attempt == 3) return lastError
                continue
            }
            try {
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val retryable = response.code == 429 || response.code in 500..599
                    val err = GenerateResult.Err(
                        if (retryable) ErrorKind.RETRYABLE else ErrorKind.CONFIG,
                        "HTTP ${response.code}: ${bodyText.take(200)}",
                    )
                    if (!retryable) return err
                    lastError = err
                    if (attempt < 3) continue
                    return err
                }
                val latency = System.currentTimeMillis() - startedAt
                val root = try {
                    Json.parseToJsonElement(bodyText).jsonObject
                } catch (e: Exception) {
                    return GenerateResult.Err(ErrorKind.MODEL_BEHAVIOR, "response envelope is not JSON: ${e.message?.take(120)}")
                }
                val usage = root["usageMetadata"]?.jsonObject
                val metrics = CallMetrics(
                    latencyMs = latency,
                    promptTokens = usage?.get("promptTokenCount")?.jsonPrimitive?.intOrNull,
                    outputTokens = usage?.get("candidatesTokenCount")?.jsonPrimitive?.intOrNull,
                )
                val candidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                val finishReason = candidate?.get("finishReason")?.jsonPrimitive?.contentOrNull
                if (finishReason != "STOP") {
                    return GenerateResult.Err(ErrorKind.MODEL_BEHAVIOR, "finishReason=$finishReason（可能被 MAX_TOKENS/SAFETY 截断）")
                }
                val text = candidate?.get("content")?.jsonObject?.get("parts")?.jsonArray
                    ?.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull ?: "" }
                    .orEmpty()
                if (text.isBlank()) return GenerateResult.Err(ErrorKind.MODEL_BEHAVIOR, "empty response text")
                return GenerateResult.Ok(text, metrics)
            } catch (e: IOException) {
                lastError = GenerateResult.Err(ErrorKind.RETRYABLE, "network(read): ${e.javaClass.simpleName}: ${e.message}")
                if (attempt == 3) return lastError
            } finally {
                response.close()
            }
        }
        return lastError ?: GenerateResult.Err(ErrorKind.RETRYABLE, "unknown error")
    }
}
