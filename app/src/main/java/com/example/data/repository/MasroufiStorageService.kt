package com.example.data.repository

import com.example.data.model.BudgetMensuel
import com.example.data.model.CategorieDepense
import com.example.data.model.ChargeFixe
import com.example.data.model.ChargeFixeIcon
import com.example.data.model.Depense
import kotlinx.coroutines.flow.Flow

interface MasroufiStorageService {
  fun observeBudget(userId: String): Flow<BudgetMensuel?>

  fun observeDepenses(userId: String): Flow<List<Depense>>

  fun observeChargesFixes(userId: String): Flow<List<ChargeFixe>>

  suspend fun saveBudget(
    userId: String,
    moisAnnee: String,
    montantMensuel: Double,
    montantEpargne: Double,
    libelleEpargne: String,
    plafondQuotidien: Double,
  ): Result<Unit>

  suspend fun addDepense(
    userId: String,
    titre: String,
    montant: Double,
    categorie: CategorieDepense,
    essentiel: Boolean,
    dateDepense: String,
  ): Result<Unit>

  suspend fun deleteDepense(userId: String, depenseId: String): Result<Unit>

  suspend fun addChargeFixe(
    userId: String,
    nom: String,
    montant: Double,
    jourEcheance: Int,
    alerteActive: Boolean,
    iconType: ChargeFixeIcon,
  ): Result<Unit>

  suspend fun toggleChargePayee(userId: String, charge: ChargeFixe): Result<Unit>

  suspend fun toggleChargeAlerte(userId: String, charge: ChargeFixe): Result<Unit>

  suspend fun deleteChargeFixe(userId: String, chargeId: String): Result<Unit>

  suspend fun loadDemoData(userId: String): Result<Unit>

  suspend fun resetToBlank(userId: String): Result<Unit>
}
