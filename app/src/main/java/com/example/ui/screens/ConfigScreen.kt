package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.ui.MasroufiUiState
import com.example.ui.theme.MasroufiTheme
import com.example.ui.theme.tabularNums
import com.example.util.FormatUtils

@Composable
fun ConfigScreen(
  uiState: MasroufiUiState,
  isGuestMode: Boolean,
  isOnline: Boolean,
  userDisplayName: String?,
  userEmail: String?,
  userPhotoUrl: String?,
  isDarkTheme: Boolean,
  onToggleDarkTheme: (Boolean) -> Unit,
  notificationsEnabled: Boolean,
  hasNotificationPermission: Boolean,
  onToggleNotifications: (Boolean) -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onTestNotification: () -> Unit,
  onSaveConfig: (
    moisAnnee: String,
    montantMensuel: Double,
    montantEpargne: Double,
    libelleEpargne: String,
    plafondQuotidien: Double,
  ) -> Unit,
  onLoadDemo: () -> Unit,
  onResetBlank: () -> Unit,
  onSignOut: () -> Unit,
  onBackToDashboard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  BackHandler(onBack = onBackToDashboard)

  var moisAnnee by remember { mutableStateOf(uiState.budget.moisAnnee) }
  var montantMensuelText by remember { mutableStateOf(formatInput(uiState.budget.montantMensuel)) }
  var montantEpargneText by remember { mutableStateOf(formatInput(uiState.budget.montantEpargne)) }
  var libelleEpargne by remember { mutableStateOf(uiState.budget.libelleEpargne) }
  var plafondQuotidienText by remember {
    mutableStateOf(formatInput(uiState.budget.plafondQuotidien))
  }
  var showResetConfirm by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.budget) {
    moisAnnee = uiState.budget.moisAnnee
    montantMensuelText = formatInput(uiState.budget.montantMensuel)
    montantEpargneText = formatInput(uiState.budget.montantEpargne)
    libelleEpargne = uiState.budget.libelleEpargne
    plafondQuotidienText = formatInput(uiState.budget.plafondQuotidien)
  }

  val parsedMensuel = montantMensuelText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val parsedEpargne = montantEpargneText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val parsedPlafond = plafondQuotidienText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val previewReste =
    parsedMensuel - parsedEpargne - uiState.totalChargesFixes - uiState.totalDepensesMois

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
            text = "Configuration & Démo",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.inkPrimary,
          )
          Text(
            text =
              when {
                isGuestMode -> "Mode Invité · Stockage local sur l'appareil"
                isOnline -> "Cloud Sync Firebase · Compte Google connecté"
                else -> "Hors-ligne · Cache local Firestore actif"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
          )
        }
      }

      // Google Account / Guest Profile & Sign-Out Card
      item {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colors.shadowColor.copy(alpha = 0.06f),
                spotColor = colors.shadowColor.copy(alpha = 0.06f),
              ),
          shape = RoundedCornerShape(22.dp),
          color = colors.surface,
          border = BorderStroke(1.dp, colors.border),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            UserProfileAvatar(
              isGuestMode = isGuestMode,
              displayName = userDisplayName,
              email = userEmail,
              photoUrl = userPhotoUrl,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (isGuestMode) "Mode Invité (Local)"
                  else userDisplayName?.takeIf { it.isNotBlank() } ?: "Compte Étudiant",
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
              )
              Text(
                text =
                  if (isGuestMode) "Sauvegarde hors-ligne sur cet appareil"
                  else userEmail?.takeIf { it.isNotBlank() } ?: "Connecté avec Google",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
              )
            }
            OutlinedButton(
              onClick = onSignOut,
              colors =
                ButtonDefaults.outlinedButtonColors(
                  contentColor =
                    if (isGuestMode) {
                      if (colors.isDark) colors.primaryDeepText else colors.primary
                    } else {
                      colors.dangerText
                    },
                ),
              border =
                BorderStroke(
                  1.dp,
                  if (isGuestMode) colors.primary.copy(alpha = 0.35f)
                  else colors.danger.copy(alpha = 0.4f),
                ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("sign_out_button"),
            ) {
              if (!isGuestMode) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Logout,
                  contentDescription = "Déconnexion",
                  tint = colors.danger,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
              }
              Text(
                text = if (isGuestMode) "Compte Google" else "Déconnexion",
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }

      // Theme Appearance Toggle Card (Light / Dark Mode)
      item {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colors.shadowColor.copy(alpha = 0.06f),
                spotColor = colors.shadowColor.copy(alpha = 0.06f),
              )
              .testTag("theme_config_card"),
          shape = RoundedCornerShape(22.dp),
          color = colors.surface,
          border = BorderStroke(1.dp, colors.border),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              modifier = Modifier.size(42.dp),
              shape = CircleShape,
              color = if (isDarkTheme) colors.warningBg else colors.softBlueBg,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                  contentDescription = null,
                  tint =
                    if (isDarkTheme) colors.warning
                    else colors.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isDarkTheme) "Mode Sombre (Confort Soir)" else "Mode Clair (FinTech)",
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
              )
              Text(
                text =
                  if (isDarkTheme) "Palette nocturne apaisante activée pour le soir."
                  else "Basculez en mode sombre pour réduire l'éblouissement le soir.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
              )
            }
            Switch(
              checked = isDarkTheme,
              onCheckedChange = onToggleDarkTheme,
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = colors.primary,
                ),
              modifier = Modifier.testTag("toggle_dark_theme"),
            )
          }
        }
      }

      // Local Push Notifications Card (80% Monthly Budget Threshold)
      item {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colors.shadowColor.copy(alpha = 0.06f),
                spotColor = colors.shadowColor.copy(alpha = 0.06f),
              )
              .testTag("notifications_config_card"),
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
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = colors.softBlueBg,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Alertes Budget (Seuil 80%)",
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.inkPrimary,
                )
                Text(
                  text = "Notification push locale dès 80 % du budget mensuel utilisé.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.inkSecondary,
                )
              }
              Switch(
                checked = notificationsEnabled,
                onCheckedChange = onToggleNotifications,
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.primary,
                  ),
                modifier = Modifier.testTag("toggle_budget_notifications"),
              )
            }

            if (!hasNotificationPermission) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.warningBg,
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Autorisez les notifications système pour recevoir l'alerte même hors de l'application.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.warningText,
                  )
                  OutlinedButton(
                    onClick = onRequestNotificationPermission,
                    border = BorderStroke(1.dp, colors.warningText.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier =
                      Modifier.fillMaxWidth()
                        .testTag("request_notification_permission_button"),
                  ) {
                    Text(
                      text = "Autoriser les notifications",
                      style = MaterialTheme.typography.labelLarge,
                      color = colors.warningText,
                    )
                  }
                }
              }
            } else if (notificationsEnabled) {
              OutlinedButton(
                onClick = onTestNotification,
                border = BorderStroke(1.dp, colors.border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("test_notification_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Tester la notification d'alerte",
                  style = MaterialTheme.typography.labelLarge,
                  color = if (colors.isDark) colors.primaryDeepText else colors.primary,
                )
              }
            }
          }
        }
      }

      // Soft Blue Info & Demo Actions Card
      item {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colors.shadowColor.copy(alpha = 0.06f),
                spotColor = colors.shadowColor.copy(alpha = 0.06f),
              ),
          shape = RoundedCornerShape(22.dp),
          color = colors.softBlueBg,
          border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Mode Démo & Réinitialisation",
              style = MaterialTheme.typography.titleMedium,
              color = colors.primaryDeepText,
            )
            Text(
              text =
                "Testez l'application avec un scénario étudiant réaliste (1 800 DH/mois, charges & historique multi-mois) ou repartez de zéro.",
              style = MaterialTheme.typography.bodyMedium,
              color = colors.inkSecondary,
            )

            Button(
              onClick = onLoadDemo,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primary,
                  contentColor = Color.White,
                ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("load_demo_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Charger Démo Réaliste",
                style = MaterialTheme.typography.labelLarge,
              )
            }

            OutlinedButton(
              onClick = { showResetConfirm = true },
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = colors.surface,
                  contentColor = colors.dangerText,
                ),
              border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f)),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_blank_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Réinitialiser (Mode Vierge)",
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }

      // Budget Form Card
      item {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colors.shadowColor.copy(alpha = 0.08f),
                spotColor = colors.shadowColor.copy(alpha = 0.08f),
              ),
          shape = RoundedCornerShape(22.dp),
          color = colors.surface,
          border = BorderStroke(1.dp, colors.border),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "Paramètres du Budget Mensuel",
              style = MaterialTheme.typography.titleMedium,
              color = colors.inkPrimary,
            )

            OutlinedTextField(
              value = moisAnnee,
              onValueChange = { moisAnnee = it },
              label = { Text("Mois & Année") },
              placeholder = { Text("Ex : Novembre 2026") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth().testTag("config_month_input"),
            )

            OutlinedTextField(
              value = montantMensuelText,
              onValueChange = { input ->
                if (input.all { it.isDigit() || it == '.' || it == ',' }) {
                  montantMensuelText = input
                }
              },
              label = { Text("Montant Mensuel (DH)") },
              suffix = { Text("DH", fontWeight = FontWeight.SemiBold) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth().testTag("config_monthly_budget_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = montantEpargneText,
                onValueChange = { input ->
                  if (input.all { it.isDigit() || it == '.' || it == ',' }) {
                    montantEpargneText = input
                  }
                },
                label = { Text("Épargne verrouillée") },
                suffix = { Text("DH", fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.emerald,
                    modifier = Modifier.size(18.dp),
                  )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("config_savings_input"),
              )

              OutlinedTextField(
                value = plafondQuotidienText,
                onValueChange = { input ->
                  if (input.all { it.isDigit() || it == '.' || it == ',' }) {
                    plafondQuotidienText = input
                  }
                },
                label = { Text("Plafond / Jour") },
                suffix = { Text("DH", fontWeight = FontWeight.SemiBold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("config_daily_cap_input"),
              )
            }

            OutlinedTextField(
              value = libelleEpargne,
              onValueChange = { libelleEpargne = it },
              label = { Text("Objectif d'épargne") },
              placeholder = { Text("Ex : Épargne / Ticket Retour l'Bled") },
              singleLine = true,
              keyboardOptions = KeyboardCapitalization.Sentences.let {
                KeyboardOptions(capitalization = it)
              },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth(),
            )

            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = if (previewReste < 0) colors.dangerBg else colors.softBlueBg,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Reste disponible estimé :",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.inkSecondary,
                )
                Text(
                  text = FormatUtils.formatDhCompact(previewReste),
                  style = MaterialTheme.typography.titleSmall.tabularNums(),
                  fontWeight = FontWeight.Bold,
                  color =
                    if (previewReste < 0) colors.dangerText
                    else if (colors.isDark) colors.primaryDeepText
                    else colors.primary,
                )
              }
            }

            Button(
              onClick = {
                onSaveConfig(
                  moisAnnee,
                  parsedMensuel,
                  parsedEpargne,
                  libelleEpargne,
                  parsedPlafond,
                )
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primary,
                  contentColor = Color.White,
                ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_config_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Enregistrer la configuration",
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = colors.surface,
      title = { Text("Passer en Mode Vierge ?", color = colors.inkPrimary) },
      text = {
        Text(
          "Toutes vos dépenses, charges fixes et paramètres enregistrés seront effacés pour repartir de zéro.",
          color = colors.inkSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirm = false
            onResetBlank()
          },
          colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = Color.White),
          modifier = Modifier.testTag("confirm_reset_blank_button"),
        ) {
          Text("Réinitialiser")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text("Annuler", color = colors.inkSecondary)
        }
      },
    )
  }
}

private fun formatInput(value: Double): String {
  if (value <= 0.0) return "0"
  return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}

@Composable
private fun UserProfileAvatar(
  isGuestMode: Boolean,
  displayName: String?,
  email: String?,
  photoUrl: String?,
) {
  val colors = MasroufiTheme.colors
  val initials =
    remember(displayName, email) {
      val source = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore("@") ?: "M"
      source
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifEmpty { "M" }
    }

  if (isGuestMode) {
    Surface(
      modifier = Modifier.size(44.dp),
      shape = CircleShape,
      color = colors.softBlueBg,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Rounded.Smartphone,
          contentDescription = "Mode Invité",
          tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  } else if (!photoUrl.isNullOrBlank()) {
    SubcomposeAsyncImage(
      model = photoUrl,
      contentDescription = "Photo de profil Google",
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(44.dp).clip(CircleShape),
      loading = { InitialsAvatarCircle(initials) },
      error = { InitialsAvatarCircle(initials) },
    )
  } else {
    InitialsAvatarCircle(initials)
  }
}

@Composable
private fun InitialsAvatarCircle(initials: String) {
  val colors = MasroufiTheme.colors
  Surface(
    modifier = Modifier.size(44.dp),
    shape = CircleShape,
    color = colors.softBlueBg,
    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = initials,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = if (colors.isDark) colors.primaryDeepText else colors.primary,
      )
    }
  }
}
