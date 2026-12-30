package app.recipekeeper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(hasApiKey: Boolean, onSaveKey: (String) -> Unit, onRemoveKey: () -> Unit, onBack: () -> Unit) {
    // Deliberately not rememberSaveable, which could write the key to disk unencrypted.
    var key by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current

    Scaffold(topBar = { BackBar("Settings", onBack) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Claude API key", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    "Claude reads your photos, pages and videos using your own Claude Console account, " +
                        "which charges a small amount per recipe. The key is stored encrypted on this phone.",
                )
                TextButton({ uriHandler.openUri("https://platform.claude.com/settings/keys") }) { Text("Get a key from the Claude Console") }
                if (hasApiKey) {
                    Text("A key is saved.", color = MaterialTheme.colorScheme.secondary)
                    OutlinedButton(onRemoveKey) { Text("Remove key") }
                }
                OutlinedTextField(
                    key,
                    { key = it },
                    Modifier.fillMaxWidth(),
                    label = { Text(if (hasApiKey) "New API key" else "API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Button({ onSaveKey(key); key = "" }, enabled = key.isNotBlank()) { Text("Save key") }
            }
        }
    }
}
