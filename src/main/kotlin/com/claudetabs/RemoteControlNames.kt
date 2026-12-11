package com.claudetabs

import com.intellij.openapi.util.registry.Registry

/**
 * Starts restored tabs with Remote Control under their tab's name, so each chat's entry in the
 * claude.ai list carries the tab name instead of the CLI's `<hostname>-<random>`. Opt-in:
 * Registry key [REGISTRY_KEY], off by default. Off, the plugin launches Claude exactly as without
 * this feature.
 *
 * The name is set at launch only ([TabLaunchName]); renaming a tab later reaches the entry at the
 * tab's next restore.
 */
internal object RemoteControlNames {
    const val REGISTRY_KEY = "rider.claude.tabs.remoteControlNames"

    fun enabled(): Boolean = try { Registry.`is`(REGISTRY_KEY, false) } catch (_: Throwable) { false }

    /** The name to launch [userName]/[cachedTopic]'s chat with, or null when the feature is off. */
    fun launchName(userName: String?, cachedTopic: String?): TabLaunchName? =
        if (enabled()) TabLaunchName.of(userName, cachedTopic) else null
}
