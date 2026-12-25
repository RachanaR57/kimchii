/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project

import androidx.compose.ui.window.ComposeUIViewController
import org.app.project.data.DatabaseBuilderFactory
import org.app.project.data.createAppGraph
import org.app.project.presentation.AuthViewModel
import org.app.project.presentation.EntryListViewModel
import org.app.project.presentation.GroupViewModel
import org.app.project.ui.AppNavigation
import platform.UIKit.UIViewController

/** The iOS app's entry into the shared code: called from Swift, returns the screen that holds the whole UI. */
fun MainViewController(): UIViewController {
    // Built once per view controller, outside the composable, so a recomposition
    // can't open a second database or throw away the view models' state.
    val graph = createAppGraph(DatabaseBuilderFactory())
    val entryViewModel = EntryListViewModel(graph.repository, graph.groups, graph.sync)
    val groupViewModel = GroupViewModel(graph.groups, graph.sync)
    val authViewModel = AuthViewModel(graph.authService, graph.logout)
    return ComposeUIViewController {
        AppNavigation(authViewModel, groupViewModel, entryViewModel)
    }
}
