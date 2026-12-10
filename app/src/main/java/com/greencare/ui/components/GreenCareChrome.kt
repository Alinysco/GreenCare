package com.greencare.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.ui.theme.CreamInnerCard
import com.greencare.ui.theme.CreamInput
import com.greencare.ui.theme.ForestGreen
import com.greencare.ui.theme.InkPrimary
import com.greencare.ui.theme.InkSecondary
import com.greencare.ui.theme.LeafLight
import com.greencare.ui.theme.SageBorder
import com.greencare.ui.theme.SageCard

@Composable
fun GreenCareLeafMark(
    primaryLeafColor: Color = LeafLight,
    accentColor: Color = ForestGreen,
    size: Dp = 24.dp,
    twinLeaves: Boolean = false
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (twinLeaves) {
            val leftLeaf = Path().apply {
                moveTo(w * 0.48f, h * 0.78f)
                cubicTo(w * 0.12f, h * 0.72f, w * 0.08f, h * 0.30f, w * 0.28f, h * 0.18f)
                cubicTo(w * 0.46f, h * 0.24f, w * 0.50f, h * 0.50f, w * 0.48f, h * 0.78f)
                close()
            }
            drawPath(leftLeaf, color = accentColor)
            val rightLeaf = Path().apply {
                moveTo(w * 0.50f, h * 0.80f)
                cubicTo(w * 0.52f, h * 0.44f, w * 0.68f, h * 0.22f, w * 0.90f, h * 0.16f)
                cubicTo(w * 0.94f, h * 0.52f, w * 0.78f, h * 0.78f, w * 0.50f, h * 0.80f)
                close()
            }
            drawPath(rightLeaf, color = primaryLeafColor)
        } else {
            val leaf = Path().apply {
                moveTo(w * 0.18f, h * 0.84f)
                cubicTo(w * 0.14f, h * 0.42f, w * 0.42f, h * 0.14f, w * 0.86f, h * 0.16f)
                cubicTo(w * 0.84f, h * 0.62f, w * 0.58f, h * 0.86f, w * 0.18f, h * 0.84f)
                close()
            }
            drawPath(leaf, color = primaryLeafColor)
            drawLine(
                color = accentColor,
                start = androidx.compose.ui.geometry.Offset(w * 0.20f, h * 0.82f),
                end = androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.28f),
                strokeWidth = w * 0.07f
            )
        }
    }
}

@Composable
fun GreenCareTopBar(
    title: String? = null,
    showBrand: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = ForestGreen,
        contentColor = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                onBackClick != null -> {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color.White
                        )
                    }
                }
                onMenuClick != null -> {
                    IconButton(onClick = onMenuClick) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Menu",
                            tint = Color.White
                        )
                    }
                }
                else -> Spacer(Modifier.width(12.dp))
            }

            if (showBrand) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GreenCareLeafMark(
                        primaryLeafColor = LeafLight,
                        accentColor = ForestGreen,
                        size = 22.dp,
                        twinLeaves = false
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title ?: "GreenCare",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = title.orEmpty(),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
            if (showBrand && onBackClick != null) {
                // Maintenir le titre centré visuellement lorsqu'il n'y a pas d'actions
                // (si actions est vide, l'espace sera minimal; les écrans ajoutent leur ⋮ ou rien)
            }
        }
    }
}

@Composable
fun GreenCarePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    cornerRadius: Dp = 14.dp
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(cornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = ForestGreen,
            contentColor = Color.White,
            disabledContainerColor = ForestGreen.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.85f)
        )
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GreenCareOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    cornerRadius: Dp = 14.dp
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.2.dp, SageBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CreamInput,
            contentColor = ForestGreen
        )
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GreenCareLabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
        }
        val boxModifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CreamInput)
            .border(1.dp, SageBorder, RoundedCornerShape(12.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 12.dp)

        Row(
            modifier = boxModifier,
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        color = InkSecondary.copy(alpha = 0.7f),
                        fontSize = 15.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    readOnly = readOnly,
                    singleLine = singleLine,
                    minLines = minLines,
                    cursorBrush = SolidColor(ForestGreen),
                    textStyle = TextStyle(
                        color = InkPrimary,
                        fontSize = 15.sp
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                trailingIcon()
            }
        }
    }
}

@Composable
fun PlantSelectorPill(
    plants: List<PlantEntity>,
    selectedPlant: PlantEntity?,
    includeAllOption: Boolean = false,
    onSelectPlant: (PlantEntity?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(16.dp),
            color = SageCard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlantPhotoView(
                    photoUri = selectedPlant?.photoUri,
                    contentDescription = selectedPlant?.name ?: "Toutes les plantes",
                    speciesHint = selectedPlant?.species.orEmpty(),
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = selectedPlant?.name ?: "Toutes les plantes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Changer de plante",
                    tint = InkPrimary
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = CreamInnerCard
        ) {
            if (includeAllOption) {
                DropdownMenuItem(
                    text = { Text("Toutes les plantes") },
                    onClick = {
                        onSelectPlant(null)
                        expanded = false
                    }
                )
            }
            plants.forEach { plant ->
                DropdownMenuItem(
                    text = { Text("${plant.name} (${plant.species})") },
                    onClick = {
                        onSelectPlant(plant)
                        expanded = false
                    }
                )
            }
        }
    }
}
