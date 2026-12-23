package com.example.alarm

import com.example.data.ChallengeDifficulty
import kotlin.random.Random

data class MathProblem(
    val expression: String,
    val answer: Int
)

object ChallengeGenerators {

    val UZBEK_MORNING_PHRASES = listOf(
        "Bugun mening eng yaxshi kunim",
        "Harakatda baraka bor",
        "Muvaffaqiyat erta turishdan boshlanadi",
        "Har tong yangi imkoniyat",
        "Sabr va mehnat hamma narsani yengadi",
        "Bugun unumli kun bo'ladi"
    )

    // Friendlier morning arithmetic so users can solve mentally when waking up
    fun generateMathProblem(difficulty: ChallengeDifficulty, random: Random = Random.Default): MathProblem {
        return when (difficulty) {
            ChallengeDifficulty.EASY -> {
                if (random.nextBoolean()) {
                    val a = random.nextInt(3, 18)
                    val b = random.nextInt(2, 12)
                    MathProblem("$a + $b = ?", a + b)
                } else {
                    val a = random.nextInt(10, 26)
                    val b = random.nextInt(2, 9)
                    MathProblem("$a − $b = ?", a - b)
                }
            }

            ChallengeDifficulty.MEDIUM -> {
                when (random.nextInt(3)) {
                    0 -> {
                        val a = random.nextInt(11, 29)
                        val b = random.nextInt(5, 18)
                        MathProblem("$a + $b = ?", a + b)
                    }
                    1 -> {
                        val a = random.nextInt(20, 46)
                        val b = random.nextInt(5, 16)
                        MathProblem("$a − $b = ?", a - b)
                    }
                    else -> {
                        val a = random.nextInt(3, 9)
                        val b = random.nextInt(2, 6)
                        MathProblem("$a × $b = ?", a * b)
                    }
                }
            }

            ChallengeDifficulty.HARD -> {
                when (random.nextInt(3)) {
                    0 -> {
                        val a = random.nextInt(4, 10)
                        val b = random.nextInt(3, 7)
                        val c = random.nextInt(2, 10)
                        MathProblem("$a × $b + $c = ?", a * b + c)
                    }
                    1 -> {
                        val a = random.nextInt(25, 58)
                        val b = random.nextInt(11, 24)
                        MathProblem("$a − $b = ?", a - b)
                    }
                    else -> {
                        val a = random.nextInt(5, 10)
                        val b = random.nextInt(4, 8)
                        MathProblem("$a × $b = ?", a * b)
                    }
                }
            }
        }
    }

    fun pickPhrase(exclude: String? = null, random: Random = Random.Default): String {
        val pool = UZBEK_MORNING_PHRASES.filter { it != exclude }
        return pool[random.nextInt(pool.size)]
    }

    fun generateMemoryPattern(roundLength: Int, gridSize: Int = 9, random: Random = Random.Default): List<Int> {
        val result = mutableListOf<Int>()
        repeat(roundLength) {
            var next = random.nextInt(gridSize)
            if (result.isNotEmpty() && result.last() == next && gridSize > 1) {
                next = (next + random.nextInt(1, gridSize)) % gridSize
            }
            result.add(next)
        }
        return result
    }

    fun sequenceGridCount(difficulty: ChallengeDifficulty): Int = when (difficulty) {
        ChallengeDifficulty.EASY -> 9
        ChallengeDifficulty.MEDIUM -> 9
        ChallengeDifficulty.HARD -> 12
    }
}
