package com.example.vputranscoder.ui

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.vputranscoder.TranscodeStage
import com.example.vputranscoder.TranscodeUiState
import com.example.vputranscoder.model.AudioCodecOption
import com.example.vputranscoder.model.CodecOption
import com.example.vputranscoder.model.FrameRateOption
import com.example.vputranscoder.model.RateControlMode
import com.example.vputranscoder.model.ResolutionPreset
import com.example.vputranscoder.model.TranscodeSettings
import com.example.vputranscoder.model.VideoLevel
import com.example.vputranscoder.model.VideoPreset
import com.example.vputranscoder.model.VideoTune
import kotlin.math.roundToInt

@Composable
fun TranscodeScreen(
    state: TranscodeUiState,
    onPickInput: () -> Unit,
    onPickOutput: () -> Unit,
    onCodecSelected: (String) -> Unit,
    onSettingsChanged: (TranscodeSettings) -> Unit,
    onProfileSelected: (String) -> Unit,
    onProfileSave: () -> Unit,
    onProfileSaveAs: (String) -> Unit,
    onProfileDelete: (String) -> Unit,
    onResetProfile: () -> Unit,
    onStartTranscode: () -> Unit,
    onDismissError: () -> Unit,
    onCancel: () -> Unit
) {
    KeepScreenOnEffect(state.stage == TranscodeStage.Running)

    var showSaveAsDialog by remember { mutableStateOf(false) }
    var saveAsName by remember { mutableStateOf(state.profileName) }
    LaunchedEffect(state.activeProfileId) {
        saveAsName = state.profileName
    }

    val gradientColors = listOf(
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        MaterialTheme.colorScheme.surface
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                HeaderSection(state)
            }

            item {
                FileSelectionCard(state, onPickInput, onPickOutput)
            }

            item {
                ProfileCard(
                    state = state,
                    onCodecSelected = onCodecSelected,
                    onProfileSelected = onProfileSelected,
                    onProfileSave = onProfileSave,
                    onProfileSaveAs = { showSaveAsDialog = true },
                    onProfileDelete = onProfileDelete,
                    onResetProfile = onResetProfile
                )
            }

            item {
                VideoSettingsCard(state, onSettingsChanged)
            }

            item {
                AudioSettingsCard(state, onSettingsChanged)
            }

            item {
                StatusCard(state = state, onCancel = onCancel)
            }

            if (state.logLines.isNotEmpty()) {
                item {
                    LogCard(state)
                }
            }

            item {
                StartButton(
                    state = state,
                    onStartTranscode = onStartTranscode
                )
            }
        }
    }

    if (showSaveAsDialog) {
        AlertDialog(
            onDismissRequest = { showSaveAsDialog = false },
            icon = { Icon(Icons.Default.Save, contentDescription = null) },
            title = { Text(text = "Save profile as") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Give this setup a friendly name so you can reuse it later.")
                    OutlinedTextField(
                        value = saveAsName,
                        onValueChange = { saveAsName = it },
                        label = { Text("Profile name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onProfileSaveAs(saveAsName)
                    showSaveAsDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (state.errorMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissError,
            icon = { Icon(Icons.Rounded.Cancel, contentDescription = null) },
            title = { Text(text = "Something went wrong") },
            text = { Text(text = state.errorMessage) },
            confirmButton = {
                TextButton(onClick = onDismissError) {
                    Text("Dismiss")
                }
            }
        )
    }
}

@Composable
private fun HeaderSection(state: TranscodeUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "SnapResolve",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = "Hardware video studio for Snapdragon",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AnimatedVisibility(visible = state.stage == TranscodeStage.Completed) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Last job finished successfully", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun FileSelectionCard(
    state: TranscodeUiState,
    onPickInput: () -> Unit,
    onPickOutput: () -> Unit
) {
    ElevatedCard(colors = CardDefaults.elevatedCardColors()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Source clip", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                    Column {
                        Text(state.inputLabel, fontWeight = FontWeight.SemiBold)
                        Text(state.inputSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(onClick = onPickInput) {
                    Text("Choose input")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Destination", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                    Column {
                        Text(state.outputLabel, fontWeight = FontWeight.SemiBold)
                        Text(state.outputSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(onClick = onPickOutput, enabled = state.hasInput) {
                    Text("Choose output")
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(
    state: TranscodeUiState,
    onCodecSelected: (String) -> Unit,
    onProfileSelected: (String) -> Unit,
    onProfileSave: () -> Unit,
    onProfileSaveAs: () -> Unit,
    onProfileDelete: (String) -> Unit,
    onResetProfile: () -> Unit
) {
    ElevatedCard {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Column {
                    Text("Render profile", style = MaterialTheme.typography.titleMedium)
                    Text(state.profileName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            CodecDropdown(
                options = state.availableCodecs,
                selected = state.targetCodecId,
                onSelected = onCodecSelected
            )

            ProfileDropdown(
                state = state,
                onProfileSelected = onProfileSelected,
                onProfileDelete = onProfileDelete
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val dirty = state.isSettingsDirty
                Button(onClick = onProfileSave, enabled = !dirty && state.activeProfileId != null) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
                Button(onClick = onProfileSaveAs) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save as")
                }
                if (dirty) {
                    TextButton(onClick = onResetProfile) {
                        Text("Revert")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CodecDropdown(
    options: List<CodecOption>,
    selected: String?,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val currentLabel = remember(selected, options) {
        options.firstOrNull { it.id == selected }?.label ?: "Select codec"
    }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            value = currentLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text("Target codec") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
        )

        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSelected(option.id)
                        expanded = false
                    },
                    enabled = option.enabled
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileDropdown(
    state: TranscodeUiState,
    onProfileSelected: (String) -> Unit,
    onProfileDelete: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val profiles = state.profiles
    val active = state.activeProfile

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            value = active?.name ?: "Custom setup",
            onValueChange = {},
            readOnly = true,
            label = { Text("Saved profiles") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )

        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            profiles.forEach { profile ->
                DropdownMenuItem(
                    text = { Text(profile.name) },
                    onClick = {
                        onProfileSelected(profile.id)
                        expanded = false
                    }
                )
            }
            if (profiles.isEmpty()) {
                DropdownMenuItem(text = { Text("No saved profiles yet") }, enabled = false, onClick = {})
            }
            if (active != null) {
                DropdownMenuItem(
                    text = { Text("Delete \"${active.name}\"") },
                    onClick = {
                        onProfileDelete(active.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun VideoSettingsCard(
    state: TranscodeUiState,
    onSettingsChanged: (TranscodeSettings) -> Unit
) {
    val settings = state.settings
    ElevatedCard {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = null)
                Column {
                    Text("Video styling", style = MaterialTheme.typography.titleMedium)
                    Text("Level, rate control, bit depth", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SettingDropdown(
                label = "Codec level",
                value = settings.level,
                allValues = enumValues<VideoLevel>().toList(),
                onValue = { value ->
                    onSettingsChanged(settings.copy(level = value))
                }
            ) { it.label }

            SettingDropdown(
                label = "Encoder preset",
                value = settings.preset,
                allValues = enumValues<VideoPreset>().toList(),
                onValue = { value ->
                    onSettingsChanged(settings.copy(preset = value))
                }
            ) { it.label }

            SettingDropdown(
                label = "Scene tune",
                value = settings.tune,
                allValues = enumValues<VideoTune>().toList(),
                onValue = { value ->
                    onSettingsChanged(settings.copy(tune = value))
                }
            ) { it.label }

            val tenBitEnabled = remember(settings.tenBit, state.selectedCodecId) {
                val codec = state.selectedCodecId
                codec == "hevc" || codec == "av1"
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("10-bit color", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (tenBitEnabled) "Use HDR-friendly p010 output" else "Only available for HEVC or AV1",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.tenBit && tenBitEnabled,
                    onCheckedChange = { checked ->
                        if (tenBitEnabled) {
                            onSettingsChanged(settings.copy(tenBit = checked))
                        }
                    },
                    enabled = tenBitEnabled
                )
            }

            RateControlSection(settings = settings, onSettingsChanged = onSettingsChanged)

            SettingDropdown(
                label = "Frame rate",
                value = settings.frameRate,
                allValues = enumValues<FrameRateOption>().toList(),
                onValue = { value -> onSettingsChanged(settings.copy(frameRate = value)) }
            ) { it.label }

            SettingDropdown(
                label = "Output dimensions",
                value = settings.resolution,
                allValues = enumValues<ResolutionPreset>().toList(),
                onValue = { value -> onSettingsChanged(settings.copy(resolution = value)) }
            ) { it.label }
        }
    }
}

@Composable
private fun RateControlSection(
    settings: TranscodeSettings,
    onSettingsChanged: (TranscodeSettings) -> Unit
) {
    val rate = settings.videoRateControl
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Rate control", style = MaterialTheme.typography.titleMedium)
        SettingDropdown(
            label = "Mode",
            value = rate.mode,
            allValues = enumValues<RateControlMode>().toList(),
            onValue = { mode ->
                onSettingsChanged(settings.copy(videoRateControl = rate.copy(mode = mode)))
            }
        ) { it.label }

        when (rate.mode) {
            RateControlMode.Quality -> {
                SliderSettingRow(
                    title = "Quality (CRF)",
                    description = "Lower values = higher quality",
                    value = rate.quality.toFloat(),
                    range = 10f..36f,
                    steps = 26,
                    onValue = { value ->
                        onSettingsChanged(settings.copy(videoRateControl = rate.copy(quality = value.roundToInt())))
                    }
                )
            }
            RateControlMode.Quantizer -> {
                SliderSettingRow(
                    title = "Quantizer",
                    description = "Fine tune constant QP",
                    value = rate.quantizer.toFloat(),
                    range = 12f..42f,
                    steps = 30,
                    onValue = { value ->
                        onSettingsChanged(settings.copy(videoRateControl = rate.copy(quantizer = value.roundToInt())))
                    }
                )
            }
            RateControlMode.Bitrate -> {
                SliderSettingRow(
                    title = "Video bitrate",
                    description = "Target average bitrate in kbps",
                    value = rate.bitrateKbps.toFloat(),
                    range = 1000f..60000f,
                    steps = 58,
                    format = { "${it.roundToInt()} kbps" },
                    onValue = { value ->
                        onSettingsChanged(settings.copy(videoRateControl = rate.copy(bitrateKbps = value.roundToInt())))
                    }
                )
                SliderSettingRow(
                    title = "Max bitrate",
                    description = "Ceiling for VBR spikes",
                    value = rate.maxBitrateKbps.toFloat(),
                    range = rate.bitrateKbps.coerceAtLeast(1000).toFloat()..80000f,
                    steps = 60,
                    format = { "${it.roundToInt()} kbps" },
                    onValue = { value ->
                        onSettingsChanged(settings.copy(videoRateControl = rate.copy(maxBitrateKbps = value.roundToInt())))
                    }
                )
            }
        }

        SettingDropdown(
            label = "Bitrate strategy",
            value = settings.bitrateMode,
            allValues = enumValues<com.example.vputranscoder.model.BitrateMode>().toList(),
            onValue = { value -> onSettingsChanged(settings.copy(bitrateMode = value)) }
        ) { it.label }
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    description: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    format: (Float) -> String = { v -> v.roundToInt().toString() },
    onValue: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        var sliderValue by remember { mutableFloatStateOf(value) }
        LaunchedEffect(value) {
            sliderValue = value
        }
        Slider(
            value = sliderValue,
            onValueChange = { newValue ->
                sliderValue = newValue
                onValue(newValue)
            },
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth()
        )
        Text(format(sliderValue), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AudioSettingsCard(
    state: TranscodeUiState,
    onSettingsChanged: (TranscodeSettings) -> Unit
) {
    val settings = state.settings
    val audio = settings.audio
    ElevatedCard {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.BarChart, contentDescription = null)
                Column {
                    Text("Audio mix", style = MaterialTheme.typography.titleMedium)
                    Text("Codec and bitrate controls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SettingDropdown(
                label = "Audio codec",
                value = audio.codec,
                allValues = enumValues<AudioCodecOption>().toList(),
                onValue = { value -> onSettingsChanged(settings.copy(audio = audio.copy(codec = value))) }
            ) { it.label }

            AnimatedVisibility(visible = audio.codec != AudioCodecOption.Copy) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingDropdown(
                        label = "Bitrate mode",
                        value = audio.bitrateMode,
                        allValues = enumValues<com.example.vputranscoder.model.AudioBitrateMode>().toList(),
                        onValue = { mode -> onSettingsChanged(settings.copy(audio = audio.copy(bitrateMode = mode))) }
                    ) { it.label }

                    SliderSettingRow(
                        title = "Audio bitrate",
                        description = "kbit/s (higher keeps more detail)",
                        value = audio.bitrateKbps.toFloat(),
                        range = 64f..512f,
                        steps = 44,
                        format = { "${it.roundToInt()} kbps" },
                        onValue = { value ->
                            onSettingsChanged(settings.copy(audio = audio.copy(bitrateKbps = value.roundToInt())))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    state: TranscodeUiState,
    onCancel: () -> Unit
) {
    val stats = state.statistics
    OutlinedCard {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Session status", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(
                progress = { state.progressFraction },
                modifier = Modifier.fillMaxWidth()
            )
            Text(state.progressMessage, style = MaterialTheme.typography.bodySmall)

            if (stats.hasMetrics) {
                UsageIndicator(
                    title = "GPU",
                    progress = (stats.fps?.div(60.0)?.coerceIn(0.0, 1.0) ?: 0.0).toFloat(),
                    detail = stats.fps?.let { "%.1f fps".format(it) } ?: "Waiting"
                )
                UsageIndicator(
                    title = "CPU",
                    progress = stats.speed?.let { (1.0 / it).coerceIn(0.0, 1.0) }?.toFloat() ?: 0f,
                    detail = stats.speed?.let { "${"%.2f".format(it)}x" } ?: "N/A"
                )
                UsageIndicator(
                    title = "VPU",
                    progress = stats.bitrateKbps?.div(40000.0)?.coerceIn(0.0, 1.0)?.toFloat() ?: 0f,
                    detail = stats.bitrateKbps?.let { "${it.roundToInt()} kbps" } ?: "N/A"
                )
            } else {
                Text(
                    text = "Hardware telemetry is unavailable for this transcoder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.stage == TranscodeStage.Running) {
                Button(onClick = onCancel) {
                    Icon(Icons.Rounded.Cancel, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cancel job")
                }
            }
        }
    }
}

@Composable
private fun UsageIndicator(
    title: String,
    progress: Float,
    detail: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LogCard(state: TranscodeUiState) {
    val clipboard = LocalClipboardManager.current
    val combinedLog = remember(state.logLines) { state.logLines.joinToString("\n") }
    ElevatedCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Session log", style = MaterialTheme.typography.titleMedium)
                TextButton(
                    onClick = { clipboard.setText(AnnotatedString(combinedLog)) },
                    enabled = combinedLog.isNotBlank()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy log")
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                items(state.logLines) { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun StartButton(
    state: TranscodeUiState,
    onStartTranscode: () -> Unit
) {
    val label = when (state.stage) {
        TranscodeStage.Idle, TranscodeStage.Completed -> "Start render"
        TranscodeStage.Running -> "Running…"
        TranscodeStage.Failed -> "Retry render"
    }
    Button(
        onClick = onStartTranscode,
        enabled = state.canStart,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(label)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SettingDropdown(
    label: String,
    value: T,
    allValues: List<T>,
    onValue: (T) -> Unit,
    labelFor: (T) -> String
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            value = labelFor(value),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
        )

        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            allValues.forEach { option ->
                DropdownMenuItem(
                    text = { Text(labelFor(option)) },
                    onClick = {
                        onValue(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun KeepScreenOnEffect(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(enabled, context) {
        val activity = context.findActivity()
        val window = activity?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
