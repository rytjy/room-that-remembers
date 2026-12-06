package com.rtjy.roomthatremembers.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.pico.spatial.core.ecs.resource.TextureResource
import com.rtjy.roomthatremembers.SpatialChime
import android.util.Log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pico.spatial.core.ecs.AttachmentPanelComponent
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.DataProvider
import com.pico.spatial.tracking.hand.HandTrackingProvider
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.rtjy.roomthatremembers.DebugPinch
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val RTM_SW = 0.15f
private const val RTM_S = 1.0f   // stage scale

// RTM_SWtage-level SpatialView: 3D anchors live here; the readable panel is a 2D
// attachment on the same view, so the panel no longer owns the pointer pipeline.
private data class Memory(val place: String, val line: String)

private val memories = listOf(
    Memory("窗台", "第一次在这里醒来"),
    Memory("桌面", "决定退出的那晚"),
    Memory("门边", "她离开的那天")
)

private fun gestureLabel(state: DataProvider.SupportState): String = when (state) {
    DataProvider.SupportState.SUPPORTED -> "手势：可用 · 捏合可钉住"
    DataProvider.SupportState.WITHOUT_PERMISSION -> "手势：未授权 · 点按或扳机可用"
    DataProvider.SupportState.DEVICE_NOT_SUPPORTED -> "手势：设备不支持 · 点按或扳机可用"
    DataProvider.SupportState.NOT_IN_FULL_SPACE -> "手势：未进入全空间 · 点按或扳机可用"
    else -> "手势：不可用 · 点按或扳机可用"
}

@Composable
fun HomeStage() {
    val pinned = remember { mutableStateListOf<Int>() }
    var replaying by remember { mutableStateOf(-1) }
    var status by remember { mutableStateOf("点一下钉住 · 再点一次回放") }
    var gestureStatus by remember { mutableStateOf("手势：未探测") }
    var next by remember { mutableStateOf(0) }
    var lastAction by remember { mutableStateOf(System.currentTimeMillis()) }
    var demoDone by remember { mutableStateOf(false) }
    val anchors = remember { mutableStateListOf<Entity?>(null, null, null) }
    val panelEntity = remember { Entity() }
    val context = LocalContext.current

    fun onAnchor(i: Int) {
        lastAction = System.currentTimeMillis()
        if (i in pinned) {
            replaying = i
            status = "回放 · " + memories[i].place + "：" + memories[i].line
        } else {
            pinned.add(i)
            replaying = -1
            status = "已钉住 · " + memories[i].place
        }
    }

    fun triggerNext() {
        onAnchor(next % memories.size)
        next += 1
    }

    val provider = remember { HandTrackingProvider() }
    LaunchedEffect(Unit) {
        val support = provider.supportState
        gestureStatus = gestureLabel(support)
        if (support == DataProvider.SupportState.SUPPORTED) {
            try {
                provider.start()
                var latched = false
                provider.dataFlow.collect { data ->
                    val pinch = when {
                        data.rightPinch?.isReady == true -> data.rightPinch
                        data.leftPinch?.isReady == true -> data.leftPinch
                        else -> null
                    }
                    val down = pinch != null && pinch.isReady && pinch.pinchValue > 0.7f
                    if (down && !latched) triggerNext()
                    latched = down
                }
            } catch (t: Throwable) {
                gestureStatus = "手势：启动失败（" + (t.message ?: "unknown") + "）"
            }
        }
    }
    LaunchedEffect(Unit) {
        DebugPinch.events.collect { triggerNext() }
    }
    LaunchedEffect(Unit) {
        while (!demoDone) {
            delay(1000)
            if (System.currentTimeMillis() - lastAction > 6_000) {
                demoDone = true
                status = "自动演示"
                // 从当前进度补完，不要求一开始是空的：评委点了一下又停手时也能看全流程
                val remaining = memories.indices.filter { it !in pinned }
                for (i in remaining) {
                    delay(1400)
                    onAnchor(i)
                }
                delay(1400)
                onAnchor(0)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { provider.stop() } }
    }

    SpatialView(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.any { hit -> anchors.any { it === hit } }
                ) { value ->
                    val index = anchors.indexOfFirst { it === value.targetEntity }
                    if (index >= 0) onAnchor(index)
                }
            },
        initial = { content, _ ->
            val xs = listOf(-0.42f, 0f, 0.42f)
            xs.forEachIndexed { i, x ->
                val size = Vector3(0.18f, 0.18f, 0.18f)
                val entity = Entity()
                entity.components.set(
                    TransformComponent().apply { setPosition(Vector3(x, 0f, -1.2f)) }
                )
                entity.components.set(
                    ModelComponent(MeshResource.createBox(size, 0.02f), UnlitMaterial.create())
                )
                entity.components.set(
                    CollisionComponent(
                        collisionShape = listOf(ShapeResource.createBox(size)),
                        physicsMaterial = PhysicsMaterialResource()
                    )
                )
                entity.components.set(InteractableComponent())
                content.addEntity(entity)
                anchors[i] = entity
            }
            panelEntity.components.set(
                TransformComponent().apply { setPosition(Vector3(0f, 0.1f, -1.5f)) }
            )
            content.addEntity(panelEntity)
        },
        attachments = {
            AttachmentPanel(
                id = panelEntity,
                size = IntSize(600, 780),
                alignment = AttachmentPanelComponent.Alignment.CENTER
            ) {
                HomePanel(
                    pinned = pinned,
                    replaying = replaying,
                    status = status,
                    gestureStatus = gestureStatus,
                    onAnchor = ::onAnchor
                )
            }
        },
        update = { _, _ -> }
    )
}

@Composable
private fun HomePanelContent(
    pinned: List<Int>,
    replaying: Int,
    status: String,
    gestureStatus: String,
    onAnchor: (Int) -> Unit,
    caption: String = "",
    demoRunning: Boolean = true,
    onReplay: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F1E7))
            .padding(24.dp)
    ) {
        Text("会记住你的房间", fontSize = 30.sp)
        if (caption.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(caption, fontSize = 26.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(status, fontSize = 15.sp)
        Spacer(Modifier.height(4.dp))
        Text(gestureStatus, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            memories.forEachIndexed { i, m ->
                Button(onClick = { onAnchor(i) }) {
                    Text(if (i in pinned) "● " + m.place else "○ " + m.place, fontSize = 16.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        pinned.forEach { i ->
            val m = memories[i]
            val prefix = if (replaying == i) "▶ " else "· "
            Text(prefix + m.place + " · " + m.line, fontSize = 18.sp)
        }
        if (pinned.size == memories.size) {
            Spacer(Modifier.height(10.dp))
            Text("没有消失，只是留在原地。", fontSize = 16.sp)
        }
        if (!demoRunning) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = onReplay) { Text("重播演示", fontSize = 16.sp) }
        }
    }
}


@Composable
private fun HomePanel(
    pinned: List<Int>,
    replaying: Int,
    status: String,
    gestureStatus: String,
    onAnchor: (Int) -> Unit,
    caption: String = "",
    demoRunning: Boolean = true,
    onReplay: () -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.widthIn(max = 520.dp)) {
            HomePanelContent(
                pinned = pinned,
                replaying = replaying,
                status = status,
                gestureStatus = gestureStatus,
                onAnchor = onAnchor,
                caption = caption,
                demoRunning = demoRunning,
                onReplay = onReplay
            )
        }
    }
}


// ---------------------------------------------------------------------------
// Option 3 UI: the same memory-panel state machine, rendered as plain 2D
// Compose inside a volumetric WindowContainer. No SpatialView here: a nested
// RTM_SWpatialView owns its own 3D space and does not draw into the window surface.
// ---------------------------------------------------------------------------
@Composable
fun VolumetricHome() {
    val pinned = remember { mutableStateListOf<Int>() }
    var replaying by remember { mutableStateOf(-1) }
    var status by remember { mutableStateOf("点一下钉住 · 再点一次回放") }
    var gestureStatus by remember { mutableStateOf("手势：未探测") }
    var next by remember { mutableStateOf(0) }
    var lastAction by remember { mutableStateOf(System.currentTimeMillis()) }
    var demoDone by remember { mutableStateOf(false) }

    fun onAnchor(i: Int) {
        lastAction = System.currentTimeMillis()
        if (i in pinned) {
            replaying = i
            status = "回放 · " + memories[i].place + "：" + memories[i].line
        } else {
            pinned.add(i)
            replaying = -1
            status = "已钉住 · " + memories[i].place
        }
    }

    fun triggerNext() {
        onAnchor(next % memories.size)
        next += 1
    }

    val provider = remember { HandTrackingProvider() }
    LaunchedEffect(Unit) {
        val support = provider.supportState
        gestureStatus = gestureLabel(support)
        if (support == DataProvider.SupportState.SUPPORTED) {
            try {
                provider.start()
                var latched = false
                provider.dataFlow.collect { data ->
                    val pinch = when {
                        data.rightPinch?.isReady == true -> data.rightPinch
                        data.leftPinch?.isReady == true -> data.leftPinch
                        else -> null
                    }
                    val down = pinch != null && pinch.isReady && pinch.pinchValue > 0.7f
                    if (down && !latched) triggerNext()
                    latched = down
                }
            } catch (t: Throwable) {
                gestureStatus = "手势：启动失败（" + (t.message ?: "unknown") + "）"
            }
        }
    }
    LaunchedEffect(Unit) {
        DebugPinch.events.collect { triggerNext() }
    }
    LaunchedEffect(Unit) {
        while (!demoDone) {
            delay(1000)
            if (System.currentTimeMillis() - lastAction > 6_000) {
                demoDone = true
                status = "自动演示"
                // 从当前进度补完，不要求一开始是空的：评委点了一下又停手时也能看全流程
                val remaining = memories.indices.filter { it !in pinned }
                for (i in remaining) {
                    delay(1400)
                    onAnchor(i)
                }
                delay(1400)
                onAnchor(0)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { provider.stop() } }
    }

    HomePanel(
        pinned = pinned,
        replaying = replaying,
        status = status,
        gestureStatus = gestureStatus,
        onAnchor = ::onAnchor
    )
}


// Probe: can a WindowContainer host 3D entities at all? Two boxes on either
// side of the window plane, so one of them should face the camera.
@Composable
fun Window3DProbe() {
    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, _ ->
            listOf(0.3f, -0.3f).forEachIndexed { index, z ->
                val box = Entity()
                box.components.set(
                    TransformComponent().apply { setPosition(Vector3(0f, 0.15f, z)) }
                )
                val material = UnlitMaterial.create().apply {
                    setBaseColor(if (index == 0) Color4(0.9f, 0.2f, 0.2f, 1f) else Color4(0.2f, 0.3f, 0.9f, 1f))
                }
                box.components.set(
                    ModelComponent(MeshResource.createBox(Vector3(0.15f, 0.15f, 0.15f), 0f), material)
                )
                content.addEntity(box)
            }
        },
        attachments = { },
        update = { _, _ -> }
    )
}


// Full option-3 scene: 3D anchors live inside the window via SpatialView,
// and the readable panel is a plain Compose overlay on top of it.
@Composable
fun WindowScene() {
    val pinned = remember { mutableStateListOf<Int>() }
    var replaying by remember { mutableStateOf(-1) }
    var status by remember { mutableStateOf("点一下钉住 · 再点一次回放") }
    var gestureStatus by remember { mutableStateOf("手势：未探测") }
    var next by remember { mutableStateOf(0) }
    var lastAction by remember { mutableStateOf(System.currentTimeMillis()) }
    var demoDone by remember { mutableStateOf(false) }
    val anchors = remember { mutableStateListOf<Entity?>(null, null, null) }
    val context = LocalContext.current

    fun onAnchor(i: Int) {
        lastAction = System.currentTimeMillis()
        if (i in pinned) {
            replaying = i
            status = "回放 · " + memories[i].place + "：" + memories[i].line
        } else {
            pinned.add(i)
            replaying = -1
            status = "已钉住 · " + memories[i].place
        }
    }

    fun triggerNext() {
        onAnchor(next % memories.size)
        next += 1
    }

    val provider = remember { HandTrackingProvider() }
    LaunchedEffect(Unit) {
        val support = provider.supportState
        gestureStatus = gestureLabel(support)
        if (support == DataProvider.SupportState.SUPPORTED) {
            try {
                provider.start()
                var latched = false
                provider.dataFlow.collect { data ->
                    val pinch = when {
                        data.rightPinch?.isReady == true -> data.rightPinch
                        data.leftPinch?.isReady == true -> data.leftPinch
                        else -> null
                    }
                    val down = pinch != null && pinch.isReady && pinch.pinchValue > 0.7f
                    if (down && !latched) triggerNext()
                    latched = down
                }
            } catch (t: Throwable) {
                gestureStatus = "手势：启动失败（" + (t.message ?: "unknown") + "）"
            }
        }
    }
    LaunchedEffect(Unit) {
        DebugPinch.events.collect { triggerNext() }
    }
    LaunchedEffect(Unit) {
        while (!demoDone) {
            delay(1000)
            if (System.currentTimeMillis() - lastAction > 6_000) {
                demoDone = true
                status = "自动演示"
                // 从当前进度补完，不要求一开始是空的：评委点了一下又停手时也能看全流程
                val remaining = memories.indices.filter { it !in pinned }
                for (i in remaining) {
                    delay(1400)
                    onAnchor(i)
                }
                delay(1400)
                onAnchor(0)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { provider.stop() } }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SpatialView(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectSpatialTapGesture(
                        context = context,
                        targetedToEntity = TargetEntity.any { hit -> anchors.any { it === hit } }
                    ) { value ->
                        val index = anchors.indexOfFirst { it === value.targetEntity }
                        if (index >= 0) onAnchor(index)
                    }
                },
            initial = { content, _ ->
                val xs = listOf(-0.22f, 0.08f, 0.38f)
                xs.forEachIndexed { i, x ->
                    val size = Vector3(0.12f, 0.12f, 0.12f)
                    val entity = Entity()
                    entity.components.set(
                        TransformComponent().apply { setPosition(Vector3(x, -0.1f, -0.25f)) }
                    )
                    val material = UnlitMaterial.create().apply {
                        setBaseColor(
                            when (i) {
                                0 -> Color4(0.85f, 0.25f, 0.2f, 1f)
                                1 -> Color4(0.2f, 0.45f, 0.9f, 1f)
                                else -> Color4(0.9f, 0.65f, 0.15f, 1f)
                            }
                        )
                    }
                    entity.components.set(
                        ModelComponent(MeshResource.createBox(size, 0.02f), material)
                    )
                    entity.components.set(
                        CollisionComponent(
                            collisionShape = listOf(ShapeResource.createBox(size)),
                            physicsMaterial = PhysicsMaterialResource()
                        )
                    )
                    entity.components.set(InteractableComponent())
                    content.addEntity(entity)
                    anchors[i] = entity
                }
            },
            attachments = { },
            update = { _, _ -> }
        )
        Box(
            modifier = Modifier
                .padding(16.dp)
                .background(Color(0xE6FFFFFF), RoundedCornerShape(18.dp))
        ) {
            HomePanel(
                pinned = pinned,
                replaying = replaying,
                status = status,
                gestureStatus = gestureStatus,
                onAnchor = ::onAnchor
            )
        }
    }
}


// Furniture version: window sill / table / door built from primitives.
@Composable
fun WindowFurnitureScene() {
    val pinned = remember { mutableStateListOf<Int>() }
    var replaying by remember { mutableStateOf(-1) }
    var status by remember { mutableStateOf("点一下钉住 · 再点一次回放") }
    var gestureStatus by remember { mutableStateOf("手势：未探测") }
    var next by remember { mutableStateOf(0) }
    var lastAction by remember { mutableStateOf(System.currentTimeMillis()) }
    var demoDone by remember { mutableStateOf(false) }
    val entityIndex = remember { HashMap<Entity, Int>() }
    val context = LocalContext.current

    fun onAnchor(i: Int) {
        lastAction = System.currentTimeMillis()
        if (i in pinned) {
            replaying = i
            status = "回放 · " + memories[i].place + "：" + memories[i].line
        } else {
            pinned.add(i)
            replaying = -1
            status = "已钉住 · " + memories[i].place
        }
    }

    fun triggerNext() {
        onAnchor(next % memories.size)
        next += 1
    }

    val provider = remember { HandTrackingProvider() }
    LaunchedEffect(Unit) {
        val support = provider.supportState
        gestureStatus = gestureLabel(support)
        if (support == DataProvider.SupportState.SUPPORTED) {
            try {
                provider.start()
                var latched = false
                provider.dataFlow.collect { data ->
                    val pinch = when {
                        data.rightPinch?.isReady == true -> data.rightPinch
                        data.leftPinch?.isReady == true -> data.leftPinch
                        else -> null
                    }
                    val down = pinch != null && pinch.isReady && pinch.pinchValue > 0.7f
                    if (down && !latched) triggerNext()
                    latched = down
                }
            } catch (t: Throwable) {
                gestureStatus = "手势：启动失败（" + (t.message ?: "unknown") + "）"
            }
        }
    }
    LaunchedEffect(Unit) {
        DebugPinch.events.collect { triggerNext() }
    }
    LaunchedEffect(Unit) {
        while (!demoDone) {
            delay(1000)
            if (System.currentTimeMillis() - lastAction > 6_000) {
                demoDone = true
                status = "自动演示"
                // 从当前进度补完，不要求一开始是空的：评委点了一下又停手时也能看全流程
                val remaining = memories.indices.filter { it !in pinned }
                for (i in remaining) {
                    delay(1400)
                    onAnchor(i)
                }
                delay(1400)
                onAnchor(0)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { provider.stop() } }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SpatialView(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectSpatialTapGesture(
                        context = context,
                        targetedToEntity = TargetEntity.any { hit -> entityIndex.containsKey(hit) }
                    ) { value ->
                        val index = entityIndex[value.targetEntity]
                        if (index != null) onAnchor(index)
                    }
                },
            initial = { content, _ ->
                fun part(
                    x: Float, y: Float, z: Float,
                    sx: Float, sy: Float, sz: Float,
                    color: Color4, index: Int
                ) {
                    val entity = Entity()
                    entity.components.set(
                        TransformComponent().apply { setPosition(Vector3(x, y, z)) }
                    )
                    val material = UnlitMaterial.create().apply { setBaseColor(color) }
                    entity.components.set(
                        ModelComponent(MeshResource.createBox(Vector3(sx, sy, sz), 0.006f), material)
                    )
                    entity.components.set(
                        CollisionComponent(
                            collisionShape = listOf(ShapeResource.createBox(Vector3(sx, sy, sz))),
                            physicsMaterial = PhysicsMaterialResource()
                        )
                    )
                    entity.components.set(InteractableComponent())
                    content.addEntity(entity)
                    entityIndex[entity] = index
                }

                val wood = Color4(0.58f, 0.42f, 0.28f, 1f)
                val frame = Color4(0.90f, 0.88f, 0.84f, 1f)
                val doorColor = Color4(0.38f, 0.28f, 0.22f, 1f)

                // 窗台
                part(-0.28f, -0.32f, -0.25f, 0.30f, 0.05f, 0.14f, wood, 0)
                part(-0.42f, -0.19f, -0.25f, 0.035f, 0.26f, 0.05f, frame, 0)
                part(-0.14f, -0.19f, -0.25f, 0.035f, 0.26f, 0.05f, frame, 0)
                part(-0.28f, -0.06f, -0.25f, 0.30f, 0.035f, 0.05f, frame, 0)

                // 桌面
                part(0.02f, -0.14f, -0.25f, 0.30f, 0.04f, 0.20f, wood, 1)
                part(-0.11f, -0.23f, -0.31f, 0.03f, 0.18f, 0.03f, wood, 1)
                part(0.15f, -0.23f, -0.31f, 0.03f, 0.18f, 0.03f, wood, 1)
                part(-0.11f, -0.23f, -0.19f, 0.03f, 0.18f, 0.03f, wood, 1)
                part(0.15f, -0.23f, -0.19f, 0.03f, 0.18f, 0.03f, wood, 1)

                // 桌上的书
                part(0.06f, -0.106f, -0.25f, 0.10f, 0.024f, 0.14f, Color4(0.85f, 0.80f, 0.68f, 1f), 1)

                // 门边
                part(0.32f, -0.04f, -0.25f, 0.18f, 0.30f, 0.06f, doorColor, 2)
                part(0.22f, -0.05f, -0.25f, 0.035f, 0.34f, 0.07f, frame, 2)
                part(0.42f, -0.05f, -0.25f, 0.035f, 0.34f, 0.07f, frame, 2)
                part(0.32f, 0.13f, -0.25f, 0.24f, 0.035f, 0.07f, frame, 2)
                part(0.385f, -0.05f, -0.205f, 0.018f, 0.018f, 0.018f, Color4(0.72f, 0.58f, 0.32f, 1f), 2)
            },
            attachments = { },
            update = { _, _ -> }
        )
        Box(
            modifier = Modifier
                .padding(16.dp)
                .background(Color(0xE6FFFFFF), RoundedCornerShape(18.dp))
        ) {
            HomePanel(
                pinned = pinned,
                replaying = replaying,
                status = status,
                gestureStatus = gestureStatus,
                onAnchor = ::onAnchor
            )
        }
    }
}

// ---------------------------------------------------------------------------
// RTM_SWtage-level furniture scene: the 3D room and the 2D panel live in the SAME
// RTM_SWpatialView. A nested SpatialView inside a WindowContainer owns a separate
// 3D space, which is what made the panel shear against the furniture when the
// head moved. One view = one transform.
// ---------------------------------------------------------------------------
private fun paintTex(w: Int, h: Int, block: (Canvas, Paint) -> Unit): TextureResource? = runCatching {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    block(canvas, paint)
    TextureResource.create(bmp)
}.getOrNull()

private fun texFloor(): TextureResource? = paintTex(768, 768) { c, p ->
    c.drawColor(0xFF6E4F33.toInt())
    val tones = intArrayOf(0xFF7E5D3E.toInt(), 0xFF745435.toInt(), 0xFF87653F.toInt(), 0xFF6B4C31.toInt())
    val ph = 768f / 6f
    val rnd = java.util.Random(7)
    for (i in 0 until 6) {
        p.style = Paint.Style.FILL
        p.color = tones[i % tones.size]
        c.drawRect(0f, i * ph, 768f, (i + 1) * ph, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.5f
        p.color = 0x1C000000
        for (g in 0 until 10) {
            val gy = i * ph + rnd.nextFloat() * ph
            c.drawLine(0f, gy, 768f, gy + rnd.nextFloat() * 10f - 5f, p)
        }
        p.color = 0x42000000
        p.strokeWidth = 3f
        c.drawLine(0f, i * ph, 768f, i * ph, p)
    }
}

private fun texWoodDark(): TextureResource? = paintTex(384, 384) { c, p ->
    c.drawColor(0xFF5B4229.toInt())
    val rnd = java.util.Random(13)
    p.style = Paint.Style.STROKE
    p.strokeWidth = 1.2f
    for (i in 0 until 90) {
        p.color = if (i % 2 == 0) 0x26000000 else 0x18FFFFFF
        val y = rnd.nextFloat() * 384f
        c.drawLine(0f, y, 384f, y + rnd.nextFloat() * 8f - 4f, p)
    }
}

private fun texWall(): TextureResource? = paintTex(512, 512) { c, p ->
    val sh = android.graphics.LinearGradient(
        0f, 0f, 0f, 512f,
        intArrayOf(0xFF3C3833.toInt(), 0xFF4A453E.toInt(), 0xFF57504A.toInt()),
        floatArrayOf(0f, 0.55f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    p.shader = sh
    c.drawRect(0f, 0f, 512f, 512f, p)
    p.shader = null
    val rnd = java.util.Random(3)
    for (i in 0 until 900) {
        p.color = if (i % 2 == 0) 0x10000000 else 0x0CFFFFFF
        c.drawCircle(rnd.nextFloat() * 512f, rnd.nextFloat() * 512f, rnd.nextFloat() * 1.7f, p)
    }
}

private fun texRug(): TextureResource? = paintTex(512, 384) { c, p ->
    c.drawColor(0xFF472A27.toInt())
    p.style = Paint.Style.STROKE
    p.strokeWidth = 12f
    p.color = 0xFF8A6A3F.toInt()
    c.drawRect(20f, 20f, 492f, 364f, p)
    p.strokeWidth = 2f
    p.color = 0x66C7A46A
    c.drawRect(38f, 38f, 474f, 346f, p)
    p.color = 0x33C7A46A
    for (i in 0 until 7) {
        val x = 62f + i * 64f
        c.drawLine(x, 44f, x + 44f, 192f, p)
        c.drawLine(x + 44f, 192f, x, 340f, p)
    }
}

private fun texSky(): TextureResource? = paintTex(512, 512) { c, p ->
    val sh = android.graphics.LinearGradient(
        0f, 0f, 0f, 512f,
        intArrayOf(0xFF33506E.toInt(), 0xFF7E93A6.toInt(), 0xFFE9C99A.toInt(), 0xFFF6DCAB.toInt()),
        floatArrayOf(0f, 0.45f, 0.80f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    p.shader = sh
    c.drawRect(0f, 0f, 512f, 512f, p)
    p.shader = null
    p.color = 0x2EFFF2C8
    c.drawCircle(350f, 300f, 96f, p)
    p.color = 0x66FFF7DC
    c.drawCircle(350f, 300f, 48f, p)
    val path = android.graphics.Path()
    path.moveTo(0f, 404f); path.lineTo(120f, 336f); path.lineTo(250f, 392f)
    path.lineTo(382f, 322f); path.lineTo(512f, 384f); path.lineTo(512f, 512f); path.lineTo(0f, 512f)
    path.close()
    p.color = 0xFF3B4A46.toInt()
    c.drawPath(path, p)
}

private fun texGlow(): TextureResource? = paintTex(256, 256) { c, p ->
    val sh = android.graphics.RadialGradient(
        128f, 128f, 128f,
        intArrayOf(0xFFFFFFFF.toInt(), 0xCCFFE7BB.toInt(), 0x3AFFC880.toInt(), 0x00FFB060),
        floatArrayOf(0f, 0.22f, 0.58f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    p.shader = sh
    c.drawCircle(128f, 128f, 128f, p)
}

private fun texBeam(): TextureResource? = paintTex(128, 512) { c, p ->
    val sh = android.graphics.LinearGradient(
        0f, 512f, 0f, 0f,
        intArrayOf(0x66FFD9A0, 0x40FFD9A0.toInt(), 0x14FFD9A0, 0x00FFD9A0),
        floatArrayOf(0f, 0.30f, 0.72f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    p.shader = sh
    c.drawRect(0f, 0f, 128f, 512f, p)
}

private fun texPath(): TextureResource? = paintTex(256, 64) { c, p ->
    val sh = android.graphics.LinearGradient(
        0f, 0f, 256f, 0f,
        intArrayOf(0x00FFC880, 0x88FFD9A0.toInt(), 0x00FFC880),
        floatArrayOf(0f, 0.5f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    p.shader = sh
    c.drawRect(0f, 0f, 256f, 64f, p)
}

private fun texArt(): TextureResource? = paintTex(256, 192) { c, p ->
    c.drawColor(0xFF1E2321.toInt())
    p.color = 0xFFD9A45B.toInt()
    c.drawCircle(96f, 92f, 44f, p)
    p.color = 0xFF6E8C7C.toInt()
    c.drawRect(140f, 44f, 224f, 152f, p)
    p.color = 0x33FFFFFF
    c.drawRect(24f, 24f, 232f, 168f, p)
}

private fun texArt2(): TextureResource? = paintTex(192, 256) { c, p ->
    c.drawColor(0xFF20211E.toInt())
    p.color = 0xFFC98A5A.toInt()
    c.drawRect(30f, 60f, 162f, 208f, p)
    p.color = 0xFF3E4A42.toInt()
    c.drawCircle(96f, 96f, 38f, p)
}

private fun makeCardTexture(place: String, line: String): TextureResource? = paintTex(512, 320) { c, p ->
    p.color = 0xF00C0F0E.toInt()
    c.drawRoundRect(6f, 6f, 506f, 314f, 30f, 30f, p)
    p.style = Paint.Style.STROKE
    p.strokeWidth = 2f
    p.color = 0x66FFD9A0.toInt()
    c.drawRoundRect(6f, 6f, 506f, 314f, 30f, 30f, p)
    p.style = Paint.Style.FILL
    p.color = 0xFFFFC98A.toInt()
    p.textSize = 34f
    p.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    c.drawText(place, 34f, 74f, p)
    p.textSize = 22f
    p.color = 0xFF9C9A93.toInt()
    c.drawText(line, 34f, 118f, p)
    p.color = 0x40FFD9A0
    c.drawRect(34f, 146f, 196f, 148f, p)
    p.textSize = 19f
    p.color = 0xFFB8B2A6.toInt()
    c.drawText("没有消失，只是留在原地。", 34f, 196f, p)
    p.color = 0xCCFFC98A.toInt()
    c.drawCircle(40f, 262f, 7f, p)
    p.textSize = 17f
    p.color = 0xFF8F8B82.toInt()
    c.drawText("会记住你的房间", 60f, 268f, p)
}


private fun makeLabelTexture(text: String, fg: Int = 0xFFFFD9A0.toInt()): TextureResource? = runCatching {
    val w = 512; val h = 128
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val probe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 100f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    val fit = (430f / probe.measureText(text).coerceAtLeast(1f)).coerceAtMost(1f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fg
        textSize = 100f * fit
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x8C0B0E0D.toInt() }
    canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 46f, 46f, bg)
    canvas.drawText(text, w / 2f, h / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
    TextureResource.create(bmp)
}.getOrNull()

@Composable
fun StageFurnitureScene() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rtm_memory", Context.MODE_PRIVATE) }
    fun lineFor(i: Int): String =
        if (i == 0) prefs.getString("user_line", "")?.takeIf { it.isNotBlank() } ?: memories[i].line
        else memories[i].line
    val pinned = remember {
        mutableStateListOf<Int>().apply {
            prefs.getString("pinned", "")?.split(',')
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.filter { it in memories.indices }
                ?.let { addAll(it) }
        }
    }
    var replaying by remember { mutableStateOf(-1) }
    var status by remember {
        mutableStateOf(if (pinned.isEmpty()) "看向光点 · 捏合钉住" else "这里还留着 " + pinned.size + " 枚记忆")
    }
    var gestureStatus by remember { mutableStateOf("手势：未探测") }
    var next by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    Log.i("RTM_PERSIST", "loaded=" + pinned.joinToString(",") + " count=" + pinned.size)

    val seedPositions = remember {
        listOf(
            Vector3(-1.02f, 1.10f, -3.18f), // 窗台
            Vector3(0.30f, 0.80f, -1.55f),  // 桌面
            Vector3(2.24f, 1.15f, -3.05f)   // 门边（避开打开的门板）
        )
    }
    val seedMats = remember { mutableListOf<UnlitMaterial>() }
    val haloMats = remember { mutableListOf<UnlitMaterial>() }
    val beamMats = remember { mutableListOf<UnlitMaterial>() }
    val poolMats = remember { mutableListOf<UnlitMaterial>() }
    val pathMats = remember { mutableListOf<UnlitMaterial>() }
    val labelMats = remember { mutableListOf<UnlitMaterial>() }
    val moteMats = remember { mutableListOf<UnlitMaterial>() }
    val moteTrs = remember { mutableListOf<TransformComponent>() }
    val moteBase = remember { mutableListOf<Vector3>() }
    val motePhase = remember { mutableListOf<Float>() }
    var cardMat by remember { mutableStateOf<UnlitMaterial?>(null) }
    var cardTr by remember { mutableStateOf<TransformComponent?>(null) }
    var gazeTr by remember { mutableStateOf<TransformComponent?>(null) }
    var gazeMat by remember { mutableStateOf<UnlitMaterial?>(null) }
    val aim = remember { floatArrayOf(0f, 0.042f, -0.255f) }
    val aimTarget = remember { floatArrayOf(0f, 0.042f, -0.255f) }
    val frameClock = remember { longArrayOf(System.nanoTime()) }
    val entityIndex = remember { HashMap<Entity, Int>() }

    fun savePinned() {
        prefs.edit().putString("pinned", pinned.joinToString(",")).apply()
        Log.i("RTM_PERSIST", "saved=" + pinned.joinToString(",") + " count=" + pinned.size)
    }

    fun updateLabel(i: Int) {
        val mat = labelMats.getOrNull(i) ?: return
        val text = if (i in pinned) "已钉住 · " + memories[i].place else memories[i].place
        scope.launch(Dispatchers.Default) {
            val tex = makeLabelTexture(text)
            if (tex != null) withContext(Dispatchers.Main) { mat.setBaseColorTexture(tex) }
        }
    }

    fun updateCard(i: Int) {
        val mat = cardMat ?: return
        val place = memories[i].place
        val line = lineFor(i)
        scope.launch(Dispatchers.Default) {
            val tex = makeCardTexture(place, line)
            if (tex != null) withContext(Dispatchers.Main) { mat.setBaseColorTexture(tex) }
        }
    }

    fun onAnchor(i: Int) {
        if (i !in memories.indices) return
        val wasPinned = i in pinned
        SpatialChime.play(listOf(-0.62f, 0.02f, 0.62f)[i], if (wasPinned) 0.50f else 0.42f)
        Log.i("RTM_SEED", if (wasPinned) "replay=" + i else "pin=" + i)
        aimTarget[0] = seedPositions[i].x
        aimTarget[1] = (seedPositions[i].y - 1.0f) * RTM_S
        aimTarget[2] = seedPositions[i].z
        if (wasPinned) {
            replaying = i
            status = memories[i].place + " · " + lineFor(i)
            updateCard(i)
        } else {
            pinned.add(i)
            replaying = -1
            status = "钉住了 · " + memories[i].place
        }
        updateLabel(i)
        savePinned()
    }

    val provider = remember { HandTrackingProvider() }
    LaunchedEffect(Unit) {
        val support = provider.supportState
        gestureStatus = gestureLabel(support)
        if (support == DataProvider.SupportState.SUPPORTED) {
            try {
                provider.start()
                var latched = false
                provider.dataFlow.collect { data ->
                    val pinch = when {
                        data.rightPinch?.isReady == true -> data.rightPinch
                        data.leftPinch?.isReady == true -> data.leftPinch
                        else -> null
                    }
                    val down = pinch != null && pinch.isReady && pinch.pinchValue > 0.7f
                    if (down && !latched) {
                        onAnchor(next % memories.size)
                        next += 1
                    }
                    latched = down
                }
            } catch (t: Throwable) {
                gestureStatus = "手势：启动失败（" + (t.message ?: "unknown") + "）"
            }
        }
    }
    LaunchedEffect(Unit) {
        DebugPinch.events.collect {
            onAnchor(next % memories.size)
            next += 1
        }
    }
    LaunchedEffect(Unit) {
        DebugPinch.commands.collect { cmd ->
            when {
                cmd == "trigger" -> {
                    val i = next % memories.size
                    next += 1
                    onAnchor(i)
                    Log.i("RTM_SEED", "trigger=" + i)
                }
                cmd == "reset" -> {
                    pinned.clear()
                    replaying = -1
                    status = "看向光点 · 捏合钉住"
                    memories.indices.forEach { updateLabel(it) }
                    Log.i("RTM_SEED", "reset")
                    savePinned()
                }
                cmd.startsWith("pin:") -> cmd.removePrefix("pin:").toIntOrNull()?.let { onAnchor(it) }
                cmd.startsWith("replay:") -> cmd.removePrefix("replay:").toIntOrNull()?.let { i ->
                    if (i !in pinned) pinned.add(i)
                    replaying = i
                    aimTarget[0] = seedPositions[i].x
                    aimTarget[1] = (seedPositions[i].y - 1.0f) * RTM_S
                    aimTarget[2] = seedPositions[i].z
                    status = memories[i].place + " · " + lineFor(i)
                    SpatialChime.play(listOf(-0.62f, 0.02f, 0.62f)[i], 0.50f)
                    updateCard(i)
                    Log.i("RTM_SEED", "replay=" + i)
                    savePinned()
                }
            }
        }
    }
    DisposableEffect(Unit) { onDispose { runCatching { provider.stop() } } }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val code = event.nativeKeyEvent.keyCode
                if (event.type == KeyEventType.KeyDown &&
                    (code == android.view.KeyEvent.KEYCODE_SPACE ||
                     code == android.view.KeyEvent.KEYCODE_ENTER ||
                     code == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                     code == android.view.KeyEvent.KEYCODE_BUTTON_A)) {
                    onAnchor(next % memories.size)
                    next += 1
                    true
                } else false
            }
    ) {
    SpatialView(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectSpatialTapGesture(
                    context = context,
                    targetedToEntity = TargetEntity.any { hit -> entityIndex.containsKey(hit) }
                ) { value ->
                    val index = entityIndex[value.targetEntity]
                    if (index != null) onAnchor(index)
                }
            },
        initial = { content, _ ->
            seedMats.clear(); haloMats.clear(); beamMats.clear(); pathMats.clear(); poolMats.clear()
            entityIndex.clear(); moteMats.clear(); moteTrs.clear(); moteBase.clear(); motePhase.clear()

            fun m(tex: TextureResource?, tint: Color4, add: Boolean = false, op: Float = 1f): UnlitMaterial {
                val mm = UnlitMaterial.create().apply {
                    setBaseColor(tint)
                    if (tex != null) setBaseColorTexture(tex)
                    setOpacity(op)
                    if (add) { setBlendingMode(BlendingMode.ADD); setDepthWrite(false) }
                }
                return mm
            }
            // ---- probe2 ----
            run {
                val a = Entity()
                a.components.set(TransformComponent().apply { setPosition(Vector3(-0.22f, 0f, -0.22f)) })
                a.components.set(ModelComponent(MeshResource.createBox(Vector3(0.12f, 0.12f, 0.03f), 0.01f),
                    UnlitMaterial.create().apply { setBaseColor(Color4(1f, 0.1f, 0.1f, 1f)) }))
                content.addEntity(a)
                val b = Entity()
                b.components.set(TransformComponent().apply { setPosition(Vector3(0.22f, 0f, -0.22f)) })
                b.components.set(ModelComponent(MeshResource.createBox(Vector3(0.12f, 0.12f, 0.03f), 0.01f),
                    m(makeLabelTexture("TEX"), Color4(1f, 1f, 1f, 1f))))
                content.addEntity(b)
            }
            fun box(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, mm: UnlitMaterial) {
                val e = Entity()
                e.components.set(TransformComponent().apply { setPosition(Vector3(x * RTM_S, (y - 1.0f) * RTM_S, z * RTM_S)) })
                e.components.set(ModelComponent(MeshResource.createBox(Vector3(sx * RTM_S, sy * RTM_S, sz * RTM_S), 0.004f * RTM_S), mm))
                content.addEntity(e)
            }
            fun quad(x: Float, y: Float, z: Float, w: Float, h: Float, mm: UnlitMaterial) {
                val e = Entity()
                e.components.set(TransformComponent().apply { setPosition(Vector3(x * RTM_S, (y - 1.0f) * RTM_S, z * RTM_S)) })
                e.components.set(ModelComponent(MeshResource.createPlane(w * RTM_S, h * RTM_S, 0.002f * RTM_S), mm))
                content.addEntity(e)
            }
            fun sphere(x: Float, y: Float, z: Float, r: Float, mm: UnlitMaterial) {
                val e = Entity()
                e.components.set(TransformComponent().apply { setPosition(Vector3(x * RTM_S, (y - 1.0f) * RTM_S, z * RTM_S)) })
                e.components.set(ModelComponent(MeshResource.createSphere(r * RTM_S), mm))
                content.addEntity(e)
            }

            val tFloor = texFloor(); val tWall = texWall(); val tRug = texRug(); val tSky = texSky()
            val tGlow = texGlow(); val tBeam = texBeam(); val tPath = texPath(); val tWood = texWoodDark()

            // —— 房间：地板 / 三面墙 / 天花 / 踢脚线 ——
            box(0f, -0.03f, -1.6f, 6.2f, 0.06f, 7.2f, m(tFloor, Color4(1f, 1f, 1f, 1f)))
            box(0f, 1.5f, -3.42f, 6.2f, 3.0f, 0.08f, m(tWall, Color4(1f, 1f, 1f, 1f)))
            box(-3.02f, 1.5f, -1.6f, 0.08f, 3.0f, 7.2f, m(tWall, Color4(0.94f, 0.93f, 0.91f, 1f)))
            box(3.02f, 1.5f, -1.6f, 0.08f, 3.0f, 7.2f, m(tWall, Color4(0.94f, 0.93f, 0.91f, 1f)))
            box(0f, 3.02f, -1.6f, 6.2f, 0.06f, 7.2f, m(tWall, Color4(0.80f, 0.79f, 0.77f, 1f)))
            val skirt = m(tWood, Color4(0.85f, 0.85f, 0.85f, 1f))
            box(0f, 0.065f, -3.36f, 6.2f, 0.13f, 0.03f, skirt)
            box(-2.96f, 0.065f, -1.6f, 0.03f, 0.13f, 7.2f, skirt)
            box(2.96f, 0.065f, -1.6f, 0.03f, 0.13f, 7.2f, skirt)

            // —— 窗：天空 / 木框 / 窗台 / 窗帘 ——
            box(-1.02f, 1.78f, -3.355f, 1.34f, 1.34f, 0.02f, m(tSky, Color4(1f, 1f, 1f, 1f)))
            val winFrame = m(tWood, Color4(0.92f, 0.90f, 0.86f, 1f))
            box(-1.02f, 2.47f, -3.33f, 1.50f, 0.07f, 0.06f, winFrame)
            box(-1.02f, 1.09f, -3.33f, 1.50f, 0.07f, 0.06f, winFrame)
            box(-1.73f, 1.78f, -3.33f, 0.07f, 1.44f, 0.06f, winFrame)
            box(-0.31f, 1.78f, -3.33f, 0.07f, 1.44f, 0.06f, winFrame)
            box(-1.02f, 1.78f, -3.34f, 0.05f, 1.34f, 0.05f, winFrame)
            box(-1.02f, 1.78f, -3.34f, 1.34f, 0.05f, 0.05f, winFrame)
            box(-1.02f, 1.02f, -3.22f, 1.62f, 0.07f, 0.24f, winFrame)
            val curtain = m(tWall, Color4(0.62f, 0.55f, 0.47f, 1f))
            box(-1.86f, 1.80f, -3.26f, 0.34f, 2.10f, 0.05f, curtain)
            box(-0.18f, 1.80f, -3.26f, 0.34f, 2.10f, 0.05f, curtain)
            // 窗光落在地板上
            val spill = m(tGlow, Color4(1f, 0.80f, 0.52f, 1f), add = true, op = 0.32f)
            box(-1.02f, 0.012f, -2.55f, 2.05f, 0.004f, 1.35f, spill)

            // —— 家具：桌子 / 地毯 / 书架 / 落地灯 / 画 ——
            val woodTop = m(tWood, Color4(1f, 1f, 1f, 1f))
            box(0f, 0.72f, -1.62f, 1.05f, 0.055f, 0.62f, woodTop)
            val leg = m(tWood, Color4(0.86f, 0.86f, 0.86f, 1f))
            box(-0.47f, 0.36f, -1.88f, 0.055f, 0.72f, 0.055f, leg)
            box(0.47f, 0.36f, -1.88f, 0.055f, 0.72f, 0.055f, leg)
            box(-0.47f, 0.36f, -1.36f, 0.055f, 0.72f, 0.055f, leg)
            box(0.47f, 0.36f, -1.36f, 0.055f, 0.72f, 0.055f, leg)
            box(0f, 0.004f, -1.30f, 2.85f, 0.008f, 2.05f, m(tRug, Color4(1f, 1f, 1f, 1f)))
            // 桌上小物：花瓶 + 叶
            val pot = m(tWood, Color4(0.55f, 0.42f, 0.34f, 1f))
            val v = Entity(); v.components.set(TransformComponent().apply { setPosition(Vector3(0.32f * RTM_S, (0.84f - 1.0f) * RTM_S, -1.66f * RTM_S)) })
            v.components.set(ModelComponent(MeshResource.createCylinder(0.055f, 0.16f), pot)); content.addEntity(v)
            sphere(0.32f, 0.98f, -1.66f, 0.10f, m(null, Color4(0.32f, 0.46f, 0.32f, 1f)))
            sphere(0.24f, 0.93f, -1.68f, 0.07f, m(null, Color4(0.28f, 0.42f, 0.29f, 1f)))
            // 书架（缩窄，给右侧门让位）
            val shelf = m(tWood, Color4(0.78f, 0.78f, 0.78f, 1f))
            box(1.20f, 0.85f, -3.24f, 0.85f, 1.70f, 0.26f, m(tWood, Color4(0.62f, 0.62f, 0.62f, 1f)))
            for (k in 0..3) box(1.20f, 0.30f + k * 0.40f, -3.24f, 0.76f, 0.03f, 0.22f, shelf)
            // 书架上的书：四层，每层三本，颜色可辨认
            val bookCols = listOf(
                Color4(0.45f, 0.22f, 0.18f, 1f),
                Color4(0.18f, 0.26f, 0.36f, 1f),
                Color4(0.55f, 0.46f, 0.28f, 1f),
                Color4(0.28f, 0.35f, 0.26f, 1f)
            )
            for (k in 0..3) {
                for (j in 0..2) {
                    box(0.96f + j * 0.11f, 0.42f + k * 0.40f, -3.17f, 0.075f, 0.22f, 0.16f,
                        m(null, bookCols[(k + j) % bookCols.size]))
                }
            }
            // 门边挂钩：木栓 + 下垂小钩
            val hookWood = m(null, Color4(0.62f, 0.46f, 0.30f, 1f))
            box(1.69f, 1.62f, -3.30f, 0.04f, 0.04f, 0.10f, hookWood)
            box(1.69f, 1.55f, -3.25f, 0.03f, 0.12f, 0.03f, hookWood)
            // 门：后墙右侧，门板绕左框转 90° 打开（用轴向盒直接摆进门内）
            val doorWood = m(tWood, Color4(0.52f, 0.45f, 0.38f, 1f))
            val doorFrame = m(tWood, Color4(0.88f, 0.86f, 0.82f, 1f))
            val doorDark = m(null, Color4(0.055f, 0.045f, 0.040f, 1f))
            // 门洞：贴在门框内的暗面，读作打开的通道
            box(2.20f, 1.025f, -3.365f, 0.86f, 2.00f, 0.02f, doorDark)
            box(1.79f, 1.025f, -3.35f, 0.04f, 2.02f, 0.12f, doorFrame)
            box(2.61f, 1.025f, -3.35f, 0.04f, 2.02f, 0.12f, doorFrame)
            // 开着的门板：沿 z 轴伸进房间，铰链边在左门框
            box(1.77f, 1.025f, -2.91f, 0.035f, 2.05f, 0.90f, doorWood)
            box(1.79f, 1.15f, -2.56f, 0.022f, 0.10f, 0.04f, m(null, Color4(0.72f, 0.58f, 0.32f, 1f)))
            // 门框
            box(1.75f, 1.025f, -3.35f, 0.06f, 2.05f, 0.06f, doorFrame)
            box(2.65f, 1.025f, -3.35f, 0.06f, 2.05f, 0.06f, doorFrame)
            box(2.20f, 2.075f, -3.35f, 0.96f, 0.07f, 0.06f, doorFrame)
            // 落地灯
            val pole = Entity(); pole.components.set(TransformComponent().apply { setPosition(Vector3(-2.45f * RTM_S, (0.75f - 1.0f) * RTM_S, -2.95f * RTM_S)) })
            pole.components.set(ModelComponent(MeshResource.createCylinder(0.022f, 1.50f), m(null, Color4(0.30f, 0.28f, 0.26f, 1f)))); content.addEntity(pole)
            val shade = Entity(); shade.components.set(TransformComponent().apply { setPosition(Vector3(-2.45f * RTM_S, (1.56f - 1.0f) * RTM_S, -2.95f * RTM_S)) })
            shade.components.set(ModelComponent(MeshResource.createCone(0.24f, 0.30f), m(tGlow, Color4(1f, 0.86f, 0.60f, 1f), add = true, op = 0.85f))); content.addEntity(shade)
            box(-2.45f, 0.010f, -2.95f, 1.10f, 0.004f, 1.10f, m(tGlow, Color4(1f, 0.78f, 0.48f, 1f), add = true, op = 0.20f))
            // 墙上画
            box(1.15f, 2.05f, -3.34f, 0.56f, 0.42f, 0.03f, m(texArt(), Color4(1f, 1f, 1f, 1f)))
            box(0.50f, 1.55f, -3.34f, 0.34f, 0.44f, 0.03f, m(texArt2(), Color4(1f, 1f, 1f, 1f)))

            // —— 记忆种子：光核 + 双层晕 + 光柱 + 地面光池 ——
            val amber = Color4(1f, 0.80f, 0.48f, 1f)
            seedPositions.forEachIndexed { i, pos ->
                val beamMat = m(tBeam, Color4(1f, 0.78f, 0.46f, 1f), add = true, op = 0.12f)
                quad(pos.x, pos.y / 2f, pos.z, 0.15f, pos.y, beamMat); beamMats.add(beamMat)

                val pool = m(tGlow, Color4(1f, 0.74f, 0.40f, 1f), add = true, op = 0.10f)
                val pe = Entity(); pe.components.set(TransformComponent().apply { setPosition(Vector3(pos.x * RTM_S, (0.010f - 1.0f) * RTM_S, pos.z * RTM_S)) })
                pe.components.set(ModelComponent(MeshResource.createBox(Vector3(0.78f, 0.004f, 0.78f), 0.002f), pool))
                content.addEntity(pe); poolMats.add(pool)

                val outer = m(tGlow, Color4(1f, 0.74f, 0.44f, 1f), add = true, op = 0.22f)
                quad(pos.x, pos.y, pos.z, 0.52f, 0.52f, outer); haloMats.add(outer)

                val core = m(tGlow, Color4(1f, 0.93f, 0.76f, 1f), add = true, op = 0.60f)
                quad(pos.x, pos.y, pos.z, 0.13f, 0.13f, core); seedMats.add(core)

                val hit = Entity()
                hit.components.set(TransformComponent().apply { setPosition(Vector3(pos.x * RTM_S, (pos.y - 1.0f) * RTM_S, pos.z * RTM_S)) })
                hit.components.set(
                    CollisionComponent(
                        collisionShape = listOf(ShapeResource.createBox(Vector3(0.24f, 0.24f, 0.24f))),
                        physicsMaterial = PhysicsMaterialResource()
                    )
                )
                hit.components.set(InteractableComponent())
                content.addEntity(hit); entityIndex[hit] = i
            }

            // 标签：小一号，贴在种子右上
            val labelPlane = MeshResource.createPlane(0.30f, 0.075f, 0.002f)
            seedPositions.forEachIndexed { i, pos ->
                val lm = UnlitMaterial.create().apply {
                    setBlendingMode(BlendingMode.TRANSPARENT)
                    setDepthWrite(false)
                    makeLabelTexture(memories[i].place)?.let { setBaseColorTexture(it) }
                }
                val e = Entity()
                e.components.set(TransformComponent().apply { setPosition(Vector3(pos.x * RTM_S, (pos.y + 0.19f - 1.0f) * RTM_S, pos.z * RTM_S)) })
                e.components.set(ModelComponent(labelPlane, lm))
                content.addEntity(e); labelMats.add(lm)
            }

            // 回放光路（贴地）
            seedPositions.forEach { pos ->
                val pm = m(tPath, Color4(1f, 0.82f, 0.55f, 1f), add = true, op = 0f)
                val e = Entity()
                e.components.set(TransformComponent().apply { setPosition(Vector3(pos.x * RTM_S, (0.014f - 1.0f) * RTM_S, pos.z / 2f * RTM_S)) })
                e.components.set(ModelComponent(MeshResource.createBox(Vector3(0.30f, 0.004f, -pos.z), 0.002f), pm))
                content.addEntity(e); pathMats.add(pm)
            }

            // 空气里的浮尘
            val motePlane = MeshResource.createPlane(0.018f, 0.018f, 0.001f)
            val rnd = java.util.Random(21)
            for (i in 0 until 26) {
                val bx = -2.4f + rnd.nextFloat() * 4.8f
                val by = 0.35f + rnd.nextFloat() * 2.1f
                val bz = -3.0f + rnd.nextFloat() * 2.6f
                val mm = m(tGlow, Color4(1f, 0.90f, 0.72f, 1f), add = true, op = 0.14f)
                val e = Entity()
                val tr = TransformComponent().apply { setPosition(Vector3(bx * RTM_S, (by - 1.0f) * RTM_S, bz * RTM_S)) }
                e.components.set(tr)
                e.components.set(ModelComponent(motePlane, mm))
                content.addEntity(e)
                moteMats.add(mm); moteTrs.add(tr); moteBase.add(Vector3(bx, by, bz)); motePhase.add(rnd.nextFloat() * 6.28f)
            }

            // 注视点
            val gazeM = UnlitMaterial.create().apply {
                setBaseColor(Color4(1f, 0.95f, 0.85f, 1f))
                setBlendingMode(BlendingMode.ADD); setDepthWrite(false); setOpacity(0.55f)
            }
            val gazeEntity = Entity()
            val gazeComp = TransformComponent().apply { setPosition(Vector3(aim[0], aim[1], aim[2])) }
            gazeEntity.components.set(gazeComp)
            gazeEntity.components.set(ModelComponent(MeshResource.createSphere(0.016f), gazeM))
            content.addEntity(gazeEntity)
            gazeTr = gazeComp; gazeMat = gazeM

            // 回放时浮起的记忆卡
            val cm = UnlitMaterial.create().apply {
                setBlendingMode(BlendingMode.TRANSPARENT); setDepthWrite(false); setOpacity(0f)
                makeCardTexture(memories[0].place, lineFor(0))?.let { setBaseColorTexture(it) }
            }
            val cardEntity = Entity()
            val cardComp = TransformComponent().apply { setPosition(Vector3(0f, (1.7f - 1.0f) * RTM_S, -1.7f * RTM_S)) }
            cardEntity.components.set(cardComp)
            cardEntity.components.set(ModelComponent(MeshResource.createPlane(0.42f, 0.26f, 0.002f), cm))
            content.addEntity(cardEntity)
            cardMat = cm; cardTr = cardComp

        },
        attachments = {},
        update = { _, _ ->
            val now = System.nanoTime()
            val dt = ((now - frameClock[0]) / 1_000_000_000.0).coerceIn(0.0, 0.12)
            frameClock[0] = now
            val t = (now % 1_000_000_000L) / 1_000_000_000.0
            val k = (dt * 14.0).coerceAtMost(1.0).toFloat()
            aim[0] += (aimTarget[0] - aim[0]) * k
            aim[1] += (aimTarget[1] - aim[1]) * k
            aim[2] += (aimTarget[2] - aim[2]) * k
            gazeTr?.setPosition(Vector3(aim[0], aim[1], aim[2]))
            gazeMat?.setOpacity((0.38 + 0.20 * sin(t * 6.0)).toFloat())
            seedMats.forEachIndexed { i, material ->
                val pinnedNow = i in pinned
                val op = when {
                    i == replaying -> (0.82 + 0.18 * sin(t * 7.0)).toFloat()
                    pinnedNow -> (0.88 + 0.12 * sin(t * 2.2 + i)).toFloat()
                    else -> (0.44 + 0.12 * sin(t * 1.6 + i * 2.0)).toFloat()
                }
                material.setOpacity(op)
                haloMats.getOrNull(i)?.setOpacity(if (pinnedNow) (0.48 + 0.10 * sin(t * 2.0)).toFloat() else 0.18f)
                beamMats.getOrNull(i)?.setOpacity(if (pinnedNow) 0.40f else 0.10f)
                poolMats.getOrNull(i)?.setOpacity(
                    when {
                        i == replaying -> (0.46 + 0.26 * sin(t * 6.5)).toFloat()
                        pinnedNow -> 0.34f
                        else -> 0.08f
                    }
                )
                pathMats.getOrNull(i)?.setOpacity(if (i == replaying) (0.40 + 0.20 * sin(t * 5.0)).toFloat() else 0f)
            }
            moteTrs.forEachIndexed { i, tr ->
                val ph = motePhase[i]
                val b = moteBase[i]
                tr.setPosition(
                    Vector3(
                        (b.x + 0.06f * sin(t * 0.45 + ph)).toFloat(),
                        (b.y + 0.05f * sin(t * 0.62 + ph * 2f)).toFloat(),
                        (b.z + 0.05f * cos(t * 0.38 + ph)).toFloat()
                    )
                )
                moteMats[i].setOpacity((0.08f + 0.06 * sin(t * 1.1 + ph)).toFloat())
            }
            cardMat?.setOpacity(if (replaying >= 0) 0.92f else 0f)
            if (replaying >= 0) {
                val pos = seedPositions[replaying]
                cardTr?.setPosition(Vector3(pos.x * RTM_S, ((pos.y + 0.40f - 1.0f + 0.010f * sin(t * 1.8)) * RTM_S).toFloat(), (pos.z + 0.02f) * RTM_S))
            }
        }
    )
    }
}


@Composable
private fun MemoryCardPanel(place: String, line: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F1E7))
            .padding(20.dp)
    ) {
        Text("· " + place, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Text(line, fontSize = 20.sp)
        Spacer(Modifier.height(10.dp))
        Text("没有消失，只是留在原地。", fontSize = 11.sp)
    }
}

@Composable
fun StageProbeScene() {
    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, _ ->
            val e = Entity()
            e.components.set(TransformComponent().apply { setPosition(Vector3(0f, 0f, -0.8f)) })
            e.components.set(
                ModelComponent(
                    MeshResource.createBox(Vector3(0.5f, 0.5f, 0.5f), 0.01f),
                    UnlitMaterial.create().apply { setBaseColor(Color4(1f, 0.05f, 0.05f, 1f)) }
                )
            )
            content.addEntity(e)
        },
        attachments = {}
    )
}

@Composable
fun WinProbe() {
    Box(Modifier.fillMaxSize()) {
        SpatialView(
            Modifier.fillMaxSize(),
            initial = { content, _ ->
                fun cube(x: Float, y: Float, z: Float, sz: Float, c: Color4) {
                    val e = Entity()
                    e.components.set(TransformComponent().apply { setPosition(Vector3(x, y, z)) })
                    e.components.set(ModelComponent(
                        MeshResource.createBox(Vector3(sz, sz, 0.02f), 0.002f),
                        UnlitMaterial.create().apply { setBaseColor(c) }
                    ))
                    content.addEntity(e)
                }
                cube(-0.20f, 0.10f, -0.18f, 0.10f, Color4(1f, 0.15f, 0.15f, 1f))
                cube(0.00f, 0.10f, -0.25f, 0.10f, Color4(0.15f, 1f, 0.35f, 1f))
                cube(0.20f, 0.10f, -0.32f, 0.10f, Color4(0.2f, 0.45f, 1f, 1f))
                Log.i("RTM_PROBE", "cubes added")
            },
            attachments = { },
            update = { _, _ -> }
        )
    }
}
