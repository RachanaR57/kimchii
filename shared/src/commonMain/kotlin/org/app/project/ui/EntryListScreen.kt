package org.app.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.app.project.data.SyncStatus
import org.app.project.model.Entry
import org.app.project.model.EntryType
import org.app.project.model.Group
import org.app.project.presentation.EntryListViewModel
import org.app.project.theme.Danger
import org.app.project.theme.Hairline
import org.app.project.theme.Ink
import org.app.project.theme.InkSoft
import org.app.project.theme.Paper

@Composable
fun EntryListScreen(
    viewModel: EntryListViewModel,
    group: Group?,
    profileIcon: @Composable () -> Unit,
    onGroupClick: () -> Unit,
    onLogClick: () -> Unit,
    onEntryClick: (String) -> Unit
) {
    val entries by viewModel.entries.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val query by viewModel.query.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(Paper)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HomeHeader(group, onGroupClick, profileIcon)
            Title("Memories")

            // Only shown when the last sync failed; it goes away once a sync succeeds.
            (syncStatus as? SyncStatus.Failed)?.let { failed ->
                SyncErrorBanner(reason = failed.reason, onRetry = { viewModel.retrySync() })
            }

            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.onQueryChange(it) },
                placeholder = { Text("a dish · a city · anything…", color = InkSoft) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape
            )

            if (entries.isEmpty()) {
                Text(
                    if (query.isBlank()) "Nothing here yet. Tap + Log to add the first memory."
                    else "No memory mentions that.",
                    fontSize = 14.sp, color = InkSoft
                )
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                // room at the end so the last card can scroll clear of the "+ Log" button
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    EntryCard(entry, isMine = entry.createdBy == group?.myName, onClick = { onEntryClick(entry.id) })
                }
            }
        }

        Button(
            onClick = onLogClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
                .heightIn(min = 48.dp)
        ) {
            Text("+ Log")
        }
    }
}

/** The open group as a folder tab standing on a line across the screen. Tapping it switches groups. */
@Composable
private fun HomeHeader(group: Group?, onGroupClick: () -> Unit, profileIcon: @Composable () -> Unit) {
    val (tabColor, _) = group?.let { badgeColorsFor(it.id) } ?: (Color.White to Ink)
    val tabShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)

    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(modifier = Modifier.align(Alignment.BottomCenter), thickness = 2.dp, color = Ink)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(44.dp)
                    .clip(tabShape)
                    .background(tabColor)
                    .border(2.dp, Ink, tabShape)
                    .clickable(role = Role.Button, onClickLabel = "Switch group", onClick = onGroupClick)
                    .padding(start = 14.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    group?.name ?: "My memories",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                ChevronDown()
            }
            Box(Modifier.padding(start = 16.dp, bottom = 8.dp)) { profileIcon() }
        }
    }
}

@Composable
private fun SyncErrorBanner(reason: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, Danger, RoundedCornerShape(4.dp))
            .background(Color.White, RoundedCornerShape(4.dp))
            .padding(start = 12.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Couldn't sync. Your memories are safe on this phone.",
                fontSize = 13.sp,
                color = Danger
            )
            // The short reason from the server or network, to help work out what went wrong.
            Text(
                reason,
                fontSize = 11.sp,
                color = InkSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(4.dp)) {
            Text("Retry", color = Ink)
        }
    }
}

@Composable
private fun EntryCard(entry: Entry, isMine: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Color.White)
            .border(2.dp, Ink, CardShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TypeTag(isFood = entry.type == EntryType.FOOD)
            entry.rating?.let {
                Box(
                    modifier = Modifier.size(26.dp).border(1.5.dp, Ink, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text(it.toString(), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium, color = Ink) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Title(
                entry.restaurantName ?: entry.title ?: entry.city,
                size = 18.sp, weight = FontWeight.SemiBold, maxLines = 2
            )
            Text(
                "${entry.city}${entry.notes?.let { " · $it" } ?: ""}",
                fontSize = 13.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(color = Hairline)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PersonBadge(entry.createdBy, 20.dp)
            Text(
                if (isMine) "Added by you" else "Added by ${entry.createdBy}",
                fontSize = 12.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}
