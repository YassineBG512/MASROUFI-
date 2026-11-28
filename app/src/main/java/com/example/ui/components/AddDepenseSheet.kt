package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.CategorieDepense
import com.example.ui.theme.MasroufiTheme
import com.example.util.DateUtils
import com.example.util.FormatUtils
import com.example.util.ReceiptScanResult
import java.util.Locale

private data class QuickPreset(
  val title: String,
  val amount: String,
  val category: CategorieDepense,
  val essentiel: Boolean,
)

private val QUICK_PRESETS =
  listOf(
    QuickPreset("Café & Msemen", "12", CategorieDepense.ALIMENTATION, true),
    QuickPreset("Repas Resto U", "18", CategorieDepense.ALIMENTATION, true),
    QuickPreset("Tram / Bus", "6", CategorieDepense.TRANSPORT, true),
    QuickPreset("Polycopiés", "15", CategorieDepense.ETUDES, true),
    QuickPreset("Tacos / Snack", "35", CategorieDepense.ALIMENTATION, false),
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddDepenseSheet(
  initialScan: ReceiptScanResult? = null,
  onOpenScanner: () -> Unit = {},
  onDismiss: () -> Unit,
  onConfirm: (
    titre: String,
    montant: Double,
    categorie: CategorieDepense,
    estEssentiel: Boolean,
    dateDepense: String,
  ) -> Unit,
) {
  val colors = MasroufiTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var titre by remember { mutableStateOf("") }
  var montantText by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(CategorieDepense.ALIMENTATION) }
  var estEssentiel by remember { mutableStateOf(true) }
  val todayIso = remember { DateUtils.todayIso() }
  val yesterdayIso = remember { DateUtils.yesterdayIso() }
  var selectedDateIso by remember { mutableStateOf(todayIso) }

  LaunchedEffect(initialScan) {
    if (initialScan != null) {
      initialScan.amount?.let { amt ->
        montantText =
          if (amt % 1.0 == 0.0) amt.toInt().toString()
          else String.format(Locale.US, "%.2f", amt)
      }
      if (titre.isBlank() && !initialScan.merchantTitle.isNullOrBlank()) {
        titre = initialScan.merchantTitle
      } else if (titre.isBlank()) {
        titre = "Reçu scanné"
      }
      initialScan.suggestedCategory?.let { selectedCategory = it }
      initialScan.dateIso?.let { selectedDateIso = it }
    }
  }

  val parsedMontant = montantText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val isValid = titre.trim().isNotEmpty() && parsedMontant > 0.0
  val hasCustomScannedDate = selectedDateIso != todayIso && selectedDateIso != yesterdayIso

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
            text = "Nouvel achat rapide",
            style = MaterialTheme.typography.titleLarge,
            color = colors.inkPrimary,
          )
          Text(
            text = "Saisie manuelle ou scan caméra OCR",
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

      // Camera OCR Receipt Scanner Trigger
      Surface(
        onClick = onOpenScanner,
        shape = RoundedCornerShape(16.dp),
        color = colors.softBlueBg,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth().testTag("sheet_scan_receipt_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.primary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.DocumentScanner,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Scanner un reçu de caisse (OCR)",
              style = MaterialTheme.typography.titleSmall,
              color = colors.primaryDeepText,
            )
            Text(
              text = "Extrait automatiquement le montant et la date hors-ligne",
              style = MaterialTheme.typography.labelSmall,
              color = colors.inkSecondary,
            )
          }
        }
      }

      if (initialScan != null) {
        val detectedParts = buildList {
          initialScan.amount?.let { add("Montant : ${FormatUtils.formatDhCompact(it)}") }
          initialScan.dateIso?.let { add("Date : ${DateUtils.formatDisplayDate(it)}") }
        }
        val scanBannerText =
          if (detectedParts.isNotEmpty()) {
            "Reçu scanné · ${detectedParts.joinToString(" · ")}"
          } else {
            "Texte analysé : vérifiez et complétez le montant ou la date."
          }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (detectedParts.isNotEmpty()) colors.emeraldBg else colors.warningBg,
          border =
            BorderStroke(
              1.dp,
              (if (detectedParts.isNotEmpty()) colors.emerald else colors.warning).copy(alpha = 0.35f),
            ),
          modifier = Modifier.fillMaxWidth().testTag("ocr_scan_banner"),
        ) {
          Text(
            text = scanBannerText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (detectedParts.isNotEmpty()) colors.emeraldText else colors.warningText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          )
        }
      }

      // 1-Tap Quick Presets
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.FlashOn,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Saisie express",
            style = MaterialTheme.typography.labelMedium,
            color = colors.inkSecondary,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          QUICK_PRESETS.forEach { preset ->
            Surface(
              onClick = {
                titre = preset.title
                montantText = preset.amount
                selectedCategory = preset.category
                estEssentiel = preset.essentiel
              },
              shape = RoundedCornerShape(12.dp),
              color = colors.softBlueBg,
              border = BorderStroke(1.dp, colors.border),
              modifier = Modifier.testTag("preset_${preset.title}"),
            ) {
              Text(
                text = "${preset.title} · ${preset.amount} DH",
                style = MaterialTheme.typography.labelMedium,
                color = if (colors.isDark) colors.primaryDeepText else colors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = titre,
        onValueChange = { titre = it },
        label = { Text("Titre de la dépense") },
        placeholder = { Text("Ex : Café, Resto U, Polycopiés...") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("expense_title_input"),
      )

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
        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
      )

      // Date Selector (Auj. / Hier / Extracted Receipt Date)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val dateOptions = buildList {
          add(todayIso to "Auj.")
          add(yesterdayIso to "Hier")
          if (hasCustomScannedDate) {
            add(selectedDateIso to DateUtils.formatDisplayDate(selectedDateIso))
          }
        }
        dateOptions.forEach { (iso, label) ->
          val selected = selectedDateIso == iso
          Box(
            modifier =
              Modifier.weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) colors.primary else Color.Transparent)
                .clickable { selectedDateIso = iso },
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
      }

      // Categories
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Catégorie",
          style = MaterialTheme.typography.titleSmall,
          color = colors.inkPrimary,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CategorieDepense.entries.forEach { cat ->
            val selected = selectedCategory == cat
            val bgColor =
              if (selected) cat.accentColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
              else colors.surface
            val borderColor = if (selected) cat.accentColor else colors.border

            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(14.dp))
                  .background(bgColor)
                  .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
                  .clickable { selectedCategory = cat }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("category_chip_${cat.name}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = cat.icon(),
                contentDescription = null,
                tint = if (selected) cat.accentColor else colors.inkSecondary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = cat.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) cat.accentColor else colors.inkPrimary,
              )
            }
          }
        }
      }

      // Essentiel vs Extra Switch
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Nature de la dépense",
          style = MaterialTheme.typography.titleSmall,
          color = colors.inkPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth().testTag("essential_toggle"),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val essentialBg = if (estEssentiel) colors.emeraldBg else colors.surface
          val extraBg = if (!estEssentiel) colors.warningBg else colors.surface

          Row(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(essentialBg)
                .border(
                  1.5.dp,
                  if (estEssentiel) colors.emerald else colors.border,
                  RoundedCornerShape(14.dp),
                )
                .clickable { estEssentiel = true }
                .padding(vertical = 12.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (estEssentiel) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.emeraldText,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
              text = "Essentiel",
              style = MaterialTheme.typography.labelLarge,
              color = if (estEssentiel) colors.emeraldText else colors.inkSecondary,
            )
          }

          Row(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(extraBg)
                .border(
                  1.5.dp,
                  if (!estEssentiel) colors.warning else colors.border,
                  RoundedCornerShape(14.dp),
                )
                .clickable { estEssentiel = false }
                .padding(vertical = 12.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!estEssentiel) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.warningText,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
              text = "Extra / Plaisir",
              style = MaterialTheme.typography.labelLarge,
              color = if (!estEssentiel) colors.warningText else colors.inkSecondary,
            )
          }
        }
      }

      Button(
        onClick = {
          if (isValid) {
            onConfirm(titre.trim(), parsedMontant, selectedCategory, estEssentiel, selectedDateIso)
          }
        },
        enabled = isValid,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = Color.White,
          ),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth().height(54.dp).testTag("confirm_add_expense_button"),
      ) {
        Text(
          text = if (isValid) "Ajouter · ${montantText.replace(',', '.')} DH" else "Ajouter l'achat",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
