package com.carsgooner.tolyan

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: SettingsManager,
    prefs: AppSettings,
    dao: AppDao
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var clear by remember { mutableStateOf(false) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }

    fun execute(message: String, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                action()
                Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(
                    ctx, "Ошибка: ${e.localizedMessage ?: "операция не выполнена"}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                busy = false
            }
        }
    }

    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) execute("Резервная копия сохранена") {
            Backup.export(ctx, uri, dao, prefs)
        }
    }

    val importer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        restoreUri = uri
    }

    if (clear || restoreUri != null) {
        AlertDialog(
            onDismissRequest = {
                clear = false
                restoreUri = null
            },
            title = {
                Text(if (clear) "Удалить весь дневник?"
                else "Восстановить дневник?")
            },
            text = {
                Text(
                    if (clear)
                        "Все записи, фотографии и настройки будут удалены навсегда."
                    else
                        "Текущие записи будут заменены данными из архива. Сначала сохрани резервную копию."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = restoreUri
                    if (clear) {
                        execute("Дневник очищен") {
                            Backup.clear(ctx, dao, settings)
                        }
                    } else if (uri != null) {
                        execute("Дневник восстановлен") {
                            Backup.restore(ctx, uri, dao, settings)
                        }
                    }
                    clear = false
                    restoreUri = null
                }) { Text("Подтвердить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    clear = false
                    restoreUri = null
                }) { Text("Отмена") }
            }
        )
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Оформление", fontSize = 22.sp,
            fontWeight = FontWeight.Bold)

        ThemeMode.entries.forEach { mode ->
            Row(
                Modifier.fillMaxWidth().clickable {
                    scope.launch { settings.setTheme(mode) }
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = prefs.themeMode() == mode,
                    onClick = {
                        scope.launch { settings.setTheme(mode) }
                    }
                )
                Text(mode.title)
            }
        }

        HorizontalDivider()

        SettingSwitch("Показывать фотографии", prefs.showPhotos) {
            scope.launch { settings.setPhotos(it) }
        }

        SettingSwitch("Компактные карточки", prefs.compactCards) {
            scope.launch { settings.setCompact(it) }
        }

        SettingSwitch("Подсветка вкусов", prefs.autoHighlight) {
            scope.launch { settings.setHighlight(it) }
        }

        HorizontalDivider()

        Text("Управление данными", fontSize = 22.sp,
            fontWeight = FontWeight.Bold)

        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        Button(
            onClick = {
                exporter.launch("Tolyan_${System.currentTimeMillis()}.zip")
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сохранить резервную копию") }

        OutlinedButton(
            onClick = {
                importer.launch(arrayOf("application/zip", "application/octet-stream"))
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Восстановить из архива") }

        Text(
            "Архив содержит записи, фотографии и настройки. Храни его в безопасном месте.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedButton(
            onClick = { clear = true },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) { Text("Удалить все данные") }

        HorizontalDivider()

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("⭐", fontSize = 42.sp)
                Text("Сам себе Толян", fontSize = 24.sp,
                    fontWeight = FontWeight.Bold)
                Text("Версия ${BuildConfig.VERSION_NAME}")
                Text(stringResource(R.string.app_tagline))

                HorizontalDivider()

                Text(
                    stringResource(R.string.brand_title),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    stringResource(R.string.brand_slogan),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SettingSwitch(
    title: String,
    enabled: Boolean,
    change: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = change)
    }
}
