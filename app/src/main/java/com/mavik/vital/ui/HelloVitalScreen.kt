package com.mavik.vital.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mavik.vital.ui.theme.VitalTypography

/**
 * M0 placeholder screen. Cream background with a Newsreader title,
 * proving the design system renders end to end.
 */
@Composable
fun HelloVitalScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Hello Vital",
            style = VitalTypography.title,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
