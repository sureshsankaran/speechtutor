package com.speechtutor.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.speechtutor.app.domain.model.AnalysisState
import com.speechtutor.app.ui.theme.PrimaryBlue

@Composable
fun AnalyzingScreen(
    analysisState: AnalysisState
) {
    val infiniteTransition = rememberInfiniteTransition(label = "analyzing")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
                    )
                )
            )
            .semantics { contentDescription = "Loading" },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(scale),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(120.dp),
                    strokeWidth = 8.dp,
                    color = PrimaryBlue
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = when (analysisState) {
                    is AnalysisState.Transcribing -> "Analyzing your speech..."
                    is AnalysisState.TranscriptionComplete -> "Speech transcribed!"
                    is AnalysisState.GeneratingFeedback -> "Generating feedback..."
                    else -> "Processing..."
                },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when (analysisState) {
                    is AnalysisState.Transcribing -> "Converting your speech to text"
                    is AnalysisState.TranscriptionComplete -> "\"${analysisState.text.take(100)}${if (analysisState.text.length > 100) "..." else ""}\""
                    is AnalysisState.GeneratingFeedback -> "Our AI coach is reviewing your delivery"
                    else -> "Please wait..."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Progress steps
            AnalysisSteps(analysisState)
        }
    }
}

@Composable
private fun AnalysisSteps(currentState: AnalysisState) {
    val steps = listOf(
        "Transcribing speech" to (currentState is AnalysisState.Transcribing ||
                currentState is AnalysisState.TranscriptionComplete ||
                currentState is AnalysisState.GeneratingFeedback),
        "Analyzing pace & fillers" to (currentState is AnalysisState.TranscriptionComplete ||
                currentState is AnalysisState.GeneratingFeedback),
        "Generating coaching tips" to (currentState is AnalysisState.GeneratingFeedback)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        steps.forEachIndexed { index, (text, isActive) ->
            val isComplete = when (index) {
                0 -> currentState is AnalysisState.TranscriptionComplete ||
                        currentState is AnalysisState.GeneratingFeedback
                1 -> currentState is AnalysisState.GeneratingFeedback
                else -> false
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            when {
                                isComplete -> MaterialTheme.colorScheme.primary
                                isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isComplete) {
                        Text(
                            text = "✓",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    } else if (isActive) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        isComplete -> MaterialTheme.colorScheme.primary
                        isActive -> MaterialTheme.colorScheme.onBackground
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
