package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.CategorieDepense
import com.example.ui.CategoryStat
import com.example.ui.theme.MasroufiTheme
import com.example.ui.theme.tabularNums
import com.example.util.FormatUtils
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class PieSliceGeometry(
  val stat: CategoryStat,
  val startAngleDeg: Float,
  val sweepAngleDeg: Float,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPieChartCard(
  period: AnalyticsPeriod,
  totalDepense: Double,
  categories: List<CategoryStat>,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  var selectedCategory by remember(period, categories) { mutableStateOf<CategorieDepense?>(null) }
  var isDonutStyle by remember { mutableStateOf(true) }
  var animPlayed by remember(period, categories) { mutableStateOf(false) }
  LaunchedEffect(period, categories) { animPlayed = true }

  val sweepProgress by
    animateFloatAsState(
      targetValue = if (animPlayed) 1f else 0f,
      animationSpec = spring(stiffness = Spring.StiffnessLow),
      label = "pie_chart_reveal",
    )

  val slices =
    remember(categories) {
      var cursor = 0f
      categories.map { stat ->
        val rawSweep = (stat.percentage * 360f).coerceAtLeast(0f)
        val slice = PieSliceGeometry(stat = stat, startAngleDeg = cursor, sweepAngleDeg = rawSweep)
        cursor += rawSweep
        slice
      }
    }

  val activeStat = categories.firstOrNull { it.categorie == selectedCategory }
  val sliceDividerColor = colors.surface

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .shadow(
          elevation = 6.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.08f),
          spotColor = colors.shadowColor.copy(alpha = 0.08f),
        )
        .testTag("analytics_pie_chart"),
    shape = RoundedCornerShape(22.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, colors.border),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Dépenses par catégorie",
            style = MaterialTheme.typography.titleMedium,
            color = colors.inkPrimary,
          )
          Text(
            text =
              if (categories.isEmpty()) "Aucune donnée (${period.label})"
              else "${categories.size} catégorie(s) · ${period.label}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
          )
        }

        // Toggle between Donut (Anneau) and Filled Pie (Secteurs)
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(12.dp))
              .background(colors.surfaceSubtle)
              .border(1.dp, colors.border, RoundedCornerShape(12.dp))
              .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          PieStyleChip(
            label = "Anneau",
            selected = isDonutStyle,
            onClick = { isDonutStyle = true },
          )
          PieStyleChip(
            label = "Secteurs",
            selected = !isDonutStyle,
            onClick = { isDonutStyle = false },
          )
        }
      }

      if (categories.isEmpty() || totalDepense <= 0.0) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(170.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(colors.surfaceSubtle),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Ajoutez des dépenses pour visualiser la répartition en secteurs.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
          )
        }
      } else {
        var canvasIntSize by remember { mutableStateOf(IntSize.Zero) }

        Box(
          modifier = Modifier.fillMaxWidth().height(210.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(
            modifier =
              Modifier.size(200.dp)
                .onSizeChanged { canvasIntSize = it }
                .pointerInput(slices, isDonutStyle) {
                  detectTapGestures { offset ->
                    val w = canvasIntSize.width.toFloat()
                    val h = canvasIntSize.height.toFloat()
                    if (w <= 0f || h <= 0f) return@detectTapGestures
                    val cx = w / 2f
                    val cy = h / 2f
                    val dx = offset.x - cx
                    val dy = offset.y - cy
                    val dist = hypot(dx, dy)
                    val outerRadius = minOf(w, h) / 2f
                    val innerRadius = if (isDonutStyle) outerRadius * 0.56f else 0f

                    if (dist < innerRadius) {
                      selectedCategory = null
                      return@detectTapGestures
                    }
                    if (dist <= outerRadius) {
                      var deg =
                        Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                      if (deg < 0f) deg += 360f
                      val hit =
                        slices.firstOrNull { slice ->
                          deg >= slice.startAngleDeg &&
                            deg < slice.startAngleDeg + slice.sweepAngleDeg
                        }
                      if (hit != null) {
                        selectedCategory =
                          if (selectedCategory == hit.stat.categorie) null
                          else hit.stat.categorie
                      }
                    }
                  }
                }
          ) {
            val diameter = minOf(size.width, size.height)
            val strokePx = if (isDonutStyle) diameter * 0.19f else 0f
            val inset = if (isDonutStyle) strokePx / 2f + 6.dp.toPx() else 6.dp.toPx()
            val arcSize = Size(diameter - inset * 2f, diameter - inset * 2f)
            val topLeft = Offset((size.width - arcSize.width) / 2f, (size.height - arcSize.height) / 2f)

            slices.forEach { slice ->
              val isSelected = selectedCategory == slice.stat.categorie
              val hasSelection = selectedCategory != null
              val baseColor = slice.stat.categorie.accentColor
              val sliceColor =
                when {
                  !hasSelection || isSelected -> baseColor
                  else -> baseColor.copy(alpha = 0.28f)
                }

              val gapDeg = if (slices.size > 1 && slice.sweepAngleDeg > 4f) 2.2f else 0f
              val drawSweep = ((slice.sweepAngleDeg - gapDeg) * sweepProgress).coerceAtLeast(0.5f)
              val drawStart = -90f + slice.startAngleDeg + gapDeg / 2f

              if (isDonutStyle) {
                val activeStroke = if (isSelected) strokePx * 1.12f else strokePx
                drawArc(
                  color = sliceColor,
                  startAngle = drawStart,
                  sweepAngle = drawSweep,
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(width = activeStroke, cap = StrokeCap.Butt),
                )
              } else {
                drawArc(
                  color = sliceColor,
                  startAngle = drawStart,
                  sweepAngle = drawSweep,
                  useCenter = true,
                  topLeft = topLeft,
                  size = arcSize,
                )
                if (slices.size > 1) {
                  drawArc(
                    color = sliceDividerColor,
                    startAngle = drawStart,
                    sweepAngle = drawSweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx()),
                  )
                }
              }
            }
          }

          if (isDonutStyle) {
            Column(
              modifier = Modifier.padding(horizontal = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = activeStat?.categorie?.label ?: "Total",
                style = MaterialTheme.typography.labelMedium,
                color = activeStat?.categorie?.accentColor ?: colors.inkSecondary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  FormatUtils.formatDhCompact(
                    activeStat?.amount ?: totalDepense,
                  ),
                style = MaterialTheme.typography.titleMedium.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary,
                maxLines = 1,
              )
              if (activeStat != null) {
                Text(
                  text = "${(activeStat.percentage * 100f).roundToInt()}% · ${activeStat.count} op.",
                  style = MaterialTheme.typography.labelSmall.tabularNums(),
                  color = colors.inkSecondary,
                )
              }
            }
          }
        }

        if (!isDonutStyle && activeStat != null) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = activeStat.categorie.accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.10f),
            border = BorderStroke(1.dp, activeStat.categorie.accentColor.copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${activeStat.categorie.label} (${activeStat.count} op.)",
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
              )
              Text(
                text =
                  "${FormatUtils.formatDhCompact(activeStat.amount)} · ${(activeStat.percentage * 100f).roundToInt()}%",
                style = MaterialTheme.typography.titleSmall.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = activeStat.categorie.accentColor,
              )
            }
          }
        }

        // Interactive Legend Chips
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          categories.forEach { stat ->
            val isSelected = selectedCategory == stat.categorie
            val pctInt = (stat.percentage * 100f).roundToInt()
            Row(
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(
                    if (isSelected) stat.categorie.accentColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                    else colors.softBlueBg.copy(alpha = if (colors.isDark) 0.50f else 0.55f)
                  )
                  .border(
                    width = 1.dp,
                    color = if (isSelected) stat.categorie.accentColor else colors.border,
                    shape = RoundedCornerShape(14.dp),
                  )
                  .clickable {
                    selectedCategory =
                      if (selectedCategory == stat.categorie) null else stat.categorie
                  }
                  .padding(horizontal = 12.dp, vertical = 8.dp)
                  .testTag("pie_legend_${stat.categorie.name}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(10.dp).clip(CircleShape).background(stat.categorie.accentColor)
              )
              Text(
                text = stat.categorie.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = colors.inkPrimary,
              )
              Text(
                text = "$pctInt%",
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                fontWeight = FontWeight.Bold,
                color =
                  if (isSelected) stat.categorie.accentColor
                  else if (colors.isDark) colors.primaryDeepText
                  else colors.primary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PieStyleChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(9.dp),
    color = if (selected) colors.primary else Color.Transparent,
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) Color.White else colors.inkSecondary,
      )
    }
  }
}
