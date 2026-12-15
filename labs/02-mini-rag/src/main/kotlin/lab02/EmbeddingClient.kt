package lab02

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Gemini Embedding REST（x-goog-api-key 走 Header）。
 * 实测（2026-12-16）：gemini-embedding-001 在 outputDimensionality=768 时返回向量范数约 0.59，
 * 并非单位向量，必须在客户端做 L2 归一化后再存/检索。
 */
class EmbeddingClient(
    private val apiKey: String,
    val model: String = DEFAULT_EMBED_MODEL,
    val dimensionality: Int = DEFAULT_DIM,
) {
    companion object {
        const val DEFAULT_EMBED_MODEL = "gemini-embedding-001"
        const val DEFAULT_DIM = 768
        private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val BATCH_SIZE = 20
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    @Serializable
    private data class Part(val text: String)

    @Serializable
    private data class Content(val parts: List<Part>)

    @Serializable
    private data class EmbedRequest(
        val model: String,
        val taskType: String,
        val outputDimensionality: Int,
        val content: Content,
    )

    @Serializable
    private data class BatchRequest(val requests: List<EmbedRequest>)

    @Serializable
    private data class EmbeddingValues(val values: List<Float> = emptyList())

    @Serializable
    private data class BatchResponse(val embeddings: List<EmbeddingValues> = emptyList())

    @Serializable
    private data class SingleResponse(val embedding: EmbeddingValues = EmbeddingValues())

    fun embedDocuments(texts: List<String>): List<FloatArray> =
        texts.chunked(BATCH_SIZE).flatMap { batch ->
            val reqs = batch.map { text ->
                EmbedRequest(
                    model = "models/$model",
                    taskType = "RETRIEVAL_DOCUMENT",
                    outputDimensionality = dimensionality,
                    content = Content(listOf(Part(text))),
                )
            }
            val resp: BatchResponse = post("$BASE/$model:batchEmbedContents", json.encodeToString(BatchRequest(reqs)))
            check(resp.embeddings.size == batch.size) {
                "embedding 数量不匹配: want=${batch.size} got=${resp.embeddings.size}"
            }
            resp.embeddings.map { normalize(it.values) }
        }

    fun embedQuery(text: String): FloatArray {
        val body = json.encodeToString(
            EmbedRequest(
                model = "models/$model",
                taskType = "RETRIEVAL_QUERY",
                outputDimensionality = dimensionality,
                content = Content(listOf(Part(text))),
            ),
        )
        val resp: SingleResponse = post("$BASE/$model:embedContent", body)
        return normalize(resp.embedding.values)
    }

    private inline fun <reified T> post(url: String, body: String): T {
        var last = "unknown"
        for (attempt in 1..3) {
            if (attempt > 1) {
                val delay = if (attempt == 2) 1_000L else 3_000L
                Thread.sleep(delay + Random.nextLong(0, delay * 3 / 10 + 1))
            }
            val req = Request.Builder()
                .url(url)
                .header("x-goog-api-key", apiKey)
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            try {
                http.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val retryable = resp.code == 429 || resp.code in 500..599
                        last = "HTTP ${resp.code}: ${text.take(300)}"
                        if (!retryable) error("Embedding 配置/请求错误: $last")
                        if (attempt == 3) error("Embedding 重试耗尽: $last")
                        return@use
                    }
                    return json.decodeFromString<T>(text)
                }
            } catch (e: IOException) {
                last = "${e.javaClass.simpleName}: ${e.message}"
                if (attempt == 3) error("Embedding 网络错误(重试耗尽): $last")
            }
        }
        error("Embedding 调用失败: $last")
    }

    private fun normalize(values: List<Float>): FloatArray {
        require(values.isNotEmpty()) { "Embedding 返回空向量" }
        val arr = FloatArray(values.size) { values[it] }
        var sum = 0.0
        for (x in arr) sum += x.toDouble() * x
        val norm = sqrt(sum)
        if (norm > 1e-8) for (i in arr.indices) arr[i] = (arr[i] / norm).toFloat()
        return arr
    }
}
