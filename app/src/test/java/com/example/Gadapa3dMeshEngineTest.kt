package com.example

import com.example.engine.Gadapa3dCamera
import com.example.engine.Gadapa3dGeometryType
import com.example.engine.Gadapa3dMeshEngine
import com.example.engine.MeshFaceMaterial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Gadapa3dMeshEngineTest {

    @Test
    fun thresholdSlabMesh_containsRaisedBeamJambPostsAndFrontFloorApron() {
        val mesh = Gadapa3dMeshEngine.buildMesh(
            geometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
            imageAspect = 2.4f,
            reliefDepth = 0.75f
        )

        val texturedFaces = mesh.filter { it.material == MeshFaceMaterial.TEXTURED_PHOTO }
        val woodJambFaces = mesh.filter { it.material == MeshFaceMaterial.WOOD_JAMB }
        val stoneWallFaces = mesh.filter { it.material == MeshFaceMaterial.STONE_SIDE_WALL }

        assertEquals(
            "Threshold slab must have 3 UV-mapped textured faces (beam top, beam front, floor apron top)",
            3,
            texturedFaces.size
        )
        assertTrue("Threshold slab must include vertical doorframe jamb posts", woodJambFaces.size >= 6)
        assertTrue("Threshold slab must include extruded floor apron side walls", stoneWallFaces.size >= 4)

        val maxJambY = woodJambFaces.maxOf { maxOf(it.v0.y, it.v1.y, it.v2.y, it.v3.y) }
        val maxBeamTopY = texturedFaces
            .filter { it.normal.y > 0.9f }
            .maxOf { it.v0.y }
        val minApronTopY = texturedFaces
            .filter { it.normal.y > 0.9f }
            .minOf { it.v0.y }

        assertTrue("Doorframe jamb posts must rise taller than the threshold beam", maxJambY > maxBeamTopY + 0.3f)
        assertTrue("Threshold beam must be raised higher than the lower front floor apron", maxBeamTopY > minApronTopY + 0.08f)
        assertTrue("Lower front floor apron must have positive 3D extrusion thickness", minApronTopY > 0.02f)
    }

    @Test
    fun reliefPlaqueMesh_scalesExtrusionHeightMonotonicallyAndIncludesChamferBevels() {
        val flatMesh = Gadapa3dMeshEngine.buildMesh(
            geometryType = Gadapa3dGeometryType.RELIEF_PLAQUE,
            imageAspect = 1.25f,
            reliefDepth = 0f
        )
        val deepMesh = Gadapa3dMeshEngine.buildMesh(
            geometryType = Gadapa3dGeometryType.RELIEF_PLAQUE,
            imageAspect = 1.25f,
            reliefDepth = 1f
        )

        val bevels = deepMesh.filter { it.material == MeshFaceMaterial.BEVEL_RIM }
        val sideWalls = deepMesh.filter { it.material == MeshFaceMaterial.STONE_SIDE_WALL }
        val topFlat = flatMesh.first { it.material == MeshFaceMaterial.TEXTURED_PHOTO }
        val topDeep = deepMesh.first { it.material == MeshFaceMaterial.TEXTURED_PHOTO }

        assertEquals("Relief plaque must have 4 chamfered bevel rim faces", 4, bevels.size)
        assertEquals("Relief plaque must have 4 vertical extruded side wall faces", 4, sideWalls.size)
        assertTrue(
            "100% relief depth must extrude substantially thicker than 0% flat depth",
            topDeep.v0.y > topFlat.v0.y + 0.25f
        )
        assertTrue("Top textured face normal must point upward (+Y)", topDeep.normal.y > 0.99f)
    }

    @Test
    fun projectAndShadeMesh_cullsBackfacesSortsPainterOrderAndShadesNormals() {
        val mesh = Gadapa3dMeshEngine.buildMesh(
            geometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
            imageAspect = 2.0f,
            reliefDepth = 0.8f
        )

        val orbitAngles = listOf(-175f, -90f, -26f, 0f, 45f, 135f, 180f)
        for (yaw in orbitAngles) {
            val camera = Gadapa3dCamera(yawDeg = yaw, pitchDeg = 32f, zoom = 1f)
            val projected = Gadapa3dMeshEngine.projectAndShadeMesh(
                mesh = mesh,
                camera = camera,
                viewportWidth = 1080f,
                viewportHeight = 900f
            )

            assertTrue("Visible faces must be projected at yaw=$yaw", projected.size in 4 until mesh.size)

            // Verify painter's algorithm descending depth ordering
            for (i in 0 until projected.lastIndex) {
                assertTrue(
                    "Painter's order violated at yaw=$yaw index=$i",
                    projected[i].depthFromCamera >= projected[i + 1].depthFromCamera - 1e-4f
                )
            }
        }

        // Verify directional lighting contrast: top faces receive stronger light than dark side walls
        val frontCam = Gadapa3dCamera(yawDeg = -28f, pitchDeg = 34f, zoom = 1f)
        val plaque = Gadapa3dMeshEngine.buildMesh(
            geometryType = Gadapa3dGeometryType.RELIEF_PLAQUE,
            imageAspect = 1.4f,
            reliefDepth = 0.9f
        )
        val projectedPlaque = Gadapa3dMeshEngine.projectAndShadeMesh(plaque, frontCam, 1000f, 800f)
        val topLight = projectedPlaque.first { it.material == MeshFaceMaterial.TEXTURED_PHOTO }.lightFactor
        val sideLights = projectedPlaque.filter { it.material == MeshFaceMaterial.STONE_SIDE_WALL }.map { it.lightFactor }

        assertTrue("At least one side wall must be visible from isometric orbit", sideLights.isNotEmpty())
        assertTrue(
            "Top face ($topLight) must be brighter than shaded vertical side walls ($sideLights)",
            sideLights.all { topLight > it }
        )
    }

    @Test
    fun scan3dMesh_buildsHeightfieldWithoutWireframeMarksAndVariesElevationFromPixels() {
        val cols = Gadapa3dMeshEngine.DEFAULT_SCAN_COLS
        val rows = Gadapa3dMeshEngine.DEFAULT_SCAN_ROWS
        val pixels = IntArray(cols * rows) { idx ->
            val x = idx % cols
            val y = idx / cols
            val inCenter = x in 4..9 && y in 4..9
            if (inCenter) 0xFFFFFFFF.toInt() else 0xFF141414.toInt()
        }

        val heightGrid = Gadapa3dMeshEngine.computeHeightGridFromRgb(pixels, cols, rows)
        assertEquals(cols * rows, heightGrid.size)

        val mesh = Gadapa3dMeshEngine.buildMesh(
            geometryType = Gadapa3dGeometryType.SCAN_3D,
            imageAspect = 1.5f,
            reliefDepth = 0.85f,
            heightGrid = heightGrid,
            gridCols = cols,
            gridRows = rows
        )

        val texturedTiles = mesh.filter { it.material == MeshFaceMaterial.TEXTURED_PHOTO }
        val sideWalls = mesh.filter { it.material == MeshFaceMaterial.STONE_SIDE_WALL }

        assertEquals(cols * rows, texturedTiles.size)
        assertEquals(2 * (cols + rows), sideWalls.size)
        assertTrue(
            "All 3D Scan faces must have drawEdgeHighlight = false (no wireframe marks)",
            mesh.none { it.drawEdgeHighlight }
        )

        val centerTileY = texturedTiles.maxOf { it.centroid.y }
        val borderTileY = texturedTiles.minOf { it.centroid.y }
        assertTrue(
            "Bright central motif ($centerTileY) must extrude higher than dark border ($borderTileY)",
            centerTileY > borderTileY + 0.08f
        )

        val camera = Gadapa3dCamera(yawDeg = -28f, pitchDeg = 34f, zoom = 1f)
        val projected = Gadapa3dMeshEngine.projectAndShadeMesh(
            mesh = mesh,
            camera = camera,
            viewportWidth = 1080f,
            viewportHeight = 900f
        )
        assertTrue("Projected 3D Scan must contain visible textured tiles", projected.size >= cols * rows)
        assertTrue("Projected 3D Scan faces must have drawEdgeHighlight = false", projected.none { it.drawEdgeHighlight })
        for (i in 0 until projected.lastIndex) {
            assertTrue(
                "3D Scan painter's order violated at index=$i",
                projected[i].depthFromCamera >= projected[i + 1].depthFromCamera - 1e-4f
            )
        }
    }
}
