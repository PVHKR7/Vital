package com.mavik.vital.ui.body

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.mavik.vital.data.photos.PhotoPose
import com.mavik.vital.data.photos.PhotoStore
import com.mavik.vital.ui.components.PrimaryButton
import com.mavik.vital.ui.components.SecondaryButton
import com.mavik.vital.ui.components.VitalTextButton
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import java.io.File

@Composable
fun CheckInPhotosStep(
    dayKey: String,
    photoStore: PhotoStore,
    photoPresent: Map<PhotoPose, Boolean>,
    saving: Boolean,
    onSavedFromUri: (PhotoPose, Uri) -> Unit,
    onSavedFromFile: (PhotoPose, File) -> Unit,
    onFinish: () -> Unit,
    onSkipAll: () -> Unit,
) {
    val colors = LocalVitalColors.current
    val context = LocalContext.current
    var pendingPose by remember { mutableStateOf<PhotoPose?>(null) }
    var captureFile by remember { mutableStateOf<File?>(null) }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { ok ->
        val pose = pendingPose
        val file = captureFile
        pendingPose = null
        captureFile = null
        if (ok && pose != null && file != null) {
            onSavedFromFile(pose, file)
        } else {
            file?.delete()
        }
    }

    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val pose = pendingPose
        pendingPose = null
        if (uri != null && pose != null) onSavedFromUri(pose, uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("Progress photos", style = VitalTypography.title, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "Optional. Same spot, same light, same distance, relaxed posture, minimal clothing. Each pose is skippable.",
            style = VitalTypography.body,
            color = colors.ink2,
        )
        Spacer(Modifier.height(20.dp))

        PhotoPose.entries.forEach { pose ->
            val present = photoPresent[pose] == true
            Text(pose.label, style = VitalTypography.caption, color = colors.ink2)
            Spacer(Modifier.height(6.dp))
            ProgressPhotoFrame(
                file = if (present) photoStore.file(dayKey, pose) else null,
                contentDescription = pose.label,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VitalTextButton("Camera", onClick = {
                    pendingPose = pose
                    val file = photoStore.cameraCaptureFile()
                    captureFile = file
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    takePicture.launch(uri)
                })
                VitalTextButton("Gallery", onClick = {
                    pendingPose = pose
                    pickMedia.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                })
            }
            Spacer(Modifier.height(16.dp))
        }

        PrimaryButton(
            text = if (saving) "Saving…" else "Save check-in",
            enabled = !saving,
            onClick = onFinish,
        )
        Spacer(Modifier.height(8.dp))
        if (!saving) {
            SecondaryButton(
                text = "Skip photos & save",
                onClick = onSkipAll,
            )
        }
    }
}
