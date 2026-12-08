package com.mavik.vital.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mavik.vital.data.ai.AiApiFormat
import com.mavik.vital.data.ai.AiProviderSettings
import com.mavik.vital.data.ai.AiUrlPresets
import com.mavik.vital.data.ai.isHttpsUrl
import com.mavik.vital.data.ai.normalizeBaseUrl
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.SegmentedControl
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiProviderCard(
    settings: AiProviderSettings,
    testStatus: String?,
    testing: Boolean,
    onSave: (format: AiApiFormat, baseUrl: String, model: String, apiKey: String?) -> Unit,
    onTest: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalVitalColors.current
    var format by remember(settings.format) { mutableStateOf(settings.format) }
    var baseUrl by remember(settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var model by remember(settings.model) { mutableStateOf(settings.model) }
    var apiKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(Modifier.padding(16.dp)) {
        Text("AI provider", style = VitalTypography.heading, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "Any OpenAI- or Anthropic-compatible endpoint. The key is encrypted on this device.",
            style = VitalTypography.body,
            color = colors.ink2,
        )
        Spacer(Modifier.height(12.dp))

        Text("API format", style = VitalTypography.caption, color = colors.ink3)
        Spacer(Modifier.height(6.dp))
        SegmentedControl(
            options = listOf("OpenAI", "Anthropic"),
            selectedIndex = if (format == AiApiFormat.OPENAI_COMPATIBLE) 0 else 1,
            onSelect = {
                format = if (it == 0) AiApiFormat.OPENAI_COMPATIBLE else AiApiFormat.ANTHROPIC_COMPATIBLE
            },
        )
        Spacer(Modifier.height(12.dp))

        Text("Base URL", style = VitalTypography.caption, color = colors.ink3)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UrlPresetChip("OpenAI", selected = baseUrl == AiUrlPresets.OPENAI) {
                format = AiApiFormat.OPENAI_COMPATIBLE
                baseUrl = AiUrlPresets.OPENAI
            }
            UrlPresetChip("Anthropic", selected = baseUrl == AiUrlPresets.ANTHROPIC) {
                format = AiApiFormat.ANTHROPIC_COMPATIBLE
                baseUrl = AiUrlPresets.ANTHROPIC
            }
            UrlPresetChip("OpenRouter", selected = baseUrl == AiUrlPresets.OPENROUTER) {
                format = AiApiFormat.OPENAI_COMPATIBLE
                baseUrl = AiUrlPresets.OPENROUTER
            }
            UrlPresetChip("NVIDIA", selected = baseUrl == AiUrlPresets.NVIDIA) {
                format = AiApiFormat.OPENAI_COMPATIBLE
                baseUrl = AiUrlPresets.NVIDIA
            }
            UrlPresetChip("Custom", selected = false) { /* keep current; edit field below */ }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("https://…") },
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(12.dp))

        Text("Model", style = VitalTypography.caption, color = colors.ink3)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("e.g. meta/llama-3.1-8b-instruct") },
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(12.dp))

        Text(
            if (settings.hasKey) "API key (${settings.keyMasked})" else "API key",
            style = VitalTypography.caption,
            color = colors.ink3,
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(if (settings.hasKey) "Leave blank to keep saved key" else "Paste key")
            },
            visualTransformation = if (showKey) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                VitalTextButton(if (showKey) "Hide" else "Show", onClick = { showKey = !showKey })
            },
        )
        Spacer(Modifier.height(12.dp))

        localError?.let {
            Text(it, style = VitalTypography.body, color = colors.ink)
            Spacer(Modifier.height(8.dp))
        }
        testStatus?.let {
            Text(it, style = VitalTypography.body, color = colors.ink2)
            Spacer(Modifier.height(8.dp))
        }
        settings.supportsImages?.let { ok ->
            Text(
                if (ok) "Images ✓" else "This model can't read images — photos will be skipped",
                style = VitalTypography.caption,
                color = colors.ink3,
            )
            Spacer(Modifier.height(8.dp))
        }

        PrimaryButton(
            text = "Save",
            onClick = {
                val url = normalizeBaseUrl(baseUrl)
                if (!isHttpsUrl(url)) {
                    localError = "Base URL must be HTTPS"
                    return@PrimaryButton
                }
                if (model.isBlank()) {
                    localError = "Enter a model id"
                    return@PrimaryButton
                }
                if (!settings.hasKey && apiKey.isBlank()) {
                    localError = "Paste an API key"
                    return@PrimaryButton
                }
                localError = null
                onSave(format, url, model.trim(), apiKey.ifBlank { null })
                apiKey = ""
            },
        )
        Spacer(Modifier.height(8.dp))
        SecondaryButton(
            text = if (testing) "Testing…" else "Test",
            onClick = {
                if (!testing) onTest()
            },
        )
        if (settings.isConfigured) {
            Spacer(Modifier.height(8.dp))
            VitalTextButton("Remove provider", onClick = onRemove, color = colors.ink2)
        }
    }
}

/** Compact preset chip — avoids Material TextButton min-height gaps in the Base URL row. */
@Composable
private fun UrlPresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalVitalColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primaryTint else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.hairline),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            label,
            style = VitalTypography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.primary else colors.ink2,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalVitalColors.current.primary,
    unfocusedBorderColor = LocalVitalColors.current.hairline,
    focusedContainerColor = LocalVitalColors.current.surfaceSunken,
    unfocusedContainerColor = LocalVitalColors.current.surfaceSunken,
    cursorColor = LocalVitalColors.current.primary,
    focusedTextColor = LocalVitalColors.current.ink,
    unfocusedTextColor = LocalVitalColors.current.ink,
)
