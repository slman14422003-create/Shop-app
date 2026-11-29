package com.shopmanager.app.assistant.engine

import kotlin.math.PI
import kotlin.math.sin

/**
 * مستوى الصوت للمؤشر: يحوّل الديسيبل إلى 0..1 مع صعود سريع (attack) ونزول بطيء (release)،
 * ويحتفظ بالقمة [peakHoldMs] قبل أن تنزل نحو المستوى الحالي. نقي بلا أندرويد.
 */
class VoiceLevel(
    private val floorDb: Float = -2f,
    private val ceilDb: Float = 10f,
    private val attack: Float = 0.7f,
    private val release: Float = 0.12f,
    private val peakHoldMs: Long = 600L,
    private val peakFall: Float = 0.15f
) {
    var level: Float = 0f
        private set
    var peak: Float = 0f
        private set
    private var peakAtMs = 0L

    fun toUnit(rmsDb: Float): Float = ((rmsDb - floorDb) / (ceilDb - floorDb)).coerceIn(0f, 1f)

    /** يُحدّث ويرجع المستوى المنعّم. */
    fun update(rmsDb: Float, nowMs: Long): Float {
        val target = toUnit(rmsDb)
        level += (if (target > level) attack else release) * (target - level)
        level = level.coerceIn(0f, 1f)
        if (level >= peak) {
            peak = level
            peakAtMs = nowMs
        } else if (nowMs - peakAtMs > peakHoldMs) {
            peak += (level - peak) * peakFall
        }
        return level
    }

    fun reset() {
        level = 0f
        peak = 0f
        peakAtMs = 0L
    }

    companion object {
        /** ارتفاع العمود [index] من [bars] (0..1): منحنى جيبي يجعل الأعمدة الوسطى أعلى. */
        fun barFraction(level: Float, index: Int, bars: Int): Float {
            if (bars <= 0) return 0f
            val profile = sin(PI * (index + 0.5) / bars).toFloat()
            return (level * profile).coerceIn(0f, 1f)
        }
    }
}
