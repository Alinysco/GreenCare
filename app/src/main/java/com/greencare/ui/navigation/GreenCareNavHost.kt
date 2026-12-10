package com.greencare.ui.navigation

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.greencare.ui.components.GreenCareLeafMark
import com.greencare.ui.screens.AddEditPlantScreen
import com.greencare.ui.screens.CareCalendarScreen
import com.greencare.ui.screens.DashboardScreen
import com.greencare.ui.screens.ObservationHistoryScreen
import com.greencare.ui.screens.PlantCollectionScreen
import com.greencare.ui.screens.PlantDetailScreen
import com.greencare.ui.screens.PlantIdentificationScreen
import com.greencare.ui.screens.ProblemManagementScreen
import com.greencare.ui.screens.SpeciesSearchScreen
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.LeafLight
import com.greencare.ui.theme.SageHighlight
import com.greencare.ui.viewmodel.BotanicalSearchViewModel
import com.greencare.ui.viewmodel.CareScheduleViewModel
import com.greencare.ui.viewmodel.GreenCareViewModelFactory
import com.greencare.ui.viewmodel.IdentificationViewModel
import com.greencare.ui.viewmodel.ObservationViewModel
import com.greencare.ui.viewmodel.PersonalGardenViewModel
import com.greencare.ui.viewmodel.ProblemViewModel
import kotlinx.coroutines.launch

private data class DrawerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val drawerDestinations = listOf(
    DrawerDestination(GreenCareRoutes.DASHBOARD, "Tableau de bord", Icons.Rounded.Home),
    DrawerDestination(GreenCareRoutes.COLLECTION, "Ma collection", Icons.Rounded.LocalFlorist),
    DrawerDestination(GreenCareRoutes.CALENDAR, "Calendrier d'entretien", Icons.Rounded.CalendarMonth),
    DrawerDestination(GreenCareRoutes.SPECIES_SEARCH, "Rechercher une espèce", Icons.Rounded.Search),
    DrawerDestination(GreenCareRoutes.IDENTIFY, "Identifier une plante", Icons.Rounded.CameraAlt),
    DrawerDestination(GreenCareRoutes.OBSERVATIONS, "Observations", Icons.Rounded.HistoryEdu),
    DrawerDestination(GreenCareRoutes.PROBLEMS, "Problèmes", Icons.Rounded.WarningAmber)
)

@Composable
fun GreenCareNavHost() {
    val context = LocalContext.current
    val factory = remember(context) {
        GreenCareViewModelFactory(context.applicationContext as Application)
    }

    val gardenViewModel: PersonalGardenViewModel = viewModel(factory = factory)
    val searchViewModel: BotanicalSearchViewModel = viewModel(factory = factory)
    val identificationViewModel: IdentificationViewModel = viewModel(factory = factory)
    val careViewModel: CareScheduleViewModel = viewModel(factory = factory)
    val observationViewModel: ObservationViewModel = viewModel(factory = factory)
    val problemViewModel: ProblemViewModel = viewModel(factory = factory)

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestinationRoute = backStackEntry?.destination?.route

    val navigateDrawer: (String) -> Unit = { targetRoute ->
        val cleanTarget = when (targetRoute) {
            GreenCareRoutes.OBSERVATIONS -> GreenCareRoutes.observationsRoute(-1L)
            GreenCareRoutes.PROBLEMS -> GreenCareRoutes.problemsRoute(-1L)
            else -> targetRoute
        }
        scope.launch { drawerState.close() }
        navController.navigate(cleanTarget) {
            popUpTo(GreenCareRoutes.DASHBOARD) { inclusive = (cleanTarget == GreenCareRoutes.DASHBOARD) }
            launchSingleTop = true
        }
    }

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = CreamBackground) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ForestGreen)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GreenCareLeafMark(
                            primaryLeafColor = LeafLight,
                            accentColor = ForestGreen,
                            size = 28.dp,
                            twinLeaves = false
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "GreenCare",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Gestion des plantes et du jardinage",
                        color = LeafLight,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(Modifier.padding(top = 8.dp))
                drawerDestinations.forEach { dest ->
                    val selected = currentDestinationRoute?.substringBefore("?") == dest.route.substringBefore("?")
                    NavigationDrawerItem(
                        label = { Text(dest.label, fontWeight = FontWeight.Medium) },
                        selected = selected,
                        onClick = { navigateDrawer(dest.route) },
                        icon = { Icon(dest.icon, contentDescription = null) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = SageHighlight,
                            selectedIconColor = ForestGreen,
                            selectedTextColor = InkPrimary,
                            unselectedIconColor = ForestGreen,
                            unselectedTextColor = InkPrimary
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = GreenCareRoutes.DASHBOARD
        ) {
            // Écran 1 : Tableau de bord
            composable(GreenCareRoutes.DASHBOARD) {
                DashboardScreen(
                    gardenViewModel = gardenViewModel,
                    careViewModel = careViewModel,
                    onOpenDrawer = openDrawer,
                    onOpenCollection = { navController.navigate(GreenCareRoutes.COLLECTION) },
                    onOpenSpeciesSearch = { navController.navigate(GreenCareRoutes.SPECIES_SEARCH) },
                    onOpenIdentify = { navController.navigate(GreenCareRoutes.IDENTIFY) },
                    onOpenCalendar = { navController.navigate(GreenCareRoutes.CALENDAR) },
                    onOpenObservations = { navController.navigate(GreenCareRoutes.observationsRoute(-1L)) },
                    onOpenProblems = { navController.navigate(GreenCareRoutes.problemsRoute(-1L)) }
                )
            }

            // Écran 2 : Ma collection
            composable(GreenCareRoutes.COLLECTION) {
                PlantCollectionScreen(
                    gardenViewModel = gardenViewModel,
                    onBack = { navController.popBackStack() },
                    onAddPlant = {
                        gardenViewModel.clearPrefill()
                        navController.navigate(GreenCareRoutes.plantFormRoute(-1L))
                    },
                    onEditPlant = { plantId ->
                        navController.navigate(GreenCareRoutes.plantFormRoute(plantId))
                    },
                    onOpenDetail = { plantId ->
                        navController.navigate(GreenCareRoutes.plantDetailRoute(plantId))
                    }
                )
            }

            // Écran 3 : Ajouter / Modifier une plante
            composable(
                route = GreenCareRoutes.PLANT_FORM,
                arguments = listOf(
                    navArgument("plantId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val plantId = entry.arguments?.getLong("plantId") ?: -1L
                AddEditPlantScreen(
                    plantId = plantId,
                    gardenViewModel = gardenViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        navController.popBackStack()
                        navController.navigate(GreenCareRoutes.plantDetailRoute(savedId))
                    }
                )
            }

            // Écran 4 : Détails d'une plante (+ Galerie photos Fragment)
            composable(
                route = GreenCareRoutes.PLANT_DETAIL,
                arguments = listOf(
                    navArgument("plantId") { type = NavType.LongType }
                )
            ) { entry ->
                val plantId = entry.arguments?.getLong("plantId") ?: -1L
                PlantDetailScreen(
                    plantId = plantId,
                    gardenViewModel = gardenViewModel,
                    onBack = { navController.popBackStack() },
                    onEditPlant = { id ->
                        navController.navigate(GreenCareRoutes.plantFormRoute(id))
                    },
                    onOpenObservationsForPlant = { id ->
                        navController.navigate(GreenCareRoutes.observationsRoute(id))
                    },
                    onOpenProblemsForPlant = { id ->
                        navController.navigate(GreenCareRoutes.problemsRoute(id))
                    },
                    onOpenCalendar = { navController.navigate(GreenCareRoutes.CALENDAR) }
                )
            }

            // Écran 5 : Rechercher une espèce + Fiche de l'espèce
            composable(GreenCareRoutes.SPECIES_SEARCH) {
                SpeciesSearchScreen(
                    searchViewModel = searchViewModel,
                    onBack = { navController.popBackStack() },
                    onAddSpeciesToCollection = { species ->
                        gardenViewModel.setPrefillFromSpecies(species, null)
                        navController.navigate(GreenCareRoutes.plantFormRoute(-1L))
                    }
                )
            }

            // Écran 6 : Identifier une plante
            composable(GreenCareRoutes.IDENTIFY) {
                PlantIdentificationScreen(
                    identificationViewModel = identificationViewModel,
                    onBack = { navController.popBackStack() },
                    onAddIdentifiedPlant = { species, photoUri ->
                        gardenViewModel.setPrefillFromSpecies(species, photoUri)
                        navController.navigate(GreenCareRoutes.plantFormRoute(-1L))
                    }
                )
            }

            // Écran 7 : Calendrier d'entretien
            composable(GreenCareRoutes.CALENDAR) {
                CareCalendarScreen(
                    careViewModel = careViewModel,
                    onOpenDrawer = openDrawer
                )
            }

            // Écran 8 : Observations (+ Comparaison & Fragment Galerie + Archives CSV SQLite)
            composable(
                route = GreenCareRoutes.OBSERVATIONS,
                arguments = listOf(
                    navArgument("plantId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val plantId = entry.arguments?.getLong("plantId") ?: -1L
                ObservationHistoryScreen(
                    initialPlantId = plantId,
                    observationViewModel = observationViewModel,
                    onOpenDrawer = openDrawer
                )
            }

            // Écran 9 : Problèmes
            composable(
                route = GreenCareRoutes.PROBLEMS,
                arguments = listOf(
                    navArgument("plantId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val plantId = entry.arguments?.getLong("plantId") ?: -1L
                ProblemManagementScreen(
                    initialPlantId = plantId,
                    problemViewModel = problemViewModel,
                    onOpenDrawer = openDrawer
                )
            }
        }
    }
}
