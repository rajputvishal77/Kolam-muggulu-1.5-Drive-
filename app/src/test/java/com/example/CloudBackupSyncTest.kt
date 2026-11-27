package com.example

import com.example.data.AppSettings
import com.example.data.HomeStartTab
import com.example.data.cloud.CloudSyncMerger
import com.example.data.cloud.DriveBackupCodec
import com.example.data.cloud.DriveBackupDocument
import com.example.data.cloud.DriveBackupFileMeta
import com.example.engine.DotCoord
import com.example.engine.DotShape
import com.example.engine.FreehandMarkerStroke
import com.example.engine.GateCoord
import com.example.engine.GridFamily
import com.example.engine.GridPoint
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.LoopHandleKey
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.DrawingPaletteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CloudBackupSyncTest {

    private fun sampleDesign(
        id: Long = 1L,
        name: String = "Festival Lotus",
        favorite: Boolean = true,
        updatedAt: Long = 1_730_000_000_000L,
        cloudSyncId: String = "design_abc123"
    ): KolamDesign = KolamDesign(
        id = id,
        name = name,
        description = "Morning threshold kolam",
        family = GridFamily.DIAMOND,
        formula = "1-5-1",
        squareRows = 5,
        squareCols = 5,
        diamondPeak = 5,
        rowSequenceText = "1-3-5-3-1",
        dots = listOf(DotCoord(0, 0), DotCoord(2, 0), DotCoord(0, 2)),
        openGates = mapOf(GateCoord(1, 0) to true, GateCoord(0, 1) to false),
        markerStrokes = listOf(
            FreehandMarkerStroke(
                points = listOf(GridPoint(0f, 0f), GridPoint(1.5f, 1.25f)),
                colorHex = "#FDE047",
                widthDp = 12f,
                isClosed = true
            )
        ),
        vertexOffsets = mapOf(LoopHandleKey(0, 0, 1, 0) to GridPoint(0.15f, -0.25f)),
        curvature = 0.84f,
        loopRadius = 0.44f,
        strokeWidth = 4.6f,
        colorMode = KolamColorMode.SINGLE_BRUSH,
        brushColorHex = "#FF6B6B",
        rotationDegrees = 45f,
        chalkGlow = true,
        hideAutoWeave = false,
        isFavorite = favorite,
        isPreloaded = false,
        createdAt = 1_729_000_000_000L,
        updatedAt = updatedAt,
        cloudSyncId = cloudSyncId
    )

    @Test
    fun driveBackupDocumentRoundTripPreservesDesignsGeometryFavoritesAndSettings() {
        val originalDesign = sampleDesign()
        val customSettings = AppSettings(
            homeQuickToggleEnabled = false,
            homeStartTab = HomeStartTab.EXPLORE,
            themeMode = AppThemeMode.OLED,
            themePalette = AppThemePalette.TEMPLE_TERRACOTTA,
            enable3dFeatures = false,
            watermarkEnabled = false,
            shareWatermarkName = "MY STUDIO",
            dotShape = DotShape.DIAMOND,
            drawingPaletteMode = DrawingPaletteMode.OPPOSITE_TO_THEME,
            splatterCount = 14
        )
        val doc = DriveBackupDocument(
            schemaVersion = DriveBackupDocument.CURRENT_SCHEMA_VERSION,
            updatedAtMs = 1_730_500_000_000L,
            deviceName = "Pixel 9",
            accountEmail = "artist@example.com",
            accountName = "Kolam Artist",
            autoSyncEnabled = true,
            settingsUpdatedAtMs = 1_730_500_000_000L,
            settings = customSettings,
            designs = listOf(originalDesign)
        )

        val encoded = DriveBackupCodec.encode(doc)
        val decoded = DriveBackupCodec.decode(encoded)

        assertEquals(doc.schemaVersion, decoded.schemaVersion)
        assertEquals(doc.deviceName, decoded.deviceName)
        assertEquals(doc.accountEmail, decoded.accountEmail)
        assertEquals(1, decoded.designs.size)

        val restoredDesign = decoded.designs.first()
        assertEquals(originalDesign.name, restoredDesign.name)
        assertEquals(originalDesign.family, restoredDesign.family)
        assertEquals(originalDesign.dots, restoredDesign.dots)
        assertEquals(originalDesign.openGates, restoredDesign.openGates)
        assertEquals(originalDesign.markerStrokes, restoredDesign.markerStrokes)
        assertEquals(originalDesign.vertexOffsets, restoredDesign.vertexOffsets)
        assertEquals(originalDesign.isFavorite, restoredDesign.isFavorite)
        assertEquals(originalDesign.cloudSyncId, restoredDesign.cloudSyncId)
        assertEquals(originalDesign.colorMode, restoredDesign.colorMode)
        assertEquals(originalDesign.brushColorHex, restoredDesign.brushColorHex)

        val restoredSettings = decoded.settings
        assertNotNull(restoredSettings)
        assertEquals(customSettings.homeStartTab, restoredSettings!!.homeStartTab)
        assertEquals(customSettings.themeMode, restoredSettings.themeMode)
        assertEquals(customSettings.themePalette, restoredSettings.themePalette)
        assertEquals(customSettings.enable3dFeatures, restoredSettings.enable3dFeatures)
        assertEquals(customSettings.watermarkEnabled, restoredSettings.watermarkEnabled)
        assertEquals(customSettings.shareWatermarkName, restoredSettings.shareWatermarkName)
        assertEquals(customSettings.dotShape, restoredSettings.dotShape)
        assertEquals(customSettings.splatterCount, restoredSettings.splatterCount)
        assertTrue(restoredSettings.isDarkMode)
    }

    @Test
    fun canonicalDriveFileSelectionKeepsStrictlyOnePrimaryFileAndFlagsDuplicates() {
        val files = listOf(
            DriveBackupFileMeta(
                id = "file_old_untagged",
                name = "Kolam Studio Backup.json",
                modifiedTimeIso = "2026-10-01T10:00:00Z",
                sizeBytes = 2048L,
                isPrimaryTagged = false
            ),
            DriveBackupFileMeta(
                id = "file_primary_older",
                name = "Kolam Studio Backup.json",
                modifiedTimeIso = "2026-11-01T09:00:00Z",
                sizeBytes = 4096L,
                isPrimaryTagged = true
            ),
            DriveBackupFileMeta(
                id = "file_primary_newest",
                name = "Kolam Studio Backup.json",
                modifiedTimeIso = "2026-11-20T18:30:00Z",
                sizeBytes = 5120L,
                isPrimaryTagged = true
            )
        )

        val selection = CloudSyncMerger.selectCanonicalDriveFile(files)
        assertEquals("file_primary_newest", selection.primary?.id)
        assertEquals(listOf("file_primary_older", "file_old_untagged"), selection.duplicateIdsToDelete)
    }

    @Test
    fun syncMergerDeduplicatesByFingerprintAndRespectsTimestamps() {
        val localLegacy = sampleDesign(
            id = 10L,
            name = "Festival Lotus",
            favorite = false,
            updatedAt = 1000L,
            cloudSyncId = ""
        )
        val cloudNewer = sampleDesign(
            id = 0L,
            name = "Festival Lotus",
            favorite = true,
            updatedAt = 2000L,
            cloudSyncId = "design_remote_1"
        )
        val cloudBrandNew = sampleDesign(
            id = 0L,
            name = "Pongal Star",
            favorite = false,
            updatedAt = 3000L,
            cloudSyncId = "design_remote_2"
        )

        val plan = CloudSyncMerger.planMerge(
            localDesigns = listOf(localLegacy),
            cloudDesigns = listOf(cloudNewer, cloudBrandNew),
            preferCloudOnConflict = false
        )

        assertEquals(1, plan.addedCount)
        assertEquals(1, plan.updatedCount)
        assertEquals(1, plan.favoriteChangesCount)
        assertEquals(2, plan.designsToUpsertLocally.size)

        val mergedExisting = plan.designsToUpsertLocally.first { it.cloudSyncId == "design_remote_1" }
        assertEquals(10L, mergedExisting.id)
        assertTrue(mergedExisting.isFavorite)

        val addedNew = plan.designsToUpsertLocally.first { it.cloudSyncId == "design_remote_2" }
        assertEquals(0L, addedNew.id)
    }
}
