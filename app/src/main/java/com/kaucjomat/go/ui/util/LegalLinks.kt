package com.kaucjomat.go.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Publiczne adresy dokumentów prawnych hostowanych przez GitHub Pages (`/docs`).
 */
object LegalLinks {
    const val PRIVACY_POLICY_URL = "https://serafineek.github.io/kaucjomat.GO/privacy-policy.html"
    const val TERMS_OF_SERVICE_URL = "https://serafineek.github.io/kaucjomat.GO/terms.html"
    const val ACCOUNT_DELETION_URL = "https://serafineek.github.io/kaucjomat.GO/account-deletion.html"
    const val EMAIL_CONFIRMATION_REDIRECT_URL = "https://serafineek.github.io/kaucjomat.GO/email-confirmed.html"

    fun openUrl(context: Context, url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}
