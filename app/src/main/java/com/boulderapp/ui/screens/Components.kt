package com.boulderapp.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val FARBEN = listOf("Rot", "Orange", "Gelb", "Grün", "Blau", "Lila", "Pink", "Schwarz", "Weiß", "Grau")

val GRAD_VORSCHLAEGE = listOf(
    "4", "5A", "5B", "5C",
    "6A", "6A+", "6B", "6B+", "6C", "6C+",
    "7A", "7A+", "7B", "7B+", "7C", "7C+",
    "8A", "8A+", "8B", "8B+", "8C", "8C+"
)

val TAG_VORSCHLAEGE = listOf(
    "dynamo", "kraft", "technik", "fingerkraft", "slab",
    "überhang", "dach", "koordination", "ausdauer", "heelhook"
)

fun farbeZuColor(name: String): Color = when (name.trim().lowercase()) {
    "rot" -> Color(0xFFE53935)
    "orange" -> Color(0xFFFB8C00)
    "gelb" -> Color(0xFFFDD835)
    "grün" -> Color(0xFF43A047)
    "blau" -> Color(0xFF1E88E5)
    "lila" -> Color(0xFF8E24AA)
    "pink" -> Color(0xFFD81B60)
    "schwarz" -> Color(0xFF212121)
    "weiß" -> Color(0xFFFFFFFF)
    "grau" -> Color(0xFF757575)
    else -> Color(0xFF9E9E9E)
}

fun formatDatum(ts: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY).format(Date(ts))

// Tag des DatePickers übernehmen, Uhrzeit des alten Zeitpunkts behalten
fun datumTagWechseln(alt: Long, neuerTagMillis: Long): Long {
    val altCal = Calendar.getInstance().apply { timeInMillis = alt }
    val neuCal = Calendar.getInstance().apply { timeInMillis = neuerTagMillis }
    altCal.set(Calendar.YEAR, neuCal.get(Calendar.YEAR))
    altCal.set(Calendar.MONTH, neuCal.get(Calendar.MONTH))
    altCal.set(Calendar.DAY_OF_MONTH, neuCal.get(Calendar.DAY_OF_MONTH))
    return altCal.timeInMillis
}

@Composable
fun ConfirmLoeschenDialog(
    titel: String,
    text: String,
    confirmText: String = "Löschen",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titel) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}
