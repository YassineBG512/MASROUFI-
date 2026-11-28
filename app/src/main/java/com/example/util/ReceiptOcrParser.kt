package com.example.util

import com.example.data.model.CategorieDepense
import java.text.Normalizer
import java.util.Locale

data class ReceiptScanResult(
  val amount: Double? = null,
  val dateIso: String? = null,
  val merchantTitle: String? = null,
  val suggestedCategory: CategorieDepense? = null,
  val rawText: String = "",
)

object ReceiptOcrParser {

  private val TOTAL_PRIORITY_RULES: List<Pair<Regex, Int>> =
    listOf(
      Regex("\\b(net\\s*[aà]\\s*payer|total\\s*[aà]\\s*payer|montant\\s*[aà]\\s*payer)\\b") to 100,
      Regex("\\b(total\\s*ttc|montant\\s*ttc|total\\s*general|montant\\s*total)\\b") to 95,
      Regex("\\b(total)\\b") to 85,
      Regex("\\b(a\\s*payer|[àa]\\s*payer|montant\\s*du)\\b") to 80,
      Regex("\\b(ttc|montant)\\b") to 60,
      Regex("\\b(sous[-\\s]?total|sub[-\\s]?total)\\b") to 45,
    )

  private val IGNORE_AMOUNT_KEYWORDS =
    Regex("\\b(rendu|monnaie|change|remise|reduction|escompte|tva\\s*\\d|ice|rc|patente|tel|fax|caisse|ticket|n°|no\\b)\\b")

  private val CURRENCY_HINT_REGEX =
    Regex("(\\d{1,5}(?:[\\s\\u00A0]\\d{3})*(?:[.,]\\d{1,2})?)\\s*(dh|dhs|mad|dirhams?)\\b", RegexOption.IGNORE_CASE)

  private val DECIMAL_AMOUNT_REGEX =
    Regex("(?<!\\d)(\\d{1,5}(?:[\\s\\u00A0]\\d{3})*[.,]\\d{2})(?!\\d)")

  private val FLEX_AMOUNT_REGEX =
    Regex("(?<!\\d)(\\d{1,5}(?:[\\s\\u00A0]\\d{3})*(?:[.,]\\d{1,2})?)(?!\\d)")

  private val DATE_DMY_REGEX =
    Regex("(?<!\\d)(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{2,4})(?!\\d)")

  private val DATE_YMD_REGEX =
    Regex("(?<!\\d)(20\\d{2})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})(?!\\d)")

  private val DATE_FRENCH_TEXT_REGEX =
    Regex("(?<!\\d)(\\d{1,2})\\s+([a-z]{3,10})\\.?\\s+(20\\d{2})(?!\\d)")

  private val FRENCH_MONTHS =
    mapOf(
      "jan" to 1,
      "janv" to 1,
      "janvier" to 1,
      "fev" to 2,
      "fevr" to 2,
      "fevrier" to 2,
      "mar" to 3,
      "mars" to 3,
      "avr" to 4,
      "avril" to 4,
      "mai" to 5,
      "juin" to 6,
      "juil" to 7,
      "juillet" to 7,
      "aou" to 8,
      "aout" to 8,
      "sep" to 9,
      "sept" to 9,
      "septembre" to 9,
      "oct" to 10,
      "octobre" to 10,
      "nov" to 11,
      "novembre" to 11,
      "dec" to 12,
      "decembre" to 12,
    )

  fun parse(rawText: String): ReceiptScanResult {
    val lines =
      rawText
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val amount = extractAmount(lines)
    val dateIso = extractDateIso(rawText)
    val merchantTitle = extractMerchantTitle(lines)
    val category = inferCategory(rawText)

    return ReceiptScanResult(
      amount = amount,
      dateIso = dateIso,
      merchantTitle = merchantTitle,
      suggestedCategory = category,
      rawText = rawText,
    )
  }

  fun extractAmount(lines: List<String>): Double? {
    var bestScore = -1
    var bestAmount: Double? = null

    lines.forEachIndexed { index, rawLine ->
      val normalizedLine = normalize(rawLine)
      val nextLine = lines.getOrNull(index + 1)

      val keywordScore =
        TOTAL_PRIORITY_RULES.firstOrNull { (regex, _) -> regex.containsMatchIn(normalizedLine) }?.second
          ?: 0

      if (keywordScore > 0 && !IGNORE_AMOUNT_KEYWORDS.containsMatchIn(normalizedLine)) {
        val lineAmounts = extractCandidateNumbersFromLine(rawLine, requireDecimalOrCurrency = false)
        val amountOnLine = lineAmounts.lastOrNull()
        val amountOnNextLine =
          if (amountOnLine == null && nextLine != null) {
            extractCandidateNumbersFromLine(nextLine, requireDecimalOrCurrency = true).firstOrNull()
          } else {
            null
          }
        val candidate = amountOnLine ?: amountOnNextLine
        if (candidate != null && candidate in 0.5..50000.0) {
          val hasCurrency = CURRENCY_HINT_REGEX.containsMatchIn(rawLine)
          val score = keywordScore + if (hasCurrency) 10 else 0
          if (score > bestScore || (score == bestScore && candidate > (bestAmount ?: 0.0))) {
            bestScore = score
            bestAmount = candidate
          }
        }
      }
    }

    if (bestAmount != null) return bestAmount

    // Fallback 1: explicit DH / MAD amount anywhere on receipt (take largest reasonable)
    val currencyCandidates =
      lines
        .filterNot { IGNORE_AMOUNT_KEYWORDS.containsMatchIn(normalize(it)) }
        .flatMap { line ->
          CURRENCY_HINT_REGEX.findAll(line).mapNotNull { match ->
            parseNumber(match.groupValues[1])?.takeIf { it in 0.5..50000.0 }
          }
        }
    if (currencyCandidates.isNotEmpty()) {
      return currencyCandidates.maxOrNull()
    }

    // Fallback 2: largest decimal amount XX.XX / XX,XX outside ignored/date lines
    val decimalCandidates =
      lines
        .filterNot { IGNORE_AMOUNT_KEYWORDS.containsMatchIn(normalize(it)) }
        .flatMap { line -> extractCandidateNumbersFromLine(line, requireDecimalOrCurrency = true) }
        .filter { it in 0.5..50000.0 }

    return decimalCandidates.maxOrNull()
  }

  fun extractDateIso(rawText: String): String? {
    // 1. YYYY-MM-DD or YYYY/MM/DD
    DATE_YMD_REGEX.find(rawText)?.let { match ->
      val year = match.groupValues[1].toIntOrNull()
      val month = match.groupValues[2].toIntOrNull()
      val day = match.groupValues[3].toIntOrNull()
      buildValidatedIsoDate(year, month, day)?.let { return it }
    }

    // 2. DD/MM/YYYY or DD-MM-YYYY or DD.MM.YY
    DATE_DMY_REGEX.findAll(rawText).forEach { match ->
      val day = match.groupValues[1].toIntOrNull()
      val month = match.groupValues[2].toIntOrNull()
      val rawYear = match.groupValues[3].toIntOrNull()
      val year =
        when {
          rawYear == null -> null
          rawYear in 20..99 -> 2000 + rawYear
          else -> rawYear
        }
      buildValidatedIsoDate(year, month, day)?.let { return it }
    }

    // 3. French month label: e.g., "28 nov. 2026"
    val normalizedText = normalize(rawText)
    DATE_FRENCH_TEXT_REGEX.findAll(normalizedText).forEach { match ->
      val day = match.groupValues[1].toIntOrNull()
      val monthWord = match.groupValues[2]
      val year = match.groupValues[3].toIntOrNull()
      val month = FRENCH_MONTHS[monthWord]
      buildValidatedIsoDate(year, month, day)?.let { return it }
    }

    return null
  }

  private fun extractMerchantTitle(lines: List<String>): String? {
    val noisePattern =
      Regex("\\b(ticket|recu|facture|caisse|bienvenue|merci|client|date|heure|tel|gsm|fax|ice|rc|if|patente|tva|total|article|qte|prix|montant|espece|carte)\\b")
    for (line in lines.take(5)) {
      val clean = line.replace(Regex("[^\\p{L}\\p{N}\\s&'\\-.]"), " ").replace(Regex("\\s+"), " ").trim()
      val norm = normalize(clean)
      val letterCount = clean.count { it.isLetter() }
      if (clean.length in 3..38 && letterCount >= 3 && !noisePattern.containsMatchIn(norm)) {
        return clean.take(32)
      }
    }
    return null
  }

  private fun inferCategory(rawText: String): CategorieDepense? {
    val norm = normalize(rawText)
    return when {
      Regex("\\b(pharmacie|para|clinique|medicament|ordonnance|laboratoire|sante)\\b").containsMatchIn(norm) ->
        CategorieDepense.SANTE
      Regex("\\b(oncf|tram|tramway|bus|taxi|uber|indrive|careem|carburant|station|shell|afriquia|totalenergies|peage)\\b").containsMatchIn(norm) ->
        CategorieDepense.TRANSPORT
      Regex("\\b(librairie|papeterie|copie|polycop|impression|imprimerie|universit|faculte|livre|cahier)\\b").containsMatchIn(norm) ->
        CategorieDepense.ETUDES
      Regex("\\b(iam|maroc telecom|orange|inwi|lydec|redal|radeema|amend|electricite|eau|wifi|fibre)\\b").containsMatchIn(norm) ->
        CategorieDepense.FACTURES
      Regex("\\b(cinema|megarama|theatre|gaming|billard|bowling|cafe concert)\\b").containsMatchIn(norm) ->
        CategorieDepense.LOISIRS
      Regex("\\b(marjane|carrefour|acima|bim|atacadao|kazyon|supermarche|epicerie|boulangerie|patisserie|cafe|cafeteria|resto|restaurant|tacos|burger|pizza|snack|sandwich)\\b").containsMatchIn(norm) ->
        CategorieDepense.ALIMENTATION
      else -> null
    }
  }

  private fun extractCandidateNumbersFromLine(
    line: String,
    requireDecimalOrCurrency: Boolean,
  ): List<Double> {
    // Strip date fragments so DD/MM/YYYY or DD.MM.YYYY don't pollute amounts
    val withoutDates =
      line
        .replace(DATE_DMY_REGEX, " ")
        .replace(DATE_YMD_REGEX, " ")

    val currencyHits =
      CURRENCY_HINT_REGEX.findAll(withoutDates)
        .mapNotNull { parseNumber(it.groupValues[1]) }
        .toList()
    if (currencyHits.isNotEmpty()) return currencyHits

    val decimalHits =
      DECIMAL_AMOUNT_REGEX.findAll(withoutDates)
        .mapNotNull { parseNumber(it.groupValues[1]) }
        .toList()
    if (decimalHits.isNotEmpty() || requireDecimalOrCurrency) return decimalHits

    return FLEX_AMOUNT_REGEX.findAll(withoutDates)
      .mapNotNull { parseNumber(it.groupValues[1]) }
      .toList()
  }

  private fun parseNumber(raw: String): Double? {
    val cleaned =
      raw
        .replace(" ", "")
        .replace("\u00A0", "")
        .replace(',', '.')
    return cleaned.toDoubleOrNull()
  }

  private fun buildValidatedIsoDate(year: Int?, month: Int?, day: Int?): String? {
    if (year == null || month == null || day == null) return null
    if (year !in 2020..2035 || month !in 1..12 || day !in 1..31) return null
    val maxDay =
      when (month) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
      }
    if (day > maxDay) return null
    return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
  }

  private fun normalize(input: String): String {
    val decomposed = Normalizer.normalize(input.lowercase(Locale.FRENCH), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
  }
}
