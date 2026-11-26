package com.android.messaging.ui.conversation.composer.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.android.messaging.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val stickerTypes = setOf("image/png", "image/webp", "image/gif")

@Composable
internal fun LocalStickerPicker(
    onPickImage: () -> Unit,
    onAttach: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("plait_stickers", Context.MODE_PRIVATE) }
    var tree by remember { mutableStateOf(prefs.getString("folder", null)?.let(Uri::parse)) }
    var stickers by remember { mutableStateOf<List<Sticker>>(emptyList()) }
    var inaccessible by remember { mutableStateOf(false) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null && uri != tree) {
            val previous = tree
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                prefs.edit().putString("folder", uri.toString()).apply()
                tree = uri
                previous?.let {
                    runCatching { context.contentResolver.releasePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                }
            } catch (e: SecurityException) {
                inaccessible = true
            }
        }
    }
    LaunchedEffect(tree) {
        val current = tree ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { runCatching { readStickers(context, current) }.getOrNull() }
        stickers = loaded.orEmpty()
        inaccessible = loaded == null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.plait_attach_stickers)) },
        text = {
            Column {
                if (stickers.isEmpty()) {
                    Text(stringResource(if (inaccessible) R.string.plait_sticker_unavailable else R.string.plait_sticker_empty))
                } else {
                    LazyVerticalGrid(GridCells.Adaptive(62.dp), Modifier.heightIn(max = 250.dp)) {
                        items(stickers, key = { it.uri.toString() }) { sticker ->
                            AsyncImage(
                                model = sticker.uri,
                                contentDescription = sticker.name,
                                modifier = Modifier.size(62.dp).clickable {
                                    onAttach(listOf(sticker.uri.toString()))
                                    onDismiss()
                                }.padding(6.dp),
                            )
                        }
                    }
                }
                TextButton(onClick = { folderPicker.launch(tree) }) {
                    Text(stringResource(R.string.plait_sticker_select_folder))
                }
                TextButton(onClick = {
                    onDismiss()
                    onPickImage()
                }) { Text(stringResource(R.string.plait_sticker_select_file)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}

private data class Sticker(val uri: Uri, val name: String)

private fun readStickers(context: Context, tree: Uri): List<Sticker> {
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val columns = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
    )
    return context.contentResolver.query(children, columns, null, null, null)?.use { rows ->
        buildList {
            var scanned = 0
            while (size < 100 && scanned++ < 1000 && rows.moveToNext()) {
                if (rows.getString(2) in stickerTypes) {
                    add(Sticker(DocumentsContract.buildDocumentUriUsingTree(tree, rows.getString(0)), rows.getString(1)))
                }
            }
        }
    }.orEmpty()
}
