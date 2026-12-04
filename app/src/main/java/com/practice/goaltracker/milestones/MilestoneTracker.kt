package com.practice.goaltracker.milestones

import android.content.Context
import android.util.Log
import com.practice.goaltracker.R
import com.practice.goaltracker.data.local.GoalDatabase
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.ui.home.money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** How the confetti behaves for one celebration. */
enum class CelebrationEffect { Burst, Cannons, Sparkles, Coins }

/** What the round badge on the card shows. */
enum class CelebrationBadge { Coins, Jar, Ring, Reached }

/** Which short sound plays. */
enum class CelebrationSound { Small, Progress, Done }

/** One celebration popup, ready to draw. */
data class Celebration(
    val key: String,
    val effect: CelebrationEffect,
    val badge: CelebrationBadge,
    val sound: CelebrationSound,
    val title: String,
    val message: String,
    val button: String,
    /** Rank among celebrations that happen at the same moment: the highest one is shown. */
    val rank: Int,
    /** 0f..1f for the ring badge. */
    val ring: Float = 0f,
    /** Jar tint name for the jar badge. */
    val tint: String = "Sage",
)

/** The milestone steps. Pure lists, so they are easy to change in later updates. */
object Milestones {
    val DEPOSIT_STEPS = listOf(1, 5, 10, 25, 50, 100, 200, 365, 500, 750, 1000)
    val GOAL_STEPS = listOf(1, 3, 5, 10, 20, 30, 40, 50)
    val PROGRESS_STEPS = listOf(25, 50, 75, 90, 100)

    /** Deposit steps reached with [count] deposits: the list, then every 500 after 1000. */
    fun depositSteps(count: Int): List<Int> =
        DEPOSIT_STEPS.filter { it <= count } + (1500..count step 500).toList()

    /** Key of the "Goal reached" popup for one goal. */
    fun reachedKey(goalId: String) = "goal:$goalId:p100"

    /** Key of the "new goal" popup for one goal. */
    fun newGoalKey(goalId: String) = "new:$goalId"
}

/**
 * Decides when a milestone popup shows. Each milestone shows once: its key is stored for good,
 * so deleting an entry and adding it again never shows it twice. On the first run (a fresh
 * install or the update that adds this) everything already reached is stored silently.
 */
class MilestoneTracker(
    context: Context,
    private val database: GoalDatabase,
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    private val _pending = MutableStateFlow<Celebration?>(null)

    /** The celebration to show now, or null. */
    val pending: StateFlow<Celebration?> = _pending.asStateFlow()

    /** Deposits counted at the last check, so the next one can be foreseen without the database. */
    @Volatile
    private var depositsSeen = -1

    /** True when the next deposit will be a deposit-count milestone that has not shown yet. */
    fun nextDepositIsMilestone(): Boolean {
        val next = depositsSeen + 1
        if (depositsSeen < 0 || next !in Milestones.depositSteps(next)) return false
        return "deposits:$next" !in prefs.getStringSet(KEY_SHOWN, emptySet()).orEmpty()
    }

    /** Stores what is already reached without showing it. Call once at app start. */
    suspend fun baseline() = mutex.withLock { baselineLocked() }

    /**
     * Looks for new milestones (after money is added or a goal is created) and shows the biggest.
     * Keys in [force] show even if they were stored before: a goal that was just reached or just
     * created is a real moment, so its popup never depends on what an older version stored.
     */
    suspend fun check(force: Set<String> = emptySet()) = mutex.withLock {
        try {
            checkLocked(force)
        } finally {
            // Nothing to celebrate: the coin sounds (quieted when Save was tapped) come back.
            if (_pending.value == null) com.practice.goaltracker.ui.components.CelebrationGate.active = false
        }
    }

    private suspend fun checkLocked(force: Set<String>) {
        if (baselineLocked() && force.isEmpty()) return
        val all = achieved()
        val shown = prefs.getStringSet(KEY_SHOWN, emptySet()).orEmpty()
        val fresh = all.filter { it.key !in shown || it.key in force }
        Log.d(TAG, "check: ${all.size} reached, new = ${fresh.map { it.key }}, forced = $force")
        if (fresh.isEmpty()) return
        prefs.edit().putStringSet(KEY_SHOWN, shown + fresh.map { it.key }).apply()
        com.practice.goaltracker.ui.components.CelebrationGate.active = true
        _pending.value = fresh.maxByOrNull { it.rank }
    }

    fun dismiss() {
        _pending.value = null
        // Keep the coins quiet a moment longer, in case the jar is still dropping them.
        com.practice.goaltracker.ui.components.CelebrationGate.active = false
    }

    /** True when this call did the first-run baseline. */
    private suspend fun baselineLocked(): Boolean {
        if (prefs.getBoolean(KEY_BASELINE, false)) return false
        val keys = achieved().map { it.key }.toSet()
        prefs.edit().putStringSet(KEY_SHOWN, keys).putBoolean(KEY_BASELINE, true).apply()
        Log.d(TAG, "baseline: ${keys.size} stored quietly")
        return true
    }

    private suspend fun achieved(): List<Celebration> {
        val currency = settings.settings.first().currencyCode
        val deposits = database.entryDao().getAllIncludingDeleted().count { !it.deleted && it.amountMinor > 0L }
        depositsSeen = deposits
        val goalsMade = database.goalDao().getAllIncludingDeleted().size
        val all = goals.observeAllGoals().first()
        val newest = all.maxByOrNull { it.createdAt }

        // Each popup is built on its own: one that fails is skipped and logged, never all of them.
        val result = mutableListOf<Celebration>()
        fun add(build: () -> Celebration) {
            try {
                result += build()
            } catch (e: Exception) {
                Log.e(TAG, "Milestone skipped", e)
            }
        }
        Milestones.depositSteps(deposits).forEach { add { depositCelebration(it) } }
        Milestones.GOAL_STEPS.filter { it <= goalsMade }.forEach { add { goalsCelebration(it, newest) } }
        // Every new goal gets its own "Hurray" popup (the goal-count steps rank above it).
        all.forEach { add { newGoalCelebration(it) } }
        all.forEach { goal ->
            val percent = if (goal.targetMinor > 0L) (goal.savedMinor * 100 / goal.targetMinor).toInt() else 0
            Milestones.PROGRESS_STEPS.filter { it <= percent }.forEach { add { progressCelebration(goal, it, currency) } }
        }
        return result
    }

    // Without arguments the text is read as it is. Formatting it anyway broke on "75% saved"
    // ("% s" is not a valid format), which threw on every check once a goal passed 75 percent,
    // so no popup at all showed after that.
    /** One of [ids], always the same one for the same milestone, so lines vary between popups. */
    private fun pick(key: String, vararg ids: Int): Int = ids[Math.floorMod(key.hashCode(), ids.size)]

    private fun s(id: Int, vararg args: Any): String =
        if (args.isEmpty()) appContext.getString(id) else appContext.getString(id, *args)

    private fun depositCelebration(n: Int): Celebration {
        val first = n == 1
        val key = "deposits:$n"
        val text = when {
            first -> pick(key, R.string.ms_first_deposit_text, R.string.ms_first_deposit_text_2, R.string.ms_first_deposit_text_3)
            n == 5 -> R.string.ms_deposits_text_habit
            n == 365 -> R.string.ms_deposits_text_year
            n <= 25 -> pick(key, R.string.ms_deposits_text_steady, R.string.ms_deposits_text_steady_2, R.string.ms_deposits_text_steady_3)
            else -> pick(key, R.string.ms_deposits_text_big, R.string.ms_deposits_text_big_2, R.string.ms_deposits_text_big_3)
        }
        return Celebration(
            key = "deposits:$n",
            effect = CelebrationEffect.Burst,
            badge = CelebrationBadge.Coins,
            sound = CelebrationSound.Small,
            title = if (first) s(R.string.ms_first_deposit_title) else s(R.string.ms_deposits_title, n),
            message = s(text),
            button = s(R.string.ms_keep_going),
            rank = 100 + n.coerceAtMost(99),
        )
    }

    private fun goalsCelebration(n: Int, newest: Goal?): Celebration {
        val first = n == 1
        return Celebration(
            key = "goals:$n",
            effect = CelebrationEffect.Sparkles,
            badge = CelebrationBadge.Jar,
            sound = CelebrationSound.Small,
            title = if (first) s(R.string.ms_first_goal_title) else s(R.string.ms_goals_title, n),
            message = if (first) {
                s(R.string.ms_first_goal_text, newest?.name.orEmpty())
            } else {
                s(pick("goals:$n", R.string.ms_goals_text, R.string.ms_goals_text_2, R.string.ms_goals_text_3))
            },
            button = if (first) s(R.string.ms_lets_start) else s(R.string.ms_keep_going),
            rank = 200 + n,
            ring = if (first) 0.1f else 0.5f,
            tint = newest?.jarTint ?: "Sage",
        )
    }

    private fun newGoalCelebration(goal: Goal) = Celebration(
        key = Milestones.newGoalKey(goal.id),
        effect = CelebrationEffect.Sparkles,
        badge = CelebrationBadge.Jar,
        sound = CelebrationSound.Small,
        title = s(R.string.ms_new_goal_title),
        message = s(pick(goal.id, R.string.ms_new_goal_text, R.string.ms_new_goal_text_2, R.string.ms_new_goal_text_3), goal.name),
        button = s(R.string.ms_keep_going),
        rank = 150,
        ring = 0.1f,
        tint = goal.jarTint,
    )

    private fun progressCelebration(goal: Goal, step: Int, currency: String): Celebration {
        val left = money((goal.targetMinor - goal.savedMinor).coerceAtLeast(0L), currency)
        if (step == 100) {
            return Celebration(
                key = Milestones.reachedKey(goal.id),
                effect = CelebrationEffect.Coins,
                badge = CelebrationBadge.Reached,
                sound = CelebrationSound.Done,
                title = s(R.string.ms_reached_title),
                message = s(
                    pick(goal.id, R.string.ms_reached_text, R.string.ms_reached_text_2, R.string.ms_reached_text_3),
                    goal.name,
                    money(goal.targetMinor, currency),
                ),
                button = s(R.string.ms_done),
                rank = 1000,
                ring = 1f,
                tint = goal.jarTint,
            )
        }
        val title = when (step) {
            25 -> R.string.ms_p25_title
            50 -> R.string.ms_p50_title
            75 -> R.string.ms_p75_title
            else -> R.string.ms_p90_title
        }
        return Celebration(
            key = "goal:${goal.id}:p$step",
            effect = CelebrationEffect.Cannons,
            badge = CelebrationBadge.Ring,
            sound = CelebrationSound.Progress,
            title = s(title),
            message = s(
                when (step) {
                    25 -> R.string.ms_p25_text
                    50 -> R.string.ms_p50_text
                    75 -> R.string.ms_p75_text
                    else -> R.string.ms_p90_text
                },
                goal.name,
                left,
            ),
            button = s(R.string.ms_keep_going),
            rank = 500 + step,
            ring = step / 100f,
            tint = goal.jarTint,
        )
    }

    private companion object {
        const val FILE = "milestones"
        const val KEY_SHOWN = "shown"
        const val KEY_BASELINE = "baseline_done"
        const val TAG = "Milestones"
    }
}
