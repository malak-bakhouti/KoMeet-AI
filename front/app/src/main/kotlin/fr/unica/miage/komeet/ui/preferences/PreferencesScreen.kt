package fr.unica.miage.komeet.ui.preferences

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.unica.miage.komeet.data.repository.ProfileRepository
import fr.unica.miage.komeet.ui.theme.TinderFlame
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import fr.unica.miage.komeet.data.local.SessionDataStore
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val repository: ProfileRepository = koinInject()
    val session: SessionDataStore = koinInject()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var ageRange by remember { mutableStateOf(18f..100f) }
    var country by remember { mutableStateOf("France") }

    var gender by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }

    var cities by remember { mutableStateOf<List<String>>(emptyList()) }
    var departments by remember { mutableStateOf<List<String>>(emptyList()) }

    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        isLoading = true
        errorMessage = null

        val local = session.searchFiltersFlow.first()
        gender = local.gender
        city = local.city
        department = local.department

        repository.getPreferences().fold(
            onSuccess = { preferences ->
                val minimum = (preferences.minAge ?: 18)
                    .coerceIn(18, 100)
                val maximum = (preferences.maxAge ?: 100)
                    .coerceIn(minimum, 100)

                ageRange = minimum.toFloat()..maximum.toFloat()
                country = preferences.country.orEmpty()
            },
            onFailure = { error ->
                errorMessage = error.message
                    ?: "Impossible de charger les préférences."
            }
        )

        val available = mutableListOf<fr.unica.miage.komeet.data.remote.dto.ProfileDto>()
        var page = 1
        do {
            val response = repository.getProfiles(page = page, pageSize = 30).getOrNull() ?: break
            available += response.items
            page++
        } while (page <= response.pagination.totalPages)
        cities = available.map { it.location.city }.filter { it.isNotBlank() }.distinct().sorted()
        departments = available.mapNotNull { it.location.department }.filter { it.isNotBlank() }.distinct().sorted()
        isLoading = false
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Préférences de recherche",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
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
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(onClick = { reloadKey++ }) {
                        Text("Réessayer")
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "Qui souhaites-tu découvrir ?",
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Tranche d’âge",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "${ageRange.start.roundToInt()} à " +
                                        "${ageRange.endInclusive.roundToInt()} ans",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TinderFlame
                            )

                            RangeSlider(
                                value = ageRange,
                                onValueChange = { ageRange = it },
                                valueRange = 18f..100f,
                                steps = 81,
                                enabled = !isSaving,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Déplace les deux curseurs pour choisir " +
                                        "l’âge minimum et l’âge maximum.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Pays recherché",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = country,
                                onValueChange = { country = it },
                                label = { Text("Pays") },
                                placeholder = { Text("France") },
                                singleLine = true,
                                enabled = !isSaving,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Indique le nom du pays, par exemple France.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Genre recherché", fontWeight = FontWeight.Bold)
                            listOf("" to "Tous", "female" to "Femmes", "male" to "Hommes").forEach { (value, label) ->
                                TextButton(onClick = { gender = value }, enabled = !isSaving) {
                                    RadioButton(selected = gender == value, onClick = { gender = value }, enabled = !isSaving)
                                    Text(label)
                                }
                            }
                            LocationFilterField("Ville", city, cities, !isSaving) { city = it }
                            LocationFilterField("Département", department, departments, !isSaving) { department = it }
                            Text("Laisse la ville et le département vides pour rechercher partout.")
                        }
                    }

                    Button(
                        onClick = {
                            if (!isSaving) {
                                isSaving = true

                                scope.launch {
                                    val result = repository.updatePreferences(
                                        minAge = ageRange.start.roundToInt(),
                                        maxAge = ageRange.endInclusive.roundToInt(),
                                        country = country.trim()
                                    )

                                    val completeResult = if (result.isSuccess) {
                                        runCatching { session.saveSearchFilters(gender, city, department) }
                                            .fold(onSuccess = { result }, onFailure = { Result.failure(it) })
                                    } else result
                                    isSaving = false

                                    completeResult.fold(
                                        onSuccess = { saved ->
                                            val minimum = (saved.minAge
                                                ?: ageRange.start.roundToInt())
                                                .coerceIn(18, 100)

                                            val maximum = (saved.maxAge
                                                ?: ageRange.endInclusive.roundToInt())
                                                .coerceIn(minimum, 100)

                                            ageRange = minimum.toFloat()..
                                                    maximum.toFloat()
                                            country = saved.country.orEmpty()

                                            snackbarHostState.showSnackbar(
                                                "Préférences enregistrées."
                                            )
                                        },
                                        onFailure = { error ->
                                            snackbarHostState.showSnackbar(
                                                error.message
                                                    ?: "Échec de l’enregistrement."
                                            )
                                        }
                                    )
                                }
                            }
                        },
                        enabled = !isSaving && country.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TinderFlame
                        )
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )

                            Spacer(Modifier.width(8.dp))
                        }

                        Text(
                            if (isSaving) "Enregistrement…"
                            else "Enregistrer les préférences"
                        )
                    }

                    TextButton(
                        onClick = onBack,
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Retour aux profils")
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationFilterField(
    label: String,
    value: String,
    suggestions: List<String>,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        OutlinedTextField(value = value, onValueChange = onValueChange,
            label = { Text("$label (facultatif)") }, singleLine = true,
            enabled = enabled, modifier = Modifier.fillMaxWidth())
        Box {
            TextButton(onClick = { expanded = true }, enabled = enabled) { Text("Choisir dans la liste") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 280.dp)) {
                DropdownMenuItem(text = { Text("Tous / Toutes") }, onClick = {
                    onValueChange(""); expanded = false
                })
                suggestions.forEach { choice ->
                    DropdownMenuItem(text = { Text(choice) }, onClick = {
                        onValueChange(choice); expanded = false
                    })
                }
            }
        }
    }
}
