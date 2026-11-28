package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.AppTab
import com.example.ui.theme.MasroufiTheme

@Composable
fun MasroufiBottomBar(
  currentTab: AppTab,
  reminderBadgeCount: Int,
  onSelectTab: (AppTab) -> Unit,
  onQuickAddClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .shadow(
          elevation = 10.dp,
          ambientColor = colors.shadowColor.copy(alpha = 0.08f),
          spotColor = colors.shadowColor.copy(alpha = 0.08f),
        ),
    color = colors.surface,
  ) {
    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
      HorizontalDivider(color = colors.border, thickness = 1.dp)
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BottomTabItem(
          tab = AppTab.DASHBOARD,
          selected = currentTab == AppTab.DASHBOARD,
          activeIcon = Icons.Rounded.Home,
          inactiveIcon = Icons.Outlined.Home,
          badgeCount = 0,
          onClick = { onSelectTab(AppTab.DASHBOARD) },
          modifier = Modifier.weight(1f).testTag("nav_tab_dashboard"),
        )
        BottomTabItem(
          tab = AppTab.CHARGES,
          selected = currentTab == AppTab.CHARGES,
          activeIcon = Icons.Rounded.ReceiptLong,
          inactiveIcon = Icons.Outlined.ReceiptLong,
          badgeCount = reminderBadgeCount,
          onClick = { onSelectTab(AppTab.CHARGES) },
          modifier = Modifier.weight(1f).testTag("nav_tab_charges"),
        )

        // Central Royal Blue Quick Add Button
        Box(
          modifier = Modifier.padding(horizontal = 4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(52.dp)
                .shadow(
                  elevation = 8.dp,
                  shape = CircleShape,
                  ambientColor = colors.primary.copy(alpha = 0.35f),
                  spotColor = colors.primary.copy(alpha = 0.35f),
                )
                .clip(CircleShape)
                .background(colors.primary)
                .border(2.dp, colors.surface, CircleShape)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(bounded = true, color = Color.White),
                  onClick = onQuickAddClick,
                )
                .minimumInteractiveComponentSize()
                .testTag("bottom_bar_quick_add")
                .semantics { contentDescription = "Ajouter un achat" },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "Ajouter un achat",
              tint = Color.White,
              modifier = Modifier.size(28.dp),
            )
          }
        }

        BottomTabItem(
          tab = AppTab.ANALYTICS,
          selected = currentTab == AppTab.ANALYTICS,
          activeIcon = Icons.Rounded.Analytics,
          inactiveIcon = Icons.Outlined.Analytics,
          badgeCount = 0,
          onClick = { onSelectTab(AppTab.ANALYTICS) },
          modifier = Modifier.weight(1f).testTag("nav_tab_analytics"),
        )
        BottomTabItem(
          tab = AppTab.CONFIG,
          selected = currentTab == AppTab.CONFIG,
          activeIcon = Icons.Rounded.Tune,
          inactiveIcon = Icons.Outlined.Tune,
          badgeCount = 0,
          onClick = { onSelectTab(AppTab.CONFIG) },
          modifier = Modifier.weight(1f).testTag("nav_tab_config"),
        )
      }
    }
  }
}

@Composable
private fun BottomTabItem(
  tab: AppTab,
  selected: Boolean,
  activeIcon: ImageVector,
  inactiveIcon: ImageVector,
  badgeCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  val contentColor = if (selected) colors.primary else colors.inkSecondary
  val indicatorBg = if (selected) colors.softBlueBg else Color.Transparent

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          onClick = onClick,
        )
        .minimumInteractiveComponentSize()
        .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.clip(RoundedCornerShape(12.dp))
          .background(indicatorBg)
          .padding(horizontal = 12.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (selected) activeIcon else inactiveIcon,
        contentDescription = tab.label,
        tint = contentColor,
        modifier = Modifier.size(22.dp),
      )
      if (badgeCount > 0) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .offset(x = 5.dp, y = (-2).dp)
              .size(9.dp)
              .clip(CircleShape)
              .background(colors.danger)
              .border(1.5.dp, colors.surface, CircleShape)
        )
      }
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = tab.label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
