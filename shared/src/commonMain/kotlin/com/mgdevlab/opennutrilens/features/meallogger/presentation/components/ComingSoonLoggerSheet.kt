package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.logger_coming_soon_ai_desc
import com.mgdevlab.opennutrilens.resources.logger_coming_soon_ai_title
import com.mgdevlab.opennutrilens.resources.logger_coming_soon_barcode_desc
import com.mgdevlab.opennutrilens.resources.logger_coming_soon_barcode_title
import com.mgdevlab.opennutrilens.resources.logger_coming_soon_cta
import org.jetbrains.compose.resources.stringResource

/**
 * Clean focused placeholder bottom sheet for Milestone 6 (AI Photo & Voice) and
 * Milestone 7 (Barcode Scanner).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComingSoonLoggerSheet(
    isAiMode: Boolean,
    onDismiss: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = spacing.section, vertical = spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Icon(
                    imageVector = if (isAiMode) Icons.Rounded.AutoAwesome else Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(spacing.lg),
                )
            }

            Text(
                text = stringResource(
                    if (isAiMode) Res.string.logger_coming_soon_ai_title else Res.string.logger_coming_soon_barcode_title,
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(
                    if (isAiMode) Res.string.logger_coming_soon_ai_desc else Res.string.logger_coming_soon_barcode_desc,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(spacing.xs))

            NutriPrimaryButton(
                text = stringResource(Res.string.logger_coming_soon_cta),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}
