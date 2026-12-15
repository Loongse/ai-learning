package lab02

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

object Corpus {
    fun files(dir: File): List<File> {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".md") }?.sortedBy { it.name }
        return files?.takeIf { it.isNotEmpty() } ?: error("语料目录不存在或为空: ${dir.absolutePath}")
    }

    /** 语料快照指纹：文件名 + 内容，索引与语料不一致时提示重建。 */
    fun sha256(dir: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        files(dir).forEach { f ->
            md.update(f.name.toByteArray(Charsets.UTF_8))
            md.update(f.readBytes())
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}

class VectorStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    fun save(index: VectorIndexFile) {
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(index))
    }

    fun load(): VectorIndexFile {
        check(file.isFile) { "找不到 ${file.path}，请先运行: ./gradlew -q run --args=\"index\"" }
        return json.decodeFromString(file.readText())
    }

    companion object {
        private fun dot(query: FloatArray, vec: List<Float>): Double {
            var sum = 0.0
            for (i in query.indices) sum += query[i].toDouble() * vec[i]
            return sum
        }

        /** 向量已 L2 归一化，点积即余弦相似度。topK 按分数取前 K，再按 minScore 过滤。 */
        fun search(chunks: List<IndexedChunk>, queryVec: FloatArray, topK: Int, minScore: Double): List<Hit> {
            val scored = chunks.map { Hit(it, dot(queryVec, it.vector)) }
                .sortedByDescending { it.score }
                .take(topK)
            return scored.filter { it.score >= minScore }
        }
    }
}

data class Hit(val chunk: IndexedChunk, val score: Double)
