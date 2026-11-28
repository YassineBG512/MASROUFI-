package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoDataProvider
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.BudgetMensuel
import com.example.data.model.CategorieDepense
import com.example.data.model.ChargeFixe
import com.example.data.model.ChargeFixeIcon
import com.example.data.model.Depense
import com.example.data.repository.MasroufiStorageService
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
  DASHBOARD("Accueil"),
  CHARGES("Charges"),
  ANALYTICS("Analytics"),
  CONFIG("Config"),
}

enum class ReminderBadge(val label: String, val isUrgent: Boolean) {
  RAPPEL_48H("Rappel 48h", true),
  ECHEANCE_PROCHE("Échéance proche", false),
  A_REGULARISER("À régulariser", true),
}

data class ChargeFixeUiItem(
  val entity: ChargeFixe,
  val reminderBadge: ReminderBadge?,
)

data class ChartBarPoint(
  val label: String,
  val amount: Double,
  val isPeak: Boolean,
)

data class CategoryStat(
  val categorie: CategorieDepense,
  val amount: Double,
  val percentage: Float,
  val count: Int,
)

data class AnalyticsSummary(
  val period: AnalyticsPeriod,
  val totalDepense: Double,
  val totalEpargne: Double,
  val moyenneQuotidienne: Double,
  val essentielPct: Int,
  val extraPct: Int,
  val chartBars: List<ChartBarPoint>,
  val categoryBreakdown: List<CategoryStat>,
)

data class MasroufiUiState(
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
  val budget: BudgetMensuel = DemoDataProvider.emptyBudget(),
  val depensesAll: List<Depense> = emptyList(),
  val depensesMois: List<Depense> = emptyList(),
  val depensesAujourdhui: List<Depense> = emptyList(),
  val chargesFixes: List<ChargeFixeUiItem> = emptyList(),
  val totalChargesFixes: Double = 0.0,
  val totalChargesPayees: Double = 0.0,
  val totalDepensesMois: Double = 0.0,
  val depenseAujourdhui: Double = 0.0,
  val resteDisponible: Double = 0.0,
  val totalMonthlyCommitted: Double = 0.0,
  val monthlyBudgetRatio: Float = 0f,
  val isMonthlyBudgetWarning80: Boolean = false,
  val plafondRatio: Float = 0f,
  val isPlafondProche: Boolean = false,
  val isPlafondDepasse: Boolean = false,
  val activeReminderCount: Int = 0,
  val isBalanceHidden: Boolean = false,
  val selectedPeriod: AnalyticsPeriod = AnalyticsPeriod.MOIS,
  val analytics: AnalyticsSummary =
    AnalyticsSummary(
      period = AnalyticsPeriod.MOIS,
      totalDepense = 0.0,
      totalEpargne = 0.0,
      moyenneQuotidienne = 0.0,
      essentielPct = 0,
      extraPct = 0,
      chartBars = emptyList(),
      categoryBreakdown = emptyList(),
    ),
  val isBlankMode: Boolean = false,
)

class MasroufiViewModel(
  private val storage: MasroufiStorageService,
  private val currentUserId: String,
) : ViewModel() {

  private val selectedPeriod = MutableStateFlow(AnalyticsPeriod.MOIS)
  private val isBalanceHidden = MutableStateFlow(false)
  private val retryTrigger = MutableStateFlow(0)

  private val _actionError = MutableStateFlow<String?>(null)
  val actionError: StateFlow<String?> = _actionError.asStateFlow()

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<MasroufiUiState> =
    retryTrigger
      .flatMapLatest {
        combine(
            storage.observeBudget(currentUserId),
            storage.observeDepenses(currentUserId),
            storage.observeChargesFixes(currentUserId),
            selectedPeriod,
            isBalanceHidden,
          ) { budgetOrNull, depenses, charges, period, hidden ->
            val budget = budgetOrNull ?: DemoDataProvider.emptyBudget(currentUserId)
            val today = DateUtils.todayIso()
            val currentYm = DateUtils.currentYearMonthPrefix()

            val depensesMois = depenses.filter { it.dateDepense.startsWith(currentYm) }
            val depensesAujourdhui = depenses.filter { it.dateDepense == today }

            val totalChargesFixes = charges.sumOf { it.montant }
            val totalChargesPayees = charges.filter { it.payee }.sumOf { it.montant }
            val totalDepensesMois = depensesMois.sumOf { it.montant }
            val depenseAujourdhui = depensesAujourdhui.sumOf { it.montant }

            val resteDisponible =
              budget.montantMensuel -
                budget.montantEpargne -
                totalChargesFixes -
                totalDepensesMois

            val totalMonthlyCommitted = totalChargesFixes + totalDepensesMois
            val monthlyBudgetRatio =
              if (budget.montantMensuel > 0.0) {
                (totalMonthlyCommitted / budget.montantMensuel).toFloat()
              } else {
                0f
              }
            val isMonthlyBudgetWarning80 =
              budget.montantMensuel > 0.0 && monthlyBudgetRatio >= 0.80f

            val plafondRatio =
              if (budget.plafondQuotidien > 0.0) {
                (depenseAujourdhui / budget.plafondQuotidien).toFloat()
              } else {
                0f
              }

            val isPlafondDepasse =
              budget.plafondQuotidien > 0.0 && depenseAujourdhui > budget.plafondQuotidien
            val isPlafondProche = !isPlafondDepasse && plafondRatio >= 0.8f

            val chargesUi =
              charges.map { charge ->
                ChargeFixeUiItem(
                  entity = charge,
                  reminderBadge = computeReminderBadge(charge),
                )
              }

            val activeReminderCount = chargesUi.count { it.reminderBadge != null }

            val analytics = computeAnalytics(period, budget, depenses)
            val isBlankMode =
              budget.montantMensuel <= 0.0 && depenses.isEmpty() && charges.isEmpty()

            MasroufiUiState(
              isLoading = false,
              errorMessage = null,
              budget = budget,
              depensesAll = depenses,
              depensesMois = depensesMois,
              depensesAujourdhui = depensesAujourdhui,
              chargesFixes = chargesUi,
              totalChargesFixes = totalChargesFixes,
              totalChargesPayees = totalChargesPayees,
              totalDepensesMois = totalDepensesMois,
              depenseAujourdhui = depenseAujourdhui,
              resteDisponible = resteDisponible,
              totalMonthlyCommitted = totalMonthlyCommitted,
              monthlyBudgetRatio = monthlyBudgetRatio,
              isMonthlyBudgetWarning80 = isMonthlyBudgetWarning80,
              plafondRatio = plafondRatio,
              isPlafondProche = isPlafondProche,
              isPlafondDepasse = isPlafondDepasse,
              activeReminderCount = activeReminderCount,
              isBalanceHidden = hidden,
              selectedPeriod = period,
              analytics = analytics,
              isBlankMode = isBlankMode,
            )
          }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val message =
              firestoreError?.localizedMessage
                ?: error.localizedMessage
                ?: "Erreur lors de la synchronisation avec Firestore."
            emit(
              MasroufiUiState(
                isLoading = false,
                errorMessage = message,
                budget = DemoDataProvider.emptyBudget(currentUserId),
              )
            )
          }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MasroufiUiState(budget = DemoDataProvider.emptyBudget(currentUserId)),
      )

  fun retrySync() {
    retryTrigger.value += 1
  }

  fun clearActionError() {
    _actionError.value = null
  }

  fun toggleBalanceHidden() {
    isBalanceHidden.value = !isBalanceHidden.value
  }

  fun selectAnalyticsPeriod(period: AnalyticsPeriod) {
    selectedPeriod.value = period
  }

  fun addDepense(
    titre: String,
    montant: Double,
    categorie: CategorieDepense,
    estEssentiel: Boolean,
    dateDepense: String,
  ) {
    val cleanTitle = titre.trim()
    if (cleanTitle.isEmpty() || montant <= 0.0) return
    viewModelScope.launch {
      storage
        .addDepense(
          userId = currentUserId,
          titre = cleanTitle,
          montant = montant,
          categorie = categorie,
          essentiel = estEssentiel,
          dateDepense = dateDepense,
        )
        .onFailure {
          _actionError.value = it.localizedMessage ?: "Impossible d'ajouter la dépense."
        }
    }
  }

  fun deleteDepense(id: String) {
    if (id.isBlank()) return
    viewModelScope.launch {
      storage.deleteDepense(currentUserId, id).onFailure {
        _actionError.value = it.localizedMessage ?: "Impossible de supprimer la dépense."
      }
    }
  }

  fun restoreDepense(depense: Depense) {
    viewModelScope.launch {
      storage
        .addDepense(
          userId = currentUserId,
          titre = depense.titre,
          montant = depense.montant,
          categorie = CategorieDepense.fromName(depense.categorie),
          essentiel = depense.essentiel,
          dateDepense = depense.dateDepense,
        )
        .onFailure {
          _actionError.value = it.localizedMessage ?: "Impossible de restaurer la dépense."
        }
    }
  }

  fun addChargeFixe(
    nom: String,
    montant: Double,
    jourEcheance: Int,
    alerteActive: Boolean,
    iconType: ChargeFixeIcon,
  ) {
    val cleanName = nom.trim()
    if (cleanName.isEmpty() || montant <= 0.0) return
    viewModelScope.launch {
      storage
        .addChargeFixe(
          userId = currentUserId,
          nom = cleanName,
          montant = montant,
          jourEcheance = jourEcheance.coerceIn(1, 31),
          alerteActive = alerteActive,
          iconType = iconType,
        )
        .onFailure {
          _actionError.value = it.localizedMessage ?: "Impossible d'ajouter la charge fixe."
        }
    }
  }

  fun toggleChargePayee(charge: ChargeFixe) {
    viewModelScope.launch {
      storage.toggleChargePayee(currentUserId, charge).onFailure {
        _actionError.value = it.localizedMessage ?: "Impossible de mettre à jour la charge."
      }
    }
  }

  fun toggleChargeAlerte(charge: ChargeFixe) {
    viewModelScope.launch {
      storage.toggleChargeAlerte(currentUserId, charge).onFailure {
        _actionError.value = it.localizedMessage ?: "Impossible de mettre à jour l'alerte."
      }
    }
  }

  fun deleteChargeFixe(id: String) {
    if (id.isBlank()) return
    viewModelScope.launch {
      storage.deleteChargeFixe(currentUserId, id).onFailure {
        _actionError.value = it.localizedMessage ?: "Impossible de supprimer la charge fixe."
      }
    }
  }

  fun saveBudgetConfig(
    moisAnnee: String,
    montantMensuel: Double,
    montantEpargne: Double,
    libelleEpargne: String,
    plafondQuotidien: Double,
  ) {
    viewModelScope.launch {
      storage
        .saveBudget(
          userId = currentUserId,
          moisAnnee = moisAnnee,
          montantMensuel = montantMensuel,
          montantEpargne = montantEpargne,
          libelleEpargne = libelleEpargne,
          plafondQuotidien = plafondQuotidien,
        )
        .onFailure {
          _actionError.value =
            it.localizedMessage ?: "Impossible d'enregistrer la configuration."
        }
    }
  }

  fun loadRealisticDemo() {
    viewModelScope.launch {
      storage.loadDemoData(currentUserId).onFailure {
        _actionError.value = it.localizedMessage ?: "Impossible de charger la démo."
      }
    }
  }

  fun resetToBlankMode() {
    viewModelScope.launch {
      storage.resetToBlank(currentUserId).onFailure {
        _actionError.value = it.localizedMessage ?: "Impossible de réinitialiser les données."
      }
    }
  }

  private fun computeReminderBadge(charge: ChargeFixe): ReminderBadge? {
    if (charge.payee || !charge.alerteActive) return null
    val todayDay = DateUtils.currentDayOfMonth()
    val maxDay = DateUtils.daysInCurrentMonth()
    val dueDay = charge.jourEcheance.toInt()
    val diff = dueDay - todayDay

    return when {
      diff in 0..2 -> ReminderBadge.RAPPEL_48H
      diff in 3..5 -> ReminderBadge.ECHEANCE_PROCHE
      todayDay >= maxDay - 1 && dueDay <= 2 -> ReminderBadge.RAPPEL_48H
      diff < 0 && (-diff) <= 5 -> ReminderBadge.A_REGULARISER
      else -> null
    }
  }

  private fun computeAnalytics(
    period: AnalyticsPeriod,
    budget: BudgetMensuel,
    allDepenses: List<Depense>,
  ): AnalyticsSummary {
    val currentYm = DateUtils.currentYearMonthPrefix()

    val (filteredDepenses, dayDivisor, epargneTotal, rawBars) =
      when (period) {
        AnalyticsPeriod.SEMAINE -> {
          val last7Days = (6 downTo 0).map { DateUtils.daysAgoIso(it) }
          val daySet = last7Days.toSet()
          val list = allDepenses.filter { it.dateDepense in daySet }
          val bars =
            last7Days.map { iso ->
              val amt = list.filter { it.dateDepense == iso }.sumOf { it.montant }
              DateUtils.shortDayLabel(iso) to amt
            }
          val epargne = (budget.montantEpargne / 4.0)
          Quad(list, 7.0, epargne, bars)
        }
        AnalyticsPeriod.MOIS -> {
          val list = allDepenses.filter { it.dateDepense.startsWith(currentYm) }
          val buckets =
            listOf(
              "S1" to (1..7),
              "S2" to (8..14),
              "S3" to (15..21),
              "S4" to (22..28),
              "S5" to (29..31),
            )
          val bars =
            buckets.map { (label, range) ->
              val amt =
                list
                  .filter { dep ->
                    val day = dep.dateDepense.takeLast(2).toIntOrNull() ?: 1
                    day in range
                  }
                  .sumOf { it.montant }
              label to amt
            }
          val daysElapsed = DateUtils.currentDayOfMonth().coerceAtLeast(1).toDouble()
          Quad(list, daysElapsed, budget.montantEpargne, bars)
        }
        AnalyticsPeriod.SEMESTRE -> {
          val months = (5 downTo 0).map { DateUtils.yearMonthOffset(it) }
          val monthSet = months.toSet()
          val list = allDepenses.filter { it.dateDepense.take(7) in monthSet }
          val bars =
            months.map { ym ->
              val amt = list.filter { it.dateDepense.startsWith(ym) }.sumOf { it.montant }
              DateUtils.monthLabelFromYearMonth(ym) to amt
            }
          val epargne = budget.montantEpargne * 6.0
          Quad(list, 180.0, epargne, bars)
        }
        AnalyticsPeriod.ANNEE -> {
          val months = (11 downTo 0).map { DateUtils.yearMonthOffset(it) }
          val monthSet = months.toSet()
          val list = allDepenses.filter { it.dateDepense.take(7) in monthSet }
          val bars =
            months.map { ym ->
              val amt = list.filter { it.dateDepense.startsWith(ym) }.sumOf { it.montant }
              DateUtils.monthLabelFromYearMonth(ym).take(1) to amt
            }
          val epargne = budget.montantEpargne * 12.0
          Quad(list, 365.0, epargne, bars)
        }
      }

    val totalDepense = filteredDepenses.sumOf { it.montant }
    val moyenneQuotidienne = if (dayDivisor > 0) totalDepense / dayDivisor else 0.0

    val essentielTotal = filteredDepenses.filter { it.essentiel }.sumOf { it.montant }
    val essentielPct =
      if (totalDepense > 0.0) {
        ((essentielTotal / totalDepense) * 100.0).roundToInt().coerceIn(0, 100)
      } else {
        0
      }
    val extraPct = if (totalDepense > 0.0) 100 - essentielPct else 0

    val maxBar = rawBars.maxOfOrNull { it.second } ?: 0.0
    val chartBars =
      rawBars.map { (label, amount) ->
        ChartBarPoint(
          label = label,
          amount = amount,
          isPeak = maxBar > 0.0 && amount == maxBar,
        )
      }

    val categoryStats =
      filteredDepenses
        .groupBy { CategorieDepense.fromName(it.categorie) }
        .map { (cat, items) ->
          val amt = items.sumOf { it.montant }
          val pct = if (totalDepense > 0.0) (amt / totalDepense).toFloat() else 0f
          CategoryStat(
            categorie = cat,
            amount = amt,
            percentage = pct,
            count = items.size,
          )
        }
        .sortedByDescending { it.amount }

    return AnalyticsSummary(
      period = period,
      totalDepense = totalDepense,
      totalEpargne = epargneTotal,
      moyenneQuotidienne = moyenneQuotidienne,
      essentielPct = essentielPct,
      extraPct = extraPct,
      chartBars = chartBars,
      categoryBreakdown = categoryStats,
    )
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
