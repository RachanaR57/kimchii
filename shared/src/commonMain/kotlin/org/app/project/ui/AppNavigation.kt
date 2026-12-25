/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.savedstate.read
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.group_just_me
import org.app.project.data.AuthState
import org.app.project.presentation.AuthViewModel
import org.app.project.presentation.EntryListViewModel
import org.app.project.presentation.GroupViewModel
import org.app.project.presentation.HomeState
import org.app.project.theme.KimchiiTheme
import org.app.project.theme.Paper
import org.jetbrains.compose.resources.stringResource

/**
 * The names of the screens, as the navigation library knows them. A screen that shows one
 * particular thing (a memory, a group) carries that thing's id in its name.
 */
private object Routes {
    const val HOME = "home"
    const val LOG = "log"
    const val CREATE_GROUP = "create-group"
    const val JOIN_GROUP = "join-group"

    /** The name of the id inside a route. */
    const val ID = "id"
    const val DETAIL = "detail/{$ID}"
    const val MEMBERS = "members/{$ID}"
    const val INVITE = "invite/{$ID}"

    fun detail(entryId: String) = "detail/$entryId"
    fun members(groupId: String) = "members/$groupId"
    fun invite(groupId: String) = "invite/$groupId"
}

/** The top of the app: the sign-in screen when signed out, everything else when signed in. */
@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    groupViewModel: GroupViewModel,
    entryViewModel: EntryListViewModel
) {
    KimchiiTheme {
        val authState by authViewModel.authState.collectAsState()

        when (authState) {
            // Session is still being restored — show a blank page instead of flashing the login screen.
            AuthState.Loading -> Box(Modifier.fillMaxSize().background(Paper))
            AuthState.SignedOut -> {
                // Don't leave the last user's search text for the next one.
                LaunchedEffect(Unit) { entryViewModel.onQueryChange("") }
                AuthScreen(authViewModel)
            }
            AuthState.SignedIn -> MainNavHost(authViewModel, groupViewModel, entryViewModel)
        }
    }
}

/** Every screen of the signed-in app, and how they lead to each other. */
@Composable
private fun MainNavHost(
    authViewModel: AuthViewModel,
    groupViewModel: GroupViewModel,
    entryViewModel: EntryListViewModel
) {
    val navController = rememberNavController()
    val profile by authViewModel.profile.collectAsState()
    val groups by groupViewModel.groups.collectAsState()
    // The two bottom sheets sit on top of whichever screen is showing.
    var showProfile by remember { mutableStateOf(false) }
    var showSwitcher by remember { mutableStateOf(false) }

    val nickname = profile?.displayName.orEmpty()
    val back: () -> Unit = { navController.popBackStack() }
    val backToHome: () -> Unit = { navController.popBackStack(Routes.HOME, inclusive = false) }

    if (showProfile) {
        ProfileSheet(authViewModel, onDismiss = { showProfile = false })
    }
    if (showSwitcher) {
        val close = { showSwitcher = false }
        GroupSwitcherSheet(
            groups = groups,
            onPick = { group -> groupViewModel.setActive(group.id); close() },
            onMembers = { group -> close(); navController.navigate(Routes.members(group.id)) },
            onInviteCode = { group -> close(); navController.navigate(Routes.invite(group.id)) },
            onCreate = { close(); navController.navigate(Routes.CREATE_GROUP) },
            onJoin = { close(); navController.navigate(Routes.JOIN_GROUP) },
            onDismiss = close
        )
    }

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeDestination(
                navController = navController,
                groupViewModel = groupViewModel,
                entryViewModel = entryViewModel,
                nickname = nickname,
                onProfile = { showProfile = true },
                onSwitchGroup = { showSwitcher = true },
                profileIcon = { ProfileIcon(profile, onClick = { showProfile = true }) }
            )
        }
        composable(Routes.LOG) {
            AddEntryForm(
                groups = groups,
                nickname = nickname,
                countries = entryViewModel.countries,
                cityChoicesFor = { country -> entryViewModel.cityChoices(country) },
                onSave = { entry ->
                    entryViewModel.addEntry(entry)
                    back()
                },
                onCancel = back
            )
        }
        composable(Routes.DETAIL) { destination ->
            EntryDetailScreen(entryId = destination.id(), viewModel = entryViewModel, onBack = back)
        }
        composable(Routes.CREATE_GROUP) {
            CreateGroupScreen(
                viewModel = groupViewModel,
                nickname = nickname,
                onBack = back,
                onCreated = { groupId ->
                    // Straight to the new group's invite code; Back from there goes Home, not to the form.
                    navController.navigate(Routes.invite(groupId)) { popUpTo(Routes.HOME) }
                }
            )
        }
        composable(Routes.JOIN_GROUP) {
            JoinGroupScreen(groupViewModel, nickname, onBack = back, onJoined = backToHome)
        }
        composable(Routes.MEMBERS) { destination ->
            groups.find { it.id == destination.id() }?.let { group ->
                MembersScreen(
                    viewModel = groupViewModel,
                    group = group,
                    onBack = back,
                    onInvite = { navController.navigate(Routes.invite(group.id)) },
                    onLeft = backToHome
                )
            }
        }
        composable(Routes.INVITE) { destination ->
            groups.find { it.id == destination.id() }?.let { group ->
                InviteScreen(groupViewModel, group, onBack = back, onDone = backToHome)
            }
        }
    }
}

/** Home shows one of three things, depending on whether the user's groups are known yet. */
@Composable
private fun HomeDestination(
    navController: NavHostController,
    groupViewModel: GroupViewModel,
    entryViewModel: EntryListViewModel,
    nickname: String,
    onProfile: () -> Unit,
    onSwitchGroup: () -> Unit,
    profileIcon: @Composable () -> Unit
) {
    val home by groupViewModel.home.collectAsState()
    val groups by groupViewModel.groups.collectAsState()

    when (val state = home) {
        is HomeState.Loading -> LoadingGroupsScreen(
            problem = state.problem?.asString(),
            onRetry = { groupViewModel.retry() },
            onProfile = onProfile
        )
        HomeState.NoGroups -> {
            val busy by groupViewModel.busy.collectAsState()
            val error by groupViewModel.error.collectAsState()
            val justMe = stringResource(Res.string.group_just_me)
            NoGroupsScreen(
                busy = busy,
                error = error?.asString(),
                onCreate = { navController.navigate(Routes.CREATE_GROUP) },
                onJoin = { navController.navigate(Routes.JOIN_GROUP) },
                onJustMe = { groupViewModel.startJustMe(groupName = justMe, myName = nickname) },
                profileIcon = profileIcon
            )
        }
        HomeState.Ready -> EntryListScreen(
            viewModel = entryViewModel,
            group = groups.find { it.isActive },
            profileIcon = profileIcon,
            onGroupClick = onSwitchGroup,
            onLogClick = { navController.navigate(Routes.LOG) },
            onEntryClick = { entryId -> navController.navigate(Routes.detail(entryId)) }
        )
    }
}

/** The id carried in this screen's route. */
private fun NavBackStackEntry.id(): String = arguments?.read { getStringOrNull(Routes.ID) }.orEmpty()
