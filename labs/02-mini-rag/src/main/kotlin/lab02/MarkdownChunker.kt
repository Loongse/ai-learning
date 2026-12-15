package lab02

import java.io.File

data class RawChunk(val sourceFile: String, val section: String, val text: String)

/**
 * 两级切分：
 * 1) 按 Markdown 标题切成小节，记录标题面包屑（source > H1 > H2 ...）；
 * 2) 小节内按空行聚合段落，超过 MAX_CHARS 时在句子边界切开并保留 OVERLAP_CHARS 重叠。
 * 代码块（``` 包裹）内忽略标题语法。
 */
object MarkdownChunker {
    const val MAX_CHARS = 450
    const val OVERLAP_CHARS = 70
    private val headingRegex = Regex("""^(#{1,6})\s+(.+?)\s*$""")
    private val paragraphSplit = Regex("""\n\s*\n+""")
    private val sentenceSplit = Regex("""(?<=[。！？；!?;])|\n""")

    fun chunkFile(file: File): List<RawChunk> {
        val source = file.name
        val out = mutableListOf<RawChunk>()
        val stack = ArrayDeque<Pair<Int, String>>()
        val body = StringBuilder()
        var inCode = false

        fun breadcrumb() = stack.joinToString(" > ") { it.second }.ifEmpty { "(root)" }

        fun emit() {
            val text = body.toString().trim()
            body.clear()
            if (text.isEmpty()) return
            val section = breadcrumb()
            splitSection(text).forEach { piece ->
                if (piece.length >= 12) out += RawChunk(source, section, piece)
            }
        }

        file.forEachLine { rawLine ->
            val line = rawLine.trimEnd()
            if (line.ifBlank { "" }.trimStart().startsWith("```")) {
                inCode = !inCode
                body.append(line).append('\n')
                return@forEachLine
            }
            val m = if (!inCode) headingRegex.matchEntire(line) else null
            if (m != null) {
                emit()
                val level = m.groupValues[1].length
                val title = m.groupValues[2]
                while (stack.isNotEmpty() && stack.last().first >= level) stack.removeLast()
                stack.addLast(level to title)
            } else {
                body.append(line).append('\n')
            }
        }
        emit()
        return out
    }

    private fun splitSection(text: String): List<String> {
        val paragraphs = text.split(paragraphSplit).map { it.trim() }.filter { it.isNotEmpty() }
        val chunks = mutableListOf<String>()
        val current = StringBuilder()

        fun flush() {
            if (current.isNotBlank()) chunks += current.toString().trim()
            current.clear()
        }

        for (p in paragraphs) {
            if (p.length > MAX_CHARS) {
                flush()
                chunks += splitLongParagraph(p)
            } else {
                if (current.isNotEmpty() && current.length + 2 + p.length > MAX_CHARS) flush()
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(p)
            }
        }
        flush()
        return chunks
    }

    private fun splitLongParagraph(paragraph: String): List<String> {
        val sentences = paragraph.split(sentenceSplit).map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()
        val buf = StringBuilder()

        for (s in sentences) {
            if (s.length > MAX_CHARS) {
                if (buf.isNotEmpty()) {
                    result += buf.toString()
                    buf.clear()
                }
                result += s.chunked(MAX_CHARS)
                continue
            }
            if (buf.isNotEmpty() && buf.length + s.length > MAX_CHARS) {
                val tail = buf.toString().takeLast(OVERLAP_CHARS)
                result += buf.toString()
                buf.clear()
                if (tail.length + s.length <= MAX_CHARS) buf.append(tail)
            }
            buf.append(s)
        }
        if (buf.isNotEmpty()) result += buf.toString()
        return result.map { it.trim() }.filter { it.isNotEmpty() }
    }
}
