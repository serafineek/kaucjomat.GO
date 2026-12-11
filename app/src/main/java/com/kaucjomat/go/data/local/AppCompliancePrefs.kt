package com.kaucjomat.go.data.local

import android.content.Context

private const val COMPLIANCE_PREFS_NAME = "kaucjomat_compliance_prefs"
private const val KEY_COMMUNITY_NOTICE_DISMISSED = "community_notice_dismissed"
private const val KEY_HIDDEN_REVIEW_IDS = "hidden_review_ids"
private const val KEY_TUTORIAL_COMPLETED = "interactive_tutorial_completed"

/**
 * Lokalny stan komunikatów informacyjnych (dymek społecznościowy) oraz lokalnie ukrytych
 * zgłoszonych opinii (natychmiastowa ochrona użytkownika w ramach polityki UGC Google Play).
 */
object AppCompliancePrefs {

    fun isCommunityNoticeDismissed(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(COMPLIANCE_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMMUNITY_NOTICE_DISMISSED, false)

    fun dismissCommunityNotice(context: Context) {
        context.applicationContext
            .getSharedPreferences(COMPLIANCE_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMMUNITY_NOTICE_DISMISSED, true)
            .apply()
    }

    fun getHiddenReviewIds(context: Context): Set<Long> {
        val raw = context.applicationContext
            .getSharedPreferences(COMPLIANCE_PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_HIDDEN_REVIEW_IDS, null)
            ?: return emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun hideReview(context: Context, reviewId: Long): Set<Long> {
        val prefs = context.applicationContext
            .getSharedPreferences(COMPLIANCE_PREFS_NAME, Context.MODE_PRIVATE)
        val updated = getHiddenReviewIds(context) + reviewId
        prefs.edit()
            .putStringSet(KEY_HIDDEN_REVIEW_IDS, updated.map { it.toString() }.toSet())
            .apply()
        return updated
    }

    fun isTutorialCompleted(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(COMPLIANCE_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TUTORIAL_COMPLETED, false)

    fun markTutorialCompleted(context: Context) {
        context.applicationContext
            .getSharedPreferences(COMPLIANCE_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TUTORIAL_COMPLETED, true)
            .apply()
    }
}
