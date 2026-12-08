package edu.millanet.zowi.models

import com.google.gson.annotations.SerializedName

/**
 * Proyecto de la pestaña "Descubre". Se lee de los JSON de assets/projects, cuyas claves
 * (title, learning_description, test...) no coinciden con los nombres de los campos.
 */
data class Project(
    @JvmField @field:SerializedName("id") val id: String,
    @JvmField @field:SerializedName("title") val titleResourceId: String,
    @JvmField @field:SerializedName("learning_description") val learningDescriptionResourceId: String,
    @JvmField @field:SerializedName("image") val imageResourceId: String,
    @JvmField @field:SerializedName("project_url") val projectUrlResourceId: String,
    @JvmField @field:SerializedName("test") val testQuestions: ArrayList<TestQuestion>,
    @JvmField @field:SerializedName("achievement") val achievementId: String,
    // "" (o ausente) = el proyecto no reprograma el robot
    @JvmField @field:SerializedName("project_hex") val projectHex: String? = null
) {
    @JvmField var blockadePendingMillis: Long = 0
    @JvmField var isCompleted: Boolean = false
    @JvmField var isQuizBlocked: Boolean = false

    data class TestQuestion(
        @JvmField @field:SerializedName("question") val questionResourceId: String,
        @JvmField @field:SerializedName("answers") val answers: ArrayList<TestAnswer>
    )

    data class TestAnswer(
        @JvmField @field:SerializedName("answer") val answerResourceId: String,
        @JvmField @field:SerializedName("is_correct") val isCorrect: Boolean
    )
}
