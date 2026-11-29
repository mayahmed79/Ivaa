package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.IvaaPdfGenerator
import com.example.data.formatInr
import com.example.localization.LocalIvaaStrings
import com.example.ui.theme.*
import java.io.File

@Composable
fun IvaaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PureWhite,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Surface(
        modifier = cardModifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * High-contrast primary button (Deep Charcoal background + Pure White label/icon, clear disabled state).
 */
@Composable
fun IvaaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DeepCharcoal,
            contentColor = PureWhite,
            disabledContainerColor = DisabledSurface,
            disabledContentColor = DisabledText
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 0.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = ChampagneGold,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * High-contrast signature Champagne Gold button (ChampagneGoldDark fill + Pure White label/icon).
 */
@Composable
fun IvaaGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ChampagneGoldDark,
            contentColor = PureWhite,
            disabledContainerColor = DisabledSurface,
            disabledContentColor = DisabledText
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = PureWhite,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * High-contrast luxury outlined button (Pure White fill, Champagne Gold border, Deep Charcoal / Gold Dark text).
 */
@Composable
fun IvaaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, if (enabled) ChampagneGold else HairlineBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PureWhite,
            contentColor = ChampagneGoldDark,
            disabledContainerColor = WarmIvory,
            disabledContentColor = DisabledText
        )
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * High-contrast destructive outline button for logout / reject actions.
 */
@Composable
fun IvaaDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, TerracottaError.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = TerracottaErrorBg,
            contentColor = TerracottaError
        )
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ivaaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ChampagneGoldDark,
    unfocusedBorderColor = HairlineBorder,
    focusedLabelColor = ChampagneGoldDark,
    unfocusedLabelColor = SecondaryGray,
    focusedTextColor = DeepCharcoal,
    unfocusedTextColor = DeepCharcoal,
    cursorColor = ChampagneGoldDark,
    focusedContainerColor = PureWhite,
    unfocusedContainerColor = PureWhite,
    focusedLeadingIconColor = ChampagneGoldDark,
    unfocusedLeadingIconColor = SecondaryGray,
    focusedTrailingIconColor = ChampagneGoldDark,
    unfocusedTrailingIconColor = SecondaryGray
)

@Composable
fun ivaaFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = PureWhite,
    labelColor = DeepCharcoal,
    iconColor = ChampagneGoldDark,
    selectedContainerColor = ChampagneGoldSoft,
    selectedLabelColor = DeepCharcoal,
    selectedLeadingIconColor = ChampagneGoldDark,
    disabledContainerColor = SoftAlabaster,
    disabledLabelColor = DisabledText
)

/**
 * Premium Logout Confirmation Dialog shared across Customer and Admin flows.
 */
@Composable
fun IvaaLogoutConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirmLogout: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text(
                    text = "Are you sure you want to log out?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepCharcoal
                )
            }
        },
        text = {
            Text(
                text = "Your account will remain safe. You can sign in again anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmLogout,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracottaError,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_logout_yes_btn")
            ) {
                Text("Yes, Log Out")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PureWhite,
                    contentColor = DeepCharcoal
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_logout_cancel_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun IvaaSectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = DeepCharcoal
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(2.dp)
                    .background(ChampagneGold, RoundedCornerShape(2.dp))
            )
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ChampagneGoldDark
                )
            }
        }
    }
}

@Composable
fun IvaaKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color = ChampagneGold,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(ChampagneGoldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                color = DeepCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = SecondaryGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IvaaStatusPill(status: String) {
    val (bg, fg) = when (status.lowercase()) {
        "completed", "approved", "paid", "confirmed", "active", "converted", "present" ->
            SageSuccessBg to SageSuccess
        "in progress", "design", "discussion", "sent", "issued", "partially paid", "remote" ->
            SlateInfoBg to SlateInfo
        "rejected", "overdue", "absent", "on hold", "inactive" ->
            TerracottaErrorBg to TerracottaError
        else -> AmberWarningBg to AmberWarning
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun IvaaProgressBar(progressPercent: Long, modifier: Modifier = Modifier) {
    val fraction = (progressPercent.coerceIn(0L, 100L)) / 100f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(SoftAlabaster)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(ChampagneGold)
        )
    }
}

@Composable
fun IvaaIncomeExpenseChart(
    totalIncome: Double,
    totalExpenses: Double,
    pendingReceivables: Double,
    modifier: Modifier = Modifier
) {
    val s = LocalIvaaStrings.current
    val maxVal = maxOf(totalIncome, totalExpenses, pendingReceivables, 1.0)
    IvaaCard(modifier = modifier) {
        Text(s.incomeVsExpense, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val barWidth = size.width / 6f
            val baseLine = size.height - 10f
            val maxH = size.height - 26f
            val bars = listOf(
                Triple(totalIncome, ChampagneGold, size.width * 0.14f),
                Triple(totalExpenses, DeepCharcoal, size.width * 0.43f),
                Triple(pendingReceivables, Color(0xFFD9C7A3), size.width * 0.72f)
            )
            // Baseline hairline
            drawLine(
                color = HairlineBorder,
                start = Offset(0f, baseLine),
                end = Offset(size.width, baseLine),
                strokeWidth = 2f
            )
            bars.forEach { (amount, color, x) ->
                val ratio = (amount / maxVal).toFloat().coerceIn(0.05f, 1f)
                val h = maxH * ratio
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, baseLine - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ChartLegendItem(s.totalIncome, formatInr(totalIncome), ChampagneGold)
            ChartLegendItem(s.totalExpenses, formatInr(totalExpenses), DeepCharcoal)
            ChartLegendItem(s.pendingPayments, formatInr(pendingReceivables), Color(0xFFD9C7A3))
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, amount: String, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(amount, style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
    }
}

@Composable
fun IvaaProjectProgressChart(
    projects: List<Pair<String, Long>>,
    modifier: Modifier = Modifier
) {
    val s = LocalIvaaStrings.current
    IvaaCard(modifier = modifier) {
        Text(s.projectProgressOverview, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
        Spacer(modifier = Modifier.height(12.dp))
        if (projects.isEmpty()) {
            Text(s.emptyStateHint, style = MaterialTheme.typography.bodyMedium)
        } else {
            projects.take(5).forEach { (name, pct) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeepCharcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("$pct%", style = MaterialTheme.typography.labelLarge, color = ChampagneGoldDark)
                }
                Spacer(modifier = Modifier.height(6.dp))
                IvaaProgressBar(pct)
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun IvaaEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    modifier: Modifier = Modifier
) {
    IvaaCard(modifier = modifier, containerColor = WarmIvory) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = ChampagneGold,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
        }
    }
}

@Composable
fun IvaaErrorBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = TerracottaErrorBg,
        border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = "Error", tint = TerracottaError)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TerracottaError,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("OK", color = TerracottaError)
            }
        }
    }
}

@Composable
fun IvaaPdfPreviewDialog(
    pdfFile: File,
    documentTitle: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalIvaaStrings.current
    val previewBitmap = remember(pdfFile) { IvaaPdfGenerator.renderFirstPageBitmap(pdfFile) }
    var saveFeedback by remember { mutableStateOf<String?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    pdfFile.inputStream().use { it.copyTo(out) }
                }
            }.onSuccess {
                saveFeedback = "PDF saved successfully."
            }.onFailure {
                saveFeedback = "Could not save PDF: ${it.localizedMessage}"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = documentTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepCharcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_pdf_preview")) {
                        Text(s.cancel, color = SecondaryGray)
                    }
                }
                if (saveFeedback != null) {
                    Text(
                        text = saveFeedback!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = SageSuccess,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(WarmIvory)
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = documentTitle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            contentScale = ContentScale.FillWidth
                        )
                    } else {
                        Text(
                            text = "PDF generated (${pdfFile.name})",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { saveLauncher.launch(pdfFile.name) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_pdf_button"),
                        border = BorderStroke(1.dp, ChampagneGold)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = s.savePdf, tint = ChampagneGoldDark)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.savePdf, color = ChampagneGoldDark)
                    }
                    Button(
                        onClick = {
                            val shareIntent = IvaaPdfGenerator.createShareIntent(context, pdfFile, documentTitle)
                            context.startActivity(Intent.createChooser(shareIntent, s.sharePdf))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_pdf_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = s.sharePdf)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.sharePdf)
                    }
                }
            }
        }
    }
}
