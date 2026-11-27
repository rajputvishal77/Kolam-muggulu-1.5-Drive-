package com.example

import com.example.engine.ExploreUploadSource
import com.example.engine.PresetKolamLibrary
import com.example.ui.ArDesignInstance
import com.example.ui.ArUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArMultiSelectAndExploreTest {

    @Test
    fun exploreUploadSource_googlePhotosRoundTripAndPhotoFlag() {
        assertEquals(
            ExploreUploadSource.GOOGLE_PHOTOS,
            ExploreUploadSource.fromStorageKey("GOOGLE_PHOTOS")
        )
        assertEquals(
            ExploreUploadSource.GOOGLE_PHOTOS,
            ExploreUploadSource.fromStorageKey("google_photos")
        )
        assertEquals(
            ExploreUploadSource.CAMERA,
            ExploreUploadSource.fromStorageKey("CAMERA")
        )
        assertTrue(ExploreUploadSource.CAMERA.isPhotoSource)
        assertTrue(ExploreUploadSource.GOOGLE_PHOTOS.isPhotoSource)
        assertTrue(ExploreUploadSource.PHOTO_ALBUM.isPhotoSource)
        assertFalse(ExploreUploadSource.PHONE_FILE.isPhotoSource)
        assertFalse(ExploreUploadSource.CURATED.isPhotoSource)
    }

    @Test
    fun arUiState_supportsSelectingTwoOrMoreElementsSimultaneously() {
        val base = PresetKolamLibrary.createFastInitialDesign()
        val first = ArDesignInstance(id = "inst_1", design = base, offsetX = -0.15f, offsetZ = 0f)
        val second = ArDesignInstance(id = "inst_2", design = base, offsetX = 0.15f, offsetZ = 0f)
        val third = ArDesignInstance(id = "inst_3", design = base, offsetX = 0f, offsetZ = 0.2f)

        val state = ArUiState(
            instances = listOf(first, second, third),
            selectedInstanceId = "inst_2",
            selectedInstanceIds = setOf("inst_1", "inst_2"),
            multiSelectMode = true
        )

        assertEquals(2, state.selectedCount)
        assertEquals(setOf("inst_1", "inst_2"), state.effectiveSelectedIds)
        assertEquals(listOf(first, second), state.selectedInstances)
        assertTrue(state.isInstanceSelected("inst_1"))
        assertTrue(state.isInstanceSelected("inst_2"))
        assertFalse(state.isInstanceSelected("inst_3"))
        assertEquals(second, state.selectedInstance)
    }

    @Test
    fun arUiState_filtersStaleIdsAndFallsBackToLeadId() {
        val base = PresetKolamLibrary.createFastInitialDesign()
        val first = ArDesignInstance(id = "inst_1", design = base)
        val second = ArDesignInstance(id = "inst_2", design = base)

        val staleState = ArUiState(
            instances = listOf(first, second),
            selectedInstanceId = "inst_1",
            selectedInstanceIds = setOf("removed_id")
        )

        assertEquals(setOf("inst_1"), staleState.effectiveSelectedIds)
        assertEquals(1, staleState.selectedCount)
        assertEquals(first, staleState.selectedInstance)
    }
}
