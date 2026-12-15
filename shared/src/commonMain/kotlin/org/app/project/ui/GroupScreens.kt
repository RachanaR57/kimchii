package org.app.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.app.project.data.NICKNAME_MAX_LENGTH
import org.app.project.model.Group
import org.app.project.model.GroupMember
import org.app.project.model.Invite
import org.app.project.presentation.GroupViewModel
import org.app.project.theme.Danger
import org.app.project.theme.Hairline
import org.app.project.theme.Ink
import org.app.project.theme.InkSoft
import org.app.project.theme.Lime
import org.app.project.theme.LimeDeep
import org.app.project.theme.Paper
import org.app.project.theme.Rose
import org.app.project.theme.RoseInk
import kotlin.uuid.Uuid

private const val CODE_LENGTH = 6
private const val GROUP_NAME_MAX_LENGTH = 40

// ---- shared pieces ----

/** Back arrow on top, content that scrolls, and the main buttons kept at the bottom. */
@Composable
private fun BackScreen(
    onBack: () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.padding(horizontal = 16.dp)) { BackButton(onBack) }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                // Inside the scrolling part, so the corners of a tilted stamp aren't cut off.
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = bottom
        )
    }
}

@Composable
private fun ErrorText(error: String?) {
    if (error != null) Text(error, fontSize = 13.sp, color = Danger)
}

@Composable
private fun Hint(text: String, color: Color = InkSoft) {
    Text(text, fontSize = 12.sp, lineHeight = 17.sp, color = color)
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        modifier = Modifier.heightIn(min = 44.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Ink, textDecoration = TextDecoration.Underline)
    }
}

@Composable
private fun NameInGroupField(value: String, onValueChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("YOUR NAME IN THIS GROUP")
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it.take(NICKNAME_MAX_LENGTH)) },
            label = { Text("Shown next to what you add") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false, imeAction = ImeAction.Done
            ),
            shape = CardShape,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun count(number: Int, one: String, many: String) = "$number ${if (number == 1) one else many}"

private fun Group.summary() =
    "${count(memberCount, "person", "people")} · ${count(entryCount, "memory", "memories")}"

// ---- switcher ----

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupSwitcherSheet(
    groups: List<Group>,
    onPick: (Group) -> Unit,
    onMembers: (Group) -> Unit,
    onInviteCode: (Group) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper,
        scrimColor = Ink.copy(alpha = 0.55f)
    ) {
        GroupSwitcherContent(groups, onPick, onMembers, onInviteCode, onCreate, onJoin, onDismiss)
    }
}

@Composable
fun GroupSwitcherContent(
    groups: List<Group>,
    onPick: (Group) -> Unit,
    onMembers: (Group) -> Unit,
    onInviteCode: (Group) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("YOUR GROUPS")
            CloseButton("Close", onDismiss)
        }
        groups.forEach { group ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(CardShape)
                    .background(Color.White)
                    .border(2.dp, Ink, CardShape)
                    .clickable(role = Role.Button) { onPick(group) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GroupStamp(group.id, group.name, 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        group.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(group.summary(), fontSize = 12.sp, color = InkSoft)
                }
                if (group.isActive) Tag("ACTIVE", Lime, LimeDeep)
            }
        }
        groups.find { it.isActive }?.let { active ->
            // The code stays the same until it expires or is replaced, so the owner can look it up any time.
            if (active.isOwner) TextLink("Show invite code for ${active.name}", { onInviteCode(active) })
            TextLink("Members of ${active.name}", { onMembers(active) })
        }
        PrimaryButton("Create a group", onCreate)
        SecondaryButton("Join with a code", onJoin)
    }
}

// ---- before there is a group ----

@Composable
fun LoadingGroupsScreen(problem: String?, onRetry: () -> Unit, onProfile: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Paper).statusBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        if (problem == null) {
            Text("Opening your memories…", fontSize = 14.sp, color = InkSoft)
        } else {
            Title("Couldn't open your groups", size = 24.sp)
            Text(problem, fontSize = 14.sp, color = Danger)
            PrimaryButton("Try again", onRetry)
            SecondaryButton("Profile", onProfile)
        }
    }
}

@Composable
fun NoGroupsScreen(
    busy: Boolean,
    error: String?,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onJustMe: () -> Unit,
    profileIcon: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier.size(52.dp).background(Rose, CircleShape).border(2.dp, Ink, CircleShape),
                contentAlignment = Alignment.Center
            ) { Text("K", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = RoseInk) }
            profileIcon()
        }
        Spacer(Modifier.height(4.dp))
        Title("Who do you explore with?", size = 30.sp)
        Text(
            "Memories live in a group, so everyone in it sees the same list.",
            fontSize = 14.sp, lineHeight = 21.sp, color = InkSoft
        )
        Spacer(Modifier.height(4.dp))
        ChoiceCard("Start a group", "For you and a partner, friends or family", Lime, LimeDeep, !busy, onCreate)
        ChoiceCard("Join with a code", "Someone already invited you", Color.White, InkSoft, !busy, onJoin)
        ErrorText(error)
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            TextLink(if (busy) "One moment…" else "Just me for now", onJustMe, enabled = !busy)
            Hint("You get a private group of your own. Invite people to it later.")
        }
    }
}

@Composable
private fun ChoiceCard(
    title: String, subtitle: String, background: Color, subtitleColor: Color, enabled: Boolean, onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .clip(CardShape)
            .background(background)
            .border(2.dp, Ink, CardShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(subtitle, fontSize = 13.sp, color = subtitleColor)
        }
        ChevronRight()
    }
}

// ---- create ----

@Composable
fun CreateGroupScreen(viewModel: GroupViewModel, nickname: String, onBack: () -> Unit, onCreated: (groupId: String) -> Unit) {
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    LaunchedEffect(Unit) { viewModel.clearMessages() }

    // Picked once per visit, so pressing the button again after a lost connection can't make two groups.
    val id = remember { Uuid.random().toString() }
    var name by remember { mutableStateOf("") }
    var myName by remember { mutableStateOf(nickname) }

    BackScreen(
        onBack = onBack,
        bottom = {
            ErrorText(error)
            Hint("Next you get an invite code to share.")
            PrimaryButton(
                "Create group",
                onClick = { viewModel.create(id, name, myName) { onCreated(id) } },
                enabled = name.isNotBlank() && myName.isNotBlank(),
                busy = busy
            )
        }
    ) {
        Title("New group")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("NAME IT")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(GROUP_NAME_MAX_LENGTH) },
                label = { Text("Group name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                    unfocusedBorderColor = Ink
                ),
                shape = CardShape,
                modifier = Modifier.fillMaxWidth()
            )
            Hint("Something everyone in it will recognise.")
        }
        NameInGroupField(myName) { myName = it }
        Row(
            modifier = Modifier.fillMaxWidth().dashedBorder().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GroupStamp(id, name, 46.dp)
            Text(
                "This stamp marks the group across the app. It is made from the name.",
                fontSize = 13.sp, lineHeight = 19.sp, color = Ink
            )
        }
    }
}

private fun Modifier.dashedBorder() = drawBehind {
    val width = 2.dp.toPx()
    drawRoundRect(
        Ink,
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * 3, width * 3)))
    )
}

// ---- invite ----

@Composable
fun InviteScreen(viewModel: GroupViewModel, group: Group, onBack: () -> Unit, onDone: () -> Unit) {
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val latest by viewModel.invite.collectAsState()
    LaunchedEffect(group.id) { viewModel.loadInvite(group.id) }

    InviteContent(
        group = group,
        invite = latest?.takeIf { (groupId, _) -> groupId == group.id }?.second,
        busy = busy,
        error = error,
        onRetry = { viewModel.loadInvite(group.id) },
        onRenew = { viewModel.loadInvite(group.id, renew = true) },
        onBack = onBack,
        onDone = onDone
    )
}

@Suppress("DEPRECATION") // its replacement has no way yet to put plain text in from shared code
@Composable
fun InviteContent(
    group: Group,
    invite: Invite?,
    busy: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onRenew: () -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val share = rememberShareText()
    var copied by remember(invite) { mutableStateOf(false) }

    BackScreen(onBack = onBack, bottom = { SecondaryButton("Done", onDone) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GroupStamp(group.id, group.name, 46.dp)
            Title("Invite to ${group.name}", size = 24.sp)
        }
        Text(
            "Send this code. They open Kimchii, choose Join with a code, and type it in.",
            fontSize = 14.sp, lineHeight = 21.sp, color = InkSoft
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Lime, CardShape)
                .border(2.dp, Ink, CardShape)
                .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("INVITE CODE", color = LimeDeep)
            val code = invite?.code.orEmpty()
            Row(
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
                    contentDescription = if (invite == null) "Loading invite code" else "Invite code: " + code.toList().joinToString(" ")
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(CODE_LENGTH) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .background(Color.White, CardShape)
                            .border(2.dp, Ink, CardShape),
                        contentAlignment = Alignment.Center
                    ) { Text(code.getOrNull(i)?.toString().orEmpty(), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink) }
                }
            }
            Hint(
                if (invite == null) "Getting a code…"
                else "Works until ${formatDisplayDate(epochMillisToIsoDate(invite.expiresAt))}. " +
                    "Make a new code any time, and the old one stops working.",
                color = LimeDeep
            )
        }
        if (error != null) {
            ErrorText(error)
            if (invite == null) SecondaryButton("Try again", onRetry, enabled = !busy)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton(
                if (copied) "Copied" else "Copy code",
                onClick = { invite?.let { clipboard.setText(AnnotatedString(it.code)); copied = true } },
                enabled = invite != null,
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                "Share invite",
                onClick = { invite?.let { share("Join \"${group.name}\" on Kimchii with the code ${it.code}") } },
                enabled = invite != null,
                modifier = Modifier.weight(1f)
            )
        }
        TextLink("Make a new code", onRenew, enabled = !busy && invite != null)
    }
}

// ---- join ----

@Composable
fun JoinGroupScreen(viewModel: GroupViewModel, nickname: String, onBack: () -> Unit, onJoined: () -> Unit) {
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val rejected by viewModel.codeRejected.collectAsState()

    val codeField = rememberTextFieldState()
    val code = codeField.text.toString()
    // A "wrong code" message belongs to the code that was tried, not the one being typed now.
    LaunchedEffect(code) { viewModel.clearMessages() }
    var myName by remember { mutableStateOf(nickname) }

    BackScreen(
        onBack = onBack,
        bottom = {
            ErrorText(error)
            Hint("Once you join, the group's memories download to this phone.")
            PrimaryButton(
                "Join group",
                onClick = { viewModel.join(code, myName, onJoined) },
                enabled = code.length == CODE_LENGTH && myName.isNotBlank(),
                busy = busy
            )
        }
    ) {
        Title("Join a group")
        Text("Type the 6-character code you were sent.", fontSize = 14.sp, color = InkSoft)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("INVITE CODE")
            OutlinedTextField(
                state = codeField,
                inputTransformation = CodeInput,
                lineLimits = TextFieldLineLimits.SingleLine,
                isError = rejected,
                textStyle = TextStyle(
                    fontFamily = LocalTextStyle.current.fontFamily,
                    fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 12.sp,
                    textAlign = TextAlign.Center, color = Ink
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                    errorContainerColor = Color.White, unfocusedBorderColor = Ink, errorBorderColor = Danger
                ),
                shape = CardShape,
                modifier = Modifier.fillMaxWidth()
            )
            if (rejected) ErrorText("That code doesn't match a group, or it has expired. Ask for a new one.")
        }
        NameInGroupField(myName) { myName = it }
    }
}

/** Keeps only letters and digits, in capitals, whatever is typed or pasted ("7q4-xkp" -> "7Q4XKP"). */
private val CodeInput = InputTransformation {
    val typed = asCharSequence().toString()
    val clean = cleanInviteCode(typed)
    if (clean != typed) {
        replace(0, length, clean)
        placeCursorAtEnd()
    }
}

internal fun cleanInviteCode(typed: String): String =
    typed.filter { it.isLetterOrDigit() }.uppercase().take(CODE_LENGTH)

// ---- members ----

@Composable
fun MembersScreen(viewModel: GroupViewModel, group: Group, onBack: () -> Unit, onInvite: () -> Unit, onLeft: () -> Unit) {
    val members by remember(group.id) { viewModel.members(group.id) }.collectAsState(emptyList())
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    LaunchedEffect(Unit) { viewModel.clearMessages() }

    MembersContent(
        group, members, busy, error,
        onBack = onBack,
        onInvite = onInvite,
        onRemove = { viewModel.removeMember(group.id, it.userId) },
        onLeave = { viewModel.leave(group.id, onLeft) }
    )
}

@Composable
fun MembersContent(
    group: Group,
    members: List<GroupMember>,
    busy: Boolean,
    error: String?,
    onBack: () -> Unit,
    onInvite: () -> Unit,
    onRemove: (GroupMember) -> Unit,
    onLeave: () -> Unit
) {
    var removing by remember { mutableStateOf<GroupMember?>(null) }
    var leaving by remember { mutableStateOf(false) }

    BackScreen(
        onBack = onBack,
        bottom = {
            ErrorText(error)
            PrimaryButton(if (group.isOwner) "Show invite code" else "Invite someone", onInvite, enabled = !busy)
            SecondaryButton(if (busy) "One moment…" else "Leave group", { leaving = true }, enabled = !busy, color = Danger)
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GroupStamp(group.id, group.name, 52.dp)
            Column {
                Title(group.name, size = 24.sp)
                Text(group.summary(), fontSize = 13.sp, color = InkSoft)
            }
        }
        SectionLabel("WHO'S IN")
        Column(
            modifier = Modifier.fillMaxWidth().clip(CardShape).background(Color.White).border(2.dp, Ink, CardShape)
        ) {
            members.forEachIndexed { i, member ->
                if (i > 0) HorizontalDivider(color = Hairline)
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PersonBadge(member.name, 34.dp)
                    Text(
                        if (member.isMe) "${member.name} (you)" else member.name,
                        fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    if (member.isOwner) {
                        Box(Modifier.padding(end = 8.dp)) { Tag("OWNER", Paper, Ink) }
                    } else if (group.isOwner) {
                        TextButton(onClick = { removing = member }, enabled = !busy) {
                            Text("Remove", fontSize = 13.sp, color = Danger)
                        }
                    }
                }
            }
        }
    }

    removing?.let { member ->
        ConfirmDialog(
            title = "Remove ${member.name}?",
            text = "They stop getting this group's memories. What they added stays. The current invite code stops working too.",
            confirm = "Remove",
            onConfirm = { removing = null; onRemove(member) },
            onDismiss = { removing = null }
        )
    }
    if (leaving) {
        ConfirmDialog(
            title = "Leave ${group.name}?",
            text = if (members.size <= 1) {
                "You're the only one here, so nobody will be able to open its memories again."
            } else {
                "Its memories disappear from this phone but stay with the group. You need a new code to come back."
            },
            confirm = "Leave",
            onConfirm = { leaving = false; onLeave() },
            onDismiss = { leaving = false }
        )
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Title(title, size = 20.sp) },
        text = { Text(text, color = Ink) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = Danger) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Paper,
        shape = CardShape
    )
}
