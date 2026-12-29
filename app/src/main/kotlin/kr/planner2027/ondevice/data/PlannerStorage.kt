package kr.planner2027.ondevice.data

import android.content.Context
import kotlinx.serialization.json.Json
import kr.planner2027.ondevice.model.PlannerState
import kr.planner2027.ondevice.model.TopTenEntry
import java.io.File
import java.util.Base64

object PlannerCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    fun encodeJson(state: PlannerState): String =
        json.encodeToString(PlannerState.serializer(), normalize(state))

    fun decodeJson(rawJson: String): PlannerState =
        normalize(json.decodeFromString(PlannerState.serializer(), rawJson))

    /** Exports state to UTF-8 Base64 string matching the web app's "다른 기기로 옮기기" format */
    fun exportBase64(state: PlannerState): String {
        val raw = encodeJson(state)
        return Base64.getEncoder().encodeToString(raw.toByteArray(Charsets.UTF_8))
    }

    /** Imports state from UTF-8 Base64 string (or raw JSON fallback) */
    fun importBase64(code: String): Result<PlannerState> = runCatching {
        val trimmed = code.trim()
        require(trimmed.isNotEmpty()) { "코드를 붙여넣어 주세요." }
        val jsonStr = if (trimmed.startsWith("{")) {
            trimmed
        } else {
            val sanitized = trimmed.replace("\\s+".toRegex(), "")
            val bytes = try {
                Base64.getDecoder().decode(sanitized)
            } catch (_: IllegalArgumentException) {
                Base64.getUrlDecoder().decode(sanitized)
            }
            String(bytes, Charsets.UTF_8)
        }
        decodeJson(jsonStr)
    }

    fun normalize(state: PlannerState): PlannerState {
        val normalizedTen = when {
            state.ten.size == 10 -> state.ten
            state.ten.size > 10 -> state.ten.take(10)
            else -> state.ten + List(10 - state.ten.size) { TopTenEntry() }
        }
        return state.copy(v = 1, ten = normalizedTen)
    }
}

class PlannerStorage(context: Context) {
    private val appContext = context.applicationContext
    private val stateFile = File(appContext.filesDir, "planner2027_v1.json")
    private val tempFile = File(appContext.filesDir, "planner2027_v1.json.tmp")

    @Synchronized
    fun load(): PlannerState {
        if (!stateFile.exists()) return PlannerState()
        return runCatching {
            PlannerCodec.decodeJson(stateFile.readText(Charsets.UTF_8))
        }.getOrElse { PlannerState() }
    }

    @Synchronized
    fun save(state: PlannerState) {
        runCatching {
            val encoded = PlannerCodec.encodeJson(state)
            tempFile.writeText(encoded, Charsets.UTF_8)
            if (!tempFile.renameTo(stateFile)) {
                stateFile.writeText(encoded, Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }
}
