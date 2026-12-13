/*
 * Copyright (c) 2022-2023. Isaak Hanimann.
 * This file is part of PsychonautWiki Journal.
 *
 * PsychonautWiki Journal is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at
 * your option) any later version.
 *
 * PsychonautWiki Journal is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with PsychonautWiki Journal.  If not, see https://www.gnu.org/licenses/gpl-3.0.en.html.
 */

package com.isaakhanimann.journal.ui.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.composable
import com.isaakhanimann.journal.ui.main.navigation.HrtTopLevelRoute
import com.isaakhanimann.journal.ui.tabs.hrt.HrtScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.isaakhanimann.journal.ui.main.navigation.graphs.saferGraph
import com.isaakhanimann.journal.ui.main.navigation.graphs.journalGraph
import com.isaakhanimann.journal.ui.main.navigation.graphs.JournalScreenRoute
import com.isaakhanimann.journal.ui.main.navigation.graphs.searchGraph
import com.isaakhanimann.journal.ui.main.navigation.graphs.settingsGraph
import com.isaakhanimann.journal.ui.main.navigation.graphs.statsGraph
import com.isaakhanimann.journal.ui.main.navigation.JournalTopLevelRoute
import com.isaakhanimann.journal.ui.main.navigation.topLevelRoutes
import com.isaakhanimann.journal.ui.main.navigation.isChangingTab
import com.isaakhanimann.journal.ui.theme.JournalPageMillis
import com.isaakhanimann.journal.ui.theme.JournalPressMillis
import com.isaakhanimann.journal.ui.theme.JournalTabMillis
import com.isaakhanimann.journal.ui.theme.LocalJournalReducedMotion
import com.isaakhanimann.journal.R
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    viewModel: MainScreenViewModel = hiltViewModel()
) {
    if (viewModel.isAcceptedFlow.collectAsState().value) {
        val startupPreferences = LocalContext.current.getSharedPreferences("hrt_navigation", 0)
        val startup: Any = if (startupPreferences.getBoolean("journalFirst", false)) JournalTopLevelRoute else HrtTopLevelRoute
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val snackbarHost = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()
        val savedMessage = stringResource(R.string.ingestion_saved)
        var savedExperienceId by remember { mutableStateOf<Int?>(null) }
        val topLevelRoutes = topLevelRoutes
        val reducedMotion = LocalJournalReducedMotion.current
        val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
        val pageOffset = with(LocalDensity.current) { 12.dp.roundToPx() } * direction
        val colors = MaterialTheme.colorScheme
        val itemColors = NavigationSuiteDefaults.itemColors(
            navigationBarItemColors = NavigationBarItemDefaults.colors(
                indicatorColor = colors.primaryContainer,
                selectedIconColor = colors.onPrimaryContainer,
                selectedTextColor = colors.onSurface
            ),
            navigationRailItemColors = NavigationRailItemDefaults.colors(
                indicatorColor = colors.primaryContainer,
                selectedIconColor = colors.onPrimaryContainer,
                selectedTextColor = colors.onSurface
            )
        )
        NavigationSuiteScaffold(
            containerColor = colors.background,
            navigationSuiteColors = NavigationSuiteDefaults.colors(
                navigationBarContainerColor = colors.surface,
                navigationRailContainerColor = colors.surface
            ),
            navigationSuiteItems = {
                val currentDestination = navBackStackEntry?.destination
                topLevelRoutes.forEach { topLevelRoute ->
                    val selected =
                        currentDestination?.hierarchy?.any { it.hasRoute(topLevelRoute.route::class) } == true
                    item(
                        icon = {
                            val scale = animateFloatAsState(
                                targetValue = if (selected && !reducedMotion) 1.08f else 1f,
                                animationSpec = tween(JournalPressMillis),
                                label = "Selected tab icon"
                            )
                            Icon(
                                if (selected) topLevelRoute.filledIcon else topLevelRoute.outlinedIcon,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp).testTag("tab-icon-${topLevelRoute.name}").graphicsLayer {
                                    scaleX = scale.value
                                    scaleY = scale.value
                                }
                            )
                        },
                        label = {
                            Text(
                                text = topLevelRoute.name.orEmpty(),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        selected = selected,
                        colors = itemColors,
                        onClick = {
                            if (selected) {
                                val isAlreadyOnTopOfTab =
                                    topLevelRoutes.any { it.route == currentDestination?.route }
                                if (!isAlreadyOnTopOfTab) {
                                    navController.popBackStack()
                                }
                            } else {
                                navController.navigate(topLevelRoute.route) {
                                    // Pop up to the start destination of the graph to
                                    // avoid building up a large stack of destinations
                                    // on the back stack as users select items
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    // Avoid multiple copies of the same destination when
                                    // reselecting the same item
                                    launchSingleTop = true
                                    // Restore state when reselecting a previously selected item
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        ) {
            Box(Modifier.fillMaxSize()) {
              NavHost(
                navController,
                startDestination = startup,
                enterTransition = {
                    if (isChangingTab() || reducedMotion) fadeIn(tween(JournalTabMillis))
                    else fadeIn(tween(JournalPageMillis)) +
                        slideInHorizontally(tween(JournalPageMillis)) { pageOffset }
                },
                exitTransition = {
                    fadeOut(tween(if (isChangingTab() || reducedMotion) JournalTabMillis else JournalPageMillis))
                },
                popEnterTransition = {
                    if (isChangingTab() || reducedMotion) fadeIn(tween(JournalTabMillis))
                    else fadeIn(tween(JournalPageMillis)) +
                        slideInHorizontally(tween(JournalPageMillis)) { -pageOffset }
                },
                popExitTransition = {
                    if (isChangingTab() || reducedMotion) fadeOut(tween(JournalTabMillis))
                    else fadeOut(tween(JournalPageMillis)) +
                        slideOutHorizontally(tween(JournalPageMillis)) { pageOffset }
                }
            ) {
                composable<HrtTopLevelRoute> { HrtScreen(onOpenJournal = {
                    navController.navigate(JournalTopLevelRoute) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }) }
                journalGraph(
                    navController = navController,
                    savedExperienceId = { savedExperienceId },
                    onSaveFeedbackShown = { id ->
                        if (savedExperienceId == id) savedExperienceId = null
                    },
                    onIngestionSaved = { id ->
                        savedExperienceId = id.takeIf {
                            navController.currentDestination?.hasRoute(JournalScreenRoute::class) == true
                        }
                        coroutineScope.launch {
                            snackbarHost.currentSnackbarData?.dismiss()
                            snackbarHost.showSnackbar(savedMessage)
                        }
                    }
                )
                statsGraph(navController)
                saferGraph(navController)
                searchGraph(navController)
                settingsGraph(navController)
              }
              SnackbarHost(snackbarHost, Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp))
            }
        }
    } else {
        AcceptConditionsScreen(onTapAccept = viewModel::accept)
    }
}
