package ru.babushkaneyro.voiceanswerer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.babushkaneyro.voiceanswerer.R
import ru.babushkaneyro.voiceanswerer.data.ServerUrlPrefs
import ru.babushkaneyro.voiceanswerer.data.checkKey
import ru.babushkaneyro.voiceanswerer.data.checkServer
import ru.babushkaneyro.voiceanswerer.tts.TtsSpeaker

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var checkMessage by remember { mutableStateOf<String?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    var isCheckingKey by remember { mutableStateOf(false) }
    var checkKeyMessage by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()
    val tts = remember { TtsSpeaker(app) }

    LaunchedEffect(Unit) {
        url = ServerUrlPrefs.get(context)
        tts.init { }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = stringResource(R.string.settings_server_hint),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = url,
            onValueChange = {
                url = it
                checkMessage = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.settings_server_url)) },
            placeholder = { Text("https://your-vps.com:8000") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
        )
        Button(
            onClick = {
                isChecking = true
                checkMessage = null
                scope.launch {
                    checkMessage = checkServer(url)
                    isChecking = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isChecking
        ) {
            if (isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp).padding(end = 8.dp),
                    strokeWidth = 2.dp
                )
            }
            Text(
                text = if (isChecking) stringResource(R.string.settings_check_loading) else stringResource(R.string.settings_check_server),
                fontSize = 16.sp
            )
        }
        checkMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = if (msg.startsWith("Сервер доступен")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Button(
            onClick = {
                isCheckingKey = true
                checkKeyMessage = null
                scope.launch {
                    val result = checkKey(url)
                    checkKeyMessage = result
                    isCheckingKey = false
                    tts.speak(
                        result,
                        onDone = { },
                        onError = { }
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isCheckingKey
        ) {
            if (isCheckingKey) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp).padding(end = 8.dp),
                    strokeWidth = 2.dp
                )
            }
            Text(
                text = if (isCheckingKey) stringResource(R.string.settings_check_key_loading) else stringResource(R.string.settings_check_key),
                fontSize = 16.sp
            )
        }
        checkKeyMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth()
            )
        }
        TextButton(
            onClick = {
                ServerUrlPrefs.set(context, url)
                onBack()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_save), fontSize = 20.sp)
        }
        TextButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_back), fontSize = 18.sp)
        }
    }
}
