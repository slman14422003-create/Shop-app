package com.shopmanager.app.ui.common

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.shopmanager.app.R

/** أيقونات التطبيق الجاهزة. كل واحدة activity-alias في الـ Manifest؛ المفعّل واحد فقط. */
enum class AppIcon(val id: String, val label: String, val aliasName: String, val previewRes: Int, val splashRes: Int) {
    ORANGE("orange", "برتقالي", "com.shopmanager.app.IconOrange", R.drawable.ic_icon_preview_orange, R.drawable.ic_splash_mark),
    BLUE("blue", "أزرق", "com.shopmanager.app.IconBlue", R.drawable.ic_icon_preview_blue, R.drawable.ic_splash_mark_blue),
    GREEN("green", "أخضر", "com.shopmanager.app.IconGreen", R.drawable.ic_icon_preview_green, R.drawable.ic_splash_mark_green),
    VIOLET("violet", "بنفسجي", "com.shopmanager.app.IconViolet", R.drawable.ic_icon_preview_violet, R.drawable.ic_splash_mark_violet),
    ROSE("rose", "وردي", "com.shopmanager.app.IconRose", R.drawable.ic_icon_preview_rose, R.drawable.ic_splash_mark_rose),
    AMBER("amber", "كهرماني", "com.shopmanager.app.IconAmber", R.drawable.ic_icon_preview_amber, R.drawable.ic_splash_mark_amber),
    TEAL("teal", "فيروزي", "com.shopmanager.app.IconTeal", R.drawable.ic_icon_preview_teal, R.drawable.ic_splash_mark_teal),
    GRAPHITE("graphite", "رمادي", "com.shopmanager.app.IconGraphite", R.drawable.ic_icon_preview_graphite, R.drawable.ic_splash_mark_graphite);
}

object AppIconManager {
    /** الأيقونة المفعّلة فعلياً (من حالة المكوّنات في النظام، الافتراضي برتقالي). */
    fun current(context: Context): AppIcon {
        val pm = context.packageManager
        return AppIcon.entries.firstOrNull {
            pm.getComponentEnabledSetting(ComponentName(context.packageName, it.aliasName)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: AppIcon.ORANGE
    }

    /** يفعّل الأيقونة المختارة أولاً ثم يعطّل البقية، حتى لا تبقى أيقونة التطبيق بلا مدخل أبداً. */
    fun apply(context: Context, icon: AppIcon) {
        val pm = context.packageManager
        pm.setComponentEnabledSetting(
            ComponentName(context.packageName, icon.aliasName),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        AppIcon.entries.filter { it != icon }.forEach {
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, it.aliasName),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
