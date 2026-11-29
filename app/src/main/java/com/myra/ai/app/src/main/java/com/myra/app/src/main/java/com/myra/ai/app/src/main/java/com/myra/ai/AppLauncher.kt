package com.myra.ai

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

object AppLauncher {

    fun open(context: Context, appName: String): Boolean {
        val pm = context.packageManager
        val target = appName.lowercase().replace(" ", "").trim()
        if (target.isEmpty()) return false

        var best: String? = null
        var bestScore = 0

        for (app in pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            val label = pm.getApplicationLabel(app).toString()
                .lowercase().replace(" ", "")
            val score = when {
                label == target -> 100
                label.contains(target) -> 80
                target.contains(label) -> 60
                else -> 0
            }
            if (score > bestScore) {
                bestScore = score
                best = app.packageName
            }
        }

        if (best != null && bestScore >= 60) {
            val intent = pm.getLaunchIntentForPackage(best) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return true
        }
        return false
    }
}
