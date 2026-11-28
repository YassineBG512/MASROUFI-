package com.example.data.demo

import com.example.data.model.BudgetMensuel
import com.example.data.model.CategorieDepense
import com.example.data.model.ChargeFixe
import com.example.data.model.ChargeFixeIcon
import com.example.data.model.Depense
import com.example.util.DateUtils

object DemoDataProvider {

  data class DemoPayload(
    val budget: BudgetMensuel,
    val charges: List<ChargeFixe>,
    val depenses: List<Depense>,
  )

  fun emptyBudget(userId: String = ""): BudgetMensuel =
    BudgetMensuel(
      id = "current",
      userId = userId,
      moisAnnee = DateUtils.currentMonthYearLabel(),
      montantMensuel = 0.0,
      montantEpargne = 0.0,
      libelleEpargne = "Épargne / Ticket Retour l'Bled",
      plafondQuotidien = 45.0,
    )

  fun createRealisticDemo(userId: String = ""): DemoPayload {
    val todayDay = DateUtils.currentDayOfMonth()
    val maxDay = DateUtils.daysInCurrentMonth()
    val dueTomorrow = (if (todayDay < maxDay) todayDay + 1 else 1).toLong()
    val dueInTwoDays = (((todayDay + 1) % maxDay) + 1).toLong()

    val budget =
      BudgetMensuel(
        id = "current",
        userId = userId,
        moisAnnee = DateUtils.currentMonthYearLabel(),
        montantMensuel = 1800.0,
        montantEpargne = 300.0,
        libelleEpargne = "Épargne / Ticket Retour l'Bled",
        plafondQuotidien = 45.0,
      )

    val charges =
      listOf(
        ChargeFixe(
          userId = userId,
          nom = "Loyer Chambre Coloc",
          montant = 550.0,
          jourEcheance = 1L,
          payee = true,
          alerteActive = true,
          iconType = ChargeFixeIcon.LOYER.name,
        ),
        ChargeFixe(
          userId = userId,
          nom = "Wi-Fi Fibre / 4G",
          montant = 100.0,
          jourEcheance = dueTomorrow,
          payee = false,
          alerteActive = true,
          iconType = ChargeFixeIcon.WIFI.name,
        ),
        ChargeFixe(
          userId = userId,
          nom = "Eau & Électricité",
          montant = 90.0,
          jourEcheance = dueInTwoDays,
          payee = false,
          alerteActive = true,
          iconType = ChargeFixeIcon.ELECTRICITE.name,
        ),
        ChargeFixe(
          userId = userId,
          nom = "Abonnement Tramway",
          montant = 150.0,
          jourEcheance = 5L,
          payee = true,
          alerteActive = false,
          iconType = ChargeFixeIcon.TRANSPORT.name,
        ),
      )

    val today = DateUtils.todayIso()
    val yesterday = DateUtils.yesterdayIso()
    val currentYm = DateUtils.currentYearMonthPrefix()

    fun currentMonthDaysAgo(days: Int): String {
      val candidate = DateUtils.daysAgoIso(days)
      return if (candidate.startsWith(currentYm)) candidate else "$currentYm-01"
    }

    val depenses =
      listOf(
        Depense(
          userId = userId,
          titre = "Café & Msemen Fac",
          montant = 14.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = true,
          dateDepense = today,
        ),
        Depense(
          userId = userId,
          titre = "Polycopiés & Impressions TP",
          montant = 12.0,
          categorie = CategorieDepense.ETUDES.name,
          essentiel = true,
          dateDepense = today,
        ),
        Depense(
          userId = userId,
          titre = "Ticket Bus & Navette",
          montant = 12.0,
          categorie = CategorieDepense.TRANSPORT.name,
          essentiel = true,
          dateDepense = today,
        ),
        Depense(
          userId = userId,
          titre = "Tajine Poulet Resto U",
          montant = 20.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = true,
          dateDepense = yesterday,
        ),
        Depense(
          userId = userId,
          titre = "Tacos Soirée Révisions",
          montant = 38.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = false,
          dateDepense = DateUtils.daysAgoIso(2),
        ),
        Depense(
          userId = userId,
          titre = "Recharge Mobile 5 Go",
          montant = 30.0,
          categorie = CategorieDepense.FACTURES.name,
          essentiel = true,
          dateDepense = DateUtils.daysAgoIso(3),
        ),
        Depense(
          userId = userId,
          titre = "Café Terrasse entre amis",
          montant = 18.0,
          categorie = CategorieDepense.LOISIRS.name,
          essentiel = false,
          dateDepense = DateUtils.daysAgoIso(4),
        ),
        Depense(
          userId = userId,
          titre = "Cahiers & Surligneurs",
          montant = 26.0,
          categorie = CategorieDepense.ETUDES.name,
          essentiel = true,
          dateDepense = DateUtils.daysAgoIso(5),
        ),
        Depense(
          userId = userId,
          titre = "Courses Panier Semaine",
          montant = 85.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = true,
          dateDepense = currentMonthDaysAgo(8),
        ),
        Depense(
          userId = userId,
          titre = "Cinéma & Popcorn",
          montant = 55.0,
          categorie = CategorieDepense.LOISIRS.name,
          essentiel = false,
          dateDepense = currentMonthDaysAgo(11),
        ),
        Depense(
          userId = userId,
          titre = "Pharmacie Vitamines",
          montant = 42.0,
          categorie = CategorieDepense.SANTE.name,
          essentiel = true,
          dateDepense = currentMonthDaysAgo(14),
        ),
        Depense(
          userId = userId,
          titre = "Petit Taxi Retour Bibli",
          montant = 22.0,
          categorie = CategorieDepense.TRANSPORT.name,
          essentiel = false,
          dateDepense = currentMonthDaysAgo(18),
        ),
        Depense(
          userId = userId,
          titre = "Courses & Épicerie Oct",
          montant = 240.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = true,
          dateDepense = DateUtils.monthsAgoIso(1, 12),
        ),
        Depense(
          userId = userId,
          titre = "Manuels & Livres Fac",
          montant = 165.0,
          categorie = CategorieDepense.ETUDES.name,
          essentiel = true,
          dateDepense = DateUtils.monthsAgoIso(1, 18),
        ),
        Depense(
          userId = userId,
          titre = "Billet Train ONCF",
          montant = 120.0,
          categorie = CategorieDepense.TRANSPORT.name,
          essentiel = true,
          dateDepense = DateUtils.monthsAgoIso(2, 8),
        ),
        Depense(
          userId = userId,
          titre = "Sortie Match & Café",
          montant = 95.0,
          categorie = CategorieDepense.LOISIRS.name,
          essentiel = false,
          dateDepense = DateUtils.monthsAgoIso(2, 22),
        ),
        Depense(
          userId = userId,
          titre = "Courses Mensuelles",
          montant = 280.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = true,
          dateDepense = DateUtils.monthsAgoIso(3, 10),
        ),
        Depense(
          userId = userId,
          titre = "Matériel Projet PFE",
          montant = 190.0,
          categorie = CategorieDepense.ETUDES.name,
          essentiel = true,
          dateDepense = DateUtils.monthsAgoIso(4, 15),
        ),
        Depense(
          userId = userId,
          titre = "Consultation & Ordonnance",
          montant = 150.0,
          categorie = CategorieDepense.SANTE.name,
          essentiel = true,
          dateDepense = DateUtils.monthsAgoIso(5, 7),
        ),
        Depense(
          userId = userId,
          titre = "Vêtements & Accessoires",
          montant = 210.0,
          categorie = CategorieDepense.AUTRE.name,
          essentiel = false,
          dateDepense = DateUtils.monthsAgoIso(7, 19),
        ),
        Depense(
          userId = userId,
          titre = "Courses & Resto U",
          montant = 230.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = true,
          dateDepense = DateUtils.monthsAgoIso(9, 11),
        ),
      )

    return DemoPayload(budget = budget, charges = charges, depenses = depenses)
  }
}
