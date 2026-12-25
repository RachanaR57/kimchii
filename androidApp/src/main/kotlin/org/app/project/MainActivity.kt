/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.app.project.data.AppGraph
import org.app.project.presentation.AuthViewModel
import org.app.project.presentation.EntryListViewModel
import org.app.project.presentation.GroupViewModel
import org.app.project.ui.AppNavigation

/** The app's one screen as far as Android is concerned. Everything inside it is drawn by Compose. */
class MainActivity : ComponentActivity() {

    private val graph: AppGraph get() = (application as KimchiiApp).graph

    // `by viewModels` keeps the same instances across rotation and other
    // configuration changes instead of building new ones in every onCreate.
    private val entryViewModel: EntryListViewModel by viewModels {
        viewModelFactory { initializer { EntryListViewModel(graph.repository, graph.groups, graph.sync) } }
    }

    private val authViewModel: AuthViewModel by viewModels {
        viewModelFactory { initializer { AuthViewModel(graph.authService, graph.logout) } }
    }

    private val groupViewModel: GroupViewModel by viewModels {
        viewModelFactory { initializer { GroupViewModel(graph.groups, graph.sync) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Lets the app draw behind the status and navigation bars; the screens add their own padding.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AppNavigation(authViewModel, groupViewModel, entryViewModel)
        }
    }
}
