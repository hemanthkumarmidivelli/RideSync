package com.ridedeck.app.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat

object CallReplyPolicy {
    fun shouldAutoReply(
        enabled: Boolean,
        isRiding: Boolean,
        hasSmsPermission: Boolean,
        callerNumber: String?,
        repliedNumbers: Set<String>,
    ): Boolean {
        if (!enabled || !isRiding || !hasSmsPermission) return false
        val normalized = callerNumber?.trim().orEmpty()
        if (normalized.isEmpty()) return false
        return normalized !in repliedNumbers
    }
}

class CallReplyHelper(private val context: Context) {
    private val repliedThisRide = mutableSetOf<String>()

    fun resetRide() {
        repliedThisRide.clear()
    }

    fun maybeSendAutoReply(
        enabled: Boolean,
        isRiding: Boolean,
        callerNumber: String?,
        message: String,
    ): Boolean {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        if (!CallReplyPolicy.shouldAutoReply(enabled, isRiding, hasPerm, callerNumber, repliedThisRide)) {
            return false
        }
        val number = callerNumber!!.trim()
        val body = message.trim().ifEmpty {
            "I'm currently riding my motorcycle and will call you back when I stop safely."
        }
        return runCatching {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager?.sendTextMessage(number, null, body, null, null)
            repliedThisRide.add(number)
            true
        }.getOrDefault(false)
    }
}
