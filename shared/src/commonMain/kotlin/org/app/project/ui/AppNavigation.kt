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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.savedstate.read
import org.app.project.data.AuthState
import org.app.project.presentation.AuthViewModel
import org.app.project.presentation.EntryListViewModel
import org.app.project.presentation.GroupViewModel
import org.app.project.presentation.HomeState
import org.app.project.theme.KimchiiTheme
import org.app.project.theme.Paper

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

private const val HOME = "home"
private const val LOG = "log"
private const val CREATE_GROUP = "create-group"
private const val JOIN_GROUP = "join-group"

@Composable
private fun MainNavHost(
    authViewModel: AuthViewModel,
    groupViewModel: GroupViewModel,
    entryViewModel: EntryListViewModel
) {
    val navController = rememberNavController()
    val profile by authViewModel.profile.collectAsState()
    val groups by groupViewModel.groups.collectAsState()
    var showProfile by remember { mutableStateOf(false) }
    var showSwitcher by remember { mutableStateOf(false) }

    val nickname = profile?.displayName.orEmpty()
    val back: () -> Unit = { navController.popBackStack() }
    val backToHome: () -> Unit = { navController.popBackStack(HOME, inclusive = false) }

    if (showProfile) {
        ProfileSheet(authViewModel, onDismiss = { showProfile = false })
    }
    if (showSwitcher) {
        val close = { showSwitcher = false }
        GroupSwitcherSheet(
            groups = groups,
            onPick = { groupViewModel.setActive(it.id); close() },
            onMembers = { close(); navController.navigate("members/${it.id}") },
            onInviteCode = { close(); navController.navigate("invite/${it.id}") },
            onCreate = { close(); navController.navigate(CREATE_GROUP) },
            onJoin = { close(); navController.navigate(JOIN_GROUP) },
            onDismiss = close
        )
    }

    NavHost(navController = navController, startDestination = HOME) {
        composable(HOME) {
            val home by groupViewModel.home.collectAsState()
            val profileIcon = @Composable { ProfileIcon(profile, onClick = { showProfile = true }) }

            when (val state = home) {
                is HomeState.Loading -> LoadingGroupsScreen(
                    problem = state.problem,
                    onRetry = { groupViewModel.retry() },
                    onProfile = { showProfile = true }
                )
                HomeState.NoGroups -> {
                    val busy by groupViewModel.busy.collectAsState()
                    val error by groupViewModel.error.collectAsState()
                    NoGroupsScreen(
                        busy = busy,
                        error = error,
                        onCreate = { navController.navigate(CREATE_GROUP) },
                        onJoin = { navController.navigate(JOIN_GROUP) },
                        onJustMe = { groupViewModel.startJustMe(nickname) },
                        profileIcon = profileIcon
                    )
                }
                HomeState.Ready -> EntryListScreen(
                    viewModel = entryViewModel,
                    group = groups.find { it.isActive },
                    profileIcon = profileIcon,
                    onGroupClick = { showSwitcher = true },
                    onLogClick = { navController.navigate(LOG) },
                    onEntryClick = { id -> navController.navigate("detail/$id") }
                )
            }
        }
        composable(LOG) {
            AddEntryForm(
                groups = groups,
                nickname = nickname,
                loadCountries = { entryViewModel.countries() },
                loadCityChoices = { country -> entryViewModel.cityChoices(country) },
                onSave = { entry ->
                    entryViewModel.addEntry(entry)
                    back()
                },
                onCancel = back
            )
        }
        composable("detail/{id}") { entry ->
            EntryDetailScreen(entryId = entry.id(), viewModel = entryViewModel, onBack = back)
        }
        composable(CREATE_GROUP) {
            CreateGroupScreen(
                viewModel = groupViewModel,
                nickname = nickname,
                onBack = back,
                onCreated = { id ->
                    navController.navigate("invite/$id") { popUpTo(HOME) }
                }
            )
        }
        composable(JOIN_GROUP) {
            JoinGroupScreen(groupViewModel, nickname, onBack = back, onJoined = backToHome)
        }
        composable("members/{id}") { entry ->
            groups.find { it.id == entry.id() }?.let { group ->
                MembersScreen(
                    viewModel = groupViewModel,
                    group = group,
                    onBack = back,
                    onInvite = { navController.navigate("invite/${group.id}") },
                    onLeft = backToHome
                )
            }
        }
        composable("invite/{id}") { entry ->
            groups.find { it.id == entry.id() }?.let { group ->
                InviteScreen(groupViewModel, group, onBack = back, onDone = backToHome)
            }
        }
    }
}

private fun NavBackStackEntry.id(): String = arguments?.read { getStringOrNull("id") }.orEmpty()
