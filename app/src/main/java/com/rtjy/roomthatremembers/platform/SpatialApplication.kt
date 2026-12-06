package com.rtjy.roomthatremembers.platform

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.pico.spatial.ui.foundation.dsl.launch
import com.rtjy.roomthatremembers.DebugPinch
import com.rtjy.roomthatremembers.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)

        // Debug harness: lets the emulator exercise the pinch handler without hand hardware.
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val cmd = intent?.getStringExtra("cmd")
                if (cmd.isNullOrBlank()) DebugPinch.events.tryEmit(Unit)
                else DebugPinch.commands.tryEmit(cmd)
            }
        }
        val filter = IntentFilter("com.rtjy.roomthatremembers.DEBUG_PINCH")
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }
}
