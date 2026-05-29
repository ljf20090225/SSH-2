package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CommandSnippet
import com.example.data.Server
import com.example.data.ServerRepository
import com.example.ssh.ServerMonitor
import com.example.ssh.ServerStats
import com.example.ssh.SshManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface MonitorStatus {
    object Idle : MonitorStatus
    object Connecting : MonitorStatus
    data class Active(val stats: ServerStats) : MonitorStatus
    data class Offline(val message: String) : MonitorStatus
}

sealed interface SftpStatus {
    object Idle : SftpStatus
    object Loading : SftpStatus
    data class Success(val files: List<SshManager.SftpFile>) : SftpStatus
    data class Error(val message: String) : SftpStatus
}

class ServerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ServerRepository
    
    val servers: StateFlow<List<Server>>
    val snippets: StateFlow<List<CommandSnippet>>

    private val _selectedServer = MutableStateFlow<Server?>(null)
    val selectedServer: StateFlow<Server?> = _selectedServer.asStateFlow()

    private val _monitorStatus = MutableStateFlow<MonitorStatus>(MonitorStatus.Idle)
    val monitorStatus: StateFlow<MonitorStatus> = _monitorStatus.asStateFlow()

    // Interactive Terminal states
    private var terminalSession: SshManager.TerminalSession? = null
    private val _terminalOutput = MutableStateFlow<String>("")
    val terminalOutput: StateFlow<String> = _terminalOutput.asStateFlow()
    private val _terminalConnecting = MutableStateFlow(false)
    val terminalConnecting: StateFlow<Boolean> = _terminalConnecting.asStateFlow()

    // SFTP files lists
    private val _sftpStatus = MutableStateFlow<SftpStatus>(SftpStatus.Idle)
    val sftpStatus: StateFlow<SftpStatus> = _sftpStatus.asStateFlow()
    private val _sftpCurrentPath = MutableStateFlow<String>("/")
    val sftpCurrentPath: StateFlow<String> = _sftpCurrentPath.asStateFlow()

    private var monitorJob: Job? = null
    private var terminalJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ServerRepository(database)

        servers = repository.allServers.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        snippets = repository.allSnippets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Prepopulate on startup if empty
        viewModelScope.launch {
            if (repository.allSnippets.first().isEmpty()) {
                repository.prepopulateDefaultSnippets()
            }
            if (repository.allServers.first().isEmpty()) {
                // Prepopulate a gorgeous simulated demo Sandbox server for first launch experience
                repository.insertServer(
                    Server(
                        name = "🔮 Aura Glass Sandbox",
                        host = "127.0.0.1",
                        port = 22,
                        username = "amber-glass",
                        password = "demo",
                        addedTime = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun selectServer(server: Server?) {
        _selectedServer.value = server
        monitorJob?.cancel()
        _monitorStatus.value = MonitorStatus.Idle
        _terminalOutput.value = ""
        disconnectTerminal()

        if (server != null) {
            val isDemo = (server.host == "127.0.0.1" || server.host.lowercase() == "demo")
            _monitorStatus.value = MonitorStatus.Connecting
            
            // Start continuous monitoring stream
            monitorJob = viewModelScope.launch {
                ServerMonitor.monitorServer(server, isDemo)
                    .catch { e ->
                        _monitorStatus.value = MonitorStatus.Offline(e.localizedMessage ?: "Connection Timeout")
                    }
                    .collect { stats ->
                        _monitorStatus.value = MonitorStatus.Active(stats)
                    }
            }

            // Fetch root SFTP directory
            _sftpCurrentPath.value = "/"
            loadSftpDirectory("/")
        }
    }

    // Interactive Console logic
    fun connectTerminal() {
        val server = _selectedServer.value ?: return
        if (terminalSession?.isConnected == true) return

        disconnectTerminal()
        _terminalConnecting.value = true
        _terminalOutput.value = "Connecting to ${server.username}@${server.host}:${server.port}...\n"

        terminalSession = SshManager.TerminalSession(server)
        terminalJob = viewModelScope.launch {
            val isDemo = (server.host == "127.0.0.1" || server.host.lowercase() == "demo")

            if (isDemo) {
                _terminalConnecting.value = false
                _terminalOutput.value += "Welcome to Aura Glass Simulated Sandbox!\n" +
                        "This interactive console supports echo, help, ls, neofetch, clear, snippets, and math calculations.\n" +
                        "\nserene-glass-user@aura-glass:~$ "
                return@launch
            }

            terminalSession?.connect(
                onOutput = { chunk ->
                    viewModelScope.launch(Dispatchers.Main) {
                        _terminalConnecting.value = false
                        _terminalOutput.value += chunk
                    }
                },
                onError = { err ->
                    viewModelScope.launch(Dispatchers.Main) {
                        _terminalConnecting.value = false
                        _terminalOutput.value += "\n[Error] $err"
                    }
                }
            )
        }
    }

    fun sendTerminalInput(input: String) {
        val server = _selectedServer.value ?: return
        val isDemo = (server.host == "127.0.0.1" || server.host.lowercase() == "demo")

        if (isDemo) {
            // Simulate a fun, responsive terminal parsing mechanism
            val command = input.trim()
            if (command.isEmpty()) {
                _terminalOutput.value += "\nserene-glass-user@aura-glass:~$ "
                return
            }

            _terminalOutput.value += "\n" + command + "\n"
            when {
                command.lowercase() == "clear" -> {
                    _terminalOutput.value = "serene-glass-user@aura-glass:~$ "
                    return
                }
                command.lowercase() == "help" -> {
                    _terminalOutput.value += "Available commands:\n" +
                            "  neofetch   - Displays system banner and branding info.\n" +
                            "  ls         - Lists directory contents in aura sandbox.\n" +
                            "  uptime     - Prints server operation uptime.\n" +
                            "  date       - Prints current simulated standard date.\n" +
                            "  help       - Shows this helpful commands table.\n" +
                            "  snippets   - Displays pre-cached CLI automation profiles."
                }
                command.lowercase() == "neofetch" -> {
                    _terminalOutput.value += """
         .----.            serene-glass-user@aura-glass
       .########.          ---------------------------
      .##########.         OS: Liquid Glass Simulated Android OS
     .##((#####))#.        Kernel: Linux 6.1.18-aura-glass
     .##))#####((#.        Uptime: 12 days, 3 hours, 42 mins
     .##########.          Shell: bash 5.2.15
      .########.           Resolution: 1080x2400 (Fluid AMOLED)
        '----'             DE: Glassmorphism Material 3 Floating Desk
                           CPU: AMD Ryzen 9 7950X3D (32) @ 4.20GHz
                           Memory: 4096MB / 16384MB (25%)
                           GPU: Custom Liquid Glass Shader Engine
"""
                }
                command.lowercase() == "ls" -> {
                    _terminalOutput.value += "Downloads/  Documents/  Pictures/  configs/  docker-compose.yml  server_init.sh"
                }
                command.lowercase() == "uptime" -> {
                    _terminalOutput.value += "up 12 days, 3 hours, 42 minutes, 1 user, load average: 0.12, 0.08, 0.05"
                }
                command.lowercase() == "date" -> {
                    _terminalOutput.value += java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                }
                command.lowercase() == "snippets" -> {
                    _terminalOutput.value += "Cached Scripts:\n" +
                            "  1. System Check\n" +
                            "  2. Disk Usage\n" +
                            "  3. Docker Containers\n" +
                            "  4. Top Memory Hogs"
                }
                command.lowercase().startsWith("echo") -> {
                    _terminalOutput.value += command.removePrefix("echo").trim()
                }
                else -> {
                    _terminalOutput.value += "bash: $command: command not found (type 'help' for sandbox utilities)"
                }
            }
            _terminalOutput.value += "\nserene-glass-user@aura-glass:~$ "
        } else {
            terminalSession?.write(input)
        }
    }

    fun disconnectTerminal() {
        terminalSession?.disconnect()
        terminalJob?.cancel()
        _terminalConnecting.value = false
    }

    // SFTP Directory Browsing
    fun loadSftpDirectory(path: String) {
        val server = _selectedServer.value ?: return
        _sftpCurrentPath.value = path
        _sftpStatus.value = SftpStatus.Loading

        viewModelScope.launch {
            val isDemo = (server.host == "127.0.0.1" || server.host.lowercase() == "demo")
            if (isDemo) {
                // Simulate folders
                delay(600)
                val files = getMockSftpFiles(path)
                _sftpStatus.value = SftpStatus.Success(files)
                return@launch
            }

            val result = SshManager.getSftpFiles(server, path)
            if (result.isSuccess) {
                _sftpStatus.value = SftpStatus.Success(result.getOrThrow())
            } else {
                _sftpStatus.value = SftpStatus.Error(result.exceptionOrNull()?.localizedMessage ?: "Failed list folder")
            }
        }
    }

    fun navigateSftpBack() {
        val current = _sftpCurrentPath.value
        if (current == "/" || current.isEmpty()) return
        
        val lastSlash = current.substringBeforeLast("/")
        val parent = if (lastSlash.isEmpty()) "/" else lastSlash
        loadSftpDirectory(parent)
    }

    fun createSftpDirectory(dirName: String, onComplete: (Boolean, String?) -> Unit) {
        val server = _selectedServer.value ?: return
        val current = _sftpCurrentPath.value
        val isDemo = (server.host == "127.0.0.1" || server.host.lowercase() == "demo")

        viewModelScope.launch {
            if (isDemo) {
                delay(300)
                onComplete(true, null)
                loadSftpDirectory(current)
                return@launch
            }

            val result = SshManager.createSftpDirectory(server, current, dirName)
            if (result.isSuccess) {
                onComplete(true, null)
                loadSftpDirectory(current)
            } else {
                onComplete(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteSftpItem(name: String, isDirectory: Boolean, onComplete: (Boolean, String?) -> Unit) {
        val server = _selectedServer.value ?: return
        val current = _sftpCurrentPath.value
        val isDemo = (server.host == "127.0.0.1" || server.host.lowercase() == "demo")

        viewModelScope.launch {
            if (isDemo) {
                delay(300)
                onComplete(true, null)
                loadSftpDirectory(current)
                return@launch
            }

            val result = SshManager.deleteSftpFile(server, current, name, isDirectory)
            if (result.isSuccess) {
                onComplete(true, null)
                loadSftpDirectory(current)
            } else {
                onComplete(false, result.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    private fun getMockSftpFiles(path: String): List<SshManager.SftpFile> {
        return when (path) {
            "/" -> listOf(
                SshManager.SftpFile("Downloads", true, 0, "drwxr-xr-x", "May 29 12:30"),
                SshManager.SftpFile("Documents", true, 0, "drwxr-xr-x", "May 29 14:15"),
                SshManager.SftpFile("Pictures", true, 0, "drwxr-xr-x", "May 29 10:05"),
                SshManager.SftpFile("configs", true, 0, "drwxr-xr-x", "May 29 11:22"),
                SshManager.SftpFile("docker-compose.yml", false, 412, "-rw-r--r--", "May 29 09:40"),
                SshManager.SftpFile("server_init.sh", false, 1250, "-rwxr-xr-x", "May 29 11:00")
            )
            "/Downloads" -> listOf(
                SshManager.SftpFile("ubuntu-24.04-netboot.iso", false, 381000000, "-rw-r--r--", "May 27 15:44"),
                SshManager.SftpFile("backup_key.pem", false, 1675, "-rw-------", "May 28 18:23")
            )
            "/Documents" -> listOf(
                SshManager.SftpFile("system_requirements.md", false, 12404, "-rw-r--r--", "May 28 09:12"),
                SshManager.SftpFile("server-architecture.png", false, 280145, "-rw-r--r--", "May 28 20:01")
            )
            else -> listOf(
                SshManager.SftpFile("config.json", false, 512, "-rw-r--r--", "May 29 10:00")
            )
        }
    }

    // CRUD for Servers
    fun insertServer(server: Server) = viewModelScope.launch(Dispatchers.IO) {
        repository.insertServer(server)
    }

    fun updateServer(server: Server) = viewModelScope.launch(Dispatchers.IO) {
        repository.updateServer(server)
    }

    fun deleteServer(server: Server) = viewModelScope.launch(Dispatchers.IO) {
        if (_selectedServer.value?.id == server.id) {
            selectServer(null)
        }
        repository.deleteServer(server)
    }

    // CRUD for Snippets
    fun insertSnippet(snippet: CommandSnippet) = viewModelScope.launch(Dispatchers.IO) {
        repository.insertSnippet(snippet)
    }

    fun deleteSnippet(snippet: CommandSnippet) = viewModelScope.launch(Dispatchers.IO) {
        repository.deleteSnippet(snippet)
    }

    override fun onCleared() {
        super.onCleared()
        monitorJob?.cancel()
        disconnectTerminal()
    }
}
