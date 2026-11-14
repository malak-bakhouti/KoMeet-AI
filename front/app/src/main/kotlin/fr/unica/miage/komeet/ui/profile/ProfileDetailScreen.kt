package fr.unica.miage.komeet.ui.profile

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.repository.ProfileRepository
import fr.unica.miage.komeet.ui.theme.TinderFlame
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDetailScreen(
    profileId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onChat: (String) -> Unit = {}
) {
    val repository: ProfileRepository = koinInject()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var profile by remember(profileId) {
        mutableStateOf<ProfileDto?>(null)
    }
    var isLoading by remember(profileId) { mutableStateOf(true) }
    var errorMessage by remember(profileId) {
        mutableStateOf<String?>(null)
    }
    var isLiking by remember(profileId) { mutableStateOf(false) }
    var liked by remember(profileId) { mutableStateOf(false) }
    var reloadKey by remember(profileId) { mutableStateOf(0) }

    LaunchedEffect(profileId, reloadKey) {
        isLoading = true
        errorMessage = null

        repository.getProfile(profileId).fold(
            onSuccess = {
                profile = it
            },
            onFailure = {
                errorMessage = it.message
                    ?: "Impossible de charger ce profil."
            }
        )

        isLoading = false
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            profile?.takeIf { !isLoading && errorMessage == null }?.let { currentProfile ->
                Surface(shadowElevation = 8.dp) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            if (!isLiking && !liked) {
                                isLiking = true

                                scope.launch {
                                    val result = repository.likeProfile(
                                        currentProfile.id
                                    )

                                    isLiking = false

                                    result.fold(
                                        onSuccess = {
                                            liked = true
                                            snackbarHostState.showSnackbar(
                                                "Profil ajouté aux favoris ❤️"
                                            )
                                        },
                                        onFailure = {
                                            snackbarHostState.showSnackbar(
                                                it.message
                                                    ?: "Impossible de liker ce profil."
                                            )
                                        }
                                    )
                                }
                            }
                        },
                        enabled = !isLiking && !liked,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TinderFlame)
                    ) {
                        if (isLiking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null
                            )

                            Spacer(Modifier.width(8.dp))

                            Text(
                                if (liked) "Ajouté"
                                else "Liker"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("Découvrez ce profil sur KoMeet ❤️")
                                appendLine()
                                appendLine(
                                    "${currentProfile.firstName} ${currentProfile.lastName}, ${currentProfile.age} ans"
                                )
                                append(currentProfile.location.city)
                            }

                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }

                            context.startActivity(
                                Intent.createChooser(
                                    intent,
                                    "Partager ce profil"
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Partager")
                    }

                    }
                    Button(onClick = { onChat(profileId) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TinderFlame)) {
                        Text("Discuter avec ${currentProfile.firstName}")
                    }

                    }
                }
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Détail du profil",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val currentProfile = profile

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = TinderFlame)
                }
            }

            errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = errorMessage ?: "Une erreur est survenue.",
                        color = MaterialTheme.colorScheme.error
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(onClick = { reloadKey++ }) {
                        Text("Réessayer")
                    }
                }
            }

            currentProfile != null -> {
                val location = currentProfile.location

                val street = listOfNotNull(
                    location.streetNumber?.toString(),
                    location.streetName?.takeIf { it.isNotBlank() }
                ).joinToString(" ")

                val cityLine = listOfNotNull(
                    location.postcode?.takeIf { it.isNotBlank() },
                    location.city.takeIf { it.isNotBlank() }
                ).joinToString(" ")

                val address = listOfNotNull(
                    street.takeIf { it.isNotBlank() },
                    cityLine.takeIf { it.isNotBlank() },
                    location.department?.takeIf { it.isNotBlank() },
                    location.country.takeIf { it.isNotBlank() }
                ).joinToString("\n")

                val fullName =
                    "${currentProfile.firstName} ${currentProfile.lastName}"

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AsyncImage(
                        model = currentProfile.pictureUrl,
                        contentDescription = "Photo de $fullName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )

                    Text(
                        text = "$fullName, ${currentProfile.age} ans",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TinderFlame
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ProfileInformation(
                                label = "Prénom",
                                value = currentProfile.firstName
                            )

                            ProfileInformation(
                                label = "Nom",
                                value = currentProfile.lastName
                            )

                            ProfileInformation(
                                label = "Âge",
                                value = "${currentProfile.age} ans"
                            )

                            ProfileInformation(
                                label = "Genre",
                                value = when (
                                    currentProfile.gender?.lowercase()
                                ) {
                                    "male" -> "Homme"
                                    "female" -> "Femme"
                                    else -> currentProfile.gender
                                }
                            )

                            HorizontalDivider()

                            ProfileInformation(
                                label = "Adresse e-mail",
                                value = currentProfile.email
                            )

                            ProfileInformation(
                                label = "Téléphone",
                                value = currentProfile.phone
                            )

                            ProfileInformation(
                                label = "Adresse postale",
                                value = address
                            )
                        }
                    }


                }
            }
        }
    }
}

@Composable
private fun ProfileInformation(
    label: String,
    value: String?
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = value?.takeIf { it.isNotBlank() } ?: "Non renseigné",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}