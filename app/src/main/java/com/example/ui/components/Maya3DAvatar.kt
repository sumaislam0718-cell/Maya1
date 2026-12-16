package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.MayaAccessory
import com.example.data.MayaEmotion
import com.example.data.MayaHairStyle
import com.example.data.MayaLookConfig
import com.example.data.MayaSceneTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Maya3DAvatar(
    emotion: MayaEmotion,
    intensity: Float,
    speechAmplitude: Float,
    isListening: Boolean,
    isThinking: Boolean,
    tiltX: Float,
    tiltY: Float,
    isGoodUserMood: Boolean = false,
    flyingKissNonce: Int = 0,
    lookConfig: MayaLookConfig = MayaLookConfig(),
    customBgBitmap: Bitmap? = null,
    onAvatarTapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "maya_flowing_3d_loop")

    val breath by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    // Continuous smooth wind wave phase for flying hair strands & floating breeze motes
    val windPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "windPhase"
    )

    // Secondary slower gust modulation so the wind feels natural and alive
    val breezeGust by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(4300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breezeGust"
    )

    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    val lipSyllablePhase by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(140, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lipSyllable"
    )

    val tearDropProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1450, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "teardrop"
    )

    val heartFloatCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heartFloat"
    )

    // Natural eye blinking
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(emotion) {
        while (true) {
            delay(if (emotion == MayaEmotion.SLEEPY) 1900L else 3200L)
            isBlinking = true
            delay(125L)
            isBlinking = false
        }
    }

    // Playful periodic wink
    var isWinking by remember { mutableStateOf(false) }
    LaunchedEffect(emotion, isGoodUserMood) {
        while (true) {
            val waitMs = if (isGoodUserMood) 4600L else 6600L
            delay(waitMs)
            if (emotion != MayaEmotion.CRYING && emotion != MayaEmotion.SLEEPY) {
                isWinking = true
                delay(430L)
                isWinking = false
            }
        }
    }

    // Flying kiss burst state when mood is good or triggered
    var isKissBurstActive by remember { mutableStateOf(false) }

    LaunchedEffect(emotion, flyingKissNonce) {
        if (emotion == MayaEmotion.FLYING_KISS || flyingKissNonce > 0) {
            isKissBurstActive = true
            isWinking = true
            delay(480L)
            isWinking = false
            delay(1900L)
            if (emotion != MayaEmotion.FLYING_KISS) {
                isKissBurstActive = false
            }
        }
    }

    LaunchedEffect(isGoodUserMood, emotion) {
        if (isGoodUserMood && emotion != MayaEmotion.CRYING && emotion != MayaEmotion.SLEEPY) {
            while (true) {
                delay(8500L)
                isKissBurstActive = true
                isWinking = true
                delay(450L)
                isWinking = false
                delay(1800L)
                if (emotion != MayaEmotion.FLYING_KISS) {
                    isKissBurstActive = false
                }
            }
        } else if (emotion != MayaEmotion.FLYING_KISS) {
            isKissBurstActive = false
        }
    }

    val kissFactor by animateFloatAsState(
        targetValue = if (emotion == MayaEmotion.FLYING_KISS || isKissBurstActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "kissFactor"
    )

    val winkFactor by animateFloatAsState(
        targetValue = if (isWinking) 1f else 0f,
        animationSpec = tween(140),
        label = "winkFactor"
    )

    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }

    val smoothAmp by animateFloatAsState(
        targetValue = speechAmplitude.coerceIn(0f, 1f),
        animationSpec = tween(80),
        label = "amp"
    )
    val smoothYaw by animateFloatAsState(
        targetValue = (tiltX * 2.2f + dragYaw).coerceIn(-16f, 16f),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
        label = "yaw"
    )
    val smoothPitch by animateFloatAsState(
        targetValue = (tiltY * 1.8f + dragPitch).coerceIn(-12f, 12f),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
        label = "pitch"
    )

    val primaryGlow by animateColorAsState(
        targetValue = emotion.primaryColor,
        animationSpec = tween(550),
        label = "primaryGlow"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = emotion.secondaryColor,
        animationSpec = tween(550),
        label = "secondaryGlow"
    )

    val eyeSquint by animateFloatAsState(
        targetValue = when {
            isBlinking -> 0.08f
            emotion == MayaEmotion.SLEEPY -> 0.34f
            emotion == MayaEmotion.LAUGHING -> 0.16f
            emotion == MayaEmotion.CRYING -> 0.68f
            else -> 1f
        },
        animationSpec = tween(120),
        label = "eyeSquint"
    )

    val customImageBitmap = remember(customBgBitmap) {
        customBgBitmap?.asImageBitmap()
    }

    val dressPrimary by animateColorAsState(
        targetValue = lookConfig.dressPalette.primary,
        animationSpec = tween(450),
        label = "dressPrimary"
    )
    val dressSecondary by animateColorAsState(
        targetValue = lookConfig.dressPalette.secondary,
        animationSpec = tween(450),
        label = "dressSecondary"
    )

    Box(
        modifier = modifier
            .semantics { contentDescription = "মায়ার উড়ন্ত চুলসহ থ্রিডি সিন: ${emotion.bengaliLabel}" }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onAvatarTapped() })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        dragYaw = 0f
                        dragPitch = 0f
                    },
                    onDragCancel = {
                        dragYaw = 0f
                        dragPitch = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    dragYaw = (dragYaw + dragAmount.x * 0.14f).coerceIn(-16f, 16f)
                    dragPitch = (dragPitch + dragAmount.y * 0.14f).coerceIn(-12f, 12f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val sceneScale = minOf(w, h)
            val headR = sceneScale * 0.228f

            val px = smoothYaw * (sceneScale * 0.0045f)
            val py = smoothPitch * (sceneScale * 0.0038f)
            val breathOffset = breath * sceneScale * 0.011f

            // Wind strength responds to breeze gust, emotion excitement & speaking energy
            val emotionWindBoost = when (emotion) {
                MayaEmotion.EXCITED, MayaEmotion.FLYING_KISS -> 1.25f
                MayaEmotion.LAUGHING -> 1.15f
                else -> 1.0f
            }
            val windStrength = breezeGust * emotionWindBoost + smoothAmp * 0.22f

            // 1. Scene Backdrop (Cosmic Night, Rainy Window, Starry Fireflies, Cozy Cafe, or Custom Photo)
            drawSceneBackdrop(
                sceneTheme = lookConfig.sceneTheme,
                customImageBitmap = customImageBitmap,
                cx = cx,
                cy = cy,
                px = px,
                py = py,
                sceneScale = sceneScale,
                windPhase = windPhase,
                primaryGlow = primaryGlow,
                secondaryGlow = secondaryGlow,
                intensity = intensity,
                smoothAmp = smoothAmp
            )

            // Listening / Thinking holographic orbital ring behind her
            if (isListening || isThinking) {
                rotate(orbitAngle, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                primaryGlow.copy(alpha = 0.85f),
                                secondaryGlow.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        ),
                        startAngle = 0f,
                        sweepAngle = 215f,
                        useCenter = false,
                        topLeft = Offset(cx - sceneScale * 0.44f, cy - sceneScale * 0.44f),
                        size = Size(sceneScale * 0.88f, sceneScale * 0.88f),
                        style = Stroke(width = sceneScale * 0.011f, cap = StrokeCap.Round)
                    )
                }
            }

            val headCenter = Offset(
                cx + px * 0.85f,
                cy - sceneScale * 0.06f + py * 0.75f + breathOffset
            )

            // 2. Flowing, Billowing Wind-Blown Back Hair Mass & Flying Strands (styled by HairStyle)
            drawBillowingBackHair(
                headCenter = headCenter,
                headR = headR,
                hairStyle = lookConfig.hairStyle,
                windPhase = windPhase,
                windStrength = windStrength,
                tiltOffset = px * 0.45f,
                primaryGlow = primaryGlow,
                secondaryGlow = secondaryGlow
            )

            // 3. 3D Shaded Neck, Collarbones & Flowing Dress Shoulders
            val bodyY = headCenter.y + headR * 0.94f + breathOffset * 0.35f
            val neckW = headR * 0.40f
            val neckH = headR * 0.54f

            val chestSkinPath = Path().apply {
                moveTo(headCenter.x - headR * 1.12f, bodyY + headR * 0.62f)
                cubicTo(
                    headCenter.x - headR * 0.92f,
                    bodyY + headR * 0.14f,
                    headCenter.x - neckW * 0.5f,
                    bodyY + headR * 0.12f,
                    headCenter.x - neckW * 0.45f,
                    bodyY - headR * 0.18f
                )
                lineTo(headCenter.x + neckW * 0.45f, bodyY - headR * 0.18f)
                cubicTo(
                    headCenter.x + neckW * 0.5f,
                    bodyY + headR * 0.12f,
                    headCenter.x + headR * 0.92f,
                    bodyY + headR * 0.14f,
                    headCenter.x + headR * 1.12f,
                    bodyY + headR * 0.62f
                )
                close()
            }
            drawPath(
                path = chestSkinPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF3C5B3), Color(0xFFFFDFD2), Color(0xFFE7AD9A)),
                    startY = bodyY - headR * 0.2f,
                    endY = bodyY + headR * 0.7f
                )
            )

            // 3D Chin shadow on neck
            drawOval(
                color = Color(0xFF8C4C4B).copy(alpha = 0.28f),
                topLeft = Offset(headCenter.x - neckW * 0.54f, bodyY - headR * 0.14f),
                size = Size(neckW * 1.08f, neckH * 0.46f)
            )

            val dressPath = Path().apply {
                moveTo(headCenter.x - headR * 1.44f, headCenter.y + headR * 2.34f)
                cubicTo(
                    headCenter.x - headR * 1.32f,
                    bodyY + headR * 0.40f,
                    headCenter.x - headR * 0.72f,
                    bodyY + headR * 0.22f,
                    headCenter.x - neckW * 0.88f,
                    bodyY + headR * 0.24f
                )
                quadraticTo(
                    headCenter.x,
                    bodyY + headR * 0.60f,
                    headCenter.x + neckW * 0.88f,
                    bodyY + headR * 0.24f
                )
                cubicTo(
                    headCenter.x + headR * 0.72f,
                    bodyY + headR * 0.22f,
                    headCenter.x + headR * 1.32f,
                    bodyY + headR * 0.40f,
                    headCenter.x + headR * 1.44f,
                    headCenter.y + headR * 2.34f
                )
                close()
            }
            drawPath(
                path = dressPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        dressPrimary.copy(alpha = 0.92f),
                        dressSecondary.copy(alpha = 0.86f),
                        Color(0xFF1A1230)
                    ),
                    start = Offset(headCenter.x - headR, bodyY + headR * 0.2f),
                    end = Offset(headCenter.x + headR, bodyY + headR * 1.45f)
                )
            )
            drawPath(
                path = dressPath,
                color = Color.White.copy(alpha = 0.25f),
                style = Stroke(width = headR * 0.025f)
            )

            // Necklace / Choker / Pendant Accessory
            when (lookConfig.accessory) {
                MayaAccessory.SPARKLE_CHOKER -> {
                    drawArc(
                        color = Color(0xFF1E1B4B),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(headCenter.x - headR * 0.29f, bodyY - headR * 0.05f),
                        size = Size(headR * 0.58f, headR * 0.24f),
                        style = Stroke(width = headR * 0.065f, cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = Color(0xFFE0F2FE),
                        radius = headR * 0.058f,
                        center = Offset(headCenter.x, bodyY + headR * 0.19f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = headR * 0.025f,
                        center = Offset(headCenter.x - headR * 0.015f, bodyY + headR * 0.175f)
                    )
                }
                else -> {
                    drawArc(
                        color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                        startAngle = 22f,
                        sweepAngle = 136f,
                        useCenter = false,
                        topLeft = Offset(headCenter.x - headR * 0.42f, bodyY - headR * 0.02f),
                        size = Size(headR * 0.84f, headR * 0.46f),
                        style = Stroke(width = headR * 0.022f)
                    )
                    drawCircle(
                        color = if (lookConfig.accessory == MayaAccessory.PEARL_PENDANT) {
                            Color(0xFFFFF1F2)
                        } else {
                            Color(0xFFFDE047)
                        },
                        radius = headR * 0.055f,
                        center = Offset(headCenter.x, bodyY + headR * 0.45f)
                    )
                }
            }

            // 4. Ears & Pearl Earrings
            listOf(-1f, 1f).forEach { side ->
                val earCenter = Offset(
                    headCenter.x + side * headR * 0.92f - px * 0.15f,
                    headCenter.y + headR * 0.14f
                )
                drawOval(
                    color = Color(0xFFE7AF9D),
                    topLeft = Offset(earCenter.x - headR * 0.13f, earCenter.y - headR * 0.21f),
                    size = Size(headR * 0.26f, headR * 0.42f)
                )
                drawCircle(
                    color = Color(0xFFFFF1F2),
                    radius = headR * 0.06f,
                    center = Offset(earCenter.x, earCenter.y + headR * 0.21f)
                )
            }

            // 5. 3D Sculpted Face Silhouette
            val facePath = Path().apply {
                moveTo(headCenter.x, headCenter.y - headR * 1.02f)
                cubicTo(
                    headCenter.x + headR * 0.98f,
                    headCenter.y - headR * 1.0f,
                    headCenter.x + headR * 1.02f,
                    headCenter.y + headR * 0.24f,
                    headCenter.x + headR * 0.62f,
                    headCenter.y + headR * 0.78f
                )
                quadraticTo(
                    headCenter.x,
                    headCenter.y + headR * 1.18f,
                    headCenter.x - headR * 0.62f,
                    headCenter.y + headR * 0.78f
                )
                cubicTo(
                    headCenter.x - headR * 1.02f,
                    headCenter.y + headR * 0.24f,
                    headCenter.x - headR * 0.98f,
                    headCenter.y - headR * 1.0f,
                    headCenter.x,
                    headCenter.y - headR * 1.02f
                )
                close()
            }
            drawPath(
                path = facePath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF0E8),
                        Color(0xFFFFD8C8),
                        Color(0xFFF3BCA8),
                        Color(0xFFD99582)
                    ),
                    center = Offset(headCenter.x - headR * 0.18f + px * 0.5f, headCenter.y - headR * 0.12f),
                    radius = headR * 1.35f
                )
            )
            // Soft silhouette rim light along cheek & jaw edge
            drawPath(
                path = facePath,
                color = primaryGlow.copy(alpha = 0.22f),
                style = Stroke(width = headR * 0.025f)
            )

            // Cheek Blush
            val blushAlpha = when (emotion) {
                MayaEmotion.LAUGHING, MayaEmotion.FLYING_KISS -> 0.45f
                MayaEmotion.CARING, MayaEmotion.HAPPY -> 0.34f
                MayaEmotion.CRYING -> 0.24f
                else -> 0.25f + kissFactor * 0.2f
            }
            listOf(-1f, 1f).forEach { side ->
                val cheekCenter = Offset(
                    headCenter.x + side * headR * 0.52f + px * 0.4f,
                    headCenter.y + headR * 0.26f + py * 0.3f
                )
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFB7185).copy(alpha = blushAlpha),
                            Color.Transparent
                        ),
                        center = cheekCenter,
                        radius = headR * 0.26f
                    ),
                    topLeft = Offset(cheekCenter.x - headR * 0.26f, cheekCenter.y - headR * 0.16f),
                    size = Size(headR * 0.52f, headR * 0.32f)
                )
            }

            // 6. Soulful 3D Eyes, Lashes & Eyebrows (with Blink & Playful Wink)
            val eyeY = headCenter.y - headR * 0.04f + py * 0.6f
            val eyeSpacing = headR * 0.41f
            val leftEyeCenter = Offset(headCenter.x - eyeSpacing + px * 0.65f, eyeY)
            val rightEyeCenter = Offset(headCenter.x + eyeSpacing + px * 0.65f, eyeY)

            draw3DFlowingGirlEye(
                center = leftEyeCenter,
                headR = headR,
                isLeft = true,
                emotion = emotion,
                squintFactor = eyeSquint,
                winkFactor = 0f,
                gazeOffset = Offset(px * 0.14f, py * 0.12f),
                irisAccent = primaryGlow
            )
            draw3DFlowingGirlEye(
                center = rightEyeCenter,
                headR = headR,
                isLeft = false,
                emotion = emotion,
                squintFactor = eyeSquint,
                winkFactor = winkFactor,
                gazeOffset = Offset(px * 0.14f, py * 0.12f),
                irisAccent = primaryGlow
            )

            // Glistening Teardrops when crying
            if (emotion == MayaEmotion.CRYING) {
                listOf(-1f, 1f).forEachIndexed { idx, side ->
                    val dropOffset = ((tearDropProgress + idx * 0.42f) % 1f)
                    val tx = headCenter.x + side * eyeSpacing + px * 0.5f
                    val ty = eyeY + headR * 0.18f + dropOffset * headR * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8)),
                            center = Offset(tx - headR * 0.015f, ty - headR * 0.015f),
                            radius = headR * 0.08f
                        ),
                        radius = headR * 0.068f * (1f - dropOffset * 0.22f),
                        center = Offset(tx, ty)
                    )
                }
            }

            // 7. Delicate Nose Highlight
            val noseX = headCenter.x + px * 0.7f
            val noseY = headCenter.y + headR * 0.24f + py * 0.5f
            drawArc(
                color = Color(0xFFD58F7B).copy(alpha = 0.65f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(noseX - headR * 0.08f, noseY - headR * 0.04f),
                size = Size(headR * 0.16f, headR * 0.1f),
                style = Stroke(width = headR * 0.025f, cap = StrokeCap.Round)
            )

            // 8. Lip-Syncing 3D Lips & Kissing Pucker
            val mouthCenter = Offset(
                headCenter.x + px * 0.65f,
                headCenter.y + headR * 0.56f + py * 0.45f
            )
            val speakingOpen = if (smoothAmp > 0.04f) {
                (smoothAmp * lipSyllablePhase).coerceIn(0f, 1f)
            } else {
                0f
            }
            drawFlowingGirlLips(
                center = mouthCenter,
                headR = headR,
                emotion = emotion,
                speakingOpen = speakingOpen,
                kissFactor = kissFactor
            )

            // 9. Wind-Blown Front Side Locks, Fluttering Wispy Strands & Parted Bangs
            drawFlyingFrontHairAndStrands(
                headCenter = headCenter,
                headR = headR,
                hairStyle = lookConfig.hairStyle,
                accessory = lookConfig.accessory,
                windPhase = windPhase,
                windStrength = windStrength,
                tiltOffset = px * 0.55f,
                accentColor = dressPrimary
            )

            // 10. Sculpted Hand & Floating 3D Hearts during Flying Kiss
            if (kissFactor > 0.08f) {
                drawFlyingKissAndHearts(
                    mouthCenter = mouthCenter,
                    headR = headR,
                    sceneScale = sceneScale,
                    kissFactor = kissFactor,
                    heartFloatCycle = heartFloatCycle
                )
            }
        }
    }
}

private fun DrawScope.drawSceneBackdrop(
    sceneTheme: MayaSceneTheme,
    customImageBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    cx: Float,
    cy: Float,
    px: Float,
    py: Float,
    sceneScale: Float,
    windPhase: Float,
    primaryGlow: Color,
    secondaryGlow: Color,
    intensity: Float,
    smoothAmp: Float
) {
    if (sceneTheme == MayaSceneTheme.CUSTOM_PHOTO && customImageBitmap != null) {
        val clipCircle = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cx - sceneScale * 0.49f,
                    top = cy - sceneScale * 0.49f,
                    right = cx + sceneScale * 0.49f,
                    bottom = cy + sceneScale * 0.49f
                )
            )
        }
        clipPath(clipCircle) {
            drawImage(
                image = customImageBitmap,
                dstOffset = IntOffset((cx - sceneScale * 0.5f).toInt(), (cy - sceneScale * 0.5f).toInt()),
                dstSize = IntSize(sceneScale.toInt().coerceAtLeast(1), sceneScale.toInt().coerceAtLeast(1)),
                alpha = 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF070B19).copy(alpha = 0.65f)),
                    center = Offset(cx, cy),
                    radius = sceneScale * 0.50f
                ),
                radius = sceneScale * 0.50f,
                center = Offset(cx, cy)
            )
        }
        return
    }

    val (topCol, midCol) = when (sceneTheme) {
        MayaSceneTheme.RAINY_WINDOW -> Color(0xFF38BDF8) to Color(0xFF1E293B)
        MayaSceneTheme.STARRY_FIREFLIES -> Color(0xFF34D399) to Color(0xFF1E1B4B)
        MayaSceneTheme.COZY_CAFE -> Color(0xFFF59E0B) to Color(0xFF451A03)
        else -> primaryGlow to secondaryGlow
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                topCol.copy(alpha = 0.42f + intensity * 0.14f + smoothAmp * 0.12f),
                midCol.copy(alpha = 0.26f),
                Color(0xFF0A0F24).copy(alpha = 0.82f),
                Color.Transparent
            ),
            center = Offset(cx - px * 0.4f, cy - py * 0.4f),
            radius = sceneScale * 0.54f
        ),
        radius = sceneScale * 0.54f,
        center = Offset(cx, cy)
    )

    when (sceneTheme) {
        MayaSceneTheme.RAINY_WINDOW -> {
            val baseT = windPhase / (2f * PI.toFloat())
            for (i in 0 until 14) {
                val t = (baseT * 1.8f + i * 0.13f) % 1f
                val rx = cx - sceneScale * 0.38f + (i % 7) * sceneScale * 0.125f - t * sceneScale * 0.08f
                val ry = cy - sceneScale * 0.44f + t * sceneScale * 0.88f
                drawLine(
                    color = Color(0xFFBAE6FD).copy(alpha = (sin(t * PI.toFloat()) * 0.48f).coerceIn(0f, 0.48f)),
                    start = Offset(rx, ry),
                    end = Offset(rx - sceneScale * 0.025f, ry + sceneScale * 0.07f),
                    strokeWidth = sceneScale * 0.0045f,
                    cap = StrokeCap.Round
                )
            }
        }
        MayaSceneTheme.STARRY_FIREFLIES -> {
            for (i in 0 until 10) {
                val t = ((windPhase / (2f * PI.toFloat())) + i * 0.1f) % 1f
                val fx = cx + cos(i * 1.7f + t * 4f) * sceneScale * 0.36f
                val fy = cy + sin(i * 2.1f + t * 3f) * sceneScale * 0.34f
                val glow = (0.3f + 0.7f * abs(sin(windPhase + i))).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(0xFFBEF264).copy(alpha = 0.65f * glow),
                    radius = sceneScale * 0.012f,
                    center = Offset(fx, fy)
                )
                drawCircle(
                    color = Color(0xFFBEF264).copy(alpha = 0.18f * glow),
                    radius = sceneScale * 0.035f,
                    center = Offset(fx, fy)
                )
            }
        }
        MayaSceneTheme.COZY_CAFE -> {
            for (i in 0 until 7) {
                val bx = cx + cos(i * 1.4f) * sceneScale * 0.34f
                val by = cy + sin(i * 1.9f) * sceneScale * 0.32f
                drawCircle(
                    color = Color(0xFFFBBF24).copy(alpha = 0.14f + 0.08f * sin(windPhase + i)),
                    radius = sceneScale * (0.045f + (i % 3) * 0.018f),
                    center = Offset(bx, by)
                )
            }
        }
        else -> {
            for (i in 0 until 8) {
                val t = ((windPhase / (2f * PI.toFloat())) + i * 0.125f) % 1f
                val mx = cx - sceneScale * 0.45f + t * sceneScale * 0.92f
                val my = cy + sceneScale * (0.28f - i * 0.07f) + sin(t * 6f + i) * sceneScale * 0.05f
                val mAlpha = (sin(t * PI.toFloat()) * 0.55f).coerceIn(0f, 0.55f)
                drawCircle(
                    color = (if (i % 2 == 0) primaryGlow else Color(0xFFFDE68A)).copy(alpha = mAlpha),
                    radius = sceneScale * (0.010f + (i % 3) * 0.005f),
                    center = Offset(mx, my)
                )
            }
        }
    }
}

private fun DrawScope.drawBillowingBackHair(
    headCenter: Offset,
    headR: Float,
    hairStyle: MayaHairStyle,
    windPhase: Float,
    windStrength: Float,
    tiltOffset: Float,
    primaryGlow: Color,
    secondaryGlow: Color
) {
    val w1 = sin(windPhase) * headR * 0.24f * windStrength
    val w2 = sin(windPhase - 1.1f) * headR * 0.36f * windStrength
    val w3 = cos(windPhase - 0.6f) * headR * 0.28f * windStrength
    val liftY = abs(sin(windPhase * 0.5f)) * headR * 0.16f * windStrength

    if (hairStyle == MayaHairStyle.CUTE_BUN) {
        // Elevated romantic top bun + soft halo behind head
        val bunCenter = Offset(headCenter.x + headR * 0.12f, headCenter.y - headR * 1.24f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF4D3161), Color(0xFF211232), Color(0xFF10071C)),
                center = Offset(bunCenter.x - headR * 0.12f, bunCenter.y - headR * 0.12f),
                radius = headR * 0.58f
            ),
            radius = headR * 0.46f,
            center = bunCenter
        )
        drawArc(
            color = Color(0xFFC4B5FD).copy(alpha = 0.25f),
            startAngle = 200f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(bunCenter.x - headR * 0.34f, bunCenter.y - headR * 0.34f),
            size = Size(headR * 0.68f, headR * 0.45f),
            style = Stroke(width = headR * 0.045f, cap = StrokeCap.Round)
        )
        return
    }

    if (hairStyle == MayaHairStyle.HIGH_PONYTAIL) {
        // High sweeping ponytail flying to the right in the breeze
        val tieCenter = Offset(headCenter.x + headR * 0.46f, headCenter.y - headR * 0.92f)
        val tailPath = Path().apply {
            moveTo(tieCenter.x, tieCenter.y)
            cubicTo(
                tieCenter.x + headR * 0.95f + w1 * 0.8f,
                tieCenter.y - headR * 0.18f - liftY * 0.5f,
                tieCenter.x + headR * 1.48f + w2,
                tieCenter.y + headR * 0.95f - liftY,
                tieCenter.x + headR * 1.05f + w3 * 1.2f,
                headCenter.y + headR * 2.08f - liftY
            )
            cubicTo(
                tieCenter.x + headR * 0.72f + w2 * 0.6f,
                headCenter.y + headR * 1.35f,
                tieCenter.x + headR * 0.52f + w1 * 0.3f,
                headCenter.y + headR * 0.42f,
                tieCenter.x - headR * 0.12f,
                tieCenter.y + headR * 0.16f
            )
            close()
        }
        drawPath(
            path = tailPath,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF472A5E), Color(0xFF211232), Color(0xFF10071C)),
                center = tieCenter,
                radius = headR * 2.6f
            )
        )
        drawCircle(
            color = primaryGlow,
            radius = headR * 0.14f,
            center = tieCenter
        )
        return
    }

    // Main flowing hair cape behind shoulders (FLOWING_LONG)
    val backHairPath = Path().apply {
        moveTo(headCenter.x - headR * 1.18f, headCenter.y - headR * 0.28f)
        cubicTo(
            headCenter.x - headR * 1.56f + w1 * 0.45f + tiltOffset,
            headCenter.y + headR * 0.72f,
            headCenter.x - headR * 1.48f + w2 * 0.85f + tiltOffset,
            headCenter.y + headR * 2.05f - liftY * 0.5f,
            headCenter.x - headR * 0.62f + w2 + tiltOffset,
            headCenter.y + headR * 2.30f - liftY * 0.6f
        )
        lineTo(headCenter.x + headR * 0.96f + w2 * 1.15f + tiltOffset, headCenter.y + headR * 2.25f - liftY)
        cubicTo(
            headCenter.x + headR * 1.88f + w3 * 1.25f + tiltOffset,
            headCenter.y + headR * 1.92f - liftY * 1.1f,
            headCenter.x + headR * 1.72f + w1 * 0.95f + tiltOffset,
            headCenter.y + headR * 0.76f - liftY * 0.4f,
            headCenter.x + headR * 1.16f,
            headCenter.y - headR * 0.28f
        )
        cubicTo(
            headCenter.x + headR * 1.04f,
            headCenter.y - headR * 1.40f,
            headCenter.x - headR * 1.04f,
            headCenter.y - headR * 1.40f,
            headCenter.x - headR * 1.18f,
            headCenter.y - headR * 0.28f
        )
        close()
    }
    drawPath(
        path = backHairPath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF3E2654), Color(0xFF211232), Color(0xFF10071C)),
            center = Offset(headCenter.x - headR * 0.2f, headCenter.y - headR * 0.75f),
            radius = headR * 3.3f
        )
    )

    for (i in 0 until 4) {
        val side = if (i < 2) -1f else 1f
        val idx = i % 2
        val phaseShift = i * 0.95f
        val tipWaveX = sin(windPhase - phaseShift) * headR * (0.34f + idx * 0.16f) * windStrength
        val tipLiftY = (0.25f + abs(cos(windPhase - phaseShift))) * headR * 0.35f * windStrength
        val startY = headCenter.y + headR * (0.12f + idx * 0.45f)

        val strandPath = Path().apply {
            moveTo(headCenter.x + side * headR * 0.95f, startY)
            cubicTo(
                headCenter.x + side * headR * (1.42f + idx * 0.22f) + tipWaveX * 0.4f,
                startY + headR * 0.45f - tipLiftY * 0.35f,
                headCenter.x + side * headR * (1.65f + idx * 0.30f) + tipWaveX * 0.85f,
                startY + headR * 1.10f - tipLiftY * 0.85f,
                headCenter.x + side * headR * (1.92f + idx * 0.26f) + tipWaveX * 1.15f,
                startY + headR * 1.55f - tipLiftY * 1.15f
            )
            cubicTo(
                headCenter.x + side * headR * (1.50f + idx * 0.20f) + tipWaveX * 0.6f,
                startY + headR * 1.24f - tipLiftY * 0.6f,
                headCenter.x + side * headR * (1.28f + idx * 0.12f) + tipWaveX * 0.25f,
                startY + headR * 0.68f - tipLiftY * 0.2f,
                headCenter.x + side * headR * 0.86f,
                startY + headR * 0.22f
            )
            close()
        }
        drawPath(
            path = strandPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF28163C),
                    (if (idx == 0) primaryGlow else secondaryGlow).copy(alpha = 0.28f)
                )
            )
        )
    }
}

private fun DrawScope.drawFlyingFrontHairAndStrands(
    headCenter: Offset,
    headR: Float,
    hairStyle: MayaHairStyle,
    accessory: MayaAccessory,
    windPhase: Float,
    windStrength: Float,
    tiltOffset: Float,
    accentColor: Color
) {
    // Sweeping Crown & Animated Fluttering Forehead Bangs
    val bangFlutter = sin(windPhase + 0.5f) * headR * 0.08f * windStrength
    val crownPath = Path().apply {
        moveTo(headCenter.x - headR * 1.05f, headCenter.y - headR * 0.18f)
        cubicTo(
            headCenter.x - headR * 1.15f,
            headCenter.y - headR * 1.26f,
            headCenter.x + headR * 1.15f,
            headCenter.y - headR * 1.26f,
            headCenter.x + headR * 1.05f,
            headCenter.y - headR * 0.18f
        )
        quadraticTo(
            headCenter.x + headR * 0.72f + bangFlutter,
            headCenter.y - headR * 0.56f,
            headCenter.x + headR * 0.18f + bangFlutter * 0.8f,
            headCenter.y - headR * 0.48f - abs(bangFlutter) * 0.4f
        )
        lineTo(headCenter.x + bangFlutter * 0.35f, headCenter.y - headR * 0.72f)
        lineTo(headCenter.x - headR * 0.15f + bangFlutter * 0.6f, headCenter.y - headR * 0.50f)
        quadraticTo(
            headCenter.x - headR * 0.72f + bangFlutter * 0.5f,
            headCenter.y - headR * 0.56f,
            headCenter.x - headR * 1.05f,
            headCenter.y - headR * 0.18f
        )
        close()
    }
    drawPath(
        path = crownPath,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4D3161), Color(0xFF231333), Color(0xFF13091F)),
            center = Offset(headCenter.x - headR * 0.25f, headCenter.y - headR * 0.92f),
            radius = headR * 1.6f
        )
    )

    drawArc(
        color = Color(0xFFC4B5FD).copy(alpha = 0.28f),
        startAngle = 210f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 0.85f, headCenter.y - headR * 0.96f),
        size = Size(headR * 1.7f, headR * 0.65f),
        style = Stroke(width = headR * 0.08f, cap = StrokeCap.Round)
    )

    // Side framing locks (shorter wispy framing when Bun or Ponytail, full billowing for Flowing Long)
    val lockLengthFactor = if (hairStyle == MayaHairStyle.FLOWING_LONG) 1.0f else 0.52f
    listOf(-1f, 1f).forEachIndexed { idx, side ->
        val waveMid = sin(windPhase - idx * 0.8f) * headR * 0.20f * windStrength
        val waveTip = sin(windPhase - idx * 0.8f - 1.1f) * headR * 0.34f * windStrength
        val liftTip = abs(cos(windPhase - idx * 0.7f)) * headR * 0.14f * windStrength

        val lockPath = Path().apply {
            moveTo(headCenter.x + side * headR * 0.95f, headCenter.y - headR * 0.20f)
            cubicTo(
                headCenter.x + side * headR * 1.16f + waveMid * lockLengthFactor + tiltOffset * 0.4f,
                headCenter.y + headR * 0.55f * lockLengthFactor - liftTip * 0.3f,
                headCenter.x + side * headR * 1.20f + waveTip * lockLengthFactor + tiltOffset * lockLengthFactor,
                headCenter.y + headR * 1.44f * lockLengthFactor - liftTip * 0.6f,
                headCenter.x + side * headR * 0.95f + waveTip * lockLengthFactor + tiltOffset * lockLengthFactor,
                headCenter.y + headR * 1.98f * lockLengthFactor - liftTip
            )
            cubicTo(
                headCenter.x + side * headR * 0.94f + waveMid * 0.5f,
                headCenter.y + headR * 1.18f * lockLengthFactor,
                headCenter.x + side * headR * 0.88f + waveMid * 0.25f,
                headCenter.y + headR * 0.45f * lockLengthFactor,
                headCenter.x + side * headR * 0.86f,
                headCenter.y - headR * 0.05f
            )
            close()
        }
        drawPath(
            path = lockPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF271538), Color(0xFF190C26))
            )
        )

        val wispPath = Path().apply {
            moveTo(headCenter.x + side * headR * 0.94f, headCenter.y - headR * 0.05f)
            quadraticTo(
                headCenter.x + side * headR * 1.25f + waveMid,
                headCenter.y + headR * 0.65f * lockLengthFactor,
                headCenter.x + side * headR * 1.38f + waveTip,
                headCenter.y + headR * 1.45f * lockLengthFactor - liftTip
            )
        }
        drawPath(
            path = wispPath,
            color = accentColor.copy(alpha = 0.38f),
            style = Stroke(width = headR * 0.025f, cap = StrokeCap.Round)
        )
    }

    // Hairpin or Flower Clip on Left Temple
    val clipCenter = Offset(headCenter.x - headR * 0.66f, headCenter.y - headR * 0.56f)
    if (accessory == MayaAccessory.FLOWER_CLIP) {
        val petalColor = Color(0xFFF472B6)
        for (p in 0 until 5) {
            val angleRad = (p * 72.0) * PI / 180.0
            val pxPetal = clipCenter.x + cos(angleRad).toFloat() * headR * 0.09f
            val pyPetal = clipCenter.y + sin(angleRad).toFloat() * headR * 0.09f
            drawCircle(
                color = petalColor,
                radius = headR * 0.075f,
                center = Offset(pxPetal, pyPetal)
            )
        }
        drawCircle(
            color = Color(0xFFFDE047),
            radius = headR * 0.048f,
            center = clipCenter
        )
    } else {
        rotate(-18f, pivot = clipCenter) {
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(headCenter.x - headR * 0.78f, headCenter.y - headR * 0.6f),
                size = Size(headR * 0.26f, headR * 0.085f),
                cornerRadius = CornerRadius(headR * 0.04f, headR * 0.04f)
            )
        }
    }
}

private fun DrawScope.draw3DFlowingGirlEye(
    center: Offset,
    headR: Float,
    isLeft: Boolean,
    emotion: MayaEmotion,
    squintFactor: Float,
    winkFactor: Float,
    gazeOffset: Offset,
    irisAccent: Color
) {
    val eyeW = headR * 0.34f
    val eyeH = headR * 0.25f * squintFactor

    val browLift = when (emotion) {
        MayaEmotion.SURPRISED -> -headR * 0.09f
        MayaEmotion.EXCITED, MayaEmotion.FLYING_KISS -> -headR * 0.04f
        MayaEmotion.CRYING -> headR * 0.03f
        else -> -winkFactor * headR * 0.04f
    }
    val browTilt = when (emotion) {
        MayaEmotion.CRYING -> if (isLeft) -headR * 0.055f else headR * 0.055f
        else -> 0f
    }
    val browPath = Path().apply {
        val dir = if (isLeft) 1f else -1f
        moveTo(center.x - dir * eyeW * 0.62f, center.y - headR * 0.25f + browLift + browTilt)
        quadraticTo(
            center.x,
            center.y - headR * 0.34f + browLift,
            center.x + dir * eyeW * 0.56f,
            center.y - headR * 0.24f + browLift - browTilt
        )
    }
    drawPath(
        path = browPath,
        color = Color(0xFF281933),
        style = Stroke(width = headR * 0.036f, cap = StrokeCap.Round)
    )

    if (winkFactor > 0.45f || emotion == MayaEmotion.LAUGHING) {
        val archPath = Path().apply {
            moveTo(center.x - eyeW * 0.52f, center.y + headR * 0.02f)
            quadraticTo(
                center.x,
                center.y - headR * 0.14f,
                center.x + eyeW * 0.52f,
                center.y + headR * 0.02f
            )
        }
        drawPath(
            path = archPath,
            color = Color(0xFF1F122D),
            style = Stroke(width = headR * 0.048f, cap = StrokeCap.Round)
        )
        return
    }

    if (squintFactor < 0.2f) {
        val lashPath = Path().apply {
            moveTo(center.x - eyeW * 0.52f, center.y)
            quadraticTo(center.x, center.y + headR * 0.07f, center.x + eyeW * 0.52f, center.y)
        }
        drawPath(
            path = lashPath,
            color = Color(0xFF1F122D),
            style = Stroke(width = headR * 0.044f, cap = StrokeCap.Round)
        )
        return
    }

    drawOval(
        color = Color(0xFFFFFBFA),
        topLeft = Offset(center.x - eyeW * 0.55f, center.y - eyeH * 0.55f),
        size = Size(eyeW * 1.1f, eyeH * 1.1f)
    )

    val irisCenter = Offset(center.x + gazeOffset.x, center.y + gazeOffset.y)
    val irisR = minOf(eyeW * 0.34f, eyeH * 0.54f).coerceAtLeast(headR * 0.06f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF3E2465),
                Color(0xFF21133C),
                irisAccent.copy(alpha = 0.55f)
            ),
            center = irisCenter,
            radius = irisR
        ),
        radius = irisR,
        center = irisCenter
    )
    drawCircle(
        color = Color(0xFF0A0514),
        radius = irisR * 0.52f,
        center = irisCenter
    )
    drawCircle(
        color = Color.White,
        radius = irisR * 0.28f,
        center = Offset(irisCenter.x - irisR * 0.34f, irisCenter.y - irisR * 0.32f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = irisR * 0.13f,
        center = Offset(irisCenter.x + irisR * 0.32f, irisCenter.y + irisR * 0.28f)
    )

    val upperLash = Path().apply {
        val dir = if (isLeft) -1f else 1f
        moveTo(center.x - eyeW * 0.58f, center.y + eyeH * 0.08f)
        quadraticTo(
            center.x,
            center.y - eyeH * 0.72f,
            center.x + eyeW * 0.58f,
            center.y + eyeH * 0.08f
        )
        lineTo(center.x + dir * eyeW * 0.68f, center.y - eyeH * 0.18f)
    }
    drawPath(
        path = upperLash,
        color = Color(0xFF1A0D26),
        style = Stroke(width = headR * 0.044f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFlowingGirlLips(
    center: Offset,
    headR: Float,
    emotion: MayaEmotion,
    speakingOpen: Float,
    kissFactor: Float
) {
    if (kissFactor > 0.35f && speakingOpen < 0.2f) {
        val puckerR = headR * (0.14f - 0.03f * kissFactor)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFB7185), Color(0xFFE11D48)),
                center = Offset(center.x - puckerR * 0.2f, center.y - puckerR * 0.2f),
                radius = puckerR * 1.4f
            ),
            topLeft = Offset(center.x - puckerR * 1.05f, center.y - puckerR * 0.78f),
            size = Size(puckerR * 2.1f, puckerR * 1.56f)
        )
        drawCircle(
            color = Color(0xFF7A0D2E),
            radius = puckerR * 0.26f,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = puckerR * 0.18f,
            center = Offset(center.x - puckerR * 0.28f, center.y + puckerR * 0.26f)
        )
        return
    }

    val smileLift = when (emotion) {
        MayaEmotion.LAUGHING -> headR * 0.09f
        MayaEmotion.HAPPY, MayaEmotion.EXCITED, MayaEmotion.CARING, MayaEmotion.PROUD -> headR * 0.06f
        MayaEmotion.CRYING -> -headR * 0.07f
        else -> headR * 0.02f
    }

    val openDepth = when {
        speakingOpen > 0.04f -> headR * (0.06f + speakingOpen * 0.22f)
        emotion == MayaEmotion.LAUGHING -> headR * 0.18f
        emotion == MayaEmotion.SURPRISED -> headR * 0.15f
        else -> 0f
    }

    val lipHalfW = headR * if (emotion == MayaEmotion.SURPRISED && speakingOpen == 0f) 0.14f else 0.25f

    if (openDepth > headR * 0.04f) {
        val cavityPath = Path().apply {
            moveTo(center.x - lipHalfW * 0.85f, center.y)
            quadraticTo(center.x, center.y - openDepth * 0.22f, center.x + lipHalfW * 0.85f, center.y)
            quadraticTo(center.x, center.y + openDepth * 1.25f, center.x - lipHalfW * 0.85f, center.y)
            close()
        }
        drawPath(path = cavityPath, color = Color(0xFF5D1227))

        if (openDepth > headR * 0.08f) {
            drawOval(
                color = Color(0xFFFFF8F6),
                topLeft = Offset(center.x - lipHalfW * 0.56f, center.y - openDepth * 0.05f),
                size = Size(lipHalfW * 1.12f, openDepth * 0.34f)
            )
        }
        drawOval(
            color = Color(0xFFF472B6).copy(alpha = 0.72f),
            topLeft = Offset(center.x - lipHalfW * 0.38f, center.y + openDepth * 0.36f),
            size = Size(lipHalfW * 0.76f, openDepth * 0.42f)
        )
    }

    val upperLip = Path().apply {
        moveTo(center.x - lipHalfW, center.y - smileLift * 0.45f)
        cubicTo(
            center.x - lipHalfW * 0.42f,
            center.y - headR * 0.075f,
            center.x - lipHalfW * 0.15f,
            center.y - headR * 0.055f,
            center.x,
            center.y - headR * 0.03f
        )
        cubicTo(
            center.x + lipHalfW * 0.15f,
            center.y - headR * 0.055f,
            center.x + lipHalfW * 0.42f,
            center.y - headR * 0.075f,
            center.x + lipHalfW,
            center.y - smileLift * 0.45f
        )
        quadraticTo(center.x, center.y + headR * 0.015f, center.x - lipHalfW, center.y - smileLift * 0.45f)
        close()
    }
    drawPath(path = upperLip, color = Color(0xFFD6456B))

    val lowerLipY = center.y + openDepth * 0.72f
    val lowerLip = Path().apply {
        moveTo(center.x - lipHalfW * 0.88f, center.y - smileLift * 0.25f)
        quadraticTo(
            center.x,
            lowerLipY + headR * 0.12f - smileLift * 0.25f,
            center.x + lipHalfW * 0.88f,
            center.y - smileLift * 0.25f
        )
        quadraticTo(
            center.x,
            lowerLipY + headR * 0.02f,
            center.x - lipHalfW * 0.88f,
            center.y - smileLift * 0.25f
        )
        close()
    }
    drawPath(
        path = lowerLip,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFB7185), Color(0xFFE11D48)),
            startY = lowerLipY - headR * 0.04f,
            endY = lowerLipY + headR * 0.15f
        )
    )

    drawOval(
        color = Color.White.copy(alpha = 0.48f),
        topLeft = Offset(center.x - headR * 0.07f, lowerLipY + headR * 0.02f),
        size = Size(headR * 0.14f, headR * 0.035f)
    )
}

private fun DrawScope.drawFlyingKissAndHearts(
    mouthCenter: Offset,
    headR: Float,
    sceneScale: Float,
    kissFactor: Float,
    heartFloatCycle: Float
) {
    val handCenter = Offset(
        mouthCenter.x + headR * 0.52f,
        mouthCenter.y + headR * 0.45f - kissFactor * headR * 0.26f
    )
    drawCircle(
        color = Color(0xFFFAD3C3).copy(alpha = (kissFactor * 0.95f).coerceIn(0f, 1f)),
        radius = headR * 0.22f,
        center = handCenter
    )
    for (f in 0..2) {
        val fx = handCenter.x - headR * 0.1f + f * headR * 0.09f
        val fy = handCenter.y - headR * 0.24f - f * headR * 0.03f
        drawRoundRect(
            color = Color(0xFFFFE5D9).copy(alpha = (kissFactor * 0.95f).coerceIn(0f, 1f)),
            topLeft = Offset(fx - headR * 0.04f, fy),
            size = Size(headR * 0.08f, headR * 0.24f),
            cornerRadius = CornerRadius(headR * 0.04f, headR * 0.04f)
        )
    }

    for (i in 0 until 5) {
        val t = (heartFloatCycle + i * 0.2f) % 1f
        val alpha = ((1f - t) * 1.25f * kissFactor).coerceIn(0f, 1f)
        val driftX = sin(t * 4.5f + i * 1.3f) * sceneScale * 0.06f + (i - 1.5f) * sceneScale * 0.05f * t
        val hx = mouthCenter.x + headR * 0.24f + driftX + t * sceneScale * 0.12f
        val hy = mouthCenter.y - headR * 0.05f - t * sceneScale * 0.36f
        val hSize = headR * (0.14f + t * 0.16f)

        val heartPath = Path().apply {
            moveTo(hx, hy + hSize * 0.72f)
            cubicTo(
                hx - hSize * 1.15f,
                hy + hSize * 0.1f,
                hx - hSize * 0.85f,
                hy - hSize * 0.82f,
                hx,
                hy - hSize * 0.25f
            )
            cubicTo(
                hx + hSize * 0.85f,
                hy - hSize * 0.82f,
                hx + hSize * 1.15f,
                hy + hSize * 0.1f,
                hx,
                hy + hSize * 0.72f
            )
            close()
        }
        drawPath(
            path = heartPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF85A1).copy(alpha = alpha),
                    Color(0xFFE11D48).copy(alpha = alpha),
                    Color(0xFF9F1239).copy(alpha = alpha)
                ),
                center = Offset(hx - hSize * 0.2f, hy - hSize * 0.2f),
                radius = hSize * 1.25f
            )
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.72f * alpha),
            radius = hSize * 0.16f,
            center = Offset(hx - hSize * 0.28f, hy - hSize * 0.22f)
        )
    }
}
