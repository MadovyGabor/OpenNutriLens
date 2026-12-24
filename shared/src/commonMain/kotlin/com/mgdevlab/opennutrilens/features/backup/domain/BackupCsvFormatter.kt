package com.mgdevlab.opennutrilens.features.backup.domain

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

/**
 * Formats meals, meal items, and water logs into an Excel-compatible RFC 4180 CSV file
 * prefixed with a UTF-8 BOM and CRLF line endings.
 */
class BackupCsvFormatter {

    fun formatToBytes(
        payload: BackupPayloadV1,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): ByteArray {
        val csvText = formatToString(payload, timeZone)
        return UTF8_BOM_BYTES + csvText.encodeToByteArray()
    }

    fun formatToString(
        payload: BackupPayloadV1,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): String {
        val entries = buildList {
            payload.data.loggedMeals.forEach { meal ->
                add(CsvTimelineEntry.Meal(meal.localDate, meal.loggedAtEpochMs, meal))
            }
            payload.data.waterLogs.forEach { water ->
                add(CsvTimelineEntry.Water(water.localDate, water.loggedAtEpochMs, water))
            }
        }.sortedWith(compareBy({ it.localDate }, { it.loggedAtEpochMs }))

        return buildString {
            append(HEADER)
            append(CRLF)

            entries.forEach { entry ->
                when (entry) {
                    is CsvTimelineEntry.Meal -> {
                        val meal = entry.meal
                        val time = formatTime(meal.loggedAtEpochMs, timeZone)
                        appendRow(
                            "MEAL",
                            meal.localDate,
                            time,
                            meal.mealSlot,
                            escapeText(meal.name),
                            meal.source,
                            formatNumber(meal.totalGrams),
                            formatNumber(meal.totalCaloriesKcal),
                            formatNumber(meal.totalProteinG),
                            formatNumber(meal.totalCarbsG),
                            formatNumber(meal.totalFatG),
                            "",
                            "false",
                            meal.isReadOnly.toString(),
                            escapeText(meal.externalSourceApp.orEmpty()),
                            "",
                            meal.uuid,
                        )
                        meal.items.sortedBy { it.sortOrder }.forEach { item ->
                            appendRow(
                                "MEAL_ITEM",
                                meal.localDate,
                                time,
                                meal.mealSlot,
                                escapeText(item.name),
                                meal.source,
                                formatNumber(item.grams),
                                formatNumber(item.caloriesKcal),
                                formatNumber(item.proteinG),
                                formatNumber(item.carbsG),
                                formatNumber(item.fatG),
                                "",
                                item.isHiddenFat.toString(),
                                meal.isReadOnly.toString(),
                                escapeText(meal.externalSourceApp.orEmpty()),
                                meal.uuid,
                                item.uuid,
                            )
                        }
                    }

                    is CsvTimelineEntry.Water -> {
                        val water = entry.water
                        val time = formatTime(water.loggedAtEpochMs, timeZone)
                        val source = if (water.isReadOnly || water.healthConnectRecordId != null) {
                            "HEALTH_CONNECT"
                        } else {
                            "MANUAL"
                        }
                        appendRow(
                            "WATER",
                            water.localDate,
                            time,
                            "",
                            "",
                            source,
                            "",
                            "",
                            "",
                            "",
                            "",
                            water.amountMl.toString(),
                            "false",
                            water.isReadOnly.toString(),
                            escapeText(water.externalSourceApp.orEmpty()),
                            "",
                            water.uuid,
                        )
                    }
                }
            }
        }
    }

    private fun StringBuilder.appendRow(vararg columns: String) {
        columns.forEachIndexed { index, value ->
            if (index > 0) append(',')
            append(escapeCsvField(value))
        }
        append(CRLF)
    }

    private fun escapeText(raw: String): String {
        val trimmed = raw.trimStart()
        val startsWithFormula = trimmed.startsWith("=") ||
            trimmed.startsWith("+") ||
            trimmed.startsWith("@") ||
            (trimmed.startsWith("-") && trimmed.toDoubleOrNull() == null)
        return if (startsWithFormula) "'$raw" else raw
    }

    private fun escapeCsvField(field: String): String {
        val needsQuoting = field.contains(',') ||
            field.contains('"') ||
            field.contains('\n') ||
            field.contains('\r')
        if (!needsQuoting) return field
        return "\"" + field.replace("\"", "\"\"") + "\""
    }

    private fun formatTime(epochMs: Long, timeZone: TimeZone): String {
        val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(timeZone)
        val hh = dt.hour.toString().padStart(2, '0')
        val mm = dt.minute.toString().padStart(2, '0')
        return "$hh:$mm"
    }

    private fun formatNumber(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }

    private sealed interface CsvTimelineEntry {
        val localDate: String
        val loggedAtEpochMs: Long

        data class Meal(
            override val localDate: String,
            override val loggedAtEpochMs: Long,
            val meal: BackupLoggedMeal,
        ) : CsvTimelineEntry

        data class Water(
            override val localDate: String,
            override val loggedAtEpochMs: Long,
            val water: BackupWaterLog,
        ) : CsvTimelineEntry
    }

    companion object {
        const val CRLF: String = "\r\n"
        const val HEADER: String =
            "type,date,time,meal_slot,name,source,grams,calories_kcal,protein_g,carbs_g,fat_g,water_ml,is_hidden_fat,is_read_only,external_source_app,parent_uuid,uuid"
        val UTF8_BOM_BYTES: ByteArray = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    }
}
