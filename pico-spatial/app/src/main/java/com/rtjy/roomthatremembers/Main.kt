package com.rtjy.roomthatremembers

import com.rtjy.roomthatremembers.content.StageFurnitureScene
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultStage
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope

// Stage-level scene: world-locked room + panel. The window-container path is
// head-locked on this runtime, so the stage is the correct world-anchored form.
fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultStage {
            PicoTheme {
                StageFurnitureScene()
            }
        }
    }
