package com.hizliokumak.volkandrive.core.nav

/**
 * Küçük, bağımlılıksız JSON okuyucu (yalnızca okuma). Çıktı: Map<String, Any?>, List<Any?>, String, Double, Boolean, null.
 * Bozuk girdide null döner, istisna fırlatmaz: ağdan gelen veri uygulamayı çökertmemeli.
 */
object MiniJson {
    fun parse(text: String): Any? = try {
        val p = Parser(text)
        val v = p.value()
        p.skipWs()
        if (p.pos != text.length) null else v
    } catch (e: Exception) {
        null
    }

    private class Parser(val s: String) {
        var pos = 0
        private var depth = 0

        fun skipWs() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun value(): Any? {
            skipWs()
            if (pos >= s.length) throw IllegalStateException("eof")
            if (++depth > 64) throw IllegalStateException("deep")
            val v: Any? = when (val c = s[pos]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> if (c == '-' || c.isDigit()) num() else throw IllegalStateException("bad")
            }
            depth--
            return v
        }

        private fun lit(word: String, v: Any?): Any? {
            if (!s.startsWith(word, pos)) throw IllegalStateException("bad literal")
            pos += word.length
            return v
        }

        private fun num(): Double {
            val start = pos
            if (s[pos] == '-') pos++
            while (pos < s.length && (s[pos].isDigit() || s[pos] in ".eE+-")) pos++
            return s.substring(start, pos).toDouble()
        }

        private fun str(): String {
            pos++ // açılış "
            val sb = StringBuilder()
            while (true) {
                if (pos >= s.length) throw IllegalStateException("unterminated")
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= s.length) throw IllegalStateException("unterminated")
                        when (val e = s[pos++]) {
                            '"', '\\', '/' -> sb.append(e)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > s.length) throw IllegalStateException("bad unicode")
                                sb.append(s.substring(pos, pos + 4).toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalStateException("bad escape")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun arr(): List<Any?> {
            pos++
            val out = ArrayList<Any?>()
            skipWs()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return out
            }
            while (true) {
                out += value()
                skipWs()
                if (pos >= s.length) throw IllegalStateException("eof")
                val c = s[pos++]
                if (c == ']') return out
                if (c != ',') throw IllegalStateException("bad array")
            }
        }

        private fun obj(): Map<String, Any?> {
            pos++
            val out = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return out
            }
            while (true) {
                skipWs()
                if (pos >= s.length || s[pos] != '"') throw IllegalStateException("bad key")
                val k = str()
                skipWs()
                if (pos >= s.length || s[pos++] != ':') throw IllegalStateException("bad colon")
                out[k] = value()
                skipWs()
                if (pos >= s.length) throw IllegalStateException("eof")
                val c = s[pos++]
                if (c == '}') return out
                if (c != ',') throw IllegalStateException("bad object")
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
internal fun Any?.asMap(): Map<String, Any?>? = this as? Map<String, Any?>

@Suppress("UNCHECKED_CAST")
internal fun Any?.asList(): List<Any?>? = this as? List<Any?>

internal fun Any?.asDouble(): Double? = (this as? Double)?.takeIf { it.isFinite() }
