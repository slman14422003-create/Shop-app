package com.shopmanager.app.assistant

import com.shopmanager.app.assistant.engine.AssistantEngine
import com.shopmanager.app.assistant.engine.SuggestionFallback
import java.util.concurrent.atomic.AtomicBoolean

/**
 * محرك واحد للتطبيق كله: يُسخَّن مبكراً في خيط خلفي منخفض الأولوية أثناء الشاشة الافتتاحية،
 * فيكون جاهزاً (JIT وجداول ثابتة) قبل أول أمر. التسخين لا يلمس فهرس البيانات المخزَّن.
 */
object SharedAssistantEngine {
    val engine: AssistantEngine by lazy { AssistantEngine(SuggestionFallback()) }

    private val started = AtomicBoolean(false)

    fun warmUpAsync() {
        if (!started.compareAndSet(false, true)) return
        Thread {
            runCatching { engine.warmUp() }
        }.apply {
            name = "assistant-warmup"
            isDaemon = true
            priority = Thread.MIN_PRIORITY
        }.start()
    }
}
