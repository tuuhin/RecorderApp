package com.eva.feature_transcriptions.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.eva.designsystem.R as UiR
import com.eva.feature_transcriptions.R

@Composable
internal fun TranscriptionScreenTopAppBar(
    onDelete: () -> Unit,
    onRegenerate: () -> Unit,
    onExport: () -> Unit,
    navigation: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isActionEnabled: Boolean = false,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    var showDropDown by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(R.string.transcriptions_delete_dialog_title)) },
            text = { Text(text = stringResource(R.string.transcriptions_delete_dialog_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) { Text(text = stringResource(R.string.transcriptions_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(R.string.transcriptions_cancel))
                }
            },
        )
    }

    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.transcriptions_screen_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = navigation,
        actions = {
            Box {
                IconButton(onClick = { showDropDown = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.transcriptions_more_options),
                    )
                }
                DropdownMenu(
                    expanded = showDropDown,
                    onDismissRequest = { showDropDown = false },
                    shape = MaterialTheme.shapes.large,
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.transcriptions_export)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(UiR.drawable.ic_export),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showDropDown = false
                            onExport()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.transcriptions_regenerate)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                            )
                        },
                        enabled = isActionEnabled,
                        onClick = {
                            showDropDown = false
                            onRegenerate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.transcriptions_delete)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                            )
                        },
                        enabled = isActionEnabled,
                        onClick = {
                            showDropDown = false
                            showDeleteDialog = true
                        },
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior,
        modifier = modifier,
    )
}
