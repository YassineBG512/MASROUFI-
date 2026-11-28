package com.example.data.repository

import android.content.Context
import com.example.data.demo.DemoDataProvider
import com.example.data.model.BudgetMensuel
import com.example.data.model.CategorieDepense
import com.example.data.model.ChargeFixe
import com.example.data.model.ChargeFixeIcon
import com.example.data.model.Depense
import com.example.util.DateUtils
import com.google.firebase.Timestamp
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LocalGuestStorage(context: Context) : MasroufiStorageService {

  private val storageFile = File(context.applicationContext.filesDir, FILE_NAME)
  private val mutex = Mutex()

  private val budgetState = MutableStateFlow<BudgetMensuel?>(null)
  private val depensesState = MutableStateFlow<List<Depense>>(emptyList())
  private val chargesState = MutableStateFlow<List<ChargeFixe>>(emptyList())

  init {
    loadFromDiskSync()
  }

  override fun observeBudget(userId: String): Flow<BudgetMensuel?> = budgetState.asStateFlow()

  override fun observeDepenses(userId: String): Flow<List<Depense>> = depensesState.asStateFlow()

  override fun observeChargesFixes(userId: String): Flow<List<ChargeFixe>> =
    chargesState.asStateFlow()

  override suspend fun saveBudget(
    userId: String,
    moisAnnee: String,
    montantMensuel: Double,
    montantEpargne: Double,
    libelleEpargne: String,
    plafondQuotidien: Double,
  ): Result<Unit> =
    runLocalMutation {
      val cleanMonth = moisAnnee.trim().ifEmpty { DateUtils.currentMonthYearLabel() }.take(50)
      val cleanSavingsLabel =
        libelleEpargne.trim().ifEmpty { "Épargne / Ticket Retour l'Bled" }.take(100)
      val existing = budgetState.value
      val now = Timestamp.now()
      budgetState.value =
        BudgetMensuel(
          id = MasroufiRepository.BUDGET_DOC_ID,
          userId = userId,
          moisAnnee = cleanMonth,
          montantMensuel = montantMensuel.coerceIn(0.0, 1_000_000.0),
          montantEpargne = montantEpargne.coerceIn(0.0, 1_000_000.0),
          libelleEpargne = cleanSavingsLabel,
          plafondQuotidien = plafondQuotidien.coerceIn(0.0, 100_000.0),
          createdAt = existing?.createdAt ?: now,
          updatedAt = now,
        )
    }

  override suspend fun addDepense(
    userId: String,
    titre: String,
    montant: Double,
    categorie: CategorieDepense,
    essentiel: Boolean,
    dateDepense: String,
  ): Result<Unit> =
    runLocalMutation {
      val cleanTitle = titre.trim().take(120)
      require(cleanTitle.isNotEmpty()) { "Le titre est obligatoire." }
      require(montant > 0.0 && montant <= 1_000_000.0) { "Montant invalide." }
      val now = Timestamp.now()
      val newDepense =
        Depense(
          id = UUID.randomUUID().toString(),
          userId = userId,
          titre = cleanTitle,
          montant = montant,
          categorie = categorie.name,
          essentiel = essentiel,
          dateDepense = dateDepense,
          createdAt = now,
          updatedAt = now,
        )
      depensesState.value = sortDepenses(depensesState.value + newDepense)
    }

  override suspend fun deleteDepense(userId: String, depenseId: String): Result<Unit> =
    runLocalMutation {
      depensesState.value = depensesState.value.filterNot { it.id == depenseId }
    }

  override suspend fun addChargeFixe(
    userId: String,
    nom: String,
    montant: Double,
    jourEcheance: Int,
    alerteActive: Boolean,
    iconType: ChargeFixeIcon,
  ): Result<Unit> =
    runLocalMutation {
      val cleanNom = nom.trim().take(120)
      require(cleanNom.isNotEmpty()) { "Le nom de la charge est obligatoire." }
      require(montant > 0.0 && montant <= 1_000_000.0) { "Montant invalide." }
      val now = Timestamp.now()
      val newCharge =
        ChargeFixe(
          id = UUID.randomUUID().toString(),
          userId = userId,
          nom = cleanNom,
          montant = montant,
          jourEcheance = jourEcheance.coerceIn(1, 31).toLong(),
          payee = false,
          alerteActive = alerteActive,
          iconType = iconType.name,
          createdAt = now,
          updatedAt = now,
        )
      chargesState.value = (chargesState.value + newCharge).sortedBy { it.jourEcheance }
    }

  override suspend fun toggleChargePayee(userId: String, charge: ChargeFixe): Result<Unit> =
    runLocalMutation {
      chargesState.value =
        chargesState.value.map {
          if (it.id == charge.id) it.copy(payee = !it.payee, updatedAt = Timestamp.now()) else it
        }
    }

  override suspend fun toggleChargeAlerte(userId: String, charge: ChargeFixe): Result<Unit> =
    runLocalMutation {
      chargesState.value =
        chargesState.value.map {
          if (it.id == charge.id) {
            it.copy(alerteActive = !it.alerteActive, updatedAt = Timestamp.now())
          } else {
            it
          }
        }
    }

  override suspend fun deleteChargeFixe(userId: String, chargeId: String): Result<Unit> =
    runLocalMutation {
      chargesState.value = chargesState.value.filterNot { it.id == chargeId }
    }

  override suspend fun loadDemoData(userId: String): Result<Unit> =
    runLocalMutation {
      val demo = DemoDataProvider.createRealisticDemo(userId)
      val now = Timestamp.now()
      budgetState.value = demo.budget.copy(createdAt = now, updatedAt = now)
      chargesState.value =
        demo.charges
          .map {
            it.copy(id = UUID.randomUUID().toString(), createdAt = now, updatedAt = now)
          }
          .sortedBy { it.jourEcheance }
      depensesState.value =
        sortDepenses(
          demo.depenses.mapIndexed { idx, dep ->
            dep.copy(
              id = UUID.randomUUID().toString(),
              createdAt = Timestamp(now.seconds - idx, 0),
              updatedAt = now,
            )
          }
        )
    }

  override suspend fun resetToBlank(userId: String): Result<Unit> =
    runLocalMutation {
      val now = Timestamp.now()
      budgetState.value = DemoDataProvider.emptyBudget(userId).copy(createdAt = now, updatedAt = now)
      chargesState.value = emptyList()
      depensesState.value = emptyList()
    }

  private suspend inline fun runLocalMutation(crossinline block: () -> Unit): Result<Unit> {
    return try {
      mutex.withLock {
        block()
        persistToDisk()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun sortDepenses(list: List<Depense>): List<Depense> =
    list.sortedWith(
      compareByDescending<Depense> { it.dateDepense }
        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
    )

  private fun loadFromDiskSync() {
    if (!storageFile.exists()) return
    try {
      val raw = storageFile.readText()
      if (raw.isBlank()) return
      val root = JSONObject(raw)

      root.optJSONObject("budget")?.let { b ->
        budgetState.value =
          BudgetMensuel(
            id = b.optString("id", MasroufiRepository.BUDGET_DOC_ID),
            userId = b.optString("userId", GUEST_UID),
            moisAnnee = b.optString("moisAnnee", DateUtils.currentMonthYearLabel()),
            montantMensuel = b.optDouble("montantMensuel", 0.0),
            montantEpargne = b.optDouble("montantEpargne", 0.0),
            libelleEpargne = b.optString("libelleEpargne", "Épargne / Ticket Retour l'Bled"),
            plafondQuotidien = b.optDouble("plafondQuotidien", 45.0),
            createdAt = Timestamp(b.optLong("createdAtSec", 0L), 0),
          )
      }

      val depArr = root.optJSONArray("depenses") ?: JSONArray()
      val loadedDeps = buildList {
        for (i in 0 until depArr.length()) {
          val obj = depArr.getJSONObject(i)
          add(
            Depense(
              id = obj.optString("id", UUID.randomUUID().toString()),
              userId = obj.optString("userId", GUEST_UID),
              titre = obj.optString("titre", ""),
              montant = obj.optDouble("montant", 0.0),
              categorie = obj.optString("categorie", CategorieDepense.AUTRE.name),
              essentiel = obj.optBoolean("essentiel", true),
              dateDepense = obj.optString("dateDepense", DateUtils.todayIso()),
              createdAt = Timestamp(obj.optLong("createdAtSec", 0L), 0),
            )
          )
        }
      }
      depensesState.value = sortDepenses(loadedDeps)

      val chgArr = root.optJSONArray("charges") ?: JSONArray()
      val loadedCharges = buildList {
        for (i in 0 until chgArr.length()) {
          val obj = chgArr.getJSONObject(i)
          add(
            ChargeFixe(
              id = obj.optString("id", UUID.randomUUID().toString()),
              userId = obj.optString("userId", GUEST_UID),
              nom = obj.optString("nom", ""),
              montant = obj.optDouble("montant", 0.0),
              jourEcheance = obj.optLong("jourEcheance", 1L),
              payee = obj.optBoolean("payee", false),
              alerteActive = obj.optBoolean("alerteActive", true),
              iconType = obj.optString("iconType", ChargeFixeIcon.AUTRE.name),
              createdAt = Timestamp(obj.optLong("createdAtSec", 0L), 0),
            )
          )
        }
      }
      chargesState.value = loadedCharges.sortedBy { it.jourEcheance }
    } catch (_: Exception) {
      // Corrupted file fallback: start cleanly without crashing
      budgetState.value = null
      depensesState.value = emptyList()
      chargesState.value = emptyList()
    }
  }

  private suspend fun persistToDisk() =
    withContext(Dispatchers.IO) {
      val root = JSONObject()
      budgetState.value?.let { b ->
        root.put(
          "budget",
          JSONObject().apply {
            put("id", b.id)
            put("userId", b.userId)
            put("moisAnnee", b.moisAnnee)
            put("montantMensuel", b.montantMensuel)
            put("montantEpargne", b.montantEpargne)
            put("libelleEpargne", b.libelleEpargne)
            put("plafondQuotidien", b.plafondQuotidien)
            put("createdAtSec", b.createdAt?.seconds ?: 0L)
          },
        )
      }

      val depArr = JSONArray()
      depensesState.value.forEach { d ->
        depArr.put(
          JSONObject().apply {
            put("id", d.id)
            put("userId", d.userId)
            put("titre", d.titre)
            put("montant", d.montant)
            put("categorie", d.categorie)
            put("essentiel", d.essentiel)
            put("dateDepense", d.dateDepense)
            put("createdAtSec", d.createdAt?.seconds ?: 0L)
          }
        )
      }
      root.put("depenses", depArr)

      val chgArr = JSONArray()
      chargesState.value.forEach { c ->
        chgArr.put(
          JSONObject().apply {
            put("id", c.id)
            put("userId", c.userId)
            put("nom", c.nom)
            put("montant", c.montant)
            put("jourEcheance", c.jourEcheance)
            put("payee", c.payee)
            put("alerteActive", c.alerteActive)
            put("iconType", c.iconType)
            put("createdAtSec", c.createdAt?.seconds ?: 0L)
          }
        )
      }
      root.put("charges", chgArr)

      val tempFile = File(storageFile.parentFile, "$FILE_NAME.tmp")
      tempFile.writeText(root.toString())
      if (!tempFile.renameTo(storageFile)) {
        storageFile.writeText(root.toString())
        tempFile.delete()
      }
    }

  companion object {
    const val GUEST_UID = "guest_local"
    private const val FILE_NAME = "masroufi_guest_data.json"
  }
}
