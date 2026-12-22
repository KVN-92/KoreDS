package com.example.feature.gamecompanion

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Stable
data class CompanionSafActions(
    val launchSpeedrunImport: () -> Unit,
    val launchSpeedrunExport: (SpeedrunExportFormat) -> Unit,
    val launchNotesExport: () -> Unit
)

/**
 * Reusable Android Storage Access Framework (SAF) picker bridge for Game Companion:
 * - Zero storage permissions required (uses OpenDocument / CreateDocument)
 * - Supports bidirectional .lss (LiveSplit XML v1.7+), .json, and .csv split files
 * - Supports Notes & Checklist .md export
 * - Gracefully degrades to safe no-ops when rendered outside an ActivityResultRegistryOwner
 */
@Composable
fun rememberCompanionSafActions(
    gameId: String,
    gameTitle: String,
    profile: GameCompanionProfile,
    viewModel: GameCompanionViewModel
): CompanionSafActions {
    val context = LocalContext.current
    val registryOwner = LocalActivityResultRegistryOwner.current
    if (registryOwner == null) {
        return remember {
            CompanionSafActions(
                launchSpeedrunImport = {},
                launchSpeedrunExport = {},
                launchNotesExport = {}
            )
        }
    }

    var pendingExportPayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val displayName = resolveDocumentDisplayName(context, uri)
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (raw == null) {
            viewModel.postCompanionNotice("Could not read selected file")
        } else {
            viewModel.prepareSpeedrunImport(
                rawContent = raw,
                fileName = displayName,
                fallbackGameName = gameTitle
            )
        }
    }

    val exportLssLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(SpeedrunExportFormat.LSS.mimeType)
    ) { uri: Uri? ->
        writeExportPayload(context, uri, pendingExportPayload, viewModel)
        pendingExportPayload = null
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(SpeedrunExportFormat.JSON.mimeType)
    ) { uri: Uri? ->
        writeExportPayload(context, uri, pendingExportPayload, viewModel)
        pendingExportPayload = null
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(SpeedrunExportFormat.CSV.mimeType)
    ) { uri: Uri? ->
        writeExportPayload(context, uri, pendingExportPayload, viewModel)
        pendingExportPayload = null
    }

    val exportNotesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri: Uri? ->
        writeExportPayload(context, uri, pendingExportPayload, viewModel)
        pendingExportPayload = null
    }

    return remember(gameId, gameTitle, profile, viewModel) {
        CompanionSafActions(
            launchSpeedrunImport = {
                runCatching {
                    importLauncher.launch(
                        arrayOf(
                            "*/*",
                            "application/xml",
                            "text/xml",
                            "application/json",
                            "text/csv",
                            "text/plain"
                        )
                    )
                }.onFailure {
                    viewModel.postCompanionNotice("File picker unavailable on this display")
                }
            },
            launchSpeedrunExport = { format ->
                val payload = viewModel.buildSpeedrunExportPayload(gameId, gameTitle, format)
                pendingExportPayload = payload
                val launcher = when (format) {
                    SpeedrunExportFormat.LSS -> exportLssLauncher
                    SpeedrunExportFormat.JSON -> exportJsonLauncher
                    SpeedrunExportFormat.CSV -> exportCsvLauncher
                }
                runCatching {
                    launcher.launch(payload.first)
                }.onFailure {
                    pendingExportPayload = null
                    viewModel.postCompanionNotice("Export picker unavailable on this display")
                }
            },
            launchNotesExport = {
                val safeName = gameTitle.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "game" }
                val fileName = "${safeName}_notes.md"
                val content = viewModel.buildNotesExportMarkdown(gameTitle, profile)
                pendingExportPayload = fileName to content
                runCatching {
                    exportNotesLauncher.launch(fileName)
                }.onFailure {
                    pendingExportPayload = null
                    viewModel.postCompanionNotice("Export picker unavailable on this display")
                }
            }
        )
    }
}

private fun writeExportPayload(
    context: Context,
    uri: Uri?,
    payload: Pair<String, String>?,
    viewModel: GameCompanionViewModel
) {
    if (uri == null || payload == null) return
    val (fileName, body) = payload
    val ok = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(body.toByteArray(Charsets.UTF_8))
            stream.flush()
        } != null
    }.getOrDefault(false)
    if (ok) {
        viewModel.postCompanionNotice("Exported $fileName ✓")
    } else {
        viewModel.postCompanionNotice("Could not save $fileName")
    }
}

private fun resolveDocumentDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
        } else {
            null
        }
    } ?: uri.lastPathSegment
}.getOrNull()
