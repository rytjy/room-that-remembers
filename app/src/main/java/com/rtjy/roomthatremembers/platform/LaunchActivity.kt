package com.rtjy.roomthatremembers.platform

import android.os.Bundle
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import com.rtjy.roomthatremembers.DebugPinch

class LaunchActivity : SpatialLaunchActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Hand tracking is intentionally NOT requested: the demo runs on the
        // controller/keyboard path and requesting it pops a system privacy
        // dialog that blocks the 60s recording.
    }
}
