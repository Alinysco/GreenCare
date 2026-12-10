package com.greencare.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greencare.data.local.DemoDataSeeder
import com.greencare.data.model.BotanicalSpecies
import com.greencare.data.model.IdentificationCandidate
import com.greencare.ui.components.GreenCareOutlinedButton
import com.greencare.ui.components.GreenCarePrimaryButton
import com.greencare.ui.components.GreenCareTopBar
import com.greencare.ui.components.PlantPhotoView
import com.greencare.ui.components.rememberPlantMediaController
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.SageCard
import com.greencare.ui.theme.SageHighlight
import com.greencare.ui.viewmodel.IdentificationViewModel
import com.greencare.util.CameraImageManager
import com.greencare.util.NotificationHelper
import java.io.File

@Composable
fun PlantIdentificationScreen(
    identificationViewModel: IdentificationViewModel,
    onBack: () -> Unit,
    onAddIdentifiedPlant: (BotanicalSpecies, String?) -> Unit
) {
    val context = LocalContext.current
    val selectedPhotoPath by identificationViewModel.selectedPhotoPath.collectAsStateWithLifecycle()
    val selectedOrgan by identificationViewModel.selectedOrgan.collectAsStateWithLifecycle()
    val transferState by identificationViewModel.transferState.collectAsStateWithLifecycle()

    var cameraDenied by remember { mutableStateOf(false) }
    var showPhotoPickerDialog by remember { mutableStateOf(false) }
    var inspectedCandidate by remember { mutableStateOf<IdentificationCandidate?>(null) }

    val demoPhotos = remember {
        val dir = CameraImageManager.photosDirectory(context)
        DemoDataSeeder.ensureSamplePhotos(dir)
        listOf(
            "Aloe vera" to File(dir, "sample_aloe_succulent.png"),
            "Monstera" to File(dir, "sample_monstera_leaf.png"),
            "Lavande" to File(dir, "sample_lavender_flower.png")
        )
    }

    LaunchedEffect(Unit) {
        if (selectedPhotoPath == null) {
            identificationViewModel.setPhotoPath(demoPhotos.first().second.absolutePath)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        identificationViewModel.startPhotoTransferAndIdentify()
    }

    val mediaController = rememberPlantMediaController(
        filePrefix = "identify",
        onPhotoReady = { _, filePath ->
            identificationViewModel.setPhotoPath(filePath)
            cameraDenied = false
        },
        onCameraPermissionDenied = {
            cameraDenied = true
        }
    )

    val previewUri = selectedPhotoPath?.let { File(it).toURI().toString() }

    // Ouvrir "Fiche de l'espèce" quand l'utilisateur clique sur "Voir la fiche" (Image 1 droite)
    val detailCandidate = inspectedCandidate
    if (detailCandidate != null) {
        SpeciesDetailFullScreen(
            species = detailCandidate.speciesProfile,
            onBack = { inspectedCandidate = null },
            onAddToCollection = {
                val sp = detailCandidate.speciesProfile
                inspectedCandidate = null
                onAddIdentifiedPlant(sp, previewUri)
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .navigationBarsPadding()
    ) {
        GreenCareTopBar(
            showBrand = true,
            onBackClick = onBack,
            actions = {
                IconButton(onClick = { showPhotoPickerDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options photo",
                        tint = Color.White
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Identifier une plante",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }

            // Grande photo principale fidèle aux images 1 (centre) & 2 (droite)
            item {
                PlantPhotoView(
                    photoUri = previewUri,
                    contentDescription = "Photo de la plante à identifier",
                    speciesHint = "Aloe vera",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    shape = RoundedCornerShape(20.dp)
                )
            }

            // Boutons côte à côte : "Reprendre la photo" + "Identifier" (Image 2 droite)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GreenCareOutlinedButton(
                        text = "Reprendre la photo",
                        icon = Icons.Rounded.CameraAlt,
                        onClick = { showPhotoPickerDialog = true },
                        modifier = Modifier.weight(1.1f)
                    )
                    GreenCarePrimaryButton(
                        text = if (transferState.isRunning) "${transferState.progress} %" else "Identifier",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = selectedPhotoPath != null && !transferState.isRunning,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                identificationViewModel.startPhotoTransferAndIdentify()
                            }
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (cameraDenied) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Accès caméra refusé : choisissez une image depuis la galerie ou les exemples rapides.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (transferState.isRunning || (transferState.progress in 1..99) || transferState.errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SageCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(transferState.stageLabel, fontWeight = FontWeight.SemiBold)
                                Text("${transferState.progress} %", fontWeight = FontWeight.Bold, color = ForestGreen)
                            }
                            LinearProgressIndicator(
                                progress = { transferState.progress / 100f },
                                color = ForestGreen,
                                modifier = Modifier.fillMaxWidth()
                            )
                            transferState.errorMessage?.let { err ->
                                Text(err, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Section "Espèces proposées" (Image 2 droite)
            val idResult = transferState.result
            if (idResult != null) {
                item {
                    Text(
                        text = "Espèces proposées",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }

                items(idResult.candidates, key = { it.scientificName }) { candidate ->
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
                                photoUri = candidate.speciesProfile.imageUrl ?: previewUri,
                                contentDescription = candidate.commonName,
                                speciesHint = candidate.commonName,
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.commonName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${candidate.scorePercent} % • ${candidate.scientificName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { inspectedCandidate = candidate },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Voir la fiche", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPhotoPickerDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoPickerDialog = false },
            title = { Text("Source de la photo & organe") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            showPhotoPickerDialog = false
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
                            showPhotoPickerDialog = false
                            mediaController.pickFromGallery()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Choisir depuis la galerie")
                    }

                    Text("Exemples rapides :", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(demoPhotos) { (label, file) ->
                            FilterChip(
                                selected = selectedPhotoPath == file.absolutePath,
                                onClick = {
                                    identificationViewModel.setPhotoPath(file.absolutePath)
                                    showPhotoPickerDialog = false
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SageHighlight
                                )
                            )
                        }
                    }

                    Text("Organe analysé :", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Feuille", "Fleur", "Plante entière", "Fruit")) { organ ->
                            FilterChip(
                                selected = selectedOrgan == organ,
                                onClick = { identificationViewModel.setOrgan(organ) },
                                label = { Text(organ) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoPickerDialog = false }) {
                    Text("Fermer")
                }
            }
        )
    }
}
