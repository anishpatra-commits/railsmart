package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalTabAccent
import com.example.ui.theme.TabAccentPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Living dynamic obsidian/pearl backdrop layered with slow-drifting radial color mesh orbs
 * and subtle micro-grain texture so Liquid Glass surfaces refract real ambient depth.
 */
@Composable
fun LivingDynamicBackdrop(
    modifier: Modifier = Modifier,
    accent: TabAccentPalette = LocalTabAccent.current
) {
    val tokens = LocalGlassTokens.current
    val primaryColor by animateColorAsState(
        targetValue = accent.primary,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "backdrop_primary"
    )
    val secondaryColor by animateColorAsState(
        targetValue = accent.secondary,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "backdrop_secondary"
    )
    val glowColor by animateColorAsState(
        targetValue = accent.glow,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "backdrop_glow"
    )

    val driftProgress = if (tokens.reducedMotion) {
        0.25f
    } else {
        val transition = rememberInfiniteTransition(label = "mesh_drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mesh_phase"
        )
        value
    }

    val grainPoints = remember {
        val rng = Random(4242)
        List(260) { Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()) }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
    ) {
        val w = size.width
        val h = size.height
        val orbAlphaPrimary = if (tokens.isDark) 0.24f else 0.18f
        val orbAlphaSecondary = if (tokens.isDark) 0.18f else 0.14f
        val orbAlphaGlow = if (tokens.isDark) 0.16f else 0.12f

        val orb1Center = Offset(
            x = w * (0.20f + 0.08f * cos(driftProgress)),
            y = h * (0.16f + 0.06f * sin(driftProgress))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = orbAlphaPrimary), Color.Transparent),
                center = orb1Center,
                radius = max(w, h) * 0.58f
            ),
            radius = max(w, h) * 0.58f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.82f + 0.07f * sin(driftProgress * 0.85f)),
            y = h * (0.44f + 0.08f * cos(driftProgress * 0.85f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryColor.copy(alpha = orbAlphaSecondary), Color.Transparent),
                center = orb2Center,
                radius = max(w, h) * 0.52f
            ),
            radius = max(w, h) * 0.52f,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = w * (0.46f + 0.10f * cos(driftProgress * 0.6f + 1.4f)),
            y = h * (0.86f + 0.05f * sin(driftProgress * 0.6f + 1.4f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = orbAlphaGlow), Color.Transparent),
                center = orb3Center,
                radius = max(w, h) * 0.60f
            ),
            radius = max(w, h) * 0.60f,
            center = orb3Center
        )

        // Subtle tactile micro-grain texture
        val grainColor = if (tokens.isDark) Color.White else Color.Black
        grainPoints.forEach { (gx, gy, alphaScale) ->
            drawCircle(
                color = grainColor.copy(alpha = (if (tokens.isDark) 0.032f else 0.022f) * alphaScale),
                radius = 1.2f,
                center = Offset(gx * w, gy * h)
            )
        }
    }
}

/**
 * Reusable Liquid Glass component with pointer-tracked 3D tilt, radial specular spotlight,
 * directional tap depression, luminous expanding ripple, and expressive spring release.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    tintColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    enableTilt: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalTabAccent.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var pointerOffset by remember { mutableStateOf<Offset?>(null) }
    var isPressed by remember { mutableStateOf(false) }
    var isHovered by remember { mutableStateOf(false) }
    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }
    var rippleTrigger by remember { mutableIntStateOf(0) }

    val rippleProgress = remember { Animatable(0f) }
    LaunchedEffect(rippleTrigger) {
        if (rippleTrigger > 0) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    val (targetRotX, targetRotY) = remember(pointerOffset, boxSize, isPressed, isHovered, enableTilt, tokens.reducedMotion) {
        val pos = pointerOffset
        if (!enableTilt || tokens.reducedMotion || pos == null || boxSize.width <= 0 || boxSize.height <= 0 || (!isPressed && !isHovered)) {
            0f to 0f
        } else {
            val nx = ((pos.x - boxSize.width / 2f) / (boxSize.width / 2f)).coerceIn(-1f, 1f)
            val ny = ((pos.y - boxSize.height / 2f) / (boxSize.height / 2f)).coerceIn(-1f, 1f)
            val maxAngle = if (isPressed) 9f else 5f
            (-ny * maxAngle) to (nx * maxAngle)
        }
    }

    val expressiveSpring = spring<Float>(
        dampingRatio = 0.52f,
        stiffness = 420f
    )
    val tiltSpring = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = 420f
    )

    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) {
            if (tokens.reducedMotion) 0.985f else 0.965f
        } else 1f,
        animationSpec = if (tokens.reducedMotion) tween(90) else expressiveSpring,
        label = "glass_scale"
    )
    val animatedRotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = if (tokens.reducedMotion) tween(0) else tiltSpring,
        label = "glass_rot_x"
    )
    val animatedRotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = if (tokens.reducedMotion) tween(0) else tiltSpring,
        label = "glass_rot_y"
    )

    val fillBase = tintColor ?: tokens.glassFill
    val outerBorder = borderColor ?: tokens.glassBorder
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                rotationX = animatedRotX
                rotationY = animatedRotY
                cameraDistance = 14f * density
            }
            .clip(shape)
            .background(fillBase)
            .drawBehind {
                // Specular top-left glaze & bottom chromatic rim reflection
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tokens.glassHighlight.copy(alpha = if (isPressed) 0.45f else 0.28f),
                            Color.Transparent,
                            accent.primary.copy(alpha = if (tokens.isDark) 0.08f else 0.06f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )

                // Live radial pointer spotlight following (mx, my)
                val spot = pointerOffset
                if (spot != null && (isPressed || isHovered)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isPressed) 0.24f else 0.15f),
                                accent.primary.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = spot,
                            radius = max(size.width, size.height) * 0.65f
                        ),
                        center = spot,
                        radius = max(size.width, size.height) * 0.65f
                    )
                }

                // Luminous expanding tap ripple from exact (x, y) coordinates
                val rp = rippleProgress.value
                if (rp > 0f && rp < 1f) {
                    val maxR = max(size.width, size.height) * 1.15f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                accent.primary.copy(alpha = (1f - rp) * 0.32f),
                                Color.White.copy(alpha = (1f - rp) * 0.40f),
                                Color.Transparent
                            ),
                            center = rippleOrigin,
                            radius = (rp * maxR).coerceAtLeast(1f)
                        ),
                        center = rippleOrigin,
                        radius = (rp * maxR).coerceAtLeast(1f)
                    )
                }
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        tokens.glassHighlight.copy(alpha = if (isPressed) 0.72f else 0.44f),
                        outerBorder,
                        tokens.glassBottomTint
                    ),
                    start = Offset.Zero,
                    end = Offset(0f, Float.POSITIVE_INFINITY)
                ),
                shape = shape
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val first = event.changes.firstOrNull() ?: continue
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> {
                                pointerOffset = first.position
                                isHovered = true
                            }
                            PointerEventType.Exit -> {
                                isHovered = false
                                if (!isPressed) pointerOffset = null
                            }
                            PointerEventType.Press -> {
                                pointerOffset = first.position
                                rippleOrigin = first.position
                                isPressed = true
                                rippleTrigger++
                            }
                            PointerEventType.Release -> {
                                isPressed = false
                                isHovered = false
                            }
                        }
                    }
                }
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onClick()
                        }
                    )
                } else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Clean, high-contrast tonal elevated surface for dense lists, long forms, and data rows.
 * Never stacks blur/glass on glass so typography stays razor-sharp.
 */
@Composable
fun TonalElevatedSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = containerColor ?: tokens.tonalFill,
        border = BorderStroke(1.dp, borderColor ?: tokens.tonalBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (tokens.isDark) 0.dp else 2.dp,
        content = content
    )
}

/**
 * Tactile glossy pill CTA button built on LiquidGlassSurface physics.
 */
@Composable
fun GlossyPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = LocalTabAccent.current.primary,
    contentColor: Color = Color(0xFF04131A),
    minHeight: Dp = 50.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val fill = if (enabled) accentColor.copy(alpha = 0.92f) else accentColor.copy(alpha = 0.35f)
    val border = Color.White.copy(alpha = if (enabled) 0.45f else 0.16f)

    LiquidGlassSurface(
        modifier = modifier.defaultMinSize(minHeight = minHeight),
        shape = CircleShape,
        onClick = onClick,
        enabled = enabled,
        tintColor = fill,
        borderColor = border,
        contentPadding = contentPadding
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) contentColor else contentColor.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}
