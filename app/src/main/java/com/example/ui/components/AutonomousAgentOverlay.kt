package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.security.UserGeminiKeyStore
import com.example.ui.AutoAgentUiState
import com.example.ui.theme.LocalShieldColors

private val autonomousQuickTasks = listOf(
    "YouTube এ বাংলা নতুন গান সার্চ করে খোলো" to "Search YouTube",
    "Enable maximum privacy shields and open DuckDuckGo" to "Max Privacy + Search",
    "Summarize the main points of this webpage" to "Summarize Page",
    "Scroll down and find key info or links on this page" to "Explore Page",
    "Switch to Tor mode and verify connection" to "Auto Tor Mode",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartPageAutonomousAiCard(
    autoAgent: AutoAgentUiState,
    accentColor: Color,
    onRunTask: (String) -> Unit,
    onStopTask: () -> Unit,
    onOpenAgentPanel: () -> Unit,
    onOpenFullAiChat: () -> Unit,
    onOpenAiSetup: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val shieldColors = LocalShieldColors.current
    val focusManager = LocalFocusManager.current
    var taskInput by remember { mutableStateOf("") }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .testTag("start_autonomous_ai_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (autoAgent.isRunning) shieldColors.secureGreen else accentColor.copy(alpha = 0.55f),
        ),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accentColor, shieldColors.secureGreen, shieldColors.torAccent),
                        ),
                    ),
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = stringResource(R.string.auto_ai_title),
                                tint = accentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.auto_ai_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.auto_ai_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    TextButton(
                        onClick = onOpenFullAiChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("gemini_chat_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Chat")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = taskInput,
                        onValueChange = { taskInput = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.auto_ai_input_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                val prompt = taskInput.trim()
                                if (prompt.isNotEmpty() && !autoAgent.isRunning) {
                                    focusManager.clearFocus()
                                    taskInput = ""
                                    onRunTask(prompt)
                                }
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_auto_ai_input"),
                    )

                    if (autoAgent.isRunning) {
                        Button(
                            onClick = onStopTask,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("start_auto_ai_stop_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StopCircle,
                                contentDescription = stringResource(R.string.auto_ai_stop),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                val prompt = taskInput.trim()
                                if (prompt.isNotEmpty()) {
                                    focusManager.clearFocus()
                                    taskInput = ""
                                    onRunTask(prompt)
                                }
                            },
                            enabled = taskInput.trim().isNotEmpty(),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("start_auto_ai_run_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.auto_ai_run),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    autonomousQuickTasks.forEach { (taskPrompt, chipLabel) ->
                        AssistChip(
                            onClick = {
                                if (!autoAgent.isRunning) {
                                    focusManager.clearFocus()
                                    onRunTask(taskPrompt)
                                }
                            },
                            label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                        )
                    }
                }

                if (autoAgent.isRunning || autoAgent.finalSummary != null || autoAgent.lastError != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = autoAgent.statusText.ifBlank { "Autonomous AI ready" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (autoAgent.isRunning) shieldColors.secureGreen else accentColor,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = onOpenAgentPanel,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text("Log", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (autoAgent.isRunning) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
                                    color = shieldColors.secureGreen,
                                )
                            }
                            autoAgent.finalSummary?.let { summary ->
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            autoAgent.lastError?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                if (autoAgent.needsAiKeySetup) {
                                    OutlinedButton(
                                        onClick = onOpenAiSetup,
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Key,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Connect AI Key")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutonomousAgentHudCard(
    autoAgent: AutoAgentUiState,
    accentColor: Color,
    onRunTask: (String) -> Unit,
    onStopTask: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenAiSetup: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shieldColors = LocalShieldColors.current
    val focusManager = LocalFocusManager.current
    val hasPersonalKey = UserGeminiKeyStore.hasPersonalKeyFlow.collectAsStateWithLifecycle().value
    var taskInput by remember { mutableStateOf("") }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 620.dp)
            .testTag("autonomous_agent_hud_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (autoAgent.isRunning) shieldColors.secureGreen else accentColor.copy(alpha = 0.65f),
        ),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (autoAgent.isRunning) shieldColors.secureGreen else accentColor),
                    )
                    Text(
                        text = stringResource(R.string.auto_ai_hud_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (autoAgent.isRunning) {
                        Text(
                            text = "Step ${autoAgent.currentStepNumber}/${autoAgent.maxSteps}",
                            style = MaterialTheme.typography.labelSmall,
                            color = shieldColors.secureGreen,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenAiSetup,
                        modifier = Modifier.size(40.dp).testTag("auto_ai_setup_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = stringResource(R.string.cd_open_ai_setup),
                            tint = if (hasPersonalKey) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (!autoAgent.isRunning && (autoAgent.steps.isNotEmpty() || autoAgent.finalSummary != null)) {
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier.size(40.dp).testTag("auto_ai_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear AI task log",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp).testTag("auto_ai_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_auto_ai),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (autoAgent.isRunning) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = shieldColors.secureGreen,
                )
            }

            // Task Command Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = taskInput,
                    onValueChange = { taskInput = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.auto_ai_input_hint),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            val prompt = taskInput.trim()
                            if (prompt.isNotEmpty() && !autoAgent.isRunning) {
                                focusManager.clearFocus()
                                taskInput = ""
                                onRunTask(prompt)
                            }
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_auto_ai_input"),
                )

                if (autoAgent.isRunning) {
                    Button(
                        onClick = onStopTask,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hud_auto_ai_stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StopCircle,
                            contentDescription = stringResource(R.string.auto_ai_stop),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Button(
                        onClick = {
                            val prompt = taskInput.trim()
                            if (prompt.isNotEmpty()) {
                                focusManager.clearFocus()
                                taskInput = ""
                                onRunTask(prompt)
                            }
                        },
                        enabled = taskInput.trim().isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hud_auto_ai_run_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.auto_ai_run),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Run", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (autoAgent.steps.isEmpty() && !autoAgent.isRunning && autoAgent.finalSummary == null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    autonomousQuickTasks.take(3).forEach { (taskPrompt, chipLabel) ->
                        AssistChip(
                            onClick = { onRunTask(taskPrompt) },
                            label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            if (autoAgent.currentGoal.isNotBlank()) {
                Text(
                    text = "Goal: ${autoAgent.currentGoal}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (autoAgent.statusText.isNotBlank()) {
                Text(
                    text = autoAgent.statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Live Step Execution Timeline
            if (autoAgent.steps.isNotEmpty()) {
                HorizontalDividerSafe()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    autoAgent.steps.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (step.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (step.isSuccess) shieldColors.secureGreen else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp).padding(top = 2.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${step.stepNumber}. ${step.actionLabel} — ${step.outcome}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (step.thought.isNotBlank()) {
                                    Text(
                                        text = step.thought,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            autoAgent.finalSummary?.let { summary ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = shieldColors.secureGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, shieldColors.secureGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            autoAgent.lastError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (autoAgent.needsAiKeySetup) {
                            OutlinedButton(
                                onClick = onOpenAiSetup,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Connect AI Key")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalDividerSafe() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    )
}
