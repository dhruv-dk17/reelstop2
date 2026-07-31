package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.model.ShortFormPlatform
import com.example.tracker.TrackingManager

class ReelStopAccessibilityService : AccessibilityService() {

    private lateinit var trackingManager: TrackingManager
    private var lastScrollTimestamp: Long = 0
    private var lastReelFingerprint: String = ""
    private var lastContainerIndex: Int = -1
    private var lastTargetAppActivityMs: Long = 0

    override fun onCreate() {
        super.onCreate()
        instance = this
        trackingManager = TrackingManager.getInstance(applicationContext)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) instance = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        try {
            val packageName = event.packageName?.toString() ?: return

            // 1. If event is from another app (Launcher, Settings, WhatsApp, Home screen, etc.)
            if (packageName != INSTAGRAM_PACKAGE && packageName != YOUTUBE_PACKAGE) {
                // Immediately end tracking session and remove floating bubble when leaving target apps
                if (trackingManager.trackingState.value.isTrackingActive) {
                    trackingManager.endSession()
                }
                return
            }

            lastTargetAppActivityMs = System.currentTimeMillis()

            val root = try {
                rootInActiveWindow
            } catch (e: Exception) {
                null
            }

            if (root == null) {
                // If window root is unavailable (e.g. transitioning to home screen or app switcher)
                if (trackingManager.trackingState.value.isTrackingActive) {
                    trackingManager.endSession()
                }
                return
            }

            when (packageName) {
                INSTAGRAM_PACKAGE -> handleInstagramEvent(event, root)
                YOUTUBE_PACKAGE -> handleYouTubeEvent(event, root)
            }
        } catch (t: Throwable) {
            Log.e("ReelStopAccessibility", "Safely caught accessibility event processing exception", t)
        }
    }

    private fun handleInstagramEvent(event: AccessibilityEvent, root: AccessibilityNodeInfo) {
        val isReelsPage = isInstagramReelsActive(root)

        if (isReelsPage) {
            val state = trackingManager.trackingState.value
            val wasActive = state.isTrackingActive
            trackingManager.startSession(ShortFormPlatform.INSTAGRAM)
            trackingManager.ensureBubbleServiceRunning()

            // If strict lockout is active, overlay shield in FloatingBubbleService covers the screen
            if (state.isStrictLockActive && System.currentTimeMillis() < state.strictLockEndTimeMs) {
                return
            }

            // Seed initial baseline when entering Reels page without triggering a scroll event
            if (!wasActive || lastReelFingerprint.isEmpty()) {
                lastReelFingerprint = extractReelIdentity(root)
                lastContainerIndex = extractContainerIndex(event)
                lastScrollTimestamp = System.currentTimeMillis()
                return
            }

            if (!isCommentOrChatSheetActive(root)) {
                processScrollEvent(event, root, ShortFormPlatform.INSTAGRAM)
            }
        } else {
            // User is in Instagram but NOT on Reels (e.g. Feed, Profile, DMs, Search)
            resetBaselineState()
            if (trackingManager.trackingState.value.isTrackingActive) {
                trackingManager.endSession()
            }
        }
    }

    private fun handleYouTubeEvent(event: AccessibilityEvent, root: AccessibilityNodeInfo) {
        val isShortsPage = isYouTubeShortsActive(root)

        if (isShortsPage) {
            val state = trackingManager.trackingState.value
            val wasActive = state.isTrackingActive
            trackingManager.startSession(ShortFormPlatform.YOUTUBE)
            trackingManager.ensureBubbleServiceRunning()

            // If strict lockout is active, overlay shield in FloatingBubbleService covers the screen
            if (state.isStrictLockActive && System.currentTimeMillis() < state.strictLockEndTimeMs) {
                return
            }

            // Seed initial baseline when entering Shorts page without triggering a scroll event
            if (!wasActive || lastReelFingerprint.isEmpty()) {
                lastReelFingerprint = extractReelIdentity(root)
                lastContainerIndex = extractContainerIndex(event)
                lastScrollTimestamp = System.currentTimeMillis()
                return
            }

            if (!isCommentOrChatSheetActive(root)) {
                processScrollEvent(event, root, ShortFormPlatform.YOUTUBE)
            }
        } else {
            // User is in YouTube but NOT on Shorts (e.g. Home feed, Search, Long video)
            resetBaselineState()
            if (trackingManager.trackingState.value.isTrackingActive) {
                trackingManager.endSession()
            }
        }
    }

    private fun resetBaselineState() {
        lastReelFingerprint = ""
        lastContainerIndex = -1
        lastScrollTimestamp = 0
    }

    private fun processScrollEvent(event: AccessibilityEvent, root: AccessibilityNodeInfo, platform: ShortFormPlatform) {
        val eventType = event.eventType
        val isScrollOrChange = eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED ||
                               eventType == AccessibilityEvent.TYPE_VIEW_SELECTED ||
                               eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED

        if (!isScrollOrChange) return

        val now = System.currentTimeMillis()
        val elapsed = now - lastScrollTimestamp

        val currentIndex = extractContainerIndex(event)
        val currentIdentity = extractReelIdentity(root)

        val isIndexChanged = currentIndex != -1 && lastContainerIndex != -1 && currentIndex != lastContainerIndex
        val isIdentityChanged = currentIdentity.isNotEmpty() && lastReelFingerprint.isNotEmpty() && currentIdentity != lastReelFingerprint
        val isSwipeGesture = eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED || eventType == AccessibilityEvent.TYPE_VIEW_SELECTED

        // If initial fingerprint was empty, seed it without incrementing
        if (lastReelFingerprint.isEmpty() && currentIdentity.isNotEmpty()) {
            lastReelFingerprint = currentIdentity
            if (currentIndex != -1) lastContainerIndex = currentIndex
            lastScrollTimestamp = now
            return
        }

        // ACCURATE SCROLL COUNTING:
        // Trigger scroll if:
        // 1. Reel identity/author/audio signature changed (100% new Reel/Short)
        // 2. ViewPager container index shifted
        // 3. Swipe gesture occurred with debounced timing
        val shouldCount = (isIdentityChanged || isIndexChanged || (isSwipeGesture && elapsed >= REEL_SCROLL_DEBOUNCE_MS))

        if (shouldCount && elapsed >= 300L) {
            if (currentIndex != -1) lastContainerIndex = currentIndex
            if (currentIdentity.isNotEmpty()) lastReelFingerprint = currentIdentity
            lastScrollTimestamp = now
            trackingManager.registerScrollEvent(platform)
        }
    }

    private fun isReelViewerContainerOrViewPager(event: AccessibilityEvent, root: AccessibilityNodeInfo): Boolean {
        try {
            val eventClass = event.className?.toString() ?: ""
            val sourceViewId = event.source?.viewIdResourceName ?: ""

            if (sourceViewId.contains("reel_viewer_container") ||
                sourceViewId.contains("reel") ||
                sourceViewId.contains("shorts") ||
                eventClass.contains("ViewPager2") ||
                eventClass.contains("ViewPager") ||
                eventClass.contains("RecyclerView")) {
                return true
            }

            val reelNodes = root.findAccessibilityNodeInfosByViewId("com.instagram.android:id/reel_viewer_container")
            if (reelNodes.isNotEmpty()) {
                return true
            }

            val shortsNodes = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/shorts_player")
            if (shortsNodes.isNotEmpty()) {
                return true
            }
        } catch (e: Exception) {
            // Ignore
        }

        return false
    }

    private fun extractContainerIndex(event: AccessibilityEvent): Int {
        if (event.currentItemIndex != -1) return event.currentItemIndex
        if (event.fromIndex != -1) return event.fromIndex
        if (event.toIndex != -1) return event.toIndex
        return -1
    }

    private fun extractReelIdentity(root: AccessibilityNodeInfo): String {
        try {
            val sb = StringBuilder()
            collectStableTokens(root, sb, depth = 0, count = 0)
            var result = sb.toString()
            if (result.isNotEmpty()) return result
            
            // Fallback: collect any significant text to form an identity signature
            val fallbackSb = StringBuilder()
            collectAllText(root, fallbackSb, 0)
            result = fallbackSb.toString()
            if (result.isNotEmpty()) return result
        } catch (e: Exception) {
            // Safe fallback
        }
        return ""
    }

    private fun collectAllText(node: AccessibilityNodeInfo?, sb: StringBuilder, count: Int): Int {
        if (node == null || count >= 5) return count
        var currentCount = count
        val text = (node.text?.toString() ?: node.contentDescription?.toString())?.trim() ?: ""
        if (text.length > 5 && !isDynamicOrGenericText(text)) {
            sb.append(text).append("|")
            currentCount++
        }
        val childCount = try { node.childCount.coerceAtMost(10) } catch (e: Exception) { 0 }
        for (i in 0 until childCount) {
            if (currentCount >= 5) break
            val child = try { node.getChild(i) } catch (e: Exception) { null }
            if (child != null) {
                currentCount = collectAllText(child, sb, currentCount)
            }
        }
        return currentCount
    }

    private fun collectStableTokens(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int, count: Int): Int {
        if (node == null || depth > 8 || count >= 3 || sb.length > 100) return count
        var currentCount = count

        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        val text = (node.text?.toString() ?: node.contentDescription?.toString())?.trim() ?: ""

        // Target specific stable identity nodes (creator handle, audio, title, caption)
        val isIdentityNode = viewId.contains("username") || viewId.contains("author") ||
                             viewId.contains("creator") || viewId.contains("title") ||
                             viewId.contains("caption") || viewId.contains("audio") ||
                             text.startsWith("@") || text.contains("Original audio", ignoreCase = true) ||
                             text.contains("Use audio", ignoreCase = true) || text.contains("Reel by", ignoreCase = true)

        if (text.length in 3..60 && isIdentityNode && !isDynamicOrGenericText(text)) {
            sb.append(text).append("#")
            currentCount++
        }

        val childCount = try { node.childCount.coerceAtMost(10) } catch (e: Exception) { 0 }
        for (i in 0 until childCount) {
            if (currentCount >= 3) break
            val child = try { node.getChild(i) } catch (e: Exception) { null }
            if (child != null) {
                currentCount = collectStableTokens(child, sb, depth + 1, currentCount)
            }
        }
        return currentCount
    }

    private fun isDynamicOrGenericText(text: String): Boolean {
        val lower = text.lowercase()
        if (lower == "like" || lower == "comment" || lower == "share" || lower == "more options" ||
            lower.contains("reply") || lower.contains("views") || lower.contains("likes") ||
            lower.matches(Regex("^[0-9:\\.]+$"))) {
            return true
        }
        return false
    }

    private fun isCommentOrChatSheetActive(rootNode: AccessibilityNodeInfo): Boolean {
        return hasAnyText(rootNode, listOf(
            "Add a comment...", "Add a public comment...", "Write a comment...",
            "Write a reply...", "Search chats", "Direct", "Messages", "Chats", "Search messages"
        ))
    }

    private fun isInstagramReelsActive(rootNode: AccessibilityNodeInfo): Boolean {
        try {
            // 1. Exclude active direct message conversations & profile editor
            if (hasAnyText(rootNode, listOf(
                    "Write a message...", "Message...", "Type a message...", "Active now", "Video call", "Voice call", "Edit profile", "Search chats", "Direct"
                ))) {
                return false
            }

            // 2. Positive full-screen Reel player indicators (Removed generic terms like 'Sponsored', 'Audio')
            if (hasAnyText(rootNode, listOf(
                    "Remix this reel", "Watch full reel", "Reel by"
                ))) {
                return true
            }

            // 3. Fallback: Check reel_viewer_container view ID
            val reelContainerNodes = try {
                rootNode.findAccessibilityNodeInfosByViewId("com.instagram.android:id/reel_viewer_container")
            } catch (e: Exception) {
                emptyList()
            }
            if (reelContainerNodes.isNotEmpty()) {
                return true
            }
        } catch (e: Exception) {
            // Safe fallback
        }

        return false
    }

    private fun isYouTubeShortsActive(rootNode: AccessibilityNodeInfo): Boolean {
        try {
            // 1. Exclude active search bar when not on Shorts player
            if (hasAnyText(rootNode, listOf("Search YouTube", "Search"))) {
                if (!hasAnyText(rootNode, listOf("Remix this Short", "Dislike", "Pause Short", "Play Short", "Comments for Short"))) {
                    return false
                }
            }

            // 2. Positive Shorts Player indicators
            if (hasAnyText(rootNode, listOf(
                    "Remix this Short", "Dislike this Short", "Use this sound", "Comments for Short",
                    "Shorts video"
                ))) {
                return true
            }

            // 3. Fallback: Check shorts_player or shorts_container view ID
            val shortsPlayerNodes = try {
                rootNode.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/shorts_player")
            } catch (e: Exception) {
                emptyList()
            }
            if (shortsPlayerNodes.isNotEmpty()) {
                return true
            }
        } catch (e: Exception) {
            // Safe fallback
        }

        return false
    }

    private fun hasAnyText(root: AccessibilityNodeInfo, keywords: List<String>): Boolean {
        try {
            for (keyword in keywords) {
                val nodes = root.findAccessibilityNodeInfosByText(keyword)
                if (nodes.isNotEmpty()) return true
            }
        } catch (e: Exception) {
            // Ignore node inspection exceptions
        }
        return false
    }

    override fun onInterrupt() {
        trackingManager.endSession()
    }

    companion object {
        var instance: ReelStopAccessibilityService? = null
        const val INSTAGRAM_PACKAGE = "com.instagram.android"
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val REEL_SCROLL_DEBOUNCE_MS = 600L
        private const val INACTIVITY_SESSION_TIMEOUT_MS = 5000L
    }
}


