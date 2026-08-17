package com.privacyguard.app.detection.camera

import androidx.camera.core.ImageProxy
import com.privacyguard.app.detection.OpticalFindingResult
import kotlin.math.max
import kotlin.math.min

/**
 * CAMERA / OPTICAL HIDDEN-CAMERA ASSISTANCE
 *
 * HONEST LIMITATION: this analyzer looks for small, roughly-circular, very bright
 * "hot spot" regions against a darker surrounding area in a single camera frame —
 * the classic optical signature of a lens catching light (a lens reflection / "glint").
 * It is a lightweight, dependency-free heuristic built directly on Android's
 * YUV image buffers (no OpenCV / native libraries), so it stays reliably buildable.
 * It CANNOT confirm a hidden camera exists — glass, jewelry, door viewers, sensors and
 * other reflective objects can trigger the same signature. All results are reported as
 * "possible" candidates with a confidence score, never as confirmed detections.
 *
 * Algorithm:
 *  1. Downsample the incoming luminance (Y) plane into a coarse grid of cells.
 *  2. Compute each cell's average brightness.
 *  3. Flag cells that are both very bright AND meaningfully brighter than their
 *     immediate neighborhood (a local contrast spike), which is what a small lens
 *     glint looks like against ambient room lighting.
 *  4. Merge adjacent flagged cells into candidate regions and score each by peak
 *     brightness, local contrast, and how compact/round the region is.
 */
class OpticalAnalyzer {

    companion object {
        private const val GRID_COLS = 24
        private const val GRID_ROWS = 32
        private const val BRIGHTNESS_THRESHOLD = 235 // out of 255
        private const val CONTRAST_THRESHOLD = 60
    }

    data class Candidate(
        val gridLeft: Int, val gridTop: Int, val gridRight: Int, val gridBottom: Int,
        val peakBrightness: Int,
        val contrast: Int,
        val compactness: Float
    )

    /** Analyzes one CameraX frame (Y plane only) and returns scored candidates in normalized [0,1] box coordinates.
     *  [minConfidence] lets the caller apply the user's sensitivity setting (lower = more candidates surfaced). */
    fun analyzeFrame(image: ImageProxy, minConfidence: Int = 40): List<OpticalFindingResult> {
        val yPlane = image.planes.getOrNull(0) ?: return emptyList()
        val buffer = yPlane.buffer
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride
        val width = image.width
        val height = image.height

        val cellW = width / GRID_COLS
        val cellH = height / GRID_ROWS
        if (cellW <= 0 || cellH <= 0) return emptyList()

        val grid = Array(GRID_ROWS) { IntArray(GRID_COLS) }

        // Sample the center pixel of each cell (cheap, avoids scanning every pixel).
        buffer.rewind()
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)

        for (row in 0 until GRID_ROWS) {
            for (col in 0 until GRID_COLS) {
                val px = (col * cellW + cellW / 2).coerceIn(0, width - 1)
                val py = (row * cellH + cellH / 2).coerceIn(0, height - 1)
                val index = py * rowStride + px * pixelStride
                val value = if (index in bytes.indices) bytes[index].toInt() and 0xFF else 0
                grid[row][col] = value
            }
        }

        val flagged = Array(GRID_ROWS) { BooleanArray(GRID_COLS) }
        for (row in 0 until GRID_ROWS) {
            for (col in 0 until GRID_COLS) {
                val v = grid[row][col]
                if (v < BRIGHTNESS_THRESHOLD) continue
                val neighborhood = neighborhoodAverage(grid, row, col)
                val contrast = v - neighborhood
                if (contrast >= CONTRAST_THRESHOLD) {
                    flagged[row][col] = true
                }
            }
        }

        val candidates = mergeFlaggedCells(grid, flagged)

        return candidates
            .map { c ->
                val score = scoreCandidate(c)
                val left = c.gridLeft.toFloat() / GRID_COLS
                val top = c.gridTop.toFloat() / GRID_ROWS
                val right = (c.gridRight + 1).toFloat() / GRID_COLS
                val bottom = (c.gridBottom + 1).toFloat() / GRID_ROWS
                OpticalFindingResult(
                    confidence = score,
                    regionDescription = describeRegion(left, top, right, bottom),
                    possibleExplanation = "Reflective object / camera lens / glass or metal surface",
                    evidenceImagePath = null,
                    boxLeft = left, boxTop = top, boxRight = right, boxBottom = bottom
                )
            }
            .filter { it.confidence >= minConfidence }
            .sortedByDescending { it.confidence }
            .take(5)
    }

    private fun neighborhoodAverage(grid: Array<IntArray>, row: Int, col: Int): Int {
        var sum = 0
        var count = 0
        for (dr in -2..2) {
            for (dc in -2..2) {
                if (dr == 0 && dc == 0) continue
                val r = row + dr
                val c = col + dc
                if (r in grid.indices && c in grid[0].indices) {
                    sum += grid[r][c]
                    count++
                }
            }
        }
        return if (count == 0) 0 else sum / count
    }

    private fun mergeFlaggedCells(grid: Array<IntArray>, flagged: Array<BooleanArray>): List<Candidate> {
        val visited = Array(GRID_ROWS) { BooleanArray(GRID_COLS) }
        val results = mutableListOf<Candidate>()

        for (row in 0 until GRID_ROWS) {
            for (col in 0 until GRID_COLS) {
                if (!flagged[row][col] || visited[row][col]) continue
                // Flood fill this connected bright region.
                val stack = ArrayDeque<Pair<Int, Int>>()
                stack.addLast(row to col)
                visited[row][col] = true
                var minR = row; var maxR = row; var minC = col; var maxC = col
                var peak = grid[row][col]
                var cellCount = 0
                while (stack.isNotEmpty()) {
                    val (r, c) = stack.removeLast()
                    cellCount++
                    peak = max(peak, grid[r][c])
                    minR = min(minR, r); maxR = max(maxR, r)
                    minC = min(minC, c); maxC = max(maxC, c)
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val nr = r + dr; val nc = c + dc
                            if (nr in grid.indices && nc in grid[0].indices &&
                                flagged[nr][nc] && !visited[nr][nc]
                            ) {
                                visited[nr][nc] = true
                                stack.addLast(nr to nc)
                            }
                        }
                    }
                }
                val width = (maxC - minC + 1)
                val height = (maxR - minR + 1)
                val boundingArea = width * height
                val compactness = if (boundingArea == 0) 0f else cellCount.toFloat() / boundingArea
                val neighborhood = neighborhoodAverage(grid, (minR + maxR) / 2, (minC + maxC) / 2)
                results += Candidate(minC, minR, maxC, maxR, peak, peak - neighborhood, compactness)
            }
        }
        return results
    }

    private fun scoreCandidate(c: Candidate): Int {
        var score = 0
        // Brighter peak -> stronger glint signal.
        score += ((c.peakBrightness - BRIGHTNESS_THRESHOLD).coerceAtLeast(0)) * 2
        // Higher local contrast -> more likely a genuine hot-spot vs. ambient glare.
        score += (c.contrast - CONTRAST_THRESHOLD).coerceAtLeast(0)
        // Small, compact (roughly circular/square) regions score higher than large diffuse patches,
        // since real lens glints are small relative to the frame.
        score += (c.compactness * 20).toInt()
        val regionCells = (c.gridRight - c.gridLeft + 1) * (c.gridBottom - c.gridTop + 1)
        if (regionCells > 30) score -= 25 // too large to plausibly be a lens glint
        return score.coerceIn(0, 100)
    }

    private fun describeRegion(left: Float, top: Float, right: Float, bottom: Float): String {
        val cx = (left + right) / 2
        val cy = (top + bottom) / 2
        val horizontal = when {
            cx < 0.34f -> "left"
            cx > 0.66f -> "right"
            else -> "center"
        }
        val vertical = when {
            cy < 0.34f -> "upper"
            cy > 0.66f -> "lower"
            else -> "middle"
        }
        return "$vertical-$horizontal area of frame"
    }
}
