package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

data class CompanionMediaState(
    val isActive: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val packageName: String = "",
    val isPlaying: Boolean = false
)

data class CompanionNotificationItem(
    val key: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postedAtMs: Long
)

object CompanionNotificationBridge {
    private val _mediaState = MutableStateFlow(CompanionMediaState())
    val mediaState: StateFlow<CompanionMediaState> = _mediaState.asStateFlow()

    private val _recentNotifications = MutableStateFlow<List<CompanionNotificationItem>>(emptyList())
    val recentNotifications: StateFlow<List<CompanionNotificationItem>> =
        _recentNotifications.asStateFlow()

    @Volatile
    private var activeControllerRef: WeakReference<MediaController>? = null

    internal fun updateMedia(controller: MediaController?, state: CompanionMediaState) {
        activeControllerRef = controller?.let { WeakReference(it) }
        _mediaState.value = state
    }

    internal fun pushNotification(item: CompanionNotificationItem) {
        val current = _recentNotifications.value.filterNot { it.key == item.key }
        _recentNotifications.value = (listOf(item) + current).take(10)
    }

    internal fun removeNotification(key: String) {
        _recentNotifications.value = _recentNotifications.value.filterNot { it.key == key }
    }

    fun dismissNotification(key: String) {
        removeNotification(key)
    }

    fun clearNotificationsOnly() {
        _recentNotifications.value = emptyList()
    }

    fun clearAll() {
        activeControllerRef = null
        _mediaState.value = CompanionMediaState()
        _recentNotifications.value = emptyList()
    }

    fun togglePlayPause() {
        val controller = activeControllerRef?.get() ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        runCatching {
            if (playing) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
    }

    fun skipNext() {
        val controller = activeControllerRef?.get() ?: return
        runCatching { controller.transportControls.skipToNext() }
    }

    fun skipPrevious() {
        val controller = activeControllerRef?.get() ?: return
        runCatching { controller.transportControls.skipToPrevious() }
    }
}

/**
 * Optional NotificationListenerService powering the Bottom Companion Deck's live media player
 * controls (Spotify, YouTube Music, podcasts) and subtle incoming notification ticker.
 */
class KoreNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var observedController: MediaController? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishController(observedController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishController(observedController)
        }
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectActiveController(controllers.orEmpty())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val component = ComponentName(this, KoreNotificationListenerService::class.java)
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        mediaSessionManager = manager
        if (manager != null) {
            runCatching {
                manager.addOnActiveSessionsChangedListener(sessionsListener, component)
                selectActiveController(manager.getActiveSessions(component))
            }
        }
        runCatching {
            activeNotifications?.take(5)?.forEach { sbn ->
                extractTickerItem(sbn)?.let { CompanionNotificationBridge.pushNotification(it) }
            }
        }
    }

    override fun onListenerDisconnected() {
        detachMediaObserver()
        mediaSessionManager?.let { manager ->
            runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
        }
        CompanionNotificationBridge.clearAll()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        extractTickerItem(sbn)?.let { CompanionNotificationBridge.pushNotification(it) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        CompanionNotificationBridge.removeNotification(sbn.key)
    }

    private fun extractTickerItem(sbn: StatusBarNotification): CompanionNotificationItem? {
        if (sbn.packageName == packageName) return null
        if (sbn.isOngoing) return null
        val extras = sbn.notification?.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        val appLabel = runCatching {
            val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(sbn.packageName)

        return CompanionNotificationItem(
            key = sbn.key,
            appLabel = appLabel,
            title = title.ifBlank { appLabel },
            text = text,
            postedAtMs = sbn.postTime
        )
    }

    private fun selectActiveController(controllers: List<MediaController>) {
        val preferred = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            val st = it.playbackState?.state
            st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull()

        if (observedController?.sessionToken != preferred?.sessionToken) {
            detachMediaObserver()
            observedController = preferred
            preferred?.let {
                runCatching { it.registerCallback(mediaCallback) }
            }
        }
        publishController(preferred)
    }

    private fun detachMediaObserver() {
        observedController?.let {
            runCatching { it.unregisterCallback(mediaCallback) }
        }
        observedController = null
    }

    private fun publishController(controller: MediaController?) {
        if (controller == null) {
            CompanionNotificationBridge.updateMedia(null, CompanionMediaState())
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (title.isBlank() && !isPlaying) {
            CompanionNotificationBridge.updateMedia(null, CompanionMediaState())
            return
        }
        CompanionNotificationBridge.updateMedia(
            controller = controller,
            state = CompanionMediaState(
                isActive = true,
                title = title.ifBlank { "Now Playing" },
                artist = artist,
                packageName = controller.packageName.orEmpty(),
                isPlaying = isPlaying
            )
        )
    }
}
