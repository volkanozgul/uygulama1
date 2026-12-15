package com.hizliokumak.volkandrive.core.voice

enum class Period { TODAY, WEEK, MONTH, YEAR, ALL }

enum class MusicApp { SPOTIFY, YOUTUBE_MUSIC }

/** VOLKAN AI'nin anlayabildiği komutlar. Anlaşılmayan söz [Unknown] olur; tahmin yürütülmez. */
sealed interface Command {
    data object StartTrip : Command
    data object StopTrip : Command
    data class AskDistance(val period: Period) : Command

    data object OpenSpeedometer : Command
    data object OpenTrips : Command
    data object OpenStats : Command
    data object OpenFuel : Command
    data object OpenMaintenance : Command
    data object OpenReports : Command
    data object OpenObd : Command
    data object OpenMusic : Command
    data object OpenNavigation : Command

    data object MusicPlay : Command
    data object MusicPause : Command
    data object MusicNext : Command
    data object MusicPrevious : Command
    data class OpenMusicApp(val app: MusicApp) : Command
    data class PlayQuery(val query: String, val app: MusicApp?) : Command

    data class Navigate(val destination: String) : Command
    data object NavigateHome : Command
    data object NavigateWork : Command

    data object Help : Command
    data class Unknown(val heard: String) : Command
}
