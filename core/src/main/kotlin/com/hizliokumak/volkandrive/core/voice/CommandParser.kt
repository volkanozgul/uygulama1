package com.hizliokumak.volkandrive.core.voice

import java.util.Locale

/**
 * Türkçe, kural tabanlı komut ayrıştırıcı. Hiçbir ağ/bulut kullanmaz; aynı girdi her zaman aynı sonucu verir.
 * Konuşma tanıma çıktısındaki küçük farklara (büyük/küçük harf, ç-c, ı-i, noktalama) dayanıklıdır.
 */
object CommandParser {
    private val TR = Locale.forLanguageTag("tr-TR")

    /** Küçük harf, Türkçe karakterleri sadeleştir, noktalamayı boşluğa çevir. */
    fun normalize(s: String): String {
        val lower = s.lowercase(TR)
        val sb = StringBuilder(lower.length)
        for (ch in lower) {
            val mapped: Char? = when (ch) {
                    'ç' -> 'c'
                    'ğ' -> 'g'
                    'ı' -> 'i'
                    'ö' -> 'o'
                    'ş' -> 's'
                    'ü' -> 'u'
                    '\'', '’', '`' -> null
                    else -> if (ch.isLetterOrDigit()) ch else ' '
            }
            if (mapped != null) sb.append(mapped)
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    private val NAV_TAIL = Regex(
        "^(.+?)\\s+(git|gidelim|götür|gotur|navigasyonu başlat|navigasyon başlat|için yol tarifi|yol tarifi)\\s*$",
        RegexOption.IGNORE_CASE,
    )
    private val PLAY_TAIL = Regex(
        "^(.+?)\\s+(çal|çalsana|çalar mısın|oynat|dinlet)\\s*$",
        RegexOption.IGNORE_CASE,
    )
    private val PLAY_HEAD = Regex("^(çal|oynat)\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val APP_WORDS = Regex(
        "\\b(spotify|youtube\\s*music|youtube\\s*müzik|youtube)[’']?\\w*\\b",
        RegexOption.IGNORE_CASE,
    )

    fun parse(raw: String): Command {
        val heard = raw.trim()
        if (heard.isEmpty()) return Command.Unknown(heard)
        val n = normalize(heard)
        val p = " $n "
        fun has(vararg phrases: String) = phrases.any { p.contains(" $it ") }
        fun hasPart(vararg parts: String) = parts.any { p.contains(it) }

        // 1) Ev / İş navigasyonu
        if (has("eve git", "eve gidelim", "eve yol tarifi", "eve gotur")) return Command.NavigateHome
        if (has("ise git", "ise gidelim", "ise yol tarifi", "ise gotur", "isime git")) return Command.NavigateWork

        // 2) Yolculuk kaydı
        if (has("yolculugu baslat", "yolculuk baslat", "yolculuga basla", "kaydi baslat", "surusu baslat", "yolculuk kaydini baslat")) {
            return Command.StartTrip
        }
        if (has("yolculugu bitir", "yolculugu durdur", "yolculuk bitir", "yolculugu sonlandir", "kaydi durdur", "kaydi bitir", "yolculuk kaydini durdur", "yolculuk kaydini bitir")) {
            return Command.StopTrip
        }

        // 3) Mesafe soruları ("bugün kaç km yaptım")
        if ((hasPart(" km ", "kilometre")) && hasPart("kac", "ne kadar")) {
            val period = when {
                hasPart(" bugun ") -> Period.TODAY
                hasPart(" hafta ") -> Period.WEEK
                hasPart(" ay ") -> Period.MONTH
                hasPart(" yil ") -> Period.YEAR
                hasPart(" toplam ") -> Period.ALL
                else -> Period.TODAY
            }
            return Command.AskDistance(period)
        }

        // 4) Çıplak müzik komutları (uygulama adı geçmiyorsa)
        val mentionsApp = hasPart(" spotify", " youtube")
        if (!mentionsApp) {
            // Tek sözcüklük komutlar yalnızca TÜM cümle oysa geçerlidir ("Tarkan çal" müzik arama olmalı).
            if (has("muzigi cal", "muzigi baslat", "muzige devam", "sarkiyi baslat") || n in setOf("cal", "oynat", "devam et", "devam")) return Command.MusicPlay
            if (has("muzigi durdur", "muzigi duraklat", "sarkiyi durdur", "sarkiyi duraklat") || n == "duraklat") return Command.MusicPause
            if (has("sonraki sarki", "sarkiyi gec", "sonraki parca") || n in setOf("sonraki", "gec", "ileri")) return Command.MusicNext
            if (has("onceki sarki", "bir onceki sarki", "onceki parca") || n in setOf("onceki", "geri")) return Command.MusicPrevious
        }

        // 5) Müzik uygulaması açma
        val app = when {
            hasPart(" spotify") -> MusicApp.SPOTIFY
            hasPart(" youtube") -> MusicApp.YOUTUBE_MUSIC
            else -> null
        }
        if (app != null && has("ac", "baslat", "ac lutfen", "calistir") && !PLAY_TAIL.containsMatchIn(heard) && !PLAY_HEAD.containsMatchIn(heard)) {
            return Command.OpenMusicApp(app)
        }

        // 6) Ekran açma
        if (hasPart(" istatistik")) return Command.OpenStats
        if (hasPart(" yolculuklar", " yolculuklarim", " surusler")) return Command.OpenTrips
        if (hasPart(" hiz gostergesi", " hizimi goster", " hizim ", " hiz ")) return Command.OpenSpeedometer
        if (hasPart(" yakit")) return Command.OpenFuel
        if (hasPart(" bakim")) return Command.OpenMaintenance
        if (hasPart(" rapor")) return Command.OpenReports
        if (hasPart(" obd")) return Command.OpenObd
        if (n in setOf("muzik", "muzik ac", "muzigi ac", "muzik ekrani")) return Command.OpenMusic
        if (n in setOf("navigasyon", "navigasyon ac", "navigasyonu ac", "harita ac", "haritayi ac")) return Command.OpenNavigation

        // 7) "<şarkı> çal" / "spotify'da <şarkı> çal"
        val stripped = APP_WORDS.replace(heard, " ").replace(Regex("\\s+"), " ").trim()
        PLAY_TAIL.find(stripped)?.let { m ->
            val q = m.groupValues[1].trim()
            if (q.isNotEmpty()) return Command.PlayQuery(q, app)
        }
        PLAY_HEAD.find(stripped)?.let { m ->
            val q = m.groupValues[2].trim()
            if (q.isNotEmpty()) return Command.PlayQuery(q, app)
        }

        // 8) "<yer> git" (en sona yakın bırakıldı: diğer kalıplarla çakışmasın)
        NAV_TAIL.find(heard)?.let { m ->
            val dest = cleanDestination(m.groupValues[1])
            if (dest.isNotEmpty() && normalize(dest) !in setOf("eve", "ise")) return Command.Navigate(dest)
        }

        if (has("yardim", "ne yapabilirsin", "komutlar", "neler yapabilirsin")) return Command.Help
        return Command.Unknown(heard)
    }

    /** "Kadıköy'e" → "Kadıköy"; baştaki "navigasyon" gibi dolgu sözcükleri atar. */
    internal fun cleanDestination(s: String): String {
        var d = s.trim()
        d = d.replace(Regex("^(navigasyon|haritada|harita|lütfen)\\s+", RegexOption.IGNORE_CASE), "")
        val cut = d.indexOfFirst { it == '\'' || it == '’' }
        if (cut > 0) d = d.substring(0, cut)
        return d.trim()
    }
}
