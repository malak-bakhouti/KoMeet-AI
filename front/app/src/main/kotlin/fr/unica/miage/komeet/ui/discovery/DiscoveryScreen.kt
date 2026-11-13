package fr.unica.miage.komeet.ui.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.ui.theme.LikeGreen
import fr.unica.miage.komeet.ui.theme.PassRed
import fr.unica.miage.komeet.ui.theme.TinderCoral
import fr.unica.miage.komeet.ui.theme.TinderFlame
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    viewModel: DiscoveryViewModel,
    onNavigateToFavorites: () -> Unit,
    onNavigateToPreferences: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToConversations: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentProfile = uiState.currentProfile

    // Empêche plusieurs Likes pendant l'enregistrement du favori.
    var actionInProgress by remember(currentProfile?.id) {
        mutableStateOf(false)
    }

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            actionInProgress = false
        }
    }

    LaunchedEffect(uiState.lastActionMessage) {
        uiState.lastActionMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = TinderFlame,
                            modifier = Modifier.size(28.dp)
                        )

                        Spacer(modifier = Modifier.size(8.dp))

                        Text(
                            text = "KoMeet",
                            fontWeight = FontWeight.ExtraBold,
                            color = TinderFlame,
                            fontSize = 24.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToConversations) {
                        Icon(Icons.Default.Chat, contentDescription = "Mes discussions")
                    }
                    IconButton(onClick = onNavigateToFavorites) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Mes favoris",
                            tint = TinderCoral
                        )
                    }

                    IconButton(onClick = onNavigateToPreferences) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Préférences"
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.logout(onLogout)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Déconnexion"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(color = TinderFlame)
                }

                uiState.errorMessage != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "Erreur",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                actionInProgress = false
                                viewModel.loadProfiles()
                            }
                        ) {
                            Text("Réessayer")
                        }
                    }
                }

                currentProfile != null -> {
                    var offsetX by remember(currentProfile.id) {
                        mutableStateOf(0f)
                    }

                    val swipeThreshold = 300f

                    val onLike: () -> Unit = {
                        if (!actionInProgress) {
                            actionInProgress = true
                            viewModel.likeCurrentProfile()
                        }
                    }

                    val onPass: () -> Unit = {
                        if (!actionInProgress) {
                            viewModel.passCurrentProfile()
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProfileCard(
                            profile = currentProfile,
                            onCardClick = {
                                if (!actionInProgress) {
                                    onNavigateToDetail(currentProfile.id)
                                }
                            },
                            swipeOffset = offsetX,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer {
                                    translationX = offsetX
                                    rotationZ = (offsetX / 30f)
                                        .coerceIn(-15f, 15f)
                                }
                                .pointerInput(
                                    currentProfile.id,
                                    actionInProgress
                                ) {
                                    if (!actionInProgress) {
                                        detectDragGestures(
                                            onDragEnd = {
                                                when {
                                                    offsetX > swipeThreshold -> {
                                                        onLike()
                                                    }

                                                    offsetX < -swipeThreshold -> {
                                                        onPass()
                                                    }
                                                }

                                                offsetX = 0f
                                            },
                                            onDragCancel = {
                                                offsetX = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                offsetX += dragAmount.x
                                            }
                                        )
                                    }
                                }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = 8.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingActionButton(
                                onClick = onPass,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = PassRed,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Passer le profil",
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            FloatingActionButton(
                                onClick = {
                                    if (!actionInProgress) {
                                        offsetX = 0f
                                        viewModel.loadProfiles()
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme
                                    .onSurface.copy(alpha = 0.6f),
                                shape = CircleShape,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Recharger",
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            FloatingActionButton(
                                onClick = onLike,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = LikeGreen,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp)
                            ) {
                                if (actionInProgress) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = LikeGreen,
                                        strokeWidth = 3.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Aimer le profil",
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Vous avez vu tous les profils !",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Rechargez les profils ou ajustez vos préférences.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                                .copy(alpha = 0.7f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                actionInProgress = false
                                viewModel.loadProfiles()
                            }
                        ) {
                            Text("Recharger les profils")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileCard(
    profile: ProfileDto,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier,
    swipeOffset: Float = 0f
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 8.dp
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = profile.pictureUrl,
                contentDescription = "${profile.firstName} ${profile.lastName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Indicateur visible pendant le glissement.
            if (abs(swipeOffset) > 20f) {
                val isLike = swipeOffset > 0f
                val indicatorColor = if (isLike) LikeGreen else PassRed

                Text(
                    text = if (isLike) "LIKE" else "NOPE",
                    color = indicatorColor,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .align(
                            if (isLike) {
                                Alignment.TopStart
                            } else {
                                Alignment.TopEnd
                            }
                        )
                        .padding(24.dp)
                        .graphicsLayer {
                            alpha = (abs(swipeOffset) / 150f)
                                .coerceIn(0f, 1f)
                            rotationZ = if (isLike) -12f else 12f
                        }
                        .background(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(
                            width = 3.dp,
                            color = indicatorColor,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(
                            horizontal = 16.dp,
                            vertical = 8.dp
                        )
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${profile.firstName} ${profile.lastName}, ${profile.age}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = onCardClick) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Voir le détail",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = TinderCoral,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.size(4.dp))

                    val departmentText = profile.location.department
                        ?.let { " ($it)" }
                        ?: ""

                    Text(
                        text = "${profile.location.city}$departmentText",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                if (!profile.phone.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Téléphone : ${profile.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}