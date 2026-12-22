package com.example.feature.gamecompanion

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

enum class SpeedrunExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String,
    val description: String
) {
    LSS(
        extension = "lss",
        mimeType = "application/xml",
        label = "LiveSplit (.lss)",
        description = "LiveSplit XML v1.7+ compatible with desktop LiveSplit"
    ),
    JSON(
        extension = "json",
        mimeType = "application/json",
        label = "JSON Backup (.json)",
        description = "Exact structured schema for backup & app sharing"
    ),
    CSV(
        extension = "csv",
        mimeType = "text/csv",
        label = "Spreadsheet (.csv)",
        description = "5-column table for Excel, Google Sheets & analysis"
    )
}

@Immutable
data class SpeedrunImportPreview(
    val format: SpeedrunExportFormat,
    val fileName: String,
    val runData: SpeedrunRunData
)

/**
 * Pure Kotlin bidirectional parser & serializer for LiveSplit (.lss XML v1.7+),
 * structured JSON (.json), and spreadsheet CSV (.csv) split files.
 * Zero external library dependencies and 100% deterministic across JVM tests & Android.
 */
object SpeedrunFileCodec {

    // ── Format Detection & Unified Import / Export ──

    fun detectFormat(fileName: String?, rawContent: String): SpeedrunExportFormat {
        val ext = fileName?.substringAfterLast('.', "")?.trim()?.lowercase(Locale.US)
        when (ext) {
            "lss", "xml" -> return SpeedrunExportFormat.LSS
            "json" -> return SpeedrunExportFormat.JSON
            "csv" -> return SpeedrunExportFormat.CSV
        }
        val trimmed = rawContent.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        return when {
            trimmed.startsWith("<") -> SpeedrunExportFormat.LSS
            trimmed.startsWith("{") || trimmed.startsWith("[") -> SpeedrunExportFormat.JSON
            else -> SpeedrunExportFormat.CSV
        }
    }

    fun parseImport(
        rawContent: String,
        fileName: String? = null,
        fallbackGameName: String = ""
    ): Result<SpeedrunImportPreview> = runCatching {
        val format = detectFormat(fileName, rawContent)
        val parsed = when (format) {
            SpeedrunExportFormat.LSS -> parseLssXml(rawContent, fallbackGameName)
            SpeedrunExportFormat.JSON -> parseJson(rawContent, fallbackGameName)
            SpeedrunExportFormat.CSV -> parseCsv(rawContent, fallbackGameName)
        }
        require(parsed.segments.isNotEmpty()) {
            "No segments found in ${fileName ?: format.label}."
        }
        SpeedrunImportPreview(
            format = format,
            fileName = fileName?.ifBlank { "splits.${format.extension}" } ?: "splits.${format.extension}",
            runData = parsed
        )
    }

    fun serializeExport(
        runData: SpeedrunRunData,
        format: SpeedrunExportFormat,
        liveRecordedSplits: List<SpeedrunRecordedSplit> = emptyList()
    ): String {
        val recordedById = liveRecordedSplits.associateBy { it.splitId }
        val enrichedSegments = runData.segments.map { seg ->
            val live = recordedById[seg.id]
            seg.copy(currentSplitTimeMs = live?.cumulativeMs ?: seg.currentSplitTimeMs)
        }
        val enrichedRun = runData.copy(segments = enrichedSegments)
        return when (format) {
            SpeedrunExportFormat.LSS -> serializeLssXml(enrichedRun)
            SpeedrunExportFormat.JSON -> serializeJson(enrichedRun)
            SpeedrunExportFormat.CSV -> serializeCsv(enrichedRun, recordedById)
        }
    }

    fun suggestedFileName(runData: SpeedrunRunData, format: SpeedrunExportFormat): String {
        val safeGame = runData.gameName.ifBlank { "KoreDS_Speedrun" }
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "KoreDS_Speedrun" }
        val safeCat = runData.categoryName.ifBlank { "Any" }
            .replace("%", "Pct")
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(20)
        return if (safeCat.isNotBlank()) "${safeGame}_${safeCat}.${format.extension}"
        else "${safeGame}.${format.extension}"
    }

    // ── LiveSplit Time Format: HH:MM:SS.mmmmmmm (7-digit 100ns ticks) ──

    fun formatLiveSplitRealTime(ms: Long): String {
        val sign = if (ms < 0L) "-" else ""
        val absMs = abs(ms)
        val totalSeconds = absMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val remMs = absMs % 1000L
        val sevenDigitFrac = remMs * 10_000L // milliseconds -> 100-nanosecond ticks
        return String.format(
            Locale.US,
            "%s%02d:%02d:%02d.%07d",
            sign,
            hours,
            minutes,
            seconds,
            sevenDigitFrac
        )
    }

    fun parseLiveSplitRealTime(raw: String?): Long? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val isNegative = trimmed.startsWith("-")
        val unsigned = if (isNegative || trimmed.startsWith("+")) trimmed.substring(1).trim() else trimmed
        if (unsigned.isEmpty()) return null

        // Optional leading days ("d.HH:MM:SS.mmmmmmm")
        val daySplit = unsigned.split('.', limit = 2)
        val hasDayPrefix = daySplit.size == 2 && !daySplit[0].contains(':') && daySplit[1].contains(':')
        val days = if (hasDayPrefix) daySplit[0].toLongOrNull() ?: return null else 0L
        val hmsPart = if (hasDayPrefix) daySplit[1] else unsigned

        val parts = hmsPart.split(':')
        if (parts.size !in 2..3) {
            return SpeedrunEngine.parseFlexibleTimeMs(trimmed, allowNegative = true)
        }
        val hours: Long
        val minutes: Long
        val secToken: String
        if (parts.size == 3) {
            hours = parts[0].toLongOrNull() ?: return null
            minutes = parts[1].toLongOrNull() ?: return null
            secToken = parts[2]
        } else {
            hours = 0L
            minutes = parts[0].toLongOrNull() ?: return null
            secToken = parts[1]
        }
        val secFrac = secToken.split('.', limit = 2)
        val seconds = secFrac[0].toLongOrNull() ?: return null
        val millis = if (secFrac.size == 2) {
            val digits = secFrac[1].filter { it.isDigit() }
            if (digits.isEmpty()) 0L
            else {
                // Round 7-digit ticks cleanly to nearest ms
                val padded = digits.take(7).padEnd(7, '0').toLongOrNull() ?: return null
                (padded + 5_000L) / 10_000L
            }
        } else {
            0L
        }
        val totalMs = (((days * 24L + hours) * 3600L) + (minutes * 60L) + seconds) * 1000L + millis
        return if (isNegative) -totalMs else totalMs
    }

    // ── 1. LiveSplit XML (.lss v1.7+) Serializer & Parser ──

    fun serializeLssXml(runData: SpeedrunRunData): String {
        val sb = StringBuilder(2048)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<Run version=\"1.7.0\">\n")
        sb.append("  <GameIcon />\n")
        sb.append("  <GameName>").append(xmlEscape(runData.gameName)).append("</GameName>\n")
        sb.append("  <CategoryName>").append(xmlEscape(runData.categoryName.ifBlank { "Any%" })).append("</CategoryName>\n")
        sb.append("  <Metadata>\n")
        sb.append("    <Run id=\"\" />\n")
        sb.append("    <Platform usesEmulator=\"True\" />\n")
        sb.append("    <Region />\n")
        sb.append("    <Variables />\n")
        sb.append("  </Metadata>\n")
        sb.append("  <Offset>").append(formatLiveSplitRealTime(runData.offsetMs)).append("</Offset>\n")
        sb.append("  <AttemptCount>").append(runData.attemptCount.coerceAtLeast(0)).append("</AttemptCount>\n")
        sb.append("  <AttemptHistory />\n")
        sb.append("  <Segments>\n")
        for (segment in runData.segments) {
            sb.append("    <Segment>\n")
            sb.append("      <Name>").append(xmlEscape(segment.name)).append("</Name>\n")
            sb.append("      <Icon />\n")
            sb.append("      <SplitTimes>\n")
            if (segment.pbSplitTimeMs != null) {
                sb.append("        <SplitTime name=\"Personal Best\">\n")
                sb.append("          <RealTime>").append(formatLiveSplitRealTime(segment.pbSplitTimeMs)).append("</RealTime>\n")
                sb.append("        </SplitTime>\n")
            } else {
                sb.append("        <SplitTime name=\"Personal Best\" />\n")
            }
            sb.append("      </SplitTimes>\n")
            if (segment.bestSegmentMs != null) {
                sb.append("      <BestSegmentTime>\n")
                sb.append("        <RealTime>").append(formatLiveSplitRealTime(segment.bestSegmentMs)).append("</RealTime>\n")
                sb.append("      </BestSegmentTime>\n")
            } else {
                sb.append("      <BestSegmentTime />\n")
            }
            if (segment.segmentHistory.isNotEmpty()) {
                sb.append("      <SegmentHistory>\n")
                for (entry in segment.segmentHistory) {
                    if (entry.timeMs != null) {
                        sb.append("        <Time id=\"").append(entry.attemptId).append("\">\n")
                        sb.append("          <RealTime>").append(formatLiveSplitRealTime(entry.timeMs)).append("</RealTime>\n")
                        sb.append("        </Time>\n")
                    } else {
                        sb.append("        <Time id=\"").append(entry.attemptId).append("\" />\n")
                    }
                }
                sb.append("      </SegmentHistory>\n")
            } else {
                sb.append("      <SegmentHistory />\n")
            }
            sb.append("    </Segment>\n")
        }
        sb.append("  </Segments>\n")
        sb.append("  <AutoSplitterSettings />\n")
        sb.append("</Run>\n")
        return sb.toString()
    }

    fun parseLssXml(rawXml: String, fallbackGameName: String = ""): SpeedrunRunData {
        val cleaned = rawXml.trimStart('\uFEFF')
        require(cleaned.contains("<Run", ignoreCase = true)) {
            "File is not a valid LiveSplit (.lss) XML document."
        }
        val gameName = extractSimpleTag(cleaned, "GameName")?.let(::xmlUnescape).orEmpty()
            .ifBlank { fallbackGameName }
        val categoryName = extractSimpleTag(cleaned, "CategoryName")?.let(::xmlUnescape).orEmpty()
            .ifBlank { "Any%" }
        val attemptCount = extractSimpleTag(cleaned, "AttemptCount")?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val offsetMs = extractSimpleTag(cleaned, "Offset")?.let(::parseLiveSplitRealTime) ?: 0L

        val segmentsBlock = extractTagInner(cleaned, "Segments") ?: cleaned
        val segmentRegex = Regex("<Segment\\b[^>]*>([\\s\\S]*?)</Segment>", RegexOption.IGNORE_CASE)
        val segments = segmentRegex.findAll(segmentsBlock).mapIndexedNotNull { idx, match ->
            val segBody = match.groupValues[1]
            val name = extractSimpleTag(segBody, "Name")?.let(::xmlUnescape)?.trim()
                ?.ifBlank { "Segment ${idx + 1}" } ?: "Segment ${idx + 1}"

            // Find <SplitTime name="Personal Best"> ... <RealTime>...</RealTime> ... </SplitTime>
            val splitTimesBlock = extractTagInner(segBody, "SplitTimes").orEmpty()
            val pbSplitRegex = Regex(
                "<SplitTime\\b[^>]*name\\s*=\\s*\"Personal Best\"[^>]*>([\\s\\S]*?)</SplitTime>",
                RegexOption.IGNORE_CASE
            )
            val pbInner = pbSplitRegex.find(splitTimesBlock)?.groupValues?.getOrNull(1)
            val pbMs = pbInner?.let { extractSimpleTag(it, "RealTime") }?.let(::parseLiveSplitRealTime)

            val bestSegInner = extractTagInner(segBody, "BestSegmentTime")
            val bestSegMs = bestSegInner?.let { extractSimpleTag(it, "RealTime") }?.let(::parseLiveSplitRealTime)

            val historyBlock = extractTagInner(segBody, "SegmentHistory").orEmpty()
            val historyRegex = Regex(
                "<Time\\b[^>]*id\\s*=\\s*\"(-?\\d+)\"[^>]*>(?:([\\s\\S]*?)</Time>)?",
                RegexOption.IGNORE_CASE
            )
            val historyEntries = historyRegex.findAll(historyBlock).mapNotNull { hMatch ->
                val id = hMatch.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                val inner = hMatch.groupValues.getOrNull(2).orEmpty()
                val realTime = extractSimpleTag(inner, "RealTime")?.let(::parseLiveSplitRealTime)
                SpeedrunSegmentHistoryEntry(attemptId = id, timeMs = realTime)
            }.toList()

            SpeedrunSplit(
                id = UUID.randomUUID().toString(),
                name = name,
                bestSegmentMs = bestSegMs,
                pbSplitTimeMs = pbMs,
                currentSplitTimeMs = null,
                segmentHistory = historyEntries
            )
        }.toList()

        return SpeedrunRunData(
            gameName = gameName,
            categoryName = categoryName,
            attemptCount = attemptCount,
            offsetMs = offsetMs,
            segments = segments
        )
    }

    // ── 2. Exact-Schema JSON (.json) Serializer & Parser ──

    fun serializeJson(runData: SpeedrunRunData): String {
        val root = JSONObject()
        root.put("schemaVersion", "1.7")
        root.put("gameName", runData.gameName)
        root.put("categoryName", runData.categoryName.ifBlank { "Any%" })
        root.put("attemptCount", runData.attemptCount.coerceAtLeast(0))
        root.put("offset", runData.offsetMs)
        root.put("offsetFormatted", formatLiveSplitRealTime(runData.offsetMs))

        val segsArray = JSONArray()
        for (seg in runData.segments) {
            val obj = JSONObject()
            obj.put("id", seg.id.ifBlank { UUID.randomUUID().toString() })
            obj.put("name", seg.name)
            obj.put("personalBestTime", seg.pbSplitTimeMs ?: JSONObject.NULL)
            obj.put("bestSegmentTime", seg.bestSegmentMs ?: JSONObject.NULL)
            obj.put("currentSplitTime", seg.currentSplitTimeMs ?: JSONObject.NULL)
            val histArr = JSONArray()
            for (h in seg.segmentHistory) {
                val hObj = JSONObject()
                hObj.put("attemptId", h.attemptId)
                hObj.put("time", h.timeMs ?: JSONObject.NULL)
                histArr.put(hObj)
            }
            obj.put("segmentHistory", histArr)
            segsArray.put(obj)
        }
        root.put("segments", segsArray)
        return root.toString(2)
    }

    fun parseJson(rawJson: String, fallbackGameName: String = ""): SpeedrunRunData {
        val cleaned = rawJson.trimStart('\uFEFF').trim()
        val root = JSONObject(cleaned)
        val gameName = root.optString("gameName", "").trim().ifBlank { fallbackGameName }
        val categoryName = root.optString("categoryName", "Any%").trim().ifBlank { "Any%" }
        val attemptCount = root.optInt("attemptCount", 0).coerceAtLeast(0)
        val offsetMs = when {
            root.has("offset") && !root.isNull("offset") -> parseJsonTimeField(root.get("offset"), allowNegative = true) ?: 0L
            root.has("offsetMs") && !root.isNull("offsetMs") -> root.optLong("offsetMs", 0L)
            else -> 0L
        }

        val segsArray = root.optJSONArray("segments") ?: JSONArray()
        val segments = buildList {
            for (i in 0 until segsArray.length()) {
                val obj = segsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().ifBlank { "Segment ${i + 1}" }
                val id = obj.optString("id", "").trim().ifBlank { UUID.randomUUID().toString() }
                val pbMs = readOptionalTime(obj, "personalBestTime", "pbSplitTimeMs")
                val bestSegMs = readOptionalTime(obj, "bestSegmentTime", "bestSegmentMs")
                val currentMs = readOptionalTime(obj, "currentSplitTime", "currentSplitTimeMs")

                val histArr = obj.optJSONArray("segmentHistory")
                val history = buildList {
                    if (histArr != null) {
                        for (j in 0 until histArr.length()) {
                            val hObj = histArr.optJSONObject(j) ?: continue
                            val aId = hObj.optInt("attemptId", j + 1)
                            val tMs = readOptionalTime(hObj, "time", "timeMs")
                            add(SpeedrunSegmentHistoryEntry(attemptId = aId, timeMs = tMs))
                        }
                    }
                }
                add(
                    SpeedrunSplit(
                        id = id,
                        name = name,
                        bestSegmentMs = bestSegMs,
                        pbSplitTimeMs = pbMs,
                        currentSplitTimeMs = currentMs,
                        segmentHistory = history
                    )
                )
            }
        }
        return SpeedrunRunData(
            gameName = gameName,
            categoryName = categoryName,
            attemptCount = attemptCount,
            offsetMs = offsetMs,
            segments = segments
        )
    }

    // ── 3. Spreadsheet CSV (.csv) Serializer & Parser ──

    fun serializeCsv(
        runData: SpeedrunRunData,
        recordedById: Map<String, SpeedrunRecordedSplit> = emptyMap()
    ): String {
        val sb = StringBuilder(512)
        sb.append("Segment,Current Split,Personal Best,Best Segment,Delta\n")
        for (seg in runData.segments) {
            val rec = recordedById[seg.id]
            val currentMs = rec?.cumulativeMs ?: seg.currentSplitTimeMs
            val currentStr = currentMs?.let { CompanionProfileRules.formatSpeedrunTime(it, true) }.orEmpty()
            val pbStr = seg.pbSplitTimeMs?.let { CompanionProfileRules.formatSpeedrunTime(it, true) }.orEmpty()
            val bestStr = seg.bestSegmentMs?.let { CompanionProfileRules.formatSpeedrunTime(it, true) }.orEmpty()
            val deltaMs = rec?.deltaVsPbMs ?: if (currentMs != null && seg.pbSplitTimeMs != null) {
                currentMs - seg.pbSplitTimeMs
            } else {
                null
            }
            val deltaStr = deltaMs?.let { CompanionProfileRules.formatSplitDelta(it, true) }.orEmpty()

            sb.append(csvEscape(seg.name)).append(',')
                .append(csvEscape(currentStr)).append(',')
                .append(csvEscape(pbStr)).append(',')
                .append(csvEscape(bestStr)).append(',')
                .append(csvEscape(deltaStr)).append('\n')
        }
        return sb.toString()
    }

    fun parseCsv(rawCsv: String, fallbackGameName: String = ""): SpeedrunRunData {
        val lines = rawCsv.trimStart('\uFEFF')
            .lineSequence()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() }
            .toList()
        if (lines.isEmpty()) {
            return SpeedrunRunData(gameName = fallbackGameName, categoryName = "Any%")
        }

        val firstRow = parseCsvLine(lines.first())
        val hasHeader = firstRow.firstOrNull()?.trim()?.equals("Segment", ignoreCase = true) == true ||
            firstRow.any { it.contains("Personal Best", ignoreCase = true) }
        val dataLines = if (hasHeader) lines.drop(1) else lines

        val segments = dataLines.mapIndexedNotNull { idx, line ->
            val cols = parseCsvLine(line)
            val name = cols.getOrNull(0)?.trim().orEmpty()
            if (name.isBlank()) return@mapIndexedNotNull null
            val currentMs = cols.getOrNull(1)?.let { parseLiveSplitRealTime(it) ?: SpeedrunEngine.parseFlexibleTimeMs(it) }
            val pbMs = cols.getOrNull(2)?.let { parseLiveSplitRealTime(it) ?: SpeedrunEngine.parseFlexibleTimeMs(it) }
            val bestSegMs = cols.getOrNull(3)?.let { parseLiveSplitRealTime(it) ?: SpeedrunEngine.parseFlexibleTimeMs(it) }
            SpeedrunSplit(
                id = UUID.randomUUID().toString(),
                name = name.ifBlank { "Segment ${idx + 1}" },
                bestSegmentMs = bestSegMs,
                pbSplitTimeMs = pbMs,
                currentSplitTimeMs = currentMs
            )
        }
        return SpeedrunRunData(
            gameName = fallbackGameName,
            categoryName = "Any%",
            attemptCount = 0,
            offsetMs = 0L,
            segments = segments
        )
    }

    // ── Internal XML / JSON / CSV Helpers ──

    private fun readOptionalTime(obj: JSONObject, primaryKey: String, legacyKey: String): Long? {
        val raw = when {
            obj.has(primaryKey) && !obj.isNull(primaryKey) -> obj.get(primaryKey)
            obj.has(legacyKey) && !obj.isNull(legacyKey) -> obj.get(legacyKey)
            else -> null
        } ?: return null
        return parseJsonTimeField(raw, allowNegative = false)
    }

    private fun parseJsonTimeField(raw: Any, allowNegative: Boolean): Long? = when (raw) {
        is Number -> raw.toLong()
        is String -> parseLiveSplitRealTime(raw) ?: SpeedrunEngine.parseFlexibleTimeMs(raw, allowNegative)
        else -> null
    }

    private fun extractSimpleTag(xml: String, tagName: String): String? {
        val regex = Regex("<$tagName\\b[^>]*>([^<]*)</$tagName>", RegexOption.IGNORE_CASE)
        return regex.find(xml)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractTagInner(xml: String, tagName: String): String? {
        val regex = Regex("<$tagName\\b[^>]*>([\\s\\S]*?)</$tagName>", RegexOption.IGNORE_CASE)
        return regex.find(xml)?.groupValues?.getOrNull(1)
    }

    private fun xmlEscape(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun xmlUnescape(text: String): String = text
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    private fun csvEscape(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    current.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result += current.toString()
                        current.setLength(0)
                    }
                    else -> current.append(ch)
                }
            }
            i++
        }
        result += current.toString()
        return result
    }
}
