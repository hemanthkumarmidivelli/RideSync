package com.ridedeck.app.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.os.Build
import androidx.core.content.ContextCompat
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.core.app.NotificationManagerCompat
import com.ridedeck.app.service.CarNotificationListener
import com.ridedeck.app.util.MUSIC_APPS
import com.ridedeck.app.util.Prefs
import com.ridedeck.app.util.isInstalled
import com.ridedeck.app.util.launchPackage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class MediaState(
    val hasAccess: Boolean = false,
    val hasSession: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val art: Bitmap? = null,
    /** True when [art] is only the player's app icon, not real album artwork. */
    val artIsPlaceholder: Boolean = false,
    val playing: Boolean = false,
    val packageName: String? = null,
    val durationMs: Long = 0,
    val positionMs: Long = 0,
    /** SystemClock.elapsedRealtime() at which [positionMs] was sampled. */
    val positionAt: Long = 0,
    val speed: Float = 1f,
)

class MediaRepository(private val context: Context) {
    var commandVersion = 0L
        private set
    private val sessions = context.getSystemService(MediaSessionManager::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)
    private val listenerComponent = ComponentName(context, CarNotificationListener::class.java)

    private val handler = Handler(Looper.getMainLooper())
    private var noisyRegistered = false
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) { commandVersion++; cancelPendingResume() }
        }
    }

    fun externalOutputDevices(): Set<Int> = runCatching {
        audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { device ->
            device.type in setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE) ||
                (Build.VERSION.SDK_INT >= 31 && device.type in setOf(AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }.map { it.id }.toSet()
    }.getOrDefault(emptySet())

    /** Apps that count as music players: the well known ones plus anything that declares itself a music app. */
    private val musicPackages: Set<String> by lazy {
        val declared = context.packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC), 0)
            .map { it.activityInfo.packageName }
        (MUSIC_APPS.map { it.packageName } + declared).toSet()
    }

    private val _state = MutableStateFlow(MediaState())
    val state: StateFlow<MediaState> = _state

    private var controller: MediaController? = null
    private var registered = false

    private val artScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var artJob: Job? = null
    // Main-thread confined: the track the cached cover belongs to, and whether its cover was already resolved.
    private var artKey: String? = null
    private var artResolvedKey: String? = null
    private var artCache: Bitmap? = null
    private var artCachePlaceholder = false

    private data class ResolvedArt(val bitmap: Bitmap?, val placeholder: Boolean)

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() = pick(activeControllers())
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { pick(it.orEmpty()) }

    private fun hasAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    private fun activeControllers(): List<MediaController> =
        try {
            sessions.getActiveSessions(listenerComponent)
        } catch (_: SecurityException) {
            emptyList()
        }

    fun start() {
        if (!noisyRegistered) noisyRegistered = runCatching {
            ContextCompat.registerReceiver(context, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        }.isSuccess
        if (!hasAccess()) {
            // Access was switched off: drop the old listener so it can be registered afresh when it comes back.
            if (registered) {
                try { sessions.removeOnActiveSessionsChangedListener(sessionsListener) } catch (_: SecurityException) {}
                controller?.unregisterCallback(callback)
                controller = null
                registered = false
            }
            clearArt()
            _state.value = MediaState(hasAccess = false)
            return
        }
        if (!registered) {
            try {
                sessions.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent)
                registered = true
            } catch (_: SecurityException) {
                return
            }
        }
        pick(activeControllers())
    }

    private fun pick(list: List<MediaController>) {
        // Only music apps count: a video, a browser or a game holding a media session is not what this screen is for.
        val music = list.filter { it.packageName in musicPackages }
        val best = music.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: music.firstOrNull()
        if (best?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = best
            best?.registerCallback(callback)
        }
        publish()
    }

    fun stop() {
        if (noisyRegistered) { runCatching { context.unregisterReceiver(noisy) }; noisyRegistered = false }
        handler.removeCallbacksAndMessages(null)
        if (registered) runCatching { sessions.removeOnActiveSessionsChangedListener(sessionsListener) }
        controller?.unregisterCallback(callback)
        controller = null
        registered = false
        clearArt()
        _state.value = MediaState()
    }

    private fun publish() {
        val c = controller
        if (c == null) {
            clearArt()
            _state.value = MediaState(hasAccess = true)
            return
        }
        if (Prefs.lastMusicApp(context) != c.packageName) Prefs.setLastMusicApp(context, c.packageName)
        val meta = c.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0
        val key = artKeyOf(c.packageName, meta, title, artist, durationMs)
        if (key != artKey) {
            artJob?.cancel()
            artJob = null
            artKey = key
            artResolvedKey = null
            artCache = null
            artCachePlaceholder = false
        }
        val resolved = artResolvedKey == key
        _state.value = MediaState(
            hasAccess = true,
            hasSession = true,
            title = title,
            artist = artist,
            art = if (resolved) artCache else null,
            // The app icon is not album artwork: it must not tint the card while the real cover loads.
            artIsPlaceholder = resolved && artCachePlaceholder,
            playing = c.playbackState?.state == PlaybackState.STATE_PLAYING,
            packageName = c.packageName,
            durationMs = durationMs,
            positionMs = c.playbackState?.position ?: 0,
            positionAt = c.playbackState?.lastPositionUpdateTime ?: 0,
            speed = c.playbackState?.playbackSpeed ?: 1f,
        )
        if (!resolved) resolveArt(meta, key)
    }

    /** Reads and downscales the cover away from the main thread; the result only lands if [key] is still current. */
    private fun resolveArt(meta: MediaMetadata?, key: String) {
        if (artJob?.isActive == true) return
        artJob = artScope.launch {
            val resolved = withContext(Dispatchers.IO) {
                runCatching {
                    val albumArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    val source = albumArt ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                        ?: return@runCatching ResolvedArt(null, false)
                    withContext(Dispatchers.Default) {
                        ResolvedArt(scaleCover(source), placeholder = albumArt == null)
                    }
                }.getOrDefault(ResolvedArt(null, false))
            }
            withContext(Dispatchers.Main) {
                if (artKey != key) return@withContext
                artCache = resolved.bitmap
                artCachePlaceholder = resolved.placeholder
                artResolvedKey = key
                _state.update { it.copy(art = resolved.bitmap, artIsPlaceholder = resolved.placeholder) }
            }
        }
    }

    private fun scaleCover(source: Bitmap): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= MAX_COVER_PX) return source
        val ratio = MAX_COVER_PX.toFloat() / longest
        val width = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val height = (source.height * ratio).roundToInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(source, width, height, true) }.getOrDefault(source)
    }

    private fun artKeyOf(
        packageName: String,
        meta: MediaMetadata?,
        title: String,
        artist: String,
        durationMs: Long,
    ): String = buildString {
        append(packageName).append('\u001f')
        append(title).append('\u001f')
        append(artist).append('\u001f')
        append(meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)).append('\u001f')
        append(durationMs).append('\u001f')
        append(meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)).append('\u001f')
        append(meta?.getString(MediaMetadata.METADATA_KEY_ART_URI)).append('\u001f')
        // Presence flags let a player add art to the same track after the first metadata event.
        append(meta?.containsKey(MediaMetadata.METADATA_KEY_ALBUM_ART)).append('\u001f')
        append(meta?.containsKey(MediaMetadata.METADATA_KEY_ART)).append('\u001f')
        append(meta?.containsKey(MediaMetadata.METADATA_KEY_DISPLAY_ICON))
    }

    private fun clearArt() {
        artJob?.cancel()
        artJob = null
        artKey = null
        artResolvedKey = null
        artCache = null
        artCachePlaceholder = false
    }

    fun togglePlay() {
        commandVersion++
        val c = controller
        if (c == null) {
            resumeLast()
            return
        }
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) dispatch(c, PlaybackState.ACTION_PAUSE) { it.pause() }
        else dispatch(c, PlaybackState.ACTION_PLAY) { it.play() }
    }

    fun play() {
        commandVersion++
        controller?.let { dispatch(it, PlaybackState.ACTION_PLAY) { controls -> controls.play() } }
    }

    private inline fun dispatch(
        target: MediaController,
        action: Long,
        command: (MediaController.TransportControls) -> Unit,
    ): Boolean {
        if (!MediaSessionActionPolicy.supports(target.playbackState?.actions ?: 0L, action)) return false
        return try {
            command(target.transportControls)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    fun pause(): Boolean {
        commandVersion++
        val c = controller ?: return false
        return dispatch(c, PlaybackState.ACTION_PAUSE) { it.pause() }
    }

    val isPlaying: Boolean get() = controller?.playbackState?.state == PlaybackState.STATE_PLAYING

    fun seekTo(ms: Long) {
        commandVersion++
        controller?.let { dispatch(it, PlaybackState.ACTION_SEEK_TO) { controls -> controls.seekTo(ms.coerceAtLeast(0)) } }
    }

    /**
     * Nothing is playing and no music app has a session: start the last one. First a plain "play" media
     * key, which wakes most players where they stopped without opening them; if no session shows up, the
     * app is launched and asked to play.
     */
    fun resumeLast() {
        commandVersion++
        val pkg = MusicResumePolicy.select(Prefs.lastMusicApp(context), musicPackages.toList(), context::isInstalled) ?: return
        sendPlayKey()
        handler.postDelayed({
            if (controller == null) {
                context.launchPackage(pkg)
                handler.postDelayed(::sendPlayKey, LAUNCH_PLAY_DELAY_MS)
            }
        }, WAKE_WAIT_MS)
    }

    fun cancelPendingResume() { handler.removeCallbacksAndMessages(null) }

    fun canResumeLast(): Boolean = MusicResumePolicy.select(Prefs.lastMusicApp(context), musicPackages.toList(), context::isInstalled) != null

    private fun sendPlayKey() {
        runCatching {
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))
        }
    }

    /** +1 after "next", -1 after "previous": which way the cover should slide when the track changes. */
    @Volatile var skipDirection = 1
        private set

    fun next(): Boolean {
        commandVersion++
        val c = controller ?: return false
        val sent = dispatch(c, PlaybackState.ACTION_SKIP_TO_NEXT) { it.skipToNext() }
        if (sent) skipDirection = 1
        return sent
    }

    fun previous(): Boolean {
        commandVersion++
        val c = controller ?: return false
        val sent = dispatch(c, PlaybackState.ACTION_SKIP_TO_PREVIOUS) { it.skipToPrevious() }
        if (sent) skipDirection = -1
        return sent
    }

    fun volumeUp() = audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
    fun volumeDown() = audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)

    private companion object {
        const val WAKE_WAIT_MS = 2500L
        const val LAUNCH_PLAY_DELAY_MS = 2500L
        /** Covers are drawn at most a few hundred pixels wide; downscale the player's bitmap before caching it. */
        const val MAX_COVER_PX = 512
    }
}
