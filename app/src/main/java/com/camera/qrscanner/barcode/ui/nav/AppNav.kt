package com.camera.qrscanner.barcode.ui.nav

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.camera.qrscanner.barcode.R
import com.camera.qrscanner.barcode.data.model.TxType
import com.camera.qrscanner.barcode.ui.accounts.AccountsScreen
import com.camera.qrscanner.barcode.ui.accounts.AddAccountScreen
import com.camera.qrscanner.barcode.ui.accounts.AccountDetailScreen
import com.camera.qrscanner.barcode.ui.accounts.AccountTotalStatScreen
import com.camera.qrscanner.barcode.ui.daily.AddEditTransactionScreen
import com.camera.qrscanner.barcode.ui.daily.DailyScreen
import com.camera.qrscanner.barcode.ui.daily.NoteCreateScreen
import com.camera.qrscanner.barcode.ui.daily.TransactionSearchScreen
import com.camera.qrscanner.barcode.ui.daily.TransactionDetailScreen
import com.camera.qrscanner.barcode.ui.intro.IntroScreen
import com.camera.qrscanner.barcode.ui.more.AboutInfoScreen
import com.camera.qrscanner.barcode.ui.more.AccountConfigScreen
import com.camera.qrscanner.barcode.ui.more.FeedbackScreen
import com.camera.qrscanner.barcode.ui.more.AccountTypesDeletedScreen
import com.camera.qrscanner.barcode.ui.more.AccountTypesScreen
import com.camera.qrscanner.barcode.ui.more.BackupRestoreScreen
import com.camera.qrscanner.barcode.ui.more.CategoryAddScreen
import com.camera.qrscanner.barcode.ui.more.CategoryEditScreen
import com.camera.qrscanner.barcode.ui.more.CategoryListScreen
import com.camera.qrscanner.barcode.ui.more.GeneralSettingsScreen
import com.camera.qrscanner.barcode.ui.more.HelpCenterScreen
import com.camera.qrscanner.barcode.ui.more.MoreScreen
import com.camera.qrscanner.barcode.ui.more.PasscodeMode
import com.camera.qrscanner.barcode.ui.more.PasscodeScreen
import com.camera.qrscanner.barcode.ui.more.ReferralScreen
import com.camera.qrscanner.barcode.ui.more.WebSyncScreen
import com.camera.qrscanner.barcode.ui.permission.PermissionScreen
import com.camera.qrscanner.barcode.ui.stats.StatsScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.camera.qrscanner.barcode.ui.daily.DailyViewModel

object Dest {
    // 4 tab chính (Bottom Navigation) — docs/02_LUONG_DI_CHUYEN_MAN_HINH.md mục 3.3.
    const val DAILY = "daily"
    const val STATS = "stats"
    const val ACCOUNTS = "accounts"
    const val MORE = "more"

    // Đè lên Daily (docs mục 3.2) — FAB (+) (tạo mới, không truyền txId) hoặc chạm 1 giao dịch (sửa).
    const val ADD_EDIT_TX = "add_edit_tx?txId={txId}"
    fun addEditTx(txId: Int? = null) = if (txId == null) "add_edit_tx" else "add_edit_tx?txId=$txId"

    // Tìm kiếm giao dịch (docs mục 3.2, mở từ icon Tìm ở tab Hàng ngày) + màn chi tiết chỉ xem.
    const val TRANSACTION_SEARCH = "transaction_search"
    const val TRANSACTION_DETAIL = "transaction_detail/{txId}"
    fun transactionDetail(txId: Int) = "transaction_detail/$txId"

    // Màn tạo/sửa ghi chú độc lập (tab Hàng ngày > Ghi chú) — đè lên Daily, không truyền noteId khi tạo mới.
    const val NOTE_CREATE = "note_create?noteId={noteId}"
    fun noteCreate(noteId: Int? = null) = if (noteId == null) "note_create" else "note_create?noteId=$noteId"

    // Quản lý thể loại (Thu/Chi + tiểu thể loại) — mở từ Cài đặt chung (docs/screenshot: category_list_main.jpg).
    const val CATEGORY_LIST = "category_list/{type}?parentId={parentId}"
    fun categoryList(type: TxType, parentId: Int? = null) =
        "category_list/${type.name}" + if (parentId == null) "" else "?parentId=$parentId"

    const val CATEGORY_ADD = "category_add/{type}?parentId={parentId}"
    fun categoryAdd(type: TxType, parentId: Int? = null) =
        "category_add/${type.name}" + if (parentId == null) "" else "?parentId=$parentId"

    const val CATEGORY_EDIT = "category_edit/{id}"
    fun categoryEdit(id: Int) = "category_edit/$id"

    // Màn con từ Tab Hơn — giữ TabMore dưới back-stack (docs mục 3.2).
    const val GENERAL_SETTINGS = "general_settings"
    const val ACCOUNT_CONFIG = "account_config"
    const val ADD_ACCOUNT = "add_account"
    const val ACCOUNT_STATS = "account_stats"
    const val ACCOUNT_DETAIL = "account_detail/{accountId}"
    fun accountDetail(accountId: Int) = "account_detail/$accountId"
    const val PASSCODE_SETUP = "passcode_setup"
    const val WEB_SYNC = "web_sync"
    const val BACKUP_RESTORE = "backup_restore"
    const val ACCOUNT_TYPES = "account_types"
    const val ACCOUNT_TYPES_DELETED = "account_types_deleted"
    const val ABOUT_INFO = "about_info"
    const val FEEDBACK = "feedback"
    const val HELP_CENTER = "help_center"
    const val REFERRAL = "referral"

    // Onboarding (first-open) — Language do SDK lo (Splash→Inter→Language→IAP), app chỉ còn Intro/Permission.
    const val ONB_INTRO = "onb_intro"
    const val ONB_PERMISSION = "onb_permission"
}

private data class Tab(val route: String, @StringRes val labelRes: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab(Dest.DAILY, R.string.mm_tab_daily, Icons.Filled.Receipt),
    Tab(Dest.STATS, R.string.mm_tab_stats, Icons.Filled.PieChart),
    Tab(Dest.ACCOUNTS, R.string.mm_tab_accounts, Icons.Filled.AccountBalanceWallet),
    Tab(Dest.MORE, R.string.mm_tab_more, Icons.Filled.Menu),
)

@Composable
fun AppNav(
    startDestination: String = Dest.DAILY,
    onOnboardingDone: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in TABS.map { it.route }

    Scaffold(
        // Không tự thêm status-bar inset cho content; mỗi màn tự lo qua AppTopBar/statusBarsPadding
        // (tránh double inset). Bottom nav vẫn tự pad navigation-bar.
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = { Text(stringResource(tab.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding),
        ) {
            // ----- Onboarding (first-open) -----
            composable(Dest.ONB_INTRO) {
                IntroScreen(
                    onGoPermission = { navController.navigate(Dest.ONB_PERMISSION) },
                    onGoMain = { finishOnboarding(navController, onOnboardingDone) },
                )
            }
            composable(Dest.ONB_PERMISSION) {
                PermissionScreen(onDone = { finishOnboarding(navController, onOnboardingDone) })
            }

            // ----- 4 tab chính -----
// ----- 4 tab chính -----
            composable(Dest.DAILY) {
                val viewModel: DailyViewModel = hiltViewModel()
                DailyScreen(
                    viewModel = viewModel,
                    onAddClick = { navController.navigate(Dest.addEditTx(null)) },
                    onEditTx = { txId -> navController.navigate(Dest.addEditTx(txId)) },
                    onSearchClick = { navController.navigate(Dest.TRANSACTION_SEARCH) },
                    onAddNoteClick = { navController.navigate(Dest.noteCreate(null)) },
                    onNoteClick = { noteId -> navController.navigate(Dest.noteCreate(noteId)) },
                    onQuickNoteClick = { navController.navigate(Dest.noteCreate(null)) }
                )
            }
            composable(Dest.STATS) { StatsScreen() }
            composable(Dest.ACCOUNTS) {
                AccountsScreen(
                    onOpenAccountConfig = { navController.navigate(Dest.ACCOUNT_CONFIG) },
                    onAddAccount = { navController.navigate(Dest.ADD_ACCOUNT) },
                    onOpenStats = { navController.navigate(Dest.ACCOUNT_STATS) },
                    onOpenAccountDetail = { accountId -> navController.navigate(Dest.accountDetail(accountId)) },
                )
            }
            composable(Dest.MORE) {
                MoreScreen(
                    onOpenGeneralSettings = { navController.navigate(Dest.GENERAL_SETTINGS) },
                    onOpenAccountConfig = { navController.navigate(Dest.ACCOUNT_CONFIG) },
                    onOpenPasscode = { navController.navigate(Dest.PASSCODE_SETUP) },
                    onOpenWebSync = { navController.navigate(Dest.WEB_SYNC) },
                    onOpenBackupRestore = { navController.navigate(Dest.BACKUP_RESTORE) },
                    onOpenAboutInfo = { navController.navigate(Dest.ABOUT_INFO) },
                    onOpenHelpCenter = { navController.navigate(Dest.HELP_CENTER) },
                    onOpenReferral = { navController.navigate(Dest.REFERRAL) },
                )
            }

            // ----- Đè lên Daily -----
            composable(
                Dest.ADD_EDIT_TX,
                arguments = listOf(navArgument("txId") { type = NavType.IntType; defaultValue = -1 }),
            ) {
                AddEditTransactionScreen(onDone = { navController.popBackStack() })
            }

            composable(
                Dest.NOTE_CREATE,
                arguments = listOf(navArgument("noteId") { type = NavType.IntType; defaultValue = -1 }),
            ) {
                NoteCreateScreen(onDone = { navController.popBackStack() })
            }

            composable(Dest.TRANSACTION_SEARCH) {
                TransactionSearchScreen(
                    onBack = navController::popBackStack,
                    onOpenDetail = { txId -> navController.navigate(Dest.transactionDetail(txId)) },
                )
            }
            composable(
                Dest.TRANSACTION_DETAIL,
                arguments = listOf(navArgument("txId") { type = NavType.IntType }),
            ) {
                TransactionDetailScreen(
                    onBack = navController::popBackStack,
                    onEdit = { txId -> navController.navigate(Dest.addEditTx(txId)) },
                )
            }

            // ----- Màn con từ Tab Hơn -----
            composable(Dest.GENERAL_SETTINGS) {
                GeneralSettingsScreen(
                    onBack = navController::popBackStack,
                    onOpenPasscode = { navController.navigate(Dest.PASSCODE_SETUP) },
                    onOpenCategoryList = { type -> navController.navigate(Dest.categoryList(type)) },
                )
            }
            composable(
                Dest.CATEGORY_LIST,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("parentId") { type = NavType.IntType; defaultValue = -1 },
                ),
            ) {
                CategoryListScreen(
                    onBack = navController::popBackStack,
                    onAddCategory = { type, parentId -> navController.navigate(Dest.categoryAdd(type, parentId)) },
                    onEditCategory = { id -> navController.navigate(Dest.categoryEdit(id)) },
                    onOpenSubCategories = { type, parentId -> navController.navigate(Dest.categoryList(type, parentId)) },
                )
            }
            composable(
                Dest.CATEGORY_ADD,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("parentId") { type = NavType.IntType; defaultValue = -1 },
                ),
            ) {
                CategoryAddScreen(onDone = navController::popBackStack)
            }
            composable(
                Dest.CATEGORY_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) {
                CategoryEditScreen(onDone = navController::popBackStack)
            }
            composable(Dest.ACCOUNT_CONFIG) {
                AccountConfigScreen(
                    onBack = navController::popBackStack,
                    onOpenAccountTypes = { navController.navigate(Dest.ACCOUNT_TYPES) },
                    onOpenDeletedAccountTypes = { navController.navigate(Dest.ACCOUNT_TYPES_DELETED) },
                )
            }
            composable(Dest.ADD_ACCOUNT) { AddAccountScreen(onDone = navController::popBackStack) }
            composable(Dest.ACCOUNT_STATS) { AccountTotalStatScreen(onBack = navController::popBackStack) }
            composable(
                Dest.ACCOUNT_DETAIL,
                arguments = listOf(navArgument("accountId") { type = NavType.IntType }),
            ) {
                AccountDetailScreen(onBack = navController::popBackStack)
            }
            composable(Dest.PASSCODE_SETUP) {
                PasscodeScreen(mode = PasscodeMode.SETUP, onDone = navController::popBackStack)
            }
            composable(Dest.WEB_SYNC) { WebSyncScreen(onBack = navController::popBackStack) }
            composable(Dest.BACKUP_RESTORE) {
                BackupRestoreScreen(
                    onBack = navController::popBackStack,
                    onResetAllDone = {
                        navController.navigate(Dest.DAILY) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Dest.ACCOUNT_TYPES) { AccountTypesScreen(onBack = navController::popBackStack) }
            composable(Dest.ACCOUNT_TYPES_DELETED) { AccountTypesDeletedScreen(onBack = navController::popBackStack) }
            composable(Dest.ABOUT_INFO) {
                AboutInfoScreen(
                    onBack = navController::popBackStack,
                    onOpenFeedback = { navController.navigate(Dest.FEEDBACK) },
                )
            }
            composable(Dest.FEEDBACK) { FeedbackScreen(onBack = navController::popBackStack) }
            composable(Dest.HELP_CENTER) { HelpCenterScreen(onBack = navController::popBackStack) }
            composable(Dest.REFERRAL) { ReferralScreen(onBack = navController::popBackStack) }
        }
    }
}

private fun finishOnboarding(
    navController: androidx.navigation.NavHostController,
    onDone: () -> Unit,
) {
    onDone()
    navController.navigate(Dest.DAILY) {
        popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
        launchSingleTop = true
    }
}
