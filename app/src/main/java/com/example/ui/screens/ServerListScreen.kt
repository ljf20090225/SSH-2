package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CommandSnippet
import com.example.data.Server
import com.example.ui.ServerViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ServerListScreen(
    viewModel: ServerViewModel,
    onNavigateToCabin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val snippets by viewModel.snippets.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var serverToEdit by remember { mutableStateOf<Server?>(null) }
    var showDeleteConfirm by remember { mutableStateOf<Server?>(null) }
    
    // Add Snippet states
    var showAddSnippetDialog by remember { mutableStateOf(false) }

    LiquidGlassBackground(modifier = modifier) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = NeonTeal,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "ServerBox",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = NeonTeal.copy(alpha = 0.25f),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .border(1.5.dp, NeonTeal, CircleShape)
                        .testTag("fab_add_server")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Host Server",
                        modifier = Modifier.size(28.dp),
                        tint = NeonTeal
                    )
                }
            },
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Headline Title
                item {
                    Text(
                        text = "Hosts & Nodes",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                // Servers List
                if (servers.isEmpty()) {
                    item {
                        GlassyCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "No hosts added yet.",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                } else {
                    items(servers, key = { it.id }) { server ->
                        val isDemo = server.host == "127.0.0.1" || server.host.lowercase() == "demo"
                        
                        // Glassy Host Card
                        GlassyCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        viewModel.selectServer(server)
                                        onNavigateToCabin()
                                    },
                                    onLongClick = {
                                        if (!isDemo) {
                                            serverToEdit = server
                                        }
                                    }
                                )
                                .testTag("server_card_${server.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Status Glowing Icon
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            if (isDemo) NeonTeal.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                                            CircleShape
                                        )
                                        .border(
                                            1.dp,
                                            if (isDemo) NeonTeal.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.15f),
                                            CircleShape
                                        )
                                ) {
                                    Icon(
                                        imageVector = if (isDemo) Icons.Default.Star else Icons.Default.Settings,
                                        contentDescription = "Status icon",
                                        tint = if (isDemo) NeonTeal else Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // Host Server Details
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = server.name,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${server.username}@${server.host}:${server.port}",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Interactive Quick Buttons
                                if (!isDemo) {
                                    IconButton(
                                        onClick = { serverToEdit = server },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit server properties",
                                            tint = Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { showDeleteConfirm = server },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Server",
                                            tint = CoralRed.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    // Sandbox designator label
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(NeonPurple.copy(alpha = 0.2f))
                                            .border(1.dp, NeonPurple.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            "SANDBOX",
                                            color = NeonPurple,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Automation Command Snippets Header
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CLI Snippets & Scripts",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        IconButton(
                            onClick = { showAddSnippetDialog = true },
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.White.copy(alpha = 0.05f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Snippet",
                                tint = NeonTeal,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Snippets List
                if (snippets.isEmpty()) {
                    item {
                        GlassyCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No CLI snippets loaded.",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 13.sp,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                } else {
                    items(snippets, key = { "snippet_${it.id}" }) { snippet ->
                        GlassyCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = snippet.title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteSnippet(snippet) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Delete snippet",
                                            tint = Color.White.copy(alpha = 0.4f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                if (snippet.description.isNotEmpty()) {
                                    Text(
                                        text = snippet.description,
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(start = 26.dp, bottom = 4.dp, top = 2.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 26.dp, top = 6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.25f))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = snippet.command,
                                        color = NeonTeal,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Server Add / Edit Glass Dialogue Sheet
    if (showAddDialog || serverToEdit != null) {
        val server = serverToEdit
        var name by remember { mutableStateOf(server?.name ?: "") }
        var host by remember { mutableStateOf(server?.host ?: "") }
        var portStr by remember { mutableStateOf(server?.port?.toString() ?: "22") }
        var username by remember { mutableStateOf(server?.username ?: "") }
        var password by remember { mutableStateOf(server?.password ?: "") }
        var isConnectingTest by remember { mutableStateOf(false) }
        var connTestMsg by remember { mutableStateOf<String?>(null) }
        var connTestSuccess by remember { mutableStateOf<Boolean?>(null) }

        Dialog(onDismissRequest = {
            showAddDialog = false
            serverToEdit = null
        }) {
            GlassyCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(8.dp),
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (server == null) "Connect New Host" else "Edit Connection Details",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    GlassyTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Alias/Name",
                        placeholder = "e.g. production-database-01"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassyTextField(
                            value = host,
                            onValueChange = { host = it },
                            label = "Host / IP",
                            placeholder = "e.g. 192.168.1.10",
                            modifier = Modifier.weight(1f)
                        )
                        GlassyTextField(
                            value = portStr,
                            onValueChange = { portStr = it },
                            label = "Port",
                            placeholder = "22",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(85.dp)
                        )
                    }

                    GlassyTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = "SSH User",
                        placeholder = "root"
                    )

                    GlassyTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "SSH Password",
                        placeholder = "••••••••",
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )

                    // Test connection button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = {
                                val testServer = Server(
                                    name = name.ifEmpty { "Test" },
                                    host = host,
                                    port = portStr.toIntOrNull() ?: 22,
                                    username = username,
                                    password = password
                                )
                                isConnectingTest = true
                                connTestMsg = "Negotiating handshake..."
                                connTestSuccess = null
                                coroutineScope.launch {
                                    val result = com.example.ssh.SshManager.testConnection(testServer)
                                    isConnectingTest = false
                                    if (result.isSuccess) {
                                        connTestSuccess = true
                                        connTestMsg = "Handshake success!"
                                    } else {
                                        connTestSuccess = false
                                        connTestMsg = "Failed: ${result.exceptionOrNull()?.localizedMessage}"
                                    }
                                }
                            },
                            enabled = host.isNotEmpty() && username.isNotEmpty() && !isConnectingTest
                        ) {
                            Icon(
                                imageVector = if (connTestSuccess == true) Icons.Default.CheckCircle else Icons.Default.Refresh,
                                contentDescription = null,
                                tint = if (connTestSuccess == true) NeonEmerald else NeonTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Test Credentials",
                                color = if (connTestSuccess == true) NeonEmerald else NeonTeal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isConnectingTest) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = NeonTeal
                            )
                        }
                    }

                    connTestMsg?.let { msg ->
                        Text(
                            text = msg,
                            color = if (connTestSuccess == true) NeonEmerald else CoralRed,
                            fontSize = 11.sp,
                            maxLines = 2,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // Save / Cancel action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showAddDialog = false
                                serverToEdit = null
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Dismiss")
                        }

                        GlassyButton(
                            onClick = {
                                val newServer = Server(
                                    id = server?.id ?: 0,
                                    name = name.ifEmpty { host },
                                    host = host,
                                    port = portStr.toIntOrNull() ?: 22,
                                    username = username,
                                    password = password,
                                    addedTime = server?.addedTime ?: System.currentTimeMillis()
                                )
                                if (server == null) {
                                    viewModel.insertServer(newServer)
                                } else {
                                    viewModel.updateServer(newServer)
                                }
                                showAddDialog = false
                                serverToEdit = null
                            },
                            enabled = host.isNotEmpty() && username.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Commit", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // CLI Snippet Add Dialogue
    if (showAddSnippetDialog) {
        var title by remember { mutableStateOf("") }
        var command by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddSnippetDialog = false }) {
            GlassyCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(8.dp),
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Add CLI automation snippet",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    GlassyTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Script Title / Icon",
                        placeholder = "e.g. 🔄 Restart service"
                    )

                    GlassyTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = "Brief script description",
                        placeholder = "Clears caches and restarts microservice node."
                    )

                    GlassyTextField(
                        value = command,
                        onValueChange = { command = it },
                        label = "Single line bash scripts",
                        placeholder = "systemctl restart docker",
                        singleLine = false
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddSnippetDialog = false },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Keep Back")
                        }

                        GlassyButton(
                            onClick = {
                                if (title.isNotEmpty() && command.isNotEmpty()) {
                                    viewModel.insertSnippet(
                                        CommandSnippet(
                                            title = title,
                                            command = command,
                                            description = description
                                        )
                                    )
                                    showAddSnippetDialog = false
                                }
                            },
                            enabled = title.isNotEmpty() && command.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Store Script")
                        }
                    }
                }
            }
        }
    }

    // Delete Host Server confirmation dialog
    showDeleteConfirm?.let { server ->
        Dialog(onDismissRequest = { showDeleteConfirm = null }) {
            GlassyCard(
                modifier = Modifier.width(310.dp),
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning Delete icon",
                        tint = CoralRed,
                        modifier = Modifier.size(40.dp)
                    )
                    
                    Text(
                        text = "Sever Connection credentials",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Are you absolutely sure you want to remove host profile [${server.name}] from list?",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = null },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Abort")
                        }

                        Button(
                            onClick = {
                                viewModel.deleteServer(server)
                                showDeleteConfirm = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralRed.copy(alpha = 0.25f), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, CoralRed, RoundedCornerShape(12.dp))
                        ) {
                            Text("Purge", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
