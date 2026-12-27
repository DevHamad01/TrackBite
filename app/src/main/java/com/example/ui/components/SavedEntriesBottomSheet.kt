package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SavedEntry
import com.example.ui.theme.CardBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedEntriesBottomSheet(
    isOpen: Boolean,
    savedEntries: List<SavedEntry>,
    recentEntries: List<SavedEntry>,
    onDismiss: () -> Unit,
    onSelectEntryPrompt: (String) -> Unit,
    onSetSaved: (prompt: String, saved: Boolean) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState()
) {
    if (!isOpen) return

    val savedPrompts = savedEntries.map { it.promptText.lowercase() }.toSet()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.White) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp)
        ) {
            item {
                SheetTitle("Saved Entries")
                if (savedEntries.isEmpty()) NoSavedEntries()
            }
            items(savedEntries, key = { "saved-${it.id}" }) { entry ->
                EntryRow(entry.promptText, isSaved = true, FontWeight.Medium, onSelectEntryPrompt, onSetSaved)
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
                SheetTitle("Recent Entries")
                if (recentEntries.isEmpty()) {
                    Text(text = "Meals you log will appear here", fontSize = 15.sp, color = TextSecondary)
                }
            }
            items(recentEntries, key = { "recent-${it.id}" }) { entry ->
                val isSaved = entry.promptText.lowercase() in savedPrompts
                EntryRow(entry.promptText, isSaved, FontWeight.Normal, onSelectEntryPrompt, onSetSaved)
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text = text,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
private fun NoSavedEntries() {
    Column {
        Text(text = "You do not have any saved entries", fontSize = 15.sp, color = TextSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text(text = "Tap ", fontSize = 15.sp, color = TextSecondary)
            Icon(
                imageVector = Icons.Default.BookmarkAdd,
                contentDescription = "Bookmark",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(text = " to save an entry", fontSize = 15.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun EntryRow(
    prompt: String,
    isSaved: Boolean,
    weight: FontWeight,
    onSelect: (String) -> Unit,
    onSetSaved: (String, Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(prompt) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = prompt,
            fontSize = 16.sp,
            fontWeight = weight,
            color = TextPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp)
        )
        IconButton(onClick = { onSetSaved(prompt, !isSaved) }) {
            Icon(
                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkAdd,
                contentDescription = if (isSaved) "Remove from saved entries" else "Save entry",
                tint = TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
    HorizontalDivider(color = CardBorder, thickness = 0.5.dp)
}
