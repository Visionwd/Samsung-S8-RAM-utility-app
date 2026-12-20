package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ForceStopAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: ForceStopAccessibilityService? = null

        private val packageQueue: ArrayDeque<String> = ArrayDeque()

        @Volatile
        var isProcessingQueue: Boolean = false
            private set

        @Volatile
        private var clickedForceStopForCurrent = false

        @Volatile
        private var lastActionTime = 0L

        private val mainHandler = Handler(Looper.getMainLooper())

        fun startBatchForceStop(context: Context, packages: List<String>) {
            packageQueue.clear()
            packageQueue.addAll(packages)
            if (packageQueue.isNotEmpty()) {
                isProcessingQueue = true
                openNextAppInfo(context)
            }
        }

        fun cancelBatch() {
            isProcessingQueue = false
            packageQueue.clear()
            clickedForceStopForCurrent = false
        }

        private fun openNextAppInfo(context: Context) {
            clickedForceStopForCurrent = false
            val nextPkg = packageQueue.removeFirstOrNull()
            if (nextPkg == null) {
                isProcessingQueue = false
                val launchIntent =
                    context.packageManager.getLaunchIntentForPackage(context.packageName)
                launchIntent?.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
                if (launchIntent != null) {
                    context.startActivity(launchIntent)
                }
                return
            }

            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$nextPkg")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                openNextAppInfo(context)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isProcessingQueue || event == null) return
        if (event.packageName?.toString() != "com.android.settings") return

        val now = System.currentTimeMillis()
        if (now - lastActionTime < 280L) return

        val root = rootInActiveWindow ?: return

        if (!clickedForceStopForCurrent) {
            val forceStopBtn = findClickableByText(
                root,
                listOf("Force stop", "FORCE STOP")
            )
            if (forceStopBtn != null) {
                lastActionTime = now
                if (forceStopBtn.isEnabled) {
                    clickedForceStopForCurrent = true
                    forceStopBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                } else {
                    // Already stopped — advance to the next app
                    mainHandler.postDelayed({ openNextAppInfo(this) }, 120L)
                }
            }
        } else {
            // Confirm only when an AlertDialog is present (Cancel button or android:id/button1)
            val hasCancel = findClickableByText(root, listOf("Cancel", "CANCEL")) != null
            val okById = root.findAccessibilityNodeInfosByViewId("android:id/button1")
                ?.firstOrNull { it.isClickable && it.isEnabled }
            val confirmBtn = okById ?: if (hasCancel) {
                findClickableByText(root, listOf("OK", "Force stop", "FORCE STOP"))
            } else {
                null
            }

            if (confirmBtn != null && confirmBtn.isEnabled) {
                lastActionTime = now
                confirmBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                mainHandler.postDelayed({ openNextAppInfo(this) }, 220L)
            }
        }
    }

    private fun findClickableByText(
        root: AccessibilityNodeInfo,
        texts: List<String>
    ): AccessibilityNodeInfo? {
        for (text in texts) {
            val nodes = root.findAccessibilityNodeInfosByText(text) ?: continue
            for (node in nodes) {
                if (node.isClickable) return node
                var parent = node.parent
                while (parent != null) {
                    if (parent.isClickable) return parent
                    parent = parent.parent
                }
            }
        }
        return null
    }

    override fun onInterrupt() {
        cancelBatch()
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelBatch()
        instance = null
    }
}
