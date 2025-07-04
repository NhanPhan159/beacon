package com.example.dnm_beacon.services

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import com.example.dnm_beacon.utils.DevUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MediaPlaylistService(private val context: Context) {
    private val _queue = ArrayDeque<MediaItem>()
    private val _queueFlow = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _currentItem = MutableStateFlow<MediaItem?>(null)
    private val _currentPosition = MutableStateFlow(0)
    private val _totalDuration = MutableStateFlow(0)
    private val _progress = MutableStateFlow(0f)
    private val _isPlayingFlow = MutableStateFlow(false)
    private val _playbackSpeed = MutableStateFlow(1.0f)

    val queueFlow: StateFlow<List<MediaItem>> = _queueFlow.asStateFlow()
    val currentItem: StateFlow<MediaItem?> = _currentItem.asStateFlow()
    val currentPosition: StateFlow<Int> = _currentPosition.asStateFlow()
    val totalDuration: StateFlow<Int> = _totalDuration.asStateFlow()
    val progress: StateFlow<Float> = _progress.asStateFlow()
    val isPlayingFlow: StateFlow<Boolean> = _isPlayingFlow.asStateFlow()
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()
    val queue: List<MediaItem>
        get() = _queue.toList()

    // Available speed options
    private val speedOptions = listOf(1f, 1.5f, 2.0f)
    private var currentSpeedIndex = 0

    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying: Boolean = false
    private var onStateChanged: ((isPlaying: Boolean, currentItem: MediaItem?) -> Unit)? = null
    private var progressUpdateJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    fun setOnStateChangedListener(listener: ((Boolean, MediaItem?) -> Unit)?) {
        onStateChanged = listener
    }

    fun addToQueue(item: MediaItem) {
        if (_queue.any { it.id == item.id && it.url == item.url }) {
            Log.d("MediaPlaylistService", "Skipped duplicate item: ${item.name} (${item.id})")
            return
        }
        when (_queue.size) {
            0, 1 -> {
                _queue.add(item)
            }
            2 -> {
                // Replace the second item
                _queue.removeLast()
                _queue.add(item)
            }
        }
        _queueFlow.value = _queue.toList()
        Log.d("MediaPlaylistService", "Queue after addToQueue: $_queue")
        if (!isPlaying) {
            playNext()
        }
    }

    fun addAllToQueue(items: List<MediaItem>) {
        items.forEach { item -> addToQueue(item) }
    }

    fun clearQueue() {
        _queue.clear()
        _queueFlow.value = _queue.toList()
        _currentItem.value = null
        Log.d("MediaPlaylistService", "Queue after clearQueue: $_queue")
        stop()
    }

    fun stop() {
        stopProgressTracking()
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        isPlaying = false
        _isPlayingFlow.value = false
        _currentItem.value = null
        _currentPosition.value = 0
        _totalDuration.value = 0
        _progress.value = 0f
        onStateChanged?.invoke(false, null)
    }

    private fun startProgressTracking() {
        stopProgressTracking()
        progressUpdateJob =
                serviceScope.launch {
                    while (isPlaying && mediaPlayer != null) {
                        try {
                            val currentPos = mediaPlayer?.currentPosition ?: 0
                            val duration = mediaPlayer?.duration ?: 0

                            _currentPosition.value = currentPos
                            _totalDuration.value = duration
                            _progress.value =
                                    if (duration > 0) currentPos.toFloat() / duration.toFloat()
                                    else 0f

                            delay(1000) // Update every 100ms
                        } catch (e: Exception) {
                            Log.e("MediaPlaylistService", "Error updating progress: ${e.message}")
                            break
                        }
                    }
                }
    }

    private fun stopProgressTracking() {
        progressUpdateJob?.cancel()
        progressUpdateJob = null
    }

    private fun playNext() {
        val nextItem = _queue.firstOrNull()
        Log.d("MediaPlaylistService", "Starting to play: ${nextItem?.name} - ${nextItem?.url}")
        if (nextItem != null) {
            try {
                mediaPlayer?.release()
                val mp = MediaPlayer()
                mp.setDataSource(nextItem.url)
                mp.setOnPreparedListener { player ->
                    // Apply current speed when player is prepared
                    applyCurrentSpeedToPlayer(player)

                    isPlaying = true
                    _isPlayingFlow.value = true
                    _currentItem.value = nextItem
                    player.start()
                    startProgressTracking()
                    onStateChanged?.invoke(true, nextItem)
                }
                mp.setOnCompletionListener {
                    stopProgressTracking()
                    isPlaying = false
                    _isPlayingFlow.value = false
                    _currentItem.value = null
                    _currentPosition.value = 0
                    _totalDuration.value = 0
                    _progress.value = 0f
                    onStateChanged?.invoke(false, nextItem)
                    _queue.removeFirstOrNull()
                    _queueFlow.value = _queue.toList()
                    Log.d("MediaPlaylistService", "Item finished, queue after removal: $_queue")
                    playNext()
                }
                mp.setOnErrorListener { _, _, _ ->
                    stopProgressTracking()
                    isPlaying = false
                    _isPlayingFlow.value = false
                    _currentItem.value = null
                    _currentPosition.value = 0
                    _totalDuration.value = 0
                    _progress.value = 0f
                    onStateChanged?.invoke(false, nextItem)
                    _queue.removeFirstOrNull()
                    _queueFlow.value = _queue.toList()
                    Log.d("MediaPlaylistService", "Item error, queue after removal: $_queue")
                    playNext()
                    true
                }
                mp.prepareAsync()
                mediaPlayer = mp
            } catch (e: Exception) {
                e.printStackTrace()
                stopProgressTracking()
                isPlaying = false
                _isPlayingFlow.value = false
                _currentItem.value = null
                _currentPosition.value = 0
                _totalDuration.value = 0
                _progress.value = 0f
                onStateChanged?.invoke(false, nextItem)
                _queue.removeFirstOrNull()
                _queueFlow.value = _queue.toList()
                Log.d("MediaPlaylistService", "Item exception, queue after removal: $_queue")
                playNext()
            }
        } else {
            stopProgressTracking()
            isPlaying = false
            _isPlayingFlow.value = false
            _currentItem.value = null
            _currentPosition.value = 0
            _totalDuration.value = 0
            _progress.value = 0f
            onStateChanged?.invoke(false, null)
        }
    }

    fun isPlaying(): Boolean = isPlaying
    fun getCurrentItem(): MediaItem? = queue.firstOrNull()

    fun pause() {
        if (isPlaying && mediaPlayer != null) {
            try {
                mediaPlayer?.pause()
                isPlaying = false
                _isPlayingFlow.value = false
                stopProgressTracking()
                onStateChanged?.invoke(false, _currentItem.value)
                Log.d("MediaPlaylistService", "Paused playback")
            } catch (e: Exception) {
                Log.e("MediaPlaylistService", "Error pausing playback: ${e.message}")
            }
        }
    }

    fun resume() {
        if (!isPlaying && mediaPlayer != null) {
            try {
                mediaPlayer?.start()
                isPlaying = true
                _isPlayingFlow.value = true
                startProgressTracking()
                onStateChanged?.invoke(true, _currentItem.value)
                Log.d("MediaPlaylistService", "Resumed playback")
            } catch (e: Exception) {
                Log.e("MediaPlaylistService", "Error resuming playback: ${e.message}")
            }
        }
    }

    fun togglePlayPause() {
        if (isPlaying) {
            pause()
        } else {
            resume()
        }
    }

    fun skipToNext() {
        Log.d("MediaPlaylistService", "Skipping to next item")

        // Check if there's anything to skip
        if (_queue.isEmpty()) {
            Log.d("MediaPlaylistService", "No items in queue to skip")
            return
        }

        // Stop current playback
        stopProgressTracking()
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        isPlaying = false
        _isPlayingFlow.value = false
        _currentItem.value = null
        _currentPosition.value = 0
        _totalDuration.value = 0
        _progress.value = 0f

        // Remove current item from queue
        val skippedItem = _queue.removeFirstOrNull()
        _queueFlow.value = _queue.toList()
        Log.d(
                "MediaPlaylistService",
                "Skipped item: ${skippedItem?.name}, queue after skip: $_queue"
        )

        // Start playing next item if available
        if (_queue.isNotEmpty()) {
            playNext()
        } else {
            Log.d("MediaPlaylistService", "No more items in queue after skip")
            onStateChanged?.invoke(false, null)
        }
    }

    fun restartCurrent() {
        Log.d("MediaPlaylistService", "Restarting current item")

        if (_currentItem.value != null) {
            // Stop current playback
            stopProgressTracking()
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            isPlaying = false
            _isPlayingFlow.value = false
            _currentPosition.value = 0
            _totalDuration.value = 0
            _progress.value = 0f

            // Restart the current item
            playNext()
        } else {
            Log.d("MediaPlaylistService", "No current item to restart")
        }
    }

    fun release() {
        stopProgressTracking()
        serviceScope.cancel()
        mediaPlayer?.release()
        mediaPlayer = null
        isPlaying = false
        _isPlayingFlow.value = false
        _currentItem.value = null
        _currentPosition.value = 0
        _totalDuration.value = 0
        _progress.value = 0f
    }

    fun playImmediately(item: MediaItem) {
        DevUtils.logD("MediaPlaylistService", "Playing immediately: ${item.name} (${item.id})")
        clearQueue()
        _queue.add(item)
        _queueFlow.value = _queue.toList()
        playNext()
    }

    fun playImmediatelyWithPosition(item: MediaItem, positionMs: Int) {
        DevUtils.logD(
                "MediaPlaylistService",
                "Playing immediately with position: ${item.name} (${item.id}) at ${positionMs}ms"
        )
        clearQueue()
        _queue.add(item)
        _queueFlow.value = _queue.toList()
        playNextWithPosition(positionMs)
    }

    private fun playNextWithPosition(positionMs: Int) {
        val nextItem = _queue.firstOrNull()
        Log.d(
                "MediaPlaylistService",
                "Starting to play with position: ${nextItem?.name} - ${nextItem?.url} at ${positionMs}ms"
        )
        if (nextItem != null) {
            try {
                mediaPlayer?.release()
                val mp = MediaPlayer()
                mp.setDataSource(nextItem.url)
                mp.setOnPreparedListener { player ->
                    // Apply current speed when player is prepared
                    applyCurrentSpeedToPlayer(player)

                    // Seek to the specified position
                    try {
                        player.seekTo(positionMs)
                        _currentPosition.value = positionMs
                        Log.d("MediaPlaylistService", "Seeked to position: ${positionMs}ms")
                    } catch (e: Exception) {
                        Log.e("MediaPlaylistService", "Error seeking to position: ${e.message}")
                    }

                    isPlaying = true
                    _isPlayingFlow.value = true
                    _currentItem.value = nextItem
                    player.start()
                    startProgressTracking()
                    onStateChanged?.invoke(true, nextItem)
                }
                mp.setOnCompletionListener {
                    stopProgressTracking()
                    isPlaying = false
                    _isPlayingFlow.value = false
                    _currentItem.value = null
                    _currentPosition.value = 0
                    _totalDuration.value = 0
                    _progress.value = 0f
                    onStateChanged?.invoke(false, nextItem)
                    _queue.removeFirstOrNull()
                    _queueFlow.value = _queue.toList()
                    Log.d("MediaPlaylistService", "Item finished, queue after removal: $_queue")
                    playNext()
                }
                mp.setOnErrorListener { _, _, _ ->
                    stopProgressTracking()
                    isPlaying = false
                    _isPlayingFlow.value = false
                    _currentItem.value = null
                    _currentPosition.value = 0
                    _totalDuration.value = 0
                    _progress.value = 0f
                    onStateChanged?.invoke(false, nextItem)
                    _queue.removeFirstOrNull()
                    _queueFlow.value = _queue.toList()
                    Log.d("MediaPlaylistService", "Item error, queue after removal: $_queue")
                    playNext()
                    true
                }
                mp.prepareAsync()
                mediaPlayer = mp
            } catch (e: Exception) {
                e.printStackTrace()
                stopProgressTracking()
                isPlaying = false
                _isPlayingFlow.value = false
                _currentItem.value = null
                _currentPosition.value = 0
                _totalDuration.value = 0
                _progress.value = 0f
                onStateChanged?.invoke(false, nextItem)
                _queue.removeFirstOrNull()
                _queueFlow.value = _queue.toList()
                Log.d("MediaPlaylistService", "Item exception, queue after removal: $_queue")
                playNext()
            }
        } else {
            stopProgressTracking()
            isPlaying = false
            _isPlayingFlow.value = false
            _currentItem.value = null
            _currentPosition.value = 0
            _totalDuration.value = 0
            _progress.value = 0f
            onStateChanged?.invoke(false, null)
        }
    }

    // Utility functions for time formatting
    fun getCurrentPositionFormatted(): String {
        val position = _currentPosition.value
        return formatTime(position)
    }

    fun getTotalDurationFormatted(): String {
        val duration = _totalDuration.value
        return formatTime(duration)
    }

    private fun formatTime(timeInMs: Int): String {
        val seconds = timeInMs / 1000
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return "${minutes}:${remainingSeconds.toString().padStart(2, '0')}"
    }

    // Seek functionality
    fun seekTo(positionMs: Int) {
        mediaPlayer?.let { player ->
            if (player.isPlaying || isPlaying) {
                try {
                    player.seekTo(positionMs)
                    _currentPosition.value = positionMs
                } catch (e: Exception) {
                    Log.e("MediaPlaylistService", "Error seeking to position: ${e.message}")
                }
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        if (speed in speedOptions) {
            _playbackSpeed.value = speed
            currentSpeedIndex = speedOptions.indexOf(speed)

            // Apply speed to current MediaPlayer if available
            mediaPlayer?.let { player ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val params = PlaybackParams()
                        params.speed = speed
                        player.playbackParams = params
                        if (!isPlaying) {
                            player.pause()
                        }
                        Log.d("MediaPlaylistService", "Playback speed set to ${speed}x")
                    } else {}
                } catch (e: Exception) {
                    Log.e("MediaPlaylistService", "Error setting playback speed: ${e.message}")
                }
            }
        }
    }

    fun cyclePlaybackSpeed() {
        currentSpeedIndex = (currentSpeedIndex + 1) % speedOptions.size
        setPlaybackSpeed(speedOptions[currentSpeedIndex])
    }

    fun getPlaybackSpeedText(): String {
        return "${_playbackSpeed.value}x"
    }

    private fun applyCurrentSpeedToPlayer(player: MediaPlayer) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val params = PlaybackParams()
                params.speed = _playbackSpeed.value
                player.playbackParams = params
            }
        } catch (e: Exception) {
            Log.e("MediaPlaylistService", "Error applying speed to player: ${e.message}")
        }
    }
}
