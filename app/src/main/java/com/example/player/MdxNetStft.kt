package com.example.player

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-speed iterative Stockham mixed-radix FFT and centered STFT/iSTFT engine compatible with
 * PyTorch `torch.stft(..., n_fft, hop_length, window=hann(periodic=True), center=True)`
 * and UVR MDX-Net tensor layout `[1, 4, dimF, dimT]` (`realL, imagL, realR, imagR`).
 *
 * Precomputes all stage twiddle tables at construction time (zero trigonometric calls and zero
 * heap allocations during inference) and packs stereo L/R into a single complex FFT via
 * conjugate-symmetry packing.
 */
class MixedRadixFft(val size: Int) {

    private class Stage(
        val radix: Int,
        val s: Int,
        val mNext: Int,
        val twRe: FloatArray,
        val twIm: FloatArray,
        val dftRe: FloatArray,
        val dftIm: FloatArray
    )

    private val stages: Array<Stage>
    private val workRe = FloatArray(size)
    private val workIm = FloatArray(size)
    private val invN = 1.0f / size.toFloat()

    init {
        require(size > 0) { "FFT size must be positive" }
        val radices = factorize(size)
        var s = 1
        stages = Array(radices.size) { idx ->
            val r = radices[idx]
            val mNext = size / (r * s)
            val span = r * s
            val twCount = s * (r - 1)
            val twRe = FloatArray(twCount)
            val twIm = FloatArray(twCount)
            val baseAngle = -2.0 * PI / span.toDouble()
            for (k in 0 until s) {
                val kOff = k * (r - 1)
                for (u in 1 until r) {
                    val angle = baseAngle * u * k
                    twRe[kOff + (u - 1)] = cos(angle).toFloat()
                    twIm[kOff + (u - 1)] = sin(angle).toFloat()
                }
            }
            val dftRe: FloatArray
            val dftIm: FloatArray
            if (r > 4) {
                dftRe = FloatArray(r * r)
                dftIm = FloatArray(r * r)
                val rAngle = -2.0 * PI / r.toDouble()
                for (v in 0 until r) {
                    for (u in 0 until r) {
                        val a = rAngle * u * v
                        dftRe[v * r + u] = cos(a).toFloat()
                        dftIm[v * r + u] = sin(a).toFloat()
                    }
                }
            } else {
                dftRe = EMPTY_FLOAT
                dftIm = EMPTY_FLOAT
            }
            Stage(r, s, mNext, twRe, twIm, dftRe, dftIm).also { s *= r }
        }
    }

    fun forward(re: FloatArray, im: FloatArray) {
        require(re.size >= size && im.size >= size)
        if (size <= 1) return
        runStages(re, im)
    }

    fun inverse(re: FloatArray, im: FloatArray) {
        require(re.size >= size && im.size >= size)
        if (size <= 1) return
        for (i in 0 until size) {
            im[i] = -im[i]
        }
        runStages(re, im)
        val inv = invN
        for (i in 0 until size) {
            re[i] *= inv
            im[i] = -im[i] * inv
        }
    }

    private fun runStages(re: FloatArray, im: FloatArray) {
        var inRe = re
        var inIm = im
        var outRe = workRe
        var outIm = workIm

        for (stage in stages) {
            when (stage.radix) {
                2 -> execRadix2(inRe, inIm, outRe, outIm, stage)
                4 -> execRadix4(inRe, inIm, outRe, outIm, stage)
                3 -> execRadix3(inRe, inIm, outRe, outIm, stage)
                else -> execGeneralRadix(inRe, inIm, outRe, outIm, stage)
            }
            val tmpR = inRe
            val tmpI = inIm
            inRe = outRe
            inIm = outIm
            outRe = tmpR
            outIm = tmpI
        }

        if (inRe !== re) {
            System.arraycopy(inRe, 0, re, 0, size)
            System.arraycopy(inIm, 0, im, 0, size)
        }
    }

    private fun execRadix2(
        inRe: FloatArray,
        inIm: FloatArray,
        outRe: FloatArray,
        outIm: FloatArray,
        stage: Stage
    ) {
        val s = stage.s
        val mNext = stage.mNext
        val inStride = mNext * s
        val outStride = 2 * s
        val twRe = stage.twRe
        val twIm = stage.twIm

        if (s == 1) {
            for (q in 0 until mNext) {
                val i0 = q
                val i1 = q + mNext
                val o0 = q * 2
                val a0r = inRe[i0]
                val a0i = inIm[i0]
                val a1r = inRe[i1]
                val a1i = inIm[i1]
                outRe[o0] = a0r + a1r
                outIm[o0] = a0i + a1i
                outRe[o0 + 1] = a0r - a1r
                outIm[o0 + 1] = a0i - a1i
            }
            return
        }

        for (q in 0 until mNext) {
            val inBase = q * s
            val outBase = q * outStride
            for (k in 0 until s) {
                val i0 = inBase + k
                val i1 = i0 + inStride
                val wr = twRe[k]
                val wi = twIm[k]
                val x1r = inRe[i1]
                val x1i = inIm[i1]
                val t1r = x1r * wr - x1i * wi
                val t1i = x1r * wi + x1i * wr
                val a0r = inRe[i0]
                val a0i = inIm[i0]
                val o0 = outBase + k
                val o1 = o0 + s
                outRe[o0] = a0r + t1r
                outIm[o0] = a0i + t1i
                outRe[o1] = a0r - t1r
                outIm[o1] = a0i - t1i
            }
        }
    }

    private fun execRadix4(
        inRe: FloatArray,
        inIm: FloatArray,
        outRe: FloatArray,
        outIm: FloatArray,
        stage: Stage
    ) {
        val s = stage.s
        val mNext = stage.mNext
        val inStride = mNext * s
        val inStride2 = inStride * 2
        val inStride3 = inStride * 3
        val outStride = 4 * s
        val s2 = s * 2
        val s3 = s * 3
        val twRe = stage.twRe
        val twIm = stage.twIm

        if (s == 1) {
            for (q in 0 until mNext) {
                val i0 = q
                val i1 = q + mNext
                val i2 = i1 + mNext
                val i3 = i2 + mNext

                val a0r = inRe[i0]
                val a0i = inIm[i0]
                val a1r = inRe[i1]
                val a1i = inIm[i1]
                val a2r = inRe[i2]
                val a2i = inIm[i2]
                val a3r = inRe[i3]
                val a3i = inIm[i3]

                val t0r = a0r + a2r
                val t0i = a0i + a2i
                val t1r = a0r - a2r
                val t1i = a0i - a2i
                val t2r = a1r + a3r
                val t2i = a1i + a3i
                val t3r = a1r - a3r
                val t3i = a1i - a3i

                val o0 = q * 4
                outRe[o0] = t0r + t2r
                outIm[o0] = t0i + t2i
                outRe[o0 + 1] = t1r + t3i
                outIm[o0 + 1] = t1i - t3r
                outRe[o0 + 2] = t0r - t2r
                outIm[o0 + 2] = t0i - t2i
                outRe[o0 + 3] = t1r - t3i
                outIm[o0 + 3] = t1i + t3r
            }
            return
        }

        for (q in 0 until mNext) {
            val inBase = q * s
            val outBase = q * outStride
            var twIdx = 0
            for (k in 0 until s) {
                val i0 = inBase + k
                val i1 = i0 + inStride
                val i2 = i0 + inStride2
                val i3 = i0 + inStride3

                val w1r = twRe[twIdx]
                val w1i = twIm[twIdx]
                val w2r = twRe[twIdx + 1]
                val w2i = twIm[twIdx + 1]
                val w3r = twRe[twIdx + 2]
                val w3i = twIm[twIdx + 2]
                twIdx += 3

                val a0r = inRe[i0]
                val a0i = inIm[i0]

                val x1r = inRe[i1]
                val x1i = inIm[i1]
                val a1r = x1r * w1r - x1i * w1i
                val a1i = x1r * w1i + x1i * w1r

                val x2r = inRe[i2]
                val x2i = inIm[i2]
                val a2r = x2r * w2r - x2i * w2i
                val a2i = x2r * w2i + x2i * w2r

                val x3r = inRe[i3]
                val x3i = inIm[i3]
                val a3r = x3r * w3r - x3i * w3i
                val a3i = x3r * w3i + x3i * w3r

                val t0r = a0r + a2r
                val t0i = a0i + a2i
                val t1r = a0r - a2r
                val t1i = a0i - a2i
                val t2r = a1r + a3r
                val t2i = a1i + a3i
                val t3r = a1r - a3r
                val t3i = a1i - a3i

                val o0 = outBase + k
                outRe[o0] = t0r + t2r
                outIm[o0] = t0i + t2i
                outRe[o0 + s] = t1r + t3i
                outIm[o0 + s] = t1i - t3r
                outRe[o0 + s2] = t0r - t2r
                outIm[o0 + s2] = t0i - t2i
                outRe[o0 + s3] = t1r - t3i
                outIm[o0 + s3] = t1i + t3r
            }
        }
    }

    private fun execRadix3(
        inRe: FloatArray,
        inIm: FloatArray,
        outRe: FloatArray,
        outIm: FloatArray,
        stage: Stage
    ) {
        val s = stage.s
        val mNext = stage.mNext
        val inStride = mNext * s
        val inStride2 = inStride * 2
        val outStride = 3 * s
        val s2 = s * 2
        val twRe = stage.twRe
        val twIm = stage.twIm

        for (q in 0 until mNext) {
            val inBase = q * s
            val outBase = q * outStride
            var twIdx = 0
            for (k in 0 until s) {
                val i0 = inBase + k
                val i1 = i0 + inStride
                val i2 = i0 + inStride2

                val w1r = twRe[twIdx]
                val w1i = twIm[twIdx]
                val w2r = twRe[twIdx + 1]
                val w2i = twIm[twIdx + 1]
                twIdx += 2

                val a0r = inRe[i0]
                val a0i = inIm[i0]

                val x1r = inRe[i1]
                val x1i = inIm[i1]
                val a1r = x1r * w1r - x1i * w1i
                val a1i = x1r * w1i + x1i * w1r

                val x2r = inRe[i2]
                val x2i = inIm[i2]
                val a2r = x2r * w2r - x2i * w2i
                val a2i = x2r * w2i + x2i * w2r

                val sum12r = a1r + a2r
                val sum12i = a1i + a2i
                val diff12r = a1r - a2r
                val diff12i = a1i - a2i

                val o0 = outBase + k
                outRe[o0] = a0r + sum12r
                outIm[o0] = a0i + sum12i

                val commonR = a0r + COS_120 * sum12r
                val commonI = a0i + COS_120 * sum12i
                val rotR = -SIN_NEG_120 * diff12i
                val rotI = SIN_NEG_120 * diff12r

                outRe[o0 + s] = commonR + rotR
                outIm[o0 + s] = commonI + rotI
                outRe[o0 + s2] = commonR - rotR
                outIm[o0 + s2] = commonI - rotI
            }
        }
    }

    private fun execGeneralRadix(
        inRe: FloatArray,
        inIm: FloatArray,
        outRe: FloatArray,
        outIm: FloatArray,
        stage: Stage
    ) {
        val r = stage.radix
        val s = stage.s
        val mNext = stage.mNext
        val inStride = mNext * s
        val outStride = r * s
        val twRe = stage.twRe
        val twIm = stage.twIm
        val dftRe = stage.dftRe
        val dftIm = stage.dftIm
        val tmpR = FloatArray(r)
        val tmpI = FloatArray(r)

        for (q in 0 until mNext) {
            val inBase = q * s
            val outBase = q * outStride
            for (k in 0 until s) {
                val i0 = inBase + k
                tmpR[0] = inRe[i0]
                tmpI[0] = inIm[i0]
                val kOff = k * (r - 1)
                for (u in 1 until r) {
                    val iu = i0 + u * inStride
                    val wr = twRe[kOff + (u - 1)]
                    val wi = twIm[kOff + (u - 1)]
                    val xr = inRe[iu]
                    val xi = inIm[iu]
                    tmpR[u] = xr * wr - xi * wi
                    tmpI[u] = xr * wi + xi * wr
                }
                for (v in 0 until r) {
                    var sumR = 0f
                    var sumI = 0f
                    val vOff = v * r
                    for (u in 0 until r) {
                        val dr = dftRe[vOff + u]
                        val di = dftIm[vOff + u]
                        val ar = tmpR[u]
                        val ai = tmpI[u]
                        sumR += ar * dr - ai * di
                        sumI += ar * di + ai * dr
                    }
                    val ov = outBase + v * s + k
                    outRe[ov] = sumR
                    outIm[ov] = sumI
                }
            }
        }
    }

    companion object {
        private val EMPTY_FLOAT = FloatArray(0)
        private const val COS_120 = -0.5f
        private const val SIN_NEG_120 = -0.8660254f

        private fun factorize(n: Int): IntArray {
            if (n <= 1) return IntArray(0)
            val list = ArrayList<Int>(16)
            var rem = n
            while (rem % 4 == 0) {
                list.add(4)
                rem /= 4
            }
            if (rem % 2 == 0) {
                list.add(2)
                rem /= 2
            }
            while (rem % 3 == 0) {
                list.add(3)
                rem /= 3
            }
            while (rem % 5 == 0) {
                list.add(5)
                rem /= 5
            }
            var d = 7
            while (d * d <= rem) {
                while (rem % d == 0) {
                    list.add(d)
                    rem /= d
                }
                d += 2
            }
            if (rem > 1) list.add(rem)
            return list.toIntArray()
        }
    }
}

class MdxNetStft(
    val nFft: Int,
    val hopLength: Int,
    val dimF: Int,
    val dimT: Int
) {
    private val fft = MixedRadixFft(nFft)
    private val halfFft = nFft / 2
    private val window = FloatArray(nFft) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i.toDouble() / nFft.toDouble()))).toFloat()
    }
    private val windowSq = FloatArray(nFft) { i ->
        val w = window[i]
        w * w
    }
    private val frameRe = FloatArray(nFft)
    private val frameIm = FloatArray(nFft)

    val numBins = halfFft + 1
    val activeBins = dimF.coerceAtMost(numBins)

    /**
     * Computes STFT over [left] and [right] stereo arrays covering `dimT` frames.
     * Output layout matches `[1, 4, dimF, dimT]`:
     * plane 0 = realL, plane 1 = imagL, plane 2 = realR, plane 3 = imagR.
     */
    fun stftStereoChunk(
        left: FloatArray,
        right: FloatArray,
        startOffset: Int = 0
    ): FloatArray {
        val out = FloatArray(4 * dimF * dimT)
        stftStereoChunkInto(left, right, startOffset, out)
        return out
    }

    /**
     * Zero-allocation stereo STFT packing L + j*R into a single complex FFT per frame.
     */
    fun stftStereoChunkInto(
        left: FloatArray,
        right: FloatArray,
        startOffset: Int = 0,
        outTensor: FloatArray
    ) {
        val planeStride = dimF * dimT
        require(outTensor.size >= 4 * planeStride)
        outTensor.fill(0f, 0, 4 * planeStride)

        val plane1 = planeStride
        val plane2 = 2 * planeStride
        val plane3 = 3 * planeStride

        for (t in 0 until dimT) {
            val frameStart = startOffset + t * hopLength
            for (i in 0 until nFft) {
                val sampleIdx = frameStart + i
                val w = window[i]
                frameRe[i] = if (sampleIdx in left.indices) left[sampleIdx] * w else 0f
                frameIm[i] = if (sampleIdx in right.indices) right[sampleIdx] * w else 0f
            }

            fft.forward(frameRe, frameIm)

            // Bin 0 (DC): purely real for both L and R
            if (activeBins > 0) {
                outTensor[t] = frameRe[0]
                outTensor[plane1 + t] = 0f
                outTensor[plane2 + t] = frameIm[0]
                outTensor[plane3 + t] = 0f
            }

            val interiorBins = minOf(activeBins, halfFft)
            for (f in 1 until interiorBins) {
                val mirror = nFft - f
                val ar = frameRe[f]
                val ai = frameIm[f]
                val br = frameRe[mirror]
                val bi = frameIm[mirror]

                val idx = f * dimT + t
                outTensor[idx] = 0.5f * (ar + br)
                outTensor[plane1 + idx] = 0.5f * (ai - bi)
                outTensor[plane2 + idx] = 0.5f * (ai + bi)
                outTensor[plane3 + idx] = 0.5f * (br - ar)
            }

            // Nyquist bin (if nFft is even and activeBins includes halfFft)
            if (nFft % 2 == 0 && activeBins > halfFft) {
                val idx = halfFft * dimT + t
                outTensor[idx] = frameRe[halfFft]
                outTensor[plane1 + idx] = 0f
                outTensor[plane2 + idx] = frameIm[halfFft]
                outTensor[plane3 + idx] = 0f
            }
        }
    }

    private var cachedNorm: FloatArray? = null

    /**
     * Reconstructs stereo time-domain waveform from `[1, 4, dimF, dimT]` tensor into
     * pre-allocated [outLeft] and [outRight] buffers of length `(dimT - 1) * hopLength + nFft`.
     * Uses 1 complex inverse FFT per frame via conjugate-symmetry packing.
     */
    fun istftStereoChunk(
        tensor: FloatArray,
        outLeft: FloatArray,
        outRight: FloatArray
    ) {
        val outLen = (dimT - 1) * hopLength + nFft
        require(outLeft.size >= outLen && outRight.size >= outLen)
        outLeft.fill(0f, 0, outLen)
        outRight.fill(0f, 0, outLen)

        var norm = cachedNorm
        if (norm == null || norm.size != outLen) {
            norm = FloatArray(outLen)
            for (t in 0 until dimT) {
                val frameStart = t * hopLength
                for (i in 0 until nFft) {
                    norm[frameStart + i] += windowSq[i]
                }
            }
            for (i in 0 until outLen) {
                val d = norm[i]
                norm[i] = if (d > 1e-6f) 1.0f / d else 0f
            }
            cachedNorm = norm
        }

        val planeStride = dimF * dimT
        val plane1 = planeStride
        val plane2 = 2 * planeStride
        val plane3 = 3 * planeStride
        val interiorBins = minOf(activeBins, halfFft)

        for (t in 0 until dimT) {
            val frameStart = t * hopLength
            frameRe.fill(0f)
            frameIm.fill(0f)

            if (activeBins > 0) {
                frameRe[0] = tensor[t]
                frameIm[0] = tensor[plane2 + t]
            }

            for (f in 1 until interiorBins) {
                val idx = f * dimT + t
                val lr = tensor[idx]
                val li = tensor[plane1 + idx]
                val rr = tensor[plane2 + idx]
                val ri = tensor[plane3 + idx]

                frameRe[f] = lr - ri
                frameIm[f] = li + rr

                val mirror = nFft - f
                frameRe[mirror] = lr + ri
                frameIm[mirror] = rr - li
            }

            if (nFft % 2 == 0 && activeBins > halfFft) {
                val idx = halfFft * dimT + t
                frameRe[halfFft] = tensor[idx]
                frameIm[halfFft] = tensor[plane2 + idx]
            }

            fft.inverse(frameRe, frameIm)
            for (i in 0 until nFft) {
                val w = window[i]
                outLeft[frameStart + i] += frameRe[i] * w
                outRight[frameStart + i] += frameIm[i] * w
            }
        }

        for (i in 0 until outLen) {
            val inv = norm[i]
            outLeft[i] *= inv
            outRight[i] *= inv
        }
    }
}
