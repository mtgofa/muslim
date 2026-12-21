package com.mtgofa.muslim.data

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Asks for a Play rating inside the app, once the app has earned it: used on a few different days
 * and opened enough times, and never more than once in [GAP_DAYS]. Play itself decides whether the
 * sheet really shows (it has its own quota), so this only picks a polite moment.
 */
object Rating {
    private const val DAY = 24L * 60 * 60 * 1000
    private const val MIN_DAYS = 3
    private const val MIN_OPENS = 6
    private const val GAP_DAYS = 60

    /** called on every app start */
    fun countOpen() {
        if (Settings.firstOpen == 0L) Settings.firstOpen = System.currentTimeMillis()
        Settings.opens = Settings.opens + 1
    }

    private fun due(now: Long = System.currentTimeMillis()): Boolean =
        Settings.onboarded &&
            Settings.opens >= MIN_OPENS &&
            now - Settings.firstOpen >= MIN_DAYS * DAY &&
            (Settings.reviewAsked == 0L || now - Settings.reviewAsked >= GAP_DAYS * DAY)

    /** at a natural pause (back on the home screen after using something), ask if it is time */
    fun maybeAsk(activity: Activity) {
        if (!due()) return
        Settings.reviewAsked = System.currentTimeMillis()
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            manager.requestReviewFlow().addOnCompleteListener { task ->
                if (task.isSuccessful && !activity.isFinishing) {
                    runCatching { manager.launchReviewFlow(activity, task.result) }
                }
            }
        }
    }

    /** "rate the app" from the settings: the app's page on Play, in the Play app when there is one */
    fun openStore(ctx: Context) {
        val id = ctx.packageName.removeSuffix(".debug").removeSuffix(".test")
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            ctx.startActivity(market)
        } catch (_: ActivityNotFoundException) {
            runCatching {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
