package edu.millanet.zowi.cli.adapters

import edu.millanet.zowi.api.AssetProvider
import edu.millanet.zowi.api.KeyValueStore
import edu.millanet.zowi.api.ProjectController
import edu.millanet.zowi.models.Project
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.reactivex.Single

class CliProjectController(
    private val store: KeyValueStore,
    private val assetProvider: AssetProvider,
    private val gson: Gson = Gson()
) : ProjectController {

    override fun blockProjectQuiz(projectId: String): Single<Unit> {
        @Suppress("UNCHECKED_CAST")
        return Single.fromCallable {
            store.putLong("${projectId}_project_quiz_blockade", System.currentTimeMillis())
            store.commit()
            Unit
        }
    }

    override fun getProject(projectId: String): Single<Project> {
        return Single.fromCallable {
            val inputStream = assetProvider.openAsset("projects/$projectId.json")
            val text = inputStream.bufferedReader().readText()
            gson.fromJson(text, Project::class.java)
        }
    }

    override fun getProjectIsCompleted(projectId: String): Single<Boolean> {
        return Single.fromCallable {
            store.getBoolean("${projectId}_project_completeness", false)
        }
    }

    override fun isProjectQuizBlocked(projectId: String): Single<Long> {
        return Single.fromCallable {
            ProjectController.remainingBlockadeMillis(
                store.getLong("${projectId}_project_quiz_blockade", -1L),
                System.currentTimeMillis()
            )
        }
    }

    override fun resetAllProjects(): Single<Unit> {
        @Suppress("UNCHECKED_CAST")
        return Single.fromCallable {
            val all = store.getAll()
            all.keys.filter { it.endsWith("_project_completeness") || it.endsWith("_project_quiz_blockade") }
                .forEach { store.remove(it) }
            store.commit()
            Unit
        }
    }

    override fun setProjectCompleted(projectId: String): Single<Unit> {
        @Suppress("UNCHECKED_CAST")
        return Single.fromCallable {
            store.putBoolean("${projectId}_project_completeness", true)
            store.commit()
            Unit
        }
    }
}
