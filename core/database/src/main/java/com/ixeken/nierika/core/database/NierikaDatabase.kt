package com.ixeken.nierika.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ixeken.nierika.core.database.dao.AlbumDao
import com.ixeken.nierika.core.database.dao.MediaMetadataDao
import com.ixeken.nierika.core.database.dao.MediaTagDao
import com.ixeken.nierika.core.database.dao.VaultDao
import com.ixeken.nierika.core.database.entity.AlbumEntity
import com.ixeken.nierika.core.database.entity.AlbumMediaCrossRef
import com.ixeken.nierika.core.database.entity.AlbumTagEntity
import com.ixeken.nierika.core.database.entity.MediaMetadataEntity
import com.ixeken.nierika.core.database.entity.MediaTagEntity
import com.ixeken.nierika.core.database.entity.VaultMediaEntity

/**
 * Base de datos principal de Room para Nierika.
 */
@Database(
    entities = [
        AlbumEntity::class,
        AlbumMediaCrossRef::class,
        AlbumTagEntity::class,
        MediaMetadataEntity::class,
        MediaTagEntity::class,
        VaultMediaEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class NierikaDatabase : RoomDatabase() {
    abstract fun albumDao(): AlbumDao
    abstract fun mediaMetadataDao(): MediaMetadataDao
    abstract fun mediaTagDao(): MediaTagDao
    abstract fun vaultDao(): VaultDao

    companion object {
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE album_media_cross_ref ADD COLUMN addedAtMillis INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Agrega soporte de orden manual persistente a la tabla albums inicializando los registros
         * existentes segun su orden cronologico descendente para preservar la disposicion actual del usuario.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE albums SET sortOrder = (
                        SELECT COUNT(*) FROM albums AS other
                        WHERE other.createdAtMillis > albums.createdAtMillis
                           OR (other.createdAtMillis = albums.createdAtMillis AND other.id < albums.id)
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
