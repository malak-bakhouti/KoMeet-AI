package fr.unica.miage.komeet.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(onBack: () -> Unit, onChat: (String) -> Unit, viewModel: ConversationsViewModel) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }
    Scaffold(topBar = { TopAppBar(title = { Text("Mes discussions") }, navigationIcon = {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
    }, actions = { IconButton(onClick = viewModel::load) { Icon(Icons.Default.Refresh, "Actualiser") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            state.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
            if (!state.loading && state.items.isEmpty() && state.error == null) item {
                Text("Pas encore de discussion. Ouvre une fiche profil ou tes favoris, puis touche Discuter.")
            }
            items(state.items, key = { it.profileId }) { c ->
                Card(onClick = { onChat(c.profileId) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AsyncImage(model = c.pictureUrl, contentDescription = null, modifier = Modifier.size(56.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            Text(c.lastMessage, maxLines = 2)
                            Text(c.updatedAt.take(16).replace('T', ' ')+" UTC", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
