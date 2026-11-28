package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [KolamEntity::class, DotPresetEntity::class, Saved3dAreaEntity::class],
    version = 11,
    exportSchema = false
)
abstract class KolamDatabase : RoomDatabase() {
    abstract fun kolamDao(): KolamDao
    abstract fun dotPresetDao(): DotPresetDao
    abstract fun saved3dAreaDao(): Saved3dAreaDao

    companion object {
        @Volatile
        private var INSTANCE: KolamDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE kolam_designs ADD COLUMN edgeStyle TEXT NOT NULL DEFAULT 'SMOOTH'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kolam_designs_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `family` TEXT NOT NULL,
                        `formula` TEXT NOT NULL,
                        `squareRows` INTEGER NOT NULL,
                        `squareCols` INTEGER NOT NULL,
                        `diamondPeak` INTEGER NOT NULL,
                        `rowSequenceText` TEXT NOT NULL,
                        `dotsJson` TEXT NOT NULL,
                        `gatesJson` TEXT NOT NULL,
                        `freehandStrokesJson` TEXT NOT NULL,
                        `curvature` REAL NOT NULL,
                        `strokeWidth` REAL NOT NULL,
                        `colorMode` TEXT NOT NULL,
                        `brushColorHex` TEXT NOT NULL,
                        `rotationDegrees` REAL NOT NULL,
                        `chalkGlow` INTEGER NOT NULL,
                        `pingalaIndex` TEXT NOT NULL,
                        `strokeCount` INTEGER NOT NULL,
                        `totalLength` REAL NOT NULL,
                        `totalArea` REAL NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isPreloaded` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `kolam_designs_new` (
                        `id`, `name`, `description`, `family`, `formula`, `squareRows`, `squareCols`,
                        `diamondPeak`, `rowSequenceText`, `dotsJson`, `gatesJson`, `freehandStrokesJson`,
                        `curvature`, `strokeWidth`, `colorMode`, `brushColorHex`, `rotationDegrees`,
                        `chalkGlow`, `pingalaIndex`, `strokeCount`, `totalLength`, `totalArea`,
                        `isFavorite`, `isPreloaded`, `createdAt`, `updatedAt`
                    )
                    SELECT
                        `id`, `name`, `description`, `family`, `formula`, `squareRows`, `squareCols`,
                        `diamondPeak`, `rowSequenceText`, `dotsJson`, `gatesJson`, `freehandStrokesJson`,
                        `curvature`, `strokeWidth`, `colorMode`, `brushColorHex`, `rotationDegrees`,
                        `chalkGlow`, `pingalaIndex`, `strokeCount`, `totalLength`, `totalArea`,
                        `isFavorite`, `isPreloaded`, `createdAt`, `updatedAt`
                    FROM `kolam_designs`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `kolam_designs`")
                db.execSQL("ALTER TABLE `kolam_designs_new` RENAME TO `kolam_designs`")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE kolam_designs ADD COLUMN loopRadius REAL NOT NULL DEFAULT 0.45")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE kolam_designs ADD COLUMN vertexOffsetsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_3d_areas` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `bitmapPath` TEXT NOT NULL,
                        `viewMode` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `accentArgb` INTEGER NOT NULL,
                        `aspectRatio` REAL NOT NULL,
                        `defaultRotationX` REAL NOT NULL,
                        `defaultRotationY` REAL NOT NULL,
                        `isSlab3dDefault` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `saved_3d_areas` ADD COLUMN `geometryType` TEXT NOT NULL DEFAULT 'THRESHOLD_SLAB'"
                )
                db.execSQL(
                    "ALTER TABLE `saved_3d_areas` ADD COLUMN `reliefDepth` REAL NOT NULL DEFAULT 0.75"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `saved_3d_areas` ADD COLUMN `meshPath` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `saved_3d_areas` ADD COLUMN `rawImagePath` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `saved_3d_areas` ADD COLUMN `isolationMode` TEXT NOT NULL DEFAULT 'FLOATING_OBJECT'"
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `kolam_designs` ADD COLUMN `cloudSyncId` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `kolam_designs` ADD COLUMN `designCategory` TEXT NOT NULL DEFAULT 'KOLAM'"
                )
                db.execSQL(
                    "ALTER TABLE `kolam_designs` ADD COLUMN `canvasBackdropHex` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kolam_designs_clean` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `family` TEXT NOT NULL,
                        `formula` TEXT NOT NULL,
                        `squareRows` INTEGER NOT NULL,
                        `squareCols` INTEGER NOT NULL,
                        `diamondPeak` INTEGER NOT NULL,
                        `rowSequenceText` TEXT NOT NULL,
                        `dotsJson` TEXT NOT NULL,
                        `gatesJson` TEXT NOT NULL,
                        `freehandStrokesJson` TEXT NOT NULL,
                        `vertexOffsetsJson` TEXT NOT NULL,
                        `curvature` REAL NOT NULL,
                        `loopRadius` REAL NOT NULL,
                        `strokeWidth` REAL NOT NULL,
                        `colorMode` TEXT NOT NULL,
                        `brushColorHex` TEXT NOT NULL,
                        `rotationDegrees` REAL NOT NULL,
                        `chalkGlow` INTEGER NOT NULL,
                        `pingalaIndex` TEXT NOT NULL,
                        `strokeCount` INTEGER NOT NULL,
                        `totalLength` REAL NOT NULL,
                        `totalArea` REAL NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isPreloaded` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `cloudSyncId` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `kolam_designs_clean` (
                        `id`, `name`, `description`, `family`, `formula`, `squareRows`, `squareCols`,
                        `diamondPeak`, `rowSequenceText`, `dotsJson`, `gatesJson`, `freehandStrokesJson`,
                        `vertexOffsetsJson`, `curvature`, `loopRadius`, `strokeWidth`, `colorMode`,
                        `brushColorHex`, `rotationDegrees`, `chalkGlow`, `pingalaIndex`, `strokeCount`,
                        `totalLength`, `totalArea`, `isFavorite`, `isPreloaded`, `createdAt`, `updatedAt`,
                        `cloudSyncId`
                    )
                    SELECT
                        `id`, `name`, `description`, `family`, `formula`, `squareRows`, `squareCols`,
                        `diamondPeak`, `rowSequenceText`, `dotsJson`, `gatesJson`, `freehandStrokesJson`,
                        `vertexOffsetsJson`, `curvature`, `loopRadius`, `strokeWidth`, `colorMode`,
                        `brushColorHex`, `rotationDegrees`, `chalkGlow`, `pingalaIndex`, `strokeCount`,
                        `totalLength`, `totalArea`, `isFavorite`, `isPreloaded`, `createdAt`, `updatedAt`,
                        `cloudSyncId`
                    FROM `kolam_designs`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `kolam_designs`")
                db.execSQL("ALTER TABLE `kolam_designs_clean` RENAME TO `kolam_designs`")
            }
        }

        fun getInstance(context: Context): KolamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KolamDatabase::class.java,
                    "kolam_studio.db"
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11
                ).build().also { INSTANCE = it }
            }
        }
    }
}
