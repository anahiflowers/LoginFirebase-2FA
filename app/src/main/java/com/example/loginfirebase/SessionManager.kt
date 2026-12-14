package com.example.loginfirebase

import com.google.firebase.auth.MultiFactorResolver

object SessionManager {

    private var verifiedUserId: String? = null

    var mfaResolver: MultiFactorResolver? = null

    fun markTwoFactorVerified(userId: String) {
        verifiedUserId = userId
        mfaResolver = null
    }

    fun isTwoFactorVerified(userId: String): Boolean {
        return verifiedUserId == userId
    }

    fun clearSession() {
        verifiedUserId = null
        mfaResolver = null
    }
}

