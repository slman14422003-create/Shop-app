package com.shopmanager.app.data.materials

import android.content.Context
import java.util.concurrent.atomic.AtomicBoolean

/**
 * ميزة "الأسعار المتغيّرة" أُزيلت من التطبيق. هذا الكائن يحذف بياناتها القديمة إن وُجدت:
 * السجل المحلي، وتفضيل "مسح القائمة"، ومجموعة material_price_history في السحابة.
 * لا يمسّ الأسعار (material_prices) ولا النسب المئوية (material_profit_percent).
 * يُنفَّذ مرة واحدة بنجاح؛ إن فشل الحذف السحابي (لا اتصال مثلاً) يُعاد المحاولة في التشغيل التالي.
 */
object LegacyPriceHistoryCleanup {

    private const val FLAGS = "shop_legacy_cleanup"
    private const val DONE_KEY = "price_history_removed_v1"
    private val running = AtomicBoolean(false)

    suspend fun run(context: Context, repo: MaterialsRepository) {
        if (!running.compareAndSet(false, true)) return
        try {
            val app = context.applicationContext
            val flags = app.getSharedPreferences(FLAGS, Context.MODE_PRIVATE)
            if (flags.getBoolean(DONE_KEY, false)) return
            app.getSharedPreferences("shop_price_history", Context.MODE_PRIVATE).edit().clear().apply()
            app.getSharedPreferences("shop_changed_prices_view", Context.MODE_PRIVATE).edit().clear().apply()
            repo.deleteLegacyPriceHistory()
            flags.edit().putBoolean(DONE_KEY, true).apply()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("LegacyPriceHistoryCleanup", "cloud cleanup failed, will retry next launch", e)
        } finally {
            running.set(false)
        }
    }
}
