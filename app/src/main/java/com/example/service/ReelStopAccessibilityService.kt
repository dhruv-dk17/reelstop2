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
    private var lastContainerIndex: Int = -1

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

            val isScrollGesture = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED || 
                                  event.eventType == AccessibilityEvent.TYPE_VIEW_SELECTED ||
                                  event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED

            if (isScrollGesture && !isCommentOrChatSheetActive(root)) {
                val isReelContainer = isReelViewerContainerOrViewPager(event, root)
                if (isReelContainer) {
                    val now = System.currentTimeMillis()
                    val elapsedSinceLastScroll = now - lastScrollTimestamp

                    val currentIndex = extractContainerIndex(event)
                    val currentFingerprint = extractReelFingerprint(root)

                    val isIndexChanged = currentIndex != -1 && currentIndex != lastContainerIndex
                    val isFingerprintChanged = currentFingerprint.isNotEmpty() && currentFingerprint != lastReelFingerprint

                    if ((isIndexChanged || isFingerprintChanged) && elapsedSinceLastScroll >= REEL_SCROLL_DEBOUNCE_MS) {
                        if (currentIndex != -1) lastContainerIndex = currentIndex
                        if (currentFingerprint.isNotEmpty()) lastReelFingerprint = currentFingerprint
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

            val isScrollGesture = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED || 
                                  event.eventType == AccessibilityEvent.TYPE_VIEW_SELECTED ||
                                  event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED

            if (isScrollGesture && !isCommentOrChatSheetActive(root)) {
                val isReelContainer = isReelViewerContainerOrViewPager(event, root)
                if (isReelContainer) {
                    val now = System.currentTimeMillis()
                    val elapsedSinceLastScroll = now - lastScrollTimestamp

                    val currentIndex = extractContainerIndex(event)
                    val currentFingerprint = extractReelFingerprint(root)

                    val isIndexChanged = currentIndex != -1 && currentIndex != lastContainerIndex
                    val isFingerprintChanged = currentFingerprint.isNotEmpty() && currentFingerprint != lastReelFingerprint

                    if ((isIndexChanged || isFingerprintChanged) && elapsedSinceLastScroll >= REEL_SCROLL_DEBOUNCE_MS) {
                        if (currentIndex != -1) lastContainerIndex = currentIndex
                        if (currentFingerprint.isNotEmpty()) lastReelFingerprint = currentFingerprint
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

    private fun isReelViewerContainerOrViewPager(event: AccessibilityEvent, root: AccessibilityNodeInfo): Boolean {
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

        return isViewPagerInHierarchy(root)
    }

    private fun isViewPagerInHierarchy(node: AccessibilityNodeInfo?, depth: Int = 0): Boolean {
        if (node == null || depth > 5) return false
        val cls = node.className?.toString() ?: ""
        val viewId = node.viewIdResourceName ?: ""
        if (cls.contains("ViewPager2") || cls.contains("ViewPager") || viewId.contains("reel_viewer_container")) {
            return true
        }
        for (i in 0 until node.childCount) {
            if (isViewPagerInHierarchy(node.getChild(i), depth + 1)) return true
        }
        return false
    }

    private fun extractContainerIndex(event: AccessibilityEvent): Int {
        if (event.currentItemIndex != -1) return event.currentItemIndex
        if (event.fromIndex != -1) return event.fromIndex
        if (event.toIndex != -1) return event.toIndex
        return -1
    }

    private fun extractReelFingerprint(root: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        collectStableTextSignature(root, sb, maxDepth = 6, count = 0)
        val sig = sb.toString().trim()
        return if (sig.length >= 3) sig else ""
    }

    private fun collectStableTextSignature(node: AccessibilityNodeInfo?, sb: StringBuilder, maxDepth: Int, count: Int): Int {
        if (node == null || count >= 3) return count
        var currentCount = count
        val text = node.text?.toString() ?: node.contentDescription?.toString() ?: ""
        val cleanText = text.trim()

        val isDynamicText = cleanText.matches(Regex(".*\\d+.*")) ||
                cleanText.contains("comment", ignoreCase = true) ||
                cleanText.contains("like", ignoreCase = true) ||
                cleanText.contains("share", ignoreCase = true) ||
                cleanText.contains("subscrib", ignoreCase = true) ||
                cleanText.contains("follow", ignoreCase = true) ||
                cleanText.contains("tab", ignoreCase = true) ||
                cleanText.length < 3 || cleanText.length > 60

        if (!isDynamicText) {
            sb.append(cleanText).append("#")
            currentCount++
        }

        if (maxDepth > 0) {
            for (i in 0 until node.childCount) {
                if (currentCount >= 3) break
                currentCount = collectStableTextSignature(node.getChild(i), sb, maxDepth - 1, currentCount)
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
        // 1. Exclude active direct message conversations & profile editor
        if (hasAnyText(rootNode, listOf(
                "Write a message...", "Message...", "Type a message...", "Active now", "Video call", "Voice call", "Edit profile"
            ))) {
            return false
        }

        // 2. Positive full-screen Reel player or Reels tab indicators
        if (hasAnyText(rootNode, listOf(
                "Original audio", "Use audio", "Remix", "Remix this reel",
                "Watch full reel", "Reel by", "Like reel", "Comment on reel", "Audio",
                "Reels", "Reel", "Share reel", "Sponsored"
            ))) {
            return true
        }

        // 3. Fallback: Check "Reels" string node presence
        val reelsNodes = rootNode.findAccessibilityNodeInfosByText("Reels")
        if (reelsNodes.isNotEmpty()) {
            return true
        }

        return false
    }

    private fun isYouTubeShortsActive(rootNode: AccessibilityNodeInfo): Boolean {
        // 1. Exclude active search bar when not on Shorts player
        if (hasAnyText(rootNode, listOf("Search YouTube", "Search"))) {
            if (!hasAnyText(rootNode, listOf("Remix this Short", "Dislike", "Shorts", "Pause Short", "Play Short"))) {
                return false
            }
        }

        // 2. Positive Shorts Player indicators
        if (hasAnyText(rootNode, listOf(
                "Remix this Short", "Dislike this Short", "Use this sound", "Comments for Short",
                "Pause Short", "Play Short", "Shorts video", "Shorts", "Dislike", "Remix"
            ))) {
            return true
        }

        // 3. Fallback: Check "Shorts" string node presence
        val shortsNodes = rootNode.findAccessibilityNodeInfosByText("Shorts")
        if (shortsNodes.isNotEmpty()) {
            return true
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
        private const val REEL_SCROLL_DEBOUNCE_MS = 1000L
    }
}

