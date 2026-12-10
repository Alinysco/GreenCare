package com.greencare.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greencare.data.local.room.entity.CareScheduleWithPlant
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.repository.CareScheduleLogic
import com.greencare.ui.components.DateFormatters
import com.greencare.ui.components.GreenCarePrimaryButton
import com.greencare.ui.components.GreenCareTopBar
import com.greencare.ui.components.PlantPhotoView
import com.greencare.ui.theme.CreamBackground
import com.greencare.ui.theme.CreamInnerCard
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.SageCard
import com.greencare.ui.viewmodel.CareScheduleViewModel
import com.greencare.util.NotificationHelper
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun CareCalendarScreen(
    careViewModel: CareScheduleViewModel,
    onOpenDrawer: () -> Unit
) {
    val context = LocalContext.current
    val plants by careViewModel.plants.collectAsStateWithLifecycle()
    val schedules by careViewModel.schedules.collectAsStateWithLifecycle()

    val todayCalendar = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(todayCalendar.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCalendar.get(Calendar.MONTH)) }
    var selectedDateDayMillis by remember { mutableStateOf<Long?>(null) }
    var showCompleted by remember { mutableStateOf(false) }

    var showMenu by remember { mutableStateOf(false) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<CareScheduleWithPlant?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val next = schedules.firstOrNull { !it.isCompleted }
        careViewModel.triggerImmediateReminderTest(
            plantName = next?.plantName ?: "Mon aloe",
            taskTitle = next?.title ?: "Arrosage programmé"
        )
        scope.launch {
            snackbarHostState.showSnackbar("Rappel d'entretien envoyé !")
        }
    }

    val filtered = remember(schedules, selectedDateDayMillis, showCompleted) {
        schedules.filter { item ->
            val matchStatus = showCompleted || !item.isCompleted
            val matchDate = selectedDateDayMillis == null ||
                CareScheduleLogic.startOfDayMillis(item.scheduledDate) == selectedDateDayMillis
            matchStatus && matchDate
        }
    }

    val scheduledDaySet = remember(schedules) {
        schedules.filter { !it.isCompleted }
            .map { CareScheduleLogic.startOfDayMillis(it.scheduledDate) }
            .toSet()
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
                                contentDescription = "Options du calendrier",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = CreamInnerCard
                        ) {
                            DropdownMenuItem(
                                text = { Text("Envoyer un rappel maintenant") },
                                onClick = {
                                    showMenu = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val next = schedules.firstOrNull { !it.isCompleted }
                                        careViewModel.triggerImmediateReminderTest(
                                            plantName = next?.plantName ?: "Mon aloe",
                                            taskTitle = next?.title ?: "Rappel d'arrosage"
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Rappel d'entretien envoyé !")
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (showCompleted) "Masquer terminés" else "Afficher terminés") },
                                onClick = {
                                    showCompleted = !showCompleted
                                    showMenu = false
                                }
                            )
                            if (selectedDateDayMillis != null) {
                                DropdownMenuItem(
                                    text = { Text("Afficher tout le mois") },
                                    onClick = {
                                        selectedDateDayMillis = null
                                        showMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Titre avec icône calendrier (Image 3 gauche)
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Calendrier d'entretien",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }

                // Grille mensuelle complète en vert sauge #DCE6D2 (Image 3 gauche)
                item {
                    MonthlyCalendarCard(
                        year = displayedYear,
                        month = displayedMonth,
                        selectedDayMillis = selectedDateDayMillis,
                        scheduledDaySet = scheduledDaySet,
                        onPrevMonth = {
                            if (displayedMonth == 0) {
                                displayedMonth = 11
                                displayedYear--
                            } else {
                                displayedMonth--
                            }
                        },
                        onNextMonth = {
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear++
                            } else {
                                displayedMonth++
                            }
                        },
                        onDayClick = { dayMillis ->
                            selectedDateDayMillis = if (selectedDateDayMillis == dayMillis) null else dayMillis
                        }
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SageCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (selectedDateDayMillis != null) {
                                        "Aucun entretien prévu le ${DateFormatters.formatMedium(selectedDateDayMillis!!)}."
                                    } else {
                                        "Aucun entretien à afficher."
                                    },
                                    color = InkSecondary
                                )
                                if (selectedDateDayMillis != null) {
                                    TextButton(onClick = { selectedDateDayMillis = null }) {
                                        Text("Voir toutes les tâches", color = ForestGreen)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        CareScheduleSageCard(
                            item = item,
                            onToggleComplete = { careViewModel.toggleComplete(item) },
                            onEdit = {
                                editingSchedule = item
                                showEditorDialog = true
                            },
                            onDelete = { careViewModel.deleteSchedule(item.id) }
                        )
                    }
                }
            }

            GreenCarePrimaryButton(
                text = "Programmer",
                icon = Icons.Rounded.Add,
                onClick = {
                    editingSchedule = null
                    showEditorDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 78.dp)
        )
    }

    if (showEditorDialog && plants.isNotEmpty()) {
        ScheduleEditorDialog(
            plants = plants,
            existing = editingSchedule,
            initialDateMillis = selectedDateDayMillis ?: System.currentTimeMillis(),
            onDismiss = { showEditorDialog = false },
            onSave = { id, plantId, plantName, taskType, title, dateMillis, freqDays, notes, reminder ->
                careViewModel.saveSchedule(
                    id = id,
                    plantId = plantId,
                    plantName = plantName,
                    taskType = taskType,
                    title = title,
                    scheduledDate = dateMillis,
                    frequencyDays = freqDays,
                    notes = notes,
                    reminderEnabled = reminder
                )
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun MonthlyCalendarCard(
    year: Int,
    month: Int,
    selectedDayMillis: Long?,
    scheduledDaySet: Set<Long>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (Long) -> Unit
) {
    val monthCal = remember(year, month) {
        Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Lundi = 0 .. Dimanche = 6
    val firstDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = (firstDayOfWeek - Calendar.MONDAY + 7) % 7
    val todayMillis = remember { CareScheduleLogic.startOfDayMillis(System.currentTimeMillis()) }

    val cells = remember(year, month, leadingBlanks, daysInMonth) {
        val list = mutableListOf<Int?>()
        repeat(leadingBlanks) { list.add(null) }
        for (d in 1..daysInMonth) list.add(d)
        while (list.size % 7 != 0) list.add(null)
        list.chunked(7)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SageCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mois précédent", tint = InkPrimary)
                }
                Text(
                    text = DateFormatters.formatMonthYear(monthCal.timeInMillis),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mois suivant", tint = InkPrimary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim").forEach { dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPrimary
                    )
                }
            }

            cells.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    week.forEach { dayNumber ->
                        if (dayNumber == null) {
                            Spacer(modifier = Modifier.weight(1f).height(34.dp))
                        } else {
                            val dayMillis = remember(year, month, dayNumber) {
                                Calendar.getInstance().apply {
                                    set(year, month, dayNumber, 0, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }.timeInMillis
                            }
                            val isSelected = selectedDayMillis == dayMillis ||
                                (selectedDayMillis == null && todayMillis == dayMillis)
                            val hasTask = scheduledDaySet.contains(dayMillis)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clickable { onDayClick(dayMillis) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) ForestGreen else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNumber.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else InkPrimary
                                        )
                                    }
                                    if (hasTask && !isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(ForestGreen)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareScheduleSageCard(
    item: CareScheduleWithPlant,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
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
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlantPhotoView(
                photoUri = item.plantPhotoUri,
                contentDescription = item.plantName,
                speciesHint = item.plantSpecies,
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Marquer terminé",
                        tint = ForestGreen,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onToggleComplete)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Rappel à 09 h • ${DateFormatters.formatRelativeDayLabel(item.scheduledDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(
                        modifier = Modifier.clickable(onClick = onEdit),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Modifier",
                            tint = ForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Modifier", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                    }
                    Row(
                        modifier = Modifier.clickable(onClick = onDelete),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Supprimer",
                            tint = ForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Supprimer", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorDialog(
    plants: List<PlantEntity>,
    existing: CareScheduleWithPlant?,
    initialDateMillis: Long,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        plantId: Long,
        plantName: String,
        taskType: String,
        title: String,
        dateMillis: Long,
        frequencyDays: Int,
        notes: String,
        reminderEnabled: Boolean
    ) -> Unit
) {
    var selectedPlant by remember {
        mutableStateOf(
            plants.firstOrNull { it.id == existing?.plantId } ?: plants.first()
        )
    }
    var plantDropdownExpanded by remember { mutableStateOf(false) }
    var taskType by remember { mutableStateOf(existing?.taskType ?: "ARROSAGE") }
    var title by remember { mutableStateOf(existing?.title ?: "Arrosage – ${selectedPlant.name}") }
    var scheduledDate by remember { mutableLongStateOf(existing?.scheduledDate ?: initialDateMillis) }
    var frequencyText by remember { mutableStateOf((existing?.frequencyDays ?: 7).toString()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var reminderEnabled by remember { mutableStateOf(existing?.reminderEnabled ?: true) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Programmer un entretien" else "Modifier l'entretien") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = plantDropdownExpanded,
                    onExpandedChange = { plantDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedPlant.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Plante concernée") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(plantDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = plantDropdownExpanded,
                        onDismissRequest = { plantDropdownExpanded = false }
                    ) {
                        plants.forEach { plant ->
                            DropdownMenuItem(
                                text = { Text("${plant.name} (${plant.species})") },
                                onClick = {
                                    selectedPlant = plant
                                    plantDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ARROSAGE", "FERTILISATION", "TAILLE", "REMPOTAGE", "PERSONNALISE")) { type ->
                        FilterChip(
                            selected = taskType == type,
                            onClick = {
                                taskType = type
                                if (existing == null) {
                                    title = when (type) {
                                        "ARROSAGE" -> "Arrosage – ${selectedPlant.name}"
                                        "FERTILISATION" -> "Fertilisation – ${selectedPlant.name}"
                                        "TAILLE" -> "Taille – ${selectedPlant.name}"
                                        "REMPOTAGE" -> "Rempotage – ${selectedPlant.name}"
                                        else -> "Rappel – ${selectedPlant.name}"
                                    }
                                }
                            },
                            label = { Text(type) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Intitulé") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(DateFormatters.formatShort(scheduledDate))
                    }
                    OutlinedTextField(
                        value = frequencyText,
                        onValueChange = { frequencyText = it.filter { c -> c.isDigit() } },
                        label = { Text("Récur. (j)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Consignes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rappel avec notification")
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val freq = frequencyText.toIntOrNull()?.coerceIn(0, 365) ?: 0
                    onSave(
                        existing?.id ?: 0L,
                        selectedPlant.id,
                        selectedPlant.name,
                        taskType,
                        title.ifBlank { "Entretien – ${selectedPlant.name}" },
                        scheduledDate,
                        freq,
                        notes,
                        reminderEnabled
                    )
                }
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = scheduledDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { scheduledDate = it }
                    showDatePicker = false
                }) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
