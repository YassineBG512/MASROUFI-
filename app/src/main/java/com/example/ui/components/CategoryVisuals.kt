package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.CategorieDepense
import com.example.data.model.ChargeFixeIcon
import com.example.ui.theme.CatAlimentation
import com.example.ui.theme.CatEtudes
import com.example.ui.theme.CatFactures
import com.example.ui.theme.CatTransport
import com.example.ui.theme.RoyalBlue

fun CategorieDepense.icon(): ImageVector =
  when (this) {
    CategorieDepense.ALIMENTATION -> Icons.Rounded.Restaurant
    CategorieDepense.TRANSPORT -> Icons.Rounded.DirectionsBus
    CategorieDepense.ETUDES -> Icons.Rounded.MenuBook
    CategorieDepense.FACTURES -> Icons.Rounded.ReceiptLong
    CategorieDepense.LOISIRS -> Icons.Rounded.SportsEsports
    CategorieDepense.SANTE -> Icons.Rounded.LocalHospital
    CategorieDepense.AUTRE -> Icons.Rounded.Category
  }

fun ChargeFixeIcon.icon(): ImageVector =
  when (this) {
    ChargeFixeIcon.LOYER -> Icons.Rounded.Home
    ChargeFixeIcon.WIFI -> Icons.Rounded.Wifi
    ChargeFixeIcon.EAU -> Icons.Rounded.WaterDrop
    ChargeFixeIcon.ELECTRICITE -> Icons.Rounded.Bolt
    ChargeFixeIcon.TRANSPORT -> Icons.Rounded.DirectionsBus
    ChargeFixeIcon.AUTRE -> Icons.Rounded.ReceiptLong
  }

fun ChargeFixeIcon.accentColor(): Color =
  when (this) {
    ChargeFixeIcon.LOYER -> RoyalBlue
    ChargeFixeIcon.WIFI -> CatTransport
    ChargeFixeIcon.EAU -> Color(0xFF0EA5E9)
    ChargeFixeIcon.ELECTRICITE -> CatFactures
    ChargeFixeIcon.TRANSPORT -> CatAlimentation
    ChargeFixeIcon.AUTRE -> CatEtudes
  }
