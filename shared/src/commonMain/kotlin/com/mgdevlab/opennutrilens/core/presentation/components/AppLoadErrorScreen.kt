package com.mgdevlab.opennutrilens.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.app_load_error_message
import com.mgdevlab.opennutrilens.resources.app_load_error_title
import com.mgdevlab.opennutrilens.resources.retry_button
import org.jetbrains.compose.resources.stringResource

/**
 * Fallback error screen shown if startup preference loading fails after all read retries.
 */
@Composable
fun AppLoadErrorScreen(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val layout = OpenNutriLensTheme.layout
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(spacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(layout.touchTargetMin),
        )
        Spacer(modifier = Modifier.height(spacing.lg))
        Text(
            text = stringResource(Res.string.app_load_error_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.sm))
        Text(
            text = stringResource(Res.string.app_load_error_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.xl))
        Button(
            onClick = onRetry,
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(layout.iconMd),
            )
            Spacer(modifier = Modifier.size(spacing.sm))
            Text(text = stringResource(Res.string.retry_button))
        }
    }
}
