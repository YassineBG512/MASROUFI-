package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnalyticsPeriod
import com.example.ui.CategoryStat
import com.example.ui.ChartBarPoint
import com.example.ui.MasroufiUiState
import com.example.ui.components.CategoryPieChartCard
import com.example.ui.components.icon
import com.example.ui.theme.MasroufiTheme
import com.example.ui.theme.tabularNums
import com.example.util.FormatUtils
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
  uiState: MasroufiUiState,
  onSelectPeriod: (AnalyticsPeriod) -> Unit,
  onBackToDashboard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  BackHandler(onBack = onBackToDashboard)

  val analytics = uiState.analytics

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column {
          Text(
            text = "Analytics",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.inkPrimary,
          )
          Text(
            text = "Analyse multi-périodes de vos dépenses en DH",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
          )
        }
      }

      // Segmented Control
      item {
        PeriodSegmentedControl(
          selectedPeriod = uiState.selectedPeriod,
          onSelectPeriod = onSelectPeriod,
        )
      }

      // 2x2 KPIs Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AnalyticsKpiCard(
              icon = Icons.Rounded.AccountBalanceWallet,
              label = "Total Dépensé",
              value = FormatUtils.formatDhCompact(analytics.totalDepense),
              accent = colors.primary,
              modifier = Modifier.weight(1f).testTag("kpi_total_depense"),
            )
            AnalyticsKpiCard(
              icon = Icons.Rounded.Savings,
              label = "Total Épargné",
              value = FormatUtils.formatDhCompact(analytics.totalEpargne),
              accent = colors.emerald,
              modifier = Modifier.weight(1f).testTag("kpi_total_epargne"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AnalyticsKpiCard(
              icon = Icons.Rounded.TrendingUp,
              label = "Moyenne / Jour",
              value = FormatUtils.formatDh(analytics.moyenneQuotidienne),
              accent = colors.primary,
              modifier = Modifier.weight(1f).testTag("kpi_moyenne_jour"),
            )
            AnalyticsKpiCard(
              icon = Icons.Rounded.PieChart,
              label = "Essentiel vs Extra",
              value = "${analytics.essentielPct}% / ${analytics.extraPct}%",
              accent = colors.warning,
              modifier = Modifier.weight(1f).testTag("kpi_ratio_essentiel"),
            )
          }
        }
      }

      // Essentiel vs Extra Ratio Card
      item {
        EssentielVsExtraCard(
          essentielPct = analytics.essentielPct,
          extraPct = analytics.extraPct,
          hasData = analytics.totalDepense > 0.0,
        )
      }

      // Interactive Category Pie / Donut Chart Card
      item {
        CategoryPieChartCard(
          period = analytics.period,
          totalDepense = analytics.totalDepense,
          categories = analytics.categoryBreakdown,
        )
      }

      // Royal Blue Spending Bar Chart Card
      item {
        SpendingBarChartCard(
          period = analytics.period,
          totalDepense = analytics.totalDepense,
          bars = analytics.chartBars,
        )
      }

      // Category Breakdown Card
      item {
        CategoryBreakdownCard(categories = analytics.categoryBreakdown)
      }
    }
  }
}

@Composable
private fun PeriodSegmentedControl(
  selectedPeriod: AnalyticsPeriod,
  onSelectPeriod: (AnalyticsPeriod) -> Unit,
) {
  val colors = MasroufiTheme.colors
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 4.dp,
          shape = RoundedCornerShape(18.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.06f),
          spotColor = colors.shadowColor.copy(alpha = 0.06f),
        )
        .clip(RoundedCornerShape(18.dp))
        .background(colors.surface)
        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
        .padding(5.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    AnalyticsPeriod.entries.forEach { period ->
      val selected = period == selectedPeriod
      Box(
        modifier =
          Modifier.weight(1f)
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.primary else Color.Transparent)
            .clickable { onSelectPeriod(period) }
            .testTag("analytics_tab_${period.name}"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = period.label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color = if (selected) Color.White else colors.inkSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun AnalyticsKpiCard(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  Surface(
    modifier =
      modifier.shadow(
        elevation = 5.dp,
        shape = RoundedCornerShape(18.dp),
        ambientColor = colors.shadowColor.copy(alpha = 0.06f),
        spotColor = colors.shadowColor.copy(alpha = 0.06f),
      ),
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(CircleShape)
              .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
          )
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = colors.inkSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.tabularNums(),
        fontWeight = FontWeight.Bold,
        color = colors.inkPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun EssentielVsExtraCard(
  essentielPct: Int,
  extraPct: Int,
  hasData: Boolean,
) {
  val colors = MasroufiTheme.colors
  val animatedEssentiel by
    animateFloatAsState(
      targetValue = if (hasData) (essentielPct / 100f).coerceIn(0f, 1f) else 0.5f,
      animationSpec = spring(stiffness = Spring.StiffnessLow),
      label = "essentiel_ratio",
    )

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 5.dp,
          shape = RoundedCornerShape(20.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.06f),
          spotColor = colors.shadowColor.copy(alpha = 0.06f),
        ),
    shape = RoundedCornerShape(20.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(colors.primary))
          Text(
            text = "Essentiel · $essentielPct%",
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            fontWeight = FontWeight.SemiBold,
            color = if (colors.isDark) colors.primaryDeepText else colors.primary,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Extra · $extraPct%",
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            fontWeight = FontWeight.SemiBold,
            color = colors.warningText,
          )
          Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(colors.warning))
        }
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(if (hasData) colors.warningBg else colors.surfaceSubtle),
      ) {
        if (hasData) {
          Box(
            modifier =
              Modifier.fillMaxWidth(animatedEssentiel)
                .height(10.dp)
                .background(colors.primary),
          )
          Box(
            modifier =
              Modifier.weight(1f)
                .height(10.dp)
                .background(colors.warning),
          )
        }
      }
    }
  }
}

@Composable
private fun SpendingBarChartCard(
  period: AnalyticsPeriod,
  totalDepense: Double,
  bars: List<ChartBarPoint>,
) {
  val colors = MasroufiTheme.colors
  val peakIdx = bars.indexOfFirst { it.isPeak }.takeIf { it >= 0 } ?: 0
  var selectedIdx by remember(period, bars) { mutableIntStateOf(peakIdx) }
  LaunchedEffect(period, bars) { selectedIdx = peakIdx }

  val maxAmount = bars.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0
  val activeBar = bars.getOrNull(selectedIdx)

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 6.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.08f),
          spotColor = colors.shadowColor.copy(alpha = 0.08f),
        )
        .testTag("analytics_bar_chart"),
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Évolution (${period.label})",
            style = MaterialTheme.typography.titleMedium,
            color = colors.inkPrimary,
          )
          Text(
            text = "Total : ${FormatUtils.formatDhCompact(totalDepense)}",
            style = MaterialTheme.typography.bodyMedium.tabularNums(),
            color = colors.inkSecondary,
          )
        }

        if (activeBar != null) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.primary,
          ) {
            Text(
              text = "${activeBar.label} · ${FormatUtils.formatDhCompact(activeBar.amount)}",
              style = MaterialTheme.typography.labelMedium.tabularNums(),
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      if (bars.isEmpty() || totalDepense <= 0.0) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(colors.surfaceSubtle),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Aucune dépense sur cette période",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
          )
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().height(160.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          bars.forEachIndexed { index, bar ->
            val targetRatio = (bar.amount / maxAmount).toFloat().coerceIn(0f, 1f)
            val animatedRatio by
              animateFloatAsState(
                targetValue = if (bar.amount > 0) targetRatio.coerceAtLeast(0.08f) else 0.04f,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "bar_$index",
              )
            val isHighlighted = index == selectedIdx
            val barColor =
              when {
                bar.amount <= 0.0 -> colors.surfaceSubtle
                isHighlighted -> colors.primary
                else -> colors.skyBlueSoft.copy(alpha = if (colors.isDark) 0.55f else 0.85f)
              }

            Column(
              modifier = Modifier.weight(1f).clickable { selectedIdx = index },
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Bottom,
            ) {
              Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.BottomCenter,
              ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                  val barWidth = (size.width * 0.68f).coerceAtLeast(10f)
                  val barHeight = size.height * animatedRatio
                  val left = (size.width - barWidth) / 2f
                  val top = size.height - barHeight
                  drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(14f, 14f),
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = bar.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (isHighlighted) {
                    if (colors.isDark) colors.primaryDeepText else colors.primary
                  } else {
                    colors.inkSecondary
                  },
                textAlign = TextAlign.Center,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CategoryBreakdownCard(categories: List<CategoryStat>) {
  val colors = MasroufiTheme.colors
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 6.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.08f),
          spotColor = colors.shadowColor.copy(alpha = 0.08f),
        )
        .testTag("analytics_category_breakdown"),
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Répartition par catégorie",
        style = MaterialTheme.typography.titleMedium,
        color = colors.inkPrimary,
      )

      if (categories.isEmpty()) {
        Text(
          text = "Ajoutez des achats pour visualiser vos postes de dépenses.",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.inkSecondary,
        )
      } else {
        categories.forEach { stat ->
          val animatedPct by
            animateFloatAsState(
              targetValue = stat.percentage.coerceIn(0f, 1f),
              animationSpec = spring(stiffness = Spring.StiffnessLow),
              label = "cat_pct_${stat.categorie.name}",
            )
          val pctInt = (stat.percentage * 100f).roundToInt()

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(stat.categorie.accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = stat.categorie.icon(),
                contentDescription = stat.categorie.label,
                tint = stat.categorie.accentColor,
                modifier = Modifier.size(20.dp),
              )
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stat.categorie.label,
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.inkPrimary,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = FormatUtils.formatDhCompact(stat.amount),
                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary,
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.softBlueBg,
                  ) {
                    Text(
                      text = "$pctInt%",
                      style = MaterialTheme.typography.labelSmall.tabularNums(),
                      fontWeight = FontWeight.SemiBold,
                      color = if (colors.isDark) colors.primaryDeepText else colors.primary,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }

              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.blueChartMuted.copy(alpha = if (colors.isDark) 0.45f else 0.35f)),
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(animatedPct)
                      .height(8.dp)
                      .clip(CircleShape)
                      .background(stat.categorie.accentColor),
                )
              }
            }
          }
        }
      }
    }
  }
}
