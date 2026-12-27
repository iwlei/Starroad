package com.kelsuita.starroad

import com.kelsuita.starroad.data.HomeModuleIds
import com.kelsuita.starroad.data.ImageStorageCleaner
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.DatabaseSeeder
import com.kelsuita.starroad.ui.AccountIconRegistry
import com.kelsuita.starroad.ui.CategoryIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryCatalogAndIconsTest {
    @Test
    fun defaultCategoriesMatchXiaoxingCatalogCounts() {
        val (bigs, smalls) = DatabaseSeeder.defaultCategoriesForBook(bookId = 1L)
        assertEquals(14, bigs.size)
        assertEquals(168, smalls.size)

        assertEquals(10, bigs.count { it.detailType == 0 })
        assertEquals(136, smalls.count { it.detailType == 0 })

        assertEquals(1, bigs.count { it.detailType == 1 })
        assertEquals(21, smalls.count { it.detailType == 1 })

        assertEquals(1, bigs.count { it.detailType == 2 })
        assertEquals(4, smalls.count { it.detailType == 2 })

        assertEquals(1, bigs.count { it.detailType == 3 })
        assertEquals(4, smalls.count { it.detailType == 3 })

        assertEquals(1, bigs.count { it.detailType == 4 && it.isSystem == 1 })
        assertEquals(3, smalls.count { it.detailType == 4 && it.isSystem == 1 })

        // Unique IDs across big and small categories
        assertEquals(bigs.size, bigs.map { it.id }.toSet().size)
        assertEquals(smalls.size, smalls.map { it.id }.toSet().size)
    }

    @Test
    fun categoryIconsCoverAllSeededCategoriesAndKeywords() {
        val (bigs, smalls) = DatabaseSeeder.defaultCategoriesForBook(bookId = 1L)
        val bigById = bigs.associateBy { it.id }

        // Every built-in category resolves cleanly without throwing, and non-fallback categories map semantically.
        val distinctIcons = smalls.map { sm ->
            CategoryIcons.resolve(sm.icon, sm.name, bigById[sm.bigTypeId]?.name, sm.detailType)
        }.toSet()
        assertTrue("Expected rich icon diversity, got ${distinctIcons.size}", distinctIcons.size >= 40)

        assertEquals(CategoryIcons.coffee, CategoryIcons.resolve(null, "星巴克咖啡", "餐饮", 0))
        assertEquals(CategoryIcons.train, CategoryIcons.resolve(null, "地铁通勤", "交通", 0))
        assertEquals(CategoryIcons.plane, CategoryIcons.resolve(null, "机票", "交通", 0))
        assertEquals(CategoryIcons.banknote, CategoryIcons.resolve(null, "工资薪水", "收入", 1))
        assertEquals(CategoryIcons.arrowLeftRight, CategoryIcons.resolve("Transfer", "账户互转", "转账", 2))
        assertEquals(CategoryIcons.scale, CategoryIcons.resolve("Borrow", "借入", "借贷", 3))
        assertNotEquals(CategoryIcons.utensils, CategoryIcons.train)
        assertTrue(CategoryIcons.pickerChoices.size >= 50)
    }

    @Test
    fun homeActiveModulesAreCleanAndNonEmpty() {
        assertEquals(
            listOf(
                HomeModuleIds.TODAY_CALENDAR,
                HomeModuleIds.QUICK_ENTRY,
                HomeModuleIds.BUDGET,
                HomeModuleIds.OTHER,
                HomeModuleIds.EXPENSE_CHART,
                HomeModuleIds.INCOME_CHART,
                HomeModuleIds.COMPARE_CHART,
                HomeModuleIds.REPORT_SUMMARY,
                HomeModuleIds.DETAIL_LIST,
            ),
            HomeModuleIds.activeModules,
        )
        assertEquals(HomeModuleIds.activeModules, HomeModuleIds.defaultOrder)
    }

    @Test
    fun accountIconRegistryIsConsistentAndLchCompatible() {
        val specs = AccountIconRegistry.all
        assertEquals(126, specs.size)
        // Unique drawable resource names, all prefixed with ic_acc_ so keep.xml retains them.
        assertEquals(specs.size, specs.map { it.resName }.toSet().size)
        assertTrue(specs.all { it.resName.startsWith("ic_acc_") })

        // Unique iconRes codes (when defined)
        val codes = specs.mapNotNull { it.iconResCode }
        assertEquals(codes.size, codes.toSet().size)

        // LCH name & alias & legacy iconRes resolution
        assertEquals("ic_acc_bank_cmb", AccountIconRegistry.resolveSpec("招商银行", 0, 1).resName)
        assertEquals("ic_acc_bank_cmb", AccountIconRegistry.resolveSpec(null, 24, 1).resName)
        assertEquals("ic_acc_wechat", AccountIconRegistry.resolveSpec("微信", 0, 3).resName)
        assertEquals("ic_acc_alipay", AccountIconRegistry.resolveSpec(null, 1000, 3).resName)
        assertEquals("ic_acc_huabei", AccountIconRegistry.resolveSpec("花呗", 500, 2).resName)
        assertEquals("ic_acc_dou_fenqi", AccountIconRegistry.resolveSpec("抖音月付", 503, 2).resName)
        assertEquals("ic_acc_cash", AccountIconRegistry.resolveSpec(null, 0, 0).resName)

        // All preset lists resolve cleanly to non-fallback entries
        AccountIconRegistry.bankPresets.forEach { (bank, code) ->
            assertEquals(bank, AccountIconRegistry.resolveSpec(bank, code, 1).name)
        }
        AccountIconRegistry.creditTopPresets.forEach { (label, code) ->
            assertEquals(code, AccountIconRegistry.resolveSpec(label, code, 2).iconResCode)
        }
        AccountIconRegistry.internetPresets.forEach { (label, code) ->
            assertEquals(code, AccountIconRegistry.resolveSpec(label, code, 3).iconResCode)
        }

        // Custom gallery account icons are tracked by ImageStorageCleaner
        val refs = ImageStorageCleaner.collectReferencedPaths(
            appConfigs = emptyList(),
            details = emptyList(),
            accounts = listOf(
                AccountEntity(id = 1, name = "自定义", icon = "acc_123.png"),
                AccountEntity(id = 2, name = "招商银行", icon = "招商银行"),
            ),
        )
        assertEquals(setOf("account_icons/acc_123.png"), refs)
    }
}
