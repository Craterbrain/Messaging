package com.android.messaging.ui.vcarddetail.common

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.plait.design.PlaitVector
import app.plait.design.m3.TileIconButton
import com.android.messaging.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VCardDetailTopAppBar(
    onNavigateBack: () -> Unit,
    canAddToContacts: Boolean,
    onAddToContactsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = stringResource(R.string.vcard_detail_activity_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            TileIconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = PlaitVector.Back,
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        actions = {
            if (canAddToContacts) {
                TileIconButton(onClick = onAddToContactsClick) {
                    Icon(
                        imageVector = PlaitVector.PersonAdd,
                        contentDescription = stringResource(R.string.action_add_contact),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}
