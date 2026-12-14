package com.example.applimiter

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat

/**
 * Dịch vụ trợ năng: biết app nào đang ở trên cùng, cộng dồn thời gian dùng
 * của các app bị giới hạn, và đưa về màn hình chính khi hết giờ.
 */
class LimiterService : AccessibilityService() {

    private val store by lazy { Store(this) }
    private val handler = Handler(Looper.getMainLooper())

    private var currentPkg: String? = null
    private var lastTickAt = 0L

    /** true khi màn hình đang bật và đã mở khóa. */
    private var active = true

    private var imePackages: Set<String> = emptySet()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    handler.removeCallbacks(tick)
                    accountUsage()
                    active = false
                }
                Intent.ACTION_USER_PRESENT -> {
                    active = true
                    resumeTicking()
                }
            }
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val pkg = currentPkg ?: return
            if (!active) return
            val remaining = accountUsage() ?: return

            if (remaining <= 0) {
                kick(pkg)
                return
            }

            val limitMin = store.getLimit(pkg) ?: return
            if (remaining <= WARN_MS && limitMin >= 2 && !store.wasWarned(pkg)) {
                store.markWarned(pkg)
                Notifier.warning(this@LimiterService, pkg, appLabel(pkg))
            }

            // Kiểm tra lại đúng lúc hết giờ, tối đa cách 5 giây.
            handler.postDelayed(this, remaining.coerceIn(250L, MAX_STEP_MS))
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()

        // Bàn phím và thanh thông báo không được tính là "rời app".
        val imm = getSystemService(InputMethodManager::class.java)
        imePackages = imm.enabledInputMethodList.map { it.packageName }.toSet()

        active = getSystemService(PowerManager::class.java).isInteractive
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == "com.android.systemui" || pkg in imePackages) return
        if (pkg == currentPkg) return

        handler.removeCallbacks(tick)
        accountUsage() // chốt thời gian cho app trước đó
        currentPkg = pkg
        lastTickAt = SystemClock.elapsedRealtime()

        if (store.getLimit(pkg) != null) handler.post(tick)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
        }
        super.onDestroy()
    }

    private fun resumeTicking() {
        val pkg = currentPkg ?: return
        handler.removeCallbacks(tick)
        lastTickAt = SystemClock.elapsedRealtime()
        if (store.getLimit(pkg) != null) handler.post(tick)
    }

    /**
     * Cộng thời gian đã trôi qua kể từ lần trước vào app đang mở.
     * Trả về số ms còn lại, hoặc null nếu app không bị giới hạn.
     */
    private fun accountUsage(): Long? {
        val pkg = currentPkg ?: return null
        val limitMin = store.getLimit(pkg) ?: return null
        val now = SystemClock.elapsedRealtime()
        val delta = (now - lastTickAt).coerceIn(0L, 10_000L)
        lastTickAt = now
        if (active) store.addUsedMs(pkg, delta)
        return limitMin * 60_000L - store.usedMs(pkg)
    }

    private fun kick(pkg: String) {
        currentPkg = null
        performGlobalAction(GLOBAL_ACTION_HOME)

        val name = appLabel(pkg)
        val limitMin = store.getLimit(pkg) ?: 0
        Notifier.timeUp(this, pkg, name, limitMin)
        Toast.makeText(this, "Hết giờ $name hôm nay ($limitMin phút)", Toast.LENGTH_LONG).show()
    }

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationInfo(pkg, 0).loadLabel(packageManager).toString()
    } catch (_: Exception) {
        pkg
    }

    private companion object {
        const val WARN_MS = 60_000L
        const val MAX_STEP_MS = 5_000L
    }
}
