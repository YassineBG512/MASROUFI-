package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.config.FirebaseConfig
import com.example.ui.theme.MasroufiTheme
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (!FirebaseConfig.isFirebaseConfigured(context)) {
    onUnauthenticated()
    return
  }
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  val clientId =
    try {
      context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
      onUnauthenticated()
      return
    }
  val googleIdOption =
    GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
  val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  if (!FirebaseConfig.isFirebaseConfigured(context)) {
    onAuthError(
      "Configuration Firebase absente ou hors-ligne. Basculez en Mode Invité Local pour continuer sans compte."
    )
    return
  }
  val clientId =
    try {
      context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
      onAuthError(
        "Google Sign-In indisponible. Vous pouvez basculer immédiatement en Mode Invité Local."
      )
      return
    }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
  scope.launch {
    try {
      val activity = context as? Activity
      val cred =
        if (activity != null) {
          credentialManager.getCredential(activity, request).credential
        } else {
          credentialManager.getCredential(context, request).credential
        }
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onAuthError(
          "Connexion Google impossible pour le moment. Utilisez le Mode Invité Local pour continuer."
        )
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "réseau ou compte indisponible"
      onAuthError(
        "Connexion Google indisponible ($detail). Basculez en Mode Invité Local sans perdre l'accès à l'application."
      )
    }
  }
}

fun signOutUser(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  onContinueAsGuest: () -> Unit,
  isDarkTheme: Boolean = false,
  onToggleTheme: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = MasroufiTheme.colors
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }

  val isFirebaseReady = remember { FirebaseConfig.isFirebaseConfigured(context) }
  var isCheckingSilentAuth by remember { mutableStateOf(isFirebaseReady) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(isFirebaseReady) {
    if (!isFirebaseReady) {
      isCheckingSilentAuth = false
      errorMessage =
        "Configuration Firebase non détectée : vous pouvez utiliser le Mode Invité Local dès maintenant."
      return@LaunchedEffect
    }
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingSilentAuth = false
        onAuthSuccess()
      },
      onUnauthenticated = { isCheckingSilentAuth = false },
      scope = scope,
    )
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(colors.background)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Quick top-right theme toggle on login screen
    Surface(
      onClick = onToggleTheme,
      shape = CircleShape,
      color = colors.surface,
      border = BorderStroke(1.dp, colors.border),
      modifier =
        Modifier.align(Alignment.TopEnd)
          .minimumInteractiveComponentSize()
          .testTag("auth_theme_toggle"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
          contentDescription = if (isDarkTheme) "Mode clair" else "Mode sombre",
          tint = if (isDarkTheme) colors.warning else colors.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = if (isDarkTheme) "Clair" else "Sombre",
          style = MaterialTheme.typography.labelMedium,
          color = colors.inkPrimary,
        )
      }
    }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 520.dp)
          .padding(top = 44.dp)
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Official Masroufi Icon & Brand Header
      Surface(
        modifier =
          Modifier.size(84.dp)
            .shadow(
              elevation = 12.dp,
              shape = RoundedCornerShape(24.dp),
              ambientColor = colors.primary.copy(alpha = 0.2f),
              spotColor = colors.primary.copy(alpha = 0.2f),
            ),
        shape = RoundedCornerShape(24.dp),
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

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Masroufi-Etudiant",
          style = MaterialTheme.typography.headlineMedium,
          color = colors.inkPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Votre coffre-fort étudiant intelligent — 100% Zero-Data",
          style = MaterialTheme.typography.bodyLarge,
          color = colors.inkSecondary,
          textAlign = TextAlign.Center,
        )
      }

      // Clean Feature Highlights Card
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .shadow(
              elevation = 8.dp,
              shape = RoundedCornerShape(24.dp),
              ambientColor = colors.shadowColor.copy(alpha = 0.08f),
              spotColor = colors.shadowColor.copy(alpha = 0.08f),
            ),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          AuthFeatureRow(
            icon = Icons.Rounded.AccountBalanceWallet,
            iconBg = colors.softBlueBg,
            iconTint = if (colors.isDark) colors.primaryDeepText else colors.primary,
            title = "Reste disponible & Plafond quotidien",
            subtitle = "Calculs en temps réel et alertes instantanées en DH.",
          )
          AuthFeatureRow(
            icon = Icons.Rounded.Lock,
            iconBg = colors.emeraldBg,
            iconTint = colors.emerald,
            title = "Épargne sécurisée & Charges fixes",
            subtitle = "Protégez votre épargne et suivez vos loyers avec rappels.",
          )
          AuthFeatureRow(
            icon = Icons.Rounded.CloudDone,
            iconBg = colors.softBlueBg,
            iconTint = if (colors.isDark) colors.primaryDeepText else colors.primary,
            title = "Cloud Sync & Mode Hors-Ligne",
            subtitle = "Synchronisation Firebase avec cache local continu ou Mode Invité.",
          )
        }
      }

      // Non-blocking error card with instant Plan B switch
      if (errorMessage != null) {
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("auth_error_fallback_card"),
          shape = RoundedCornerShape(16.dp),
          color = colors.dangerBg,
          border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = colors.dangerText,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.dangerText,
              )
            }
            Button(
              onClick = onContinueAsGuest,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.danger,
                  contentColor = Color.White,
                ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("fallback_guest_button"),
            ) {
              Text(
                text = "Basculer en Mode Invité Local",
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }

      // 1. Primary Action: Google Sign-In
      Button(
        onClick = {
          errorMessage = null
          isSigningIn = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isSigningIn = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isSigningIn = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
              isSigningIn = false
              errorMessage =
                "Connexion Google annulée. Vous pouvez réessayer ou utiliser le Mode Invité Local."
            },
          )
        },
        enabled = !isSigningIn && !isCheckingSilentAuth,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = Color.White,
          ),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.fillMaxWidth()
            .height(56.dp)
            .testTag("google_sign_in_button"),
      ) {
        if (isSigningIn || isCheckingSilentAuth) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Color.White,
            strokeWidth = 2.5.dp,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = if (isCheckingSilentAuth) "Vérification..." else "Connexion en cours...",
            style = MaterialTheme.typography.labelLarge,
          )
        } else {
          Surface(
            modifier = Modifier.size(26.dp),
            shape = CircleShape,
            color = Color.White,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "G",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = colors.primary,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Continuer avec Google",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      // 2. Secondary Plan B Action: Zero-Friction Local Guest Mode
      OutlinedButton(
        onClick = onContinueAsGuest,
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.inkPrimary,
          ),
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.fillMaxWidth()
            .height(52.dp)
            .testTag("guest_mode_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Smartphone,
          contentDescription = null,
          tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Continuer en Mode Invité (Local)",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  title: String,
  subtitle: String,
) {
  val colors = MasroufiTheme.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier.size(42.dp).clip(CircleShape).background(iconBg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(20.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = colors.inkPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.inkSecondary,
      )
    }
  }
}
