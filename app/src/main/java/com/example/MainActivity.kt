package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.LaborPaymentEntity
import com.example.ui.MachineWorkSummary
import com.example.ui.MainViewModel
import com.example.ui.components.AppProfileAvatar
import com.example.ui.screens.CustomerBillSheet
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LaborReceiptSheet
import com.example.ui.screens.LaborScreen
import com.example.ui.screens.MachineWorkScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsAndMoreScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.HabibullahTheme
import com.example.ui.theme.HarvestGoldBright
import com.example.ui.theme.PaddyGreen
import kotlinx.coroutines.delay

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    HOME("হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    WORK("কাজ ও বিল", Icons.Filled.Agriculture, Icons.Outlined.Agriculture, "nav_work"),
    PEOPLE("কাস্টমার/শ্রমিক", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_people"),
    ACCOUNTS("আয়-খরচ", Icons.Filled.Payments, Icons.Outlined.Payments, "nav_accounts"),
    MORE("আরও", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_more"),
}

private enum class SubOverlay { NONE, SEARCH, REPORTS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repository = AppRepository(applicationContext, db)

        setContent {
            HabibullahTheme {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(applicationContext, repository)
                )
                HabibullahAppRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun HabibullahAppRoot(vm: MainViewModel) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf(SubOverlay.NONE) }
    var peopleSubTab by remember { mutableIntStateOf(0) } // 0=Customers, 1=Labor

    // One-shot quick action triggers from Dashboard
    var triggerAddWork by remember { mutableStateOf(false) }
    var triggerFilterDrafts by remember { mutableStateOf(false) }
    var triggerAddCustomer by remember { mutableStateOf(false) }
    var triggerAddTx by remember { mutableStateOf(false) }

    // Global bill/receipt preview sheets (reachable from Search, Reports, Customers)
    var globalBillPreview by remember { mutableStateOf<MachineWorkSummary?>(null) }
    var globalReceiptPreview by remember { mutableStateOf<LaborPaymentEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        delay(950)
        showSplash = false
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(350)) },
        label = "splash_transition",
    ) { splash ->
        if (splash) {
            BrandedSplashScreen(profilePhotoPath = state.settings.profilePhotoPath)
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (overlay == SubOverlay.NONE) {
                        AppBrandHeader(
                            businessName = state.settings.businessName.ifBlank { "হাবিবুল্লাহ ধান মাড়াই মেশিন" },
                            profilePhotoPath = state.settings.profilePhotoPath,
                            onProfileClick = { currentTab = MainTab.MORE },
                            onSearchClick = { overlay = SubOverlay.SEARCH },
                        )
                    }
                },
                bottomBar = {
                    if (overlay == SubOverlay.NONE) {
                        NavigationBar {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.tag),
                                )
                            }
                        }
                    }
                },
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = paddingValues.calculateTopPadding()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        val innerBottomPad = PaddingValues(bottom = paddingValues.calculateBottomPadding())

                        when (overlay) {
                            SubOverlay.SEARCH -> SmartSearchScreen(
                                state = state,
                                onBack = { overlay = SubOverlay.NONE },
                                onOpenBill = { globalBillPreview = it },
                                onOpenLaborReceipt = { globalReceiptPreview = it },
                                contentPadding = innerBottomPad,
                            )
                            SubOverlay.REPORTS -> ReportsScreen(
                                state = state,
                                onBack = { overlay = SubOverlay.NONE },
                                onOpenBill = { globalBillPreview = it },
                                contentPadding = innerBottomPad,
                            )
                            SubOverlay.NONE -> when (currentTab) {
                                MainTab.HOME -> DashboardScreen(
                                    state = state,
                                    onAddWork = {
                                        triggerAddWork = true
                                        currentTab = MainTab.WORK
                                    },
                                    onAddCustomer = {
                                        peopleSubTab = 0
                                        triggerAddCustomer = true
                                        currentTab = MainTab.PEOPLE
                                    },
                                    onOpenLabor = {
                                        peopleSubTab = 1
                                        currentTab = MainTab.PEOPLE
                                    },
                                    onAddTransaction = {
                                        triggerAddTx = true
                                        currentTab = MainTab.ACCOUNTS
                                    },
                                    onOpenSearch = { overlay = SubOverlay.SEARCH },
                                    onOpenReports = { overlay = SubOverlay.REPORTS },
                                    onOpenBackup = { currentTab = MainTab.MORE },
                                    onOpenDrafts = {
                                        triggerFilterDrafts = true
                                        currentTab = MainTab.WORK
                                    },
                                    contentPadding = innerBottomPad,
                                )

                                MainTab.WORK -> MachineWorkScreen(
                                    state = state,
                                    openEditorTrigger = triggerAddWork,
                                    onConsumeEditorTrigger = { triggerAddWork = false },
                                    initialFilterDrafts = triggerFilterDrafts,
                                    onConsumeDraftFilter = { triggerFilterDrafts = false },
                                    onSaveWork = { vm.saveMachineWork(it) },
                                    onDeleteWork = { vm.deleteMachineWork(it) },
                                    onRecordPayment = { workId, amount, date, notes, token, cb ->
                                        vm.recordCustomerPayment(workId, amount, date, notes, token, cb)
                                    },
                                    onDeletePayment = { vm.deleteCustomerPayment(it) },
                                    onPrintBill = { vm.createCustomerBillPdf(context, it, printDirectly = true) },
                                    onShareBillPdf = { vm.createCustomerBillPdf(context, it, printDirectly = false) },
                                    contentPadding = innerBottomPad,
                                )

                                MainTab.PEOPLE -> Column(modifier = Modifier.fillMaxSize()) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                        Text(
                                            text = if (peopleSubTab == 0) "কাস্টমার খাতা" else "শ্রমিক ও মজুরি",
                                            style = MaterialTheme.typography.headlineMedium,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                            SegmentedButton(
                                                selected = peopleSubTab == 0,
                                                onClick = { peopleSubTab = 0 },
                                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                                modifier = Modifier.testTag("tab_customers"),
                                            ) { Text("কাস্টমার") }
                                            SegmentedButton(
                                                selected = peopleSubTab == 1,
                                                onClick = { peopleSubTab = 1 },
                                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                                modifier = Modifier.testTag("tab_laborers"),
                                            ) { Text("শ্রমিক") }
                                        }
                                    }
                                    if (peopleSubTab == 0) {
                                        CustomersScreen(
                                            state = state,
                                            openEditorTrigger = triggerAddCustomer,
                                            onConsumeEditorTrigger = { triggerAddCustomer = false },
                                            onImportPhoto = { uri -> vm.importPhoto(uri) },
                                            onSaveCustomer = { vm.saveCustomer(it) },
                                            onDeleteCustomer = { vm.deleteCustomer(it) },
                                            onOpenBill = { globalBillPreview = it },
                                            contentPadding = innerBottomPad,
                                        )
                                    } else {
                                        LaborScreen(
                                            state = state,
                                            onImportPhoto = { uri -> vm.importPhoto(uri) },
                                            onSaveLaborer = { vm.saveLaborer(it) },
                                            onDeleteLaborer = { vm.deleteLaborer(it) },
                                            onSaveLaborWork = { vm.saveLaborWork(it) },
                                            onDeleteLaborWork = { vm.deleteLaborWork(it) },
                                            onRecordLaborPayment = { lId, amt, date, notes, token, cb ->
                                                vm.recordLaborPayment(lId, amt, date, notes, token, cb)
                                            },
                                            onDeleteLaborPayment = { vm.deleteLaborPayment(it) },
                                            onPrintReceipt = { vm.createLaborReceiptPdf(context, it, printDirectly = true) },
                                            onShareReceiptPdf = { vm.createLaborReceiptPdf(context, it, printDirectly = false) },
                                            contentPadding = innerBottomPad,
                                        )
                                    }
                                }

                                MainTab.ACCOUNTS -> TransactionsScreen(
                                    state = state,
                                    openEditorTrigger = triggerAddTx,
                                    onConsumeEditorTrigger = { triggerAddTx = false },
                                    onSaveTransaction = { tx, done -> vm.saveTransaction(tx, done) },
                                    onDeleteTransaction = { vm.deleteTransaction(it) },
                                    contentPadding = innerBottomPad,
                                )

                                MainTab.MORE -> SettingsAndMoreScreen(
                                    state = state,
                                    onOpenSearch = { overlay = SubOverlay.SEARCH },
                                    onOpenReports = { overlay = SubOverlay.REPORTS },
                                    onSaveSettings = { vm.saveSettings(it) },
                                    onPickProfilePhotoGallery = { uri -> vm.updateProfilePhotoFromGallery(uri) },
                                    onCaptureProfilePhotoCamera = { file -> vm.updateProfilePhotoFromCamera(file) },
                                    onRemoveProfilePhoto = { vm.removeProfilePhoto() },
                                    onShowMessage = { msg -> vm.showMessage(msg) },
                                    onExportBackup = { provider -> vm.exportBackup(provider) },
                                    onImportBackup = { provider -> vm.importBackup(provider) },
                                    contentPadding = innerBottomPad,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isBusy,
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }

    globalBillPreview?.let { current ->
        val fresh = state.machineWorks.find { it.work.id == current.work.id } ?: current
        CustomerBillSheet(
            summary = fresh,
            settings = state.settings,
            onDismiss = { globalBillPreview = null },
            onPrint = { vm.createCustomerBillPdf(context, fresh, printDirectly = true) },
            onSharePdf = { vm.createCustomerBillPdf(context, fresh, printDirectly = false) },
            onDeletePayment = { vm.deleteCustomerPayment(it) },
        )
    }

    globalReceiptPreview?.let { p ->
        LaborReceiptSheet(
            payment = p,
            settings = state.settings,
            onDismiss = { globalReceiptPreview = null },
            onPrint = { vm.createLaborReceiptPdf(context, p, printDirectly = true) },
            onSharePdf = { vm.createLaborReceiptPdf(context, p, printDirectly = false) },
        )
    }
}

@Composable
private fun AppBrandHeader(
    businessName: String,
    profilePhotoPath: String?,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
) {
    Surface(
        color = PaddyGreen,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppProfileAvatar(
                photoPath = profilePhotoPath,
                contentDescription = "অ্যাপ প্রোফাইল ছবি",
                size = 42.dp,
                borderColor = HarvestGoldBright,
                borderWidth = 1.8.dp,
                modifier = Modifier
                    .clickable(onClick = onProfileClick)
                    .testTag("header_profile_avatar"),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = businessName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "অফলাইন হিসাব খাতা",
                    style = MaterialTheme.typography.labelSmall,
                    color = HarvestGoldBright,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier.testTag("header_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "স্মার্ট সার্চ",
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun BrandedSplashScreen(profilePhotoPath: String?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaddyGreen),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppProfileAvatar(
                photoPath = profilePhotoPath,
                contentDescription = "হাবিবুল্লাহ ধান মাড়াই লোগো",
                size = 124.dp,
                borderColor = HarvestGoldBright,
                borderWidth = 3.dp,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "হাবিবুল্লাহ ধান মাড়াই মেশিন",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "সহজ • নিরাপদ • সম্পূর্ণ অফলাইন",
                style = MaterialTheme.typography.bodyMedium,
                color = HarvestGoldBright,
            )
        }
    }
}
