/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Core Utilities
 * File: PermissionUtils.kt
 * Description: System permission validation and settings navigation helpers.
 */

package com.labibrafat.sidekick.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

import com.labibrafat.sidekick.services.SidekickService

object PermissionUtils {
    /**
     * Executes the is accessibility service enabled operation.
     *
     * @param context [Context] Target context.
     * @return The resulting Boolean data.
     */
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val enabledServices =
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
        val serviceName = "${context.packageName}/${SidekickService::class.java.name}"
        return enabledServices?.contains(serviceName) == true
    }

    /**
     * Executes the can draw overlays operation.
     *
     * @param context [Context] Target context.
     * @return The resulting Boolean data.
     */
    fun canDrawOverlays(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }

    /**
     * Executes the open accessibility settings operation.
     *
     * @param context [Context] Target context.
     */
    fun openAccessibilitySettings(context: Context) {
        val componentName = ComponentName(context, SidekickService::class.java)
        val serviceKey = componentName.flattenToString()
        val args = android.os.Bundle().apply {
            putString(":settings:fragment_args_key", serviceKey)
        }
        try {
            // Standard AOSP / Pixel Settings fragment highlight deep-link (avoids SecurityException
            // on android.settings.ACCESSIBILITY_DETAILS_SETTINGS while scrolling to and
            // highlighting Sidekick inside the Accessibility list).
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                putExtra(":settings:fragment_args_key", serviceKey)
                putExtra(":settings:show_fragment_args", args)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                // Fallback or ignore
            }
        }
    }

    /**
     * Executes the can write system settings operation.
     *
     * @param context [Context] Target context.
     * @return The resulting Boolean data.
     */
    fun canWriteSystemSettings(context: Context): Boolean = Settings.System.canWrite(context)

    /**
     * Executes the has notification policy access operation.
     *
     * @param context [Context] Target context.
     * @return The resulting Boolean data.
     */
    fun hasNotificationPolicyAccess(context: Context): Boolean {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        return notificationManager.isNotificationPolicyAccessGranted
    }

    /**
     * Executes the open notification policy settings operation.
     *
     * @param context [Context] Target context.
     */
    fun openNotificationPolicySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback
        }
    }

    /**
     * Executes the open write settings operation.
     *
     * @param context [Context] Target context.
     */
    fun openWriteSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
            intent.data = Uri.parse("package:${context.packageName}")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    /**
     * Opens the system App Info page for Sidekick (useful for enabling "Allow restricted settings"
     * on Android 13+ when sideloaded before granting Accessibility Service access).
     */
    fun openAppDetailsSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}
