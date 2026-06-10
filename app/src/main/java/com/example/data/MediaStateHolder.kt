package com.example.data

import android.media.session.MediaController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object MediaStateHolder {
    private val _trackTitle = MutableStateFlow("Sin reproducción")
    val trackTitle = _trackTitle.asStateFlow()

    private val _artist = MutableStateFlow("")
    val artist = _artist.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _sourceApp = MutableStateFlow("Ninguna")
    val sourceApp = _sourceApp.asStateFlow()

    @Volatile
    var activeController: MediaController? = null

    fun updateMedia(title: String, artistName: String, playing: Boolean, app: String, controller: MediaController?) {
        _trackTitle.value = title
        _artist.value = artistName
        _isPlaying.value = playing
        _sourceApp.value = app
        activeController = controller
    }

    fun play() {
        try {
            activeController?.transportControls?.play()
        } catch (e: Exception) {
            // ignore
        }
    }

    fun pause() {
        try {
            activeController?.transportControls?.pause()
        } catch (e: Exception) {
            // ignore
        }
    }

    fun skipToNext() {
        try {
            activeController?.transportControls?.skipToNext()
        } catch (e: Exception) {
            // ignore
        }
    }

    fun skipToPrevious() {
        try {
            activeController?.transportControls?.skipToPrevious()
        } catch (e: Exception) {
            // ignore
        }
    }
}
