package com.netglass.android.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object AppIconManager {
    private const val ALIAS_DARK = "com.netglass.android.LauncherDark"
    private const val ALIAS_LIGHT = "com.netglass.android.LauncherLight"

    fun syncLauncherIcon(context: Context, isLight: Boolean) {
        runCatching {
            val pm = context.applicationContext.packageManager
            val darkComp = ComponentName(context.packageName, ALIAS_DARK)
            val lightComp = ComponentName(context.packageName, ALIAS_LIGHT)

            val desired = if (isLight) lightComp else darkComp
            val undesired = if (isLight) darkComp else lightComp

            val desiredState = pm.getComponentEnabledSetting(desired)
            val undesiredState = pm.getComponentEnabledSetting(undesired)

            val alreadyDesired = desiredState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (desiredState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && !isLight)
            val alreadyUndesired = undesiredState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                (undesiredState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && isLight)

            if (alreadyDesired && alreadyUndesired) return@runCatching

            // Enable desired FIRST so the launcher never loses the app shortcut
            pm.setComponentEnabledSetting(
                desired,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            pm.setComponentEnabledSetting(
                undesired,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
