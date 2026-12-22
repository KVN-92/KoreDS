package com.example.feature.gamecompanion

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.MainActivity

/**
 * Multi-display launcher helper for the In-Game Companion.
 * Launches pinned apps and walkthrough search URLs directly onto Android's secondary display
 * via standard public ActivityOptions.setLaunchDisplayId (API 26+) without pausing Screen 1.
 */
object SecondaryDisplayLauncher {

    fun launchAppOnDisplay(
        context: Context,
        packageName: String,
        secondaryDisplayId: Int?
    ): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (secondaryDisplayId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            val options = ActivityOptions.makeBasic()
                .setLaunchDisplayId(secondaryDisplayId)
                .toBundle()
            return runCatching {
                context.startActivity(launchIntent, options)
                true
            }.getOrElse {
                runCatching {
                    context.startActivity(launchIntent)
                    true
                }.getOrDefault(false)
            }
        }
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun launchUrlOnDisplay(
        context: Context,
        url: String,
        secondaryDisplayId: Int?
    ): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (secondaryDisplayId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            val options = ActivityOptions.makeBasic()
                .setLaunchDisplayId(secondaryDisplayId)
                .toBundle()
            return runCatching {
                context.startActivity(intent, options)
                true
            }.getOrElse {
                runCatching {
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
            }
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun returnToKoreDs(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        runCatching { context.startActivity(intent) }
    }
}
