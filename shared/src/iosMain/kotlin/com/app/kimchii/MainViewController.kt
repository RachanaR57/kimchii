/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii

import androidx.compose.ui.window.ComposeUIViewController
import com.app.kimchii.data.DatabaseBuilderFactory
import com.app.kimchii.data.createAppGraph
import com.app.kimchii.presentation.AuthViewModel
import com.app.kimchii.presentation.EntryListViewModel
import com.app.kimchii.presentation.GroupViewModel
import com.app.kimchii.ui.AppNavigation
import platform.UIKit.UIViewController

/** The iOS app's entry into the shared code: called from Swift, returns the screen that holds the whole UI. */
fun MainViewController(): UIViewController {
    // Built once per view controller, outside the composable, so a recomposition
    // can't open a second database or throw away the view models' state.
    val graph = createAppGraph(DatabaseBuilderFactory())
    val entryViewModel = EntryListViewModel(graph.repository, graph.groups, graph.sync)
    val groupViewModel = GroupViewModel(graph.groups, graph.sync)
    val authViewModel = AuthViewModel(graph.authService, graph.logout, graph.groups::changeMyName)
    return ComposeUIViewController {
        AppNavigation(authViewModel, groupViewModel, entryViewModel)
    }
}
