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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greencare.data.local.room.entity.CareScheduleWithPlant
import com.greencare.ui.components.DateFormatters
import com.greencare.ui.components.GreenCareLeafMark
import com.greencare.ui.components.PlantPhotoView
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.CreamInnerCard
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.LeafLight
import com.greencare.ui.theme.SageCard
import com.greencare.ui.theme.SageHighlight
import com.greencare.ui.viewmodel.CareScheduleViewModel
import com.greencare.ui.viewmodel.PersonalGardenViewModel

@Composable
fun DashboardScreen(
    gardenViewModel: PersonalGardenViewModel,
    careViewModel: CareScheduleViewModel,
    onOpenDrawer: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenSpeciesSearch: () -> Unit,
    onOpenIdentify: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenObservations: () -> Unit,
    onOpenProblems: () -> Unit
) {
    val schedules by careViewModel.schedules.collectAsStateWithLifecycle()
    val summary by gardenViewModel.dashboardSummary.collectAsStateWithLifecycle()

    val upcomingSchedules = schedules.filter { !it.isCompleted }.take(2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // En-tête de marque crème fidèle à la maquette 4 (gauche)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GreenCareLeafMark(
                    primaryLeafColor = LeafLight,
                    accentColor = ForestGreen,
                    size = 30.dp,
                    twinLeaves = true
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "GreenCare",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = ForestGreen
                )
            }

            Surface(
                onClick = onOpenDrawer,
                shape = CircleShape,
                color = CreamBackground,
                border = androidx.compose.foundation.BorderStroke(1.8.dp, ForestGreen),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "Ouvrir le menu",
                        tint = ForestGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = "Tableau de bord",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }

            // Bloc Prochains entretiens (vert sauge #C7DCBA + carte intérieure blanche/crème)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SageHighlight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenCalendar),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Prochains entretiens",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                        }

                        if (upcomingSchedules.isEmpty()) {
                            Surface(
                                onClick = onOpenCalendar,
                                shape = RoundedCornerShape(16.dp),
                                color = CreamInnerCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Aucun entretien en attente • Ouvrir le calendrier",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            upcomingSchedules.forEach { task ->
                                UpcomingCareInnerCard(
                                    task = task,
                                    onClick = onOpenCalendar
                                )
                            }
                        }
                    }
                }
            }

            // Grille 2x2 des 4 modules principaux : Collection, Calendrier, Rechercher, Identifier
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DashboardTile(
                            title = "Collection",
                            icon = Icons.Rounded.LocalFlorist,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCollection
                        )
                        DashboardTile(
                            title = "Calendrier",
                            icon = Icons.Rounded.CalendarMonth,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCalendar
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DashboardTile(
                            title = "Rechercher",
                            icon = Icons.Rounded.Search,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSpeciesSearch
                        )
                        DashboardTile(
                            title = "Identifier",
                            icon = Icons.Rounded.CameraAlt,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenIdentify
                        )
                    }
                }
            }

            // Accès directs complémentaires : Observations & Problèmes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardSecondaryRow(
                        title = "Observations (${summary.totalObservations})",
                        icon = Icons.Rounded.HistoryEdu,
                        onClick = onOpenObservations
                    )
                    DashboardSecondaryRow(
                        title = "Problèmes (${summary.activeProblems} actif${if (summary.activeProblems > 1) "s" else ""})",
                        icon = Icons.Rounded.WarningAmber,
                        onClick = onOpenProblems
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingCareInnerCard(
    task: CareScheduleWithPlant,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CreamInnerCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlantPhotoView(
                photoUri = task.plantPhotoUri,
                contentDescription = task.plantName,
                speciesHint = task.plantSpecies,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = DateFormatters.formatRelativeDayLabel(task.scheduledDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = InkPrimary
            )
        }
    }
}

@Composable
private fun DashboardTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(132.dp),
        shape = RoundedCornerShape(20.dp),
        color = SageHighlight
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = ForestGreen,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary
            )
        }
    }
}

@Composable
private fun DashboardSecondaryRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SageCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = InkPrimary
            )
        }
    }
}
