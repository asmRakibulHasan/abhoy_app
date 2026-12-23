package com.example.abhoy.fakecall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.abhoy.AbhoyApplication

class FakeCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val fakeCall = (context.applicationContext as AbhoyApplication).fakeCall
        when (intent.action) {
            ACTION_RING -> fakeCall.ring(intent.getStringExtra(EXTRA_NAME).orEmpty())
            ACTION_DECLINE -> fakeCall.end()
        }
    }

    companion object {
        const val ACTION_RING = "ring"
        const val ACTION_DECLINE = "decline"
        const val EXTRA_NAME = "name"
    }
}
