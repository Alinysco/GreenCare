package com.greencare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greencare.data.model.BotanicalSpecies
import com.greencare.data.remote.catalog.LocalBotanicalCatalog
import com.greencare.ui.components.GreenCareLabeledInput
import com.greencare.ui.components.GreenCareOutlinedButton
import com.greencare.ui.components.GreenCarePrimaryButton
import com.greencare.ui.components.GreenCareTopBar
import com.greencare.ui.components.PlantPhotoView
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.CreamInnerCard
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.SageBorder
import com.greencare.ui.theme.SageCard
import com.greencare.ui.theme.SageHighlight
import com.greencare.ui.viewmodel.BotanicalSearchViewModel

@Composable
fun SpeciesSearchScreen(
    searchViewModel: BotanicalSearchViewModel,
    onBack: () -> Unit,
    onAddSpeciesToCollection: (BotanicalSpecies) -> Unit
) {
    val state by searchViewModel.uiState.collectAsStateWithLifecycle()
    var previewSpecies by remember(state.results) {
        mutableStateOf(state.results.firstOrNull())
    }

    // Quand une espèce complète est ouverte -> écran plein "Fiche de l'espèce" (Image 1 droite)
    val fullDetailSpecies = state.selectedSpecies
    if (fullDetailSpecies != null) {
        SpeciesDetailFullScreen(
            species = fullDetailSpecies,
            onBack = { searchViewModel.dismissSpeciesDetail() },
            onAddToCollection = {
                searchViewModel.dismissSpeciesDetail()
                onAddSpeciesToCollection(fullDetailSpecies)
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
                IconButton(onClick = { previewSpecies?.let { searchViewModel.openSpeciesDetail(it) } }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Détails",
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
            item {
                Text(
                    text = "Rechercher une espèce",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }

            // Barre de recherche + bouton Rechercher (Image 1 gauche + Image 2 centre)
            item {
                GreenCareLabeledInput(
                    label = "",
                    value = state.query,
                    onValueChange = {
                        searchViewModel.updateQuery(it)
                    },
                    placeholder = "Ex : Aloe, Basilic, Monstera...",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = InkSecondary
                        )
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Effacer",
                                tint = InkSecondary,
                                modifier = Modifier.clickable {
                                    searchViewModel.updateQuery("")
                                    searchViewModel.searchNow()
                                }
                            )
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                GreenCarePrimaryButton(
                    text = "Rechercher",
                    onClick = { searchViewModel.searchNow() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LocalBotanicalCatalog.categories) { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { searchViewModel.selectCategory(cat) },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SageHighlight,
                                selectedLabelColor = InkPrimary
                            )
                        )
                    }
                }
            }

            if (state.isLoading) {
                item {
                    LinearProgressIndicator(
                        color = ForestGreen,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Résultats",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.dataSource,
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestGreen
                    )
                }
            }

            items(state.results.take(10), key = { it.id }) { species ->
                val isSelected = previewSpecies?.id == species.id
                Surface(
                    onClick = {
                        if (isSelected) {
                            searchViewModel.openSpeciesDetail(species)
                        } else {
                            previewSpecies = species
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) SageHighlight else CreamInnerCard,
                    border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, SageBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlantPhotoView(
                            photoUri = species.imageUrl,
                            contentDescription = species.commonName,
                            speciesHint = species.commonName,
                            modifier = Modifier.size(54.dp),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = species.commonName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = species.scientificName,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = ForestGreen
                        )
                    }
                }
            }

            // Aperçu rapide de l'espèce sélectionnée (Lumière / Eau / Conseil) fidèle à l'image 2 (centre)
            previewSpecies?.let { sp ->
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CreamInnerCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SageBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = sp.commonName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = sp.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            InlineCareTipTile(
                                icon = Icons.Outlined.WbSunny,
                                title = "Lumière",
                                body = sp.lightNeed,
                                bgColor = Color(0xFFF3F2EB)
                            )
                            InlineCareTipTile(
                                icon = Icons.Outlined.WaterDrop,
                                title = "Eau",
                                body = sp.waterNeed,
                                bgColor = Color(0xFFF3F2EB)
                            )
                            InlineCareTipTile(
                                icon = Icons.Outlined.Lightbulb,
                                title = "Conseil",
                                body = sp.maintenanceGuide,
                                bgColor = SageHighlight
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GreenCareOutlinedButton(
                                    text = "Voir la fiche",
                                    onClick = { searchViewModel.openSpeciesDetail(sp) },
                                    modifier = Modifier.weight(1f)
                                )
                                GreenCarePrimaryButton(
                                    text = "Ajouter",
                                    icon = Icons.Rounded.Add,
                                    onClick = { onAddSpeciesToCollection(sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineCareTipTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    bgColor: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = ForestGreen,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text(body, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }
    }
}

/**
 * Écran complet "Fiche de l'espèce" fidèle à l'image 1 (droite).
 */
@Composable
fun SpeciesDetailFullScreen(
    species: BotanicalSpecies,
    onBack: () -> Unit,
    onAddToCollection: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .navigationBarsPadding()
    ) {
        GreenCareTopBar(
            title = "Fiche de l'espèce",
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PlantPhotoView(
                photoUri = species.imageUrl,
                contentDescription = species.commonName,
                speciesHint = species.commonName,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                shape = RoundedCornerShape(18.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = species.commonName,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = "${species.scientificName} • ${species.family}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ForestGreen
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = species.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkPrimary
                )
            }

            // Bloc Entretien avec en-tête vert sauge (Image 1 droite)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SageBorder, RoundedCornerShape(16.dp))
                    .background(CreamInnerCard, RoundedCornerShape(16.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            SageCard,
                            RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Entretien",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }

                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WbSunny,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Lumière", fontWeight = FontWeight.Bold, color = InkPrimary)
                        Text(species.lightNeed, style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider(color = SageBorder.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WaterDrop,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Arrosage", fontWeight = FontWeight.Bold, color = InkPrimary)
                        Text(
                            "${species.waterNeed} (tous les ${species.wateringFrequencyDays} j)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            InlineCareTipTile(
                icon = Icons.Outlined.Lightbulb,
                title = "Conseil d'entretien",
                body = species.maintenanceGuide,
                bgColor = SageHighlight
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SageCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Informations complémentaires", fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text("Température : ${species.temperatureRange}", style = MaterialTheme.typography.bodySmall)
                    Text("Hygrométrie : ${species.humidityLevel}", style = MaterialTheme.typography.bodySmall)
                    Text("Substrat : ${species.soilType}", style = MaterialTheme.typography.bodySmall)
                    Text("Toxicité : ${species.toxicityInfo}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        GreenCarePrimaryButton(
            text = "Ajouter à ma collection",
            icon = Icons.Rounded.Add,
            onClick = onAddToCollection,
            cornerRadius = 26.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        )
    }
}
