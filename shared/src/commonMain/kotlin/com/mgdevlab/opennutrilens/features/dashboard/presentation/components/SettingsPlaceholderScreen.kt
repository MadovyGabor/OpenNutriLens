package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.language_en
import com.mgdevlab.opennutrilens.resources.language_hu
import com.mgdevlab.opennutrilens.resources.language_section_title
import com.mgdevlab.opennutrilens.resources.language_sk
import com.mgdevlab.opennutrilens.resources.language_system
import com.mgdevlab.opennutrilens.resources.open_diagnostics
import com.mgdevlab.opennutrilens.resources.settings_appearance_title
import com.mgdevlab.opennutrilens.resources.settings_dark_mode_label
import com.mgdevlab.opennutrilens.resources.settings_dark_mode_subtitle
import com.mgdevlab.opennutrilens.resources.settings_placeholder_subtitle
import com.mgdevlab.opennutrilens.resources.settings_placeholder_title
import com.mgdevlab.opennutrilens.resources.settings_title
import org.jetbrains.compose.resources.stringResource

/**
 * Clean Settings tab placeholder hosting light/dark theme switching and Platform Diagnostics
 * access until Milestone 5 replaces it with the full Settings screen.
 */
@Composable
fun SettingsPlaceholderScreen(
    isDarkTheme: Boolean,
    currentLanguageTag: String?,
    onToggleTheme: () -> Unit,
    onSelectLanguage: (String?) -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        Text(
            text = stringResource(Res.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        NutriHeroCard(
            title = stringResource(Res.string.settings_appearance_title),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = stringResource(Res.string.settings_dark_mode_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.settings_dark_mode_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = { onToggleTheme() },
                )
            }
        }

        NutriHeroCard(
            title = stringResource(Res.string.language_section_title),
        ) {
            val languageOptions = listOf(
                null to stringResource(Res.string.language_system),
                "en" to stringResource(Res.string.language_en),
                "hu" to stringResource(Res.string.language_hu),
                "sk" to stringResource(Res.string.language_sk),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                languageOptions.forEach { (tag, label) ->
                    val isSelected = currentLanguageTag == tag
                    Surface(
                        onClick = { onSelectLanguage(tag) },
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = spacing.touchTargetMin),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = spacing.xs, vertical = spacing.sm),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }

        NutriHeroCard(
            title = stringResource(Res.string.settings_placeholder_title),
            subtitle = stringResource(Res.string.settings_placeholder_subtitle),
        ) {
            NutriSecondaryButton(
                text = stringResource(Res.string.open_diagnostics),
                onClick = onOpenDiagnostics,
                leadingIcon = Icons.Rounded.Settings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
