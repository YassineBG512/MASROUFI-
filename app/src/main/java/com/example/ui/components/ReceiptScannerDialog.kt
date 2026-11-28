package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.MasroufiTheme
import com.example.util.ReceiptOcrParser
import com.example.util.ReceiptScanResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

@Composable
fun ReceiptScannerDialog(
  onDismiss: () -> Unit,
  onScanComplete: (ReceiptScanResult) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val colors = MasroufiTheme.colors

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var askedPermissionOnce by remember { mutableStateOf(false) }
  var isProcessingOcr by remember { mutableStateOf(false) }
  var isTorchOn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

  DisposableEffect(textRecognizer) {
    onDispose { textRecognizer.close() }
  }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
    }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        isProcessingOcr = true
        errorMessage = null
        try {
          val image = InputImage.fromFilePath(context, uri)
          textRecognizer
            .process(image)
            .addOnSuccessListener { visionText ->
              isProcessingOcr = false
              val parsed = ReceiptOcrParser.parse(visionText.text)
              if (parsed.amount == null && parsed.dateIso == null && parsed.rawText.isBlank()) {
                errorMessage =
                  "Aucun texte lisible détecté sur cette image. Essayez une photo plus nette."
              } else {
                onScanComplete(parsed)
              }
            }
            .addOnFailureListener { e ->
              isProcessingOcr = false
              errorMessage =
                "Erreur OCR : ${e.localizedMessage ?: "impossible d'analyser l'image"}"
            }
        } catch (e: Exception) {
          isProcessingOcr = false
          errorMessage = "Impossible d'ouvrir l'image sélectionnée."
        }
      }
    }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission && !askedPermissionOnce) {
      askedPermissionOnce = true
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Dialog(
    onDismissRequest = { if (!isProcessingOcr) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(if (hasCameraPermission) Color(0xFF060B14) else colors.background)
          .testTag("receipt_scanner_dialog"),
    ) {
      if (hasCameraPermission) {
        val cameraController =
          remember(context) {
            LifecycleCameraController(context).apply {
              setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            }
          }

        DisposableEffect(lifecycleOwner, cameraController) {
          cameraController.bindToLifecycle(lifecycleOwner)
          onDispose {
            cameraController.enableTorch(false)
            cameraController.unbind()
          }
        }

        AndroidView(
          factory = { ctx ->
            PreviewView(ctx).apply {
              layoutParams =
                ViewGroup.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                )
              scaleType = PreviewView.ScaleType.FILL_CENTER
              controller = cameraController
            }
          },
          modifier = Modifier.fillMaxSize(),
        )

        // Viewfinder Corner Brackets Overlay
        ReceiptViewfinderOverlay(
          accentColor = colors.primary,
          modifier = Modifier.fillMaxSize(),
        )

        // Top Bar Controls
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 16.dp, vertical = 14.dp)
              .align(Alignment.TopCenter),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = { if (!isProcessingOcr) onDismiss() },
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_scanner_button"),
          ) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Fermer le scanner",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DocumentScanner,
                contentDescription = null,
                tint = Color(0xFF60A5FA),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Scanner OCR (Hors-ligne)",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          Surface(
            onClick = {
              val next = !isTorchOn
              isTorchOn = next
              cameraController.enableTorch(next)
            },
            shape = CircleShape,
            color =
              if (isTorchOn) colors.primary
              else Color.Black.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_scanner_flash"),
          ) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isTorchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                contentDescription = "Activer ou couper le flash",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        // Bottom Guidance + Error + Capture Controls
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .align(Alignment.BottomCenter)
              .background(Color.Black.copy(alpha = 0.65f))
              .navigationBarsPadding()
              .padding(horizontal = 20.dp, vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (errorMessage != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = colors.dangerBg,
              border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.5f)),
            ) {
              Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = colors.dangerText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          } else {
            Text(
              text = "Cadrez le reçu de caisse (Total & Date) puis appuyez sur Capturer.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.9f),
              textAlign = TextAlign.Center,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Gallery Picker Alternative (Zero Permission)
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Surface(
                onClick = {
                  if (!isProcessingOcr) {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                modifier =
                  Modifier.size(52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("pick_receipt_gallery_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Importer une photo",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
              Text(
                text = "Galerie",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
              )
            }

            // Main Capture Shutter Button
            Box(
              modifier =
                Modifier.size(76.dp)
                  .clip(CircleShape)
                  .border(3.dp, Color.White, CircleShape)
                  .padding(5.dp)
                  .clip(CircleShape)
                  .background(if (isProcessingOcr) Color.Gray else colors.primary)
                  .clickable(enabled = !isProcessingOcr) {
                    captureAndAnalyzeReceipt(
                      context = context,
                      cameraController = cameraController,
                      onStart = {
                        isProcessingOcr = true
                        errorMessage = null
                      },
                      onSuccess = { imageProxy ->
                        analyzeImageProxyWithMlKit(
                          imageProxy = imageProxy,
                          textRecognizer = textRecognizer,
                          onResult = { parsed ->
                            isProcessingOcr = false
                            if (
                              parsed.amount == null &&
                                parsed.dateIso == null &&
                                parsed.rawText.isBlank()
                            ) {
                              errorMessage =
                                "Texte illisible. Rapprochez le reçu ou activez le flash."
                            } else {
                              onScanComplete(parsed)
                            }
                          },
                          onFailure = { err ->
                            isProcessingOcr = false
                            errorMessage = err
                          },
                        )
                      },
                      onError = { err ->
                        isProcessingOcr = false
                        errorMessage = err
                      },
                    )
                  }
                  .minimumInteractiveComponentSize()
                  .testTag("capture_receipt_button")
                  .semantics { contentDescription = "Capturer et analyser le reçu" },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
            }

            Spacer(modifier = Modifier.width(52.dp))
          }
        }
      } else {
        // Camera Permission Needed / Gallery Fallback Screen
        Column(
          modifier =
            Modifier.fillMaxSize()
              .statusBarsPadding()
              .navigationBarsPadding()
              .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = colors.softBlueBg,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
                    modifier = Modifier.size(32.dp),
                  )
                }
              }

              Text(
                text = "Scanner un reçu par caméra",
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
              )

              Text(
                text =
                  "L'OCR embarqué détecte automatiquement le montant total et la date sur l'appareil, sans connexion requise.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
              )

              if (errorMessage != null) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = colors.dangerBg,
                ) {
                  Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dangerText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                  )
                }
              }

              Button(
                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = Color.White,
                  ),
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.fillMaxWidth()
                    .height(50.dp)
                    .testTag("grant_camera_permission_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CameraAlt,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Autoriser la caméra", style = MaterialTheme.typography.labelLarge)
              }

              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                border = BorderStroke(1.dp, colors.border),
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_receipt_gallery_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PhotoLibrary,
                  contentDescription = null,
                  tint = if (colors.isDark) colors.primaryDeepText else colors.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Importer une photo de reçu",
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.inkPrimary,
                )
              }

              OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, Color.Transparent),
                modifier = Modifier.fillMaxWidth().testTag("close_scanner_button"),
              ) {
                Text("Fermer", color = colors.inkSecondary)
              }
            }
          }
        }
      }

      if (isProcessingOcr) {
        Box(
          modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(color = colors.primary)
              Text(
                text = "Extraction OCR du reçu...",
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReceiptViewfinderOverlay(
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val frameWidth = size.width * 0.80f
    val frameHeight = size.height * 0.50f
    val left = (size.width - frameWidth) / 2f
    val top = (size.height - frameHeight) / 2f - 24.dp.toPx()
    val right = left + frameWidth
    val bottom = top + frameHeight
    val corner = 28.dp.toPx()
    val stroke = 4.dp.toPx()

    // Top-left corner
    drawLine(accentColor, Offset(left, top), Offset(left + corner, top), stroke, StrokeCap.Round)
    drawLine(accentColor, Offset(left, top), Offset(left, top + corner), stroke, StrokeCap.Round)

    // Top-right corner
    drawLine(accentColor, Offset(right - corner, top), Offset(right, top), stroke, StrokeCap.Round)
    drawLine(accentColor, Offset(right, top), Offset(right, top + corner), stroke, StrokeCap.Round)

    // Bottom-left corner
    drawLine(accentColor, Offset(left, bottom - corner), Offset(left, bottom), stroke, StrokeCap.Round)
    drawLine(accentColor, Offset(left, bottom), Offset(left + corner, bottom), stroke, StrokeCap.Round)

    // Bottom-right corner
    drawLine(accentColor, Offset(right - corner, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
    drawLine(accentColor, Offset(right, bottom - corner), Offset(right, bottom), stroke, StrokeCap.Round)
  }
}

private fun captureAndAnalyzeReceipt(
  context: Context,
  cameraController: LifecycleCameraController,
  onStart: () -> Unit,
  onSuccess: (ImageProxy) -> Unit,
  onError: (String) -> Unit,
) {
  onStart()
  val executor = ContextCompat.getMainExecutor(context)
  cameraController.takePicture(
    executor,
    object : ImageCapture.OnImageCapturedCallback() {
      override fun onCaptureSuccess(image: ImageProxy) {
        onSuccess(image)
      }

      override fun onError(exception: ImageCaptureException) {
        onError(
          "Capture caméra impossible : ${exception.localizedMessage ?: "réessayez"}"
        )
      }
    },
  )
}

private fun analyzeImageProxyWithMlKit(
  imageProxy: ImageProxy,
  textRecognizer: com.google.mlkit.vision.text.TextRecognizer,
  onResult: (ReceiptScanResult) -> Unit,
  onFailure: (String) -> Unit,
) {
  val inputImage: InputImage
  try {
    val rotation = imageProxy.imageInfo.rotationDegrees
    val bitmap = imageProxy.toBitmap()
    inputImage = InputImage.fromBitmap(bitmap, rotation)
  } catch (e: Exception) {
    onFailure("Erreur lecture image : ${e.localizedMessage ?: "format non supporté"}")
    return
  } finally {
    imageProxy.close()
  }

  textRecognizer
    .process(inputImage)
    .addOnSuccessListener { visionText ->
      onResult(ReceiptOcrParser.parse(visionText.text))
    }
    .addOnFailureListener { e ->
      onFailure("Analyse OCR échouée : ${e.localizedMessage ?: "réessayez"}")
    }
}
