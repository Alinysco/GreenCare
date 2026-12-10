package com.greencare.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.compose.AndroidFragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greencare.data.local.room.entity.ObservationWithPlant
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.local.sqlite.LegacyObservationRecord
import com.greencare.data.model.GalleryPhotoItem
import com.greencare.ui.components.DateFormatters
import com.greencare.ui.components.GreenCareOutlinedButton
import com.greencare.ui.components.GreenCarePrimaryButton
import com.greencare.ui.components.GreenCareTopBar
import com.greencare.ui.components.PlantPhotoView
import com.greencare.ui.components.PlantSelectorPill
import com.greencare.ui.components.rememberPlantMediaController
import com.greencare.ui.fragment.PlantGalleryFragment
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.CreamInnerCard
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.SageCard
import com.greencare.ui.theme.SageHighlight
import com.greencare.ui.viewmodel.ObservationViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun ObservationHistoryScreen(
    initialPlantId: Long,
    observationViewModel: ObservationViewModel,
    onOpenDrawer: () -> Unit
) {
    val plants by observationViewModel.plants.collectAsStateWithLifecycle()
    val observations by observationViewModel.observations.collectAsStateWithLifecycle()
    val legacyRecords by observationViewModel.legacyRecords.collectAsStateWithLifecycle()
    val comparison by observationViewModel.comparison.collectAsStateWithLifecycle()

    // Par défaut sélectionner la première plante (ex: Mon aloe) si aucun filtre spécifique n'est transmis
    var selectedPlantId by remember(initialPlantId, plants) {
        mutableLongStateOf(
            when {
                initialPlantId > 0L -> initialPlantId
                plants.isNotEmpty() -> plants.first().id
                else -> -1L
            }
        )
    }

    val selectedPlant = remember(plants, selectedPlantId) {
        plants.firstOrNull { it.id == selectedPlantId }
    }

    val galleryPhotos by observationViewModel.observeGalleryPhotos(selectedPlantId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showCompareMode by remember { mutableStateOf(false) }
    var showArchivesDialog by remember { mutableStateOf(false) }
    var showAddObservationDialog by remember { mutableStateOf(false) }
    var showCsvImportDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var legacyToMigrate by remember { mutableStateOf<LegacyObservationRecord?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(galleryPhotos) {
        if (galleryPhotos.size >= 2) {
            val sorted = galleryPhotos.sortedBy { it.dateMillis }
            if (comparison.first == null || comparison.second == null ||
                galleryPhotos.none { it.key == comparison.first?.key }
            ) {
                observationViewModel.setComparisonPair(sorted.first(), sorted.last())
            }
        }
    }

    val filteredObs = remember(observations, selectedPlantId) {
        if (selectedPlantId <= 0L) observations else observations.filter { it.plantId == selectedPlantId }
    }

    if (showCompareMode) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBackground)
                .navigationBarsPadding()
        ) {
            GreenCareTopBar(
                title = "Comparer les photos",
                onBackClick = { showCompareMode = false }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    PhotoComparisonCard(
                        photoA = comparison.first,
                        photoB = comparison.second,
                        allPhotos = galleryPhotos,
                        onSelectPair = { a, b -> observationViewModel.setComparisonPair(a, b) }
                    )
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SageCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        key(selectedPlantId) {
                            AndroidFragment<PlantGalleryFragment>(
                                arguments = PlantGalleryFragment.newArgs(selectedPlantId),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(450.dp)
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GreenCareTopBar(
                showBrand = true,
                onMenuClick = onOpenDrawer,
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Options observations",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = CreamInnerCard
                        ) {
                            DropdownMenuItem(
                                text = { Text("Archives & Import CSV (${legacyRecords.size})") },
                                onClick = {
                                    showMenu = false
                                    showArchivesDialog = true
                                }
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Titre avec icône caméra (Image 3 centre)
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Observations",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }

                // Sélecteur de plante pilule sauge (Image 3 centre)
                if (plants.isNotEmpty()) {
                    item {
                        PlantSelectorPill(
                            plants = plants,
                            selectedPlant = selectedPlant,
                            includeAllOption = true,
                            onSelectPlant = { picked ->
                                selectedPlantId = picked?.id ?: -1L
                            }
                        )
                    }
                }

                item {
                    Text(
                        text = "Historique",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }

                if (filteredObs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SageCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Aucune observation enregistrée pour cette plante.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(filteredObs, key = { it.id }) { obs ->
                        ObservationSageCard(
                            obs = obs,
                            onDelete = { observationViewModel.deleteObservation(obs.id) }
                        )
                    }
                }
            }

            // Deux boutons empilés en bas fidèles à l'image 3 (centre)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GreenCarePrimaryButton(
                    text = "Ajouter une observation",
                    icon = Icons.Rounded.Add,
                    enabled = plants.isNotEmpty(),
                    onClick = { showAddObservationDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
                GreenCareOutlinedButton(
                    text = "Comparer les photos",
                    icon = Icons.Outlined.PhotoLibrary,
                    onClick = { showCompareMode = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 128.dp)
        )
    }

    if (showAddObservationDialog && plants.isNotEmpty()) {
        AddObservationDialog(
            plants = plants,
            defaultPlantId = selectedPlantId,
            onDismiss = { showAddObservationDialog = false },
            onSave = { plantId, note, heightCm, healthState, photoUri ->
                observationViewModel.addObservation(plantId, note, heightCm, healthState, photoUri)
                showAddObservationDialog = false
            }
        )
    }

    if (showArchivesDialog) {
        AlertDialog(
            onDismissRequest = { showArchivesDialog = false },
            title = { Text("Archives & Import CSV") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(
                            onClick = { showCsvImportDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Importer un historique CSV")
                        }
                    }
                    items(legacyRecords, key = { it.id }) { rec ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SageCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "${rec.legacyPlantName} (${rec.obsDateIso})",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(rec.notes, style = MaterialTheme.typography.bodySmall)
                                if (rec.importedToRoom) {
                                    Text(
                                        "✓ Ajouté au suivi",
                                        color = ForestGreen,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                } else if (plants.isNotEmpty()) {
                                    TextButton(onClick = { legacyToMigrate = rec }) {
                                        Text("Associer à une plante")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showArchivesDialog = false }) { Text("Fermer") }
            }
        )
    }

    if (showCsvImportDialog) {
        CsvImportDialog(
            onDismiss = { showCsvImportDialog = false },
            onImport = { csvText ->
                observationViewModel.importCsvBatch(csvText) { count ->
                    scope.launch {
                        snackbarHostState.showSnackbar("$count observation(s) ajoutée(s) aux archives.")
                    }
                }
                showCsvImportDialog = false
            }
        )
    }

    legacyToMigrate?.let { record ->
        MigrateLegacyDialog(
            record = record,
            plants = plants,
            onDismiss = { legacyToMigrate = null },
            onMigrate = { targetPlant ->
                observationViewModel.migrateLegacyRecordToRoom(record, targetPlant.id) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Observation ajoutée au suivi de ${targetPlant.name}.")
                    }
                }
                legacyToMigrate = null
            }
        )
    }
}

@Composable
private fun ObservationSageCard(
    obs: ObservationWithPlant,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SageCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlantPhotoView(
                photoUri = obs.photoUri ?: obs.plantPhotoUri,
                contentDescription = obs.plantName,
                speciesHint = obs.plantSpecies,
                modifier = Modifier
                    .width(116.dp)
                    .height(92.dp),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = DateFormatters.formatMedium(obs.observationDate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Supprimer",
                            tint = InkSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = obs.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary,
                    maxLines = 3
                )
            }
        }
    }
}

@Composable
private fun PhotoComparisonCard(
    photoA: GalleryPhotoItem?,
    photoB: GalleryPhotoItem?,
    allPhotos: List<GalleryPhotoItem>,
    onSelectPair: (GalleryPhotoItem?, GalleryPhotoItem?) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SageHighlight,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Compare, contentDescription = null, tint = ForestGreen)
                Text("Comparaison Avant / Après", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (photoA != null && photoB != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PlantPhotoView(
                            photoUri = photoA.photoUri,
                            contentDescription = "Photo avant",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Avant : ${DateFormatters.formatMedium(photoA.dateMillis)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${photoA.plantName}${photoA.heightCm?.let { " • $it cm" } ?: ""}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        PlantPhotoView(
                            photoUri = photoB.photoUri,
                            contentDescription = "Photo après",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Après : ${DateFormatters.formatMedium(photoB.dateMillis)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        Text(
                            "${photoB.plantName}${photoB.heightCm?.let { " • $it cm" } ?: ""}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                val daysDiff = abs(photoB.dateMillis - photoA.dateMillis) / 86_400_000L
                val heightDiff = if (photoA.heightCm != null && photoB.heightCm != null) {
                    val d = photoB.heightCm - photoA.heightCm
                    String.format(java.util.Locale.FRANCE, "%+.1f cm", d)
                } else null
                Surface(
                    color = CreamInnerCard,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = buildString {
                            append("Écart : $daysDiff jour(s)")
                            if (heightDiff != null) append(" • Croissance : $heightDiff")
                            append(" • État : ${photoA.healthLabel} → ${photoB.healthLabel}")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            } else {
                Text(
                    "Sélectionnez 2 photos dans la galerie ci-dessous (bouton « Comparer + ») pour comparer leur évolution.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }

            if (allPhotos.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            val sorted = allPhotos.sortedBy { it.dateMillis }
                            onSelectPair(sorted.first(), sorted.last())
                        }
                    ) {
                        Text("Comparer plus ancienne ↔ plus récente", color = ForestGreen)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddObservationDialog(
    plants: List<PlantEntity>,
    defaultPlantId: Long,
    onDismiss: () -> Unit,
    onSave: (Long, String, Float?, String, String?) -> Unit
) {
    var selectedPlant by remember {
        mutableStateOf(plants.firstOrNull { it.id == defaultPlantId } ?: plants.first())
    }
    var expanded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }
    var healthState by remember { mutableStateOf("BON") }
    var photoUri by remember { mutableStateOf<String?>(selectedPlant.photoUri) }

    val mediaController = rememberPlantMediaController(
        filePrefix = "obs",
        onPhotoReady = { uri, _ -> photoUri = uri },
        onCameraPermissionDenied = {}
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter une observation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedPlant.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Plante") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        plants.forEach { plant ->
                            DropdownMenuItem(
                                text = { Text(plant.name) },
                                onClick = {
                                    selectedPlant = plant
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { mediaController.captureWithCamera() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Caméra")
                    }
                    OutlinedButton(onClick = { mediaController.pickFromGallery() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Galerie")
                    }
                }

                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = { Text("Hauteur mesurée (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("EXCELLENT", "BON", "MOYEN", "FRAGILE")) { st ->
                        FilterChip(selected = healthState == st, onClick = { healthState = st }, label = { Text(st) })
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Observations constatées") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = heightText.replace(',', '.').toFloatOrNull()
                    onSave(
                        selectedPlant.id,
                        note.ifBlank { "Contrôle périodique effectué." },
                        h,
                        healthState,
                        photoUri
                    )
                }
            ) { Text("Enregistrer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
private fun CsvImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var csvText by remember {
        mutableStateOf(
            "Mon aloe;Aloe vera;2026-10-15;25.0;BON;Reprise après rempotage\n" +
                "Ma lavande;Lavandula angustifolia;2026-11-02;34.0;EXCELLENT;Bonne tenue au soleil"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Importer un fichier CSV") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Format : plante;espece;YYYY-MM-DD;hauteurCm;etat;notes",
                    style = MaterialTheme.typography.labelSmall
                )
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onImport(csvText) }) {
                Text("Importer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
private fun MigrateLegacyDialog(
    record: LegacyObservationRecord,
    plants: List<PlantEntity>,
    onDismiss: () -> Unit,
    onMigrate: (PlantEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Associer à quelle plante ?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Archive : ${record.legacyPlantName} (${record.obsDateIso})",
                    style = MaterialTheme.typography.bodySmall
                )
                plants.forEach { plant ->
                    OutlinedButton(
                        onClick = { onMigrate(plant) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${plant.name} (${plant.species})")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        }
    )
}
