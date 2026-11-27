package com.example

import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppSettings
import com.example.data.ArPhotoStore
import com.example.data.Explore3dAreaStore
import com.example.data.ExploreUploadStore
import com.example.data.HomeStartTab
import com.example.data.cloud.BackedUp3dArea
import com.example.data.cloud.BackedUpArPhoto
import com.example.data.cloud.BackedUpExploreUpload
import com.example.data.cloud.CloudSyncMerger
import com.example.data.cloud.DriveBackupCodec
import com.example.data.cloud.DriveBackupDocument
import com.example.data.cloud.DriveBackupFileMeta
import com.example.engine.DotCoord
import com.example.engine.DotPreset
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
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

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

    @Test
    fun fullBackupRoundTripPreservesTakenPhotos3dModelsArPhotosPresetsAndBlocksPathTraversal() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val fakeJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4)
        val fakePngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val fakeMeshBytes = byteArrayOf(10, 20, 30, 40, 50)

        val photoB64 = Base64.encodeToString(fakeJpegBytes, Base64.NO_WRAP)
        val pngB64 = Base64.encodeToString(fakePngBytes, Base64.NO_WRAP)
        val meshB64 = Base64.encodeToString(fakeMeshBytes, Base64.NO_WRAP)

        val doc = DriveBackupDocument(
            schemaVersion = DriveBackupDocument.CURRENT_SCHEMA_VERSION,
            updatedAtMs = 1_735_000_000_000L,
            deviceName = "Pixel Test",
            designs = listOf(sampleDesign()),
            dotPresets = listOf(
                DotPreset(
                    id = 0L,
                    name = "Temple 7-5-7",
                    family = GridFamily.ROW_SEQUENCE,
                    formula = "7-5-7",
                    dots = listOf(DotCoord(0, 0), DotCoord(2, 0)),
                    createdAt = 1_734_000_000_000L
                )
            ),
            exploreUploads = listOf(
                BackedUpExploreUpload(
                    id = "../../evil_cam_photo",
                    title = "Morning Doorstep Photo",
                    subtitle = "Camera · Kolam Photo",
                    category = "KOLAM",
                    complexityLabel = "Photo",
                    accentArgb = 0xFF4C4ECDL,
                    sourceType = "CAMERA",
                    createdAtMs = 1_734_500_000_000L,
                    imageBase64 = photoB64,
                    imageExtension = "jpg"
                )
            ),
            saved3dAreas = listOf(
                BackedUp3dArea(
                    id = "../scan3d_gate",
                    title = "Entrance Gadapa 3D",
                    viewMode = "SLAB_3D",
                    category = "GADAPA",
                    accentArgb = 0xFF7D2E46L,
                    createdAt = 1_734_600_000_000L,
                    updatedAt = 1_734_600_000_000L,
                    primaryImageBase64 = pngB64,
                    primaryImageExt = "png",
                    rawImageBase64 = photoB64,
                    rawImageExt = "jpg",
                    meshBase64 = meshB64
                )
            ),
            arPhotos = listOf(
                BackedUpArPhoto(
                    fileName = "../../../escape_ar.png",
                    imageBase64 = pngB64,
                    lastModifiedMs = 1_734_700_000_000L
                )
            )
        )

        val encoded = DriveBackupCodec.encode(doc)
        val decoded = DriveBackupCodec.decode(encoded)

        assertEquals(1, decoded.dotPresets.size)
        assertEquals("Temple 7-5-7", decoded.dotPresets.first().name)
        assertEquals(1, decoded.exploreUploads.size)
        assertEquals(1, decoded.saved3dAreas.size)
        assertEquals(1, decoded.arPhotos.size)
        assertEquals(3, decoded.totalBackedUpPhotosAndFiles)

        // Restore all files locally and verify strict directory confinement + exact bytes
        val restoredUploads = ExploreUploadStore.restoreFromBackup(context, decoded.exploreUploads, preferCloudOnConflict = true)
        assertEquals(1, restoredUploads)
        val loadedUploads = ExploreUploadStore.loadUploads(context)
        val restoredPhoto = loadedUploads.first { it.title == "Morning Doorstep Photo" }
        val photoFile = File(restoredPhoto.localImagePath!!)
        assertTrue(photoFile.canonicalPath.startsWith(File(context.filesDir, "explore_uploads").canonicalPath + File.separator))
        assertArrayEquals(fakeJpegBytes, photoFile.readBytes())

        val restored3d = Explore3dAreaStore.restoreFromBackup(context, decoded.saved3dAreas, emptySet(), preferCloudOnConflict = true)
        assertEquals(1, restored3d.size)
        val areaEntity = restored3d.first()
        val areaRoot = File(context.filesDir, Explore3dAreaStore.AREAS_DIR_NAME).canonicalPath + File.separator
        assertTrue(File(areaEntity.bitmapPath).canonicalPath.startsWith(areaRoot))
        assertTrue(File(areaEntity.meshPath).canonicalPath.startsWith(areaRoot))
        assertArrayEquals(fakePngBytes, File(areaEntity.bitmapPath).readBytes())
        assertArrayEquals(fakeMeshBytes, File(areaEntity.meshPath).readBytes())

        val restoredAr = ArPhotoStore.restoreFromBackup(context, decoded.arPhotos)
        assertEquals(1, restoredAr)
        val arFiles = ArPhotoStore.listSavedFiles(context)
        assertTrue(arFiles.any { it.name == "escape_ar.png" && it.readBytes().contentEquals(fakePngBytes) })
    }
}
