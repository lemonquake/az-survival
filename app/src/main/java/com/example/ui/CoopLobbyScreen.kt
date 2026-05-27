package com.example.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import com.example.model.ScreenState

@Composable
fun CoopLobbyScreen(viewModel: GameViewModel, saveState: SaveState?) {
    var customHostName by remember { mutableStateOf("TEAM SLAYER ROOM ⚡") }
    var userChatInput by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkWoodColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Simple elegant screen heading with back navigation
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { viewModel.navigateTo(ScreenState.MainMenu) },
                modifier = Modifier.background(Color.White.copy(0.08f), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ImmersiveTextMain)
            }
            Text(
                text = "AZ SURVIVOR CO-OP ROOMS",
                color = DeepGoldColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            IconButton(
                onClick = { viewModel.generateMockLobbies() },
                modifier = Modifier.background(Color.White.copy(0.08f), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = LightGoldColor)
            }
        }

        // Connection status card
        WoodGoldCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color.Green, RoundedCornerShape(5.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("ONLINE STATS: CONNECTED", color = ImmersiveTextMain, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Text("Gateway region: US-WEST AZ-SYNC-PROX | RTT: 15ms", color = ImmersiveTextSecondary, fontSize = 11.sp)
                }
            }
        }

        if (viewModel.selectedLobbyId.isEmpty()) {
            // First Pane: Browse & Host match rooms
            Text(
                text = "ACTIVE ROOMS LISTING",
                color = ImmersiveGoldDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start).padding(bottom = 8.dp)
            )

            viewModel.activeLobbiesList.forEach { lobby ->
                WoodGoldCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clickable { viewModel.selectLobby(lobby) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(lobby.name, color = ImmersiveTextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                if (lobby.hasCode) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = LightGoldColor, modifier = Modifier.size(13.dp))
                                }
                            }
                            Text("Host player: ${lobby.hostName} • Map: ${lobby.mapName}", color = ImmersiveTextSecondary, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${lobby.currentPlayers}/${lobby.maxPlayers} SLAYERS", color = DeepGoldColor, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Text("Ping: ${lobby.ping}ms", color = Color(0xFF81C784), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "HOST A NEW CO-OP MATCH",
                color = ImmersiveGoldDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start).padding(bottom = 8.dp)
            )

            WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = customHostName,
                    onValueChange = { customHostName = it },
                    label = { Text("Lobby Custom Display Name", color = ImmersiveTextSecondary) },
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = ImmersiveTextMain,
                        unfocusedTextColor = ImmersiveTextMain,
                        focusedContainerColor = Color(0xFF1E140B),
                        unfocusedContainerColor = Color(0xFF1E140B),
                        disabledContainerColor = Color(0xFF1E140B),
                        cursorColor = DeepGoldColor
                    ),
                    textStyle = TextStyle(color = ImmersiveTextMain),
                    modifier = Modifier.fillMaxWidth().testTag("lobby_name_field")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.hostLobby(customHostName) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("host_lobby_confirm")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Host", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("HOST CO-OP ROOM NOW", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Second Pane: Inside Lobby Arena chamber
            Text(
                text = "MATCH CHAMBER: ${viewModel.selectedLobbyId}",
                color = DeepGoldColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.Start).padding(bottom = 6.dp)
            )

            // Dynamic Peer Team Grid layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Main local hero card
                Box(modifier = Modifier.weight(1f)) {
                    WoodGoldCard {
                        Text("YOU (Me)", color = LightGoldColor, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Text(viewModel.selectedHero.displayName, color = ImmersiveTextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Comp: ${viewModel.selectedCompanion.name}", color = ImmersiveTextSecondary, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("HP: 100/100", color = Color.Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(Color.White.copy(0.12f), RoundedCornerShape(3.dp))
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight().background(Color.Green, RoundedCornerShape(3.dp)))
                        }
                    }
                }

                // Peers joined cards
                viewModel.coopPlayers.forEach { peer ->
                    Box(modifier = Modifier.weight(1f)) {
                        WoodGoldCard {
                            Text("PEER", color = Color(0xFFFF8A65), fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text(peer.name, color = ImmersiveTextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(peer.heroType.displayName, color = ImmersiveTextSecondary, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("HP: ${peer.currentHp.toInt()}/${peer.maxHp.toInt()}", color = Color.Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .background(Color.White.copy(0.12f), RoundedCornerShape(3.dp))
                            ) {
                                val ratio = peer.currentHp / peer.maxHp
                                Box(modifier = Modifier.fillMaxWidth(ratio).fillMaxHeight().background(Color.Green, RoundedCornerShape(3.dp)))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Co-op chat hub system
            WoodGoldCard(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                Text("CO-OP LIVE COMMS CHAT", color = DeepGoldColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                
                // Scrolling logs
                Box(
                    modifier = Modifier
                        .weight(1.0f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(viewModel.coopChatLogs) { log ->
                            Text(
                                text = log,
                                color = if (log.startsWith("💬")) ImmersiveTextMain else LightGoldColor,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }

                // Input Bar Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = userChatInput,
                        onValueChange = { userChatInput = it },
                        placeholder = { Text("Send group message...", color = ImmersiveTextSecondary, fontSize = 12.sp) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = ImmersiveTextMain,
                            unfocusedTextColor = ImmersiveTextMain,
                            focusedContainerColor = Color(0xFF1E140B),
                            unfocusedContainerColor = Color(0xFF1E140B),
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1.0f).testTag("chat_input_field")
                    )
                    IconButton(
                        onClick = {
                            viewModel.sendChatMessage(userChatInput)
                            userChatInput = ""
                        },
                        modifier = Modifier
                            .background(Color(0xFF8D6E63), RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick command actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { viewModel.shareResources() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD84315)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("share_gold_button")
                ) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = "Heal", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SHARE GOLD (HP)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        // Launch survival!
                        viewModel.startNewGame()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("launch_coop_match")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Launch", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("LAUNCH ARENA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
