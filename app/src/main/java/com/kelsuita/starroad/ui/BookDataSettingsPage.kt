package com.kelsuita.starroad.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.data.FeatureSwitches
import com.kelsuita.starroad.data.db.BookEntity
import com.kelsuita.starroad.data.db.CategorySmallEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.MemberEntity
import com.kelsuita.starroad.data.db.ShopEntity
import com.kelsuita.starroad.data.db.TagEntity
import com.kelsuita.starroad.data.repo.MasterDataRules
import com.kelsuita.starroad.data.tr

@Composable
internal fun BookDataSettingsPage(
    currentBook: BookEntity?,
    features: FeatureSwitches = FeatureSwitches(),
    smallCategories: List<CategorySmallEntity>,
    tags: List<TagEntity>,
    members: List<MemberEntity>,
    shops: List<ShopEntity>,
    currencies: List<CurrencyEntity>,
    onBack: () -> Unit,
    onOpenBookManage: () -> Unit,
    onOpenBudget: () -> Unit = {},
    onOpenCategories: (Int) -> Unit,
    onOpenTags: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenShops: () -> Unit,
    onOpenCurrencies: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countByType = remember(smallCategories) {
        smallCategories.filter { it.isDeleted == 0 }.groupingBy { it.detailType }.eachCount()
    }
    val sysCount = remember(smallCategories) { smallCategories.count { it.isDeleted == 0 && it.isSystem != 0 } }
    val baseCur = currencies.firstOrNull { it.id.toInt() == (currentBook?.currencyId ?: 0) }
    val enabledCurrencyCount = remember(currencies) { MasterDataRules.selectableCurrencies(currencies).size }

    SettingsScaffold(
        title = tr("settings.book_data"),
        onBack = onBack,
        modifier = modifier,
    ) {
        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("book.manage.title"),
                endText = currentBook?.name ?: tr("common.default_book"),
                onClick = onOpenBookManage,
            )
            if (features.budget) {
                SettingsEntryRow(
                    title = tr("more.budget"),
                    onClick = onOpenBudget,
                )
            }
        }

        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("book_data.expense_types"),
                endText = tr("book_data.count_suffix", countByType[0] ?: 0),
                onClick = { onOpenCategories(0) },
            )
            SettingsEntryRow(
                title = tr("book_data.income_types"),
                endText = tr("book_data.count_suffix", countByType[1] ?: 0),
                onClick = { onOpenCategories(1) },
            )
            SettingsEntryRow(
                title = tr("book_data.transfer_types"),
                endText = tr("book_data.count_suffix", countByType[2] ?: 0),
                onClick = { onOpenCategories(2) },
            )
            SettingsEntryRow(
                title = tr("book_data.borrow_types"),
                endText = tr("book_data.count_suffix", countByType[3] ?: 0),
                onClick = { onOpenCategories(3) },
            )
            SettingsEntryRow(
                title = tr("book_data.system_types"),
                endText = tr("book_data.count_suffix", sysCount),
                onClick = { onOpenCategories(4) },
            )
        }

        if (features.tag || features.member || features.shop) {
            Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
                if (features.tag) {
                    SettingsEntryRow(
                        title = tr("book_data.tags"),
                        endText = tr("book_data.count_suffix", tags.size),
                        onClick = onOpenTags,
                    )
                }
                if (features.member) {
                    SettingsEntryRow(
                        title = tr("book_data.members"),
                        endText = tr("book_data.count_suffix", members.size),
                        onClick = onOpenMembers,
                    )
                }
                if (features.shop) {
                    SettingsEntryRow(
                        title = tr("book_data.shops"),
                        endText = tr("book_data.count_suffix", shops.size),
                        onClick = onOpenShops,
                    )
                }
            }
        }

        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("book_data.base_currency"),
                endText = baseCur?.let { "${it.name} (${it.code})" } ?: "CNY",
                onClick = onOpenBookManage,
            )
            if (features.multiCurrency) {
                SettingsEntryRow(
                    title = tr("book_data.currency_manage"),
                    endText = tr("book_data.count_suffix", enabledCurrencyCount),
                    onClick = onOpenCurrencies,
                )
            }
        }
    }
}
