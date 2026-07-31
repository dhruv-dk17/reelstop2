package com.example

import com.example.data.model.ShortFormPlatform
import com.example.tracker.TrackingManager
import com.example.tracker.TrackingState
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReelStopCoreLogicTest {

    private lateinit var trackingManager: TrackingManager
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        trackingManager = TrackingManager.getInstance(context)
    }

    @Test
    fun testInitialTrackingStateDefaults() {
        val state = trackingManager.trackingState.value
        assertNotNull("Tracking state should not be null", state)
        assertEquals("Initial streak days should start at 0", 0, state.streakDays)
        assertEquals("Initial default max reels goal should be 15", 15, state.maxReelsGoal)
        assertFalse("Initial state should not be friend locked", state.isFriendLocked)
        assertFalse("Initial state should not be strict locked", state.isStrictLockActive)
    }

    @Test
    fun testRankPointsCalculationUnderAndOverGoal() {
        // Under goal test (0 scrolls with limit 15 => 500 + 15*20 = 800 PTS)
        var state = TrackingState(totalScrollsToday = 0, maxReelsGoal = 15)
        assertFalse(state.isOverGoal)
        assertEquals(0, state.excessScrolls)
        assertEquals(800, state.rankPoints)

        // At goal test (15 scrolls with limit 15 => 500 + 0 = 500 PTS)
        state = TrackingState(totalScrollsToday = 15, maxReelsGoal = 15)
        assertFalse(state.isOverGoal)
        assertEquals(0, state.excessScrolls)
        assertEquals(500, state.rankPoints)

        // Exceeding goal test (20 scrolls with limit 15 => 5 excess scrolls => - (5 * 50) = -250 PTS penalty)
        state = TrackingState(totalScrollsToday = 20, maxReelsGoal = 15)
        assertTrue(state.isOverGoal)
        assertEquals(5, state.excessScrolls)
        assertEquals(-250, state.rankPoints)
    }

    @Test
    fun testFriendLockPinAuthorization() {
        // Activate Friend Lock
        trackingManager.setFriendLock(true, pin = "4321", friendName = "Sarah")
        var state = trackingManager.trackingState.value
        assertTrue("State should be friend locked", state.isFriendLocked)
        assertEquals("Friend lock PIN should be set to 4321", "4321", state.friendLockPin)

        // Attempt unlock with wrong PIN
        val wrongPinSuccess = trackingManager.unlockWithFriendPin("9999")
        assertFalse("Unlock with wrong PIN must fail", wrongPinSuccess)
        assertTrue("State must remain friend locked after wrong PIN", trackingManager.trackingState.value.isFriendLocked)

        // Unlock with correct PIN
        val correctPinSuccess = trackingManager.unlockWithFriendPin("4321")
        assertTrue("Unlock with correct PIN must succeed", correctPinSuccess)
        assertFalse("State must be unlocked after correct PIN", trackingManager.trackingState.value.isFriendLocked)
    }

    @Test
    fun testReelScrollIncrementsAndStateUpdate() {
        trackingManager.startSession(ShortFormPlatform.INSTAGRAM)
        val initialScrolls = trackingManager.trackingState.value.totalScrollsToday

        trackingManager.registerScrollEvent(ShortFormPlatform.INSTAGRAM)
        trackingManager.registerScrollEvent(ShortFormPlatform.INSTAGRAM)

        val updatedState = trackingManager.trackingState.value
        assertEquals("Total scrolls today should increment by 2", initialScrolls + 2, updatedState.totalScrollsToday)
    }

    @Test
    fun testMaxReelsGoalAdjustment() {
        trackingManager.setMaxReelsGoal(25)
        assertEquals(25, trackingManager.trackingState.value.maxReelsGoal)

        // Ensure negative or zero goal is coerced to at least 1
        trackingManager.setMaxReelsGoal(-10)
        assertEquals(1, trackingManager.trackingState.value.maxReelsGoal)
    }

    @Test
    fun testStrictLockoutToggle() {
        trackingManager.enableStrictLock(hours = 1)
        var state = trackingManager.trackingState.value
        assertTrue("Strict lock should be active", state.isStrictLockActive)
        assertTrue("Strict lock end time should be in the future", state.strictLockEndTimeMs > System.currentTimeMillis())

        trackingManager.disableStrictLock()
        state = trackingManager.trackingState.value
        assertFalse("Strict lock should be disabled", state.isStrictLockActive)
    }
}
