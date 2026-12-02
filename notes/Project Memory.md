Last updated: 2026-12-02

# Project Memory: Goal Tracker (practice Android app #1)

## How to continue in a new chat
Open this repo, read both files in notes/ and `git log`, then continue with the next step of the build plan. Do not re-ask the user anything listed here.

## App
- Goal Tracker: savings-goal app (target amount, start/end date or N days; each goal is a jar filling with gold coins). Life/money goals, NOT tasks.
- Package com.practice.goaltracker, Kotlin + Jetpack Compose (Material3), AGP 9.0.1, compileSdk/targetSdk 36, minSdk 24.
- Libraries downgraded to fit SDK 36: coreKtx 1.17.0, lifecycle 2.9.4, activityCompose 1.11.0. Do not upgrade unless AGP/compileSdk are upgraded.
- Repo: https://github.com/CodeX71G/Saving-Goal-App.git (branch main, private). Local path: D:\Claude\Claude Practice App\Goal App. The user pushes from their own PC.

## Architecture
- Single module, MVVM. Room + DataStore. Repository interface (GoalRepository), domain package, AppContainer (no Hilt).
- Money stored as Long cents. UUID string ids, updatedAt and soft `deleted` flag on rows, so a later Google-account backup is possible. Google sign-in/Drive backup is deferred ("later") but architecture must allow it.
- Package name must be changeable from one place (see README rename notes).

## Design
- Final canvas: https://claude.ai/artifact/KouhWXSHV2xsajuGYF3RAo (concept "savings jars"; Home = clean list).
- Nav bar D: solid dark green, raised white + circle button; tabs Goals | Insights | + | Calendar | Settings.
- Calendar was designed in step 14 and approved.

## Hard rules
- UI must never look AI-generated: no advice or explainer sentences, no stat chips, no greetings, no generic charts. Native feel, hand-built, but unique and premium, not bland.
- All app text in English (app is global), never Bengali.
- Header and bottom bar use real system insets applied once; lists run full width and scroll under the bars.
- Package name changeable from one place.

## User preferences
- User writes Bengali: chat replies in simple Bengali, learning-focused.
- Limited tokens: one thread per step; errors and small changes go in that step's thread; avoid unnecessary Opus.
- Models: Sonnet 5.5 Medium by default, Opus 5.5 High for hard steps (7, 12, 14, 18). Always tell the user which model and effort each step runs on.
- User says "next" to start the next step, then runs Gradle Sync + Run on their phone.
- Goal: practice building 5-7 full Android apps with AI, later publish via an organization Play Console.
- Skill "android-compose-app-rules" exists in the user's skills (rules for building these apps).

## Build plan
- Claude Doc, 18 steps: https://claude.ai/artifact/1m3FqJG5Zb6VKaGdjVgxAE
- Done and committed (per git log): steps 1-13 and 15-17 (step 14 was the Calendar design, step 15 built the Calendar screen), plus fixes: layout insets and bottom bar, edge-to-edge lists, user-chosen reminder time, README with package rename notes. Step 7 had two small fixes.
- Next: step 18, final review (Opus 5.5 High). The user is still checking steps 6-17 on a phone.

## Open items
- Push to GitHub from the user's PC.
- Uncommitted: .idea/gradle.xml and .idea/misc.xml changes (IDE noise).
