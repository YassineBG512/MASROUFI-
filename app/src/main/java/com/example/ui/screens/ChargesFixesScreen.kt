package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChargeFixe
import com.example.data.model.ChargeFixeIcon
import com.example.ui.ChargeFixeUiItem
import com.example.ui.MasroufiUiState
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.theme.MasroufiTheme
import com.example.ui.theme.tabularNums
import com.example.util.FormatUtils

@Composable
fun ChargesFixesScreen(
  uiState: MasroufiUiState,
  onTogglePayee: (ChargeFixe) -> Unit,
  onToggleAlerte: (ChargeFixe) -> Unit,
  onDeleteCharge: (ChargeFixe) -> Unit,
  onOpenAddCharge: () -> Unit,
  onBackToDashboard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  BackHandler(onBack = onBackToDashboard)

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Charges Fixes",
              style = MaterialTheme.typography.headlineMedium,
              color = colors.inkPrimary,
            )
            Text(
              text = "Loyer, Wi-Fi, Eau & Électricité",
              style = MaterialTheme.typography.bodyMedium,
              color = colors.inkSecondary,
            )
          }

          Button(
            onClick = onOpenAddCharge,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = Color.White,
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_charge_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Ajouter")
          }
        }
      }

      item {
        ChargesSummaryCard(
          totalCharges = uiState.totalChargesFixes,
          totalPayees = uiState.totalChargesPayees,
          reminderCount = uiState.activeReminderCount,
          totalCount = uiState.chargesFixes.size,
        )
      }

      if (uiState.chargesFixes.isEmpty()) {
        item { EmptyChargesCard(onAddCharge = onOpenAddCharge) }
      } else {
        items(uiState.chargesFixes, key = { it.entity.id }) { item ->
          ChargeFixeCard(
            item = item,
            onTogglePayee = { onTogglePayee(item.entity) },
            onToggleAlerte = { onToggleAlerte(item.entity) },
            onDelete = { onDeleteCharge(item.entity) },
          )
        }
      }
    }
  }
}

@Composable
private fun ChargesSummaryCard(
  totalCharges: Double,
  totalPayees: Double,
  reminderCount: Int,
  totalCount: Int,
) {
  val colors = MasroufiTheme.colors
  val resteAPayer = (totalCharges - totalPayees).coerceAtLeast(0.0)

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 10.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = colors.primary.copy(alpha = 0.25f),
          spotColor = colors.primary.copy(alpha = 0.25f),
        )
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.linearGradient(colors = listOf(colors.heroGradientStart, colors.heroGradientEnd))
        )
        .then(
          if (colors.isDark) {
            Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
          } else {
            Modifier
          }
        ),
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
            text = "Total mensuel réservé",
            style = MaterialTheme.typography.labelMedium,
            color = colors.inkOnHeroMuted,
          )
          Text(
            text = FormatUtils.formatDh(totalCharges),
            style = MaterialTheme.typography.headlineMedium.tabularNums(),
            color = Color.White,
          )
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color.White.copy(alpha = 0.18f),
        ) {
          Text(
            text = "$totalCount charge(s)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .background(colors.emeraldBg)
              .padding(12.dp),
        ) {
          Text(
            text = "Déjà payé",
            style = MaterialTheme.typography.labelSmall,
            color = colors.emeraldText,
          )
          Text(
            text = FormatUtils.formatDhCompact(totalPayees),
            style = MaterialTheme.typography.titleSmall.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = colors.emeraldText,
          )
        }

        Column(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .background(Color.White.copy(alpha = 0.16f))
              .padding(12.dp),
        ) {
          Text(
            text = "Reste à régler",
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkOnHeroMuted,
          )
          Text(
            text = FormatUtils.formatDhCompact(resteAPayer),
            style = MaterialTheme.typography.titleSmall.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }

      if (reminderCount > 0) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(colors.dangerBg)
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = colors.danger,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "$reminderCount charge(s) avec échéance imminente !",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.dangerText,
          )
        }
      }
    }
  }
}

@Composable
private fun ChargeFixeCard(
  item: ChargeFixeUiItem,
  onTogglePayee: () -> Unit,
  onToggleAlerte: () -> Unit,
  onDelete: () -> Unit,
) {
  val colors = MasroufiTheme.colors
  val charge = item.entity
  val iconEnum = ChargeFixeIcon.fromName(charge.iconType)
  val accent = iconEnum.accentColor()

  val cardBorderColor by
    animateColorAsState(
      targetValue =
        when {
          charge.payee -> colors.emerald.copy(alpha = 0.45f)
          item.reminderBadge?.isUrgent == true -> colors.danger.copy(alpha = 0.45f)
          item.reminderBadge != null -> colors.warning.copy(alpha = 0.45f)
          else -> colors.border
        },
      label = "charge_border",
    )

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(
          elevation = 5.dp,
          shape = RoundedCornerShape(20.dp),
          ambientColor = colors.shadowColor.copy(alpha = 0.06f),
          spotColor = colors.shadowColor.copy(alpha = 0.06f),
        )
        .testTag("charge_card_${charge.id}"),
    shape = RoundedCornerShape(20.dp),
    color = colors.surface,
    border = BorderStroke(1.dp, cardBorderColor),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(46.dp)
              .clip(CircleShape)
              .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = iconEnum.icon(),
            contentDescription = charge.nom,
            tint = accent,
            modifier = Modifier.size(22.dp),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = charge.nom,
            style = MaterialTheme.typography.titleMedium,
            color = colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = colors.inkSecondary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "Échéance : le ${charge.jourEcheance} du mois",
              style = MaterialTheme.typography.bodyMedium,
              color = colors.inkSecondary,
            )
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = FormatUtils.formatDhCompact(charge.montant),
            style = MaterialTheme.typography.titleMedium.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = colors.inkPrimary,
          )
          if (charge.payee) {
            Surface(shape = RoundedCornerShape(8.dp), color = colors.emeraldBg) {
              Text(
                text = "Payée",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.emeraldText,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          } else if (item.reminderBadge != null) {
            val badgeBg = if (item.reminderBadge.isUrgent) colors.dangerBg else colors.warningBg
            val badgeFg = if (item.reminderBadge.isUrgent) colors.dangerText else colors.warningText
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = badgeBg,
              modifier = Modifier.testTag("charge_reminder_badge_${charge.id}"),
            ) {
              Text(
                text = item.reminderBadge.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onTogglePayee,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = if (charge.payee) colors.emeraldBg else colors.primary,
              contentColor = if (charge.payee) colors.emeraldText else Color.White,
            ),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("toggle_paid_${charge.id}"),
        ) {
          Icon(
            imageVector =
              if (charge.payee) Icons.Rounded.CheckCircle
              else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (charge.payee) colors.emerald else Color.White,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (charge.payee) "Payée ✓" else "Marquer comme Payé",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector =
              if (charge.alerteActive) Icons.Rounded.NotificationsActive
              else Icons.Outlined.NotificationsOff,
            contentDescription = "Rappel actif",
            tint = if (charge.alerteActive) colors.primary else colors.inkSecondary,
            modifier = Modifier.size(18.dp),
          )
          Switch(
            checked = charge.alerteActive,
            onCheckedChange = { onToggleAlerte() },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.primary,
              ),
            modifier = Modifier.testTag("toggle_alert_${charge.id}"),
          )
          IconButton(
            onClick = onDelete,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("delete_charge_${charge.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = "Supprimer ${charge.nom}",
              tint = colors.inkSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyChargesCard(onAddCharge: () -> Unit) {
  val colors = MasroufiTheme.colors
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
        text = "Aucune charge fixe enregistrée",
        style = MaterialTheme.typography.titleMedium,
        color = colors.inkPrimary,
      )
      Text(
        text = "Ajoutez votre loyer, Wi-Fi, eau ou électricité pour automatiser les rappels.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.inkSecondary,
      )
      Button(
        onClick = onAddCharge,
        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Ajouter une charge fixe")
      }
    }
  }
}
