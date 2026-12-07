package com.bq.zowi.models

data class Project(
    @JvmField val id: String,
    @JvmField val titleResourceId: String,
    @JvmField val learningDescriptionResourceId: String,
    @JvmField val imageResourceId: String,
    @JvmField val projectUrlResourceId: String,
    @JvmField val testQuestions: ArrayList<TestQuestion>,
    @JvmField val achievementId: String,
    @JvmField val projectHex: String? = null
) {
    @JvmField var blockadePendingMillis: Long = 0
    @JvmField var isCompleted: Boolean = false
    @JvmField var isQuizBlocked: Boolean = false

    data class TestQuestion(
        @JvmField val questionResourceId: String,
        @JvmField val answers: ArrayList<TestAnswer>
    )

    data class TestAnswer(
        @JvmField val answerResourceId: String,
        @JvmField val isCorrect: Boolean
    )
}
