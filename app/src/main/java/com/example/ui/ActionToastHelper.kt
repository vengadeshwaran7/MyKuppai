package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.i18n.lStr
import kotlinx.coroutines.delay

object SmallButtonDefaults {
    val ContentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    val CompactPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    val MinHeight = 36.dp
    val IconSize = 16.dp
    val IconSpacing = 5.dp
}

@Stable
class LongPressHelpController {
    var activeMessage by mutableStateOf<String?>(null)
        private set
    var triggerToken by mutableLongStateOf(0L)
        private set

    fun show(message: String) {
        if (message.isBlank()) return
        activeMessage = message
        triggerToken = System.currentTimeMillis()
    }

    fun dismiss() {
        activeMessage = null
    }
}

val LocalLongPressHelpController = staticCompositionLocalOf<LongPressHelpController?> { null }

/**
 * Intercepts pointer gestures at [PointerEventPass.Initial] without disrupting normal quick taps (<500ms).
 * Holding a control for >=500ms shows a clear bilingual Tamil & English help banner and cancels the click.
 */
fun Modifier.longPressHelp(helpText: String): Modifier = composed {
    val controller = LocalLongPressHelpController.current
    val haptic = LocalHapticFeedback.current
    if (helpText.isBlank() || controller == null) return@composed this

    this.pointerInput(helpText, controller) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val downTime = System.currentTimeMillis()
            var longPressTriggered = false
            var movedOut = false

            while (true) {
                val elapsed = System.currentTimeMillis() - downTime
                if (!longPressTriggered && !movedOut && elapsed >= 500L) {
                    longPressTriggered = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    controller.show(helpText)
                }

                val remaining = (500L - elapsed).coerceAtLeast(16L)
                val event = withTimeoutOrNull(if (longPressTriggered) 250L else remaining) {
                    awaitPointerEvent(pass = PointerEventPass.Initial)
                }

                if (event == null) {
                    if (!longPressTriggered && !movedOut && (System.currentTimeMillis() - downTime) >= 500L) {
                        longPressTriggered = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        controller.show(helpText)
                    }
                    continue
                }

                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                if (change == null) break

                if ((change.position - down.position).getDistance() > touchSlop) {
                    movedOut = true
                }

                if (longPressTriggered) {
                    // Consume all subsequent changes until UP so underlying onClick never fires
                    event.changes.forEach { it.consume() }
                }

                if (!change.pressed) {
                    break
                }
            }
        }
    }
}

@Composable
fun LongPressHelpHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val controller = remember { LongPressHelpController() }

    LaunchedEffect(controller.triggerToken, controller.activeMessage) {
        if (controller.activeMessage != null) {
            delay(4200L)
            controller.dismiss()
        }
    }

    CompositionLocalProvider(LocalLongPressHelpController provides controller) {
        Box(modifier = modifier.fillMaxSize()) {
            content()

            AnimatedVisibility(
                visible = controller.activeMessage != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 88.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = Color(0xFF102A1C),
                    contentColor = Color.White,
                    border = BorderStroke(2.dp, Color(0xFF6EE7B7)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .testTag("long_press_help_overlay")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = controller.activeMessage.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { controller.dismiss() }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = lStr(R.string.action_cancel),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SigningOutScreen(
    isAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("signing_out_screen"),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = if (isAdmin) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = lStr(R.string.signing_out_title),
                            tint = if (isAdmin) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                CircularProgressIndicator(
                    modifier = Modifier.size(34.dp),
                    strokeWidth = 3.dp
                )

                Text(
                    text = lStr(R.string.signing_out_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = lStr(R.string.signing_out_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
