package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CatAlimentation
import com.example.ui.theme.CatAutre
import com.example.ui.theme.CatEtudes
import com.example.ui.theme.CatFactures
import com.example.ui.theme.CatLoisirs
import com.example.ui.theme.CatSante
import com.example.ui.theme.CatTransport
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CategorieDepense(val label: String, val accentColor: Color) {
  ALIMENTATION("Alimentation", CatAlimentation),
  TRANSPORT("Transport", CatTransport),
  ETUDES("Études", CatEtudes),
  FACTURES("Factures", CatFactures),
  LOISIRS("Loisirs", CatLoisirs),
  SANTE("Santé", CatSante),
  AUTRE("Autre", CatAutre);

  companion object {
    fun fromName(value: String): CategorieDepense =
      entries.firstOrNull { it.name == value } ?: AUTRE
  }
}

enum class AnalyticsPeriod(val label: String) {
  SEMAINE("Semaine"),
  MOIS("Mois"),
  SEMESTRE("Semestre"),
  ANNEE("Année"),
}

enum class ChargeFixeIcon(val label: String) {
  LOYER("Loyer"),
  WIFI("Wi-Fi"),
  EAU("Eau"),
  ELECTRICITE("Élec"),
  TRANSPORT("Transport"),
  AUTRE("Autre");

  companion object {
    fun fromName(value: String): ChargeFixeIcon =
      entries.firstOrNull { it.name == value } ?: AUTRE
  }
}

@Keep
@IgnoreExtraProperties
data class BudgetMensuel(
  @DocumentId val id: String = "",
  val userId: String = "",
  val moisAnnee: String = "",
  val montantMensuel: Double = 0.0,
  val montantEpargne: Double = 0.0,
  val libelleEpargne: String = "Épargne / Ticket Retour l'Bled",
  val plafondQuotidien: Double = 45.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Depense(
  @DocumentId val id: String = "",
  val userId: String = "",
  val titre: String = "",
  val montant: Double = 0.0,
  val categorie: String = CategorieDepense.ALIMENTATION.name,
  val essentiel: Boolean = true,
  val dateDepense: String = "", // YYYY-MM-DD
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChargeFixe(
  @DocumentId val id: String = "",
  val userId: String = "",
  val nom: String = "",
  val montant: Double = 0.0,
  val jourEcheance: Long = 1L, // 1..31 stored as Long in Firestore
  val payee: Boolean = false,
  val alerteActive: Boolean = true,
  val iconType: String = ChargeFixeIcon.AUTRE.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
