package com.hdgdev.confession.ui.screen.confession

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hdgdev.confession.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExaminationConscienceScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.examination_of_conscience)) },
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Introduction
            Text(
                text = stringResource(R.string.examination_intro),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            // Commandements de Dieu
            SectionTitle("Commandements de Dieu")
            CommandmentItem("1er", stringResource(R.string.commandment_1))
            CommandmentItem("2e", stringResource(R.string.commandment_2))
            CommandmentItem("3e", stringResource(R.string.commandment_3))
            CommandmentItem("4e", stringResource(R.string.commandment_4))
            CommandmentItem("5e", stringResource(R.string.commandment_5))
            CommandmentItem("6e et 9e", stringResource(R.string.commandment_6_9))
            CommandmentItem("7e et 10e", stringResource(R.string.commandment_7_10))
            CommandmentItem("8e", stringResource(R.string.commandment_8))

            // Commandements de l’Église
            SectionTitle("Commandements de l’Église")
            Text(
                text = stringResource(R.string.church_precepts),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Devoirs d’état
            SectionTitle("Devoirs d’état")
            Text(
                text = stringResource(R.string.state_duties),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Maîtrise du tempérament (Péchés capitaux)
            SectionTitle("Maîtrise de son tempérament")
            Text(
                text = stringResource(R.string.capital_sins),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
            )
            // Source finale
            Text(
                text = stringResource(R.string.examination_source),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp, bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 12.dp)
    )
}

@Composable
private fun CommandmentItem(number: String, content: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = number,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = content,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
        )
    }
}