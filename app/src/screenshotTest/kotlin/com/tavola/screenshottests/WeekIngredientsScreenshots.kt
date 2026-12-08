package com.tavola.screenshottests

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.tools.screenshot.PreviewTest
import com.tavola.core.designsystem.preview.TavolaFontScalePreviews
import com.tavola.core.designsystem.preview.TavolaPreviews
import com.tavola.core.designsystem.theme.TavolaTheme
import com.tavola.feature.recipes.WeekIngredientsContent
import com.tavola.feature.recipes.WeekIngredientsUiState

@Composable
private fun WeekSheet(state: WeekIngredientsUiState) {
    TavolaTheme {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(0f), bottomEnd = CornerSize(0f)),
        ) {
            WeekIngredientsContent(state, onClose = {}, onRetryClick = {}, addToShopping = { _, _ -> })
        }
    }
}

/** The sheet of the ingredients of the week when no recipe is planned for the rest of it. */
@PreviewTest
@TavolaPreviews
@Composable
fun WeekIngredientsEmptyScreenshot() = WeekSheet(WeekIngredientsUiState.Empty)

@PreviewTest
@TavolaFontScalePreviews
@Composable
fun WeekIngredientsEmptyFontScaleScreenshot() = WeekSheet(WeekIngredientsUiState.Empty)

@PreviewTest
@TavolaPreviews
@Composable
fun WeekIngredientsErrorScreenshot() = WeekSheet(WeekIngredientsUiState.Error)
