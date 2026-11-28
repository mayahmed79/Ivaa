package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.CompanySettings
import com.example.data.UserProfile
import com.example.localization.AppLanguage
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.IvaaCard
import com.example.ui.components.IvaaLogoSquareBadge
import com.example.ui.components.IvaaStatusPill
import com.example.ui.theme.*

@Composable
fun UserProfileAndSettingsScreen(
    profile: UserProfile,
    notifications: List<AppNotification>,
    settings: CompanySettings,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalIvaaStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IvaaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IvaaLogoSquareBadge(size = 56.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(profile.email, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        IvaaStatusPill(profile.role)
                    }
                }
            }
        }
        item {
            IvaaCard {
                Text(s.languageLabel, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = currentLanguage == lang,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.displayLabel) },
                            modifier = Modifier.testTag("profile_lang_${lang.code}")
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = HairlineBorder)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.notificationsLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = profile.notificationsEnabled, onCheckedChange = onToggleNotifications)
                }
            }
        }
        item {
            IvaaCard {
                Text(s.contactSupport, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(settings.companyName, style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                Text(settings.address, style = MaterialTheme.typography.bodySmall)
                Text("${settings.phone} • ${settings.email}", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (notifications.isNotEmpty()) {
            item { Text(s.navNotifications, style = MaterialTheme.typography.titleMedium) }
            items(notifications.take(5), key = { it.id }) { n ->
                IvaaCard(
                    containerColor = if (n.read) PureWhite else ChampagneGoldSoft,
                    onClick = { if (!n.read) onMarkNotificationRead(n.id) }
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                    }
                    Text(n.message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_sign_out_btn"),
                border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.4f))
            ) { Text("Switch Portal", color = TerracottaError) }
        }
    }
}
