package com.koi.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.koi.ui.model.NavigationTab
import com.koi.ui.theme.KoiMotion
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens

private val PrimaryBottomNavTabs = listOf(
    NavigationTab.HOME,
    NavigationTab.SEARCH,
    NavigationTab.YOUR_LIBRARY,
    NavigationTab.SETTINGS
)

/**
 * Stitch Screen 03..06 & 15 Navigation Bar:
 * 4 destinations (Home, Search, Library, Settings) with custom 2dp-stroke iconography
 * and SwimmingKoiGlyph active indicator. Minimum 48dp touch targets & >= 12sp labels.
 */
@Composable
fun KoiBottomNavBar(
    currentTab: NavigationTab,
    onTabSelected: (NavigationTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.outline.copy(alpha = 0.75f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrimaryBottomNavTabs.forEach { tab ->
                val isSelected = tab == currentTab ||
                    (tab == NavigationTab.SETTINGS && currentTab == NavigationTab.PROFILE)
                val tint by animateColorAsState(
                    targetValue = if (isSelected) colors.primary else colors.onSurfaceVariant,
                    animationSpec = tween(durationMillis = KoiMotion.RIPPLE_TOUCH_MS),
                    label = "navTint_${tab.name}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .semantics {
                            selected = isSelected
                            contentDescription = tab.label
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onTabSelected(tab) }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    KoiNavIcon(
                        tab = tab,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tab.label,
                        style = KoiTypeTokens.LabelMd,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    if (isSelected) {
                        SwimmingKoiGlyph(
                            color = colors.primary,
                            modifier = Modifier.size(width = 16.dp, height = 8.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
