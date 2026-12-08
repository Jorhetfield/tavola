package com.tavola.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tavola.core.designsystem.calendar.TavolaWeekSelector
import com.tavola.core.designsystem.calendar.WeekSelectorModel
import com.tavola.core.designsystem.loading.TavolaLoadingIndicator
import com.tavola.core.designsystem.scaffold.TavolaScaffold
import com.tavola.core.designsystem.snackbar.TavolaSnackbarHost
import com.tavola.core.designsystem.snackbar.TavolaSnackbarVisuals
import com.tavola.core.designsystem.snackbar.TavolaUndoSnackbarEffect
import com.tavola.core.designsystem.theme.TavolaTheme
import com.tavola.core.designsystem.topbar.TavolaTopBar
import com.tavola.core.designsystem.topbar.TavolaTopBarAction
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The landing screen of the app: the weekly calendar.
 *
 * @param mealPicker content of the meal picker, which `:app` provides (see [MealPickerSlot]).
 * @param weekShopping content of the sheet that adds the ingredients of the week to the shopping list, which `:app` provides (see
 * [WeekShoppingSlot]); with it the top bar gets a button that opens it.
 * @param onOpenRecipe asks `:app` to show a recipe; a meal of a day that is over opens its recipe this way.
 * @param onOpenGroup if not `null` adds a button to the top bar that asks `:app` to show the group of the person.
 */
@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    mealPicker: MealPickerSlot? = null,
    weekShopping: WeekShoppingSlot? = null,
    onOpenRecipe: (recipeId: String) -> Unit = {},
    onOpenGroup: (() -> Unit)? = null,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel) { viewModel.toActions() }
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    var weekShoppingOpen by rememberSaveable { mutableStateOf(false) }
    // How many things the sheet just added, until the notice that says so has been shown. Zero when there is nothing to say.
    var addedCount by rememberSaveable { mutableIntStateOf(0) }
    // Changes with every add, so two adds of the same amount in a row each show their notice.
    var noticeId by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(noticeId) {
        if (addedCount > 0) {
            val message = resources.getQuantityString(R.plurals.calendar_week_shopping_added, addedCount, addedCount)
            val visuals = TavolaSnackbarVisuals(message, actionLabel = null, withDismissAction = true, timeoutMillis = NOTICE_MILLIS)
            withTimeoutOrNull(NOTICE_MILLIS) { snackbarHostState.showSnackbar(visuals) }
            // Cleared only once the notice is over: clearing it first would restart this effect and cancel the notice at once.
            addedCount = 0
        }
    }

    CalendarContent(
        state = state,
        actions = actions,
        modifier = modifier,
        mealPicker = mealPicker,
        onOpenRecipe = onOpenRecipe,
        onOpenGroup = onOpenGroup,
        onWeekShoppingClick = weekShopping?.let { { weekShoppingOpen = true } },
        snackbarHostState = snackbarHostState,
    )
    val success = state as? CalendarUiState.Success
    if (weekShoppingOpen && weekShopping != null && success != null) {
        WeekShoppingHost(
            weekStart = success.weekStart,
            onDismiss = { added ->
                weekShoppingOpen = false
                // Closing twice (the sheet reports 0 when it is swiped away) must not wipe the count of what was just added.
                if (added > 0) {
                    addedCount = added
                    noticeId++
                }
            },
            content = weekShopping,
        )
    }
}

private const val NOTICE_MILLIS = 4_000L

/** Stateless part of the screen: it receives the state and the actions, so it can be previewed and tested. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarContent(
    state: CalendarUiState,
    actions: CalendarActions,
    modifier: Modifier = Modifier,
    mealPicker: MealPickerSlot? = null,
    onOpenRecipe: (recipeId: String) -> Unit = {},
    onOpenGroup: (() -> Unit)? = null,
    onWeekShoppingClick: (() -> Unit)? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    TavolaUndoSnackbarEffect(
        removed = (state as? CalendarUiState.Success)?.removedTask,
        message = stringResource(R.string.calendar_task_removed),
        undoLabel = stringResource(R.string.calendar_task_undo),
        hostState = snackbarHostState,
        onUndo = actions.onTaskRemoveUndo,
        onShown = actions.onTaskRemovedShown,
    )
    TavolaScaffold(
        modifier = modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { CalendarTopBar(state, actions, onOpenGroup, onWeekShoppingClick, topBarScroll) },
        reservesFloatingBarSpace = true,
        snackbarHost = { TavolaSnackbarHost(snackbarHostState) },
    ) { contentPadding ->
        when (state) {
            CalendarUiState.Loading -> CenteredState(contentPadding) {
                TavolaLoadingIndicator(label = stringResource(R.string.calendar_loading))
            }

            CalendarUiState.Error -> CenteredState(contentPadding) { CalendarError(actions.onRetryClick) }

            is CalendarUiState.Success -> WeekContent(state, actions, contentPadding, mealPicker, onOpenRecipe)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarTopBar(
    state: CalendarUiState,
    actions: CalendarActions,
    onOpenGroup: (() -> Unit)?,
    onWeekShoppingClick: (() -> Unit)?,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val locale = rememberLocale()
    val success = state as? CalendarUiState.Success
    val groupAction = onOpenGroup?.let { openGroup ->
        TavolaTopBarAction(Icons.Rounded.Groups, R.string.calendar_group, openGroup)
    }
    // Only on a loaded week, which is what the sheet reads.
    val shoppingAction = onWeekShoppingClick?.takeIf { success != null }?.let { openShopping ->
        TavolaTopBarAction(Icons.Rounded.AddShoppingCart, R.string.calendar_week_shopping, openShopping)
    }

    Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
        TavolaTopBar(
            title = success?.let { loaded -> monthYearTitle(loaded.weekStart, locale) } ?: stringResource(R.string.calendar_title),
            subtitle = success?.let { loaded -> stringResource(R.string.calendar_week_number, isoWeekNumber(loaded.weekStart)) },
            actions = listOfNotNull(shoppingAction, groupAction),
            scrollBehavior = scrollBehavior,
        )
        if (success != null) {
            TavolaWeekSelector(
                model = WeekSelectorModel(label = weekRangeLabel(success.weekStart, locale), isCurrentWeek = success.isCurrentWeek),
                onPreviousClick = actions.onPreviousWeekClick,
                onNextClick = actions.onNextWeekClick,
                onTodayClick = actions.onTodayClick,
                modifier = Modifier.padding(horizontal = TavolaTheme.spacing.lg, vertical = TavolaTheme.spacing.sm),
            )
        }
    }
}

@Composable
private fun CenteredState(contentPadding: PaddingValues, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
