package com.hannah.eaglyric.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hannah.eaglyric.model.buildSongSearchText
import com.hannah.eaglyric.model.normalizeSongTitle

@Database(
    entities = [
        MasterSongEntity::class,
        LocalSongCustomizationEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class EaglyricDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `master_songs` ADD COLUMN `author` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `master_songs` ADD COLUMN `normalizedTitle` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `master_songs` ADD COLUMN `searchText` TEXT NOT NULL DEFAULT ''")

                val converters = Converters()
                val updates = mutableListOf<Triple<String, String, String>>()
                db.query("SELECT `id`, `title`, `slides` FROM `master_songs`").use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0)
                        val title = cursor.getString(1).orEmpty()
                        val rawSlides = cursor.getString(2).orEmpty()
                        val slides = runCatching { converters.toLyricSlides(rawSlides) }.getOrDefault(emptyList())
                        val normTitle = normalizeSongTitle(title).lowercase()
                        val searchTxt = buildSongSearchText(title = title, author = "", slides = slides)
                        updates += Triple(id, normTitle, searchTxt)
                    }
                }
                for ((id, normTitle, searchTxt) in updates) {
                    db.execSQL(
                        "UPDATE `master_songs` SET `normalizedTitle` = ?, `searchText` = ? WHERE `id` = ?",
                        arrayOf<Any>(normTitle, searchTxt, id)
                    )
                }

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_master_songs_active_title` ON `master_songs` (`isDeleted`, `title`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_master_songs_duplicate_lookup` ON `master_songs` (`isDeleted`, `mood`, `language`, `normalizedTitle`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_master_songs_active_author` ON `master_songs` (`isDeleted`, `author`)"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE `master_songs` SET `language` = 'TAGALOG' WHERE `language` = 'TAGLISH'")
            }
        }

        @Volatile
        private var INSTANCE: EaglyricDatabase? = null

        fun getInstance(context: Context): EaglyricDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EaglyricDatabase::class.java,
                    "eaglyric.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
