package com.distasilucas.cryptobalancetracker.model

/**
 * Predefined historical ranges and the target number of evenly sampled balance dates.
 */
enum class DateRange(
    val days: Int?,
    val targetPoints: Int,
) {
    LAST_DAY(1, 2),
    THREE_DAYS(3, 3),
    ONE_WEEK(7, 7),
    ONE_MONTH(30, 10),
    THREE_MONTHS(90, 12),
    SIX_MONTHS(180, 15),
    ONE_YEAR(365, 20),
    ALL(null, 20),
}
