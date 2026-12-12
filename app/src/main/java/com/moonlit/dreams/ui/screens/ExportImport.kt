package com.moonlit.dreams.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.moonlit.dreams.AppContainer
import com.moonlit.dreams.ui.components.GhostButton
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Export / import of the journal as a plain JSON file via the system document
 * picker. No network involved; the file is written wherever the user chooses.
 */
@Composable
fun ExportImportBlock(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var status by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = withContext(Dispatchers.IO) { container.dreams.exportJson() }
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("could not open destination")
                }.isSuccess
            }
            status = if (ok) "Journal exported." else "Export failed — try a different location."
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text == null) {
                status = "Could not read that file."
                return@launch
            }
            val imported = withContext(Dispatchers.IO) { container.dreams.importJson(text) }
            status = if (imported > 0) "Imported $imported dream${if (imported == 1) "" else "s"}."
            else "Nothing new to import (or the file wasn't a Moonlit Dreams export)."
        }
    }

    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(
                "Export journal",
                modifier = Modifier.weight(1f),
                onClick = {
                    exportLauncher.launch("moonlit-dreams-export.json")
                },
            )
            GhostButton(
                "Import journal",
                modifier = Modifier.weight(1f),
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            )
        }
        if (status != null) {
            Spacer(Modifier.height(8.dp))
            Text(status ?: "", style = MoonlitTypography.bodySmall, color = MoonlitColors.PaleCyan)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "A JSON file with titles, text, dates, tags, lucid markers and mood. Voice notes stay in app storage.",
            style = MoonlitTypography.labelSmall,
            color = MoonlitColors.SilverFaint,
        )
    }
}
