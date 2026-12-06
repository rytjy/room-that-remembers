package com.rtjy.roomthatremembers

import kotlinx.coroutines.flow.MutableSharedFlow

// Debug-only pinch injector: adb shell am broadcast -a com.rtjy.roomthatremembers.DEBUG_PINCH
object DebugPinch {
    val events = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    // Deterministic E2E harness: "pin:i", "replay:i", "reset".
    val commands = MutableSharedFlow<String>(extraBufferCapacity = 16)
}
