package fr.unica.miage.komeet.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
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
    val dark = isSystemInDarkTheme()
    val outgoing = if (dark) Color(0xFF57263D) else Color(0xFFFFE5EF)
    val incoming = if (dark) Color(0xFF29252B) else Color.White
    val bubbleText = if (dark) Color(0xFFFFF5F8) else Color(0xFF29232B)
    val messages = state.history?.messages.orEmpty()
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(profileId) { viewModel.load(profileId) }
    LaunchedEffect(messages.lastOrNull()?.id, state.sending, imeBottom) {
        if (messages.isNotEmpty()) list.animateScrollToItem(messages.size + (if (state.history?.hasMore == true) 1 else 0) + (if (state.sending) 1 else 0))
    }
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = { TopAppBar(title = {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!state.history?.persona?.pictureUrl.isNullOrBlank()) {
                    AsyncImage(model = state.history?.persona?.pictureUrl,
                        contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(CircleShape))
                }
                Column {
                    Text(state.history?.persona?.name ?: "Discussion", fontWeight = FontWeight.Bold)
                    Text("Personnage fictif · IA", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }, navigationIcon = { IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour")
        } }) },
        bottomBar = {
            Surface(shadowElevation = 4.dp) {
                Column(Modifier.navigationBarsPadding().padding(12.dp)) {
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
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (state.history == null) {
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.Center) {
                Button(onClick = { viewModel.load(profileId) }) { Text("Réessayer le chargement") }
            }
        } else {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Card(shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Faisons connaissance", color = TinderFlame,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(state.history?.persona?.introduction.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium)
                            Text("${state.history?.persona?.mood} · ${state.history?.persona?.style}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (state.history?.hasMore == true) item {
                    TextButton(onClick = viewModel::older, enabled = !state.olderLoading) { Text("Messages précédents") }
                }
                if (messages.isEmpty()) item { Text("Dis bonjour pour commencer la conversation !") }
                items(messages, key = { it.id }) { message ->
                    val mine = message.role == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Surface(shape = RoundedCornerShape(18.dp),
                            color = if (mine) outgoing else incoming,
                            contentColor = bubbleText,
                            modifier = Modifier.widthIn(max = 300.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(if (mine) "Toi" else state.history?.persona?.name.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(message.content)
                                Text(chatTime(message.createdAt),
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (state.sending) item {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = TinderFlame, strokeWidth = 2.dp)
                        Text("${state.history?.persona?.name} écrit…", color = TinderFlame,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

private fun chatTime(value: String): String = runCatching {
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
        .format(Instant.parse(value))
}.getOrElse { value.substringAfter('T', value).take(5) }
