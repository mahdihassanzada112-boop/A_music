package com.amusic.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A song hidden in the vault. No foreign key, so a rescan never drops it. */
@Entity(tableName = "vault")
data class VaultEntity(@PrimaryKey val songId: Long, val addedAt: Long)
