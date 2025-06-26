package com.example.dnm_beacon.services

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaPlaylistService(private val context: Context) {
    private val _queue = ArrayDeque<MediaItem>()
    private val _queueFlow = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _currentItem = MutableStateFlow<MediaItem?>(null)

    val queueFlow: StateFlow<List<MediaItem>> = _queueFlow.asStateFlow()
    val currentItem: StateFlow<MediaItem?> = _currentItem.asStateFlow()
    val queue: List<MediaItem> get() = _queue.toList()

    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying: Boolean = false
    private var onStateChanged: ((isPlaying: Boolean, currentItem: MediaItem?) -> Unit)? = null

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
        items.forEach { item ->
            addToQueue(item)
        }
    }

    fun clearQueue() {
        _queue.clear()
        _queueFlow.value = _queue.toList()
        _currentItem.value = null
        Log.d("MediaPlaylistService", "Queue after clearQueue: $_queue")
        stop()
    }

    fun stop() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        isPlaying = false
        _currentItem.value = null
        onStateChanged?.invoke(false, null)
    }

    private fun playNext() {
        val nextItem = _queue.firstOrNull()
        Log.d("MediaPlaylistService", "Starting to play: ${nextItem?.name}")
        if (nextItem != null) {
            try {
                mediaPlayer?.release()
                val mp = MediaPlayer()
                mp.setDataSource(nextItem.url)
                mp.setOnPreparedListener { player ->
                    isPlaying = true
                    _currentItem.value = nextItem
                    player.start()
                    onStateChanged?.invoke(true, nextItem)
                }
                mp.setOnCompletionListener {
                    isPlaying = false
                    _currentItem.value = null
                    onStateChanged?.invoke(false, nextItem)
                    _queue.removeFirstOrNull()
                    _queueFlow.value = _queue.toList()
                    Log.d("MediaPlaylistService", "Item finished, queue after removal: $_queue")
                    playNext()
                }
                mp.setOnErrorListener { _, _, _ ->
                    isPlaying = false
                    _currentItem.value = null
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
                isPlaying = false
                _currentItem.value = null
                onStateChanged?.invoke(false, nextItem)
                _queue.removeFirstOrNull()
                _queueFlow.value = _queue.toList()
                Log.d("MediaPlaylistService", "Item exception, queue after removal: $_queue")
                playNext()
            }
        } else {
            isPlaying = false
            _currentItem.value = null
            onStateChanged?.invoke(false, null)
        }
    }

    fun isPlaying(): Boolean = isPlaying
    fun getCurrentItem(): MediaItem? = queue.firstOrNull()

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
        isPlaying = false
        _currentItem.value = null
    }
}