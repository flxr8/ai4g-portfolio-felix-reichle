package com.voicelyrics.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voicelyrics.R
import com.voicelyrics.domain.ColorMath
import com.voicelyrics.model.AppearanceState
import com.voicelyrics.model.FontOption

enum class MicPermissionProblem { DENIED, PERMANENTLY_DENIED }

/** Connects the ViewModel and the microphone permission to the stateless [LyricsScreen]. */
@Composable
fun LyricsRoute(viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    var permissionProblem by rememberSaveable { mutableStateOf<MicPermissionProblem?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionProblem = when {
            granted -> null
            // After a second denial Android stops showing the dialog; only Settings can help then.
            activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO) ->
                MicPermissionProblem.PERMANENTLY_DENIED
            else -> MicPermissionProblem.DENIED
        }
    }

    // Status bar icons follow the background brightness.
    val view = LocalView.current
    val lightBackground = state.appearance.backgroundColor.toColor().luminance() > 0.5f
    if (!view.isInEditMode && activity != null) {
        SideEffect {
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = lightBackground
                isAppearanceLightNavigationBars = lightBackground
            }
        }
    }

    LyricsScreen(
        state = state,
        permissionProblem = permissionProblem,
        onPressStart = {
            if (context.hasMicPermission()) {
                permissionProblem = null
                viewModel.startListening()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onPressEnd = viewModel::stopListening,
        onOpenSettings = { context.openAppSettings() },
    )
}

@Composable
fun LyricsScreen(
    state: LyricsUiState,
    permissionProblem: MicPermissionProblem?,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val appearance = state.appearance
    val background by animateColorAsState(appearance.backgroundColor.toColor(), tween(700), label = "bg")
    val textColor by animateColorAsState(appearance.textColor.toColor(), tween(700), label = "text")
    val textSize by animateFloatAsState(
        appearance.textSizeSp,
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "textSize",
    )

    // A font can't be interpolated, so fade the lyrics out, switch the font and fade back in.
    var shownFont by remember { mutableStateOf(appearance.font) }
    val fontAlpha = remember { Animatable(1f) }
    LaunchedEffect(appearance.font) {
        if (appearance.font != shownFont) {
            fontAlpha.animateTo(0f, tween(160))
            shownFont = appearance.font
            fontAlpha.animateTo(1f, tween(280))
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(background)
            .systemBarsPadding(),
    ) {
        LyricsList(
            lines = state.lines,
            currentLine = state.currentLine,
            textColor = textColor,
            textSizeSp = textSize,
            fontFamily = shownFont.toFontFamily(),
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = fontAlpha.value },
        )
        FeedbackLine(
            state = state,
            permissionProblem = permissionProblem,
            color = textColor,
            onOpenSettings = onOpenSettings,
        )
        PushToTalkButton(
            appearance = appearance,
            isListening = state.isListening,
            audioLevel = state.audioLevel,
            contentDescription = stringResource(R.string.ptt_description),
            onPressStart = onPressStart,
            onPressEnd = onPressEnd,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LyricsList(
    lines: List<LyricLine>,
    currentLine: LyricLine?,
    textColor: Color,
    textSizeSp: Float,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    val items = lines + listOfNotNull(currentLine)
    // Like Spotify: the line being sung (here: spoken) is bright, everything before it is dimmed.
    val highlightedId = (currentLine ?: lines.lastOrNull())?.id
    val listState = rememberLazyListState()
    val style = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = textSizeSp.sp,
        lineHeight = (textSizeSp * 1.22f).sp,
        letterSpacing = (-0.01f * textSizeSp).sp,
    )

    // Keep the newest line in view. The large bottom padding stops it at about 55 % of the height,
    // so earlier lines stay visible above it, like the current line in Spotify lyrics.
    LaunchedEffect(items.size, currentLine?.text) {
        if (items.isNotEmpty()) listState.animateScrollToItem(items.lastIndex)
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 48.dp, bottom = maxHeight * 0.45f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .fadingEdges(),
        ) {
            if (items.isEmpty()) {
                item(key = "empty") {
                    Text(stringResource(R.string.empty_lyrics), style = style, color = textColor.copy(alpha = 0.45f))
                }
            }
            items(items, key = { it.id }) { line ->
                val active = line.id == highlightedId
                val alpha by animateFloatAsState(if (active) 1f else 0.45f, tween(450), label = "lineAlpha")
                val isSpeaking = line.id == currentLine?.id
                LyricText(
                    text = line.text,
                    animateNewestWord = isSpeaking,
                    color = textColor.copy(alpha = textColor.alpha * alpha),
                    style = style,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

/** One lyric line. While it is being spoken, each new word fades in. */
@Composable
private fun LyricText(
    text: String,
    animateNewestWord: Boolean,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val words = if (text.isBlank()) emptyList() else text.split(' ')
    val newest = remember { Animatable(1f) }
    LaunchedEffect(words.size, animateNewestWord) {
        if (animateNewestWord && words.isNotEmpty()) {
            newest.snapTo(0.2f)
            newest.animateTo(1f, tween(260))
        } else {
            newest.snapTo(1f)
        }
    }
    if (words.isEmpty()) {
        Text("…", style = style, color = color.copy(alpha = color.alpha * 0.5f), modifier = modifier)
        return
    }
    val annotated = buildAnnotatedString {
        words.forEachIndexed { i, word ->
            if (i > 0) append(' ')
            if (i == words.lastIndex) {
                withStyle(SpanStyle(color = color.copy(alpha = color.alpha * newest.value))) { append(word) }
            } else {
                append(word)
            }
        }
    }
    Text(annotated, style = style, color = color, modifier = modifier)
}

@Composable
private fun FeedbackLine(
    state: LyricsUiState,
    permissionProblem: MicPermissionProblem?,
    color: Color,
    onOpenSettings: () -> Unit,
) {
    val message = when {
        permissionProblem == MicPermissionProblem.PERMANENTLY_DENIED -> stringResource(R.string.mic_denied_permanently)
        permissionProblem == MicPermissionProblem.DENIED -> stringResource(R.string.mic_denied)
        state.isListening -> stringResource(R.string.hint_listening)
        else -> when (val f = state.feedback) {
            Feedback.Idle -> stringResource(R.string.hint_idle)
            is Feedback.Applied -> f.text
            is Feedback.NotUnderstood -> stringResource(R.string.not_understood)
            is Feedback.Rejected -> f.reason
            is Feedback.Error -> stringResource(R.string.error_prefix, f.message)
        }
    }
    val clickable = permissionProblem == MicPermissionProblem.PERMANENTLY_DENIED

    AnimatedContent(
        targetState = message,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(180)) },
        label = "feedback",
        modifier = Modifier.fillMaxWidth(),
    ) { text ->
        Text(
            text = text,
            color = color.copy(alpha = 0.72f),
            fontSize = 14.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .then(if (clickable) Modifier.clickable(onClick = onOpenSettings) else Modifier)
                .padding(horizontal = 32.dp, vertical = 8.dp),
        )
    }
}

/** Fades the list out at its top and bottom edges. */
private fun Modifier.fadingEdges(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.10f to Color.Black,
                0.85f to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/** Converts `#RRGGBB` to a Compose colour. The state only holds validated hex codes; black is a safety fallback. */
fun String.toColor(): Color =
    if (ColorMath.isValidHex(this)) Color(0xFF000000 or substring(1).toLong(16)) else Color.Black

fun FontOption.toFontFamily(): FontFamily = when (this) {
    FontOption.SANS_SERIF -> FontFamily.SansSerif
    FontOption.SERIF -> FontFamily.Serif
    FontOption.MONOSPACE -> FontFamily.Monospace
    FontOption.CURSIVE -> FontFamily.Cursive
}

private fun Context.hasMicPermission() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun LyricsScreenPreview() {
    LyricsScreen(
        state = LyricsUiState(
            appearance = AppearanceState(),
            lines = listOf(
                LyricLine(0, "Mache den Hintergrund blau"),
                LyricLine(1, "Mache die Schrift größer"),
            ),
            currentLine = LyricLine(2, "Mache den Knopf rot und"),
            isListening = true,
            feedback = Feedback.Applied("Schrift → größer"),
        ),
        permissionProblem = null,
        onPressStart = {},
        onPressEnd = {},
        onOpenSettings = {},
    )
}
