package com.example.coptimizer.ml

import kotlin.math.atan
import kotlin.math.exp

/**
 * Simple online linear regression (for targets like brightness percent)
 */
class OnlineLinearRegression(
    private val learningRate: Double = 0.01,
    private val l2: Double = 1e-4
) {
    // weights length determined at first update
    private var weights: DoubleArray? = null

    fun predict(features: DoubleArray): Double {
        val w = weights ?: return 0.0
        var s = 0.0
        for (i in features.indices) s += w.getOrElse(i) { 0.0 } * features[i]
        return s
    }

    fun update(features: DoubleArray, target: Double) {
        if (weights == null) weights = DoubleArray(features.size) { 0.0 }
        val w = weights!!
        val yHat = predict(features)
        val error = yHat - target
        for (i in features.indices) {
            val grad = error * features[i] + l2 * w[i]
            w[i] -= learningRate * grad
        }
    }

    fun getWeights(): DoubleArray = weights ?: DoubleArray(0)
    fun setWeights(newW: DoubleArray) { weights = newW.copyOf() }
}

/**
 * Simple online logistic regression (for binary decisions like Wi‑Fi disable)
 */
class OnlineLogisticRegression(
    private val learningRate: Double = 0.05,
    private val l2: Double = 1e-4
) {
    private var weights: DoubleArray? = null

    private fun sigmoid(z: Double): Double = 1.0 / (1.0 + exp(-z))

    fun predictProb(features: DoubleArray): Double {
        val w = weights ?: return 0.0
        var s = 0.0
        for (i in features.indices) s += w.getOrElse(i) { 0.0 } * features[i]
        return sigmoid(s)
    }

    fun update(features: DoubleArray, label: Int) {
        if (weights == null) weights = DoubleArray(features.size) { 0.0 }
        val w = weights!!
        val p = predictProb(features)
        val error = p - label
        for (i in features.indices) {
            val grad = error * features[i] + l2 * w[i]
            w[i] -= learningRate * grad
        }
    }

    fun getWeights(): DoubleArray = weights ?: DoubleArray(0)
    fun setWeights(newW: DoubleArray) { weights = newW.copyOf() }
}


