package com.example.util

import com.example.data.model.CategorieDepense
import com.example.data.model.Depense
import java.text.Normalizer
import java.util.Locale

object ExpenseFilterHelper {

  fun filterExpenses(
    expenses: List<Depense>,
    query: String,
    selectedCategory: CategorieDepense? = null,
    todayIso: String = DateUtils.todayIso(),
    yesterdayIso: String = DateUtils.yesterdayIso(),
  ): List<Depense> {
    val normalizedTokens =
      normalize(query)
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }

    return expenses.filter { depense ->
      val cat = CategorieDepense.fromName(depense.categorie)
      val matchesCategory = selectedCategory == null || cat == selectedCategory
      if (!matchesCategory) return@filter false
      if (normalizedTokens.isEmpty()) return@filter true

      val searchableBlob = buildSearchableBlob(depense, cat, todayIso, yesterdayIso)
      normalizedTokens.all { token -> searchableBlob.contains(token) }
    }
  }

  private fun buildSearchableBlob(
    depense: Depense,
    cat: CategorieDepense,
    todayIso: String,
    yesterdayIso: String,
  ): String {
    val iso = depense.dateDepense.trim()
    val dmySlash = isoToDmy(iso, "/")
    val dmyDash = isoToDmy(iso, "-")
    val displayDate =
      when (iso) {
        todayIso -> "aujourd'hui"
        yesterdayIso -> "hier"
        else -> DateUtils.formatDisplayDate(iso)
      }
    val nature = if (depense.essentiel) "essentiel" else "extra"

    return normalize(
      listOf(
        depense.titre,
        cat.label,
        cat.name,
        iso,
        dmySlash,
        dmyDash,
        displayDate,
        nature,
      ).joinToString(" ")
    )
  }

  private fun isoToDmy(isoDate: String, separator: String): String {
    val parts = isoDate.split("-")
    if (parts.size != 3) return ""
    val year = parts[0]
    val month = parts[1]
    val day = parts[2]
    return "$day$separator$month$separator$year $day$separator$month"
  }

  private fun normalize(input: String): String {
    val decomposed = Normalizer.normalize(input.lowercase(Locale.FRENCH), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
  }
}
