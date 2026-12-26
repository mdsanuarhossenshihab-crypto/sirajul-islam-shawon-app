package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BusinessSettingsEntity
import com.example.data.PhotoStorageHelper
import com.example.domain.AccountingUtils
import com.example.ui.LedgerUiState
import com.example.ui.components.AppProfileAvatar
import com.example.ui.components.ConfirmActionDialog
import java.io.File
import java.io.InputStream
import java.io.OutputStream

@Composable
fun SettingsAndMoreScreen(
    state: LedgerUiState,
    onOpenSearch: () -> Unit,
    onOpenReports: () -> Unit,
    onSaveSettings: (BusinessSettingsEntity) -> Unit,
    onPickProfilePhotoGallery: (Uri) -> Unit,
    onCaptureProfilePhotoCamera: (File) -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    onShowMessage: (String) -> Unit,
    onExportBackup: (() -> OutputStream?) -> Unit,
    onImportBackup: (() -> InputStream?) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val current = state.settings

    var businessName by remember { mutableStateOf(current.businessName) }
    var ownerName by remember { mutableStateOf(current.ownerName) }
    var phone by remember { mutableStateOf(current.phone) }
    var address by remember { mutableStateOf(current.address) }
    var defaultRateText by remember {
        mutableStateOf(
            if (current.defaultRatePerAcre > 0.0) AccountingUtils.formatPlainNumber(current.defaultRatePerAcre) else ""
        )
    }
    var footerNote by remember { mutableStateOf(current.billFooterNote) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var showRemovePhotoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(current.updatedAt) {
        businessName = current.businessName
        ownerName = current.ownerName
        phone = current.phone
        address = current.address
        defaultRateText = if (current.defaultRatePerAcre > 0.0) AccountingUtils.formatPlainNumber(current.defaultRatePerAcre) else ""
        footerNote = current.billFooterNote
    }

    // Zero-permission Photo Picker for Gallery
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPickProfilePhotoGallery(uri)
        }
    }

    // Camera capture writing into FileProvider cache file
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null) {
            onCaptureProfilePhotoCamera(file)
        } else {
            file?.delete()
        }
    }

    val launchCameraCapture = {
        try {
            val (file, uri) = PhotoStorageHelper.createTempCameraCapture(context)
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            onShowMessage("ক্যামেরা চালু করা যায়নি")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            onShowMessage("ক্যামেরা ব্যবহারের অনুমতি দেওয়া হয়নি")
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            onExportBackup { context.contentResolver.openOutputStream(uri) }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("আরও অপশন ও সেটিংস", style = MaterialTheme.typography.headlineMedium)
        }

        // Profile Picture / App Logo Section
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "প্রোফাইল ছবি ও অ্যাপ লোগো",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppProfileAvatar(
                            photoPath = current.profilePhotoPath,
                            contentDescription = "প্রোফাইল ছবি প্রিভিউ",
                            size = 82.dp,
                            borderWidth = 2.5.dp,
                            modifier = Modifier.testTag("settings_profile_preview"),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (current.profilePhotoPath.isNullOrBlank()) {
                                    "ডিফল্ট লোগো চালু আছে"
                                } else {
                                    "কাস্টম প্রোফাইল ছবি সংরক্ষিত"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "গ্যালারি বা ক্যামেরা থেকে Sirajul Islam Shawon প্রোমোশনাল ছবি বা যেকোনো লোগো নির্বাচন করুন। ছবি অফলাইনে ফোনেই সেভ থাকবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_gallery_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("গ্যালারি")
                        }
                        OutlinedButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    launchCameraCapture()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_camera_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ক্যামেরা")
                        }
                    }

                    if (!current.profilePhotoPath.isNullOrBlank()) {
                        TextButton(
                            onClick = { showRemovePhotoDialog = true },
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("profile_remove_button"),
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ছবি সরিয়ে ফেলুন", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Quick Tools: Search & Reports
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column {
                    MoreMenuRow(
                        icon = Icons.Outlined.Search,
                        title = "স্মার্ট সার্চ",
                        subtitle = "নাম, ফোন, আইডি, তারিখ বা বিল নং খুঁজুন",
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("more_search_row"),
                    )
                    MoreMenuRow(
                        icon = Icons.Outlined.Analytics,
                        title = "নমনীয় রিপোর্ট",
                        subtitle = "ফিল্টার ছাড়া বা ফিল্টার দিয়ে সব হিসাব দেখুন",
                        onClick = onOpenReports,
                        modifier = Modifier.testTag("more_reports_row"),
                    )
                }
            }
        }

        // Backup & Restore Section
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.OfflinePin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ব্যাকআপ ও রিস্টোর (ছবিসহ)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "কাস্টমার, শ্রমিক, মেশিনের কাজ, পেমেন্ট, খরচ, সেটিংস ও সকল ছবি একটি নিরাপদ ZIP ফাইলে ফোনে সংরক্ষণ করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val fileName = "habibullah_backup_${AccountingUtils.todayIso()}.zip"
                                createBackupLauncher.launch(fileName)
                            },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("backup_data_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ব্যাকআপ করুন")
                        }
                        OutlinedButton(
                            onClick = {
                                openBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("restore_data_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("রিস্টোর করুন")
                        }
                    }
                }
            }
        }

        // Optional Business Profile Settings
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ব্যবসার প্রোফাইল (সব ঘর ঐচ্ছিক)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "নতুন দর পরিবর্তন করলে পুরনো কোনো বিল পরিবর্তন হবে না।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("ব্যবসার নাম (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_business_name"),
                    )
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text("মালিকের নাম (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("ঠিকানা (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = defaultRateText,
                        onValueChange = { defaultRateText = it },
                        label = { Text("ডিফল্ট দর প্রতি একর (ঐচ্ছিক)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_default_rate"),
                    )
                    OutlinedTextField(
                        value = footerNote,
                        onValueChange = { footerNote = it },
                        label = { Text("বিলের নিচের বার্তা (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Button(
                        onClick = {
                            onSaveSettings(
                                current.copy(
                                    id = 1,
                                    businessName = businessName.trim(),
                                    ownerName = ownerName.trim(),
                                    phone = phone.trim(),
                                    address = address.trim(),
                                    defaultRatePerAcre = AccountingUtils.parseOptionalDouble(defaultRateText) ?: 0.0,
                                    currencySymbol = "৳",
                                    billFooterNote = footerNote.trim(),
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_settings_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সেটিংস সংরক্ষণ করুন")
                    }
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        ConfirmActionDialog(
            title = "ব্যাকআপ রিস্টোর করবেন?",
            message = "রিস্টোর করলে বর্তমান সকল রেকর্ড ও ছবি নির্বাচিত ব্যাকআপ ফাইলের তথ্য দিয়ে প্রতিস্থাপিত হবে। আপনি কি নিশ্চিত?",
            confirmText = "হ্যাঁ, রিস্টোর করুন",
            onConfirm = {
                onImportBackup { context.contentResolver.openInputStream(uri) }
                pendingRestoreUri = null
            },
            onDismiss = { pendingRestoreUri = null },
        )
    }

    if (showRemovePhotoDialog) {
        ConfirmActionDialog(
            title = "প্রোফাইল ছবি সরাবেন?",
            message = "বর্তমান প্রোফাইল ছবিটি সরিয়ে ডিফল্ট অ্যাপ লোগো চালু হবে। পরে যেকোনো সময় নতুন ছবি দিতে পারবেন।",
            confirmText = "হ্যাঁ, সরিয়ে দিন",
            onConfirm = {
                onRemoveProfilePhoto()
                showRemovePhotoDialog = false
            },
            onDismiss = { showRemovePhotoDialog = false },
        )
    }
}

@Composable
private fun MoreMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(44.dp),
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
