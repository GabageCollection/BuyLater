package com.buylater.ui.shared.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.buylater.R
import com.buylater.core.design.Dimens
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.fabEnter
import com.buylater.core.design.animation.fabExit
import com.buylater.core.theme.*
import com.buylater.core.util.ParsedShareProduct
import com.buylater.domain.model.PurchaseIntent
import com.buylater.ui.add.AddProductSheet
import com.buylater.ui.detail.ProductDetailScreen
import com.buylater.ui.lists.AddEditListSheet
import com.buylater.ui.lists.CreateListViewModel
import com.buylater.ui.lists.ListDetailScreen
import com.buylater.ui.lists.ListsScreen
import com.buylater.ui.products.ProductsScreen
import com.buylater.ui.settings.SettingsScreen

/** 极简 2-Tab 底部导航：清单 / 记录 */
private data class BottomTab(val route: String, val title: String, @DrawableRes val icon: Int)

private val BottomTabs = listOf(
    BottomTab(Screen.Lists.route, "清单", R.drawable.ic_lists),
    BottomTab(Screen.Products.route, "记录", R.drawable.ic_products),
)

private enum class AddFlow { PRODUCT, LIST }

private fun fadeInTransition() = fadeIn(AnimationTokens.fadeIn())
private fun fadeOutTransition() = fadeOut(AnimationTokens.tweenStandard())

private fun AnimatedContentTransitionScope<*>.slideInFromRight(): EnterTransition =
    slideInHorizontally(initialOffsetX = { it }, animationSpec = AnimationTokens.enter(AnimationTokens.DurationScreen))
        .plus(fadeIn(AnimationTokens.fadeIn()))

private fun AnimatedContentTransitionScope<*>.slideOutToLeft(): ExitTransition =
    slideOutHorizontally(targetOffsetX = { -it }, animationSpec = AnimationTokens.exit(AnimationTokens.DurationSlow))
        .plus(fadeOut(AnimationTokens.tweenStandard()))

private fun AnimatedContentTransitionScope<*>.slideInFromLeft(): EnterTransition =
    slideInHorizontally(initialOffsetX = { -it }, animationSpec = AnimationTokens.enter(AnimationTokens.DurationScreen))
        .plus(fadeIn(AnimationTokens.fadeIn()))

private fun AnimatedContentTransitionScope<*>.slideOutToRight(): ExitTransition =
    slideOutHorizontally(targetOffsetX = { it }, animationSpec = AnimationTokens.exit(AnimationTokens.DurationSlow))
        .plus(fadeOut(AnimationTokens.tweenStandard()))

@Composable
fun MainScaffold(
    notificationProductId: String? = null,
    notificationRequestId: Long? = null,
    onNotificationHandled: () -> Unit = {},
    sharedProduct: ParsedShareProduct? = null,
    shareRequestId: Long? = null,
    onShareHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val createListViewModel: CreateListViewModel = hiltViewModel()
    var addFlow by rememberSaveable { mutableStateOf<AddFlow?>(null) }
    var activeTrack by rememberSaveable { mutableStateOf(PurchaseIntent.NEED) }
    var pendingShareProduct by remember { mutableStateOf<ParsedShareProduct?>(null) }
    var pendingShareRequestId by remember { mutableStateOf<Long?>(null) }
    val listSaveState by createListViewModel.listSaveState.collectAsStateWithLifecycle()

    LaunchedEffect(listSaveState.saved) {
        if (listSaveState.saved) {
            createListViewModel.resetListSaveState()
            addFlow = null
        }
    }

    LaunchedEffect(notificationProductId, notificationRequestId) {
        notificationProductId?.let { productId ->
            navController.navigate(Screen.ProductDetail.createRoute(productId)) {
                launchSingleTop = true
            }
            onNotificationHandled()
        }
    }

    LaunchedEffect(sharedProduct, shareRequestId) {
        if (sharedProduct != null && shareRequestId != null) {
            pendingShareProduct = sharedProduct
            pendingShareRequestId = shareRequestId
            addFlow = AddFlow.PRODUCT
            onShareHandled()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelRoute = currentRoute in listOf(
        Screen.Lists.route,
        Screen.Products.route,
    )

    Scaffold(
        containerColor = AppWarmBg,
        bottomBar = {
            AnimatedVisibility(
                visible = isTopLevelRoute,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = AnimationTokens.springSettle(),
                ) + fadeIn(AnimationTokens.fadeIn()),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = AnimationTokens.exit(),
                ) + fadeOut(AnimationTokens.tweenStandard()),
            ) {
                AppBottomBar(navController)
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = isTopLevelRoute,
                enter = fabEnter(),
                exit = fabExit(),
            ) {
                val fabBg by animateColorAsState(
                    targetValue = if (currentRoute == Screen.Lists.route && activeTrack == PurchaseIntent.NEED) {
                        AppNeedAccent
                    } else {
                        AppFg
                    },
                    animationSpec = AnimationTokens.tweenStandard(),
                    label = "fabTrackColor",
                )
                FloatingActionButton(
                    onClick = { addFlow = AddFlow.PRODUCT },
                    shape = CircleShape,
                    containerColor = fabBg,
                    contentColor = AppCardBg,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    modifier = Modifier.size(Dimens.FabSize),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = "快速记一件",
                        modifier = Modifier.size(22.dp),
                        colorFilter = ColorFilter.tint(AppCardBg),
                    )
                }
            }
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current

        NavHost(
            navController = navController,
            startDestination = Screen.Lists.route,
            enterTransition = { fadeInTransition() },
            exitTransition = { fadeOutTransition() },
            popEnterTransition = { fadeInTransition() },
            popExitTransition = { fadeOutTransition() },
            modifier = Modifier
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            composable(Screen.Lists.route) {
                ListsScreen(
                    onListClick = { id ->
                        navController.navigate(Screen.ListDetail.createRoute(id))
                    },
                    onProductClick = { id ->
                        navController.navigate(Screen.ProductDetail.createRoute(id))
                    },
                    onCreateListClick = {
                        createListViewModel.resetListSaveState()
                        addFlow = AddFlow.LIST
                    },
                    onSettingsClick = { navController.navigate(Screen.Settings.route) },
                    onSelectedIntentChanged = { activeTrack = it },
                )
            }
            composable(Screen.Products.route) {
                ProductsScreen(
                    onProductClick = { id ->
                        navController.navigate(Screen.ProductDetail.createRoute(id))
                    },
                )
            }
            composable(
                route = Screen.ListDetail.route,
                arguments = listOf(navArgument("listId") { type = NavType.StringType }),
                enterTransition = { slideInFromRight() },
                exitTransition = { slideOutToLeft() },
                popEnterTransition = { slideInFromLeft() },
                popExitTransition = { slideOutToRight() },
            ) {
                ListDetailScreen(
                    onBack = { navController.popBackStack() },
                    onProductClick = { id ->
                        navController.navigate(Screen.ProductDetail.createRoute(id))
                    },
                )
            }
            composable(
                route = Screen.ProductDetail.route,
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                enterTransition = { slideInFromRight() },
                exitTransition = { slideOutToLeft() },
                popEnterTransition = { slideInFromLeft() },
                popExitTransition = { slideOutToRight() },
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: return@composable
                ProductDetailScreen(
                    productId = productId,
                    onBack = { navController.popBackStack() },
                    onListClick = { id -> navController.navigate(Screen.ListDetail.createRoute(id)) },
                )
            }
            composable(
                Screen.Settings.route,
                enterTransition = { slideInFromRight() },
                exitTransition = { slideOutToLeft() },
                popEnterTransition = { slideInFromLeft() },
                popExitTransition = { slideOutToRight() },
            ) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }

    when (addFlow) {
        AddFlow.PRODUCT -> AddProductSheet(
            initialIntent = activeTrack,
            sharedProduct = pendingShareProduct,
            shareRequestId = pendingShareRequestId,
            onDismiss = {
                pendingShareProduct = null
                pendingShareRequestId = null
                addFlow = null
            },
        )
        AddFlow.LIST -> AddEditListSheet(
            onDismiss = {
                createListViewModel.resetListSaveState()
                addFlow = null
            },
            isSaving = listSaveState.isSaving,
            saveError = listSaveState.error,
            onSave = { input ->
                createListViewModel.createList(
                    name = input.name,
                    colorHex = input.colorHex,
                    budgetCap = input.budgetCap,
                    sortRuleId = input.sortRuleId,
                    description = input.description,
                )
            },
        )
        null -> Unit
    }
}

/** 方向 A 贴底轻量 2-Tab 导航栏：纯白/深石板底 + 1dp 顶细线，克制且省空间。 */
@Composable
private fun AppBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val selectedIndex = BottomTabs.indexOfFirst { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }.coerceAtLeast(0)

    val iconScaleSpec = AnimationTokens.springPop<Float>()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppCardBg)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = AppBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.DockHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) AnimationTokens.NavIconScale else 1.0f,
                    animationSpec = iconScaleSpec,
                    label = "navIconScale",
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) AppFg else AppFgMuted,
                    animationSpec = AnimationTokens.tweenStandard(),
                    label = "navTint",
                )
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                        ) {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = tab.icon),
                        contentDescription = "${tab.title}${if (isSelected) "，已选中" else ""}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale),
                        colorFilter = ColorFilter.tint(tint),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                    )
                }
            }
        }
    }
}
