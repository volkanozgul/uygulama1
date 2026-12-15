package com.hizliokumak.volkandrive.media

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import com.hizliokumak.volkandrive.core.voice.MusicApp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class NowPlaying(val title: String?, val artist: String?, val playing: Boolean, val packageName: String)

/**
 * Müzik kontrolü yalnızca Android'in resmî mekanizmalarıyla yapılır: medya tuşu olayları ve
 * "aramadan çal" (MEDIA_PLAY_FROM_SEARCH) isteği. Spotify/YouTube Music'in özel/gizli API'leri KULLANILMAZ.
 * Çalma sonucunu doğrulayamayız: istek uygulamaya iletilir, uygulama kabul edip etmeyeceğine kendisi karar verir.
 */
class MusicController(context: Context) {
    private val appContext = context.applicationContext

    fun play() = sendKey(KeyEvent.KEYCODE_MEDIA_PLAY)
    fun pause() = sendKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
    fun playPause() = sendKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next() = sendKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous() = sendKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    private fun sendKey(code: Int) {
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun packageOf(app: MusicApp) = when (app) {
        MusicApp.SPOTIFY -> SPOTIFY
        MusicApp.YOUTUBE_MUSIC -> YT_MUSIC
    }

    /** Uygulamayı açar; yüklü değilse false. */
    fun launch(app: MusicApp): Boolean {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageOf(app)) ?: return false
        return try {
            appContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }

    /** "<sorgu> çal" isteğini gönderir. [app] null ise sistem uygun uygulamayı seçer. false = istek iletilemedi. */
    fun playFromSearch(query: String, app: MusicApp?): Boolean {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(SearchManager.QUERY, query)
            .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (app != null) intent.setPackage(packageOf(app))
        return try {
            appContext.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }

    fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(appContext).contains(appContext.packageName)

    fun notificationAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Çalan parça. Bildirim erişimi yoksa hiç değer üretmeden null yayınlar. Akış toplanırken dinler. */
    fun nowPlaying(): Flow<NowPlaying?> = callbackFlow {
        val msm = appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val component = ComponentName(appContext, MediaListenerService::class.java)
        var current: MediaController? = null

        fun publish() {
            val c = current
            val md = c?.metadata
            if (c == null || md == null) {
                trySend(null)
            } else {
                trySend(
                    NowPlaying(
                        title = md.getString(MediaMetadata.METADATA_KEY_TITLE),
                        artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST),
                        playing = c.playbackState?.state == PlaybackState.STATE_PLAYING,
                        packageName = c.packageName,
                    ),
                )
            }
        }

        val callback = object : MediaController.Callback() {
            override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
            override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        }

        fun attach(list: List<MediaController>?) {
            current?.unregisterCallback(callback)
            current = list?.firstOrNull()
            current?.registerCallback(callback)
            publish()
        }

        val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { attach(it) }

        try {
            attach(msm.getActiveSessions(component))
            msm.addOnActiveSessionsChangedListener(sessionsListener, component)
        } catch (e: SecurityException) {
            trySend(null) // erişim verilmemiş: parça adı gösterilemez
        }

        awaitClose {
            current?.unregisterCallback(callback)
            runCatching { msm.removeOnActiveSessionsChangedListener(sessionsListener) }
        }
    }

    private companion object {
        const val SPOTIFY = "com.spotify.music"
        const val YT_MUSIC = "com.google.android.apps.youtube.music"
    }
}
