package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "servers")
data class Server(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val host: String,
    val port: Int = 22,
    val username: String,
    val password: String = "",
    val useKey: Boolean = false,
    val privateKey: String = "",
    val addedTime: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "snippets")
data class CommandSnippet(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val command: String,
    val description: String = ""
) : Serializable
