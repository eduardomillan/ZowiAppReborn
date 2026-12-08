package edu.millanet.zowi.cli.adapters

import edu.millanet.zowi.api.GameController
import edu.millanet.zowi.api.KeyValueStore
import edu.millanet.zowi.api.RankingController
import edu.millanet.zowi.models.RankingEntry
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.reactivex.Single

class CliRankingController(
    private val store: KeyValueStore,
    private val gson: Gson = Gson()
) : RankingController {

    override fun getRanking(gameId: GameController.GAME_ID): Single<ArrayList<RankingEntry>> {
        return Single.fromCallable {
            val json = store.getString("${gameId}_ranking", null)
            if (json != null) {
                val type = object : TypeToken<ArrayList<RankingEntry>>() {}.type
                gson.fromJson<ArrayList<RankingEntry>>(json, type) ?: arrayListOf()
            } else {
                arrayListOf()
            }
        }
    }

    override fun isScoreInTop10(gameId: GameController.GAME_ID, score: Int): Single<Boolean> {
        return getRanking(gameId).map { ranking ->
            ranking.size < 10 || score > (ranking.lastOrNull()?.points ?: 0)
        }
    }

    override fun resetAllRankings(): Single<Unit> {
        @Suppress("UNCHECKED_CAST")
        return Single.fromCallable {
            GameController.GAME_ID.values().forEach { gameId ->
                store.remove("${gameId}_ranking")
            }
            store.commit()
            Unit
        }
    }

    override fun saveRankingEntry(
        gameId: GameController.GAME_ID,
        entry: RankingEntry
    ): Single<ArrayList<RankingEntry>> {
        return getRanking(gameId).map { ranking ->
            ranking.add(entry)
            ranking.sortByDescending { it.points }
            if (ranking.size > 10) {
                ranking.subList(10, ranking.size).clear()
            }
            store.putString("${gameId}_ranking", gson.toJson(ranking))
            store.commit()
            ranking
        }
    }
}
