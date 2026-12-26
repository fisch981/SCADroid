package de.fisch981.scadroid.ui.viewport

import android.opengl.GLSurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.max
import de.fisch981.scadroid.engine.ScadGlRenderer
import de.fisch981.scadroid.engine.TriangleMesh
import de.fisch981.scadroid.model.RenderState
import de.fisch981.scadroid.ui.i18n.LocalStrings
import de.fisch981.scadroid.ui.theme.DarkBorder
import de.fisch981.scadroid.ui.theme.DarkSurface
import de.fisch981.scadroid.ui.theme.ScadGold

@Composable
fun ViewportScreen(
    renderState: RenderState,
    mesh: TriangleMesh,
    modifier: Modifier = Modifier,
    glSurfaceContent: (@Composable () -> Unit)? = null
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val renderer = remember { ScadGlRenderer() }
    val prevCenter = remember { androidx.compose.runtime.mutableStateOf<de.fisch981.scadroid.engine.Vector3?>(null) }
    val prevRadius = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

    // Aktualisiere das gerenderte Mesh bei Änderungen und zentriere die Kamera bei neuen Modellen automatisch
    LaunchedEffect(mesh) {
        renderer.currentMesh = mesh
        if (mesh.triangleCount > 0) {
            val oldCenter = prevCenter.value
            val oldRad = prevRadius.floatValue
            val centerShift = if (oldCenter != null) (mesh.center - oldCenter).length() else Float.MAX_VALUE
            val radiusRatio = if (oldRad > 0.01f) max(mesh.boundingRadius / oldRad, oldRad / max(mesh.boundingRadius, 0.01f)) else Float.MAX_VALUE
            if (oldCenter == null || oldRad <= 0.01f || centerShift > max(oldRad, mesh.boundingRadius) * 0.45f || radiusRatio > 1.6f) {
                renderer.resetCamera(mesh)
            }
            prevCenter.value = mesh.center
            prevRadius.floatValue = mesh.boundingRadius
        } else {
            prevCenter.value = null
            prevRadius.floatValue = 0f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF101216))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedChanges = event.changes.filter { it.pressed }
                        val count = pressedChanges.size

                        if (count == 1) {
                            // 1 Finger: Drehung (Rotation um Zielpunkt / Drehpunkt)
                            val change = pressedChanges[0]
                            val delta = change.position - change.previousPosition
                            if (delta.x != 0f || delta.y != 0f) {
                                renderer.yaw = (renderer.yaw + delta.x * 0.35f) % 360f
                                renderer.pitch = (renderer.pitch + delta.y * 0.25f).coerceIn(-85f, 85f)
                                change.consume()
                            }
                        } else if (count >= 2) {
                            // 2 Finger: Drehpunkt per Touch verschieben (Pan) & Pinch-to-Zoom
                            val p1 = pressedChanges[0].position
                            val p2 = pressedChanges[1].position
                            val prev1 = pressedChanges[0].previousPosition
                            val prev2 = pressedChanges[1].previousPosition

                            // 1. Zoom
                            val currentDist = (p1 - p2).getDistance()
                            val prevDist = (prev1 - prev2).getDistance()
                            if (prevDist > 1f && currentDist > 1f) {
                                val zoomRatio = currentDist / prevDist
                                if (zoomRatio > 0f) {
                                    renderer.distance = (renderer.distance / zoomRatio).coerceIn(10f, 600f)
                                }
                            }

                            // 2. Pan: Mittelpunkt der 2 Finger verschiebt den Drehpunkt
                            val currentCenter = (p1 + p2) / 2f
                            val prevCenter = (prev1 + prev2) / 2f
                            val panDelta = currentCenter - prevCenter
                            if (panDelta.x != 0f || panDelta.y != 0f) {
                                renderer.panCamera(panDelta.x, panDelta.y)
                            }

                            pressedChanges.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        // Native OpenGL ES 3.0 Surface (or static preview override in screenshot tests)
        if (glSurfaceContent != null) {
            glSurfaceContent()
        } else {
            AndroidView(
                factory = { context ->
                    GLSurfaceView(context).apply {
                        setEGLContextClientVersion(3)
                        setRenderer(renderer)
                        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Overlay HUD & Stats
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xDD181A20)),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2A2D35))
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.ViewInAr,
                            contentDescription = null,
                            tint = ScadGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.viewportHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = ScadGold,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.size(4.dp))

                    when (renderState) {
                        is RenderState.Ready -> {
                            if (mesh.triangleCount == 0) {
                                Text(
                                    text = strings.viewportEmpty,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB0B0B0)
                                )
                            } else {
                                Text(
                                    text = strings.viewportModelInfo(mesh.triangleCount, mesh.vertexCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.viewportDimensions(
                                        (mesh.maxBound.x - mesh.minBound.x).toInt(),
                                        (mesh.maxBound.y - mesh.minBound.y).toInt(),
                                        (mesh.maxBound.z - mesh.minBound.z).toInt()
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB0B0B0)
                                )
                            }
                            Text(
                                text = strings.viewportEvalTime(renderState.evaluationTimeMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF81C784)
                            )
                        }
                        is RenderState.Evaluating -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = ScadGold
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = renderState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ScadGold
                                )
                            }
                        }
                        is RenderState.Error -> {
                            Text(
                                text = strings.viewportError(renderState.message),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        RenderState.Idle -> {
                            Text(
                                text = strings.viewportIdle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFAAAAAA)
                            )
                        }
                    }
                }
            }
        }

        // Kamera-Schnellwahltasten (Rechts Unten)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Isometric Standardansicht
            SmallFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    renderer.yaw = 45f
                    renderer.pitch = 30f
                    renderer.distance = max(mesh.boundingRadius * 2.8f, 40f)
                    renderer.panX = 0f
                    renderer.panY = 0f
                },
                containerColor = Color(0xFF242730),
                contentColor = Color.White,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text("3D", style = MaterialTheme.typography.labelMedium)
            }

            // Draufsicht (Top)
            SmallFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    renderer.yaw = 0f
                    renderer.pitch = 89.9f
                    renderer.distance = max(mesh.boundingRadius * 2.5f, 40f)
                },
                containerColor = Color(0xFF242730),
                contentColor = Color.White,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text(strings.viewportTopButton, style = MaterialTheme.typography.labelMedium)
            }

            // Fit / Reset Center
            SmallFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    renderer.resetCamera(mesh)
                },
                containerColor = ScadGold,
                contentColor = Color(0xFF121212)
            ) {
                Icon(Icons.Default.FitScreen, contentDescription = strings.viewportCenterButton)
            }
        }
    }
}
