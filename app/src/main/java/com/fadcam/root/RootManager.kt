package com.fadcam.root

interface RootManager {
    suspend fun isRootAvailable(): Boolean
    suspend fun executeCommand(command: String): RootResult
    suspend fun executeCommands(commands: List<String>): List<RootResult>
    fun isSuBinaryPresent(): Boolean
    fun getSuPath(): String?
}

data class RootResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean
        get() = exitCode == 0
}