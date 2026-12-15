package com.hizliokumak.volkandrive.core.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class CommandParserTest {
    private fun p(s: String) = CommandParser.parse(s)

    @Test fun normalizeHandlesTurkishLetters() {
        assertEquals("yolculugu baslat", CommandParser.normalize("Yolculuğu BAŞLAT!"))
        assertEquals("istatistikleri goster", CommandParser.normalize("İstatistikleri göster"))
        assertEquals("kadikoye git", CommandParser.normalize("Kadıköy'e git"))
    }

    @Test fun startAndStopTrip() {
        assertEquals(Command.StartTrip, p("Yolculuğu başlat"))
        assertEquals(Command.StartTrip, p("yolculuğa başla"))
        assertEquals(Command.StopTrip, p("yolculuğu bitir"))
        assertEquals(Command.StopTrip, p("Kaydı durdur"))
    }

    @Test fun distanceQuestions() {
        assertEquals(Command.AskDistance(Period.TODAY), p("bugün kaç km yaptım"))
        assertEquals(Command.AskDistance(Period.WEEK), p("bu hafta kaç kilometre yaptım"))
        assertEquals(Command.AskDistance(Period.MONTH), p("bu ay kaç km"))
        assertEquals(Command.AskDistance(Period.YEAR), p("bu yıl kaç km gittim"))
        assertEquals(Command.AskDistance(Period.ALL), p("toplam kaç kilometre"))
    }

    @Test fun musicTransport() {
        assertEquals(Command.MusicPlay, p("müziği çal"))
        assertEquals(Command.MusicPause, p("müziği durdur"))
        assertEquals(Command.MusicNext, p("sonraki şarkı"))
        assertEquals(Command.MusicPrevious, p("önceki şarkı"))
    }

    @Test fun openMusicApps() {
        assertEquals(Command.OpenMusicApp(MusicApp.SPOTIFY), p("Spotify aç"))
        assertEquals(Command.OpenMusicApp(MusicApp.YOUTUBE_MUSIC), p("YouTube Music aç"))
    }

    @Test fun playQuery() {
        assertEquals(Command.PlayQuery("Tarkan", null), p("Tarkan çal"))
        assertEquals(Command.PlayQuery("Sezen Aksu", MusicApp.SPOTIFY), p("Spotify'da Sezen Aksu çal"))
        assertEquals(Command.PlayQuery("Barış Manço", null), p("çal Barış Manço"))
    }

    @Test fun navigation() {
        assertEquals(Command.Navigate("Kadıköy"), p("Kadıköy'e git"))
        assertEquals(Command.Navigate("Ankara Kalesi"), p("Ankara Kalesi için yol tarifi"))
        assertEquals(Command.Navigate("Bursa"), p("navigasyon Bursa'ya git"))
        assertEquals(Command.NavigateHome, p("eve git"))
        assertEquals(Command.NavigateWork, p("işe git"))
    }

    @Test fun openScreens() {
        assertEquals(Command.OpenStats, p("istatistikleri aç"))
        assertEquals(Command.OpenTrips, p("yolculukları göster"))
        assertEquals(Command.OpenSpeedometer, p("hız göstergesini aç"))
        assertEquals(Command.OpenFuel, p("yakıt kaydı ekle"))
        assertEquals(Command.OpenMaintenance, p("bakım durumu"))
        assertEquals(Command.OpenReports, p("raporları göster"))
        assertEquals(Command.OpenObd, p("OBD verilerini göster"))
        assertEquals(Command.OpenNavigation, p("navigasyonu aç"))
    }

    @Test fun helpAndUnknown() {
        assertEquals(Command.Help, p("ne yapabilirsin"))
        assertEquals(Command.Unknown("bugün hava nasıl"), p("bugün hava nasıl"))
        assertEquals(Command.Unknown(""), p("   "))
    }

    @Test fun musicWordsDoNotTriggerTripCommands() {
        // "durdur" tek başına yolculuğu bitirmez; yalnızca "yolculuğu/kaydı durdur" bitirir.
        assertEquals(Command.Unknown("durdur"), p("durdur"))
    }

    @Test fun destinationCleaning() {
        assertEquals("Kadıköy", CommandParser.cleanDestination("Kadıköy'e"))
        assertEquals("Çankaya", CommandParser.cleanDestination("lütfen Çankaya"))
    }
}
