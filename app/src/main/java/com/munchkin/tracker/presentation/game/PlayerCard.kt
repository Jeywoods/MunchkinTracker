package com.munchkin.tracker.presentation.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.munchkin.tracker.R
import com.munchkin.tracker.domain.model.*
import com.munchkin.tracker.ui.theme.*

@Composable
fun PlayerCard(
    gamePlayer: GamePlayer,
    winLevel: Int,
    flashPositive: Boolean?,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onPowerIncrement: () -> Unit,
    onPowerDecrement: () -> Unit,
    onGenderChange: (Gender) -> Unit,
    onPlayerUpdate: (Int, String?, String?, String?, String?) -> Unit,
    onNameChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val level = gamePlayer.currentLevel
    val isNearWin = level >= winLevel - 1
    val isWinLevel = level >= winLevel
    var showEditDialog by remember { mutableStateOf(false) }
    var isEditingName by remember { mutableStateOf(false) }
    var editedName by remember { mutableStateOf(gamePlayer.player.name) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val flashColor by animateColorAsState(
        targetValue = when (flashPositive) {
            true -> LevelUp.copy(alpha = 0.16f)
            false -> LevelDown.copy(alpha = 0.16f)
            null -> Color.Transparent
        },
        animationSpec = tween(400),
        label = "card_flash"
    )

    val cardShape = RoundedCornerShape(16.dp)
    val borderColor = when {
        isWinLevel -> Primary
        isNearWin -> Secondary
        else -> Outline
    }
    val borderWidth = if (isWinLevel) 2.dp else 1.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(3.dp, cardShape, clip = false)
            .clip(cardShape)
            .background(Surface)
            .background(flashColor)
            .border(borderWidth, borderColor, cardShape)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isEditingName) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = OnBackground),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (editedName.isNotBlank() && editedName != gamePlayer.player.name) {
                                onNameChange(editedName.trim())
                            }
                            isEditingName = false
                            focusManager.clearFocus()
                        }),
                        modifier = Modifier.weight(1f).height(56.dp).focusRequester(focusRequester),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary)
                    )
                    LaunchedEffect(Unit) { focusRequester.requestFocus() }
                } else {
                    Text(
                        text = gamePlayer.player.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = OnBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clickable {
                            editedName = gamePlayer.player.name
                            isEditingName = true
                        }
                    )
                }

                if (isWinLevel) {
                    WinnerStamp()
                } else if (gamePlayer.lastDelta != 0) {
                    DeltaChip(gamePlayer.lastDelta)
                }

                IconButton(
                    onClick = {
                        onGenderChange(
                            if (gamePlayer.player.gender == Gender.MALE) Gender.FEMALE else Gender.MALE
                        )
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (gamePlayer.player.gender == Gender.MALE) Icons.Default.Male else Icons.Default.Female,
                        contentDescription = "Сменить пол",
                        tint = OnSurfaceVariant
                    )
                }
                IconButton(onClick = { showEditDialog = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Параметры игрока", tint = OnSurfaceVariant)
                }
            }

            Text(
                text = metaLine(gamePlayer.player),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepButton(
                    icon = Icons.Default.Remove,
                    description = "Понизить уровень",
                    enabled = level > 1,
                    onClick = onDecrement
                )
                Spacer(Modifier.width(8.dp))
                LevelMedal(level = level, isWinner = isWinLevel)
                Spacer(Modifier.width(8.dp))
                StepButton(
                    icon = Icons.Default.Add,
                    description = "Повысить уровень",
                    enabled = level < winLevel,
                    onClick = onIncrement
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(winLevel.coerceAtLeast(1)) { index ->
                    val isTarget = index == winLevel - 1
                    Box(
                        Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (index < level) Primary else Outline.copy(alpha = 0.5f))
                            .then(
                                if (isTarget) {
                                    Modifier.border(1.dp, Secondary, RoundedCornerShape(4.dp))
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                PowerIcon(gamePlayer.player.power)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = gamePlayer.player.power.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp, lineHeight = 30.sp),
                    color = OnBackground
                )
                Spacer(Modifier.weight(1f))
                StepButton(
                    icon = Icons.Default.Remove,
                    description = "Понизить силу",
                    enabled = gamePlayer.player.power > gamePlayer.currentLevel,
                    onClick = onPowerDecrement
                )
                Spacer(Modifier.width(4.dp))
                StepButton(
                    icon = Icons.Default.Add,
                    description = "Повысить силу",
                    enabled = gamePlayer.player.power < 50,
                    onClick = onPowerIncrement
                )
            }
        }
    }

    if (showEditDialog) {
        PlayerEditDialog(
            player = gamePlayer.player,
            onSave = { power, r1, r2, c1, c2 -> onPlayerUpdate(power, r1, r2, c1, c2); showEditDialog = false },
            onDismiss = { showEditDialog = false }
        )
    }
}

private fun metaLine(player: Player): String {
    val races = listOfNotNull(player.race1, player.race2)
    val classes = listOfNotNull(player.class1, player.class2)
    val race = if (races.isEmpty()) "Без расы" else races.joinToString("/")
    val cls = if (classes.isEmpty()) "Без класса" else classes.joinToString("/")
    return "$race · $cls"
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
        border = BorderStroke(1.dp, if (enabled) Outline else Outline.copy(alpha = 0.5f)),
        colors = IconButtonDefaults.outlinedIconButtonColors(
            contentColor = OnBackground,
            disabledContentColor = OnSurfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PowerIcon(power: Int) {
    val iconRes = when {
        power >= 30 -> R.drawable.ic_power_mace
        power >= 20 -> R.drawable.ic_power_axe
        power >= 10 -> R.drawable.ic_power_sword
        else -> R.drawable.ic_power_dagger
    }
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = OnSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
private fun LevelMedal(level: Int, isWinner: Boolean) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(if (isWinner) Primary else SurfaceBright)
            .border(1.dp, if (isWinner) Primary else Outline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = level.toString(),
            style = LevelMedalStyle,
            color = if (isWinner) Surface else OnBackground
        )
    }
}

@Composable
private fun DeltaChip(delta: Int) {
    val color = if (delta > 0) LevelUp else LevelDown
    Text(
        text = if (delta > 0) "+$delta" else delta.toString(),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun WinnerStamp() {
    Text(
        text = "ПОБЕДИТЕЛЬ",
        style = MaterialTheme.typography.labelSmall,
        color = Surface,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Secondary)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun PlayerEditDialog(
    player: Player,
    onSave: (Int, String?, String?, String?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var race1 by remember { mutableStateOf(player.race1 ?: "") }
    var race2 by remember { mutableStateOf(player.race2 ?: "") }
    var class1 by remember { mutableStateOf(player.class1 ?: "") }
    var class2 by remember { mutableStateOf(player.class2 ?: "") }
    val availableRaces = PlayerRace.entries.map { it.label }
    val availableClasses = PlayerClass.entries.map { it.label }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Параметры: ${player.name}",
                style = MaterialTheme.typography.titleMedium,
                color = OnBackground
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Раса 1", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                    if (race1.isNotBlank() && race1 != "Человек") {
                        TextButton(onClick = { race1 = "Человек" }) {
                            Text("Убрать", color = Primary)
                        }
                    }
                }
                RaceClassDropdown(
                    selected = race1,
                    options = availableRaces.filter { it != race2 || it.isBlank() },
                    onSelect = { race1 = it },
                    label = "Выберите расу"
                )

                if (race1.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Раса 2", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                        if (race2.isNotBlank()) {
                            TextButton(onClick = { race2 = "" }) {
                                Text("Убрать", color = Primary)
                            }
                        }
                    }
                    RaceClassDropdown(
                        selected = race2,
                        options = availableRaces.filter { it != race1 || it.isBlank() },
                        onSelect = { race2 = it },
                        label = "Вторая раса"
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Класс 1", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                    if (class1.isNotBlank()) {
                        TextButton(onClick = {
                            class1 = class2
                            class2 = ""
                        }) {
                            Text("Убрать", color = Primary)
                        }
                    }
                }
                RaceClassDropdown(
                    selected = class1,
                    options = availableClasses.filter { it != class2 || it.isBlank() },
                    onSelect = { class1 = it },
                    label = "Выберите класс"
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Класс 2", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                    if (class2.isNotBlank()) {
                        TextButton(onClick = { class2 = "" }) {
                            Text("Убрать", color = Primary)
                        }
                    }
                }
                RaceClassDropdown(
                    selected = class2,
                    options = availableClasses.filter { it != class1 || it.isBlank() },
                    onSelect = { class2 = it },
                    label = "Второй класс"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    player.power,
                    race1.ifBlank { null },
                    race2.ifBlank { null },
                    class1.ifBlank { null },
                    class2.ifBlank { null }
                )
            }) {
                Text("Сохранить", color = Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = OnSurfaceVariant) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RaceClassDropdown(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = modifier.menuAnchor().fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
            }
        }
    }
}
