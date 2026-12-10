package com.ridedeck.app

import com.ridedeck.app.service.CallReplyPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallReplyPolicyTest {
    @Test
    fun limitsAutoReplyToOncePerCallerPerRide() {
        val replied = setOf("+919876543210")
        assertFalse(CallReplyPolicy.shouldAutoReply(true, true, true, "+919876543210", replied))
        assertTrue(CallReplyPolicy.shouldAutoReply(true, true, true, "+911111111111", replied))
        assertFalse(CallReplyPolicy.shouldAutoReply(false, true, true, "+911111111111", emptySet()))
        assertFalse(CallReplyPolicy.shouldAutoReply(true, false, true, "+911111111111", emptySet()))
        assertFalse(CallReplyPolicy.shouldAutoReply(true, true, false, "+911111111111", emptySet()))
    }
}
