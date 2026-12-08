package com.tavola.feature.calendar

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tavola.core.designsystem.sheet.TavolaModalBottomSheet
import com.tavola.core.designsystem.sheet.rememberSheetCloser
import kotlinx.datetime.LocalDate

/**
 * Content that adds the ingredients of the recipes planned for the week that starts on `weekStart` to the shopping list, which `:app`
 * provides so this module knows neither the recipes nor the shopping list. It calls `onClose` with how many things it added, once they
 * are added (0 if there was nothing to add).
 */
typealias WeekShoppingSlot = @Composable (weekStart: LocalDate, onClose: (added: Int) -> Unit) -> Unit

/**
 * The bottom sheet that hosts [content] for the week of [weekStart]. It closes with the animation of the theme when the content is
 * done and then calls [onDismiss] with how many things were added (0 if it was swiped away or tapped outside).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeekShoppingHost(weekStart: LocalDate, onDismiss: (added: Int) -> Unit, content: WeekShoppingSlot) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var added by remember { mutableIntStateOf(0) }
    val close = rememberSheetCloser(sheetState, onClosed = { onDismiss(added) })
    TavolaModalBottomSheet(onDismissRequest = { onDismiss(0) }, sheetState = sheetState) {
        content(weekStart) { count ->
            added = count
            close()
        }
    }
}
