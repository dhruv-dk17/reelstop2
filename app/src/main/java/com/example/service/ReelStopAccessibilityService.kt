package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.model.ShortFormPlatform
import com.example.tracker.TrackingManager

class ReelStopAccessibilityService : AccessibilityService() {

    private lateinit var trackingManager: TrackingManager
    private var lastScrollTimestamp: Long = 0
    private var lastReelFingerprint: String = ""

    override fun onCreate() {
        super.onCreate()
        trackingManager = TrackingManager.getInstance(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString() ?: return

        // Instantly handle home screen, launcher, or non-target apps -> hide floating overlay immediately
        if (packageName != INSTAGRAM_PACKAGE && packageName != YOUTUBE_PACKAGE) {
            if (trackingManager.trackingState.value.isTrackingActive) {
                trackingManager.endSession()
            }
            return
        }

        val root = rootInActiveWindow
        if (root == null) {
            if (trackingManager.trackingState.value.isTrackingActive) {
                trackingManager.endSession()
            }
            return
        }

        when (packageName) {
            INSTAGRAM_PACKAGE -> handleInstagramEvent(event, root)
            YOUTUBE_PACKAGE -> handleYouTubeEvent(event, root)
        }
    }

    private fun handleInstagramEvent(event: AccessibilityEvent, root: AccessibilityNodeInfo) {
        val isReelsPage = isInstagramReelsActive(root)

        if (isReelsPage) {
            val state = trackingManager.trackingState.value
            if (state.isStrictLockActive && System.currentTimeMillis() < state.strictLockEndTimeMs) {
                // Strict Lock Enforcement: Immediately return home to prevent doomscrolling
                performGlobalAction(GLOBAL_ACTION_HOME)
                return
            }

            trackingManager.startSession(ShortFormPlatform.INSTAGRAM)

            if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED || event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
                if (!isCommentOrChatSheetActive(root)) {
                    val currentFingerprint = extractReelFingerprint(root)
                    val now = System.currentTimeMillis()

                    // Check if reel content actually changed AND minimum dwell interval elapsed
                    val isDifferentReel = currentFingerprint.isNotEmpty() && currentFingerprint != lastReelFingerprint
                    val isDwellTimeMet = now - lastScrollTimestamp > REEL_DWELL_MIN_MS

                    if (isDifferentReel && isDwellTimeMet) {
                        lastReelFingerprint = currentFingerprint
                        lastScrollTimestamp = now
                        trackingManager.registerScrollEvent(ShortFormPlatform.INSTAGRAM)
                    }
                }
            }
        } else {
            // Not on Reels player (e.g. DM chat list, Profile, Home feed) -> End active session immediately
            if (trackingManager.trackingState.value.activePlatform == ShortFormPlatform.INSTAGRAM) {
                trackingManager.endSession()
            }
        }
    }

    private fun handleYouTubeEvent(event: AccessibilityEvent, root: AccessibilityNodeInfo) {
        val isShortsPage = isYouTubeShortsActive(root)

        if (isShortsPage) {
            val state = trackingManager.trackingState.value
            if (state.isStrictLockActive && System.currentTimeMillis() < state.strictLockEndTimeMs) {
                // Strict Lock Enforcement: Immediately return home to prevent doomscrolling
                performGlobalAction(GLOBAL_ACTION_HOME)
                return
            }

            trackingManager.startSession(ShortFormPlatform.YOUTUBE)

            if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED || event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
                if (!isCommentOrChatSheetActive(root)) {
                    val currentFingerprint = extractReelFingerprint(root)
                    val now = System.currentTimeMillis()

                    val isDifferentReel = currentFingerprint.isNotEmpty() && currentFingerprint != lastReelFingerprint
                    val isDwellTimeMet = now - lastScrollTimestamp > REEL_DWELL_MIN_MS

                    if (isDifferentReel && isDwellTimeMet) {
                        lastReelFingerprint = currentFingerprint
                        lastScrollTimestamp = now
                        trackingManager.registerScrollEvent(ShortFormPlatform.YOUTUBE)
                    }
                }
            }
        } else {
            // Not on Shorts player (e.g. standard video, search, subscriptions) -> End session
            if (trackingManager.trackingState.value.activePlatform == ShortFormPlatform.YOUTUBE) {
                trackingManager.endSession()
            }
        }
    }

    private fun extractReelFingerprint(root: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        collectTextSignature(root, sb, maxDepth = 4, count = 0)
        val sig = sb.toString().trim()
        return if (sig.length >= 4) sig else ""
    }

    private fun collectTextSignature(node: AccessibilityNodeInfo?, sb: StringBuilder, maxDepth: Int, count: Int): Int {
        if (node == null || count >= 4) return count
        var currentCount = count
        val text = node.text?.toString() ?: node.contentDescription?.toString() ?: ""
        if (text.length in 3..40 && !text.contains("tab", ignoreCase = true) && !text.contains("Comment", ignoreCase = true) && !text.contains("Direct", ignoreCase = true)) {
            sb.append(text).append("#")
            currentCount++
        }
        if (maxDepth > 0) {
            for (i in 0 until node.childCount) {
                if (currentCount >= 4) break
                currentCount = collectTextSignature(node.getChild(i), sb, maxDepth - 1, currentCount)
            }
        }
        return currentCount
    }

    private fun isCommentOrChatSheetActive(rootNode: AccessibilityNodeInfo): Boolean {
        return hasAnyText(rootNode, listOf(
            "Add a comment...", "Add a public comment...", "Write a comment...",
            "Write a reply...", "Search chats", "Direct", "Messages", "Chats", "Search messages"
        ))
    }

    private fun isInstagramReelsActive(rootNode: AccessibilityNodeInfo): Boolean {
        // 1. Exclude DM/Chat, Profile, or Feed header screens
        if (hasAnyText(rootNode, listOf(
                "Direct", "Messages", "Chats", "Search chats", "Send separate message",
                "Active now", "Write a message...", "Call", "Video call", "Edit profile",
                "Share profile", "Saved", "Archive"
            ))) {
            return false
        }

        // 2. Check for positive full-screen Reel player indicators
        if (hasAnyText(rootNode, listOf(
                "Original audio", "Use audio", "Remix", "Remix this reel",
                "Watch full reel", "Reel by", "Like reel", "Comment on reel", "Audio"
            ))) {
            return true
        }

        // 3. Fallback: Check "Reels" string excluding bottom navigation tab items
        val reelsNodes = rootNode.findAccessibilityNodeInfosByText("Reels")
        if (reelsNodes.isNotEmpty()) {
            for (node in reelsNodes) {
                val contentDesc = node.contentDescription?.toString() ?: ""
                val className = node.className?.toString() ?: ""
                if (!contentDesc.contains("tab", ignoreCase = true) && !className.contains("Tab", ignoreCase = true)) {
                    if (isFullPlayerContainer(node)) {
                        return true
                    }
                }
            }
        }

        return false
    }

    private fun isYouTubeShortsActive(rootNode: AccessibilityNodeInfo): Boolean {
        // 1. Exclude standard YouTube pages (Subscriptions, Library, Search) unless player controls exist
        if (hasAnyText(rootNode, listOf("Subscriptions", "Library", "Search YouTube", "Up next", "Notifications", "History"))) {
            if (!hasAnyText(rootNode, listOf("Remix this Short", "Dislike this Short", "Use this sound", "Pause Short", "Play Short"))) {
                return false
            }
        }

        // 2. Positive Shorts Player indicators
        if (hasAnyText(rootNode, listOf("Remix this Short", "Dislike this Short", "Use this sound", "Comments for Short", "Pause Short", "Play Short", "Shorts video"))) {
            return true
        }

        // 3. Check "Shorts" string excluding bottom tab items
        val shortsNodes = rootNode.findAccessibilityNodeInfosByText("Shorts")
        if (shortsNodes.isNotEmpty()) {
            for (node in shortsNodes) {
                val contentDesc = node.contentDescription?.toString() ?: ""
                if (!contentDesc.contains("tab", ignoreCase = true)) {
                    if (isFullPlayerContainer(node)) {
                        return true
                    }
                }
            }
        }

        return false
    }

    private fun hasAnyText(root: AccessibilityNodeInfo, keywords: List<String>): Boolean {
        for (keyword in keywords) {
            val nodes = root.findAccessibilityNodeInfosByText(keyword)
            if (nodes.isNotEmpty()) return true
        }
        return false
    }

    private fun isFullPlayerContainer(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 5) {
            val cls = current.className?.toString() ?: ""
            if (cls.contains("ViewPager") || cls.contains("RecyclerView") || cls.contains("FrameLayout")) {
                val bounds = Rect()
                current.getBoundsInScreen(bounds)
                if (bounds.height() > 800) {
                    return true
                }
            }
            current = current.parent
            depth++
        }
        return false
    }

    override fun onInterrupt() {
        trackingManager.endSession()
    }

    companion object {
        const val INSTAGRAM_PACKAGE = "com.instagram.android"
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val REEL_DWELL_MIN_MS = 1500L
    }
}

