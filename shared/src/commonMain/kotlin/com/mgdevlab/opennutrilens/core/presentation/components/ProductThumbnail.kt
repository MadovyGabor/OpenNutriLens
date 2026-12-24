package com.mgdevlab.opennutrilens.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import org.koin.compose.koinInject

/**
 * Shared product thumbnail supporting local-first resolution ([localImagePath]), remote URL
 * loading via Coil 3 ([remoteImageUrl]), and a clean theme-token icon fallback when missing or
 * unreachable offline.
 */
@Composable
fun ProductThumbnail(
    localImagePath: String?,
    remoteImageUrl: String?,
    fallbackIcon: ImageVector,
    fallbackContainerColor: Color,
    fallbackIconTint: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    fallbackIconSize: Dp = 22.dp,
    mealPhotoStorage: MealPhotoStorage = koinInject(),
) {
    val localModel = remember(localImagePath, mealPhotoStorage) {
        localImagePath?.trim()?.takeIf { it.isNotEmpty() }?.let {
            mealPhotoStorage.resolveDisplayModel(it)
        }
    }
    val model: Any? = localModel ?: remoteImageUrl?.trim()?.takeIf { it.isNotEmpty() }
    var loadFailed by remember(model) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fallbackContainerColor),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null && !loadFailed) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = fallbackIconTint,
                modifier = Modifier.size(fallbackIconSize),
            )
        }
    }
}
