package com.android.messaging.ui.conversationpicker.common

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.plait.design.PlaitVector
import app.plait.design.m3.TileIconButton
import com.android.messaging.R
import com.android.messaging.ui.common.components.SearchTopAppBarField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickerTopAppBar(
    isSearchActive: Boolean,
    inSelectionMode: Boolean,
    selectedCount: Int,
    searchState: TextFieldState,
    @StringRes title: Int,
    @StringRes searchHint: Int,
    onNavigateBack: () -> Unit,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onSelectionClear: () -> Unit,
) {
    TopAppBar(
        title = {
            PickerTopAppBarTitle(
                isSearchActive = isSearchActive,
                inSelectionMode = inSelectionMode,
                selectedCount = selectedCount,
                searchState = searchState,
                title = title,
                searchHint = searchHint,
            )
        },
        navigationIcon = {
            PickerNavigationIcon(
                isSearchActive = isSearchActive,
                inSelectionMode = inSelectionMode,
                onNavigateBack = onNavigateBack,
                onSearchClose = onSearchClose,
                onSelectionClear = onSelectionClear,
            )
        },
        actions = {
            PickerTopAppBarActions(
                isSearchActive = isSearchActive,
                inSelectionMode = inSelectionMode,
                searchState = searchState,
                onSearchOpen = onSearchOpen,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickerReviewTopAppBar(
    @StringRes title: Int,
    onBack: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(id = title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            TileIconButton(onClick = onBack) {
                Icon(
                    imageVector = PlaitVector.Back,
                    contentDescription = stringResource(R.string.share_cancel),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

@Composable
private fun PickerTopAppBarTitle(
    isSearchActive: Boolean,
    inSelectionMode: Boolean,
    selectedCount: Int,
    searchState: TextFieldState,
    @StringRes title: Int,
    @StringRes searchHint: Int,
) {
    when {
        isSearchActive -> {
            SearchTopAppBarField(
                state = searchState,
                hint = searchHint,
            )
        }

        inSelectionMode -> {
            Text(
                text = stringResource(R.string.share_selection_count, selectedCount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        else -> {
            Text(
                text = stringResource(id = title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PickerNavigationIcon(
    isSearchActive: Boolean,
    inSelectionMode: Boolean,
    onNavigateBack: () -> Unit,
    onSearchClose: () -> Unit,
    onSelectionClear: () -> Unit,
) {
    val onClick = when {
        isSearchActive -> onSearchClose
        inSelectionMode -> onSelectionClear
        else -> onNavigateBack
    }

    val imageVector = when {
        inSelectionMode && !isSearchActive -> PlaitVector.Close
        else -> PlaitVector.Back
    }

    val contentDescription = when {
        inSelectionMode && !isSearchActive -> stringResource(R.string.share_selection_clear)
        else -> stringResource(R.string.share_cancel)
    }

    TileIconButton(onClick = onClick) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun PickerTopAppBarActions(
    isSearchActive: Boolean,
    inSelectionMode: Boolean,
    searchState: TextFieldState,
    onSearchOpen: () -> Unit,
) {
    when {
        isSearchActive && searchState.text.isNotEmpty() -> {
            TileIconButton(onClick = { searchState.clearText() }) {
                Icon(
                    imageVector = PlaitVector.Close,
                    contentDescription = stringResource(R.string.share_search_clear),
                )
            }
        }

        isSearchActive -> Unit

        inSelectionMode -> Unit

        else -> {
            TileIconButton(onClick = onSearchOpen) {
                Icon(
                    imageVector = PlaitVector.Search,
                    contentDescription = stringResource(R.string.share_search),
                )
            }
        }
    }
}
