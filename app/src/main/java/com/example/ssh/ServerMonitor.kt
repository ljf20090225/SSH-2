package com.example.ssh

import com.example.data.Server
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import java.util.regex.Pattern

data class ServerStats(
    val osName: String = "Linux 6.1.0-generic",
    val hostname: String = "serene-node-01",
    val uptime: String = "up 4 hours, 23 minutes",
    val cpuModel: String = "Intel(R) Xeon(R) Platinum CPU",
    val cpuUsage: Float = 12.5f,
    val rawMemoryTotal: Long = 16 * 1024 * 1024 * 1024L, // 16 GB
    val rawMemoryUsed: Long = 4 * 1024 * 1024 * 1024L,   // 4 GB
    val rawDiskTotal: Long = 80 * 1024 * 1024 * 1024L,   // 80 GB
    val rawDiskUsed: Long = 28 * 1024 * 1024 * 1024L,    // 28 GB
    val netRxSpeed: Double = 128 * 1024.0,              // 128 KiB/s
    val netTxSpeed: Double = 45 * 1024.0,               // 45 KiB/s
    val timestamp: Long = System.currentTimeMillis()
) {
    val memoryUsagePercent: Float
        get() = if (rawMemoryTotal > 0) (rawMemoryUsed.toFloat() / rawMemoryTotal) * 100f else 0f
        
    val diskUsagePercent: Float
        get() = if (rawDiskTotal > 0) (rawDiskUsed.toFloat() / rawDiskTotal) * 100f else 0f
}

object ServerMonitor {
    private const val MONITOR_CMD = """
echo "===STATS_V1==="
echo "===OS==="
uname -sr || echo "Linux"
echo "===HOSTNAME==="
hostname || echo "localhost"
echo "===UPTIME==="
uptime -p || uptime || echo "up 1 day"
echo "===CPU_MODEL==="
cat /proc/cpuinfo | grep 'model name' | head -n 1 | cut -d':' -f2 | xargs || echo "Generic CPU"
echo "===MEM==="
free -b | grep Mem || echo "Mem: 8589934592 4294967296 4294967296"
echo "===DISK==="
df -B1 / | tail -n 1 || echo "/dev/sda 50000000000 25000000000"
echo "===CPU_UTIL==="
top -bn1 | grep "Cpu(s)" | sed "s/.*, *\([0-9.]*\)%* id.*/\1/" | awk '{print 100 - $1}' || echo "15"
echo "===NET==="
cat /proc/net/dev | tail -n +3 | awk '{rx+=$2; tx+=$10} END {print rx " " tx}' || echo "0 0"
echo "===END==="
"""

    private var previousNetRx = 0L
    private var previousNetTx = 0L
    private var previousNetTimestamp = 0L

    suspend fun fetchStats(server: Server): Result<ServerStats> {
        val result = SshManager.executeCommand(server, MONITOR_CMD)
        if (result.isFailure) return Result.failure(result.exceptionOrNull() ?: Exception("Unknown monitor failure"))

        val raw = result.getOrNull() ?: ""
        return try {
            val stats = parseRawStats(raw)
            Result.success(stats)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseRawStats(raw: String): ServerStats {
        var osName = "Linux"
        var hostname = "localhost"
        var uptime = "unknown uptime"
        var cpuModel = "Generic CPU"
        var cpuUsage = 0f
        var memTotal = 8 * 1024 * 1024 * 1024L
        var memUsed = 2 * 1024 * 1024 * 1024L
        var diskTotal = 50 * 1024 * 1024 * 1024L
        var diskUsed = 20 * 1024 * 1024 * 1024L
        var netRx = 0L
        var netTx = 0L

        val lines = raw.lines().map { it.trim() }
        var currentSection = ""

        var index = 0
        while (index < lines.size) {
            val line = lines[index]
            if (line.startsWith("===") && line.endsWith("===")) {
                currentSection = line
                index++
                continue
            }

            when (currentSection) {
                "===OS===" -> {
                    if (line.isNotEmpty()) osName = line
                }
                "===HOSTNAME===" -> {
                    if (line.isNotEmpty()) hostname = line
                }
                "===UPTIME===" -> {
                    if (line.isNotEmpty()) uptime = line
                }
                "===CPU_MODEL===" -> {
                    if (line.isNotEmpty()) cpuModel = line
                }
                "===MEM===" -> {
                    // Expect format: Mem: total used free shared buff/cache available
                    if (line.startsWith("Mem:")) {
                        val parts = line.split(Pattern.compile("\\s+")).filter { it.isNotEmpty() }
                        if (parts.size >= 3) {
                            memTotal = parts[1].toLongOrNull() ?: memTotal
                            memUsed = parts[2].toLongOrNull() ?: memUsed
                        }
                    }
                }
                "===DISK===" -> {
                    // Expect: filesystem 1B-blocks used available use% mounted-on
                    val parts = line.split(Pattern.compile("\\s+")).filter { it.isNotEmpty() }
                    if (parts.size >= 4) {
                        diskTotal = parts[1].toLongOrNull() ?: diskTotal
                        diskUsed = parts[2].toLongOrNull() ?: diskUsed
                    }
                }
                "===CPU_UTIL===" -> {
                    if (line.isNotEmpty()) {
                        cpuUsage = line.toFloatOrNull() ?: cpuUsage
                    }
                }
                "===NET===" -> {
                    val parts = line.split(" ").filter { it.isNotEmpty() }
                    if (parts.size >= 2) {
                        netRx = parts[0].toLongOrNull() ?: 0L
                        netTx = parts[1].toLongOrNull() ?: 0L
                    }
                }
            }
            index++
        }

        // Speed calculation
        val now = System.currentTimeMillis()
        var rxSpeed = 0.0
        var txSpeed = 0.0
        if (previousNetTimestamp > 0 && now > previousNetTimestamp) {
            val elapsedSec = (now - previousNetTimestamp) / 1000.0
            if (netRx >= previousNetRx && netTx >= previousNetTx) {
                rxSpeed = (netRx - previousNetRx) / elapsedSec
                txSpeed = (netTx - previousNetTx) / elapsedSec
            }
        }
        previousNetRx = netRx
        previousNetTx = netTx
        previousNetTimestamp = now

        return ServerStats(
            osName = osName,
            hostname = hostname,
            uptime = uptime,
            cpuModel = cpuModel,
            cpuUsage = cpuUsage,
            rawMemoryTotal = memTotal,
            rawMemoryUsed = memUsed,
            rawDiskTotal = diskTotal,
            rawDiskUsed = diskUsed,
            netRxSpeed = rxSpeed,
            netTxSpeed = txSpeed,
            timestamp = now
        )
    }

    /**
     * Provide a live stream of server stats (real SSH or synthetic fallback).
     */
    fun monitorServer(server: Server, isDemo: Boolean = false): Flow<ServerStats> = flow {
        var baseCpu = 22f
        var baseMem = (4.2 * 1024 * 1024 * 1024).toLong()
        var baseDisk = (31.5 * 1024 * 1024 * 1024).toLong()
        
        while (true) {
            if (isDemo || server.host == "127.0.0.1" || server.host.lowercase() == "demo") {
                // Generate satisfying dynamic mock data simulating high fidelity server loading
                baseCpu = (baseCpu + (-12..12).random().toFloat()).coerceIn(4f, 98f)
                baseMem = (baseMem + (-50 * 1024 * 1024..50 * 1024 * 1024).random().toLong()).coerceIn(1L * 1024 * 1024 * 1024L, 15L * 1024 * 1024 * 1024L)
                baseDisk = (baseDisk + (-5 * 1024 * 1024..5 * 1024 * 1024).random().toLong()).coerceIn(10L * 1024 * 1024 * 1024L, 75L * 1024 * 1024 * 1024L)

                val rxSpeed = (45..2400).random() * 1024.0
                val txSpeed = (12..850).random() * 1024.0

                emit(
                    ServerStats(
                        osName = "Ubuntu 24.04.1 LTS",
                        hostname = "liquid-glass-node",
                        uptime = "up 12 days, 3 hours, 42 minutes",
                        cpuModel = "AMD Ryzen 9 7950X3D (16-Core)",
                        cpuUsage = baseCpu,
                        rawMemoryTotal = 16 * 1024 * 1024 * 1024L,
                        rawMemoryUsed = baseMem,
                        rawDiskTotal = 120 * 1024 * 1024 * 1024L,
                        rawDiskUsed = baseDisk,
                        netRxSpeed = rxSpeed,
                        netTxSpeed = txSpeed,
                        timestamp = System.currentTimeMillis()
                    )
                )
            } else {
                val res = fetchStats(server)
                if (res.isSuccess) {
                    emit(res.getOrThrow())
                } else {
                    // Fall back to offline exception stats or emit a failure
                    throw res.exceptionOrNull() ?: Exception("Stat loading error")
                }
            }
            delay(3000) // update every 3 seconds
        }
    }
}
