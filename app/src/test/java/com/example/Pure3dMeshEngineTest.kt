package com.example

import com.example.data.Explore3dAreaStore
import com.example.data.Saved3dAreaEntity
import com.example.data.Saved3dAreaMetadata
import com.example.engine.ExploreCategory
import com.example.engine.ExploreUploadSource
import com.example.engine.Gadapa3dGeometryType
import com.example.engine.Gadapa3dViewMode
import com.example.engine.Pure3dIsolationMode
import com.example.engine.Pure3dMeshCodec
import com.example.engine.Pure3dMeshEngine
import com.example.engine.Pure3dMeshTopology
import com.example.engine.Pure3dScanAccumulator
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Pure3dMeshEngineTest {

    @Test
    fun computeForegroundAlphaAndHeight_isolatesCenterObjectFromUniformBackground() {
        val w = 64
        val h = 64
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            val dx = (x - 32) / 14f
            val dy = (y - 32) / 14f
            if (dx * dx + dy * dy <= 1f) {
                0xFFD94A38.toInt() // Warm coral foreground object
            } else {
                0xFFECEAE4.toInt() // Clean uniform background
            }
        }

        val (alpha, heights) = Pure3dMeshEngine.computeForegroundAlphaAndHeight(
            pixels = pixels,
            width = w,
            height = h,
            focusX = 0.5f,
            focusY = 0.5f
        )

        val cornerAlpha = alpha[0]
        val centerAlpha = alpha[32 * w + 32]
        assertTrue("Background corner alpha ($cornerAlpha) should drop to near 0", cornerAlpha < 0.20f)
        assertTrue("Foreground center alpha ($centerAlpha) should stay opaque", centerAlpha > 0.85f)

        val mesh = Pure3dMeshEngine.buildMeshFromFields(
            cols = 32,
            rows = 32,
            aspectRatio = 1f,
            fgAlpha = alpha,
            surfaceHeight = heights,
            fieldW = w,
            fieldH = h
        )

        assertTrue(
            "Floating isolated mesh indices (${mesh.isolatedIndices.size}) should prune transparent background below full indices (${mesh.fullIndices.size})",
            mesh.isolatedIndices.size < mesh.fullIndices.size
        )
        val vertices = mesh.buildInterleavedVertices(depthScale = 0.8f)
        assertEquals(mesh.vertexCount * 8, vertices.size)
        // Verify smooth normals are normalized (~1.0 length)
        val nx = vertices[3]
        val ny = vertices[4]
        val nz = vertices[5]
        val nLen = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz)
        assertEquals(1.0f, nLen, 0.02f)
    }

    @Test
    fun scanAccumulator_fusesMetricDepthAndElevatesNearerSubject() {
        val acc = Pure3dScanAccumulator(gridCols = 16, gridRows = 16)
        val depth = FloatArray(16 * 16) { idx ->
            val x = idx % 16
            val y = idx / 16
            if (x in 5..10 && y in 5..10) 0.55f else 1.45f // Center object closer than background
        }
        val weights = FloatArray(16 * 16) { 1f }

        acc.addDepthGridFrame(depth, weights)
        acc.addDepthGridFrame(depth, weights)

        assertTrue(acc.hasMetricDepthFrames)
        assertEquals(2, acc.frameCount)
        assertTrue(acc.coverageFraction() > 0.9f)

        val result = acc.buildNormalizedDepthGrid(focusX = 0.5f, focusY = 0.5f)
        assertNotNull(result)
        val (normGrid, usedMetric) = result!!
        assertTrue(usedMetric)
        val centerElev = normGrid[8 * 16 + 8]
        val cornerElev = normGrid[0]
        assertTrue("Closer subject ($centerElev) must have higher 3D elevation than background ($cornerElev)", centerElev > cornerElev + 0.35f)
    }

    @Test
    fun pure3dMeshCodecAndMetadataRoundTrip_preservesMeshAndExploreFlags() {
        val tempDir = Files.createTempDirectory("pure_3d_codec_test").toFile()
        try {
            val w = 32
            val h = 32
            val pixels = IntArray(w * h) { idx ->
                val x = idx % w
                val y = idx / w
                if (x in 8..24 && y in 8..24) 0xFF2B6CB0.toInt() else 0xFFF7F7F7.toInt()
            }
            val (alpha, heights) = Pure3dMeshEngine.computeForegroundAlphaAndHeight(pixels, w, h)
            val mesh = Pure3dMeshEngine.buildMeshFromFields(
                cols = 24,
                rows = 24,
                aspectRatio = 1.25f,
                fgAlpha = alpha,
                surfaceHeight = heights,
                fieldW = w,
                fieldH = h,
                depthScaleDefault = 0.9f,
                isolationModeDefault = Pure3dIsolationMode.FLOATING_OBJECT
            )

            val meshFile = File(tempDir, "model_mesh.bin")
            Pure3dMeshCodec.writeToFile(mesh, meshFile).getOrThrow()
            assertTrue(meshFile.exists() && meshFile.length() > 32L)

            val decoded = Pure3dMeshCodec.readFromFile(meshFile)
            assertNotNull(decoded)
            assertEquals(mesh, decoded)

            val meta = Saved3dAreaMetadata(
                id = "scan3d_test_1",
                title = "Brass Lamp Scan",
                viewMode = Gadapa3dViewMode.SLAB_3D,
                category = ExploreCategory.IMPORTED,
                imagePath = File(tempDir, "tex.png").absolutePath,
                createdAt = 1_700_600_000_000L,
                accentArgb = 0xFF7D2E46L,
                aspectRatio = 1.25f,
                geometryType = Gadapa3dGeometryType.SCAN_3D,
                reliefDepth = 0.9f,
                meshPath = meshFile.absolutePath,
                rawImagePath = File(tempDir, "raw.png").absolutePath,
                isolationMode = Pure3dIsolationMode.FLOATING_OBJECT.storageKey
            )
            val entity = Saved3dAreaEntity.fromMetadata(meta)
            assertEquals(meshFile.absolutePath, entity.meshPath)

            val entry = Explore3dAreaStore.toExploreEntry(meta)
            assertTrue("Entry must be identified as pure 3D model", entry.isPure3dModel)
            assertFalse("Pure 3D model must NOT be routed as legacy 3D Gadapa slab", entry.is3dGadapaArea)
            assertEquals(ExploreUploadSource.PURE_3D_MODEL, entry.sourceType)
            assertEquals(meshFile.absolutePath, entry.pure3dMeshPath)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun multiPointScanStitchAndDepthFusion_preservesAllFourPointsABCD() {
        val frameW = 40
        val frameH = 24
        val redFrame = IntArray(frameW * frameH) { 0xFFE63946.toInt() }    // Point A
        val greenFrame = IntArray(frameW * frameH) { 0xFF2A9D8F.toInt() }  // Point B
        val blueFrame = IntArray(frameW * frameH) { 0xFF1D4ED8.toInt() }   // Point C
        val yellowFrame = IntArray(frameW * frameH) { 0xFFF4D35E.toInt() } // Point D

        val (stitchedPixels, totalW, totalH) = Pure3dMeshEngine.stitchMultiViewPixelFrames(
            frames = listOf(
                Triple(redFrame, frameW, frameH),
                Triple(greenFrame, frameW, frameH),
                Triple(blueFrame, frameW, frameH),
                Triple(yellowFrame, frameW, frameH)
            ),
            overlapFraction = 0.24f
        )

        assertEquals(frameH, totalH)
        assertTrue(
            "Stitched 4-point width ($totalW) must span wider than 2 single frames (${frameW * 2})",
            totalW > frameW * 2
        )

        val midY = totalH / 2
        fun rgbAt(xFraction: Float): Triple<Int, Int, Int> {
            val x = (totalW * xFraction).toInt().coerceIn(0, totalW - 1)
            val c = stitchedPixels[midY * totalW + x]
            return Triple((c ushr 16) and 0xFF, (c ushr 8) and 0xFF, c and 0xFF)
        }

        // Verify ALL four points (A, B, C, D) contribute distinct dominant channels (not just D)
        val (rA, gA, bA) = rgbAt(0.08f)
        assertTrue("Point A region should remain red-dominant ($rA,$gA,$bA)", rA > 180 && gA < 90 && bA < 100)

        val (rB, gB, bB) = rgbAt(0.36f)
        assertTrue("Point B region should remain green/teal-dominant ($rB,$gB,$bB)", gB > 130 && rB < 80)

        val (rC, gC, bC) = rgbAt(0.64f)
        assertTrue("Point C region should remain blue-dominant ($rC,$gC,$bC)", bC > 180 && rC < 80)

        val (rD, gD, bD) = rgbAt(0.92f)
        assertTrue("Point D region should remain yellow-dominant ($rD,$gD,$bD)", rD > 200 && gD > 180 && bD < 120)

        // Verify depth fusion spans all 4 viewpoints with distinct elevation levels
        val dCols = 12
        val dRows = 8
        val depthA = FloatArray(dCols * dRows) { 0.20f }
        val depthB = FloatArray(dCols * dRows) { 0.45f }
        val depthC = FloatArray(dCols * dRows) { 0.70f }
        val depthD = FloatArray(dCols * dRows) { 0.92f }

        val (fusedDepth, fusedCols) = Pure3dMeshEngine.fuseMultiViewDepthFields(
            depthGrids = listOf(depthA, depthB, depthC, depthD),
            cols = dCols,
            rows = dRows,
            overlapFraction = 0.24f
        )

        assertTrue("Fused depth cols ($fusedCols) must exceed 2 single grids", fusedCols > dCols * 2)
        val dMidRow = dRows / 2
        val sampleA = fusedDepth[dMidRow * fusedCols + (fusedCols * 0.08f).toInt()]
        val sampleB = fusedDepth[dMidRow * fusedCols + (fusedCols * 0.36f).toInt()]
        val sampleC = fusedDepth[dMidRow * fusedCols + (fusedCols * 0.64f).toInt()]
        val sampleD = fusedDepth[dMidRow * fusedCols + (fusedCols * 0.92f).toInt()]
        assertEquals(0.20f, sampleA, 0.06f)
        assertEquals(0.45f, sampleB, 0.06f)
        assertEquals(0.70f, sampleC, 0.06f)
        assertEquals(0.92f, sampleD, 0.06f)
    }

    @Test
    fun build360ObjectAtlasAndMesh_sculptsClosedVolumetric360BottleWithZeroRoomBackground() {
        val w = 96
        val h = 128

        fun makeBottleFrame(bodyArgb: Int): IntArray {
            return IntArray(w * h) { idx ->
                val x = idx % w
                val y = idx / w
                val bg = if (x < w / 2) 0xFFD8D4CC.toInt() else 0xFF7B5A44.toInt() // Two-tone wall + wood wardrobe
                val ny = y.toFloat() / h.toFloat()
                val halfSpan = when {
                    ny in 0.12f..0.28f -> w * 0.09f // Narrow cap & neck
                    ny in 0.28f..0.88f -> w * 0.22f // Wider bottle body
                    else -> 0f
                }
                if (halfSpan > 0f && kotlin.math.abs(x - w * 0.5f) <= halfSpan) {
                    bodyArgb
                } else {
                    bg
                }
            }
        }

        val colors = listOf(
            0xFF6B21A8.toInt(), // View A: deep purple
            0xFF9333EA.toInt(), // View B: bright purple
            0xFF581C87.toInt(), // View C: dark violet
            0xFF7E22CE.toInt()  // View D: royal purple
        )
        val frames = colors.map { Triple(makeBottleFrame(it), w, h) }
        val profiles = ArrayList<com.example.engine.SubjectSilhouetteProfile>()
        val viewHeights = ArrayList<Pair<FloatArray, Pair<Int, Int>>>()

        for ((px, fw, fh) in frames) {
            val (alpha, heights) = Pure3dMeshEngine.computeForegroundAlphaAndHeight(
                pixels = px,
                width = fw,
                height = fh,
                focusX = 0.5f,
                focusY = 0.5f
            )
            // Center of purple bottle must remain solidly opaque (no black holes)
            assertTrue("Bottle center must stay opaque", alpha[(fh / 2) * fw + (fw / 2)] > 0.85f)
            profiles.add(Pure3dMeshEngine.extractSubjectSilhouette(alpha, fw, fh, 0.5f, 0.5f))
            viewHeights.add(heights to (fw to fh))
        }

        // Verify narrow neck vs wider body was extracted from the bottle silhouette
        val p0 = profiles.first()
        val neckRadius = p0.rowRadiusNorm[(p0.rowRadiusNorm.size * 0.10f).toInt()]
        val bodyRadius = p0.rowRadiusNorm[(p0.rowRadiusNorm.size * 0.60f).toInt()]
        assertTrue("Neck radius ($neckRadius) should be narrower than body ($bodyRadius)", neckRadius < bodyRadius * 0.78f)

        val built = Pure3dMeshEngine.build360ObjectAtlasAndMesh(
            frames = frames,
            profiles = profiles,
            viewHeights = viewHeights,
            meshCols = 48,
            meshRows = 36
        )

        val mesh = built.meshData
        assertEquals(Pure3dMeshTopology.OBJECT_360, mesh.topology)
        assertEquals(mesh.fullIndices.size, mesh.indicesFor(Pure3dIsolationMode.FLOATING_OBJECT).size)

        val verts = mesh.buildInterleavedVertices(depthScale = 0.9f, mode = Pure3dIsolationMode.FLOATING_OBJECT)
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        for (i in 0 until mesh.vertexCount) {
            val x = verts[i * 8]
            val z = verts[i * 8 + 2]
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (z < minZ) minZ = z
            if (z > maxZ) maxZ = z
        }
        assertTrue("360° object must span both -X and +X ($minX..$maxX)", minX < -0.15f && maxX > 0.15f)
        assertTrue("360° object must span both -Z and +Z ($minZ..$maxZ)", minZ < -0.15f && maxZ > 0.15f)

        // Top and bottom poles must close cleanly at radius 0
        assertEquals(0f, verts[0], 1e-4f)
        assertEquals(0f, verts[2], 1e-4f)

        // Verify V2 codec round-trips OBJECT_360 topology intact
        val tempDir = Files.createTempDirectory("pure_3d_obj360_codec").toFile()
        try {
            val file = File(tempDir, "obj360.bin")
            Pure3dMeshCodec.writeToFile(mesh, file).getOrThrow()
            val decoded = Pure3dMeshCodec.readFromFile(file)
            assertNotNull(decoded)
            assertEquals(Pure3dMeshTopology.OBJECT_360, decoded!!.topology)
            assertEquals(mesh, decoded)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
