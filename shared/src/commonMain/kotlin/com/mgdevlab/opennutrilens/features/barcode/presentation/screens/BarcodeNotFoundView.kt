package com.mgdevlab.opennutrilens.features.barcode.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.barcode_enter_manually_cta
import com.mgdevlab.opennutrilens.resources.barcode_no_key_desc
import com.mgdevlab.opennutrilens.resources.barcode_no_key_title
import com.mgdevlab.opennutrilens.resources.barcode_not_found_desc
import com.mgdevlab.opennutrilens.resources.barcode_not_found_title
import com.mgdevlab.opennutrilens.resources.barcode_scan_another_cta
import com.mgdevlab.opennutrilens.resources.barcode_scan_with_ai_cta
import com.mgdevlab.opennutrilens.resources.barcode_scan_with_ai_hint
import com.mgdevlab.opennutrilens.resources.settings_title
import org.jetbrains.compose.resources.stringResource

/**
 * Focused intermediate screen shown when a scanned barcode is missing from local cache and
 * Open Food Facts, offering 2-step AI Label scanning (when BYOK key is set) or manual entry.
 */
@Composable
fun BarcodeNotFoundView(
    barcode: String,
    hasApiKey: Boolean,
    onScanWithAi: () -> Unit,
    onEnterManually: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spacing.lg, vertical = spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Spacer(modifier = Modifier.weight(0.6f))

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        Text(
            text = stringResource(Res.string.barcode_not_found_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        if (barcode.isNotBlank()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = barcode,
                    style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = spacing.md, vertical = 6.dp),
                )
            }
        }

        Text(
            text = stringResource(Res.string.barcode_not_found_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.weight(1f))

        if (hasApiKey) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NutriPrimaryButton(
                    text = stringResource(Res.string.barcode_scan_with_ai_cta),
                    onClick = onScanWithAi,
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(Res.string.barcode_scan_with_ai_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                NutriSecondaryButton(
                    text = stringResource(Res.string.barcode_enter_manually_cta),
                    onClick = onEnterManually,
                    leadingIcon = Icons.Rounded.Edit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                NutriSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Text(
                            text = stringResource(Res.string.barcode_no_key_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.barcode_no_key_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        NutriSecondaryButton(
                            text = stringResource(Res.string.settings_title),
                            onClick = onOpenSettings,
                            leadingIcon = Icons.Rounded.Settings,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                NutriPrimaryButton(
                    text = stringResource(Res.string.barcode_enter_manually_cta),
                    onClick = onEnterManually,
                    leadingIcon = Icons.Rounded.Edit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        NutriTextAction(
            text = stringResource(Res.string.barcode_scan_another_cta),
            onClick = onScanAnother,
            leadingIcon = Icons.Rounded.QrCodeScanner,
        )
    }
}
