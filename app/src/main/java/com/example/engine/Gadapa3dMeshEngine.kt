package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Selects which true 3D architectural mesh geometry wraps the cropped photo texture.
 */
enum class Gadapa3dGeometryType(val label: String, val shortLabel: String) {
    THRESHOLD_SLAB("Gadapa Doorway", "Threshold"),
    RELIEF_PLAQUE("Relief Plaque", "Plaque"),
    SCAN_3D("3D Scan", "3D Scan");

    companion object {
        fun fromStorageKey(key: String?): Gadapa3dGeometryType {
            if (key.isNullOrBlank()) return THRESHOLD_SLAB
            return entries.firstOrNull {
                it.name.equals(key, ignoreCase = true) ||
                    it.label.equals(key, ignoreCase = true)
            } ?: THRESHOLD_SLAB
        }
    }
}

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

data class Vec2(val x: Float, val y: Float)

data class UvQuad(
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float
)

enum class MeshFaceMaterial {
    TEXTURED_PHOTO,
    WOOD_JAMB,
    WOOD_TRIM,
    STONE_SIDE_WALL,
    BEVEL_RIM,
    FLOOR_APRON_STONE
}

/**
 * A 3D quad face defined by 4 counter-clockwise vertices when viewed from outside.
 */
data class MeshQuad3d(
    val v0: Vec3,
    val v1: Vec3,
    val v2: Vec3,
    val v3: Vec3,
    val material: MeshFaceMaterial,
    val uv: UvQuad? = null,
    val baseColorArgb: Int = 0xFF8C5319.toInt(),
    val specularStrength: Float = 0.18f,
    val drawEdgeHighlight: Boolean = true
) {
    val centroid: Vec3
        get() = Vec3(
            (v0.x + v1.x + v2.x + v3.x) * 0.25f,
            (v0.y + v1.y + v2.y + v3.y) * 0.25f,
            (v0.z + v1.z + v2.z + v3.z) * 0.25f
        )

    /**
     * Outward unit surface normal computed via `(v1 - v0) × (v2 - v0)`.
     */
    val normal: Vec3
        get() = (v1 - v0).cross(v2 - v0).normalized()
}

data class ProjectedQuad2d(
    val p0: Vec2,
    val p1: Vec2,
    val p2: Vec2,
    val p3: Vec2,
    val material: MeshFaceMaterial,
    val uv: UvQuad?,
    val baseColorArgb: Int,
    val lightFactor: Float,
    val specularFactor: Float,
    val depthFromCamera: Float,
    val drawEdgeHighlight: Boolean
)

data class ProjectedSegment2d(
    val start: Vec2,
    val end: Vec2,
    val isMajorAxis: Boolean
)

data class Gadapa3dCamera(
    val yawDeg: Float = -26f,
    val pitchDeg: Float = 32f,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val cameraDistance: Float = 4.6f
) {
    val yawRad: Float get() = (yawDeg * PI / 180.0).toFloat()
    val pitchRad: Float get() = (pitchDeg.coerceIn(10f, 75f) * PI / 180.0).toFloat()

    /**
     * Exact world-space camera position looking at the origin `(0, 0, 0)`.
     */
    fun worldPosition(): Vec3 {
        val cy = cos(yawRad)
        val sy = sin(yawRad)
        val cp = cos(pitchRad)
        val sp = sin(pitchRad)
        return Vec3(
            x = -cameraDistance * cp * sy,
            y = cameraDistance * sp,
            z = cameraDistance * cp * cy
        )
    }

    /**
     * Projects a 3D world-space vertex to 2D screen coordinates plus its perspective depth.
     */
    fun project(
        point: Vec3,
        viewportWidth: Float,
        viewportHeight: Float
    ): Pair<Vec2, Float> {
        val cy = cos(yawRad)
        val sy = sin(yawRad)
        val cp = cos(pitchRad)
        val sp = sin(pitchRad)

        // World -> View rotation (yaw around Y, then pitch around X)
        val x1 = point.x * cy + point.z * sy
        val z1 = -point.x * sy + point.z * cy
        val y2 = point.y * cp - z1 * sp
        val z2 = point.y * sp + z1 * cp

        val dist = (cameraDistance - z2).coerceAtLeast(0.45f)
        val focal = min(viewportWidth, viewportHeight) * 1.48f * zoom
        val scale = focal / dist

        val sx = viewportWidth * 0.5f + panX + x1 * scale
        val syScreen = viewportHeight * 0.54f + panY - y2 * scale
        return Vec2(sx, syScreen) to dist
    }
}

/**
 * Pure-Kotlin true 3D extruded architectural mesh builder & perspective projection engine
 * with directional lighting shading, backface culling, and painter's algorithm depth sorting.
 */
object Gadapa3dMeshEngine {

    private val keyLightDir = Vec3(-0.44f, 0.84f, 0.34f).normalized()
    private val fillLightDir = Vec3(0.56f, 0.28f, -0.45f).normalized()

    private const val TEAK_WOOD_ARGB = 0xFF6B3E26.toInt()
    private const val TEAK_TRIM_ARGB = 0xFF8A5434.toInt()
    private const val STONE_SIDE_ARGB = 0xFF7D6B5D.toInt()
    private const val STONE_APRON_ARGB = 0xFF9C7B63.toInt()
    private const val BEVEL_STONE_ARGB = 0xFFB0937A.toInt()

    const val DEFAULT_SCAN_COLS = 14
    const val DEFAULT_SCAN_ROWS = 14

    /**
     * Computes a smoothed normalized heightfield (`0f..1f`) from an ARGB pixel grid for
     * [Gadapa3dGeometryType.SCAN_3D] sculptural 3D relief extrusion.
     */
    fun computeHeightGridFromRgb(
        pixels: IntArray,
        width: Int,
        height: Int
    ): FloatArray {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return FloatArray(0)
        }
        val luma = FloatArray(width * height)
        for (i in 0 until width * height) {
            val c = pixels[i]
            val r = ((c ushr 16) and 0xFF) / 255f
            val g = ((c ushr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            luma[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }
        // Combine luminance with local edge contrast so raised borders/motifs pop cleanly in 3D
        val raw = FloatArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val center = luma[y * width + x]
                val left = luma[y * width + (x - 1).coerceAtLeast(0)]
                val right = luma[y * width + (x + 1).coerceAtMost(width - 1)]
                val up = luma[(y - 1).coerceAtLeast(0) * width + x]
                val down = luma[(y + 1).coerceAtMost(height - 1) * width + x]
                val edge = (kotlin.math.abs(center - left) +
                    kotlin.math.abs(center - right) +
                    kotlin.math.abs(center - up) +
                    kotlin.math.abs(center - down)) * 0.25f
                raw[y * width + x] = (center * 0.72f + edge * 1.15f).coerceIn(0f, 1f)
            }
        }
        // Gentle 3x3 smoothing pass for organic, mark-free 3D relief
        val smoothed = FloatArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var sum = 0f
                var weight = 0f
                for (dy in -1..1) {
                    val ny = (y + dy).coerceIn(0, height - 1)
                    for (dx in -1..1) {
                        val nx = (x + dx).coerceIn(0, width - 1)
                        val w = if (dx == 0 && dy == 0) 4f else if (dx == 0 || dy == 0) 2f else 1f
                        sum += raw[ny * width + nx] * w
                        weight += w
                    }
                }
                smoothed[y * width + x] = (sum / weight).coerceIn(0f, 1f)
            }
        }
        return smoothed
    }

    /**
     * Builds the true 3D multi-face architectural mesh for:
     * - [Gadapa3dGeometryType.THRESHOLD_SLAB]: Raised threshold step beam with UV-mapped top &
     *   front faces, left & right vertical doorframe side jamb posts with base plinths, and a
     *   lower front doorstep floor apron slab with extruded thickness walls.
     * - [Gadapa3dGeometryType.RELIEF_PLAQUE]: Thick beveled 3D architectural relief plaque with
     *   extruded side walls and 45° chamfered specular bevel rims whose depth scales live with
     *   [reliefDepth] (`0f..1f`).
     * - [Gadapa3dGeometryType.SCAN_3D]: Clean, mark-free sculptural 3D relief scan mesh extruded
     *   from the image heightfield with zero wireframe/edge lines over the scanned image.
     */
    fun buildMesh(
        geometryType: Gadapa3dGeometryType,
        imageAspect: Float,
        reliefDepth: Float,
        heightGrid: FloatArray? = null,
        gridCols: Int = 0,
        gridRows: Int = 0
    ): List<MeshQuad3d> {
        val clampedDepth = reliefDepth.coerceIn(0f, 1f)
        val safeAspect = imageAspect.coerceIn(0.45f, 3.2f)
        return when (geometryType) {
            Gadapa3dGeometryType.THRESHOLD_SLAB -> buildGadapaThresholdMesh(safeAspect, clampedDepth)
            Gadapa3dGeometryType.RELIEF_PLAQUE -> buildReliefPlaqueMesh(safeAspect, clampedDepth)
            Gadapa3dGeometryType.SCAN_3D -> build3dScanMesh(
                imageAspect = safeAspect,
                reliefDepth = clampedDepth,
                heightGrid = heightGrid,
                gridCols = gridCols,
                gridRows = gridRows
            )
        }
    }

    /**
     * Builds the 3D Gadapa Doorway Threshold architectural assembly:
     * 1. Raised horizontal threshold step beam (`y: 0 -> beamH`, `z: beamBackZ -> beamFrontZ`)
     * 2. Left & right vertical doorframe jamb posts (`y: 0 -> jambH`) flanking both ends
     * 3. Lower front floor apron slab extending forward (`y: 0 -> apronH`, `z: beamFrontZ -> apronFrontZ`)
     *
     * All sub-volumes are non-overlapping and touch flush along clean architectural planes so
     * painter's algorithm depth sorting renders cleanly from every orbit angle (`-180°..180°`).
     */
    private fun buildGadapaThresholdMesh(
        imageAspect: Float,
        reliefDepth: Float
    ): List<MeshQuad3d> {
        val faces = ArrayList<MeshQuad3d>(48)

        val beamHalfW = (0.78f + (imageAspect - 1.5f).coerceIn(-0.22f, 0.28f) * 0.45f)
            .coerceIn(0.68f, 0.96f)
        val depthMultiplier = 0.28f + reliefDepth * 1.12f // 0% -> slim architectural step, 100% -> bold deep threshold
        val beamH = (0.24f * depthMultiplier).coerceAtLeast(0.05f)
        val beamBackZ = -0.34f
        val beamFrontZ = 0.04f

        val apronH = (0.075f * depthMultiplier).coerceAtLeast(0.025f)
        val apronFrontZ = 0.70f

        val jambW = 0.17f
        val jambPlinthH = (beamH + 0.07f).coerceAtLeast(0.14f)
        val jambTotalH = 0.74f + reliefDepth * 0.16f
        val jambBackZ = beamBackZ - 0.02f
        val jambFrontZ = beamFrontZ

        // 1. Raised Horizontal Threshold Step Beam (UV-mapped top & front faces + shaded end-caps)
        addBox(
            out = faces,
            minX = -beamHalfW,
            maxX = beamHalfW,
            minY = 0f,
            maxY = beamH,
            minZ = beamBackZ,
            maxZ = beamFrontZ,
            topMaterial = MeshFaceMaterial.TEXTURED_PHOTO,
            topUv = UvQuad(0f, 0f, 1f, 0.56f),
            frontMaterial = MeshFaceMaterial.TEXTURED_PHOTO,
            frontUv = UvQuad(0f, 0.46f, 1f, 1f),
            sideMaterial = MeshFaceMaterial.WOOD_TRIM,
            sideColor = TEAK_TRIM_ARGB,
            backColor = TEAK_WOOD_ARGB,
            specular = 0.24f
        )

        // Subtle beveled top architectural molding cap along back of threshold beam
        addBox(
            out = faces,
            minX = -beamHalfW,
            maxX = beamHalfW,
            minY = beamH,
            maxY = beamH + 0.022f * depthMultiplier.coerceAtLeast(0.4f),
            minZ = beamBackZ,
            maxZ = beamBackZ + 0.055f,
            topMaterial = MeshFaceMaterial.BEVEL_RIM,
            frontMaterial = MeshFaceMaterial.BEVEL_RIM,
            sideMaterial = MeshFaceMaterial.WOOD_TRIM,
            sideColor = TEAK_TRIM_ARGB,
            backColor = TEAK_WOOD_ARGB,
            specular = 0.34f
        )

        // 2. Left Doorframe Side Jamb Post (Base plinth + upper carved post)
        addDoorframeJambPost(
            out = faces,
            minX = -beamHalfW - jambW,
            maxX = -beamHalfW,
            plinthH = jambPlinthH,
            totalH = jambTotalH,
            minZ = jambBackZ,
            maxZ = jambFrontZ
        )

        // 3. Right Doorframe Side Jamb Post (Base plinth + upper carved post)
        addDoorframeJambPost(
            out = faces,
            minX = beamHalfW,
            maxX = beamHalfW + jambW,
            plinthH = jambPlinthH,
            totalH = jambTotalH,
            minZ = jambBackZ,
            maxZ = jambFrontZ
        )

        // 4. Lower Front Floor Apron Slab extending forward for doorstep Muggulu / Kolam
        val apronHalfW = beamHalfW + jambW * 0.88f
        addBox(
            out = faces,
            minX = -apronHalfW,
            maxX = apronHalfW,
            minY = 0f,
            maxY = apronH,
            minZ = beamFrontZ,
            maxZ = apronFrontZ,
            topMaterial = MeshFaceMaterial.TEXTURED_PHOTO,
            topUv = UvQuad(0f, 0f, 1f, 1f),
            frontMaterial = MeshFaceMaterial.STONE_SIDE_WALL,
            sideMaterial = MeshFaceMaterial.STONE_SIDE_WALL,
            sideColor = STONE_APRON_ARGB,
            backColor = STONE_SIDE_ARGB,
            specular = 0.16f
        )

        return faces
    }

    private fun addDoorframeJambPost(
        out: MutableList<MeshQuad3d>,
        minX: Float,
        maxX: Float,
        plinthH: Float,
        totalH: Float,
        minZ: Float,
        maxZ: Float
    ) {
        // Wider base plinth collar flush with threshold front plane (maxZ)
        addBox(
            out = out,
            minX = minX - 0.012f,
            maxX = maxX + 0.012f,
            minY = 0f,
            maxY = plinthH,
            minZ = minZ - 0.015f,
            maxZ = maxZ,
            topMaterial = MeshFaceMaterial.WOOD_TRIM,
            frontMaterial = MeshFaceMaterial.WOOD_TRIM,
            sideMaterial = MeshFaceMaterial.WOOD_TRIM,
            sideColor = TEAK_TRIM_ARGB,
            backColor = TEAK_WOOD_ARGB,
            specular = 0.22f
        )
        // Main vertical doorframe column rising above plinth
        addBox(
            out = out,
            minX = minX + 0.014f,
            maxX = maxX - 0.014f,
            minY = plinthH,
            maxY = totalH,
            minZ = minZ + 0.012f,
            maxZ = maxZ - 0.014f,
            topMaterial = MeshFaceMaterial.WOOD_TRIM,
            frontMaterial = MeshFaceMaterial.WOOD_JAMB,
            sideMaterial = MeshFaceMaterial.WOOD_JAMB,
            sideColor = TEAK_WOOD_ARGB,
            backColor = TEAK_WOOD_ARGB,
            specular = 0.26f
        )
    }

    /**
     * Builds the 3D Extruded Relief Plaque for Free Area Selection:
     * A solid architectural stone/wood block with vertical extruded side walls (`reliefDepth` 0%..100%)
     * topped by a 4-sided 45° beveled chamfer collar catching specular rim highlights, and the
     * full cropped photo texture mapped onto the raised top relief face.
     */
    private fun buildReliefPlaqueMesh(
        imageAspect: Float,
        reliefDepth: Float
    ): List<MeshQuad3d> {
        val faces = ArrayList<MeshQuad3d>(18)

        val halfW: Float
        val halfD: Float
        if (imageAspect >= 1f) {
            halfW = 0.92f
            halfD = (0.92f / imageAspect).coerceIn(0.36f, 0.92f)
        } else {
            halfD = 0.84f
            halfW = (0.84f * imageAspect).coerceIn(0.38f, 0.84f)
        }

        // Smoothly scale thickness from flat (~0.012f at 0%) to deep architectural extrusion (~0.36f at 100%)
        val totalH = 0.012f + reliefDepth * 0.348f
        val bevelH = (totalH * 0.24f).coerceIn(0.004f, 0.065f)
        val wallH = (totalH - bevelH).coerceAtLeast(0.008f)
        val inset = (bevelH * 0.85f).coerceAtMost(min(halfW, halfD) * 0.14f)

        // Base extruded side walls (bottom y=0 to y=wallH)
        addBox(
            out = faces,
            minX = -halfW,
            maxX = halfW,
            minY = 0f,
            maxY = wallH,
            minZ = -halfD,
            maxZ = halfD,
            topMaterial = null, // Covered by beveled cap + textured top
            frontMaterial = MeshFaceMaterial.STONE_SIDE_WALL,
            sideMaterial = MeshFaceMaterial.STONE_SIDE_WALL,
            sideColor = STONE_SIDE_ARGB,
            backColor = STONE_SIDE_ARGB,
            specular = 0.20f
        )

        // 4 angled 45° chamfer bevel strips transitioning from (halfW, halfD, wallH) -> (innerW, innerD, totalH)
        val inW = halfW - inset
        val inD = halfD - inset

        // Front bevel (+Z)
        faces.add(
            MeshQuad3d(
                v0 = Vec3(-halfW, wallH, halfD),
                v1 = Vec3(halfW, wallH, halfD),
                v2 = Vec3(inW, totalH, inD),
                v3 = Vec3(-inW, totalH, inD),
                material = MeshFaceMaterial.BEVEL_RIM,
                baseColorArgb = BEVEL_STONE_ARGB,
                specularStrength = 0.42f
            )
        )
        // Back bevel (-Z)
        faces.add(
            MeshQuad3d(
                v0 = Vec3(halfW, wallH, -halfD),
                v1 = Vec3(-halfW, wallH, -halfD),
                v2 = Vec3(-inW, totalH, -inD),
                v3 = Vec3(inW, totalH, -inD),
                material = MeshFaceMaterial.BEVEL_RIM,
                baseColorArgb = BEVEL_STONE_ARGB,
                specularStrength = 0.42f
            )
        )
        // Right bevel (+X)
        faces.add(
            MeshQuad3d(
                v0 = Vec3(halfW, wallH, halfD),
                v1 = Vec3(halfW, wallH, -halfD),
                v2 = Vec3(inW, totalH, -inD),
                v3 = Vec3(inW, totalH, inD),
                material = MeshFaceMaterial.BEVEL_RIM,
                baseColorArgb = BEVEL_STONE_ARGB,
                specularStrength = 0.42f
            )
        )
        // Left bevel (-X)
        faces.add(
            MeshQuad3d(
                v0 = Vec3(-halfW, wallH, -halfD),
                v1 = Vec3(-halfW, wallH, halfD),
                v2 = Vec3(-inW, totalH, inD),
                v3 = Vec3(-inW, totalH, -inD),
                material = MeshFaceMaterial.BEVEL_RIM,
                baseColorArgb = BEVEL_STONE_ARGB,
                specularStrength = 0.42f
            )
        )

        // Top UV-mapped relief face (+Y)
        faces.add(
            MeshQuad3d(
                v0 = Vec3(-inW, totalH, -inD),
                v1 = Vec3(-inW, totalH, inD),
                v2 = Vec3(inW, totalH, inD),
                v3 = Vec3(inW, totalH, -inD),
                material = MeshFaceMaterial.TEXTURED_PHOTO,
                uv = UvQuad(0f, 0f, 1f, 1f),
                baseColorArgb = 0xFFFFFFFF.toInt(),
                specularStrength = 0.22f
            )
        )

        return faces
    }

    /**
     * Builds a clean, mark-free 3D Scan mesh (`SCAN_3D`) from a sampled image heightfield.
     * Every textured face sets `drawEdgeHighlight = false` so no wireframe/grid marks appear
     * across the scanned image while orbiting in 3D.
     */
    private fun build3dScanMesh(
        imageAspect: Float,
        reliefDepth: Float,
        heightGrid: FloatArray?,
        gridCols: Int,
        gridRows: Int
    ): List<MeshQuad3d> {
        val cols = gridCols.takeIf { it in 2..24 } ?: DEFAULT_SCAN_COLS
        val rows = gridRows.takeIf { it in 2..24 } ?: DEFAULT_SCAN_ROWS
        val hasValidGrid = heightGrid != null && heightGrid.size >= cols * rows

        val halfW: Float
        val halfD: Float
        if (imageAspect >= 1f) {
            halfW = 0.94f
            halfD = (0.94f / imageAspect).coerceIn(0.36f, 0.94f)
        } else {
            halfD = 0.88f
            halfW = (0.88f * imageAspect).coerceIn(0.36f, 0.88f)
        }

        val baseH = 0.028f + reliefDepth * 0.085f
        val reliefAmp = reliefDepth * 0.24f

        // Compute corner vertex heights (cols + 1) x (rows + 1)
        val vxCount = cols + 1
        val vzCount = rows + 1
        val vertexY = FloatArray(vxCount * vzCount)

        for (rz in 0 until vzCount) {
            val vNorm = rz.toFloat() / rows.toFloat()
            val edgeFadeZ = sin(vNorm * PI).toFloat().coerceIn(0f, 1f)
            for (cx in 0 until vxCount) {
                val uNorm = cx.toFloat() / cols.toFloat()
                val edgeFadeX = sin(uNorm * PI).toFloat().coerceIn(0f, 1f)
                val edgeMask = (0.25f + 0.75f * edgeFadeX * edgeFadeZ)

                val sampleHeight = if (hasValidGrid) {
                    val x0 = (cx - 1).coerceIn(0, cols - 1)
                    val x1 = cx.coerceIn(0, cols - 1)
                    val z0 = (rz - 1).coerceIn(0, rows - 1)
                    val z1 = rz.coerceIn(0, rows - 1)
                    (heightGrid!![z0 * cols + x0] +
                        heightGrid[z0 * cols + x1] +
                        heightGrid[z1 * cols + x0] +
                        heightGrid[z1 * cols + x1]) * 0.25f
                } else {
                    // Smooth fallback relief dome when no pixel heightfield is supplied
                    val dx = (uNorm - 0.5f) * 2f
                    val dz = (vNorm - 0.5f) * 2f
                    (1f - (dx * dx + dz * dz) * 0.65f).coerceIn(0.15f, 1f)
                }
                vertexY[rz * vxCount + cx] = baseH + sampleHeight * reliefAmp * edgeMask
            }
        }

        val faces = ArrayList<MeshQuad3d>(cols * rows + cols * 2 + rows * 2)

        fun vertexAt(cx: Int, rz: Int): Vec3 {
            val x = -halfW + (cx.toFloat() / cols.toFloat()) * (halfW * 2f)
            val z = -halfD + (rz.toFloat() / rows.toFloat()) * (halfD * 2f)
            val y = vertexY[rz * vxCount + cx]
            return Vec3(x, y, z)
        }

        // Top UV-mapped 3D relief grid (zero wireframe edge marks)
        for (rz in 0 until rows) {
            val v0Norm = rz.toFloat() / rows.toFloat()
            val v1Norm = (rz + 1).toFloat() / rows.toFloat()
            for (cx in 0 until cols) {
                val u0Norm = cx.toFloat() / cols.toFloat()
                val u1Norm = (cx + 1).toFloat() / cols.toFloat()
                faces.add(
                    MeshQuad3d(
                        v0 = vertexAt(cx, rz),
                        v1 = vertexAt(cx, rz + 1),
                        v2 = vertexAt(cx + 1, rz + 1),
                        v3 = vertexAt(cx + 1, rz),
                        material = MeshFaceMaterial.TEXTURED_PHOTO,
                        uv = UvQuad(u0Norm, v0Norm, u1Norm, v1Norm),
                        baseColorArgb = 0xFFFFFFFF.toInt(),
                        specularStrength = 0.08f,
                        drawEdgeHighlight = false
                    )
                )
            }
        }

        // Perimeter extruded side walls down to y = 0 (clean solid base, no marks)
        val scanWallColor = 0xFF5A524C.toInt()
        for (cx in 0 until cols) {
            // Front wall (+Z)
            val ftl = vertexAt(cx, rows)
            val ftr = vertexAt(cx + 1, rows)
            faces.add(
                MeshQuad3d(
                    v0 = ftl,
                    v1 = Vec3(ftl.x, 0f, ftl.z),
                    v2 = Vec3(ftr.x, 0f, ftr.z),
                    v3 = ftr,
                    material = MeshFaceMaterial.STONE_SIDE_WALL,
                    baseColorArgb = scanWallColor,
                    specularStrength = 0.12f,
                    drawEdgeHighlight = false
                )
            )
            // Back wall (-Z)
            val btr = vertexAt(cx + 1, 0)
            val btl = vertexAt(cx, 0)
            faces.add(
                MeshQuad3d(
                    v0 = btr,
                    v1 = Vec3(btr.x, 0f, btr.z),
                    v2 = Vec3(btl.x, 0f, btl.z),
                    v3 = btl,
                    material = MeshFaceMaterial.STONE_SIDE_WALL,
                    baseColorArgb = scanWallColor,
                    specularStrength = 0.10f,
                    drawEdgeHighlight = false
                )
            )
        }
        for (rz in 0 until rows) {
            // Right wall (+X)
            val rtf = vertexAt(cols, rz + 1)
            val rtb = vertexAt(cols, rz)
            faces.add(
                MeshQuad3d(
                    v0 = rtf,
                    v1 = Vec3(rtf.x, 0f, rtf.z),
                    v2 = Vec3(rtb.x, 0f, rtb.z),
                    v3 = rtb,
                    material = MeshFaceMaterial.STONE_SIDE_WALL,
                    baseColorArgb = scanWallColor,
                    specularStrength = 0.11f,
                    drawEdgeHighlight = false
                )
            )
            // Left wall (-X)
            val ltb = vertexAt(0, rz)
            val ltf = vertexAt(0, rz + 1)
            faces.add(
                MeshQuad3d(
                    v0 = ltb,
                    v1 = Vec3(ltb.x, 0f, ltb.z),
                    v2 = Vec3(ltf.x, 0f, ltf.z),
                    v3 = ltf,
                    material = MeshFaceMaterial.STONE_SIDE_WALL,
                    baseColorArgb = scanWallColor,
                    specularStrength = 0.11f,
                    drawEdgeHighlight = false
                )
            )
        }

        return faces
    }

    /**
     * Adds an axis-aligned 3D box with strictly counter-clockwise outward face winding.
     */
    private fun addBox(
        out: MutableList<MeshQuad3d>,
        minX: Float,
        maxX: Float,
        minY: Float,
        maxY: Float,
        minZ: Float,
        maxZ: Float,
        topMaterial: MeshFaceMaterial?,
        topUv: UvQuad? = null,
        frontMaterial: MeshFaceMaterial,
        frontUv: UvQuad? = null,
        sideMaterial: MeshFaceMaterial,
        sideColor: Int,
        backColor: Int,
        specular: Float
    ) {
        // Front face (+Z), outward normal (0, 0, +1):
        // v0=bottom-left, v1=bottom-right, v2=top-right, v3=top-left -> (v1-v0)x(v2-v0) = +Z
        // Note for bitmap UV mapping: top-left=(v3), top-right=(v2), bottom-right=(v1), bottom-left=(v0)
        // So we order v0=top-left, v1=bottom-left, v2=bottom-right, v3=top-right:
        // (v1-v0) = (0, -h, 0), (v2-v0) = (+w, -h, 0) -> cross = (0, 0, +w*h) = +Z!
        out.add(
            MeshQuad3d(
                v0 = Vec3(minX, maxY, maxZ),
                v1 = Vec3(minX, minY, maxZ),
                v2 = Vec3(maxX, minY, maxZ),
                v3 = Vec3(maxX, maxY, maxZ),
                material = frontMaterial,
                uv = frontUv,
                baseColorArgb = sideColor,
                specularStrength = specular
            )
        )

        // Back face (-Z), outward normal (0, 0, -1):
        // v0=top-right(maxX,maxY,minZ), v1=bottom-right(maxX,minY,minZ), v2=bottom-left(minX,minY,minZ), v3=top-left(minX,maxY,minZ)
        // (v1-v0)=(0,-h,0), (v2-v0)=(-w,-h,0) -> cross = (0, 0, -w*h) = -Z!
        out.add(
            MeshQuad3d(
                v0 = Vec3(maxX, maxY, minZ),
                v1 = Vec3(maxX, minY, minZ),
                v2 = Vec3(minX, minY, minZ),
                v3 = Vec3(minX, maxY, minZ),
                material = sideMaterial,
                baseColorArgb = backColor,
                specularStrength = specular * 0.7f
            )
        )

        // Right face (+X), outward normal (+1, 0, 0):
        // v0=(maxX,maxY,maxZ), v1=(maxX,minY,maxZ), v2=(maxX,minY,minZ), v3=(maxX,maxY,minZ)
        // (v1-v0)=(0,-h,0), (v2-v0)=(0,-h,-d) -> cross = (+h*d, 0, 0) = +X!
        out.add(
            MeshQuad3d(
                v0 = Vec3(maxX, maxY, maxZ),
                v1 = Vec3(maxX, minY, maxZ),
                v2 = Vec3(maxX, minY, minZ),
                v3 = Vec3(maxX, maxY, minZ),
                material = sideMaterial,
                baseColorArgb = sideColor,
                specularStrength = specular * 0.85f
            )
        )

        // Left face (-X), outward normal (-1, 0, 0):
        // v0=(minX,maxY,minZ), v1=(minX,minY,minZ), v2=(minX,minY,maxZ), v3=(minX,maxY,maxZ)
        // (v1-v0)=(0,-h,0), (v2-v0)=(0,-h,+d) -> cross = (-h*d, 0, 0) = -X!
        out.add(
            MeshQuad3d(
                v0 = Vec3(minX, maxY, minZ),
                v1 = Vec3(minX, minY, minZ),
                v2 = Vec3(minX, minY, maxZ),
                v3 = Vec3(minX, maxY, maxZ),
                material = sideMaterial,
                baseColorArgb = sideColor,
                specularStrength = specular * 0.85f
            )
        )

        // Top face (+Y), outward normal (0, +1, 0):
        // v0=back-left(minX,maxY,minZ), v1=front-left(minX,maxY,maxZ), v2=front-right(maxX,maxY,maxZ), v3=back-right(maxX,maxY,minZ)
        // (v1-v0)=(0,0,+d), (v2-v0)=(+w,0,+d) -> cross = (0, +w*d, 0) = +Y!
        if (topMaterial != null) {
            out.add(
                MeshQuad3d(
                    v0 = Vec3(minX, maxY, minZ),
                    v1 = Vec3(minX, maxY, maxZ),
                    v2 = Vec3(maxX, maxY, maxZ),
                    v3 = Vec3(maxX, maxY, minZ),
                    material = topMaterial,
                    uv = topUv,
                    baseColorArgb = sideColor,
                    specularStrength = specular
                )
            )
        }
    }

    /**
     * Projects all visible faces of [mesh], computes dynamic directional + ambient + specular
     * lighting from each face's true 3D normal, culls backfaces, and sorts back-to-front via
     * painter's algorithm.
     */
    fun projectAndShadeMesh(
        mesh: List<MeshQuad3d>,
        camera: Gadapa3dCamera,
        viewportWidth: Float,
        viewportHeight: Float
    ): List<ProjectedQuad2d> {
        if (viewportWidth <= 1f || viewportHeight <= 1f) return emptyList()
        val camPos = camera.worldPosition()
        val projected = ArrayList<ProjectedQuad2d>(mesh.size)

        for (face in mesh) {
            val n = face.normal
            val c = face.centroid
            val toCam = (camPos - c).normalized()
            val facing = n.dot(toCam)
            if (facing <= -0.02f) continue // Backface culling

            val (p0, d0) = camera.project(face.v0, viewportWidth, viewportHeight)
            val (p1, d1) = camera.project(face.v1, viewportWidth, viewportHeight)
            val (p2, d2) = camera.project(face.v2, viewportWidth, viewportHeight)
            val (p3, d3) = camera.project(face.v3, viewportWidth, viewportHeight)

            // Dynamic directional lighting: bright top face, medium front face, darker side walls
            val ndotl = max(0f, n.dot(keyLightDir))
            val fill = max(0f, n.dot(fillLightDir)) * 0.24f
            val ambient = 0.34f
            val lightFactor = (ambient + 0.66f * ndotl + fill).coerceIn(0.30f, 1.12f)

            val halfVec = (keyLightDir + toCam).normalized()
            val spec = max(0f, n.dot(halfVec)).pow(18f) * face.specularStrength

            // Centroid Euclidean distance from camera (robust painter's depth for convex non-overlapping parts)
            val dx = camPos.x - c.x
            val dy = camPos.y - c.y
            val dz = camPos.z - c.z
            val camDist = sqrt(dx * dx + dy * dy + dz * dz)
            // Slight average depth blend for stability
            val avgDepth = (d0 + d1 + d2 + d3) * 0.25f
            val sortDepth = camDist * 0.7f + avgDepth * 0.3f

            projected.add(
                ProjectedQuad2d(
                    p0 = p0,
                    p1 = p1,
                    p2 = p2,
                    p3 = p3,
                    material = face.material,
                    uv = face.uv,
                    baseColorArgb = face.baseColorArgb,
                    lightFactor = lightFactor,
                    specularFactor = spec,
                    depthFromCamera = sortDepth,
                    drawEdgeHighlight = face.drawEdgeHighlight
                )
            )
        }

        // Painter's algorithm: farthest faces drawn first, nearest faces drawn last
        projected.sortByDescending { it.depthFromCamera }
        return projected
    }

    /**
     * Generates a true 3D perspective coordinate grid lying on the ground plane `y = 0f`.
     */
    fun projectGroundGrid(
        camera: Gadapa3dCamera,
        viewportWidth: Float,
        viewportHeight: Float,
        halfExtent: Float = 1.65f,
        step: Float = 0.33f
    ): List<ProjectedSegment2d> {
        if (viewportWidth <= 1f || viewportHeight <= 1f) return emptyList()
        val segments = ArrayList<ProjectedSegment2d>(28)
        val count = (halfExtent / step).toInt().coerceIn(2, 8)
        val extent = count * step

        for (i in -count..count) {
            val coord = i * step
            val major = i == 0
            // Line along Z
            val (a0, _) = camera.project(Vec3(coord, 0f, -extent), viewportWidth, viewportHeight)
            val (a1, _) = camera.project(Vec3(coord, 0f, extent), viewportWidth, viewportHeight)
            segments.add(ProjectedSegment2d(a0, a1, major))
            // Line along X
            val (b0, _) = camera.project(Vec3(-extent, 0f, coord), viewportWidth, viewportHeight)
            val (b1, _) = camera.project(Vec3(extent, 0f, coord), viewportWidth, viewportHeight)
            segments.add(ProjectedSegment2d(b0, b1, major))
        }
        return segments
    }

    /**
     * Computes the projected 2D footprint quad on the ground plane (`y = 0.001f`) for the soft
     * ambient 3D ground shadow beneath the extruded architectural structure.
     */
    fun projectGroundShadowFootprint(
        geometryType: Gadapa3dGeometryType,
        imageAspect: Float,
        camera: Gadapa3dCamera,
        viewportWidth: Float,
        viewportHeight: Float
    ): List<Vec2> {
        val safeAspect = imageAspect.coerceIn(0.45f, 3.2f)
        val pad = 0.14f
        val shadowOffsetX = 0.09f
        val shadowOffsetZ = -0.06f

        val (minX, maxX, minZ, maxZ) = when (geometryType) {
            Gadapa3dGeometryType.THRESHOLD_SLAB -> {
                val beamHalfW = (0.78f + (safeAspect - 1.5f).coerceIn(-0.22f, 0.28f) * 0.45f)
                    .coerceIn(0.68f, 0.96f)
                val fullW = beamHalfW + 0.17f + pad
                floatArrayOf(-fullW + shadowOffsetX, fullW + shadowOffsetX, -0.44f + shadowOffsetZ, 0.78f + shadowOffsetZ)
            }
            Gadapa3dGeometryType.RELIEF_PLAQUE -> {
                val halfW: Float
                val halfD: Float
                if (safeAspect >= 1f) {
                    halfW = 0.92f + pad
                    halfD = (0.92f / safeAspect).coerceIn(0.36f, 0.92f) + pad
                } else {
                    halfD = 0.84f + pad
                    halfW = (0.84f * safeAspect).coerceIn(0.38f, 0.84f) + pad
                }
                floatArrayOf(-halfW + shadowOffsetX, halfW + shadowOffsetX, -halfD + shadowOffsetZ, halfD + shadowOffsetZ)
            }
            Gadapa3dGeometryType.SCAN_3D -> {
                val halfW: Float
                val halfD: Float
                if (safeAspect >= 1f) {
                    halfW = 0.94f + pad
                    halfD = (0.94f / safeAspect).coerceIn(0.36f, 0.94f) + pad
                } else {
                    halfD = 0.88f + pad
                    halfW = (0.88f * safeAspect).coerceIn(0.36f, 0.88f) + pad
                }
                floatArrayOf(-halfW + shadowOffsetX, halfW + shadowOffsetX, -halfD + shadowOffsetZ, halfD + shadowOffsetZ)
            }
        }

        val corners = listOf(
            Vec3(minX, 0.001f, minZ),
            Vec3(minX, 0.001f, maxZ),
            Vec3(maxX, 0.001f, maxZ),
            Vec3(maxX, 0.001f, minZ)
        )
        return corners.map { camera.project(it, viewportWidth, viewportHeight).first }
    }
}
