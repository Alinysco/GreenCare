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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greencare.data.local.room.entity.PlantProblemWithPlant
import com.greencare.ui.components.DateFormatters
import com.greencare.ui.components.GreenCareLabeledInput
import com.greencare.ui.components.GreenCarePrimaryButton
import com.greencare.ui.components.GreenCareTopBar
import com.greencare.ui.components.PlantSelectorPill
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.CreamInnerCard
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.SageCard
import com.greencare.ui.viewmodel.ProblemViewModel
import kotlinx.coroutines.launch

private val commonProblemTypes = listOf(
    "Feuilles jaunes" to "Feuillage",
    "Taches brunes" to "Feuillage",
    "Feuilles molles" to "Arrosage",
    "Parasites / Pucerons" to "Parasites",
    "Moisissure blanche" to "Maladie fongique",
    "Pointes sèches" to "Arrosage",
    "Manque de lumière" to "Lumière"
)

@Composable
fun ProblemManagementScreen(
    initialPlantId: Long,
    problemViewModel: ProblemViewModel,
    onOpenDrawer: () -> Unit
) {
    val plants by problemViewModel.plants.collectAsStateWithLifecycle()
    val problems by problemViewModel.problems.collectAsStateWithLifecycle()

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

    var problemDropdownExpanded by remember { mutableStateOf(false) }
    var problemLabel by remember { mutableStateOf(commonProblemTypes.first().first) }
    var problemCategory by remember { mutableStateOf(commonProblemTypes.first().second) }
    var symptomsInput by remember { mutableStateOf("") }
    var adviceInput by remember { mutableStateOf("") }
    var actionDoneInput by remember { mutableStateOf("") }
    var adviceManuallyEdited by remember { mutableStateOf(false) }
    var problemToUpdate by remember { mutableStateOf<PlantProblemWithPlant?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Mettre à jour les conseils automatiquement quand le symptôme ou problème change
    LaunchedEffect(problemCategory, symptomsInput, problemLabel, selectedPlant?.species) {
        if (!adviceManuallyEdited) {
            val suggestion = problemViewModel.analyzeSymptoms(
                category = problemCategory,
                symptoms = "$problemLabel $symptomsInput",
                speciesHint = selectedPlant?.species.orEmpty()
            )
            adviceInput = suggestion.adviceBullets.firstOrNull()
                ?: "Vérifier l'humidité du terreau."
        }
    }

    val filteredProblems = remember(problems, selectedPlantId) {
        if (selectedPlantId <= 0L) problems else problems.filter { it.plantId == selectedPlantId }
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
                    IconButton(onClick = {
                        adviceManuallyEdited = false
                        val s = problemViewModel.analyzeSymptoms(problemCategory, "$problemLabel $symptomsInput")
                        adviceInput = s.adviceBullets.firstOrNull() ?: "Vérifier l'humidité du terreau."
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Actualiser les conseils",
                            tint = Color.White
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Titre avec icône avertissement (Image 3 droite)
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Problèmes",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }

                // Sélecteur de plante pilule sauge
                if (plants.isNotEmpty()) {
                    item {
                        PlantSelectorPill(
                            plants = plants,
                            selectedPlant = selectedPlant,
                            includeAllOption = false,
                            onSelectPlant = { picked ->
                                if (picked != null) selectedPlantId = picked.id
                            }
                        )
                    }
                }

                // Champs du formulaire fidèles à l'image 3 (droite)
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        GreenCareLabeledInput(
                            label = "Problème",
                            value = problemLabel,
                            onValueChange = { problemLabel = it },
                            readOnly = true,
                            onClick = { problemDropdownExpanded = true },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Choisir le problème",
                                    tint = InkPrimary
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = problemDropdownExpanded,
                            onDismissRequest = { problemDropdownExpanded = false },
                            containerColor = CreamInnerCard
                        ) {
                            commonProblemTypes.forEach { (label, cat) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        problemLabel = label
                                        problemCategory = cat
                                        adviceManuallyEdited = false
                                        problemDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    GreenCareLabeledInput(
                        label = "Symptômes",
                        value = symptomsInput,
                        onValueChange = { symptomsInput = it },
                        placeholder = "Ex : Deux feuilles jaunissent.",
                        singleLine = false,
                        minLines = 2
                    )
                }

                item {
                    GreenCareLabeledInput(
                        label = "Conseils d'entretien",
                        value = adviceInput,
                        onValueChange = {
                            adviceInput = it
                            adviceManuallyEdited = true
                        },
                        placeholder = "Vérifier l'humidité du terreau.",
                        singleLine = false,
                        minLines = 2
                    )
                }

                item {
                    GreenCareLabeledInput(
                        label = "Action réalisée",
                        value = actionDoneInput,
                        onValueChange = { actionDoneInput = it },
                        placeholder = "Ex : Vérification du drainage.",
                        singleLine = false,
                        minLines = 2
                    )
                }

                item {
                    Spacer(Modifier.height(2.dp))
                    GreenCarePrimaryButton(
                        text = "Enregistrer",
                        icon = Icons.Rounded.Save,
                        enabled = selectedPlant != null,
                        onClick = {
                            val targetPlant = selectedPlant ?: return@GreenCarePrimaryButton
                            val symptomsText = symptomsInput.ifBlank { problemLabel }
                            problemViewModel.saveProblem(
                                plantId = targetPlant.id,
                                category = problemCategory,
                                title = problemLabel,
                                symptoms = symptomsText,
                                severity = if (problemCategory == "Parasites") "CRITIQUE" else "MODERE",
                                correctiveActions = actionDoneInput.trim(),
                                speciesHint = targetPlant.species
                            )
                            symptomsInput = ""
                            actionDoneInput = ""
                            adviceManuallyEdited = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Problème enregistré pour ${targetPlant.name}.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredProblems.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Historique des problèmes (${filteredProblems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }

                    items(filteredProblems, key = { it.id }) { prob ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SageCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(prob.title, fontWeight = FontWeight.Bold, color = InkPrimary)
                                        Text(
                                            "${prob.plantName} • ${DateFormatters.formatMedium(prob.reportedDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                    Surface(
                                        color = CreamInnerCard,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = when (prob.status) {
                                                "RESOLU" -> "Résolu"
                                                "EN_TRAITEMENT" -> "En cours"
                                                else -> "Actif"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ForestGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(prob.symptoms, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                                if (prob.correctiveActions.isNotBlank()) {
                                    Text(
                                        "Action : ${prob.correctiveActions}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ForestGreen
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.clickable { problemToUpdate = prob },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Build,
                                            contentDescription = null,
                                            tint = ForestGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("Mettre à jour", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                                    }
                                    IconButton(onClick = { problemViewModel.deleteProblem(prob.id) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Supprimer",
                                            tint = InkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }

    problemToUpdate?.let { target ->
        UpdateActionsDialog(
            problem = target,
            onDismiss = { problemToUpdate = null },
            onSave = { actionsText, newStatus ->
                problemViewModel.updateProblemActionsAndStatus(target.id, actionsText, newStatus)
                problemToUpdate = null
            }
        )
    }
}

@Composable
private fun UpdateActionsDialog(
    problem: PlantProblemWithPlant,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var actionsText by remember { mutableStateOf(problem.correctiveActions) }
    var status by remember { mutableStateOf(problem.status) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Actions correctives") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(problem.title, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = actionsText,
                    onValueChange = { actionsText = it },
                    label = { Text("Actions effectuées") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ACTIF" to "Actif", "EN_TRAITEMENT" to "En cours", "RESOLU" to "Résolu")) { (code, label) ->
                        FilterChip(selected = status == code, onClick = { status = code }, label = { Text(label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(actionsText, status) }) { Text("Enregistrer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
