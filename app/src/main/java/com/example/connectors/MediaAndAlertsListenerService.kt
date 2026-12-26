package com.example.connectors

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.widgets.GlanceRefreshHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NowPlayingSnapshot(
    val title: String = "Nothing playing",
    val artist: String = "Tap Play to resume",
    val album: String = "",
    val isPlaying: Boolean = false,
    val progressRatio: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val packageName: String = "",
    val hasSession: Boolean = false,
    val albumArt: Bitmap? = null,
    val playbackSpeed: Float = 1f,
    val lastUpdateRealtimeMs: Long = 0L,
) {
    fun estimatedPositionMs(nowRealtimeMs: Long = android.os.SystemClock.elapsedRealtime()): Long {
        if (!isPlaying || lastUpdateRealtimeMs <= 0L) return positionMs.coerceAtLeast(0L)
        val delta = (nowRealtimeMs - lastUpdateRealtimeMs).coerceAtLeast(0L)
        val advanced = positionMs + (delta * playbackSpeed.coerceAtLeast(0.5f)).toLong()
        return if (durationMs > 0L) advanced.coerceIn(0L, durationMs) else advanced.coerceAtLeast(0L)
    }

    fun estimatedProgressRatio(nowRealtimeMs: Long = android.os.SystemClock.elapsedRealtime()): Float {
        if (durationMs <= 0L) return progressRatio.coerceIn(0f, 1f)
        return (estimatedPositionMs(nowRealtimeMs).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun positionLabel(nowRealtimeMs: Long = android.os.SystemClock.elapsedRealtime()): String =
        formatMs(estimatedPositionMs(nowRealtimeMs))

    fun durationLabel(): String = formatMs(durationMs)

    fun sourceLabel(): String = packageName
        .substringAfterLast('.')
        .takeIf { it.isNotBlank() }
        ?.replaceFirstChar { it.uppercaseChar() }
        ?: "This phone"

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val m = totalSec / 60L
        val s = totalSec % 60L
        return String.format(java.util.Locale.US, "%d:%02d", m, s)
    }
}

/**
 * Strictly local opt-in NotificationListenerService used ONLY to read active MediaSession
 * transport metadata (Now Playing + album art) and an anonymous unread notification count.
 * Notification text/messages are NEVER stored, logged, or sent to AI.
 */
class MediaAndAlertsListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var trackedController: MediaController? = null
    private var sessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushUpdate()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushUpdate()
        }

        override fun onSessionDestroyed() {
            trackedController = null
            pushUpdate()
        }
    }

    private fun pushUpdate() {
        refreshSnapshot(applicationContext)
        serviceScope.launch {
            runCatching { GlanceRefreshHelper.updateMediaWidgets(applicationContext) }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        updateUnreadCount()
        attachSessionWatcher()
        pushUpdate()
    }

    override fun onListenerDisconnected() {
        detachSessionWatcher()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        updateUnreadCount()
        pushUpdate()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        updateUnreadCount()
        pushUpdate()
    }

    private fun updateUnreadCount() {
        runCatching {
            val active = activeNotifications.orEmpty()
            _unreadCount.value = active.count { !it.isOngoing && it.isClearable }
        }
    }

    private fun attachSessionWatcher() {
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val cn = ComponentName(this, MediaAndAlertsListenerService::class.java)
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindController(controllers?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: controllers?.firstOrNull())
            pushUpdate()
        }
        sessionListener = listener
        runCatching {
            msm.addOnActiveSessionsChangedListener(listener, cn)
            val initial = msm.getActiveSessions(cn)
            bindController(initial.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: initial.firstOrNull())
        }
    }

    private fun detachSessionWatcher() {
        runCatching { trackedController?.unregisterCallback(controllerCallback) }
        trackedController = null
        sessionListener?.let { listener ->
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            runCatching { msm?.removeOnActiveSessionsChangedListener(listener) }
        }
        sessionListener = null
    }

    private fun bindController(next: MediaController?) {
        if (trackedController?.sessionToken == next?.sessionToken) return
        runCatching { trackedController?.unregisterCallback(controllerCallback) }
        trackedController = next
        runCatching { next?.registerCallback(controllerCallback) }
    }

    companion object {
        private val _nowPlaying = MutableStateFlow(NowPlayingSnapshot())
        val nowPlaying: StateFlow<NowPlayingSnapshot> = _nowPlaying.asStateFlow()

        private val _unreadCount = MutableStateFlow(0)
        val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val cn = ComponentName(context, MediaAndAlertsListenerService::class.java).flattenToString()
            return flat.contains(cn)
        }

        private fun getActiveController(context: Context): MediaController? {
            if (!isEnabled(context)) return null
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
            val cn = ComponentName(context, MediaAndAlertsListenerService::class.java)
            val sessions = runCatching { msm.getActiveSessions(cn) }.getOrNull().orEmpty()
            return sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
        }

        fun computeClampedSeekMs(currentMs: Long, deltaMs: Long, durationMs: Long): Long {
            val target = (currentMs + deltaMs).coerceAtLeast(0L)
            return if (durationMs > 0L) target.coerceAtMost(durationMs) else target
        }

        fun computeFractionSeekMs(fraction: Float, durationMs: Long): Long {
            if (durationMs <= 0L) return 0L
            return (durationMs * fraction.coerceIn(0f, 1f)).toLong().coerceIn(0L, durationMs)
        }

        fun refreshSnapshot(context: Context) {
            if (!isEnabled(context)) {
                _nowPlaying.value = NowPlayingSnapshot()
                return
            }
            val controller = getActiveController(context)
            if (controller != null) {
                val meta = controller.metadata
                val state = controller.playbackState
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: "Audio session"
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
                        ?.takeIf { it.isNotBlank() } ?: controller.packageName.substringAfterLast('.')
                val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
                val isPlaying = state?.state == PlaybackState.STATE_PLAYING
                val duration = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
                val pos = (state?.position ?: 0L).coerceAtLeast(0L)
                val speed = (state?.playbackSpeed ?: 1f).takeIf { it > 0f } ?: 1f
                val updatedAt = (state?.lastPositionUpdateTime ?: 0L).takeIf { it > 0L }
                    ?: android.os.SystemClock.elapsedRealtime()
                val ratio = if (duration > 0L) (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
                val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                val scaledArt = rawArt?.let { src ->
                    runCatching {
                        val maxDim = 420
                        val scale = minOf(maxDim.toFloat() / src.width.coerceAtLeast(1), maxDim.toFloat() / src.height.coerceAtLeast(1), 1f)
                        val w = (src.width * scale).toInt().coerceAtLeast(1)
                        val h = (src.height * scale).toInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(src, w, h, true)
                    }.getOrNull()
                }
                _nowPlaying.value = NowPlayingSnapshot(
                    title = title,
                    artist = artist,
                    album = album,
                    isPlaying = isPlaying,
                    progressRatio = ratio,
                    positionMs = pos,
                    durationMs = duration,
                    packageName = controller.packageName,
                    hasSession = true,
                    albumArt = scaledArt,
                    playbackSpeed = speed,
                    lastUpdateRealtimeMs = updatedAt,
                )
            } else {
                _nowPlaying.value = NowPlayingSnapshot(
                    title = "No media active",
                    artist = "Play music in any app",
                    isPlaying = false,
                    progressRatio = 0f,
                    hasSession = false,
                    albumArt = null,
                )
            }
        }

        fun seekBy(context: Context, deltaMs: Long): Boolean {
            val controller = getActiveController(context) ?: return false
            val state = controller.playbackState
            val duration = (controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: _nowPlaying.value.durationMs).coerceAtLeast(0L)
            val current = _nowPlaying.value.estimatedPositionMs().takeIf { it > 0L } ?: (state?.position ?: 0L)
            val target = computeClampedSeekMs(current, deltaMs, duration)
            controller.transportControls.seekTo(target)
            _nowPlaying.value = _nowPlaying.value.copy(
                positionMs = target,
                progressRatio = if (duration > 0L) (target.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                lastUpdateRealtimeMs = android.os.SystemClock.elapsedRealtime(),
            )
            return true
        }

        fun seekToFraction(context: Context, fraction: Float): Boolean {
            val controller = getActiveController(context) ?: return false
            val duration = (controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: _nowPlaying.value.durationMs).coerceAtLeast(0L)
            if (duration <= 0L) return false
            val target = computeFractionSeekMs(fraction, duration)
            controller.transportControls.seekTo(target)
            _nowPlaying.value = _nowPlaying.value.copy(
                positionMs = target,
                progressRatio = fraction.coerceIn(0f, 1f),
                lastUpdateRealtimeMs = android.os.SystemClock.elapsedRealtime(),
            )
            return true
        }

        fun sendTransportAction(context: Context, action: String): Boolean {
            when {
                action == "rewind15" -> return seekBy(context, -15_000L)
                action == "forward15" -> return seekBy(context, 15_000L)
                action.startsWith("seek:") -> {
                    val frac = action.removePrefix("seek:").toFloatOrNull() ?: return false
                    return seekToFraction(context, frac)
                }
            }
            val controller = getActiveController(context) ?: return false
            val controls = controller.transportControls
            when (action) {
                "toggle" -> {
                    if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) controls.pause()
                    else controls.play()
                }
                "play" -> controls.play()
                "pause" -> controls.pause()
                "next" -> controls.skipToNext()
                "prev" -> controls.skipToPrevious()
                else -> return false
            }
            refreshSnapshot(context)
            return true
        }
    }
}

class MediaConnector(private val context: Context) : Connector {
    override val id = "media"
    override val name = "Media & Alerts (Local)"
    override val supportedBindings = setOf("media.now_playing", "alerts.unread_count")

    override suspend fun checkAvailability(): ConnectorStatus {
        val enabled = MediaAndAlertsListenerService.isEnabled(context)
        if (enabled) MediaAndAlertsListenerService.refreshSnapshot(context)
        val snap = MediaAndAlertsListenerService.nowPlaying.value
        return ConnectorStatus(
            id = id,
            name = name,
            description = "Universal Now Playing controls, album art & anonymous unread alert count.",
            availability = if (enabled) DataAvailability.READY else DataAvailability.NEEDS_PERMISSION,
            permissionSummary = "Opt-in Notification Access (Android Settings)",
            whatLeavesDevice = "Nothing — strictly local on device",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = if (enabled) {
                if (snap.hasSession) "${snap.title} · ${snap.artist}" else "Connected — no active playback"
            } else {
                "Enable Notification Access for live music controls"
            },
            playPolicyNote = "Never reads or stores message contents; only controls active MediaSession and shows counts.",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        if (!MediaAndAlertsListenerService.isEnabled(context)) {
            return listOf(
                BindingValue(
                    bind = "media.now_playing",
                    displayValue = "Enable access",
                    secondaryText = "Tap to allow media controls",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                ),
                BindingValue(
                    bind = "alerts.unread_count",
                    displayValue = "0",
                    numericValue = 0.0,
                    secondaryText = "Notification Access off",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                ),
            )
        }
        MediaAndAlertsListenerService.refreshSnapshot(context)
        val snap = MediaAndAlertsListenerService.nowPlaying.value
        val unread = MediaAndAlertsListenerService.unreadCount.value
        return listOf(
            BindingValue(
                bind = "media.now_playing",
                displayValue = snap.title,
                numericValue = (snap.progressRatio * 100f).toDouble(),
                secondaryText = snap.artist,
                availability = DataAvailability.READY,
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "alerts.unread_count",
                displayValue = unread.toString(),
                numericValue = unread.toDouble(),
                secondaryText = if (unread == 0) "All clear" else "$unread alerts",
                availability = DataAvailability.READY,
                updatedAtMs = now,
            ),
        )
    }

    override suspend fun act(action: String, params: Map<String, String>): Result<String> {
        val ok = MediaAndAlertsListenerService.sendTransportAction(context, action)
        return if (ok) Result.success("Media action '$action' sent")
        else Result.failure(IllegalStateException("No active media session or Notification Access off"))
    }
}
