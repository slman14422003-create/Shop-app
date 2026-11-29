package com.shopmanager.app.assistant.engine

import kotlin.math.max
import kotlin.math.min

/**
 * كاشف صمت تكيّفي لتسجيل الصوت. أول [calibrationMs] تُقاس فيها ضوضاء الغرفة (متوسط متحرك)،
 * وبعدها الكلام = مستوى أعلى من (الضوضاء + [marginDb]). يُحسب الصمت بعد كلام فعلي فقط.
 * المستويات بالديسيبل كما يعطيها onRmsChanged (تقريباً من -2 إلى 10). الزمن يُمرَّر من الخارج فيُختبر بلا ساعة.
 */
class SilenceDetector(
    private val autoStopMs: Long,
    private val noSpeechTimeoutMs: Long = 7_000L,
    private val calibrationMs: Long = 500L,
    private val marginDb: Float = 4f,
    private val minThresholdDb: Float = 2f,
    private val maxFloorDb: Float = 8f
) {
    enum class Action { CONTINUE, STOP_AFTER_SPEECH, STOP_NO_SPEECH }

    private var startMs = -1L
    private var floorDb = 0f
    private var floorSamples = 0
    private var loudRun = 0
    private var heard = false
    private var lastSpeechMs = 0L

    val noiseFloorDb: Float get() = floorDb
    val speechThresholdDb: Float get() = max(floorDb + marginDb, minThresholdDb)
    val heardSpeech: Boolean get() = heard

    /** كلام مؤكد من مصدر آخر (بداية الكلام أو نتيجة جزئية من المتعرّف). */
    fun markSpeech(nowMs: Long) {
        if (startMs < 0L) startMs = nowMs
        heard = true
        lastSpeechMs = nowMs
    }

    fun onLevel(rmsDb: Float, nowMs: Long): Action {
        if (startMs < 0L) startMs = nowMs
        val elapsed = nowMs - startMs

        if (!heard && elapsed < calibrationMs) {
            floorDb = if (floorSamples == 0) rmsDb else floorDb + CALIBRATION_ALPHA * (rmsDb - floorDb)
            floorDb = min(floorDb, maxFloorDb)
            floorSamples++
            return Action.CONTINUE
        }

        if (rmsDb >= speechThresholdDb) {
            loudRun++
            if (loudRun >= MIN_LOUD_SAMPLES) {
                heard = true
                lastSpeechMs = nowMs
            }
        } else {
            loudRun = 0
            if (!heard) floorDb = min(floorDb + FLOOR_DRIFT_ALPHA * (rmsDb - floorDb), maxFloorDb)
        }

        if (heard && nowMs - lastSpeechMs >= autoStopMs) return Action.STOP_AFTER_SPEECH
        if (!heard && elapsed >= noSpeechTimeoutMs) return Action.STOP_NO_SPEECH
        return Action.CONTINUE
    }

    private companion object {
        const val CALIBRATION_ALPHA = 0.3f
        const val FLOOR_DRIFT_ALPHA = 0.05f
        const val MIN_LOUD_SAMPLES = 2
    }
}
