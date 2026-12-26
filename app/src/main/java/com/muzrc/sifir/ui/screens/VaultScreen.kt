package com.muzrc.sifir.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.sifir.i18n.SifirStrings
import com.muzrc.sifir.model.VaultCategory
import com.muzrc.sifir.model.VaultItem
import com.muzrc.sifir.ui.components.FrostedGlassCard
import com.muzrc.sifir.ui.components.GlossyFab
import com.muzrc.sifir.ui.components.GlossyPrimaryButton
import com.muzrc.sifir.ui.components.GlossySecondaryButton
import com.muzrc.sifir.ui.components.OfflineQrCodeDialog
import com.muzrc.sifir.ui.theme.SapphireBg
import com.muzrc.sifir.ui.theme.SapphireBorder
import com.muzrc.sifir.ui.theme.SapphireCyan
import com.muzrc.sifir.ui.theme.SapphireDanger
import com.muzrc.sifir.ui.theme.SapphireDeep
import com.muzrc.sifir.ui.theme.SapphireElectric
import com.muzrc.sifir.ui.theme.SapphireSurface
import com.muzrc.sifir.ui.theme.SapphireWarning
import com.muzrc.sifir.ui.theme.TextPrimary
import com.muzrc.sifir.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val ONE_YEAR_MILLIS = 365L * 24L * 60L * 60L * 1000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    strings: SifirStrings,
    items: List<VaultItem>,
    flagSecureEnabled: Boolean,
    onCopyPassword: (String) -> Unit,
    onUpsertItem: (VaultItem) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterCategory by remember { mutableStateOf<VaultCategory?>(null) }
    var selectedItem by remember { mutableStateOf<VaultItem?>(null) }
    var qrItem by remember { mutableStateOf<VaultItem?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var editorItem by remember { mutableStateOf<VaultItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val filtered = remember(items, searchQuery, filterCategory) {
        items.filter { item ->
            val matchesCat = filterCategory == null || item.category == filterCategory
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.username.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchPlaceholder, color = TextSecondary, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SapphireCyan) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SapphireCyan,
                    unfocusedBorderColor = SapphireBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = Color(0xCC0D1629),
                    unfocusedContainerColor = Color(0xCC0D1629)
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                CategoryFilterPill(
                    text = strings.allCategories,
                    selected = filterCategory == null,
                    onClick = { filterCategory = null }
                )
                VaultCategory.entries.forEach { cat ->
                    CategoryFilterPill(
                        text = strings.categoryLabel(cat),
                        selected = filterCategory == cat,
                        onClick = { filterCategory = cat }
                    )
                }
            }

            if (filtered.isEmpty()) {
                FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SapphireCyan,
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.emptyVaultTitle,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.emptyVaultSubtitle,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        FrostedGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedItem = item }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = TextPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.username.isNotBlank()) {
                                        Text(
                                            text = item.username,
                                            color = TextSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = strings.categoryLabel(item.category),
                                        color = SapphireCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                GlossyPrimaryButton(
                                    text = strings.btnCopy,
                                    icon = Icons.Rounded.ContentCopy,
                                    onClick = { onCopyPassword(item.password) },
                                    height = 44.dp,
                                    fontSize = 14.sp,
                                    modifier = Modifier.width(102.dp)
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(74.dp)) }
                }
            }
        }

        // Butang Tambah Manual (+) gaya Glossy seragam
        GlossyFab(
            icon = Icons.Rounded.Add,
            contentDescription = strings.addManualTitle,
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 14.dp)
        )
    }

    // BottomSheet Butiran Rekod
    selectedItem?.let { item ->
        var reveal by remember(item.id) { mutableStateOf(false) }
        val isOld = (System.currentTimeMillis() - item.createdAtMillis) > ONE_YEAR_MILLIS

        ModalBottomSheet(
            onDismissRequest = { selectedItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SapphireSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = item.title,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (item.username.isNotBlank()) {
                    Text(text = item.username, color = TextSecondary, fontSize = 14.sp)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SapphireBg)
                        .border(1.dp, SapphireBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (reveal) item.password else "••••••••••••",
                        color = TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (item.notes.isNotBlank()) {
                    Text(text = item.notes, color = TextSecondary, fontSize = 13.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateFormatter.format(Date(item.createdAtMillis)),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    if (isOld) {
                        Text(
                            text = strings.oldPasswordBadge,
                            color = SapphireWarning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlossySecondaryButton(
                        text = if (reveal) strings.btnHide else strings.btnShow,
                        icon = if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        onClick = { reveal = !reveal },
                        modifier = Modifier.weight(1f)
                    )
                    GlossyPrimaryButton(
                        text = strings.btnCopy,
                        icon = Icons.Rounded.ContentCopy,
                        onClick = { onCopyPassword(item.password) },
                        modifier = Modifier.weight(1f)
                    )
                }

                GlossySecondaryButton(
                    text = strings.btnQr,
                    icon = Icons.Rounded.QrCode2,
                    onClick = {
                        qrItem = item
                        selectedItem = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlossySecondaryButton(
                        text = strings.btnEdit,
                        icon = Icons.Rounded.Edit,
                        onClick = {
                            editorItem = item
                            selectedItem = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    GlossyPrimaryButton(
                        text = strings.btnDelete,
                        icon = Icons.Rounded.Delete,
                        isDanger = true,
                        onClick = {
                            pendingDeleteId = item.id
                            selectedItem = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    qrItem?.let { item ->
        OfflineQrCodeDialog(
            title = item.title,
            secretText = item.password,
            flagSecureEnabled = flagSecureEnabled,
            strings = strings,
            onDismiss = { qrItem = null }
        )
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = SapphireSurface,
            title = { Text(strings.deleteConfirmTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteConfirmBody, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteItem(idToDelete)
                    pendingDeleteId = null
                }) {
                    Text(strings.btnDelete, color = SapphireDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(strings.btnCancel, color = TextSecondary)
                }
            }
        )
    }

    if (showAddDialog || editorItem != null) {
        VaultItemEditorDialog(
            strings = strings,
            existing = editorItem,
            onDismiss = {
                showAddDialog = false
                editorItem = null
            },
            onSave = { updated ->
                onUpsertItem(updated)
                showAddDialog = false
                editorItem = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultItemEditorDialog(
    strings: SifirStrings,
    existing: VaultItem?,
    onDismiss: () -> Unit,
    onSave: (VaultItem) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: VaultCategory.OTHER) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SapphireSurface,
        title = {
            Text(
                text = if (existing == null) strings.addManualTitle else strings.editVaultTitle,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; showError = false },
                    label = { Text(strings.whereUsedLabel, fontSize = 12.sp) },
                    isError = showError && title.isBlank(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; showError = false },
                    label = { Text(strings.passwordFieldLabel, fontSize = 12.sp) },
                    isError = showError && password.isBlank(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(strings.usernameLabel, fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                // FlowRow kemas: tiada cip kategori terpotong di tepi dialog
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VaultCategory.entries.forEach { cat ->
                        CategoryFilterPill(
                            text = strings.categoryLabel(cat),
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel, fontSize = 12.sp) },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank() || password.isBlank()) {
                    showError = true
                } else {
                    onSave(
                        VaultItem(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            username = username.trim(),
                            password = password,
                            category = category,
                            notes = notes.trim(),
                            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                }
            }) {
                Text(strings.btnSave, color = SapphireCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.btnCancel, color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CategoryFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(SapphireElectric, SapphireDeep))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF111B30), Color(0xFF090F1E)))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) Color(0x77BAE6FD) else SapphireBorder,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
