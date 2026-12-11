package com.munchkin.tracker.presentation.game

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.munchkin.tracker.domain.model.Gender
import com.munchkin.tracker.domain.model.Player
import com.munchkin.tracker.domain.model.VoiceState
import com.munchkin.tracker.presentation.components.AppTopBar
import com.munchkin.tracker.presentation.components.GameTimer
import com.munchkin.tracker.presentation.components.NotificationCard
import com.munchkin.tracker.presentation.components.VoiceIndicator
import com.munchkin.tracker.presentation.players.PlayerManagementViewModel
import com.munchkin.tracker.ui.theme.*

@Composable
fun GameScreen(
    navController: NavController,
    vm: GameViewModel = hiltViewModel(),
    playerVm: PlayerManagementViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val playerState by playerVm.state.collectAsStateWithLifecycle()
    val amplitude by vm.voiceManager.amplitude.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showAddPlayer by remember { mutableStateOf(false) }
    var showEndGame by remember { mutableStateOf(false) }
    var showNewGameConfirm by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) vm.startVoiceListening() }

    val onMicClick: () -> Unit = {
        when {
            state.voiceState == VoiceState.RECORDING -> vm.stopVoiceListening()
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED ->
                vm.startVoiceListening()
            else -> permLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(
                title = "Манчкин",
                actions = {
                    if (state.activeGame != null) {
                        GameTimer(state.timerSeconds)
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { vm.undoLastAction() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Отменить последнее действие",
                                tint = OnSurfaceVariant
                            )
                        }
                    }
                }
            )

            if (state.activeGame == null && !state.isLoading) {
                VoiceIndicator(
                    voiceState = state.voiceState,
                    recognizedText = state.recognizedText,
                    amplitude = amplitude,
                    onMicClick = onMicClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    NoGamePlaceholder(onStart = { showNewGameConfirm = true })
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    item {
                        VoiceIndicator(
                            voiceState = state.voiceState,
                            recognizedText = state.recognizedText,
                            amplitude = amplitude,
                            onMicClick = onMicClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    items(state.players, key = { it.id }) { gp ->
                        PlayerCard(
                            gamePlayer = gp,
                            winLevel = state.activeGame?.winLevel ?: 10,
                            flashPositive = state.lastFlash[gp.id],
                            onIncrement = { vm.changeLevel(gp, 1) },
                            onDecrement = { vm.changeLevel(gp, -1) },
                            onPowerIncrement = { vm.changePower(gp.player.id, 1) },
                            onPowerDecrement = { vm.changePower(gp.player.id, -1) },
                            onGenderChange = { vm.updatePlayerGender(gp.player.id, it) },
                            onPlayerUpdate = { p, r1, r2, c1, c2 ->
                                vm.updatePlayerDetails(gp.player.id, p, r1, r2, c1, c2)
                            },
                            onNameChange = { vm.updatePlayerName(gp.player.id, it) }
                        )
                    }

                    if (state.activeGame != null) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showAddPlayer = true },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    border = BorderStroke(1.dp, Outline),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnBackground)
                                ) {
                                    Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Добавить")
                                }
                                Button(
                                    onClick = { showEndGame = true },
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Primary,
                                        contentColor = Surface
                                    )
                                ) {
                                    Icon(Icons.Default.EmojiEvents, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Завершить")
                                }
                            }
                        }
                    }
                }
            }
        }

        NotificationCard(
            message = state.snackbarMessage ?: "",
            isVisible = state.snackbarMessage != null,
            onDismiss = { vm.clearSnackbar() },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showAddPlayer) {
        AddPlayerDialog(
            existingPlayers = playerState.players,
            activePlayerIds = state.players.map { it.player.id }.toSet(),
            onAddExisting = { pid ->
                if (state.activeGame != null) vm.addPlayerToCurrentGame(pid) else showNewGameConfirm = true
            },
            onCreateNew = { n, g -> vm.createAndAddPlayer(n, g) },
            onDismiss = { showAddPlayer = false }
        )
    }
    if (showEndGame && state.players.isNotEmpty()) {
        EndGameDialog(
            players = state.players,
            winLevel = state.activeGame?.winLevel ?: 10,
            onConfirm = { vm.finishGame(it); showEndGame = false },
            onDismiss = { showEndGame = false }
        )
    }
    if (showNewGameConfirm) {
        NewGameSetupDialog(
            allPlayers = playerState.players,
            onStart = { ids, wl -> vm.startNewGame(ids, wl); showNewGameConfirm = false },
            onCreatePlayer = { n, g -> playerVm.addPlayer(n, g) },
            onDismiss = { showNewGameConfirm = false }
        )
    }
}

@Composable
private fun NoGamePlaceholder(onStart: () -> Unit) {
    Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(PrimaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Casino,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(40.dp)
            )
        }
        Text(
            text = "Партия ещё не начата",
            style = MaterialTheme.typography.headlineSmall,
            color = OnBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Добавьте игроков и начните новую игру — уровни, раса и класс будут под рукой.",
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onStart,
            colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = Surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Начать игру")
        }
    }
}

@Composable
private fun NewGameSetupDialog(
    allPlayers: List<Player>,
    onStart: (List<Long>, Int) -> Unit,
    onCreatePlayer: (String, Gender) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var newPlayerName by remember { mutableStateOf("") }
    var newPlayerGender by remember { mutableStateOf(Gender.MALE) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
        title = { Text("Новая игра", style = MaterialTheme.typography.titleLarge, color = OnBackground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Кто играет", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(allPlayers, key = { it.id }) { player ->
                        val isSelected = player.id in selectedIds
                        val canSelect = selectedIds.size < 10 || isSelected

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) PrimaryContainer else SurfaceVariant)
                                .then(
                                    if (canSelect) Modifier.clickable {
                                        selectedIds = if (isSelected) selectedIds - player.id
                                        else selectedIds + player.id
                                    } else Modifier
                                )
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (canSelect) {
                                        selectedIds = if (checked) selectedIds + player.id
                                        else selectedIds - player.id
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Primary),
                                enabled = canSelect
                            )
                            Text(
                                player.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (canSelect) OnBackground else OnSurfaceVariant,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = if (player.gender == Gender.MALE) Icons.Default.Male else Icons.Default.Female,
                                contentDescription = player.gender.label,
                                tint = if (player.gender == Gender.MALE) MaleColor else FemaleColor,
                                modifier = Modifier.size(18.dp).padding(end = 4.dp)
                            )
                        }
                    }
                }

                if (selectedIds.size >= 10) {
                    Text(
                        "Максимум 10 игроков",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }

                HorizontalDivider(color = Outline)
                Text("Добавить нового", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPlayerName,
                        onValueChange = {
                            newPlayerName = it
                            nameError = null
                        },
                        label = { Text("Имя") },
                        singleLine = true,
                        isError = nameError != null,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary)
                    )
                    IconButton(
                        onClick = {
                            if (newPlayerName.isNotBlank()) {
                                val nameExists = allPlayers.any {
                                    it.name.equals(newPlayerName.trim(), ignoreCase = true)
                                }
                                if (!nameExists) {
                                    onCreatePlayer(newPlayerName.trim(), newPlayerGender)
                                    newPlayerName = ""
                                    nameError = null
                                } else {
                                    nameError = "Игрок с таким именем уже существует"
                                }
                            }
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Add, "Добавить", tint = Primary)
                    }
                }
                if (nameError != null) {
                    Text(
                        nameError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = LevelDown
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(selectedIds.toList(), 10) },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = Surface)
            ) {
                Text("Начать игру")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = OnSurfaceVariant) }
        }
    )
}
