package edu.millanet.zowi.models

data class RankingEntry @JvmOverloads constructor(
    @JvmField val points: Int,
    @JvmField val playerName: String,
    @JvmField val timestamp: Long = System.currentTimeMillis() / 1000
) : Comparable<RankingEntry> {

    override fun compareTo(other: RankingEntry): Int {
        return when {
            points < other.points -> -1
            points > other.points -> 1
            else -> 0
        }
    }
}
