package com.shopmanager.app.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Forum
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * القائمة الجانبية — أُعيد تصميمها لتتبع نفس لغة بقية التطبيق (الإعدادات
 * والبطاقات): صفوف مجمّعة بزوايا 20/4 وفواصل 3dp بدل صفوف عائمة بلا خلفية،
 * وأيقونة داخل شارة دائرية لكل وجهة، ورأس بشعار المتجر واسم التطبيق والإصدار.
 *
 * الحالة المحددة بدون أي ألوان زائدة (التطبيق أحادي: أبيض/أسود/رمادي):
 * الصف يأخذ خلفية أعلى درجة، والشارة تنقلب إلى عكس السمة (دائرة بلون النص
 * وأيقونة بلون الخلفية)، ونقطة صغيرة بنهاية الصف — فيُعرف التبويب الحالي
 * بنظرة واحدة حتى مع الإضاءة العالية، وبدون الاعتماد على اللون وحده.
 *
 * العرض ثابت 316dp بدل ملء ~88% من الشاشة (الافتراضي كان 360dp)، فيبقى
 * جزء مقروء من الشاشة خلفه بدل شريط رفيع من البطاقات المعتمة على الحافة،
 * والزاوية الداخلية بانحناء 28dp لتطابق نوافذ الحوار.
 *
 * ترتيب الوجهات (الرئيسية، الديون، المواد، الدردشة المحلية) وزر الإعدادات وزر لوحة
 * المسؤول ومنطق الاستدعاءات كلها كما كانت — تغيير بصري فقط.
 */
private data class DrawerNavItem(val icon: ImageVector, val label: String, val page: Int)

private val drawerNavItems = listOf(
    DrawerNavItem(Icons.Default.Home, "الشاشة الرئيسية", page = 0),
    DrawerNavItem(Icons.Default.AttachMoney, "الديون", page = 1),
    DrawerNavItem(Icons.Default.Inventory2, "المواد والأسعار", page = 2),
    DrawerNavItem(Icons.Default.Forum, "الدردشة المحلية", page = 3)
)

