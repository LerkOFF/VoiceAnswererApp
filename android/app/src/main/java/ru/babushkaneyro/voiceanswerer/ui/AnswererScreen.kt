package ru.babushkaneyro.voiceanswerer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.babushkaneyro.voiceanswerer.R

@Composable
fun AnswererScreen(
    viewModel: AnswererViewModel,
    onOpenSettings: () -> Unit,
    onOpenJournal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(32.dp),
                content = {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.btn_settings),
                        modifier = Modifier.size(18.dp),
                        tint = Color.DarkGray
                    )
                }
            )
            IconButton(
                onClick = onOpenJournal,
                modifier = Modifier.size(32.dp),
                content = {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = stringResource(R.string.btn_journal),
                        modifier = Modifier.size(18.dp),
                        tint = Color.DarkGray
                    )
                }
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StatusLabel(
                state = state,
                statusMessage = statusMessage,
                modifier = Modifier.fillMaxWidth().weight(0.2f).fillMaxHeight()
            )
            BigButton(
                state = state,
                onClick = { viewModel.onButtonClick() },
                modifier = Modifier.fillMaxWidth().weight(0.8f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun StatusLabel(
    state: AnswererState,
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    val (text, color) = when (state) {
        AnswererState.IDLE -> "Нажмите кнопку и скажите вопрос" to Color.DarkGray
        AnswererState.LISTENING -> "Слушаю…" to Color(0xFF1B5E20)
        AnswererState.THINKING -> "Думаю…" to Color(0xFF0D47A1)
        AnswererState.SPEAKING -> "Отвечаю" to Color(0xFF1B5E20)
        AnswererState.ERROR -> (statusMessage ?: "Ошибка") to Color(0xFFB71C1C)
    }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            textAlign = TextAlign.Center,
            fontSize = 22.sp,
            color = color
        )
    }
}

@Composable
private fun BigButton(
    state: AnswererState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonText = when (state) {
        AnswererState.IDLE, AnswererState.ERROR -> stringResource(R.string.btn_listen)
        AnswererState.LISTENING -> stringResource(R.string.btn_stop)
        AnswererState.THINKING, AnswererState.SPEAKING -> stringResource(R.string.btn_stop)
    }
    val backgroundColor = when (state) {
        AnswererState.IDLE -> Color.Black
        AnswererState.LISTENING -> Color(0xFF9E9E9E)
        AnswererState.THINKING, AnswererState.SPEAKING -> Color(0xFFBBDEFB)
        AnswererState.ERROR -> Color(0xFFFFCDD2)
    }
    val contentColor = when (state) {
        AnswererState.LISTENING -> Color.Black
        else -> Color.White
    }
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 56.dp, horizontal = 40.dp)
    ) {
        Text(
            text = buttonText,
            fontSize = 42.sp,
            textAlign = TextAlign.Center
        )
    }
}
