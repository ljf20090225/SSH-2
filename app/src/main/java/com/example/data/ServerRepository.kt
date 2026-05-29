package com.example.data

import kotlinx.coroutines.flow.Flow

class ServerRepository(private val database: AppDatabase) {
    val serverDao = database.serverDao()
    val snippetDao = database.snippetDao()

    val allServers: Flow<List<Server>> = serverDao.getAllServers()
    val allSnippets: Flow<List<CommandSnippet>> = snippetDao.getAllSnippets()

    suspend fun insertServer(server: Server) = serverDao.insertServer(server)
    suspend fun updateServer(server: Server) = serverDao.updateServer(server)
    suspend fun deleteServer(server: Server) = serverDao.deleteServer(server)
    suspend fun getServerById(id: Int): Server? = serverDao.getServerById(id)

    suspend fun insertSnippet(snippet: CommandSnippet) = snippetDao.insertSnippet(snippet)
    suspend fun deleteSnippet(snippet: CommandSnippet) = snippetDao.deleteSnippet(snippet)

    suspend fun prepopulateDefaultSnippets() {
        val defaults = listOf(
            CommandSnippet(
                title = "🚀 System Check",
                command = "echo '--- SYSTEM INFO ---' && uname -snrvm && echo '--- UPTIME ---' && uptime && echo '--- CPU ---' && lscpu | grep 'Model name' || echo 'N/A' && echo '--- MEMORY ---' && free -h",
                description = "Gathers system parameters, architecture, uptime, CPU model, and free RAM."
            ),
            CommandSnippet(
                title = "💾 Disk Usage",
                command = "df -h",
                description = "Displays disk space details for all mounted filesystems in human-readable form."
            ),
            CommandSnippet(
                title = "🐳 Docker Containers",
                command = "docker ps --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'",
                description = "Lists running docker containers with customized table column printing."
            ),
            CommandSnippet(
                title = "🌐 Network Connections",
                command = "ss -tunlp",
                description = "Shows active listening tcp/udp sockets with process mappings."
            ),
            CommandSnippet(
                title = "🔥 Memory Hog Processes",
                command = "ps aux --sort=-%mem | head -n 10",
                description = "Lists the top 10 local running processes ordered by memory percentage usage."
            )
        )
        for (snippet in defaults) {
            snippetDao.insertSnippet(snippet)
        }
    }
}
