package com.shopmanager.app.ui.materials

import com.shopmanager.app.ui.common.AppTopBar
import com.shopmanager.app.ui.common.AppTopBarBackButton
import com.shopmanager.app.ui.common.rememberAppTopBarScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.AppRowSurface
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.AppSpace2
import com.shopmanager.app.ui.common.AppSpaceMd
import com.shopmanager.app.ui.common.AppSpaceSm
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.LocalFloatingBottomNavHeight
import com.shopmanager.app.ui.common.Text
import com.shopmanager.app.data.materials.MaterialUnit
import com.shopmanager.app.data.materials.unitPriceKey
import com.shopmanager.app.ui.common.groupedRowShape

/**
 * شاشة "قائمة الأسعار": المواد التي لها نسبة ربح مع سعر البيع (السعر × (1 + النسبة)).
 * العرض فقط — النسبة المئوية نفسها تُضاف/تُعدَّل من تبويب الأسعار (ProfitCalcSheet) كما كانت.
 */
@Composable
internal fun PriceListOverlay(
    percents: Map<String, Double>,
    prices: Map<String, Double>,
    onBack: () -> Unit
) {
    val listItems = remember(percents, prices) {
        percents.flatMap { (name, pct) ->
            buildList<Pair<String, Double>> {
                (prices[name] ?: prices[name.trim()])?.let { add(name to it * (1.0 + pct / 100.0)) }
                listOf(MaterialUnit.CARD, MaterialUnit.PACK).forEach { unit ->
                    prices[unitPriceKey(name.trim(), unit)]?.let {
                        add("${name.trim()} — ${unit.label}" to it * (1.0 + pct / 100.0))
                    }
                }
            }
        }.sortedBy { it.first }
    }
    val currency = AppSettingsState.currencySymbol
    val cs = MaterialTheme.colorScheme
    val navHeight = LocalFloatingBottomNavHeight.current
    val bottomClearance = navHeight + 32.dp

    BackHandler(onBack = onBack)

    val topBarScroll = rememberAppTopBarScroll()
    Surface(Modifier.fillMaxSize(), color = cs.background) {
        Column(Modifier.fillMaxSize().nestedScroll(topBarScroll.connection)) {
            AppTopBar(
                title = "قائمة الأسعار",
                scroll = topBarScroll,
                navigation = { AppTopBarBackButton(onBack) }
            )
            if (listItems.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(icon = Icons.Default.PriceChange, text = "لا توجد مواد لها نسبة ربح")
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AppScreenPadding, end = AppScreenPadding, top = AppSpace2, bottom = bottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppGroupGap)
                ) {
                    itemsIndexed(listItems, key = { _, row -> row.first }, contentType = { _, _ -> "price_list" }) { index, row ->
                        AppRowSurface(shape = groupedRowShape(index, listItems.lastIndex)) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .padding(horizontal = AppSpaceMd, vertical = AppSpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    row.first,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(AppSpaceSm))
                                Text(
                                    "${Formatters.number(row.second)} $currency",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
