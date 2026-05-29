package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CommandSnippet
import com.example.ui.MonitorStatus
import com.example.ui.ServerViewModel
import com.example.ui.SftpStatus
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerCabinScreen(
    viewModel: ServerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val server by viewModel.selectedServer.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    
    // 0 = Monitor, 1 = Terminal, 2 = SFTP
    var activeTab by remember { mutableStateOf(0) }

    if (server == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NeonTeal)
        }
        return
    }

    LiquidGlassBackground(modifier = modifier) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = {
                            viewModel.selectServer(null)
                            onNavigateBack()
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Return home",
                                tint = Color.White
                            )
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                server!!.name,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                server!!.host,
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                )
            },
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Acrylic Glass Slider Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val tabIdxs = listOf(0, 1, 2)
                    val iconOf: (Int) -> androidx.compose.ui.graphics.vector.ImageVector = { idx ->
                        when(idx) {
                            0 -> Icons.Default.Home
                            1 -> Icons.Default.Build
                            else -> Icons.Default.List
                        }
                    }
                    val labelOf: (Int) -> String = { idx ->
                        when(idx) {
                            0 -> "Monitor"
                            1 -> "Terminal"
                            else -> "SFTP"
                        }
                    }
                    
                    for (index in tabIdxs) {
                        val icon = iconOf(index)
                        val label = labelOf(index)
                        val isSelected = activeTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) NeonTeal.copy(alpha = 0.15f) else Color.Transparent
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) NeonTeal.copy(alpha = 0.4f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    activeTab = index
                                    if (index == 1) {
                                        viewModel.connectTerminal()
                                    }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) NeonTeal else Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Tab Content Switcher
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeTab) {
                        0 -> StatusCabinContent(viewModel = viewModel)
                        1 -> TerminalBashContent(viewModel = viewModel)
                        2 -> SftpExplorerContent(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

// ==========================================
// 1. STATUS MONITOR CONTENT (TAB 0)
// ==========================================
@Composable
fun StatusCabinContent(viewModel: ServerViewModel) {
    val status by viewModel.monitorStatus.collectAsStateWithLifecycle()

    when (status) {
        is MonitorStatus.Idle, is MonitorStatus.Connecting -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NeonTeal, strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Connecting SSH Health probe...",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                }
            }
        }
        is MonitorStatus.Offline -> {
            val errorMsg = (status as MonitorStatus.Offline).message
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = CoralRed,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Host Server Unreachable",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            errorMsg,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
        is MonitorStatus.Active -> {
            val stats = (status as MonitorStatus.Active).stats
            
            // Format raw sizes
            val ramTotalGb = stats.rawMemoryTotal.toDouble() / (1024 * 1024 * 1024)
            val ramUsedGb = stats.rawMemoryUsed.toDouble() / (1024 * 1024 * 1024)
            val diskTotalGb = stats.rawDiskTotal.toDouble() / (1024 * 1024 * 1024)
            val diskUsedGb = stats.rawDiskUsed.toDouble() / (1024 * 1024 * 1024)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // OS / Host Info Header Card
                item {
                    GlassyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = NeonTeal,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    stats.osName,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Hostname: ${stats.hostname}   •   ${stats.uptime}",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // Gauges Grid Layout
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatGauge(
                            label = "CPU Load",
                            value = stats.cpuUsage,
                            color = NeonTeal,
                            unit = "%",
                            subtitle = stats.cpuModel.take(24),
                            modifier = Modifier.weight(1f)
                        )
                        StatGauge(
                            label = "Memory RAM",
                            value = stats.memoryUsagePercent,
                            color = NeonPurple,
                            unit = "%",
                            subtitle = String.format("%.1f/%.1f GB", ramUsedGb, ramTotalGb),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatGauge(
                            label = "Storage Disk",
                            value = stats.diskUsagePercent,
                            color = NeonEmerald,
                            unit = "%",
                            subtitle = String.format("%.1f/%.1f GB", diskUsedGb, diskTotalGb),
                            modifier = Modifier.weight(1f)
                        )
                        
                        // Network speed dynamic panel
                        GlassyCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(144.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "Network Traffic",
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Rx Speed",
                                        tint = NeonTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        formatSpeed(stats.netRxSpeed),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Tx Speed",
                                        tint = NeonPurple,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        formatSpeed(stats.netTxSpeed),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Processes Summary or Info Tips
                item {
                    GlassyCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(
                                "Virtualization Node Status",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "ServerBox executes light monitoring telemetry loops via background SSH commands to prevent resource exhausting daemons from freezing daemon-workers.",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 2. TERMINAL BASH CONTENT (TAB 1)
// ==========================================
@Composable
fun TerminalBashContent(viewModel: ServerViewModel) {
    val termOutput by viewModel.terminalOutput.collectAsStateWithLifecycle()
    val isConnecting by viewModel.terminalConnecting.collectAsStateWithLifecycle()
    val snippets by viewModel.snippets.collectAsStateWithLifecycle()
    
    var commandLineInput by remember { mutableStateOf("") }
    val cleanedText = remember(termOutput) { cleanAnsiCodes(termOutput) }
    
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    // Automatically scroll to terminal bottom
    LaunchedEffect(cleanedText) {
        if (cleanedText.isNotEmpty()) {
            listState.animateScrollToItem(cleanedText.length / 100 + 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Monospace Console Logger Plate
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = cleanedText,
                        color = NeonEmerald,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 16.sp
                    )
                }
            }
            if (isConnecting) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonTeal, modifier = Modifier.size(24.dp))
                }
            }
        }

        // Horizontal saved CLI snippets quick executor row
        if (snippets.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(snippets) { snippet ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, NeonTeal.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .clickable {
                                viewModel.sendTerminalInput(snippet.command + "\n")
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = snippet.title,
                            color = NeonTeal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Terminal Modifier keys bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val keyHelpers = listOf("Ctrl+C", "Tab", "Esc", "Up Arrow", "Clear")
            keyHelpers.forEach { label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .clickable {
                            when (label) {
                                "Ctrl+C" -> viewModel.sendTerminalInput("\u0003")
                                "Tab" -> viewModel.sendTerminalInput("\t")
                                "Esc" -> viewModel.sendTerminalInput("\u001b")
                                "Up Arrow" -> viewModel.sendTerminalInput("\u001b[A")
                                "Clear" -> viewModel.sendTerminalInput("clear\n")
                            }
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Input bash row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = commandLineInput,
                onValueChange = { commandLineInput = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Enter terminal command...", color = Color.White.copy(alpha = 0.35f)) },
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NeonTeal,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                    focusedContainerColor = Color.White.copy(alpha = 0.04f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.02f),
                    cursorColor = NeonTeal
                ),
                singleLine = true
            )

            IconButton(
                onClick = {
                    val cmd = commandLineInput
                    viewModel.sendTerminalInput(cmd + "\n")
                    commandLineInput = ""
                    focusManager.clearFocus()
                },
                enabled = commandLineInput.isNotEmpty(),
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        if (commandLineInput.isNotEmpty()) NeonTeal.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f),
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        1.dp,
                        if (commandLineInput.isNotEmpty()) NeonTeal else Color.White.copy(alpha = 0.1f),
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Execute Command",
                    tint = if (commandLineInput.isNotEmpty()) NeonTeal else Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ==========================================
// 3. SFTP BROWSER CONTENT (TAB 2)
// ==========================================
@Composable
fun SftpExplorerContent(viewModel: ServerViewModel) {
    val sftpStatus by viewModel.sftpStatus.collectAsStateWithLifecycle()
    val currentPath by viewModel.sftpCurrentPath.collectAsStateWithLifecycle()

    var showMkdirDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<String?>(null) }
    var itemToDeleteIsDirectory by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Navigation Directory ribbon bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.navigateSftpBack() },
                enabled = currentPath != "/" && currentPath.isNotEmpty(),
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Directory back parent",
                    tint = if (currentPath != "/" && currentPath.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = currentPath,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { showMkdirDialog = true },
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Directory Folder",
                    tint = NeonTeal,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Folders and files directories
        when (sftpStatus) {
            is SftpStatus.Loading -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonTeal, strokeWidth = 2.5.dp)
                }
            }
            is SftpStatus.Error -> {
                val errorMsg = (sftpStatus as SftpStatus.Error).message
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassyCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = CoralRed,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("SFTP Access Rejected", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(errorMsg, color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
            }
            is SftpStatus.Success -> {
                val files = (sftpStatus as SftpStatus.Success).files
                if (files.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Directory is empty.",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(files) { file ->
                            GlassyCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (file.isDirectory) {
                                            val separator = if (currentPath.endsWith("/")) "" else "/"
                                            viewModel.loadSftpDirectory(currentPath + separator + file.name)
                                        }
                                    },
                                cornerRadius = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (file.isDirectory) Icons.Default.List else Icons.Default.Info,
                                        contentDescription = "File icon",
                                        tint = if (file.isDirectory) NeonTeal else Color.White.copy(alpha = 0.60f),
                                        modifier = Modifier.size(24.dp)
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            file.name,
                                            color = Color.White,
                                            fontWeight = if (file.isDirectory) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${file.permissions}  •  ${if (file.isDirectory) "dir" else formatBytes(file.size)}  •  ${file.mtimeString}",
                                            color = Color.White.copy(alpha = 0.45f),
                                            fontSize = 10.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    IconButton(
                                        onClick = {
                                            itemToDelete = file.name
                                            itemToDeleteIsDirectory = file.isDirectory
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete item",
                                            tint = CoralRed.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }

    // New Folder Dialog Screen
    if (showMkdirDialog) {
        var newFolderName by remember { mutableStateOf("") }
        var isMkdirRunning by remember { mutableStateOf(false) }
        var mkdirErrorMsg by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showMkdirDialog = false }) {
            GlassyCard(
                modifier = Modifier.width(300.dp),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Create New Directory",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    GlassyTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = "Directory Name",
                        placeholder = "e.g. www-data"
                    )

                    mkdirErrorMsg?.let { err ->
                        Text(err, color = CoralRed, fontSize = 11.sp, maxLines = 2)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showMkdirDialog = false },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        GlassyButton(
                            onClick = {
                                if (newFolderName.isNotEmpty() && !isMkdirRunning) {
                                    isMkdirRunning = true
                                    mkdirErrorMsg = null
                                    viewModel.createSftpDirectory(newFolderName) { success, err ->
                                        isMkdirRunning = false
                                        if (success) {
                                            showMkdirDialog = false
                                        } else {
                                            mkdirErrorMsg = err ?: "Write failure"
                                        }
                                    }
                                }
                            },
                            enabled = newFolderName.isNotEmpty() && !isMkdirRunning,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isMkdirRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Create", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    itemToDelete?.let { name ->
        var isDeleteRunning by remember { mutableStateOf(false) }
        var deleteErrorMsg by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { itemToDelete = null }) {
            GlassyCard(
                modifier = Modifier.width(300.dp),
                cornerRadius = 20.dp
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
                        modifier = Modifier.size(36.dp)
                    )

                    Text(
                        text = "SFTP File Deletion System",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Are you sure you want to permanently erase [$name] from server?",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    deleteErrorMsg?.let { err ->
                        Text(err, color = CoralRed, fontSize = 11.sp, maxLines = 2)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { itemToDelete = null },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Abort")
                        }

                        Button(
                            onClick = {
                                if (!isDeleteRunning) {
                                    isDeleteRunning = true
                                    deleteErrorMsg = null
                                    viewModel.deleteSftpItem(name, itemToDeleteIsDirectory) { success, err ->
                                        isDeleteRunning = false
                                        if (success) {
                                            itemToDelete = null
                                        } else {
                                            deleteErrorMsg = err ?: "Deletion failed"
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralRed.copy(alpha = 0.22f), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, CoralRed, RoundedCornerShape(12.dp))
                        ) {
                            if (isDeleteRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Delete", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Format Utilities
fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    return String.format("%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}

fun formatSpeed(bytesPerSec: Double): String {
    val kbps = bytesPerSec / 1024.0
    return if (kbps < 1024.0) {
        String.format("%.1f KB/s", kbps)
    } else {
        String.format("%.1f MB/s", kbps / 1024.0)
    }
}

// Strips ANSI escape coloring sequences to output super clean terminal plaintext on screen
fun cleanAnsiCodes(text: String): String {
    if (text.isEmpty()) return ""
    // Matches \u001B\[[;0-9]*[a-zA-Z] or backspace \b etc
    val ansiPattern = "\\x1B\\[[;0-9]*[a-zA-Z]".toRegex()
    var result = text.replace(ansiPattern, "")
    // Strip carriage returns followed by characters replacing back
    result = result.replace("\r\n", "\n").replace("\r", "")
    return result
}
