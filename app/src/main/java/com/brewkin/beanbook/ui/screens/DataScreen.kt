package com.brewkin.beanbook.ui.screens

import com.brewkin.beanbook.ui.components.AppSymbol
import com.brewkin.beanbook.ui.components.Symbol

import com.brewkin.beanbook.ui.components.GlassTextButton
import com.brewkin.beanbook.ui.components.GlassDialog

import com.brewkin.beanbook.ui.components.GlassAlert
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.brewkin.beanbook.data.AppState
import com.brewkin.beanbook.data.BackupManager
import com.brewkin.beanbook.data.DatabaseImportMode
import com.brewkin.beanbook.data.TransferOutcome
import com.brewkin.beanbook.ui.components.CheckIcon
import com.brewkin.beanbook.ui.components.Overline
import com.brewkin.beanbook.ui.components.PrimaryButton
import com.brewkin.beanbook.ui.components.lens
import com.brewkin.beanbook.ui.components.SurfaceCard
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.DMMono

private const val MIME_JSON = "application/json"
private val importMimeTypes = arrayOf("application/json", "text/plain", "application/octet-stream")

/**
 * 「数据与备份」设置区（1.3 从原数据页迁入设置页）。
 * 整块 UI 由调用方嵌在设置页的列表里；单杯配方分享仍在配方详情。
 */
@Composable
fun DataTransferSection(
    state: AppState,
    onExportDatabase: (Uri, (Result<Unit>) -> Unit) -> Unit,
    onImportDatabase: (Uri, DatabaseImportMode, (Result<TransferOutcome>) -> Unit) -> Unit,
    onImportRecipe: (Uri, (Result<TransferOutcome>) -> Unit) -> Unit,
    showExplanations: Boolean = false
) {
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var showReplaceConfirm by remember { mutableStateOf(false) }
    var pendingBackupMode by remember { mutableStateOf(DatabaseImportMode.MERGE) }

    fun finish(result: Result<*>, successText: (Any?) -> String = { "操作完成" }) {
        busy = false
        result.onSuccess {
            statusIsError = false
            status = when (it) {
                is TransferOutcome -> it.message
                else -> successText(it)
            }
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }.onFailure {
            statusIsError = true
            status = it.message ?: "操作失败，请检查文件后重试。"
            Toast.makeText(context, status, Toast.LENGTH_LONG).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MIME_JSON)
    ) { uri ->
        if (uri != null) {
            busy = true
            onExportDatabase(uri) { result -> finish(result) { "数据库已导出" } }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            busy = true
            onImportDatabase(uri, pendingBackupMode) { result -> finish(result) }
        }
    }
    val importRecipeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            busy = true
            onImportRecipe(uri) { result -> finish(result) }
        }
    }

    Column {
        SurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppSymbol(Symbol.Drive, Modifier.size(20.dp))
                    Text("数据备份与迁移", style = MaterialTheme.typography.headlineSmall, color = BrewColors.Ink)
                }
                Row(Modifier.padding(vertical = 16.dp)) {
                    DataStat("${state.beans.size}", "支豆子", Modifier.weight(1f))
                    DataDivider()
                    DataStat("${state.recipes.size}", "条制作记录", Modifier.weight(1f))
                    DataDivider()
                    DataStat("${state.customIngredients.size}", "个自定义材料", Modifier.weight(1f))
                }
                PrimaryButton(
                    text = if (busy) "处理中…" else "导出数据库",
                    icon = { AppSymbol(Symbol.Share, Modifier.size(16.dp), BrewColors.PaperSoft) },
                    onClick = { exportLauncher.launch(BackupManager.backupFileName()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                )
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransferAction("合并导入", Modifier.weight(1f), !busy) {
                        pendingBackupMode = DatabaseImportMode.MERGE
                        importBackupLauncher.launch(importMimeTypes)
                    }
                    TransferAction("覆盖恢复", Modifier.weight(1f), !busy) {
                        pendingBackupMode = DatabaseImportMode.REPLACE
                        showReplaceConfirm = true
                    }
                    TransferAction("导入配方", Modifier.weight(1f), !busy) {
                        importRecipeLauncher.launch(importMimeTypes)
                    }
                }
                if (showExplanations) {
                    Spacer(Modifier.height(12.dp))
                    Text("合并导入会保留已有记录，覆盖恢复会替换本机全部记录。备份含豆子、菜单、制作记录、材料和照片，请只分享给信任的人。",
                        style = MaterialTheme.typography.bodySmall, color = BrewColors.Muted)
                    Spacer(Modifier.height(8.dp))
                    Text("在配方详情里点「更多」即可离线发送 .brewkinrecipe.json 文件。对方点「导入配方」即可读取这杯的豆子、层次、笔记和照片。",
                        style = MaterialTheme.typography.bodySmall, color = BrewColors.Muted)
                }
            }
        }
        if (status != null) {
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (statusIsError) BrewColors.Rose else BrewColors.LimeSoft,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    status ?: "",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (statusIsError) BrewColors.RoseDeep else BrewColors.Forest
                )
            }
        }
    }

    if (busy) {
        GlassDialog(onDismissRequest = {}) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = BrewColors.LimeDeep
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("正在处理文件…", style = MaterialTheme.typography.bodyMedium, color = BrewColors.Ink)
                }
            }
        }
    }

    if (showReplaceConfirm) {
        GlassAlert(
            onDismissRequest = { showReplaceConfirm = false },
            title = { Text("覆盖当前数据？", color = BrewColors.Ink) },
            text = {
                Text(
                    "导入文件里的豆子、菜单、制作记录、材料和照片会替换这台设备现有的全部数据。这个操作不能撤销。",
                    color = BrewColors.Muted
                )
            },
            confirmButton = {
                GlassTextButton(onClick = {
                    showReplaceConfirm = false
                    importBackupLauncher.launch(importMimeTypes)
                }) { Text("继续覆盖", color = BrewColors.Brown) }
            },
            dismissButton = {
                GlassTextButton(onClick = { showReplaceConfirm = false }) { Text("取消", color = BrewColors.Muted) }
            }
        )
    }
}

@Composable
private fun TransferAction(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp).lens(CircleShape, raised = true, control = true),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelLarge, color = BrewColors.Ink)
        }
    }
}

@Composable
private fun DataStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DMMono, fontWeight = FontWeight.Medium),
            color = BrewColors.Ink
        )
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = BrewColors.Muted)
    }
}

@Composable
private fun DataDivider() {
    Box(Modifier.width(1.dp).height(28.dp).background(BrewColors.LineSoft))
}
