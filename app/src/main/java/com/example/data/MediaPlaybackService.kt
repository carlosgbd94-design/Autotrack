package com.example.data

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.util.Log

class MediaPlaybackService : NotificationListenerService() {
    private var mediaSessionManager: MediaSessionManager? = null
    
    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateActiveController()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateActiveController()
        }
    }

    private var currentController: MediaController? = null

    override fun onCreate() {
        super.onCreate()
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val component = ComponentName(this, MediaPlaybackService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener({
                updateActiveController()
            }, component)
            updateActiveController()
        } catch (e: Exception) {
            Log.e("MediaPlaybackService", "Error setting active sessions listener", e)
        }
    }

    private fun updateActiveController() {
        try {
            val component = ComponentName(this, MediaPlaybackService::class.java)
            val activeControllers = mediaSessionManager?.getActiveSessions(component)
            
            // Search Spotify or YouTube Music active controllers
            var controller = activeControllers?.firstOrNull { 
                it.packageName.contains("spotify") || it.packageName.contains("youtube.music") 
            }
            if (controller == null) {
                controller = activeControllers?.firstOrNull()
            }

            if (currentController?.sessionToken != controller?.sessionToken) {
                try { currentController?.unregisterCallback(controllerCallback) } catch (e: Exception) {}
                currentController = controller
                try { currentController?.registerCallback(controllerCallback) } catch (e: Exception) {}
            }

            if (controller != null) {
                val metadata = controller.metadata
                val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Sin título"
                val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Artista desconocido"
                val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                val app = if (controller.packageName.contains("spotify")) "SPOTIFY" else "YOUTUBE MUSIC"
                MediaStateHolder.updateMedia(title, artist, isPlaying, app, controller)
            } else {
                MediaStateHolder.updateMedia("Sin reproducción", "", false, "Ninguna", null)
            }
        } catch (e: Exception) {
            Log.e("MediaPlaybackService", "Error updating media controllers", e)
        }
    }
}
