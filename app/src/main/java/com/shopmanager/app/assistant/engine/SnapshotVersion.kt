package com.shopmanager.app.assistant.engine

/** رقم نسخة لقطة البيانات: يزداد فقط عندما يتغير المفتاح (الأسماء والمعرفات والأسماء البديلة). */
class SnapshotVersion {
    private var key: Any? = null
    private var value = 0L

    @Synchronized
    fun update(newKey: Any): Long {
        if (value == 0L || newKey != key) {
            key = newKey
            value += 1
        }
        return value
    }
}
