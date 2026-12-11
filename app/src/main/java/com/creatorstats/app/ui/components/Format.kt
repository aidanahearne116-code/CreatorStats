package com.creatorstats.app.ui.components

import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

/** 1234 -> 1.23K, 4_820_000 -> 4.82M, 12_300_000 -> 12.3M, 3_450_000_000 -> 3.45B */
fun formatCount(n: Long): String {
    val v = n.toDouble()
    return when {
        n >= 10_000_000_000 -> trim(v / 1_000_000_000, 1) + "B"
        n >= 1_000_000_000 -> trim(v / 1_000_000_000, 2) + "B"
        n >= 10_000_000 -> trim(v / 1_000_000, 1) + "M"
        n >= 1_000_000 -> trim(v / 1_000_000, 2) + "M"
        n >= 10_000 -> trim(v / 1_000, 1) + "K"
        n >= 1_000 -> trim(v / 1_000, 2) + "K"
        else -> n.toString()
    }
}

private fun trim(v: Double, decimals: Int): String {
    val s = String.format(Locale.US, "%.${decimals}f", v)
    return if (s.contains('.')) s.trimEnd('0').trimEnd('.') else s
}

fun formatFull(n: Long): String = NumberFormat.getIntegerInstance().format(n)

fun formatDelta(n: Long): String = (if (n >= 0) "+" else "-") + formatCount(kotlin.math.abs(n))

fun relativeTime(epochMs: Long, now: Long = System.currentTimeMillis()): String {
    if (epochMs <= 0) return ""
    val minutes = (now - epochMs) / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 30 -> "${days}d ago"
        days < 365 -> "${days / 30}mo ago"
        else -> "${days / 365}y ago"
    }
}

fun formatDate(epochMs: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(epochMs))

fun formatShortDate(epochMs: Long): String =
    java.text.SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(epochMs))
