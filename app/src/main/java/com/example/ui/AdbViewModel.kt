package com.example.ui

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AdbConfig
import com.example.data.AdbRepository
import com.example.data.HistoryItem
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdbViewModel(
    private val repository: AdbRepository,
    private val filesDir: java.io.File
) : ViewModel() {

    var ipAddress = mutableStateOf("")
    var port = mutableStateOf("5555")
    var command = mutableStateOf("")
    var autoRunOnLaunch = mutableStateOf(true)

    var consoleOutput = mutableStateOf("")
    var executionStatus = mutableStateOf("IDLE") // IDLE, CONNECTING, RUNNING, SUCCESS, FAILED

    val historyState: StateFlow<List<HistoryItem>> = repository.historyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var hasAutoRunExecuted = false

    fun initLoad() {
        if (hasAutoRunExecuted) return
        hasAutoRunExecuted = true

        viewModelScope.launch {
            try {
                val saved = repository.getConfig()
                if (saved != null) {
                    ipAddress.value = saved.ipAddress
                    port.value = saved.port.toString()
                    command.value = saved.command
                    autoRunOnLaunch.value = saved.autoRunOnLaunch

                    appendLog("🔋 Saved Configuration Loaded: ${saved.ipAddress}:${saved.port}")
                    if (saved.autoRunOnLaunch && saved.ipAddress.isNotEmpty()) {
                        appendLog("⚡ Autostart enabled. Initiating launch execution...")
                        testAdbConnection(
                            saved.ipAddress,
                            saved.port,
                            saved.command
                        )
                    }
                } else {
                    // Default settings for fresh app
                    ipAddress.value = "192.168.1.100"
                    port.value = "5555"
                    command.value = "getprop ro.product.model"
                    autoRunOnLaunch.value = true
                    appendLog("👋 Welcome! Specify a target Android device IP and Port to run ADB commands over TCP/IP.")
                }
            } catch (t: Throwable) {
                appendLog("⚠️ Database Load Warning: ${t.localizedMessage ?: t.javaClass.simpleName}")
                // Apply fallback defaults
                ipAddress.value = "192.168.1.100"
                port.value = "5555"
                command.value = "getprop ro.product.model"
                autoRunOnLaunch.value = true
            }
        }
    }

    fun executeTest() {
        val ip = ipAddress.value.trim()
        val portStr = port.value.trim()
        val cmd = command.value.trim()

        if (ip.isEmpty()) {
            appendLog("❌ Error: IP Address cannot be empty")
            return
        }

        val portInt = portStr.toIntOrNull()
        if (portInt == null || portInt !in 1..65535) {
            appendLog("❌ Error: Invalid Port (must be 1-65535)")
            return
        }

        if (cmd.isEmpty()) {
            appendLog("❌ Error: Command cannot be empty")
            return
        }

        // Save state immediately with error safety
        viewModelScope.launch {
            try {
                repository.saveConfig(
                    AdbConfig(
                        ipAddress = ip,
                        port = portInt,
                        command = cmd,
                        autoRunOnLaunch = autoRunOnLaunch.value
                    )
                )
            } catch (t: Throwable) {
                appendLog("⚠️ DB Save Failed: ${t.localizedMessage ?: t.javaClass.simpleName}")
            }
        }

        testAdbConnection(ip, portInt, cmd)
    }

    private suspend fun getOrCreateKeyPair(): dadb.AdbKeyPair {
        val privateKeyFile = java.io.File(filesDir, "adbkey")
        val publicKeyFile = java.io.File(filesDir, "adbkey.pub")
        return withContext(Dispatchers.IO) {
            val keyPair: dadb.AdbKeyPair = try {
                if (privateKeyFile.exists() && publicKeyFile.exists()) {
                    withContext(Dispatchers.Main) {
                        appendLog("🔑 Existing secure keypair found.")
                    }
                    dadb.AdbKeyPair.read(privateKeyFile, publicKeyFile) as dadb.AdbKeyPair
                } else {
                    withContext(Dispatchers.Main) {
                        appendLog("🔑 RSA Keypair missing. Creating new 2048-bit ADB keys inside target directory...")
                    }
                    val pair = dadb.AdbKeyPair.generate(privateKeyFile, publicKeyFile) as dadb.AdbKeyPair
                    withContext(Dispatchers.Main) {
                        appendLog("🔑 Keypair generated successfully!")
                    }
                    pair
                }
            } catch (e: Throwable) {
                withContext(Dispatchers.Main) {
                    appendLog("⚠️ Exception initializing keypair: ${e.message}. Generating ephemeral keypair as fallback...")
                }
                try {
                    val tempPrivateFile = java.io.File.createTempFile("temp_adbkey", null, filesDir)
                    val tempPublicFile = java.io.File(tempPrivateFile.parent, "${tempPrivateFile.name}.pub")
                    val pair = dadb.AdbKeyPair.generate(tempPrivateFile, tempPublicFile) as dadb.AdbKeyPair
                    try {
                        tempPrivateFile.delete()
                        tempPublicFile.delete()
                    } catch (ignored: java.lang.Exception) {}
                    pair
                } catch (inner: Throwable) {
                    throw RuntimeException("Strict cryptographic configuration failure", inner)
                }
            }
            keyPair
        }
    }

    private fun testAdbConnection(ip: String, portInt: Int, rawCommand: String) {
        viewModelScope.launch {
            executionStatus.value = "CONNECTING"
            appendLog("📡 Connecting to target device at $ip:$portInt ...")

            // Strip typical user input prefixes of 'adb shell' or 'shell'
            var cleanCmd = rawCommand.trim()
            if (cleanCmd.startsWith("adb shell ", ignoreCase = true)) {
                cleanCmd = cleanCmd.substring("adb shell ".length).trim()
            } else if (cleanCmd.startsWith("shell ", ignoreCase = true)) {
                cleanCmd = cleanCmd.substring("shell ".length).trim()
            }

            withContext(Dispatchers.IO) {
                var tempDadb: Dadb? = null
                try {
                    val keyPair = getOrCreateKeyPair()
                    
                    withContext(Dispatchers.Main) {
                        appendLog("📡 Initiating session authentication with RSA keypair...")
                    }
                    
                    // We attempt to establish the dadb connection.
                    tempDadb = Dadb.create(ip, portInt, keyPair)
                    
                    withContext(Dispatchers.Main) {
                        appendLog("🤝 ADB connection established! Negotiating authentication handshake...")
                        executionStatus.value = "RUNNING"
                        appendLog("⚙️ Executing command: '$cleanCmd' ...")
                    }

                    val shellResult = tempDadb.shell(cleanCmd)

                    withContext(Dispatchers.Main) {
                        val exitCode = shellResult.exitCode
                        val outputText = shellResult.allOutput
                        appendLog("✅ Execution complete (Exit code $exitCode):")
                        appendLog(outputText)
                        executionStatus.value = "SUCCESS"

                        // Add to database history
                        viewModelScope.launch {
                            repository.addHistory(
                                HistoryItem(
                                    ip = ip,
                                    port = portInt,
                                    command = rawCommand,
                                    status = "SUCCESS",
                                    output = "Exit code $exitCode\n$outputText"
                                )
                            )
                        }
                    }

                } catch (e: ConnectException) {
                    withContext(Dispatchers.Main) {
                        appendLog("❌ Connection Refused: Could not connect to $ip:$portInt. Ensure wireless debugging is enabled on the target device, or connect via USB first to run 'adb tcpip 5555'.")
                        executionStatus.value = "FAILED"
                        saveHistoryFailed(ip, portInt, rawCommand, e)
                    }
                } catch (e: SocketTimeoutException) {
                    withContext(Dispatchers.Main) {
                        appendLog("❌ Connection Timeout: Device at $ip:$portInt took too long to respond.")
                        executionStatus.value = "FAILED"
                        saveHistoryFailed(ip, portInt, rawCommand, e)
                    }
                } catch (e: IOException) {
                    withContext(Dispatchers.Main) {
                        appendLog("❌ IO Error: ${e.localizedMessage ?: "Failed during input/output stream operations"}")
                        executionStatus.value = "FAILED"
                        saveHistoryFailed(ip, portInt, rawCommand, e)
                    }
                } catch (e: Throwable) {
                    withContext(Dispatchers.Main) {
                        appendLog("❌ Error occurred: ${e.localizedMessage ?: "Unknown system error"}")
                        executionStatus.value = "FAILED"
                        saveHistoryFailed(ip, portInt, rawCommand, e)
                    }
                } finally {
                    try {
                        tempDadb?.close()
                    } catch (ignored: Throwable) {}
                }
            }
        }
    }

    private fun saveHistoryFailed(ip: String, portInt: Int, rawCommand: String, e: Throwable) {
        viewModelScope.launch {
            try {
                repository.addHistory(
                    HistoryItem(
                        ip = ip,
                        port = portInt,
                        command = rawCommand,
                        status = "FAILED",
                        output = e.localizedMessage ?: e.javaClass.simpleName
                    )
                )
            } catch (t: Throwable) {
                appendLog("⚠️ DB Warning: Failed to record failed session state locally.")
            }
        }
    }

    fun appendLog(msg: String) {
        val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        consoleOutput.value = consoleOutput.value + "[$timestamp] $msg\n"
    }

    fun clearConsole() {
        consoleOutput.value = ""
        appendLog("🧹 Console cleared.")
    }

    fun clearHistory() {
        viewModelScope.launch {
            try {
                repository.clearHistory()
                appendLog("🧹 Execution history cleared.")
            } catch (t: Throwable) {
                appendLog("⚠️ DB Error: Could not clear execution history (${t.localizedMessage ?: t.javaClass.simpleName})")
            }
        }
    }
}

class AdbViewModelFactory(
    private val repository: AdbRepository,
    private val filesDir: java.io.File
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdbViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdbViewModel(repository, filesDir) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
