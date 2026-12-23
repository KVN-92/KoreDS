package com.example.feature.home

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Immutable
data class CalendarDayCell(
    val dateIso: String,
    val dayOfMonth: Int,
    val inCurrentMonth: Boolean,
    val isToday: Boolean
)

/**
 * Pure date/grid helpers for the Home mini calendar + opt-in read-only Android Calendar provider sync.
 */
object HomeCalendarService {

    fun todayIso(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMs))
    }

    fun currentYearMonth(nowMs: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun shiftYearMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun monthTitle(year: Int, month1Based: Int, locale: Locale = Locale.getDefault()): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
    }

    fun formatShortDateLabel(dateIso: String, locale: Locale = Locale.getDefault()): String {
        return runCatching {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("EEE, MMM d", locale)
            val parsed = inFmt.parse(dateIso) ?: return@runCatching dateIso
            outFmt.format(parsed)
        }.getOrDefault(dateIso)
    }

    fun weekdayHeaders(startWeekOnMonday: Boolean): List<String> =
        if (startWeekOnMonday) listOf("M", "T", "W", "T", "F", "S", "S")
        else listOf("S", "M", "T", "W", "T", "F", "S")

    /**
     * Generates a clean 5- or 6-row (35 or 42 cell) calendar month grid respecting Sunday/Monday start.
     */
    fun buildMonthGridDays(
        year: Int,
        month1Based: Int,
        startWeekOnMonday: Boolean,
        todayIso: String = todayIso()
    ): List<CalendarDayCell> {
        val firstDay = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = firstDay.get(Calendar.DAY_OF_WEEK) // Sunday = 1 .. Saturday = 7
        val leadingBlanks = if (startWeekOnMonday) {
            // Monday (2) -> 0, Tuesday (3) -> 1, ..., Sunday (1) -> 6
            (firstDow + 5) % 7
        } else {
            // Sunday (1) -> 0, Monday (2) -> 1, ..., Saturday (7) -> 6
            firstDow - 1
        }

        val totalCells = if (leadingBlanks + daysInMonth <= 35) 35 else 42
        val cursor = (firstDay.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -leadingBlanks)
        }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        return (0 until totalCells).map {
            val iso = isoFmt.format(cursor.time)
            val cell = CalendarDayCell(
                dateIso = iso,
                dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                inCurrentMonth = cursor.get(Calendar.MONTH) == (month1Based - 1),
                isToday = iso == todayIso
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            cell
        }
    }

    fun hasCalendarPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Reads upcoming Android Calendar events for the next [daysAhead] days (read-only).
     * Returns an empty list gracefully if permission is absent or device has no calendars.
     */
    suspend fun readUpcomingAndroidEvents(
        context: Context,
        daysAhead: Int = 14
    ): List<DeviceCalendarEvent> = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission(context)) return@withContext emptyList()
        runCatching {
            val startCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = startCal.timeInMillis
            val endMs = startMs + daysAhead.coerceIn(1, 31) * 24L * 60L * 60L * 1000L

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMs)
            ContentUris.appendId(builder, endMs)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY
            )
            val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
            val out = mutableListOf<DeviceCalendarEvent>()

            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                while (cursor.moveToNext() && out.size < 30) {
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx)?.trim().orEmpty() else ""
                    if (title.isBlank()) continue
                    val eventId = if (idIdx >= 0) cursor.getLong(idIdx) else out.size.toLong()
                    val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else startMs
                    val allDay = if (allDayIdx >= 0) cursor.getInt(allDayIdx) != 0 else false
                    val beginDate = Date(begin)
                    out += DeviceCalendarEvent(
                        id = eventId,
                        title = title,
                        dateIso = isoFmt.format(beginDate),
                        timeLabel = if (allDay) "All day" else timeFmt.format(beginDate),
                        isAllDay = allDay
                    )
                }
            }
            out
        }.getOrDefault(emptyList())
    }
}
