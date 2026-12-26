package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AccountingUtils
import com.example.ui.LedgerUiState
import com.example.ui.theme.DueAmber
import com.example.ui.theme.DueAmberBg
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedBg
import com.example.ui.theme.HarvestGoldBright
import com.example.ui.theme.PaddyGreenDark
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun DashboardScreen(
    state: LedgerUiState,
    onAddWork: () -> Unit,
    onAddCustomer: () -> Unit,
    onOpenLabor: () -> Unit,
    onAddTransaction: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenDrafts: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val d = state.dashboard
    val sym = state.settings.currencySymbol.ifBlank { "৳" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Banner
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_hero_paddy)
            } else null

            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.8f),
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_paddy,
                        contentDescription = "হাবিবুল্লাহ ধান মাড়াই মেশিন ব্যানার",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        PaddyGreenDark.copy(alpha = 0.94f),
                                        PaddyGreenDark.copy(alpha = 0.72f),
                                        PaddyGreenDark.copy(alpha = 0.18f),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.OfflinePin,
                                        contentDescription = "অফলাইন মোড সক্রিয়",
                                        tint = HarvestGoldBright,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "অফলাইন সুরক্ষিত",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenSearch)
                                    .testTag("dashboard_search_button"),
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = "স্মার্ট সার্চ",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            com.example.ui.components.AppProfileAvatar(
                                photoPath = state.settings.profilePhotoPath,
                                contentDescription = "অ্যাপ প্রোফাইল ছবি",
                                size = 56.dp,
                                borderColor = HarvestGoldBright,
                                borderWidth = 2.dp,
                                modifier = Modifier
                                    .clickable(onClick = onOpenBackup)
                                    .testTag("dashboard_profile_avatar"),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.settings.businessName.ifBlank { "হাবিবুল্লাহ ধান মাড়াই মেশিন" },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "আজ: ${AccountingUtils.formatDateBangla(AccountingUtils.todayIso())}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Draft Reminder Banner
        item {
            AnimatedVisibility(visible = d.totalDrafts > 0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DueAmberBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenDrafts)
                        .testTag("draft_banner_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Drafts,
                            contentDescription = "খসড়া রেকর্ড",
                            tint = DueAmber,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${AccountingUtils.toBanglaDigits(d.totalDrafts.toString())} টি খসড়া অসম্পূর্ণ আছে",
                                style = MaterialTheme.typography.titleSmall,
                                color = DueAmber,
                            )
                            Text(
                                text = "পরে যেকোনো সময় সম্পূর্ণ করতে ট্যাপ করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = DueAmber.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }

        // Section: Today's Financial Summary
        item {
            Text(
                text = "আজকের হিসাব",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiCard(
                    title = "আজকের আয়",
                    value = AccountingUtils.formatAmount(d.todayIncome, sym),
                    icon = Icons.Outlined.TrendingUp,
                    iconBg = ProfitGreenBg,
                    iconTint = ProfitGreen,
                    valueColor = ProfitGreen,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "আজকের খরচ",
                    value = AccountingUtils.formatAmount(d.todayExpense, sym),
                    icon = Icons.Outlined.TrendingDown,
                    iconBg = ExpenseRedBg,
                    iconTint = ExpenseRed,
                    valueColor = ExpenseRed,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiCard(
                    title = "আজকের লাভ",
                    value = AccountingUtils.formatAmount(d.todayProfit, sym),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    iconBg = if (d.todayProfit >= 0) ProfitGreenBg else ExpenseRedBg,
                    iconTint = if (d.todayProfit >= 0) ProfitGreen else ExpenseRed,
                    valueColor = if (d.todayProfit >= 0) ProfitGreen else ExpenseRed,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "কাস্টমার বকেয়া",
                    value = AccountingUtils.formatAmount(d.totalCustomerDue, sym),
                    icon = Icons.Outlined.WarningAmber,
                    iconBg = DueAmberBg,
                    iconTint = DueAmber,
                    valueColor = DueAmber,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Section: Machine Work Overview
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Agriculture,
                                contentDescription = "মেশিনের কাজ",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "মেশিনের কাজের সারসংক্ষেপ",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatMiniColumn(
                            label = "মোট কাজ",
                            value = "${AccountingUtils.toBanglaDigits(d.totalMachineWorks.toString())} টি",
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniColumn(
                            label = "মোট জমি",
                            value = "${AccountingUtils.formatNumber(d.totalLandAcres)} একর",
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniColumn(
                            label = "কাস্টমার",
                            value = "${AccountingUtils.toBanglaDigits(d.customerCount.toString())} জন",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Section: Labor Wages Overview
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = "শ্রমিকের মজুরি",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "শ্রমিকের মজুরি হিসাব",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatMiniColumn(
                            label = "মোট মজুরি",
                            value = AccountingUtils.formatAmount(d.totalLaborWages, sym),
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniColumn(
                            label = "পরিশোধিত",
                            value = AccountingUtils.formatAmount(d.totalLaborPaid, sym),
                            valueColor = ProfitGreen,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniColumn(
                            label = "বাকি মজুরি",
                            value = AccountingUtils.formatAmount(d.totalLaborRemaining, sym),
                            valueColor = if (d.totalLaborRemaining > 0) DueAmber else ProfitGreen,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Quick Actions Grid
        item {
            Text(
                text = "দ্রুত কাজ করুন",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionButton(
                        title = "নতুন কাজ",
                        icon = Icons.Outlined.AddCircleOutline,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        onClick = onAddWork,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_work_button"),
                    )
                    QuickActionButton(
                        title = "নতুন কাস্টমার",
                        icon = Icons.Outlined.PersonAdd,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onAddCustomer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_customer_button"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionButton(
                        title = "শ্রমিক হিসাব",
                        icon = Icons.Outlined.Groups,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = onOpenLabor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_labor_button"),
                    )
                    QuickActionButton(
                        title = "আয় / খরচ",
                        icon = Icons.Outlined.Payments,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = onAddTransaction,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_tx_button"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionButton(
                        title = "রিপোর্ট",
                        icon = Icons.Outlined.Analytics,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = onOpenReports,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionButton(
                        title = "ব্যাকআপ",
                        icon = Icons.Outlined.Backup,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onOpenBackup,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatMiniColumn(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickActionButton(
    title: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = containerColor,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
