// fichier : ui/screen/settings/SettingsScreen.kt

package com.hdgdev.confession.ui.screen.settings

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hdgdev.confession.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    val resetState by viewModel.resetState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(resetState) {
        when (val state = resetState) {
            is ResetState.Success -> {
                android.widget.Toast.makeText(context, context.getString(R.string.hard_reset_success), android.widget.Toast.LENGTH_SHORT).show()
            }
            is ResetState.Error -> {
                android.widget.Toast.makeText(context, state.message, android.widget.Toast.LENGTH_SHORT).show()
            }
            else -> {}
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.confirm_hard_reset)) },
            text = { Text(stringResource(R.string.hard_reset_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.performHardReset()
                        showDialog = false
                    }
                ) {
                    Text(stringResource(R.string.yes))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false }
                ) {
                    Text(stringResource(R.string.no))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // 🔹 API source
            ListItem(
                headlineContent = { Text(stringResource(R.string.api_source_title)) },
                supportingContent = { Text(stringResource(R.string.api_source_description)) },
                leadingContent = {
                    Icon(imageVector = Icons.Default.Star, contentDescription = null)
                },
                modifier = Modifier.clickable {
                    com.hdgdev.confession.ui.navigation.ExternalNavigator.openWebsite(context, "https://confessio.fr")
                }
            )

            // 🔹 Horaires de messe
            ListItem(
                headlineContent = { Text(stringResource(R.string.mass_schedule_title)) },
                supportingContent = { Text(stringResource(R.string.mass_schedule_description)) },
                leadingContent = {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null)
                },
                modifier = Modifier.clickable {
                    com.hdgdev.confession.ui.navigation.ExternalNavigator.openWebsite(context, "https://www.messes.info/")
                }
            )

            // 🔹 Mot du développeur
            ListItem(
                headlineContent = { Text(stringResource(R.string.developer_note_title)) },
                supportingContent = { Text(stringResource(R.string.developer_note_content)) },
                leadingContent = {
                    Icon(imageVector = Icons.Default.Person, contentDescription = null)
                }
            )

            // 🔹 Envoyer un commentaire
            ListItem(
                headlineContent = { Text(stringResource(R.string.send_feedback)) },
                supportingContent = { Text(stringResource(R.string.feedback_email_hint)) },
                leadingContent = {
                    Icon(imageVector = Icons.Default.Email, contentDescription = null)
                },
                modifier = Modifier.clickable {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "message/rfc822"
                        putExtra(Intent.EXTRA_EMAIL, arrayOf("hdg.developpeur@gmail.com"))
                        putExtra(Intent.EXTRA_SUBJECT, "[Confession App] Retour utilisateur")
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, context.getString(R.string.send_email_chooser)))
                    }.onFailure {
                        android.widget.Toast.makeText(context, context.getString(R.string.error_no_email_app), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.hard_reset_title)) },
                supportingContent = { Text(stringResource(R.string.hard_reset_description)) },
                leadingContent = {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                },
                modifier = Modifier.clickable {
                    showDialog = true
                }
            )
        }
    }
}