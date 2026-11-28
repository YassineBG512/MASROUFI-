package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CategorieDepense
import com.example.data.model.Depense
import com.example.ui.AppTab
import com.example.ui.MasroufiUiState
import com.example.ui.components.icon
import com.example.ui.theme.MasroufiTheme
import com.example.ui.theme.tabularNums
import com.example.util.DateUtils
import com.example.util.ExpenseFilterHelper
import com.example.util.FormatUtils
import kotlin.math.roundToInt

private enum class HistoryScope(val label: String) {
  MOIS("Ce mois"),
  AUJOURDHUI("Auj."),
  TOUT("Tout"),
}

@Composable
fun DashboardScreen(
  uiState: MasroufiUiState,
  isGuestMode: Boolean,
  isOnline: Boolean,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  onToggleBalanceHidden: () -> Unit,
  onOpenAddExpense: () -> Unit,
  onOpenReceiptScanner: () -> Unit,
  onDeleteDepense: (Depense) -> Unit,
  onNavigateToTab: (AppTab) -> Unit,
  onLoadDemo: () -> Unit,
  onRetrySync: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  var historyScope by remember { mutableStateOf(HistoryScope.MOIS) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategoryFilter by remember { mutableStateOf<CategorieDepense?>(null) }

  val scopedExpenses =
    when (historyScope) {
      HistoryScope.MOIS -> uiState.depensesMois
      HistoryScope.AUJOURDHUI -> uiState.depensesAujourdhui
      HistoryScope.TOUT -> uiState.depensesAll
    }

  val displayedExpenses =
    remember(scopedExpenses, searchQuery, selectedCategoryFilter) {
      ExpenseFilterHelper.filterExpenses(
        expenses = scopedExpenses,
        query = searchQuery,
        selectedCategory = selectedCategoryFilter,
      )
    }

  val hasActiveFilters = searchQuery.isNotBlank() || selectedCategoryFilter != null

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. Header
      item {
        DashboardHeader(
          moisAnnee = uiState.budget.moisAnnee,
          reminderCount = uiState.activeReminderCount,
          isGuestMode = isGuestMode,
          isOnline = isOnline,
          isDarkTheme = isDarkTheme,
          onToggleTheme = onToggleTheme,
          onReminderClick = { onNavigateToTab(AppTab.CHARGES) },
        )
      }

      if (uiState.errorMessage != null) {
        item {
          SyncErrorBanner(
            message = uiState.errorMessage,
            onRetry = onRetrySync,
          )
        }
      }

      // 2. Hero Wallet Card (Royal Blue Gradient + Mint Savings Pill)
      item {
        HeroWalletCard(
          uiState = uiState,
          onToggleBalanceHidden = onToggleBalanceHidden,
        )
      }

      // 3. Real-time Daily Cap Exceeded Alert Banner
      item {
        AnimatedVisibility(
          visible = uiState.isPlafondDepasse,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          DailyCapAlertBanner(
            depenseAujourdhui = uiState.depenseAujourdhui,
            plafondQuotidien = uiState.budget.plafondQuotidien,
          )
        }
      }

      // 3b. Real-time 80% Monthly Budget Alert Banner
      item {
        AnimatedVisibility(
          visible = uiState.isMonthlyBudgetWarning80,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          MonthlyBudgetAlertBanner(
            totalCommitted = uiState.totalMonthlyCommitted,
            monthlyBudget = uiState.budget.montantMensuel,
            ratio = uiState.monthlyBudgetRatio,
          )
        }
      }

      // 4. Daily Cap Progress Gauge Card
      item {
        DailyCapGaugeCard(
          depenseAujourdhui = uiState.depenseAujourdhui,
          plafondQuotidien = uiState.budget.plafondQuotidien,
          plafondRatio = uiState.plafondRatio,
          isProche = uiState.isPlafondProche,
          isDepasse = uiState.isPlafondDepasse,
        )
      }

      // 5. Quick Action Row (+ Ajouter, Charges, Analytics, Config)
      item {
        QuickActionsRow(
          reminderCount = uiState.activeReminderCount,
          onAddExpense = onOpenAddExpense,
          onOpenCharges = { onNavigateToTab(AppTab.CHARGES) },
          onOpenAnalytics = { onNavigateToTab(AppTab.ANALYTICS) },
          onOpenConfig = { onNavigateToTab(AppTab.CONFIG) },
        )
      }

      // 5b. 1-Tap Camera OCR Receipt Scanner Banner
      item {
        ScanReceiptBanner(onClick = onOpenReceiptScanner)
      }

      // 6. Blank Mode Prompt if reset to zero
      if (uiState.isBlankMode) {
        item {
          BlankModePromoCard(
            onLoadDemo = onLoadDemo,
            onOpenConfig = { onNavigateToTab(AppTab.CONFIG) },
          )
        }
      }

      // 7. Recent Expenses Header + Search Bar + Scope & Category Filters
      item {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Historique récent",
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
              )
              Text(
                text =
                  when {
                    scopedExpenses.isEmpty() -> "Aucune dépense enregistrée"
                    hasActiveFilters ->
                      "${displayedExpenses.size} résultat(s) sur ${scopedExpenses.size}"
                    else -> "${displayedExpenses.size} opération(s)"
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
              )
            }

            if (hasActiveFilters) {
              TextButton(
                onClick = {
                  searchQuery = ""
                  selectedCategoryFilter = null
                },
                modifier = Modifier.testTag("clear_all_history_filters_button"),
              ) {
                Text(
                  text = "Réinitialiser",
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.primaryDeepText,
                )
              }
            }
          }

          Row(
            modifier =
              Modifier.clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            HistoryScope.entries.forEach { scope ->
              FilterChipPill(
                label = scope.label,
                selected = historyScope == scope,
                onClick = { historyScope = scope },
                testTag = "history_scope_${scope.name.lowercase()}",
              )
            }
          }

          ExpenseSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onClear = { searchQuery = "" },
          )

          HistoryCategoryFilterRow(
            selectedCategory = selectedCategoryFilter,
            onSelectCategory = { selectedCategoryFilter = it },
          )
        }
      }

      // 8. Expenses List or Empty State
      if (displayedExpenses.isEmpty()) {
        item {
          if (hasActiveFilters) {
            EmptyFilteredExpensesCard(
              query = searchQuery,
              selectedCategory = selectedCategoryFilter,
              historyScope = historyScope,
              onResetFilters = {
                searchQuery = ""
                selectedCategoryFilter = null
              },
              onSwitchToAllScope =
                if (historyScope != HistoryScope.TOUT && uiState.depensesAll.isNotEmpty()) {
                  { historyScope = HistoryScope.TOUT }
                } else {
                  null
                },
            )
          } else {
            EmptyExpensesCard(
              historyScope = historyScope,
              onAddExpense = onOpenAddExpense,
            )
          }
        }
      } else {
        items(displayedExpenses, key = { it.id }) { depense ->
          DepenseListRow(
            depense = depense,
            onDelete = { onDeleteDepense(depense) },
          )
        }
      }
    }
  }
}

@Composable
private fun DashboardHeader(
  moisAnnee: String,
  reminderCount: Int,
  isGuestMode: Boolean,
  isOnline: Boolean,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  onReminderClick: () -> Unit,
) {
  val colors = MasroufiTheme.colors

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        modifier = Modifier.size(36.dp).testTag("header_masroufi_icon"),
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
      ) {
        Image(
          painter = painterResource(id = R.drawable.masroufi_icon),
          contentDescription = "Logo Masroufi-Etudiant",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Column {
        Text(
          text = "Masroufi",
          style = MaterialTheme.typography.titleLarge,
          color = colors.inkPrimary,
        )
        Text(
          text = "Étudiant · $moisAnnee",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.inkSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onToggleTheme,
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("header_theme_toggle"),
      ) {
        Box(
          modifier = Modifier.size(36.dp),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            contentDescription = if (isDarkTheme) "Passer en mode clair" else "Passer en mode sombre",
            tint = if (isDarkTheme) colors.warning else colors.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (reminderCount > 0) {
        Surface(
          onClick = onReminderClick,
          shape = CircleShape,
          color = colors.dangerBg,
          border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.30f)),
          modifier = Modifier.testTag("dashboard_reminder_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.NotificationsActive,
              contentDescription = "Rappels charges fixes",
              tint = colors.danger,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "$reminderCount",
              style = MaterialTheme.typography.labelMedium.tabularNums(),
              fontWeight = FontWeight.Bold,
              color = colors.dangerText,
            )
          }
        }
      }

      val isCloudActive = !isGuestMode && isOnline
      val badgeColor = if (isCloudActive) colors.emeraldBg else colors.softBlueBg
      val badgeBorder =
        if (isCloudActive) colors.emerald.copy(alpha = 0.35f) else colors.border
      val badgeIcon =
        when {
          isCloudActive -> Icons.Rounded.CloudDone
          !isGuestMode -> Icons.Rounded.CloudOff
          else -> Icons.Rounded.Shield
        }
      val badgeIconTint =
        if (isCloudActive) colors.emerald
        else if (colors.isDark) colors.primaryDeepText
        else colors.primary
      val badgeLabel = if (isCloudActive) "Cloud Sync" else "Mode Local"
      val badgeTextColor = if (isCloudActive) colors.emeraldText else colors.inkPrimary

      Surface(
        shape = CircleShape,
        color = badgeColor,
        border = BorderStroke(1.dp, badgeBorder),
        modifier = Modifier.testTag("sync_status_badge"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = badgeIcon,
            contentDescription = null,
            tint = badgeIconTint,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = badgeTextColor,
          )
        }
      }
    }
  }
}

@Composable
private fun HeroWalletCard(
  uiState: MasroufiUiState,
  onToggleBalanceHidden: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  val reste = uiState.resteDisponible
  val resteColor =
    when {
      uiState.isBalanceHidden -> Color.White
      reste < 0 -> Color(0xFFFEE2E2)
      else -> Color.White
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 14.dp,
          shape = RoundedCornerShape(26.dp),
          ambientColor = colors.primary.copy(alpha = 0.28f),
          spotColor = colors.primary.copy(alpha = 0.28f),
        )
        .clip(RoundedCornerShape(26.dp))
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                colors.heroGradientStart,
                colors.heroGradientMid,
                colors.heroGradientEnd,
              ),
          )
        )
        .then(
          if (colors.isDark) {
            Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
          } else {
            Modifier
          }
        )
        .testTag("hero_wallet_card"),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        color = Color.White.copy(alpha = 0.10f),
        radius = size.width * 0.42f,
        center = Offset(size.width * 0.92f, size.height * 0.15f),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.06f),
        radius = size.width * 0.28f,
        center = Offset(size.width * 0.10f, size.height * 0.96f),
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Reste Disponible",
            style = MaterialTheme.typography.titleSmall,
            color = colors.inkOnHeroMuted,
          )
          IconButton(
            onClick = onToggleBalanceHidden,
            modifier = Modifier.size(32.dp).testTag("toggle_balance_visibility"),
          ) {
            Icon(
              imageVector =
                if (uiState.isBalanceHidden) Icons.Outlined.VisibilityOff
                else Icons.Outlined.Visibility,
              contentDescription = "Afficher ou masquer le solde",
              tint = colors.inkOnHeroMuted,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color.White.copy(alpha = 0.18f),
        ) {
          Text(
            text = "Budget : ${FormatUtils.formatDhCompact(uiState.budget.montantMensuel)}",
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      Text(
        text =
          if (uiState.isBalanceHidden) "•••••• DH"
          else FormatUtils.formatDh(reste),
        style = MaterialTheme.typography.displayMedium.tabularNums(),
        color = resteColor,
        modifier = Modifier.testTag("hero_reste_disponible"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        WalletMiniStat(
          label = "Charges fixes",
          value =
            if (uiState.isBalanceHidden) "••••"
            else FormatUtils.formatDhCompact(uiState.totalChargesFixes),
          modifier = Modifier.weight(1f),
        )
        WalletMiniStat(
          label = "Achats du mois",
          value =
            if (uiState.isBalanceHidden) "••••"
            else FormatUtils.formatDhCompact(uiState.totalDepensesMois),
          modifier = Modifier.weight(1f),
        )
      }

      // Mint Green Pill for Épargne Sécurisée
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.emeraldBg,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier.size(28.dp).clip(CircleShape).background(colors.emerald),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Épargne verrouillée",
                tint = Color.White,
                modifier = Modifier.size(15.dp),
              )
            }
            Column {
              Text(
                text = "Épargne Sécurisée",
                style = MaterialTheme.typography.labelSmall,
                color = colors.emeraldText,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = uiState.budget.libelleEpargne,
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (uiState.isBalanceHidden) "••••"
              else FormatUtils.formatDhCompact(uiState.budget.montantEpargne),
            style = MaterialTheme.typography.titleSmall.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = colors.emeraldText,
          )
        }
      }
    }
  }
}

@Composable
private fun WalletMiniStat(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(Color.White.copy(alpha = 0.14f))
        .padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = colors.inkOnHeroMuted,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.tabularNums(),
      color = Color.White,
    )
  }
}

@Composable
private fun DailyCapAlertBanner(
  depenseAujourdhui: Double,
  plafondQuotidien: Double,
) {
  val colors = MasroufiTheme.colors
  val depassement = (depenseAujourdhui - plafondQuotidien).coerceAtLeast(0.0)
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(colors.dangerBg)
        .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag("daily_cap_exceeded_banner"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.danger),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = "Alerte plafond dépassé",
        tint = Color.White,
        modifier = Modifier.size(22.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Attention : Plafond quotidien dépassé !",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = colors.dangerText,
      )
      Text(
        text =
          "Limite de ${FormatUtils.formatDhCompact(plafondQuotidien)} dépassée de +${FormatUtils.formatDhCompact(depassement)} aujourd'hui.",
        style = MaterialTheme.typography.bodyMedium.tabularNums(),
        color = colors.dangerText.copy(alpha = 0.9f),
      )
    }
  }
}

@Composable
private fun DailyCapGaugeCard(
  depenseAujourdhui: Double,
  plafondQuotidien: Double,
  plafondRatio: Float,
  isProche: Boolean,
  isDepasse: Boolean,
) {
  val colors = MasroufiTheme.colors
  val animatedProgress by
    animateFloatAsState(
      targetValue = plafondRatio.coerceIn(0f, 1f),
      animationSpec = spring(stiffness = Spring.StiffnessLow),
      label = "daily_cap_progress",
    )

  val barColor by
    animateColorAsState(
      targetValue =
        when {
          isDepasse -> colors.danger
          isProche -> colors.warning
          else -> colors.primary
        },
      label = "daily_cap_color",
    )

  val badgeBg =
    when {
      isDepasse -> colors.dangerBg
      isProche -> colors.warningBg
      else -> colors.emeraldBg
    }

  val badgeTextColor =
    when {
      isDepasse -> colors.dangerText
      isProche -> colors.warningText
      else -> colors.emeraldText
    }

  val percentDisplay = (plafondRatio * 100f).roundToInt()

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 6.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.08f),
          spotColor = colors.shadowColor.copy(alpha = 0.08f),
        )
        .testTag("daily_cap_gauge_card"),
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Jauge Plafond Quotidien",
            style = MaterialTheme.typography.titleSmall,
            color = colors.inkPrimary,
          )
          Text(
            text =
              "${FormatUtils.formatDhCompact(depenseAujourdhui)} / ${FormatUtils.formatDhCompact(plafondQuotidien)} aujourd'hui",
            style = MaterialTheme.typography.bodyMedium.tabularNums(),
            color = colors.inkSecondary,
          )
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = badgeBg,
        ) {
          Text(
            text = "$percentDisplay%",
            style = MaterialTheme.typography.labelLarge.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = badgeTextColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(12.dp)
            .clip(CircleShape)
            .background(colors.surfaceSubtle),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth(animatedProgress)
              .height(12.dp)
              .clip(CircleShape)
              .background(barColor),
        )
      }

      val statusMsg =
        when {
          plafondQuotidien <= 0.0 -> "Définissez un plafond quotidien dans Config."
          isDepasse -> "Limite journalière dépassée — ralentissez les extras."
          isProche ->
            "Attention (≥ 80%) : reste ${FormatUtils.formatDhCompact((plafondQuotidien - depenseAujourdhui).coerceAtLeast(0.0))} aujourd'hui."
          else ->
            "Budget sain · reste ${FormatUtils.formatDhCompact((plafondQuotidien - depenseAujourdhui).coerceAtLeast(0.0))} pour aujourd'hui."
        }

      Text(
        text = statusMsg,
        style = MaterialTheme.typography.labelMedium.tabularNums(),
        color =
          when {
            isDepasse -> colors.dangerText
            isProche -> colors.warningText
            else -> colors.inkSecondary
          },
      )
    }
  }
}

@Composable
private fun QuickActionsRow(
  reminderCount: Int,
  onAddExpense: () -> Unit,
  onOpenCharges: () -> Unit,
  onOpenAnalytics: () -> Unit,
  onOpenConfig: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    QuickActionTile(
      icon = Icons.Rounded.Add,
      label = "Ajouter",
      isPrimary = true,
      badge = null,
      onClick = onAddExpense,
      modifier = Modifier.weight(1f).testTag("quick_action_add_expense"),
    )
    QuickActionTile(
      icon = Icons.Rounded.ReceiptLong,
      label = "Charges",
      isPrimary = false,
      badge = if (reminderCount > 0) "$reminderCount" else null,
      onClick = onOpenCharges,
      modifier = Modifier.weight(1f).testTag("quick_action_charges"),
    )
    QuickActionTile(
      icon = Icons.Rounded.Analytics,
      label = "Analytics",
      isPrimary = false,
      badge = null,
      onClick = onOpenAnalytics,
      modifier = Modifier.weight(1f).testTag("quick_action_analytics"),
    )
    QuickActionTile(
      icon = Icons.Rounded.Tune,
      label = "Config",
      isPrimary = false,
      badge = null,
      onClick = onOpenConfig,
      modifier = Modifier.weight(1f).testTag("quick_action_config"),
    )
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  label: String,
  isPrimary: Boolean,
  badge: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(58.dp)
          .shadow(
            elevation = if (isPrimary) 8.dp else 4.dp,
            shape = RoundedCornerShape(18.dp),
            ambientColor = (if (isPrimary) colors.primary else colors.shadowColor).copy(alpha = 0.10f),
            spotColor = (if (isPrimary) colors.primary else colors.shadowColor).copy(alpha = 0.10f),
          )
          .clip(RoundedCornerShape(18.dp))
          .background(if (isPrimary) colors.primary else colors.surface)
          .border(
            1.dp,
            if (isPrimary) colors.primary else colors.border,
            RoundedCornerShape(18.dp),
          )
          .clickable(onClick = onClick)
          .minimumInteractiveComponentSize(),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (isPrimary) Color.White else colors.primary,
        modifier = Modifier.size(24.dp),
      )
      if (badge != null) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(6.dp)
              .clip(CircleShape)
              .background(colors.danger)
              .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
          Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Medium,
      color = colors.inkPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun FilterChipPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = MasroufiTheme.colors
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(10.dp))
        .background(if (selected) colors.primary else Color.Transparent)
        .clickable(onClick = onClick)
        .testTag(testTag)
        .padding(horizontal = 12.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = if (selected) Color.White else colors.inkSecondary,
    )
  }
}

@Composable
private fun ExpenseSearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  onClear: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  val focusManager = LocalFocusManager.current

  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = Modifier.fillMaxWidth().testTag("expense_history_search_input"),
    singleLine = true,
    shape = RoundedCornerShape(16.dp),
    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.inkPrimary),
    placeholder = {
      Text(
        text = "Rechercher par libellé, date ou catégorie...",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.inkSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    leadingIcon = {
      Icon(
        imageVector = Icons.Rounded.Search,
        contentDescription = "Rechercher dans l'historique",
        tint = if (query.isNotBlank()) colors.primary else colors.inkSecondary,
        modifier = Modifier.size(20.dp),
      )
    },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(
          onClick = onClear,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("clear_expense_search_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Effacer la recherche",
            tint = colors.inkSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.border,
        cursorColor = colors.primary,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
      ),
  )
}

@Composable
private fun HistoryCategoryFilterRow(
  selectedCategory: CategorieDepense?,
  onSelectCategory: (CategorieDepense?) -> Unit,
) {
  val colors = MasroufiTheme.colors
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    HistoryCategoryChip(
      label = "Toutes",
      icon = null,
      accentColor = colors.primary,
      selected = selectedCategory == null,
      onClick = { onSelectCategory(null) },
      testTag = "history_filter_category_ALL",
    )
    CategorieDepense.entries.forEach { category ->
      val isSelected = selectedCategory == category
      HistoryCategoryChip(
        label = category.label,
        icon = category.icon(),
        accentColor = category.accentColor,
        selected = isSelected,
        onClick = {
          onSelectCategory(if (isSelected) null else category)
        },
        testTag = "history_filter_category_${category.name}",
      )
    }
  }
}

@Composable
private fun HistoryCategoryChip(
  label: String,
  icon: ImageVector?,
  accentColor: Color,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = MasroufiTheme.colors
  val containerColor =
    if (selected) accentColor.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
    else colors.surface
  val borderColor = if (selected) accentColor else colors.border
  val contentColor =
    if (selected) {
      if (colors.isDark) colors.inkPrimary else accentColor
    } else {
      colors.inkSecondary
    }

  Surface(
    onClick = onClick,
    modifier = Modifier.testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) accentColor else colors.inkSecondary,
          modifier = Modifier.size(16.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = contentColor,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun DepenseListRow(
  depense: Depense,
  onDelete: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  val cat = CategorieDepense.fromName(depense.categorie)

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 4.dp,
          shape = RoundedCornerShape(18.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.06f),
          spotColor = colors.shadowColor.copy(alpha = 0.06f),
        )
        .testTag("depense_row_${depense.id}"),
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(CircleShape)
            .background(cat.accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = cat.icon(),
          contentDescription = cat.label,
          tint = cat.accentColor,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = depense.titre,
          style = MaterialTheme.typography.titleSmall,
          color = colors.inkPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${cat.label} · ${DateUtils.formatDisplayDate(depense.dateDepense)}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (depense.essentiel) colors.softBlueBg else colors.warningBg,
          ) {
            Text(
              text = if (depense.essentiel) "Essentiel" else "Extra",
              style = MaterialTheme.typography.labelSmall,
              color =
                if (depense.essentiel) {
                  if (colors.isDark) colors.primaryDeepText else colors.primary
                } else {
                  colors.warningText
                },
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Text(
        text = "- ${FormatUtils.formatDhCompact(depense.montant)}",
        style = MaterialTheme.typography.titleSmall.tabularNums(),
        fontWeight = FontWeight.Bold,
        color = colors.inkPrimary,
      )

      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_depense_${depense.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = "Supprimer ${depense.titre}",
          tint = colors.inkSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun EmptyExpensesCard(
  historyScope: HistoryScope,
  onAddExpense: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  val title =
    when (historyScope) {
      HistoryScope.AUJOURDHUI -> "Aucune dépense aujourd'hui"
      HistoryScope.MOIS -> "Aucune dépense ce mois-ci"
      HistoryScope.TOUT -> "Aucune dépense enregistrée"
    }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = colors.inkPrimary,
      )
      Text(
        text = "Ajoutez un achat en 5 secondes pour suivre votre plafond quotidien.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.inkSecondary,
        textAlign = TextAlign.Center,
      )
      Button(
        onClick = onAddExpense,
        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Ajouter un achat")
      }
    }
  }
}

@Composable
private fun EmptyFilteredExpensesCard(
  query: String,
  selectedCategory: CategorieDepense?,
  historyScope: HistoryScope,
  onResetFilters: () -> Unit,
  onSwitchToAllScope: (() -> Unit)?,
) {
  val colors = MasroufiTheme.colors
  val summaryParts = buildList {
    if (query.isNotBlank()) add("« ${query.trim()} »")
    if (selectedCategory != null) add(selectedCategory.label)
  }
  val criteriaText =
    if (summaryParts.isNotEmpty()) {
      "Aucune transaction trouvée pour ${summaryParts.joinToString(" · ")} (${historyScope.label})."
    } else {
      "Aucune transaction trouvée pour ces critères."
    }

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("empty_filtered_expenses_card"),
    shape = RoundedCornerShape(20.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier.size(46.dp).clip(CircleShape).background(colors.softBlueBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.SearchOff,
          contentDescription = null,
          tint = colors.primaryDeepText,
          modifier = Modifier.size(24.dp),
        )
      }
      Text(
        text = "Aucun résultat",
        style = MaterialTheme.typography.titleSmall,
        color = colors.inkPrimary,
      )
      Text(
        text = criteriaText,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.inkSecondary,
        textAlign = TextAlign.Center,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onResetFilters,
          modifier = Modifier.testTag("reset_expense_filters_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = colors.primary,
              contentColor = Color.White,
            ),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Effacer les filtres")
        }
        if (onSwitchToAllScope != null) {
          OutlinedButton(
            onClick = onSwitchToAllScope,
            modifier = Modifier.testTag("search_all_history_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.border),
          ) {
            Text("Voir Tout", color = colors.inkPrimary)
          }
        }
      }
    }
  }
}

@Composable
private fun BlankModePromoCard(
  onLoadDemo: () -> Unit,
  onOpenConfig: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = colors.softBlueBg,
    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Mode Vierge actif",
        style = MaterialTheme.typography.titleMedium,
        color = colors.primaryDeepText,
      )
      Text(
        text = "Configurez votre budget mensuel ou chargez un scénario étudiant réaliste pour explorer les graphiques.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.inkSecondary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onLoadDemo,
          colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Charger Démo", maxLines = 1)
        }
        Button(
          onClick = onOpenConfig,
          colors = ButtonDefaults.buttonColors(
            containerColor = colors.surface,
            contentColor = if (colors.isDark) colors.primaryDeepText else colors.primary,
          ),
          border = BorderStroke(1.dp, colors.border),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text("Configurer", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun SyncErrorBanner(
  message: String,
  onRetry: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("sync_error_banner"),
    shape = RoundedCornerShape(18.dp),
    color = colors.dangerBg,
    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = colors.danger,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.dangerText,
        modifier = Modifier.weight(1f),
      )
      Button(
        onClick = onRetry,
        colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      ) {
        Text("Réessayer", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
private fun MonthlyBudgetAlertBanner(
  totalCommitted: Double,
  monthlyBudget: Double,
  ratio: Float,
) {
  val colors = MasroufiTheme.colors
  val isExceeded = ratio >= 1.0f
  val pct = (ratio * 100f).roundToInt()
  val bgColor = if (isExceeded) colors.dangerBg else colors.warningBg
  val borderColor = (if (isExceeded) colors.danger else colors.warning).copy(alpha = 0.4f)
  val iconBg = if (isExceeded) colors.danger else colors.warning
  val textColor = if (isExceeded) colors.dangerText else colors.warningText

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(bgColor)
        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag("monthly_budget_80_banner"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier.size(38.dp).clip(CircleShape).background(iconBg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.NotificationsActive,
        contentDescription = "Alerte budget mensuel",
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text =
          if (isExceeded) "Budget mensuel dépassé ($pct%) !"
          else "Alerte Budget : $pct% utilisés !",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = textColor,
      )
      Text(
        text =
          "${FormatUtils.formatDhCompact(totalCommitted)} engagés sur ${FormatUtils.formatDhCompact(monthlyBudget)} ce mois-ci.",
        style = MaterialTheme.typography.bodyMedium.tabularNums(),
        color = textColor.copy(alpha = 0.9f),
      )
    }
  }
}

@Composable
private fun ScanReceiptBanner(
  onClick: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  Surface(
    onClick = onClick,
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 4.dp,
          shape = RoundedCornerShape(18.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.06f),
          spotColor = colors.shadowColor.copy(alpha = 0.06f),
        )
        .testTag("dashboard_scan_receipt_button"),
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.softBlueBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.DocumentScanner,
          contentDescription = "Scanner un reçu",
          tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
          modifier = Modifier.size(21.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Scanner un reçu de caisse",
          style = MaterialTheme.typography.titleSmall,
          color = colors.inkPrimary,
        )
        Text(
          text = "Extraction auto du montant et de la date par caméra OCR",
          style = MaterialTheme.typography.labelSmall,
          color = colors.inkSecondary,
        )
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.primary,
      ) {
        Text(
          text = "Scanner",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }
    }
  }
}
