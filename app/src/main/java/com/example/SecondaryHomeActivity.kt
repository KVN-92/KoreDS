package com.example

import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Display
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import com.example.system.ImmersiveModeController
import com.example.ui.dualscreen.DualScreenSessionBridge

/**
 * Live opaque `#000000` `CATEGORY_SECONDARY_HOME` anchor hosted on Display 1 (the secondary
 * AYN Thor AMOLED panel). Never calls `finish()`, so pressing the hardware Home button when
 * KoreDS is the default launcher reliably keeps Display 1 under KoreDS's control and pulls
 * `MainActivity` back onto Display 0 so `DualScreenController` can reattach the Companion Deck.
 */
class SecondaryHomeActivity : ComponentActivity() {

    private val sendToBackCallback: () -> Unit = {
        runOnUiThread {
            runCatching { moveTaskToBack(true) }
        }
    }

    private val applyBrightnessCallback: (Float, Float) -> Unit = { brightness, _ ->
        runOnUiThread {
            val lp = window.attributes
            if (lp.screenBrightness != brightness) {
                lp.screenBrightness = brightness
                window.attributes = lp
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val anchorView = View(this).apply {
            setBackgroundColor(Color.BLACK)
            keepScreenOn = false
        }
        setContentView(anchorView)
        applyWindowConfig()
        DualScreenSessionBridge.onSendSecondaryHomeToBack = sendToBackCallback
        DualScreenSessionBridge.onApplySecondaryWindowBrightness = applyBrightnessCallback
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyWindowConfig()
        DualScreenSessionBridge.onSecondaryHomeWoke?.invoke()
        bringMainActivityToFrontIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        DualScreenSessionBridge.isSecondaryHomeResumed = true
        DualScreenSessionBridge.onSendSecondaryHomeToBack = sendToBackCallback
        DualScreenSessionBridge.onApplySecondaryWindowBrightness = applyBrightnessCallback
        applyWindowConfig()
        DualScreenSessionBridge.onSecondaryHomeWoke?.invoke()
        bringMainActivityToFrontIfNeeded()
    }

    override fun onPause() {
        DualScreenSessionBridge.isSecondaryHomeResumed = false
        super.onPause()
    }

    override fun onDestroy() {
        DualScreenSessionBridge.isSecondaryHomeResumed = false
        if (DualScreenSessionBridge.onSendSecondaryHomeToBack === sendToBackCallback) {
            DualScreenSessionBridge.onSendSecondaryHomeToBack = null
        }
        if (DualScreenSessionBridge.onApplySecondaryWindowBrightness === applyBrightnessCallback) {
            DualScreenSessionBridge.onApplySecondaryWindowBrightness = null
        }
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            bringMainActivityToFrontIfNeeded()
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        bringMainActivityToFrontIfNeeded()
        return super.dispatchGenericMotionEvent(event)
    }

    private fun applyWindowConfig() {
        ImmersiveModeController.applyToWindow(window, true)
        val lp = window.attributes
        val brightness = DualScreenSessionBridge.latestSecondaryWindowBrightness
        if (lp.screenBrightness != brightness) {
            lp.screenBrightness = brightness
            window.attributes = lp
        }
    }

    private fun bringMainActivityToFrontIfNeeded() {
        val now = SystemClock.elapsedRealtime()
        if (!DualScreenSessionBridge.shouldBringMainToFront(nowMs = now)) {
            return
        }
        DualScreenSessionBridge.recordMainBringToFront(now)
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            putExtra(EXTRA_FROM_SECONDARY_HOME, true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
        }
        runCatching {
            val bundle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ActivityOptions.makeBasic()
                    .setLaunchDisplayId(Display.DEFAULT_DISPLAY)
                    .toBundle()
            } else {
                null
            }
            startActivity(intent, bundle)
        }.onFailure {
            runCatching { startActivity(intent) }
        }
    }

    companion object {
        const val EXTRA_FROM_SECONDARY_HOME = "com.example.extra.FROM_SECONDARY_HOME"
    }
}
