package com.example

import com.example.data.Explore3dAreaStore
import com.example.data.NormalizedCropRect
import com.example.engine.ExploreCategory
import com.example.engine.ExploreUploadSource
import com.example.engine.Gadapa3dViewMode
import com.example.engine.PrastaramEngine
import com.example.ui.ArDesignInstance
import com.example.ui.DotEditTool
import com.example.ui.DrawUiState
import com.example.ui.LearnPlaybackState
import com.example.ui.components.DotGridCanvasState
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Explore3dAreaStoreTest {

    @Test
    fun saveLoadAndDelete3dArea_persistsPngAndMetadataInSaved3dAreasDir() {
        val tempFilesDir = Files.createTempDirectory("kolam_3d_area_test").toFile()
        try {
            val areasRoot = File(tempFilesDir, Explore3dAreaStore.AREAS_DIR_NAME).apply { mkdirs() }
            val areaId = "area_test_gadapa_1"
            val pngFile = File(areasRoot, "$areaId.png").apply {
                writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3, 4))
            }

            val saved = Explore3dAreaStore.saveAreaRecordToRoot(
                areasRootDir = areasRoot,
                areaId = areaId,
                title = "Main Entrance Gadapa",
                viewMode = Gadapa3dViewMode.SLAB_3D,
                category = ExploreCategory.GADAPA,
                imageFile = pngFile,
                createdAt = 1_700_000_000_000L
            ).getOrThrow()

            assertTrue("Saved entry must be marked as 3D Gadapa area", saved.is3dGadapaArea)
            assertEquals(ExploreUploadSource.GADAPA_3D_AREA, saved.sourceType)
            assertEquals("3D Gadapa", saved.complexityLabel)
            assertEquals(Gadapa3dViewMode.SLAB_3D, saved.area3dViewMode)
            assertEquals(pngFile.absolutePath, saved.localImagePath)

            val loaded = Explore3dAreaStore.loadAllAreasFromRoot(areasRoot)
            assertEquals(1, loaded.size)
            assertEquals(areaId, loaded.first().id)
            assertEquals("Main Entrance Gadapa", loaded.first().title)
            assertEquals(Gadapa3dViewMode.SLAB_3D, loaded.first().area3dViewMode)

            val deleted = Explore3dAreaStore.deleteAreaFromRoot(areasRoot, areaId)
            assertTrue("deleteAreaFromRoot must delete saved PNG and metadata", deleted)
            assertFalse("PNG file must be deleted", pngFile.exists())
            assertTrue("No areas should remain after deletion", Explore3dAreaStore.loadAllAreasFromRoot(areasRoot).isEmpty())
        } finally {
            tempFilesDir.deleteRecursively()
        }
    }

    @Test
    fun legacyViewModesAndEditorDefaults_behaveAsExpected() {
        assertEquals(Gadapa3dViewMode.SLAB_3D, Gadapa3dViewMode.fromStorageKey("3D Threshold Slab"))
        assertEquals(Gadapa3dViewMode.FLAT_2D, Gadapa3dViewMode.fromStorageKey("Flat 2D Crop"))

        val defaultDraw = DrawUiState()
        assertEquals(DotEditTool.ADD, defaultDraw.dotEditTool)
        assertFalse(LearnPlaybackState().hideUi)

        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val gridState = DotGridCanvasState(initialRows = 3, initialCols = 3, initialDots = dots)
        assertEquals(DotEditTool.ADD, gridState.tool)

        val arInst = ArDesignInstance(
            id = "inst_1",
            design = com.example.engine.PresetKolamLibrary.createFastInitialDesign(),
            overlayImagePath = "/tmp/sample.png",
            is3dSlabMode = true
        )
        assertTrue(arInst.is3dSlabMode)
    }

    @Test
    fun saved3dAreaEntity_mapsBitmapPathAndDesignPropertiesCorrectly() {
        val meta = com.example.data.Saved3dAreaMetadata(
            id = "area_room_1",
            title = "Pooja Room Gadapa",
            viewMode = Gadapa3dViewMode.SLAB_3D,
            category = ExploreCategory.GADAPA,
            imagePath = "/data/user/0/app/files/saved_3d_areas/area_room_1.png",
            createdAt = 1_700_123_456_000L,
            accentArgb = 0xFF7D2E46L,
            aspectRatio = 2.4f,
            defaultRotationX = 32f,
            defaultRotationY = -26f,
            geometryType = com.example.engine.Gadapa3dGeometryType.RELIEF_PLAQUE,
            reliefDepth = 0.85f
        )
        val entity = com.example.data.Saved3dAreaEntity.fromMetadata(meta)
        assertEquals("area_room_1", entity.id)
        assertEquals("Pooja Room Gadapa", entity.title)
        assertEquals("/data/user/0/app/files/saved_3d_areas/area_room_1.png", entity.bitmapPath)
        assertEquals("3D Threshold Slab", entity.viewMode)
        assertEquals("GADAPA", entity.category)
        assertEquals(2.4f, entity.aspectRatio, 0.001f)
        assertEquals("RELIEF_PLAQUE", entity.geometryType)
        assertEquals(0.85f, entity.reliefDepth, 0.001f)
        assertTrue(entity.isSlab3dDefault)

        val entry = entity.toExploreEntry()
        assertTrue(entry.is3dGadapaArea)
        assertEquals(entity.bitmapPath, entry.localImagePath)
        assertEquals(Gadapa3dViewMode.SLAB_3D, entry.area3dViewMode)
        assertEquals(com.example.engine.Gadapa3dGeometryType.RELIEF_PLAQUE, entry.area3dGeometryType)
        assertEquals(0.85f, entry.area3dReliefDepth, 0.001f)
        assertEquals(ExploreCategory.GADAPA, entry.category)
    }

    @Test
    fun saved3dAreaEntity_supportsUnmarked3dScanRoundTrip() {
        val tempFilesDir = Files.createTempDirectory("kolam_3d_scan_test").toFile()
        try {
            val areasRoot = File(tempFilesDir, Explore3dAreaStore.AREAS_DIR_NAME).apply { mkdirs() }
            val areaId = "area_scan_1"
            val pngFile = File(areasRoot, "$areaId.png").apply {
                writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 5, 6, 7, 8))
            }

            val saved = Explore3dAreaStore.saveAreaRecordToRoot(
                areasRootDir = areasRoot,
                areaId = areaId,
                title = "Courtyard Scan",
                viewMode = Gadapa3dViewMode.SLAB_3D,
                category = ExploreCategory.IMPORTED,
                imageFile = pngFile,
                createdAt = 1_700_500_000_000L,
                geometryType = com.example.engine.Gadapa3dGeometryType.SCAN_3D,
                reliefDepth = 0.72f
            ).getOrThrow()

            assertEquals(com.example.engine.Gadapa3dGeometryType.SCAN_3D, saved.area3dGeometryType)
            assertEquals("3D Scan", com.example.engine.Gadapa3dGeometryType.SCAN_3D.label)

            val loaded = Explore3dAreaStore.loadAllAreasFromRoot(areasRoot)
            assertEquals(1, loaded.size)
            assertEquals(com.example.engine.Gadapa3dGeometryType.SCAN_3D, loaded.first().area3dGeometryType)
            assertEquals(0.72f, loaded.first().area3dReliefDepth, 0.001f)

            val meta = com.example.data.Saved3dAreaMetadata(
                id = areaId,
                title = "Courtyard Scan",
                viewMode = Gadapa3dViewMode.SLAB_3D,
                category = ExploreCategory.IMPORTED,
                imagePath = pngFile.absolutePath,
                createdAt = 1_700_500_000_000L,
                accentArgb = 0xFF7D2E46L,
                aspectRatio = 1.5f,
                geometryType = com.example.engine.Gadapa3dGeometryType.SCAN_3D,
                reliefDepth = 0.72f
            )
            val entity = com.example.data.Saved3dAreaEntity.fromMetadata(meta)
            assertEquals("SCAN_3D", entity.geometryType)
            val entry = entity.toExploreEntry()
            assertEquals(com.example.engine.Gadapa3dGeometryType.SCAN_3D, entry.area3dGeometryType)
            assertEquals(
                com.example.engine.Gadapa3dGeometryType.SCAN_3D,
                com.example.engine.Gadapa3dGeometryType.fromStorageKey("3D Scan")
            )
        } finally {
            tempFilesDir.deleteRecursively()
        }
    }
}
