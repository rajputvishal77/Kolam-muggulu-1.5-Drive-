package com.example.engine

import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Pure geometry helper for snapping AR Kolam instances and imported photo overlays
 * onto the shared virtual Pulli dot-matrix grid in both 2.5D overlay AR and ARCore 3D world space.
 */
object ArDotMatrixSnapper {
    /** Default normalized grid cell pitch (~10.8 cm at 1.35 m ARCore drag span). */
    const val BASE_GRID_STEP_NORM: Float = 0.08f
    const val MIN_GRID_STEP_NORM: Float = 0.05f
    const val MAX_GRID_STEP_NORM: Float = 0.14f
    const val ROTATION_SNAP_STEP_DEG: Float = 15f
    const val DEFAULT_OFFSET_LIMIT: Float = 0.55f

    /**
     * Computes the normalized AR virtual dot-matrix cell step synced to the user's
     * configured Pulli dot spacing (`dotSpacingPx`, baseline 48 px).
     */
    fun gridStepNorm(dotSpacingPx: Float): Float {
        val spacingFactor = (dotSpacingPx / 48f).coerceIn(0.65f, 1.45f)
        return (BASE_GRID_STEP_NORM * spacingFactor).coerceIn(MIN_GRID_STEP_NORM, MAX_GRID_STEP_NORM)
    }

    /**
     * Snaps a single normalized coordinate to the nearest integer dot-matrix lattice index
     * strictly within `[-limit, +limit]` so boundary-clamped coordinates still sit exactly on a dot.
     */
    fun snapAxis(raw: Float, stepNorm: Float, limit: Float = DEFAULT_OFFSET_LIMIT): Float {
        val safeStep = stepNorm.coerceIn(MIN_GRID_STEP_NORM, MAX_GRID_STEP_NORM)
        val safeLimit = limit.coerceAtLeast(safeStep)
        val maxIndex = floor(safeLimit / safeStep).toInt().coerceAtLeast(1)
        val index = (raw / safeStep).roundToInt().coerceIn(-maxIndex, maxIndex)
        return index * safeStep
    }

    /**
     * Snaps a normalized `(offsetX, offsetZ)` pair to the nearest virtual dot-matrix intersection.
     */
    fun snapOffset(
        rawX: Float,
        rawZ: Float,
        stepNorm: Float,
        limit: Float = DEFAULT_OFFSET_LIMIT
    ): Pair<Float, Float> {
        return snapAxis(rawX, stepNorm, limit) to snapAxis(rawZ, stepNorm, limit)
    }

    /**
     * Returns the integer `(col, row)` dot-matrix index for a given normalized AR offset.
     */
    fun gridCoordinates(offsetX: Float, offsetZ: Float, stepNorm: Float): Pair<Int, Int> {
        val safeStep = stepNorm.coerceIn(MIN_GRID_STEP_NORM, MAX_GRID_STEP_NORM)
        return (offsetX / safeStep).roundToInt() to (offsetZ / safeStep).roundToInt()
    }

    /**
     * Snaps an AR rotation angle in degrees to the nearest symmetry increment (default 15°),
     * normalized into `[0f, 360f)`.
     */
    fun snapRotationDeg(rawDeg: Float, stepDeg: Float = ROTATION_SNAP_STEP_DEG): Float {
        val safeStep = stepDeg.coerceIn(1f, 90f)
        val normalized = ((rawDeg % 360f) + 360f) % 360f
        val snapped = (normalized / safeStep).roundToInt() * safeStep
        return ((snapped % 360f) + 360f) % 360f
    }

    /**
     * Computes a clean, on-grid placement offset for a newly added or duplicated AR instance
     * relative to a reference instance, ensuring imported designs land directly on dot intersections.
     */
    fun adjacentGridOffset(
        refX: Float,
        refZ: Float,
        instanceIndex: Int,
        stepNorm: Float,
        limit: Float = 0.44f
    ): Pair<Float, Float> {
        val safeStep = stepNorm.coerceIn(MIN_GRID_STEP_NORM, MAX_GRID_STEP_NORM)
        val (baseCol, baseRow) = gridCoordinates(refX, refZ, safeStep)
        val colDelta = when (instanceIndex % 3) {
            1 -> 2
            2 -> -2
            else -> 0
        }
        val rowDelta = when ((instanceIndex / 3) % 2) {
            0 -> -2
            else -> 2
        }
        val rawX = (baseCol + colDelta) * safeStep
        val rawZ = (baseRow + rowDelta) * safeStep
        return snapOffset(rawX, rawZ, safeStep, limit)
    }
}
