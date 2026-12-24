package com.mgdevlab.opennutrilens.features.ailogger.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import org.koin.compose.koinInject

/**
 * Reusable photo renderer backed by [MealPhotoStorage.resolveDisplayModel] and Coil 3 `AsyncImage`.
 */
@Composable
fun MealPhotoImage(
    relativePath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    mealPhotoStorage: MealPhotoStorage = koinInject(),
) {
    val model = remember(relativePath, mealPhotoStorage) {
        mealPhotoStorage.resolveDisplayModel(relativePath)
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Restaurant,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp),
            )
        }
    }
}
