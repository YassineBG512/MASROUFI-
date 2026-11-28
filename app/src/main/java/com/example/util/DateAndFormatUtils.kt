package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
  private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  private val displayShortFormat = SimpleDateFormat("dd MMM", Locale.FRENCH)
  private val monthTitleFormat = SimpleDateFormat("MMMM yyyy", Locale.FRENCH)
  private val shortMonthFormat = SimpleDateFormat("MMM", Locale.FRENCH)
  private val shortDayFormat = SimpleDateFormat("EEE", Locale.FRENCH)

  fun todayIso(): String = isoFormat.format(Date())

  fun yesterdayIso(): String = daysAgoIso(1)

  fun daysAgoIso(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -days)
    return isoFormat.format(cal.time)
  }

  fun monthsAgoIso(months: Int, dayOfMonth: Int = 10): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.MONTH, -months)
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    cal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
    return isoFormat.format(cal.time)
  }

  fun currentMonthYearLabel(): String {
    val raw = monthTitleFormat.format(Date())
    return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.FRENCH) else it.toString() }
  }

  fun currentYearMonthPrefix(): String = todayIso().substring(0, 7)

  fun currentDayOfMonth(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

  fun daysInCurrentMonth(): Int = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)

  fun formatDisplayDate(isoDate: String): String {
    val today = todayIso()
    val yesterday = yesterdayIso()
    return when (isoDate) {
      today -> "Aujourd'hui"
      yesterday -> "Hier"
      else -> {
        val parsed = runCatching { isoFormat.parse(isoDate) }.getOrNull()
        if (parsed != null) displayShortFormat.format(parsed) else isoDate
      }
    }
  }

  fun shortDayLabel(isoDate: String): String {
    val parsed = runCatching { isoFormat.parse(isoDate) }.getOrNull() ?: return ""
    return shortDayFormat.format(parsed).replace(".", "").take(3).replaceFirstChar {
      it.uppercase(Locale.FRENCH)
    }
  }

  fun monthLabelFromYearMonth(yearMonth: String): String {
    val parsed = runCatching { isoFormat.parse("$yearMonth-01") }.getOrNull() ?: return yearMonth
    return shortMonthFormat.format(parsed).replace(".", "").take(4).replaceFirstChar {
      it.uppercase(Locale.FRENCH)
    }
  }

  fun yearMonthOffset(monthsBack: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.MONTH, -monthsBack)
    return isoFormat.format(cal.time).substring(0, 7)
  }
}

object FormatUtils {
  private val frenchSymbols =
    DecimalFormatSymbols(Locale.FRENCH).apply {
      groupingSeparator = ' '
      decimalSeparator = ','
    }
  private val decimalFormat = DecimalFormat("#,##0.00", frenchSymbols)
  private val wholeFormat = DecimalFormat("#,##0", frenchSymbols)

  fun formatDh(amount: Double, showDecimals: Boolean = true): String {
    val formatted =
      if (showDecimals && (amount % 1.0 != 0.0)) {
        decimalFormat.format(amount)
      } else if (showDecimals) {
        decimalFormat.format(amount)
      } else {
        wholeFormat.format(amount)
      }
    return "$formatted DH"
  }

  fun formatDhCompact(amount: Double): String {
    val hasFraction = kotlin.math.abs(amount % 1.0) > 0.001
    val formatted = if (hasFraction) decimalFormat.format(amount) else wholeFormat.format(amount)
    return "$formatted DH"
  }
}
