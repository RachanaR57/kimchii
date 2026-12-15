package org.app.project.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.app.project.data.NICKNAME_MAX_LENGTH
import org.app.project.data.Profile
import org.app.project.presentation.AuthViewModel
import org.app.project.theme.Danger
import org.app.project.theme.InkSoft
import org.app.project.theme.Paper

/** The round button on Home: the first letter of the nickname. Opens the profile sheet. */
@Composable
fun ProfileIcon(profile: Profile?, onClick: () -> Unit) {
    // Drawn at 38 but 44 to the touch
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Profile" },
        contentAlignment = Alignment.Center
    ) { PersonBadge(profile?.displayName.orEmpty(), 38.dp) }
}

@Composable
fun NicknameField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(NICKNAME_MAX_LENGTH)) },
        label = { Text("Nickname") },
        supportingText = { Text("Shown next to the memories you add") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next
        ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Connects [ProfileContent] to the view model and puts it in a bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(viewModel: AuthViewModel, onDismiss: () -> Unit) {
    val profile by viewModel.profile.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val unsynced by viewModel.unsyncedOnLogout.collectAsState()

    // Start clean: no warning or error left over from the last time it was open.
    LaunchedEffect(Unit) { viewModel.clearMessages() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper
    ) {
        ProfileContent(
            profile = profile,
            busy = busy,
            error = error,
            unsyncedChanges = unsynced,
            onSaveNickname = { viewModel.setNickname(it) },
            onLogOut = { viewModel.logOut() },
            onLogOutAnyway = { viewModel.logOut(discardUnsynced = true) },
            onStay = { viewModel.clearMessages() }
        )
    }
}

@Composable
fun ProfileContent(
    profile: Profile?,
    busy: Boolean,
    error: String?,
    unsyncedChanges: Int?,
    onSaveNickname: (String) -> Unit,
    onLogOut: () -> Unit,
    onLogOutAnyway: () -> Unit,
    onStay: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PersonBadge(profile?.displayName.orEmpty(), 56.dp)
            Column {
                Title(profile?.displayName.orEmpty(), size = 22.sp, maxLines = 1)
                Text(
                    profile?.email.orEmpty(),
                    fontSize = 13.sp, color = InkSoft,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Accounts made before nicknames existed can add theirs here.
        if (profile != null && profile.nickname == null) {
            var nickname by remember { mutableStateOf("") }
            Spacer(Modifier.height(18.dp))
            NicknameField(nickname, { nickname = it })
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { onSaveNickname(nickname) },
                enabled = !busy && nickname.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save nickname") }
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, fontSize = 13.sp, color = Danger)
        }

        Spacer(Modifier.height(20.dp))
        if (unsyncedChanges == null) {
            OutlinedButton(
                onClick = onLogOut,
                enabled = !busy,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "One moment…" else "Log out", color = Danger) }
        } else {
            val changes = if (unsyncedChanges == 1) "1 change hasn't" else "$unsyncedChanges changes haven't"
            Text(
                "$changes synced yet. Logging out now deletes ${if (unsyncedChanges == 1) "it" else "them"} for good.",
                fontSize = 14.sp, color = Danger
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onStay,
                enabled = !busy,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Stay logged in") }
            OutlinedButton(
                onClick = onLogOutAnyway,
                enabled = !busy,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Log out anyway", color = Danger) }
        }
    }
}
