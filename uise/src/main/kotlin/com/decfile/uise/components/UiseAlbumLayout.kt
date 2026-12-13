/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.decfile.uise.components

import androidx.compose.runtime.Immutable
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** The pixel size of one image of an album. A width or height of zero or less means "unknown". */
@Immutable
data class UiseAlbumSize(
    val width: Int,
    val height: Int,
) {
    internal val isKnown: Boolean get() = width > 0 && height > 0

    companion object {
        /** An image whose size is not known yet; it is laid out as a square. */
        val Unknown = UiseAlbumSize(0, 0)
    }
}

/** The place of one image in its album, in the units of [UiseAlbumLayoutOptions]. */
@Immutable
data class UiseAlbumRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

/** The result of [uiseAlbumLayout]: one rectangle per image, in the order of the images, and the size of the album. */
@Immutable
data class UiseAlbumLayout(
    val rects: List<UiseAlbumRect>,
    val width: Int,
    val height: Int,
)

/** Which of the two album algorithms [uiseAlbumLayout] runs. */
enum class UiseAlbumLayoutMode {
    /** Every tile keeps the exact aspect ratio of its image: nothing is cropped or padded. */
    Wide,

    /**
     * Fixed templates for one to four images and a search over rows for more. Extreme aspect ratios are
     * clamped, so the image is meant to cover its tile and be cropped at the centre.
     */
    Presets,
}

/**
 * Tunables of [UiseAlbumLayoutMode.Presets]. Ratios and thresholds are in thousandths (1000 = 1.0), as the
 * arithmetic of this mode is integer; cell minimums are thousandths of the width budget.
 *
 * Keep `minRatio < narrowThreshold < wideThreshold < maxRatio`, so that clamping a ratio never changes the class
 * of an image, and `weightOver > weightMinCell > weightAspect + weightEven + weightCrop`, so that the hard
 * constraints are never outbid by the aesthetic ones.
 */
@Immutable
data class UiseAlbumPresetConfig(
    val minRatio: Int = 600,
    val maxRatio: Int = 1700,
    val narrowThreshold: Int = 800,
    val wideThreshold: Int = 1200,
    val similarThreshold: Int = 200,
    val stackAverage: Int = 1400,
    val minCellWidth: Int = 150,
    val minCellHeight: Int = 100,
    val maxRows: Int = 4,
    val maxPerRow: Int = 4,
    val targetAspect: Int = 1400,
    val weightAspect: Int = 1000,
    val weightEven: Int = 600,
    val weightCrop: Int = 400,
    val weightMinCell: Int = 4000,
    val weightOver: Int = 8000,
)

/**
 * The bounds of an album. All lengths are in one unit of the caller's choice.
 *
 * @property maxWidth the album is never wider than this, and it prefers to use all of it.
 * @property maxHeight the album is never taller than this.
 * @property minTile a soft floor on the short side of a tile, defended by the cost of a structure.
 * @property shrinkFloor the short side an album of small images is never shrunk below; 0 means [minTile].
 * @property spacing the gap between neighbouring tiles.
 * @property devicePixelRatio image pixels per layout unit. It only decides which images are small: they are
 *   steered into smaller tiles, and an album of nothing but small images is shrunk. 0 switches both off.
 */
@Immutable
data class UiseAlbumLayoutOptions(
    val mode: UiseAlbumLayoutMode = UiseAlbumLayoutMode.Wide,
    val presets: UiseAlbumPresetConfig = UiseAlbumPresetConfig(),
    val maxWidth: Int = 420,
    val maxHeight: Int = 420,
    val minTile: Int = 60,
    val shrinkFloor: Int = 0,
    val spacing: Int = 2,
    val devicePixelRatio: Double = 1.0,
)

/**
 * Computes the tiles of an image album from the sizes of the images.
 *
 * In both modes:
 * - the tiles fill the album and do not overlap; every seam is exactly [UiseAlbumLayoutOptions.spacing] wide;
 * - both budgets hold;
 * - the order is kept: for any `i < j`, tile `j` is entirely to the right of tile `i` or entirely below it;
 * - the same input always gives the same result.
 *
 * [UiseAlbumLayoutMode.Wide] also gives every tile the aspect ratio of its image, to within one unit per side.
 * It builds the album as a tree of side by side and stacked splits and picks the tree with the lowest cost: no
 * tile under [UiseAlbumLayoutOptions.minTile], the width budget used, a large area, tiles of balanced area (a
 * small image gets a smaller one), and simple rows and columns before nested ones.
 *
 * An album in which every known image would be shown larger than it is gets shrunk as a whole, down to
 * [UiseAlbumLayoutOptions.shrinkFloor].
 */
fun uiseAlbumLayout(
    sizes: List<UiseAlbumSize>,
    options: UiseAlbumLayoutOptions = UiseAlbumLayoutOptions(),
): UiseAlbumLayout {
    if (sizes.isEmpty()) return UiseAlbumLayout(emptyList(), 0, 0)
    return when (options.mode) {
        UiseAlbumLayoutMode.Wide -> wideAlbumLayout(sizes, options)
        UiseAlbumLayoutMode.Presets -> presetAlbumLayout(sizes, options)
    }
}

/** Rounds half away from zero. `kotlin.math.round` rounds half to even, which would move tile edges. */
internal fun roundHalfAway(value: Double): Int = if (value >= 0.0) (value + 0.5).toInt() else (value - 0.5).toInt()

// The weights of the cost of a Wide album. All terms are dimensionless (differences of natural logarithms), so
// a weight of 1 means that a factor of e in that term costs as much as a factor of e in tile area imbalance.

/** Variance of ln(tile area / target area) over the tiles. */
private const val WEIGHT_BALANCE = 0.7

/** Share of tiles nested two or more changes of orientation deep. */
private const val WEIGHT_NESTING = 0.3

/** ln(width budget / album width). */
private const val WEIGHT_WIDTH_SHORTFALL = 3.0

/** ln(area of the budget box / album area). */
private const val WEIGHT_AREA_USE = 0.6

/** Mean ln(tile width / natural width) of the images shown larger than they are. */
private const val WEIGHT_UPSCALE = 0.5

/** Sum of ln(minTile / short side) over the tiles under the minimum. */
private const val WEIGHT_UNDER_MIN = 4.0

// The bounds of the search.

/** Candidates of one run of images are kept one per bucket of this width of ln(aspect ratio). */
private const val ASPECT_BUCKET_WIDTH = 0.06
private const val MIN_CANDIDATES_PER_RUN = 4
private const val MAX_CANDIDATES_PER_RUN = 32

/** Combinations of two candidates the search may try in all; it sets the cap per run from the image count. */
private const val COMBINATION_BUDGET = 60000.0

private const val EPSILON = 1e-6

private enum class Orientation {
    Leaf,
    SideBySide,
    Stacked,
}

/**
 * One candidate structure for a run of consecutive images. Every node of a split tree satisfies
 * `W = alpha * H + beta`, with `beta` carrying the seams exactly.
 *
 * [s1] and [s2] are the sums of `d` and `d * d` over the leaves, `d = ln(area / target area)`, with the node
 * scaled to height 1, so that the variance is known at every node without visiting its leaves.
 */
private class Candidate(
    val orientation: Orientation,
    val split: Int,
    val left: Int,
    val right: Int,
    val leaves: Int,
) {
    var alpha = 1.0
    var beta = 0.0
    var logAlpha = 0.0
    var s1 = 0.0
    var s2 = 0.0

    // Leaves by the number of changes of orientation on the way down from this node.
    var count0 = 0
    var count1 = 0
    var countDeep = 0
    var nesting = 0

    var partial = 0.0
}

private class Frame(
    val x: Double,
    val y: Double,
    val w: Double,
    val h: Double,
)

private class Fit(
    val root: Int,
    val width: Int,
    val height: Int,
    val tiles: Array<Frame>,
)

private class WideAlbum(
    private val sizes: List<UiseAlbumSize>,
    private val options: UiseAlbumLayoutOptions,
) {
    private val n = sizes.size
    private val seam = options.spacing.toDouble()
    private val limit = candidateLimit(n)

    /** Candidates of the run `i..j` at index `i * n + j`. */
    private val table = Array(n * n) { emptyList<Candidate>() }

    private fun at(
        i: Int,
        j: Int,
    ): List<Candidate> = table[i * n + j]

    private fun candidateLimit(count: Int): Int {
        // The search visits C(count + 1, 3) splits, and each costs 2 * k * k combinations.
        val triples = count.toDouble() * (count + 1.0) * (count - 1.0) / 6.0
        if (triples <= 0) return MAX_CANDIDATES_PER_RUN
        val k = floor(sqrt(COMBINATION_BUDGET / (2.0 * triples))).toInt()
        return k.coerceIn(MIN_CANDIDATES_PER_RUN, MAX_CANDIDATES_PER_RUN)
    }

    /**
     * The area each tile is measured against: an equal share of the box for a photograph, the image's own area
     * (at least a square of `minTile`) for a small image.
     */
    private fun targetAreas(): DoubleArray {
        val share = max(1.0, options.maxWidth.toDouble() * options.maxHeight / max(n, 2))
        val floorArea = options.minTile.toDouble() * options.minTile
        val targets = DoubleArray(n) { share }
        if (options.devicePixelRatio <= 0) return targets
        for (i in 0 until n) {
            val size = sizes[i]
            if (!size.isKnown) continue
            val natural = (size.width / options.devicePixelRatio) * (size.height / options.devicePixelRatio)
            targets[i] = min(share, max(floorArea, natural))
        }
        return targets
    }

    private fun leaf(
        size: UiseAlbumSize,
        target: Double,
    ): Candidate =
        Candidate(Orientation.Leaf, -1, -1, -1, 1).also {
            it.alpha = if (size.isKnown) size.width.toDouble() / size.height else 1.0
            it.logAlpha = ln(it.alpha)
            // The area of a leaf of height 1 is its aspect ratio.
            val d = ln(it.alpha / target)
            it.s1 = d
            it.s2 = d * d
            it.count0 = 1
        }

    // The combinations of one run are kept in flat arrays: only the few that survive the pruning become a
    // Candidate. Every floating-point operation is the same, in the same order, as in uise-desktop.
    private var capacity = 0
    private var alphas = DoubleArray(0)
    private var betas = DoubleArray(0)
    private var logAlphas = DoubleArray(0)
    private var sums1 = DoubleArray(0)
    private var sums2 = DoubleArray(0)
    private var partials = DoubleArray(0)
    private var stacked = BooleanArray(0)
    private var splits = IntArray(0)
    private var lefts = IntArray(0)
    private var rights = IntArray(0)
    private var counts0 = IntArray(0)
    private var counts1 = IntArray(0)
    private var countsDeep = IntArray(0)
    private var nestings = IntArray(0)
    private var buckets = IntArray(0)
    private var bestOfBucket = IntArray(0)
    private var picked = IntArray(0)

    private fun reserve(size: Int) {
        if (size <= capacity) return
        capacity = size
        alphas = DoubleArray(size)
        betas = DoubleArray(size)
        logAlphas = DoubleArray(size)
        sums1 = DoubleArray(size)
        sums2 = DoubleArray(size)
        partials = DoubleArray(size)
        stacked = BooleanArray(size)
        splits = IntArray(size)
        lefts = IntArray(size)
        rights = IntArray(size)
        counts0 = IntArray(size)
        counts1 = IntArray(size)
        countsDeep = IntArray(size)
        nestings = IntArray(size)
        buckets = IntArray(size)
        picked = IntArray(size)
    }

    /** Adds the leaves of [child] by their depth below a parent of the given orientation to combination [slot]. */
    private fun accumulateNesting(
        slot: Int,
        parentStacked: Boolean,
        child: Candidate,
    ) {
        var c0 = child.count0
        var c1 = child.count1
        var deep = child.countDeep
        var nesting = child.nesting
        val childStacked = child.orientation == Orientation.Stacked
        if (child.orientation != Orientation.Leaf && childStacked != parentStacked) {
            // Every leaf of this child moves one level down.
            nesting += c1 + deep
            deep += c1
            c1 = c0
            c0 = 0
        }
        counts0[slot] += c0
        counts1[slot] += c1
        countsDeep[slot] += deep
        nestings[slot] += nesting
    }

    /** Writes the combination of [left] and [right] into [slot]. */
    private fun combine(
        slot: Int,
        left: Candidate,
        right: Candidate,
        isStacked: Boolean,
        split: Int,
        leftIndex: Int,
        rightIndex: Int,
    ) {
        val alpha: Double
        val logAlpha: Double
        var s1: Double
        var s2: Double
        if (!isStacked) {
            // A shared height: the widths add, plus one seam. The statistics of the children do not change.
            alpha = left.alpha + right.alpha
            betas[slot] = left.beta + right.beta + seam
            logAlpha = ln(alpha)
            s1 = left.s1 + right.s1
            s2 = left.s2 + right.s2
        } else {
            // A shared width W: H = (W - bT) / aT + (W - bB) / aB + s, solved for W = alpha * H + beta.
            alpha = 1.0 / (1.0 / left.alpha + 1.0 / right.alpha)
            betas[slot] = alpha * (left.beta / left.alpha + right.beta / right.alpha - seam)
            logAlpha = ln(alpha)
            // At parent height 1 a child's height is alpha / child alpha, which scales each of its leaf areas by
            // that squared: a constant shift of every d in the child.
            s1 = 0.0
            s2 = 0.0
            var delta = 2.0 * (logAlpha - left.logAlpha)
            s1 += left.s1 + left.leaves * delta
            s2 += left.s2 + 2.0 * delta * left.s1 + left.leaves * delta * delta
            delta = 2.0 * (logAlpha - right.logAlpha)
            s1 += right.s1 + right.leaves * delta
            s2 += right.s2 + 2.0 * delta * right.s1 + right.leaves * delta * delta
        }
        alphas[slot] = alpha
        logAlphas[slot] = logAlpha
        sums1[slot] = s1
        sums2[slot] = s2
        stacked[slot] = isStacked
        splits[slot] = split
        lefts[slot] = leftIndex
        rights[slot] = rightIndex
        counts0[slot] = 0
        counts1[slot] = 0
        countsDeep[slot] = 0
        nestings[slot] = 0
        accumulateNesting(slot, isStacked, left)
        accumulateNesting(slot, isStacked, right)

        val leaves = left.leaves + right.leaves
        val mean = s1 / leaves
        val variance = max(0.0, s2 / leaves - mean * mean)
        partials[slot] = WEIGHT_BALANCE * variance + WEIGHT_NESTING * nestings[slot].toDouble() / n
        buckets[slot] = roundHalfAway(logAlpha / ASPECT_BUCKET_WIDTH)
    }

    /**
     * Keeps the best combination of each aspect bucket, as a parent needs a choice of shapes far more than
     * several near-identical ones, and then the best [limit] of those, by partial cost.
     *
     * This is uise-desktop's stable sort by (bucket, partial cost), first of each bucket, then a stable sort by
     * partial cost: a tie goes to the earlier combination, and then to the lower bucket.
     */
    private fun prune(
        count: Int,
        leaves: Int,
    ): List<Candidate> {
        var lowest = Int.MAX_VALUE
        var highest = Int.MIN_VALUE
        for (slot in 0 until count) {
            lowest = min(lowest, buckets[slot])
            highest = max(highest, buckets[slot])
        }
        val range = highest - lowest + 1
        if (bestOfBucket.size < range) bestOfBucket = IntArray(range)
        bestOfBucket.fill(-1, 0, range)
        for (slot in 0 until count) {
            val b = buckets[slot] - lowest
            val best = bestOfBucket[b]
            if (best < 0 || partials[slot] < partials[best]) bestOfBucket[b] = slot
        }

        // In bucket order, then a stable insertion sort by partial cost.
        var size = 0
        for (b in 0 until range) {
            val slot = bestOfBucket[b]
            if (slot < 0) continue
            var at = size++
            while (at > 0 && partials[slot] < partials[picked[at - 1]]) {
                picked[at] = picked[at - 1]
                at--
            }
            picked[at] = slot
        }

        return List(min(size, limit)) { index ->
            val slot = picked[index]
            Candidate(
                if (stacked[slot]) Orientation.Stacked else Orientation.SideBySide,
                splits[slot],
                lefts[slot],
                rights[slot],
                leaves,
            ).also {
                it.alpha = alphas[slot]
                it.beta = betas[slot]
                it.logAlpha = logAlphas[slot]
                it.s1 = sums1[slot]
                it.s2 = sums2[slot]
                it.count0 = counts0[slot]
                it.count1 = counts1[slot]
                it.countDeep = countsDeep[slot]
                it.nesting = nestings[slot]
                it.partial = partials[slot]
            }
        }
    }

    private fun build() {
        val targets = targetAreas()
        for (i in 0 until n) table[i * n + i] = listOf(leaf(sizes[i], targets[i]))

        for (length in 2..n) {
            for (i in 0..n - length) {
                val j = i + length - 1
                var count = 0
                for (k in i until j) count += 2 * at(i, k).size * at(k + 1, j).size
                reserve(count)

                var slot = 0
                for (k in i until j) {
                    val lefts = at(i, k)
                    val rights = at(k + 1, j)
                    for (l in lefts.indices) {
                        for (r in rights.indices) {
                            combine(slot++, lefts[l], rights[r], false, k, l, r)
                            combine(slot++, lefts[l], rights[r], true, k, l, r)
                        }
                    }
                }
                table[i * n + j] = prune(count, length)
            }
        }
    }

    private fun place(
        i: Int,
        j: Int,
        index: Int,
        x: Double,
        y: Double,
        w: Double,
        h: Double,
        out: Array<Frame>,
    ) {
        val c = at(i, j)[index]
        if (c.orientation == Orientation.Leaf) {
            out[i] = Frame(x, y, w, h)
            return
        }
        val k = c.split
        val left = at(i, k)[c.left]
        val right = at(k + 1, j)[c.right]

        // The node's own size comes from a rounded parent, so it misses alpha * h + beta by up to half a unit.
        // Sharing the extent in proportion to what each child asks for spreads that error.
        if (c.orientation == Orientation.SideBySide) {
            val askLeft = max(EPSILON, left.alpha * h + left.beta)
            val askRight = max(EPSILON, right.alpha * h + right.beta)
            val available = max(EPSILON, w - seam)
            val widthLeft = available * askLeft / (askLeft + askRight)
            place(i, k, c.left, x, y, widthLeft, h, out)
            place(k + 1, j, c.right, x + widthLeft + seam, y, available - widthLeft, h, out)
        } else {
            val askTop = max(EPSILON, (w - left.beta) / left.alpha)
            val askBottom = max(EPSILON, (w - right.beta) / right.alpha)
            val available = max(EPSILON, h - seam)
            val heightTop = available * askTop / (askTop + askBottom)
            place(i, k, c.left, x, y, w, heightTop, out)
            place(k + 1, j, c.right, x, y + heightTop + seam, w, available - heightTop, out)
        }
    }

    /** Fits a root candidate into the box: as wide as it allows, unless the height budget binds first. */
    private fun fit(index: Int): Fit {
        val root = at(0, n - 1)[index]
        var h = options.maxHeight.toDouble()
        if (root.alpha > 0) h = min(h, (options.maxWidth.toDouble() - root.beta) / root.alpha)
        h = max(h, 1.0)
        val width = max(1, roundHalfAway(root.alpha * h + root.beta))
        val height = max(1, roundHalfAway(h))
        return Fit(index, width, height, tiles(index, width, height))
    }

    private fun tiles(
        index: Int,
        width: Int,
        height: Int,
    ): Array<Frame> {
        val tiles = Array(n) { EMPTY_FRAME }
        place(0, n - 1, index, 0.0, 0.0, width.toDouble(), height.toDouble(), tiles)
        return tiles
    }

    private fun cost(fit: Fit): Double {
        var cost = at(0, n - 1)[fit.root].partial

        val maxWidth = options.maxWidth.toDouble()
        val maxHeight = options.maxHeight.toDouble()
        cost += WEIGHT_WIDTH_SHORTFALL * max(0.0, ln(maxWidth / fit.width))
        cost += WEIGHT_AREA_USE * max(0.0, ln((maxWidth * maxHeight) / (fit.width.toDouble() * fit.height)))

        if (options.devicePixelRatio > 0) {
            var upscale = 0.0
            var known = 0
            for (i in 0 until n) {
                val size = sizes[i]
                if (!size.isKnown) continue
                val naturalWidth = size.width / options.devicePixelRatio
                upscale += max(0.0, ln(fit.tiles[i].w / naturalWidth))
                known++
            }
            if (known > 0) cost += WEIGHT_UPSCALE * upscale / n
        }

        var underMin = 0.0
        val minTile = options.minTile.toDouble()
        for (tile in fit.tiles) {
            val shortSide = max(EPSILON, min(tile.w, tile.h))
            if (shortSide < minTile) underMin += ln(minTile / shortSide)
        }
        return cost + WEIGHT_UNDER_MIN * underMin
    }

    private fun cheapestFit(): Fit {
        var best = fit(0)
        var bestCost = cost(best)
        for (index in 1 until at(0, n - 1).size) {
            val candidate = fit(index)
            val candidateCost = cost(candidate)
            if (candidateCost < bestCost) {
                best = candidate
                bestCost = candidateCost
            }
        }
        return best
    }

    /** Shrinks an album of nothing but small images towards their natural size. */
    private fun shrink(fit: Fit): Fit {
        if (options.devicePixelRatio <= 0) return fit

        // The least enlarged known image decides: if even that one is shown larger than it is, the whole album
        // is thumbnails and may come down to its natural scale.
        var factor = 0.0
        var anyKnown = false
        for (i in 0 until n) {
            val size = sizes[i]
            if (!size.isKnown) continue
            val naturalWidth = size.width / options.devicePixelRatio
            factor = max(factor, naturalWidth / max(EPSILON, fit.tiles[i].w))
            anyKnown = true
        }
        if (!anyKnown || factor >= 1.0) return fit

        // Never below the floor on the short side of any tile.
        val floorSide = (if (options.shrinkFloor > 0) options.shrinkFloor else options.minTile).toDouble()
        var lowest = 0.0
        for (tile in fit.tiles) lowest = max(lowest, floorSide / max(EPSILON, min(tile.w, tile.h)))
        factor = min(1.0, max(factor, lowest))
        if (factor >= 1.0) return fit

        val root = at(0, n - 1)[fit.root]
        val height = max(1, roundHalfAway(factor * fit.height))
        val width = max(1, roundHalfAway(root.alpha * height + root.beta))
        return Fit(fit.root, width, height, tiles(fit.root, width, height))
    }

    fun layout(): UiseAlbumLayout {
        build()
        val fit = shrink(cheapestFit())

        // Round edges, not sizes, so that every seam stays exactly as wide as the spacing.
        var totalWidth = 0
        var totalHeight = 0
        val rects =
            fit.tiles.map { tile ->
                val x0 = roundHalfAway(tile.x)
                val y0 = roundHalfAway(tile.y)
                val x1 = max(x0 + 1, roundHalfAway(tile.x + tile.w))
                val y1 = max(y0 + 1, roundHalfAway(tile.y + tile.h))
                totalWidth = max(totalWidth, x1)
                totalHeight = max(totalHeight, y1)
                UiseAlbumRect(x0, y0, x1 - x0, y1 - y0)
            }
        return UiseAlbumLayout(rects, totalWidth, totalHeight)
    }

    private companion object {
        val EMPTY_FRAME = Frame(0.0, 0.0, 0.0, 0.0)
    }
}

internal fun wideAlbumLayout(
    sizes: List<UiseAlbumSize>,
    options: UiseAlbumLayoutOptions,
): UiseAlbumLayout =
    WideAlbum(
        sizes,
        options.copy(
            maxWidth = max(1, options.maxWidth),
            maxHeight = max(1, options.maxHeight),
            minTile = max(1, options.minTile),
            spacing = max(0, options.spacing),
        ),
    ).layout()
