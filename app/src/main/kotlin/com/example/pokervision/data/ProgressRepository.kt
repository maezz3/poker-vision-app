package com.example.pokervision.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.TrainerMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import kotlin.math.roundToInt

private val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(name = "poker_progress")

/** Статистика по одной комбинации (только режим «Угадай»). */
data class RankProgress(
    val answered: Int = 0,
    val correct: Int = 0,
) {
    val accuracyPercent: Int get() = if (answered == 0) 0 else (correct * 100f / answered).roundToInt()
}

/** Статистика одного режима-тренажёра. */
data class ModeProgress(
    val answered: Int = 0,
    val correct: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
) {
    val accuracyPercent: Int get() = if (answered == 0) 0 else (correct * 100f / answered).roundToInt()
}

/** Общий прогресс тренажёра: раздельно по режимам и по комбинациям в «Угадай». */
data class ProgressStats(
    val modes: Map<TrainerMode, ModeProgress> = emptyMap(),
    val byRank: Map<HandRank, RankProgress> = emptyMap(),
) {
    fun progress(mode: TrainerMode): ModeProgress = modes[mode] ?: ModeProgress()

    fun rankProgress(rank: HandRank): RankProgress = byRank[rank] ?: RankProgress()

    val totalAnswered: Int
        get() = TrainerMode.entries.sumOf { progress(it).answered }

    val totalCorrect: Int
        get() = TrainerMode.entries.sumOf { progress(it).correct }

    val accuracyPercent: Int
        get() = if (totalAnswered == 0) 0 else (totalCorrect * 100f / totalAnswered).roundToInt()

    /** Лучшая серия среди всех режимов. */
    val bestStreak: Int
        get() = TrainerMode.entries.maxOfOrNull { progress(it).bestStreak } ?: 0
}

/** Запись результатов ответа (используется ViewModel тренажёров, легко подменить в тестах). */
interface ProgressRecorder {
    /**
     * Записывает ответ в статистику режима [mode].
     * [rank] учитывается только для «Угадай» — для разбивки по комбинациям.
     */
    suspend fun recordAnswer(mode: TrainerMode, correct: Boolean, rank: HandRank? = null)
}

/** Чтение прогресса + запись/сброс. */
interface ProgressStore : ProgressRecorder {
    val stats: Flow<ProgressStats>
    suspend fun reset()
}

class ProgressRepository(context: Context) : ProgressStore {
    private val dataStore = context.applicationContext.progressDataStore

    override val stats: Flow<ProgressStats> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::toStats)

    override suspend fun recordAnswer(mode: TrainerMode, correct: Boolean, rank: HandRank?) {
        dataStore.edit { prefs ->
            // Старую общую статистику (до разделения по режимам) переносим в «Угадай».
            if (mode == TrainerMode.GUESS && prefs[modeAnsweredKey(mode)] == null) {
                migrateLegacyGuess(prefs)
            }

            val answered = (prefs[modeAnsweredKey(mode)] ?: 0) + 1
            val correctCount = (prefs[modeCorrectKey(mode)] ?: 0) + if (correct) 1 else 0
            val streak = if (correct) (prefs[modeStreakKey(mode)] ?: 0) + 1 else 0
            val bestStreak = maxOf(prefs[modeBestStreakKey(mode)] ?: 0, streak)

            prefs[modeAnsweredKey(mode)] = answered
            prefs[modeCorrectKey(mode)] = correctCount
            prefs[modeStreakKey(mode)] = streak
            prefs[modeBestStreakKey(mode)] = bestStreak

            if (mode == TrainerMode.GUESS && rank != null) {
                prefs[rankAnsweredKey(rank)] = (prefs[rankAnsweredKey(rank)] ?: 0) + 1
                if (correct) {
                    prefs[rankCorrectKey(rank)] = (prefs[rankCorrectKey(rank)] ?: 0) + 1
                }
            }
        }
    }

    override suspend fun reset() {
        dataStore.edit { it.clear() }
    }

    /** Однократный перенос старых ключей общей статистики в режим «Угадай». */
    private fun migrateLegacyGuess(prefs: MutablePreferences) {
        val guess = TrainerMode.GUESS
        prefs[modeAnsweredKey(guess)] = prefs[KEY_LEGACY_TOTAL] ?: 0
        prefs[modeCorrectKey(guess)] = prefs[KEY_LEGACY_CORRECT] ?: 0
        prefs[modeStreakKey(guess)] = prefs[KEY_LEGACY_STREAK] ?: 0
        prefs[modeBestStreakKey(guess)] = prefs[KEY_LEGACY_BEST_STREAK] ?: 0
        prefs.remove(KEY_LEGACY_TOTAL)
        prefs.remove(KEY_LEGACY_CORRECT)
        prefs.remove(KEY_LEGACY_STREAK)
        prefs.remove(KEY_LEGACY_BEST_STREAK)
    }

    private fun toStats(prefs: Preferences): ProgressStats {
        val modes = TrainerMode.entries.associateWith { mode ->
            // Пока режим «Угадай» не записал новую статистику, читаем старые общие ключи.
            val useLegacy = mode == TrainerMode.GUESS && prefs[modeAnsweredKey(mode)] == null
            fun value(modeKey: Preferences.Key<Int>, legacyKey: Preferences.Key<Int>): Int =
                prefs[modeKey] ?: if (useLegacy) prefs[legacyKey] ?: 0 else 0

            ModeProgress(
                answered = value(modeAnsweredKey(mode), KEY_LEGACY_TOTAL),
                correct = value(modeCorrectKey(mode), KEY_LEGACY_CORRECT),
                currentStreak = value(modeStreakKey(mode), KEY_LEGACY_STREAK),
                bestStreak = value(modeBestStreakKey(mode), KEY_LEGACY_BEST_STREAK),
            )
        }
        val byRank = HandRank.entries.associateWith { rank ->
            RankProgress(
                answered = prefs[rankAnsweredKey(rank)] ?: 0,
                correct = prefs[rankCorrectKey(rank)] ?: 0,
            )
        }
        return ProgressStats(modes = modes, byRank = byRank)
    }

    private companion object {
        val KEY_LEGACY_TOTAL = intPreferencesKey("total_answered")
        val KEY_LEGACY_CORRECT = intPreferencesKey("total_correct")
        val KEY_LEGACY_STREAK = intPreferencesKey("current_streak")
        val KEY_LEGACY_BEST_STREAK = intPreferencesKey("best_streak")

        fun modeAnsweredKey(mode: TrainerMode) =
            intPreferencesKey("mode_${mode.name.lowercase()}_answered")

        fun modeCorrectKey(mode: TrainerMode) =
            intPreferencesKey("mode_${mode.name.lowercase()}_correct")

        fun modeStreakKey(mode: TrainerMode) =
            intPreferencesKey("mode_${mode.name.lowercase()}_streak")

        fun modeBestStreakKey(mode: TrainerMode) =
            intPreferencesKey("mode_${mode.name.lowercase()}_best_streak")

        fun rankAnsweredKey(rank: HandRank) = intPreferencesKey("rank_${rank.name}_answered")
        fun rankCorrectKey(rank: HandRank) = intPreferencesKey("rank_${rank.name}_correct")
    }
}
