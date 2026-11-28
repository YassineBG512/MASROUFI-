package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ChargeFixeIcon
import com.example.ui.theme.MasroufiTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddChargeFixeSheet(
  onDismiss: () -> Unit,
  onConfirm: (
    nom: String,
    montant: Double,
    jourEcheance: Int,
    alerteActive: Boolean,
    iconType: ChargeFixeIcon,
  ) -> Unit,
) {
  val colors = MasroufiTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var nom by remember { mutableStateOf("") }
  var montantText by remember { mutableStateOf("") }
  var jourText by remember { mutableStateOf("5") }
  var alerteActive by remember { mutableStateOf(true) }
  var selectedIcon by remember { mutableStateOf(ChargeFixeIcon.LOYER) }

  val parsedMontant = montantText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val parsedJour = jourText.toIntOrNull()?.coerceIn(1, 31) ?: 0
  val isValid = nom.trim().isNotEmpty() && parsedMontant > 0.0 && parsedJour in 1..31

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    contentColor = colors.inkPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Nouvelle charge fixe",
            style = MaterialTheme.typography.titleLarge,
            color = colors.inkPrimary,
          )
          Text(
            text = "Déduite automatiquement du reste disponible",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Fermer",
            tint = colors.inkSecondary,
          )
        }
      }

      OutlinedTextField(
        value = nom,
        onValueChange = { nom = it },
        label = { Text("Nom de la charge") },
        placeholder = { Text("Ex : Loyer, Wi-Fi, Eau, Électricité...") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("charge_name_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = montantText,
          onValueChange = { input ->
            if (input.all { it.isDigit() || it == '.' || it == ',' }) {
              montantText = input
            }
          },
          label = { Text("Montant (DH)") },
          placeholder = { Text("0.00") },
          suffix = { Text("DH", fontWeight = FontWeight.SemiBold) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1.3f).testTag("charge_amount_input"),
        )

        OutlinedTextField(
          value = jourText,
          onValueChange = { input ->
            if (input.all { it.isDigit() } && input.length <= 2) {
              jourText = input
            }
          },
          label = { Text("Jour (1-31)") },
          placeholder = { Text("5") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f).testTag("charge_day_input"),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Type de charge",
          style = MaterialTheme.typography.titleSmall,
          color = colors.inkPrimary,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ChargeFixeIcon.entries.forEach { item ->
            val selected = selectedIcon == item
            val accent = item.accentColor()
            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(14.dp))
                  .background(
                    if (selected) accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                    else colors.surface
                  )
                  .border(
                    1.5.dp,
                    if (selected) accent else colors.border,
                    RoundedCornerShape(14.dp),
                  )
                  .clickable { selectedIcon = item }
                  .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = item.icon(),
                contentDescription = null,
                tint = if (selected) accent else colors.inkSecondary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else colors.inkPrimary,
              )
            }
          }
        }
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.softBlueBg)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = "Rappel d'échéance (48h)",
              style = MaterialTheme.typography.titleSmall,
              color = colors.inkPrimary,
            )
            Text(
              text = "Affiche un badge avant la date limite",
              style = MaterialTheme.typography.bodyMedium,
              color = colors.inkSecondary,
            )
          }
        }
        Switch(
          checked = alerteActive,
          onCheckedChange = { alerteActive = it },
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = colors.primary,
            ),
        )
      }

      Button(
        onClick = {
          if (isValid) {
            onConfirm(nom.trim(), parsedMontant, parsedJour, alerteActive, selectedIcon)
          }
        },
        enabled = isValid,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = Color.White,
          ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("confirm_add_charge_button"),
      ) {
        Text(
          text = "Enregistrer la charge fixe",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
