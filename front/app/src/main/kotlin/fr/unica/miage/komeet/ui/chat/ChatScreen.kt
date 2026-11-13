package fr.unica.miage.komeet.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.unica.miage.komeet.ui.theme.TinderFlame

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(profileId: String, onBack: () -> Unit, viewModel: ChatViewModel) {
    val state by viewModel.state.collectAsState()
    val list = rememberLazyListState()
    val messages = state.history?.messages.orEmpty()
    LaunchedEffect(profileId) { viewModel.load(profileId) }
    LaunchedEffect(messages.lastOrNull()?.id, state.sending) {
        if (messages.isNotEmpty()) list.animateScrollToItem(messages.size + (if (state.history?.hasMore == true) 1 else 0) + (if (state.sending) 1 else 0))
    }
    Scaffold(
        topBar = { TopAppBar(title = {
            Column {
                Text(state.history?.persona?.name ?: "Discussion", fontWeight = FontWeight.Bold)
                Text("Personnage fictif · IA", style = MaterialTheme.typography.labelSmall)
            }
        }, navigationIcon = { IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour")
        } }) },
        bottomBar = {
            Surface(shadowElevation = 4.dp) {
                Column(Modifier.navigationBarsPadding().imePadding().padding(12.dp)) {
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = state.draft, onValueChange = viewModel::draft,
                            label = { Text("Ton message") }, enabled = !state.sending,
                            maxLines = 4, modifier = Modifier.weight(1f),
                            supportingText = { Text("${state.draft.length}/2000") })
                        IconButton(onClick = viewModel::send,
                            enabled = !state.sending && state.history != null && state.draft.isNotBlank()) {
                            if (state.sending) CircularProgressIndicator(Modifier.size(24.dp))
                            else Icon(Icons.AutoMirrored.Filled.Send, "Envoyer", tint = TinderFlame)
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (state.history == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Button(onClick = { viewModel.load(profileId) }) { Text("Réessayer le chargement") }
            }
        } else {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("Humeur : ${state.history?.persona?.mood} · ${state.history?.persona?.style}",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (state.history?.hasMore == true) item {
                    TextButton(onClick = viewModel::older, enabled = !state.olderLoading) { Text("Messages précédents") }
                }
                if (messages.isEmpty()) item { Text("Dis bonjour pour commencer la conversation !") }
                items(messages, key = { it.id }) { message ->
                    val mine = message.role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Surface(shape = RoundedCornerShape(18.dp),
                            color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.widthIn(max = 300.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(if (mine) "Toi" else state.history?.persona?.name.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(message.content)
                                Text(message.createdAt.take(16).replace('T', ' ')+" UTC",
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (state.sending) item { Text("${state.history?.persona?.name} écrit…", color = TinderFlame) }
            }
        }
    }
}
