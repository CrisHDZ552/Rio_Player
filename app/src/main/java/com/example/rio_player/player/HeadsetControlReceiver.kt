package com.example.rio_player.player

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent

class HeadsetControlReceiver(
    private val onPlayPause: () -> Unit,
    private val onNext: () -> Unit,
    private val onPrevious: () -> Unit,
    private val onHeadphonesDisconnected: () -> Unit
) : BroadcastReceiver() {

    companion object {
        private var clickCount = 0
        private val handler = Handler(Looper.getMainLooper())
        private var pendingRunnable: Runnable? = null
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
            AudioManager.ACTION_AUDIO_BECOMING_NOISY,
            BluetoothDevice.ACTION_ACL_DISCONNECTED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                // Auto-pause with smooth fade out when headphones or Bluetooth audio disconnects
                onHeadphonesDisconnected()
            }
            Intent.ACTION_MEDIA_BUTTON -> {
                val keyEvent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                }

                if (keyEvent != null && keyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_NEXT,
                        KeyEvent.KEYCODE_MEDIA_SKIP_FORWARD,
                        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                        KeyEvent.KEYCODE_NAVIGATE_NEXT -> {
                            cancelPendingClick()
                            onNext()
                        }
                        KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                        KeyEvent.KEYCODE_MEDIA_SKIP_BACKWARD,
                        KeyEvent.KEYCODE_MEDIA_REWIND,
                        KeyEvent.KEYCODE_NAVIGATE_PREVIOUS -> {
                            cancelPendingClick()
                            onPrevious()
                        }
                        KeyEvent.KEYCODE_HEADSETHOOK,
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        KeyEvent.KEYCODE_MEDIA_PLAY,
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            handleMultiClick()
                        }
                    }
                }
            }
        }
    }

    private fun handleMultiClick() {
        clickCount++
        cancelPendingClick()

        val runnable = Runnable {
            when (clickCount) {
                1 -> onPlayPause()
                2 -> onNext()
                3 -> onPrevious()
                else -> onNext()
            }
            clickCount = 0
        }
        pendingRunnable = runnable
        handler.postDelayed(runnable, 350L)
    }

    private fun cancelPendingClick() {
        pendingRunnable?.let { handler.removeCallbacks(it) }
        pendingRunnable = null
    }
}
