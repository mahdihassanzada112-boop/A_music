package com.amusic.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.amusic.core.database.AMusicDatabase
import com.amusic.core.database.MIGRATION_2_3
import com.amusic.core.database.MIGRATION_3_4
import com.amusic.core.database.MIGRATION_4_5
import com.amusic.core.database.MIGRATION_5_6
import com.amusic.core.common.EqPreset
import com.amusic.core.common.LandscapeLayout
import com.amusic.core.common.ThemeId
import com.amusic.core.common.BuiltInPreset
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LyricsStorageTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Builds the database exactly as Phase 2 and 3 shipped it, from the exported schema. */
    private fun createVersion2(name: String) {
        val schema = JSONObject(
            File("../core/database/schemas/com.amusic.core.database.AMusicDatabase/2.json").readText(),
        ).getJSONObject("database")
        val file = context.getDatabasePath(name).also { it.parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                fun run(sql: String) = db.execSQL(sql.replace("${'$'}{TABLE_NAME}", table))
                run(entity.getString("createSql"))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) run(indices.getJSONObject(j).getString("createSql"))
            }
            db.execSQL("INSERT INTO favorites (songId, addedAt) VALUES (7, 1)")
            db.execSQL("INSERT INTO playlists (id, name, createdAt) VALUES (1, 'mine', 1)")
            db.version = 2
        }
    }

    @Test fun upgradeKeepsUserDataAndAddsLaterTables() = runBlocking {
        createVersion2("upgrade.db")
        val db = Room.databaseBuilder(context, AMusicDatabase::class.java, "upgrade.db")
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(listOf(7L), db.libraryDao().observeFavoriteIds().first())
            assertEquals("mine", db.libraryDao().observePlaylists().first().single().name)

            val lyrics = LyricsRepository(context, db.lyricsDao())
            assertNull(lyrics.observe(7).first())
            lyrics.save(7, "[00:01]a")
            lyrics.setOffset(7, 500_000)
            assertEquals(60_000L, lyrics.observe(7).first()!!.offsetMs)
            lyrics.save(7, "[00:02]b")
            assertEquals(0L, lyrics.observe(7).first()!!.offsetMs)
            lyrics.save(7, "  ")
            assertNull(lyrics.observe(7).first())

            val presets = PresetRepository(db.presetDao())
            presets.save("  ", BuiltInPreset.CONCERT.scene)
            presets.save(" Stage ", BuiltInPreset.CONCERT.scene)
            val saved = presets.presets.first().single()
            assertEquals("Stage", saved.name)
            assertEquals(BuiltInPreset.CONCERT.scene, saved.scene)
            presets.delete(saved.id)
            assertEquals(emptyList<BackgroundPreset>(), presets.presets.first())

            val profiles = ProfileRepository(db.profileDao())
            profiles.saveLayout(ThemeId.ARCH, "Wide", LandscapeLayout.ThreeColumns)
            profiles.saveLayout(ThemeId.ARCH, " ", LandscapeLayout.TwoColumns)
            val layout = profiles.layouts(ThemeId.ARCH).first().single()
            assertEquals(LandscapeLayout.ThreeColumns, layout.layout)
            assertEquals(0, profiles.layouts(ThemeId.BOTANICAL).first().size)
            profiles.deleteLayout(layout.id)
            assertEquals(0, profiles.layouts(ThemeId.ARCH).first().size)
            profiles.saveCurve("Mine", EqPreset.ROCK.bands)
            val curve = profiles.curves.first().single()
            assertEquals(EqPreset.ROCK.bands, curve.bands)
            profiles.deleteCurve(curve.id)
            assertEquals(0, profiles.curves.first().size)
        } finally {
            db.close()
        }
    }
}
