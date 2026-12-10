package com.greencare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.remote.catalog.LocalBotanicalCatalog
import com.greencare.ui.components.DateFormatters
import com.greencare.ui.components.GreenCareLabeledInput
import com.greencare.ui.components.GreenCarePrimaryButton
import com.greencare.ui.components.GreenCareTopBar
import com.greencare.ui.components.PlantPhotoView
import com.greencare.ui.components.rememberPlantMediaController
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.CreamInnerCard
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.SageHighlight
import com.greencare.ui.viewmodel.PersonalGardenViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPlantScreen(
    plantId: Long,
    gardenViewModel: PersonalGardenViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val isEdit = plantId > 0L
    val prefilledSpecies by gardenViewModel.prefilledSpecies.collectAsStateWithLifecycle()
    val prefilledPhoto by gardenViewModel.prefilledPhotoUri.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var species by remember { mutableStateOf("") }
    var scientificName by remember { mutableStateOf("") }
    var acquisitionDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var location by remember { mutableStateOf("Salon") }
    var lightNeed by remember { mutableStateOf("Lumière indirecte vive") }
    var waterNeed by remember { mutableStateOf("Arrosage modéré") }
    var wateringFreqText by remember { mutableStateOf("7") }
    var healthStatus by remember { mutableStateOf("Bonne santé") }
    var notes by remember { mutableStateOf("") }
    var createdAt by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var showSpeciesMenu by remember { mutableStateOf(false) }
    var showExtraOptions by remember { mutableStateOf(false) }
    var cameraDeniedMessage by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(plantId) {
        if (isEdit) {
            gardenViewModel.loadPlantById(plantId)?.let { existing ->
                name = existing.name
                species = existing.species
                scientificName = existing.scientificName
                acquisitionDate = existing.acquisitionDate
                photoUri = existing.photoUri
                location = existing.location
                lightNeed = existing.lightNeed
                waterNeed = existing.waterNeed
                wateringFreqText = existing.wateringFrequencyDays.toString()
                healthStatus = existing.healthStatus
                notes = existing.notes
                createdAt = existing.createdAt
            }
        } else if (prefilledSpecies != null) {
            val sp = prefilledSpecies!!
            name = sp.commonName
            species = sp.commonName
            scientificName = sp.scientificName
            lightNeed = sp.lightNeed
            waterNeed = sp.waterNeed
            wateringFreqText = sp.wateringFrequencyDays.toString()
            notes = sp.maintenanceGuide
            photoUri = prefilledPhoto ?: sp.imageUrl
            gardenViewModel.clearPrefill()
        }
    }

    val mediaController = rememberPlantMediaController(
        filePrefix = "plant",
        onPhotoReady = { uriString, _ ->
            photoUri = uriString
            cameraDeniedMessage = false
        },
        onCameraPermissionDenied = {
            cameraDeniedMessage = true
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .navigationBarsPadding()
    ) {
        GreenCareTopBar(
            title = if (isEdit) "Modifier la plante" else "Ajouter une plante",
            onBackClick = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo centrée + bouton pill "Ajouter une photo" fidèle à l'image 4 (droite)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlantPhotoView(
                        photoUri = photoUri,
                        contentDescription = "Photo de la plante",
                        speciesHint = species.ifBlank { name },
                        modifier = Modifier
                            .width(210.dp)
                            .height(145.dp),
                        shape = RoundedCornerShape(18.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        onClick = { showPhotoSourceDialog = true },
                        shape = RoundedCornerShape(24.dp),
                        color = SageHighlight
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Ajouter une photo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary
                            )
                        }
                    }
                    if (cameraDeniedMessage) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Accès caméra refusé : vous pouvez sélectionner une image depuis la galerie.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            item {
                GreenCareLabeledInput(
                    label = "Nom personnel *",
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    placeholder = "Ex : Mon aloe"
                )
            }

            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GreenCareLabeledInput(
                        label = "Espèce *",
                        value = species,
                        onValueChange = { species = it; errorMessage = null },
                        placeholder = "Ex : Aloe vera",
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Choisir une espèce",
                                tint = InkSecondary,
                                modifier = Modifier.clickable { showSpeciesMenu = true }
                            )
                        }
                    )
                    DropdownMenu(
                        expanded = showSpeciesMenu,
                        onDismissRequest = { showSpeciesMenu = false },
                        containerColor = CreamInnerCard
                    ) {
                        LocalBotanicalCatalog.allSpecies.forEach { sp ->
                            DropdownMenuItem(
                                text = { Text(sp.commonName) },
                                onClick = {
                                    species = sp.commonName
                                    scientificName = sp.scientificName
                                    lightNeed = sp.lightNeed
                                    waterNeed = sp.waterNeed
                                    wateringFreqText = sp.wateringFrequencyDays.toString()
                                    showSpeciesMenu = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                GreenCareLabeledInput(
                    label = "Date d'acquisition *",
                    value = DateFormatters.formatShort(acquisitionDate),
                    onValueChange = {},
                    readOnly = true,
                    onClick = { showDatePicker = true },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Choisir une date",
                            tint = ForestGreen
                        )
                    }
                )
            }

            item {
                Text(
                    text = if (showExtraOptions) "Masquer les détails complémentaires ▲" else "Plus d'options (emplacement, lumière, eau) ▼",
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                    modifier = Modifier
                        .clickable { showExtraOptions = !showExtraOptions }
                        .padding(vertical = 4.dp)
                )
            }

            if (showExtraOptions) {
                item {
                    GreenCareLabeledInput(
                        label = "Emplacement",
                        value = location,
                        onValueChange = { location = it },
                        placeholder = "Ex : Salon lumineux"
                    )
                }
                item {
                    GreenCareLabeledInput(
                        label = "Besoin en lumière",
                        value = lightNeed,
                        onValueChange = { lightNeed = it }
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GreenCareLabeledInput(
                            label = "Arrosage",
                            value = waterNeed,
                            onValueChange = { waterNeed = it },
                            modifier = Modifier.weight(2f)
                        )
                        GreenCareLabeledInput(
                            label = "Fréq. (j)",
                            value = wateringFreqText,
                            onValueChange = { wateringFreqText = it.filter { c -> c.isDigit() } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    GreenCareLabeledInput(
                        label = "Notes",
                        value = notes,
                        onValueChange = { notes = it },
                        singleLine = false,
                        minLines = 3
                    )
                }
            }

            if (errorMessage != null) {
                item {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        GreenCarePrimaryButton(
            text = "Enregistrer",
            onClick = {
                if (name.isBlank() || species.isBlank()) {
                    errorMessage = "Veuillez renseigner le nom personnel et l'espèce."
                    return@GreenCarePrimaryButton
                }
                val freq = wateringFreqText.toIntOrNull()?.coerceIn(1, 90) ?: 7
                val entity = PlantEntity(
                    id = if (isEdit) plantId else 0L,
                    name = name.trim(),
                    species = species.trim(),
                    scientificName = scientificName.trim(),
                    acquisitionDate = acquisitionDate,
                    photoUri = photoUri,
                    location = location.trim().ifBlank { "Intérieur" },
                    lightNeed = lightNeed.trim(),
                    waterNeed = waterNeed.trim(),
                    wateringFrequencyDays = freq,
                    healthStatus = healthStatus,
                    notes = notes.trim(),
                    createdAt = createdAt
                )
                gardenViewModel.savePlant(
                    plant = entity,
                    createInitialWateringSchedule = !isEdit
                ) { savedId ->
                    onSaved(savedId)
                }
            },
            cornerRadius = 26.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        )
    }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Choisir une photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            showPhotoSourceDialog = false
                            mediaController.captureWithCamera()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Prendre une photo (Caméra)")
                    }
                    OutlinedButton(
                        onClick = {
                            showPhotoSourceDialog = false
                            mediaController.pickFromGallery()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Choisir depuis la galerie")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoSourceDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = acquisitionDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { acquisitionDate = it }
                        showDatePicker = false
                    }
                ) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
