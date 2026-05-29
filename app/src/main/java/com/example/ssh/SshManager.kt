package com.example.ssh

import com.example.data.Server
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.ChannelShell
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.Properties

object SshManager {
    private fun createSession(server: Server): Session {
        val jsch = JSch()
        if (server.useKey && server.privateKey.isNotEmpty()) {
            jsch.addIdentity("key", server.privateKey.toByteArray(), null, null)
        }
        val session = jsch.getSession(server.username, server.host, server.port)
        if (!server.useKey && server.password.isNotEmpty()) {
            session.setPassword(server.password)
        }
        val config = Properties()
        config["StrictHostKeyChecking"] = "no"
        session.setConfig(config)
        session.timeout = 10000 // 10s connection timeout
        return session
    }

    suspend fun testConnection(server: Server): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createSession(server)
            session.connect()
            session.disconnect()
        }
    }

    suspend fun executeCommand(server: Server, command: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createSession(server)
            session.connect()
            val channel = session.openChannel("exec") as ChannelExec
            channel.setCommand(command)
            val inputStream = channel.inputStream
            val errStream = channel.errStream
            channel.connect()

            val output = StringBuilder()
            val buffer = ByteArray(2048)
            while (true) {
                var checkedAny = false
                while (inputStream.available() > 0) {
                    val read = inputStream.read(buffer, 0, buffer.size)
                    if (read < 0) break
                    output.append(String(buffer, 0, read))
                    checkedAny = true
                }
                while (errStream.available() > 0) {
                    val read = errStream.read(buffer, 0, buffer.size)
                    if (read < 0) break
                    output.append(String(buffer, 0, read))
                    checkedAny = true
                }
                if (channel.isClosed) {
                    if (inputStream.available() <= 0 && errStream.available() <= 0) break
                }
                if (!checkedAny) {
                    delay(50)
                }
            }
            channel.disconnect()
            session.disconnect()
            output.toString()
        }
    }

    // Active Shell Session Holder for SSH Live Terminal
    class TerminalSession(val server: Server) {
        private var session: Session? = null
        private var channel: ChannelShell? = null
        private var inputStream: InputStream? = null
        private var outputStream: OutputStream? = null
        var isConnected = false
            private set

        suspend fun connect(onOutput: (String) -> Unit, onError: (String) -> Unit) = withContext(Dispatchers.IO) {
            try {
                session = createSession(server)
                session?.connect()
                channel = session?.openChannel("shell") as ChannelShell
                channel?.setPty(true)
                channel?.setPtyType("xterm-256color")
                inputStream = channel?.inputStream
                outputStream = channel?.outputStream
                channel?.connect()
                isConnected = true

                val buffer = ByteArray(2048)
                while (isConnected && channel?.isClosed == false) {
                    val available = inputStream?.available() ?: 0
                    if (available > 0) {
                        val read = inputStream?.read(buffer, 0, buffer.size) ?: -1
                        if (read > 0) {
                            val chunk = String(buffer, 0, read)
                            onOutput(chunk)
                        }
                    } else {
                        delay(50)
                    }
                }
            } catch (e: Exception) {
                onError("Terminal connection error: ${e.message}\n")
                disconnect()
            }
        }

        fun write(command: String) {
            if (!isConnected) return
            try {
                outputStream?.write(command.toByteArray())
                outputStream?.flush()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun disconnect() {
            isConnected = false
            runCatching { channel?.disconnect() }
            runCatching { session?.disconnect() }
            channel = null
            session = null
            inputStream = null
            outputStream = null
        }
    }

    // SFTP File Model
    data class SftpFile(
        val name: String,
        val isDirectory: Boolean,
        val size: Long,
        val permissions: String,
        val mtimeString: String
    )

    // SFTP Client Session
    suspend fun getSftpFiles(server: Server, path: String): Result<List<SftpFile>> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createSession(server)
            session.connect()
            val channel = session.openChannel("sftp") as ChannelSftp
            channel.connect()
            
            // Cd to requested path
            if (path.isNotEmpty()) {
                channel.cd(path)
            }
            
            val list = mutableListOf<SftpFile>()
            val vector = channel.ls(".")
            for (obj in vector) {
                val entry = obj as? ChannelSftp.LsEntry ?: continue
                if (entry.filename == "." || entry.filename == "..") continue
                val attrs = entry.attrs
                list.add(
                    SftpFile(
                        name = entry.filename,
                        isDirectory = attrs.isDir,
                        size = attrs.size,
                        permissions = attrs.permissionsString,
                        mtimeString = attrs.mtimeString
                    )
                )
            }
            // Sort directories first, then files alphabetically
            list.sortWith(compareBy<SftpFile> { !it.isDirectory }.thenBy { it.name.lowercase() })

            channel.disconnect()
            session.disconnect()
            list
        }
    }

    suspend fun createSftpDirectory(server: Server, parentPath: String, dirName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createSession(server)
            session.connect()
            val channel = session.openChannel("sftp") as ChannelSftp
            channel.connect()
            if (parentPath.isNotEmpty()) {
                channel.cd(parentPath)
            }
            channel.mkdir(dirName)
            channel.disconnect()
            session.disconnect()
        }
    }

    suspend fun deleteSftpFile(server: Server, parentPath: String, fileName: String, isDirectory: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createSession(server)
            session.connect()
            val channel = session.openChannel("sftp") as ChannelSftp
            channel.connect()
            if (parentPath.isNotEmpty()) {
                channel.cd(parentPath)
            }
            if (isDirectory) {
                channel.rmdir(fileName)
            } else {
                channel.rm(fileName)
            }
            channel.disconnect()
            session.disconnect()
        }
    }
}
