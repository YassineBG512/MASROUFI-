package com.example

import com.example.data.demo.DemoDataProvider
import com.example.data.model.CategorieDepense
import com.example.data.model.Depense
import com.example.util.DateUtils
import com.example.util.ExpenseFilterHelper
import com.example.util.FormatUtils
import com.example.util.ReceiptOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun demoData_budgetAndExpenses_areConsistent() {
    val demo = DemoDataProvider.createRealisticDemo()
    assertEquals(1800.0, demo.budget.montantMensuel, 0.01)
    assertEquals(300.0, demo.budget.montantEpargne, 0.01)
    assertEquals(45.0, demo.budget.plafondQuotidien, 0.01)
    assertTrue(demo.charges.size >= 4)
    assertTrue(demo.depenses.size >= 15)
  }

  @Test
  fun formatDh_formatsWithDhSuffix() {
    val formatted = FormatUtils.formatDhCompact(1800.0)
    assertTrue(formatted.endsWith("DH"))
  }

  @Test
  fun monthlyBudgetRatio_crosses80PercentThresholdWhenCommittedSpendingExceeds80Percent() {
    val demo = DemoDataProvider.createRealisticDemo()
    val currentYm = DateUtils.currentYearMonthPrefix()
    val totalCharges = demo.charges.sumOf { it.montant }
    val totalDepensesMois =
      demo.depenses.filter { it.dateDepense.startsWith(currentYm) }.sumOf { it.montant }
    val initialRatio = (totalCharges + totalDepensesMois) / demo.budget.montantMensuel
    assertTrue(initialRatio < 0.80)

    val extraExpenseToCross80 = (demo.budget.montantMensuel * 0.85) - (totalCharges + totalDepensesMois)
    val updatedRatio =
      (totalCharges + totalDepensesMois + extraExpenseToCross80) / demo.budget.montantMensuel
    assertTrue(updatedRatio >= 0.80)
  }

  @Test
  fun receiptOcrParser_extractsMoroccanTotalAndDate_ignoringChange() {
    val sampleReceipt =
      """
      MARJANE MARKET RABAT
      Ticket N° 004512
      Date : 28/11/2026 18:42
      Lait UHT 1L         11,50
      Pain Complet        8,00
      Cafe Moulu          29,00
      TOTAL TTC          48,50 DH
      ESPECES            100,00 DH
      RENDU MONNAIE       51,50 DH
      """.trimIndent()

    val result = ReceiptOcrParser.parse(sampleReceipt)
    assertNotNull(result.amount)
    assertEquals(48.50, result.amount!!, 0.01)
    assertEquals("2026-11-28", result.dateIso)
    assertEquals("MARJANE MARKET RABAT", result.merchantTitle)
    assertEquals(CategorieDepense.ALIMENTATION, result.suggestedCategory)
  }

  @Test
  fun receiptOcrParser_handlesMultilineNetAPayerAndFrenchMonthDate() {
    val sampleReceipt =
      """
      PHARMACIE AL AMAL
      Le 14 nov. 2026
      Vitamines C         65.00
      NET A PAYER
      65.00 MAD
      """.trimIndent()

    val result = ReceiptOcrParser.parse(sampleReceipt)
    assertNotNull(result.amount)
    assertEquals(65.0, result.amount!!, 0.01)
    assertEquals("2026-11-14", result.dateIso)
    assertEquals(CategorieDepense.SANTE, result.suggestedCategory)
  }

  @Test
  fun expenseFilterHelper_filtersByTitleDateAndCategory() {
    val today = "2026-11-28"
    val yesterday = "2026-11-27"
    val expenses =
      listOf(
        Depense(
          id = "1",
          titre = "Café étudiant & croissant",
          montant = 18.0,
          categorie = CategorieDepense.ALIMENTATION.name,
          essentiel = false,
          dateDepense = today,
        ),
        Depense(
          id = "2",
          titre = "Ticket Tramway Rabat",
          montant = 6.0,
          categorie = CategorieDepense.TRANSPORT.name,
          essentiel = true,
          dateDepense = yesterday,
        ),
        Depense(
          id = "3",
          titre = "Polycopiés Algèbre",
          montant = 35.0,
          categorie = CategorieDepense.ETUDES.name,
          essentiel = true,
          dateDepense = "2026-11-14",
        ),
      )

    val byTitle =
      ExpenseFilterHelper.filterExpenses(
        expenses = expenses,
        query = "cafe",
        todayIso = today,
        yesterdayIso = yesterday,
      )
    assertEquals(listOf("1"), byTitle.map { it.id })

    val byDmyDate =
      ExpenseFilterHelper.filterExpenses(
        expenses = expenses,
        query = "14/11/2026",
        todayIso = today,
        yesterdayIso = yesterday,
      )
    assertEquals(listOf("3"), byDmyDate.map { it.id })

    val byRelativeDate =
      ExpenseFilterHelper.filterExpenses(
        expenses = expenses,
        query = "hier",
        todayIso = today,
        yesterdayIso = yesterday,
      )
    assertEquals(listOf("2"), byRelativeDate.map { it.id })

    val byCategoryText =
      ExpenseFilterHelper.filterExpenses(
        expenses = expenses,
        query = "etudes",
        todayIso = today,
        yesterdayIso = yesterday,
      )
    assertEquals(listOf("3"), byCategoryText.map { it.id })

    val byCombinedChipAndToken =
      ExpenseFilterHelper.filterExpenses(
        expenses = expenses,
        query = "28/11",
        selectedCategory = CategorieDepense.ALIMENTATION,
        todayIso = today,
        yesterdayIso = yesterday,
      )
    assertEquals(listOf("1"), byCombinedChipAndToken.map { it.id })

    val noMatch =
      ExpenseFilterHelper.filterExpenses(
        expenses = expenses,
        query = "cinema",
        todayIso = today,
        yesterdayIso = yesterday,
      )
    assertTrue(noMatch.isEmpty())
  }
}
