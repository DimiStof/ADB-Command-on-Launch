package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SettingsInputHdmi
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.AdbRepository
import com.example.data.HistoryItem
import com.example.ui.AdbViewModel
import com.example.ui.AdbViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        enableEdgeToEdge()
        
        // Setup database and repository layers
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AdbRepository(database)
        val viewModelFactory = AdbViewModelFactory(repository, applicationContext.filesDir)
        val viewModel = ViewModelProvider(this, viewModelFactory)[AdbViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val currentStatus by viewModel.executionStatus
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            // Deep black-gray solid dark aesthetic canvas
                            drawRect(color = Color(0xFF131416))
                            
                            // 1. Top-left Indigo translucent ambient blur ball
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF3F51B5).copy(alpha = 0.22f),
                                        Color(0xFF3F51B5).copy(alpha = 0.05f),
                                        Color.Transparent
                                    ),
                                    center = Offset(-size.width * 0.15f, -size.height * 0.05f),
                                    radius = size.width * 0.95f
                                ),
                                center = Offset(-size.width * 0.15f, -size.height * 0.05f),
                                radius = size.width * 0.95f
                            )
                            
                            // 2. Bottom-right soft lavender ambient glow ball
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFD0BCFF).copy(alpha = 0.15f),
                                        Color(0xFFD0BCFF).copy(alpha = 0.03f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 1.15f, size.height * 1.10f),
                                    radius = size.width * 1.05f
                                ),
                                center = Offset(size.width * 1.15f, size.height * 1.10f),
                                radius = size.width * 1.05f
                            )
                        },
                    containerColor = Color.Transparent,
                    topBar = { AdbTopBar(currentStatus = currentStatus) }
                ) { innerPadding ->
                    AdbConsoleScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdbTopBar(currentStatus: String) {
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                // Frosted design icon block with light accent frame
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFD0BCFF).copy(alpha = 0.15f))
                        .border(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = "ADB Console",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "ADB Remote",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.2).sp,
                        color = Color.White
                    )
                    Text(
                        text = "TERMINAL v2.4.0",
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = Color(0xFFC4C6D0).copy(alpha = 0.65f)
                    )
                }
            }
        },
        actions = {
            // Elegant top right status pill matching Design spec
            Box(
                modifier = Modifier
                    .padding(end = 16.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(Color(0xFF2F3033).copy(alpha = 0.55f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)), RoundedCornerShape(50.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusColor = when (currentStatus) {
                        "SUCCESS" -> Color(0xFF00FF88)
                        "FAILED" -> Color(0xFFFFB4AB)
                        "CONNECTING", "RUNNING" -> Color(0xFFFFB000)
                        else -> Color(0xFFFFB4AB)
                    }
                    val statusText = when (currentStatus) {
                        "SUCCESS" -> "CONNECTED"
                        "CONNECTING", "RUNNING" -> "CONNECTING"
                        "FAILED" -> "FAILED"
                        else -> "DISCONNECTED"
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(statusColor, CircleShape)
                    )
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = Color.White
        )
    )
}

@Composable
fun AdbConsoleScreen(
    viewModel: AdbViewModel,
    modifier: Modifier = Modifier
) {
    // Restores and saves device environment upon app startup
    LaunchedEffect(Unit) {
        viewModel.initLoad()
    }

    val historyItems by viewModel.historyState.collectAsState()
    val consoleText by viewModel.consoleOutput
    val currentStatus by viewModel.executionStatus

    // Automatically follow outputs by scrolling down to modern caret positions
    val scrollState = rememberScrollState()
    LaunchedEffect(consoleText) {
        if (consoleText.isNotEmpty()) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Device Configuration frosted Glass panel
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.05f)
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "TARGET CONFIGURATION",
                        color = Color(0xFFD0BCFF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp
                    )

                    // Unified Row for connection configs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = viewModel.ipAddress.value,
                            onValueChange = { viewModel.ipAddress.value = it },
                            label = { Text("IP Address", fontSize = 12.sp, color = Color.Gray) },
                            placeholder = { Text("192.168.1.100", color = Color.DarkGray) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Computer,
                                    contentDescription = "IP",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.LightGray,
                                focusedContainerColor = Color(0x33131416),
                                unfocusedContainerColor = Color(0x1F131416),
                                focusedBorderColor = Color(0xFFD0BCFF).copy(alpha = 0.5f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                focusedLabelColor = Color(0xFFD0BCFF),
                                unfocusedLabelColor = Color.Gray
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(2f)
                                .testTag("ip_address_input")
                        )

                        OutlinedTextField(
                            value = viewModel.port.value,
                            onValueChange = { viewModel.port.value = it },
                            label = { Text("Port", fontSize = 12.sp, color = Color.Gray) },
                            placeholder = { Text("5555", color = Color.DarkGray) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.SettingsInputHdmi,
                                    contentDescription = "Port",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.LightGray,
                                focusedContainerColor = Color(0x33131416),
                                unfocusedContainerColor = Color(0x1F131416),
                                focusedBorderColor = Color(0xFFD0BCFF).copy(alpha = 0.5f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                                focusedLabelColor = Color(0xFFD0BCFF),
                                unfocusedLabelColor = Color.Gray
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("port_input")
                        )
                    }

                    // Interactive command input textfield
                    OutlinedTextField(
                        value = viewModel.command.value,
                        onValueChange = { viewModel.command.value = it },
                        label = { Text("Command", fontSize = 12.sp, color = Color.Gray) },
                        placeholder = { Text("getprop ro.product.model", color = Color.DarkGray) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Command Chevron",
                                tint = Color(0xFFD0BCFF),
                                modifier = Modifier.size(20.dp)
                              )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedContainerColor = Color(0x33131416),
                            unfocusedContainerColor = Color(0x1F131416),
                            focusedBorderColor = Color(0xFFD0BCFF).copy(alpha = 0.5f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                            focusedLabelColor = Color(0xFFD0BCFF),
                            unfocusedLabelColor = Color.Gray
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("command_input")
                    )

                    // Auto-execute toggler line
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.autoRunOnLaunch.value = !viewModel.autoRunOnLaunch.value
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Icon(
                                imageVector = Icons.Default.NetworkCheck,
                                contentDescription = "Autostart Check",
                                tint = Color.Gray,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Auto-execute on startup",
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                        }
                        Switch(
                            checked = viewModel.autoRunOnLaunch.value,
                            onCheckedChange = { viewModel.autoRunOnLaunch.value = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFFD0BCFF),
                                checkedTrackColor = Color(0xFF4A4458).copy(alpha = 0.5f),
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color.DarkGray.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("auto_run_switch")
                        )
                    }
                }
            }
        }

        // Action Triggering grid area matching spec
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Secondary Glass frosted CLEAR log button
                OutlinedButton(
                    onClick = { viewModel.clearConsole() },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFD0BCFF),
                        containerColor = Color(0xFF4A4458).copy(alpha = 0.25f)
                    ),
                    border = BorderStroke(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.25f)),
                    modifier = Modifier
                        .height(54.dp)
                        .weight(1f)
                        .testTag("clear_console_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear logs",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CLEAR LOGS", 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp
                    )
                }

                // High contrast purple action launcher button
                Button(
                    onClick = { viewModel.executeTest() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (currentStatus == "CONNECTING" || currentStatus == "RUNNING") Color.DarkGray.copy(alpha = 0.6f) else Color(0xFFD0BCFF),
                        contentColor = Color(0xFF381E72)
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(54.dp)
                        .testTag("run_command_button"),
                    shape = RoundedCornerShape(28.dp),
                    enabled = currentStatus != "CONNECTING" && currentStatus != "RUNNING"
                ) {
                    if (currentStatus == "CONNECTING" || currentStatus == "RUNNING") {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.0.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (currentStatus == "CONNECTING") "CONNECTING..." else "EXECUTING...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Execute commands",
                            tint = Color(0xFF381E72),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "EXECUTE COMMAND",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }

        // Live interactive black-frosted Terminal Output screen
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONSOLE OUTPUT",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.0.sp,
                        color = Color(0xFFC4C6D0).copy(alpha = 0.8f)
                    )

                    // Elegant state pill inline marker
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when (currentStatus) {
                                    "SUCCESS" -> Color(0x2200FF88)
                                    "FAILED" -> Color(0x22FFB4AB)
                                    "CONNECTING", "RUNNING" -> Color(0x22FFB000)
                                    else -> Color.White.copy(alpha = 0.05f)
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = currentStatus,
                            color = when (currentStatus) {
                                "SUCCESS" -> Color(0xFF00FF88)
                                "FAILED" -> Color(0xFFFFB4AB)
                                "CONNECTING", "RUNNING" -> Color(0xFFFFB000)
                                else -> Color.LightGray
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Frosted terminal display panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 280.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(28.dp))
                        .padding(20.dp)
                        .testTag("console_logs_box")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    ) {
                        if (consoleText.isEmpty()) {
                            Text(
                                text = "Terminal Idle. Specify parameters above and hit Execute to establish secure TCP pipeline.\nPress saved connections below to instantly load profiles.",
                                color = Color.White.copy(alpha = 0.35f),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        } else {
                            Text(
                                text = consoleText,
                                color = Color(0xFFC4C6D0),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // History lists section title
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EXECUTION LOGS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.0.sp,
                    color = Color(0xFFC4C6D0).copy(alpha = 0.8f)
                )

                if (historyItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { viewModel.clearHistory() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear History",
                            tint = Color(0xFFFFB4AB).copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CLEAR ALL",
                            color = Color(0xFFFFB4AB).copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // List status items or place empty states
        if (historyItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.02f))
                        .border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "History empty. Successful runs are recorded here for quick restoration.",
                        color = Color.White.copy(alpha = 0.35f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(historyItems) { item ->
                HistoryItemRow(
                    item = item,
                    onItemClick = { clickedItem ->
                        viewModel.ipAddress.value = clickedItem.ip
                        viewModel.port.value = clickedItem.port.toString()
                        viewModel.command.value = clickedItem.command
                        viewModel.appendLog("📁 Shell environment restored: '${clickedItem.command}' on ${clickedItem.ip}")
                    }
                )
            }
        }

        // Navigation buffer padding
        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun HistoryItemRow(
    item: HistoryItem,
    onItemClick: (HistoryItem) -> Unit
) {
    val formattedTime = remember(item.timestamp) {
        SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()).format(Date(item.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onItemClick(item) }
            .testTag("history_item_${item.id}"),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.03f)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (item.status == "SUCCESS") Color(0x3300FF88) else Color(0x33FFB4AB)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                color = if (item.status == "SUCCESS") Color(0xFF00FF88) else Color(0xFFFFB4AB),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = "${item.ip}:${item.port}",
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = formattedTime,
                        color = Color.Gray,
                        fontSize = 10.sp
                    )
                }

                Text(
                    text = item.command,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Restore command profile",
                tint = Color.Gray,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
