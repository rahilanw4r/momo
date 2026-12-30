package io.github.rahilanw4r.momo.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.rahilanw4r.momo.core.designsystem.components.MomoButton
import io.github.rahilanw4r.momo.core.designsystem.components.MomoMascot
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoMotion
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoSpacing
import io.github.rahilanw4r.momo.core.model.MascotState

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onAddProvider: () -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    val pages = listOf(
        Triple(
            MascotState.HAPPY,
            "Hi, I'm Momo.",
            "Your little AI companion for Android. This build includes streaming text chat with saved conversations and your own API keys.",
        ),
        Triple(
            MascotState.CURIOUS,
            "Where your data goes",
            "Every request shows whether it is handled on device, on your local network, or in the cloud. API keys are encrypted with Android Keystore.",
        ),
        Triple(
            MascotState.IDLE,
            "Connect a model",
            "Add OpenAI, Gemini, Anthropic, OpenRouter, or a local Ollama server now — or skip and set one up anytime in Settings.",
        ),
    )

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(MomoSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onFinish) {
                    Text("Skip")
                }
            }

            AnimatedContent(
                targetState = page,
                transitionSpec = { MomoMotion.tabContentTransform() },
                label = "onboarding_page",
            ) { currentPage ->
                val (mascot, title, body) = pages[currentPage]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MomoMascot(state = mascot, size = 160.dp)
                    Spacer(Modifier.height(MomoSpacing.xl))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(MomoSpacing.md))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MomoSpacing.lg),
            ) {
                // Animated page indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(pages.size) { index ->
                        val active = index == page
                        val width by animateDpAsState(
                            targetValue = if (active) 24.dp else 8.dp,
                            animationSpec = MomoMotion.springSnappy(),
                            label = "dot_width_$index",
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            animationSpec = MomoMotion.fastTween(),
                            label = "dot_color_$index",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(MomoSpacing.sm),
                ) {
                    if (page < pages.lastIndex) {
                        MomoButton(
                            onClick = { page++ },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Next")
                        }
                    } else {
                        MomoButton(
                            onClick = {
                                onFinish()
                                onAddProvider()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Add provider")
                        }
                        OutlinedButton(
                            onClick = onFinish,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Set up later")
                        }
                    }
                }
            }
        }
    }
}
