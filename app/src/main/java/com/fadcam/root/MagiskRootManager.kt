package com.fadcam.root

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class MagiskRootManager(private val context: Context) : RootManager {
    private val TAG = "MagiskRootManager"
    private var cachedSuPath: String? = null

    override suspend fun isRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        val suPath = getSuPath() ?: return@withContext false
        try {
            val process = Runtime.getRuntime().exec("$suPath -c exit 0")
            process.waitFor() == 0
        } catch (e: Exception) {
            Log.e(TAG, "Root check failed", e)
            false
        }
    }

    override suspend fun executeCommand(command: String): RootResult = withContext(Dispatchers.IO) {
        val suPath = getSuPath() ?: return@withContext RootResult(-1, "", "su binary not found")
        executeWithSu(suPath, command)
    }

    override suspend fun executeCommands(commands: List<String>): List<RootResult> = withContext(Dispatchers.IO) {
        val suPath = getSuPath() ?: return@withContext listOf(RootResult(-1, "", "su binary not found"))
        commands.map { executeWithSu(suPath, it) }
    }

    private fun executeWithSu(suPath: String, command: String): RootResult {
        try {
            val process = Runtime.getRuntime().exec("$suPath -c $command")
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).readText()
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).readText()
            val exitCode = process.waitFor()
            return RootResult(exitCode, stdout, stderr)
        } catch (e: Exception) {
            Log.e(TAG, "Command execution failed: $command", e)
            return RootResult(-1, "", e.message ?: "Unknown error")
        }
    }

    override fun isSuBinaryPresent(): Boolean {
        return getSuPath() != null
    }

    override fun getSuPath(): String? {
        if (cachedSuPath != null) return cachedSuPath
        val commonPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/sbin/su",
            "/vendor/bin/su",
            "/data/local/su",
            "/data/local/bin/su",
            "/data/local/xbin/su",
            "/su/bin/su",
            "/magisk/bin/su",
            "/magisk/su"
        )
        return commonPaths.firstOrNull { path ->
            java.io.File(path).exists()
        }?.also { cachedSuPath = it }
    }

    companion object {
        @Volatile private var INSTANCE: MagiskRootManager? = null
        fun getInstance(context: Context): MagiskRootManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MagiskRootManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}