package com.mavik.vital.ui.body

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.mavik.vital.ui.theme.LocalVitalColors
import com.mavik.vital.ui.theme.VitalTypography
import java.io.File

@Composable
fun ProgressPhotoFrame(
    file: File?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVitalColors.current
    val bitmap = remember(file?.absolutePath, file?.lastModified()) {
        file?.takeIf { it.isFile }?.let { f ->
            BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
        }
    }
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceSunken),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                "No photo",
                style = VitalTypography.body,
                color = colors.ink3,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
