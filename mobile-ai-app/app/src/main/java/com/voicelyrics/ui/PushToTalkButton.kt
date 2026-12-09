package com.voicelyrics.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.voicelyrics.model.AppearanceState
import com.voicelyrics.model.ButtonShape

/**
 * Hold to talk, release to stop. Colour, size and shape come from [AppearanceState] and animate.
 * While listening, a soft halo with the same shape pulses with the microphone level.
 */
@Composable
fun PushToTalkButton(
    appearance: AppearanceState,
    isListening: Boolean,
    audioLevel: Float,
    contentDescription: String,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color by animateColorAsState(appearance.buttonColor.toColor(), tween(600), label = "buttonColor")
    val size by animateDpAsState(
        appearance.buttonSizeDp.dp,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "buttonSize",
    )
    val shape = animatedButtonShape(appearance.buttonShape)

    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.5f), label = "press")
    val level by animateFloatAsState(if (isListening) audioLevel else 0f, tween(120), label = "level")
    val haloAlpha by animateFloatAsState(if (isListening) 0.25f else 0f, tween(250), label = "halo")
    // The triangle's visual centre is lower than the box centre, so move the icon down a little.
    val iconShift by animateFloatAsState(
        if (appearance.buttonShape == ButtonShape.TRIANGLE) 0.14f else 0f,
        spring(dampingRatio = 0.7f),
        label = "iconShift",
    )
    val iconColor = if (color.luminance() > 0.5f) Color(0xFF121212) else Color.White

    val start by rememberUpdatedState(onPressStart)
    val end by rememberUpdatedState(onPressEnd)

    // Room for the halo, so it doesn't push the layout around while it pulses.
    Box(modifier.size(size * 1.6f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    val s = 1.1f + 0.4f * level
                    scaleX = s
                    scaleY = s
                    alpha = haloAlpha
                }
                .clip(shape)
                .background(color),
        )
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(shape)
                .background(color)
                .semantics {
                    role = Role.Button
                    this.contentDescription = contentDescription
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            start()
                            tryAwaitRelease() // also returns when the gesture is cancelled
                            pressed = false
                            end()
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                imageVector = MicIcon,
                contentDescription = null,
                colorFilter = ColorFilter.tint(iconColor),
                modifier = Modifier
                    .fillMaxSize(0.42f)
                    .offset(y = size * iconShift),
            )
        }
    }
}

/** Material "mic" glyph, built inline so no icon library is needed. */
private val MicIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Mic",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(
            "M12,14c1.66,0 2.99,-1.34 2.99,-3L15,5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3z" +
                "M17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11L5,11c0,3.41 2.72,6.23 6,6.72L11,21h2v-3.28" +
                "c3.28,-0.48 6,-3.3 6,-6.72h-1.7z",
        ),
        fill = SolidColor(Color.Black),
    ).build()
}
