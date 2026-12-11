package com.munchkin.tracker.presentation.game

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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

    val voiceTint = when (state.voiceState) {
        VoiceState.SLEEPING -> VoiceSleep
        VoiceState.ACTIVE -> VoiceActive
        VoiceState.RECORDING -> VoiceRecording
        VoiceState.ERROR -> VoiceError
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(
                title = "Манчкин",
                titleStyle = AppTitleStyle,
                actions = {
                    if (state.activeGame != null) {
                        GameTimer(state.timerSeconds)
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = { vm.undoLastAction() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Отменить последнее действие",
                                tint = OnTable
                            )
                        }
                        IconButton(onClick = onMicClick, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = if (state.voiceState == VoiceState.SLEEPING) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Микрофон",
                                tint = voiceTint
                            )
                        }
                    }
                }
            )

            if (state.activeGame == null && !state.isLoading) {
                NoGameContent(onStart = { showNewGameConfirm = true })
            } else {
                if (state.voiceState == VoiceState.RECORDING && state.recognizedText.isNotBlank()) {
                    RecordingStrip(text = state.recognizedText, onStop = onMicClick)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                }

                if (state.activeGame != null) {
                    GameActionBar(
                        onAddPlayer = { showAddPlayer = true },
                        onFinish = { showEndGame = true }
                    )
                }
            }
        }

        NotificationCard(
            message = state.snackbarMessage ?: "",
            isVisible = state.snackbarMessage != null,
            onDismiss = { vm.clearSnackbar() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.activeGame != null) 64.dp else 0.dp)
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
private fun NoGameContent(onStart: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            CardStack()
            Button(
                onClick = onStart,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOnTable, contentColor = OnBackground)
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Начать игру")
            }
        }
    }
}

@Composable
private fun CardStack() {
    Box(
        modifier = Modifier.size(width = 168.dp, height = 220.dp),
        contentAlignment = Alignment.Center
    ) {
        CardLayer(rotation = -7f, x = (-12).dp, y = 16.dp)
        CardLayer(rotation = 5f, x = 12.dp, y = 8.dp)
        CardLayer(rotation = 0f, x = 0.dp, y = 0.dp) {
            Icon(
                Icons.Default.Casino,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(56.dp)
            )
        }
    }
}

@Composable
private fun CardLayer(
    rotation: Float,
    x: Dp,
    y: Dp,
    content: @Composable () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .size(width = 140.dp, height = 190.dp)
            .offset(x = x, y = y)
            .rotate(rotation)
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .border(1.dp, Outline, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun RecordingStrip(text: String, onStop: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceVariant)
            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(VoiceRecording, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = OnBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onStop, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Stop, contentDescription = "Остановить запись", tint = VoiceRecording)
        }
    }
}

@Composable
private fun GameActionBar(onAddPlayer: () -> Unit, onFinish: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onAddPlayer,
            modifier = Modifier.weight(1f).height(48.dp),
            border = BorderStroke(1.dp, OnTable.copy(alpha = 0.35f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = OnTable)
        ) {
            Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Добавить")
        }
        Button(
            onClick = onFinish,
            modifier = Modifier.height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOnTable, contentColor = OnBackground)
        ) {
            Icon(Icons.Default.EmojiEvents, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Завершить")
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
