package com.camera.qrscanner.barcode.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import com.camera.qrscanner.barcode.ui.theme.DividerColor
import com.camera.qrscanner.barcode.ui.theme.TextPrimary
import com.camera.qrscanner.barcode.ui.theme.TextSecondary
import com.camera.qrscanner.barcode.ui.theme.TopBarSurface
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class NoteCreateUiState(
    val noteId: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val title: String = "",
    val content: String = "",
)

@HiltViewModel
class NoteCreateViewModel @Inject constructor(
    private val repo: MoneyRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val navNoteId: Int? = savedStateHandle.get<Int>("noteId")?.takeIf { it != -1 }

    private val _uiState = MutableStateFlow(NoteCreateUiState(noteId = navNoteId))
    val uiState: StateFlow<NoteCreateUiState> = _uiState.asStateFlow()

    init {
        navNoteId?.let { id ->
            viewModelScope.launch {
                repo.getNote(id)?.let { note ->
                    _uiState.value = NoteCreateUiState(
                        noteId = note.id,
                        createdAt = note.createdAt,
                        title = note.title,
                        content = note.content,
                    )
                }
            }
        }
    }

    fun onTitleChanged(value: String) {
        _uiState.value = _uiState.value.copy(title = value)
    }

    fun onContentChanged(value: String) {
        _uiState.value = _uiState.value.copy(content = value)
    }

    /** Không lưu ghi chú trống (không có tiêu đề và nội dung) — khớp hành vi app ghi chú thật. */
    fun saveAndFinish(onDone: () -> Unit) {
        val state = _uiState.value
        if (state.title.isBlank() && state.content.isBlank()) {
            onDone()
            return
        }
        viewModelScope.launch {
            val id = state.noteId
            if (id == null) {
                repo.addNote(title = state.title, content = state.content)
            } else {
                repo.updateNote(id = id, title = state.title, content = state.content, createdAt = state.createdAt)
            }
            onDone()
        }
    }
}

@Composable
fun NoteCreateScreen(
    onDone: () -> Unit,
    viewModel: NoteCreateViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val dateLabel = remember(uiState.createdAt) { formatNoteCreateDate(uiState.createdAt) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TopBarSurface)
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { viewModel.saveAndFinish(onDone) }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                }
                Text(
                    text = "Ghi chú",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier
                    .border(width = 1.dp, color = DividerColor, shape = RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            val transparentFieldColors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
            )

            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChanged,
                placeholder = { Text("Chức vụ", color = TextSecondary) },
                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                colors = transparentFieldColors,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Divider(color = DividerColor.copy(alpha = 0.4f))

            OutlinedTextField(
                value = uiState.content,
                onValueChange = viewModel::onContentChanged,
                placeholder = { Text("Ghi chú", color = TextSecondary) },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = transparentFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

private fun formatNoteCreateDate(epochMillis: Long): String {
    val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val dow = when (date.dayOfWeek.value) {
        1 -> "T.2"
        2 -> "T.3"
        3 -> "T.4"
        4 -> "T.5"
        5 -> "T.6"
        6 -> "T.7"
        else -> "CN"
    }
    return "${date.dayOfMonth}.${date.monthValue} ($dow)"
}
