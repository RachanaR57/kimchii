package org.app.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.statusBarsPadding
import org.app.project.model.Entry
import org.app.project.model.EntryType
import org.app.project.presentation.EntryListViewModel
import org.app.project.theme.Ink
import org.app.project.theme.InkSoft
import org.app.project.theme.Lime
import org.app.project.theme.Paper
import org.app.project.theme.RosePale
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
@Composable
fun EntryDetailScreen(
    entryId: String,
    viewModel: EntryListViewModel,
    onBack: () -> Unit
) {
    var entry by remember { mutableStateOf<Entry?>(null) }
    var editing by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    var editRating by remember { mutableStateOf<Int?>(null) }
    var loadFinished by remember { mutableStateOf(false) }

    LaunchedEffect(entryId) {
        val loaded = viewModel.getEntry(entryId)
        entry = loaded
        notesText = loaded?.notes ?: ""
        editRating = loaded?.rating?.coerceIn(1, MAX_RATING)
        loadFinished = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        BackButton(onBack)

        val e = entry
        if (e == null) {
            Spacer(Modifier.height(24.dp))
            Text(if (loadFinished) "This memory no longer exists." else "Loading…", color = InkSoft)
        } else if (editing) {
            Spacer(Modifier.height(16.dp))
            Title("Editing: ${e.city}", size = 20.sp)
            Spacer(Modifier.height(16.dp))
            SectionLabel("RATING")
            Spacer(Modifier.height(10.dp))
            StarRating(
                rating = editRating,
                onRatingChange = { editRating = it },
                fillColor = if (e.type == EntryType.FOOD) RosePale else Lime
            )
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes") },
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val now = Clock.System.now().toEpochMilliseconds()
                        val updated = e.copy(
                            rating = editRating,
                            notes = notesText.trim().ifBlank { null },
                            updatedAt = now
                        )
                        viewModel.updateEntry(updated)
                        entry = updated
                        editing = false
                    },
                    shape = RoundedCornerShape(4.dp)
                ) { Text("Save") }
                OutlinedButton(
                    onClick = { editing = false },
                    shape = RoundedCornerShape(4.dp)
                ) { Text("Cancel", color = Ink) }
            }
        } else {
            Spacer(Modifier.height(16.dp))
            TypeTag(isFood = e.type == EntryType.FOOD)
            Spacer(Modifier.height(12.dp))
            Title(e.restaurantName ?: e.title ?: e.city, size = 26.sp)
            Spacer(Modifier.height(4.dp))
            Text("${e.city}, ${e.country} · ${formatDisplayDate(e.date)}", fontSize = 13.sp, color = InkSoft)

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Ink, RoundedCornerShape(4.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                e.rating?.let { DetailStat("Rating", "$it / $MAX_RATING") }
                e.dishes?.let { DetailStat("Dishes", it) }
                DetailStat("Added by", e.createdBy)
            }

            e.notes?.let {
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, Ink, RoundedCornerShape(4.dp))
                        .background(Color.White, RoundedCornerShape(4.dp))
                        .padding(14.dp)
                ) {
                    SectionLabel("NOTES")
                    Spacer(Modifier.height(5.dp))
                    Text(it, fontSize = 14.sp, color = Ink)
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        notesText = e.notes ?: ""
                        editRating = e.rating?.coerceIn(1, MAX_RATING)
                        editing = true
                    },
                    shape = RoundedCornerShape(4.dp)
                ) { Text("Edit", color = Ink) }
                Button(
                    onClick = { viewModel.deleteEntry(e.id); onBack() },
                    shape = RoundedCornerShape(4.dp)
                ) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun DetailStat(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = InkSoft, letterSpacing = 0.5.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 14.sp, color = Ink, fontWeight = FontWeight.Medium)
    }
}