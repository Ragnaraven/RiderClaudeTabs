package com.claudetabs

/**
 * The tab name a resumed Claude is launched with, so the chat carries it into Remote Control
 * (`--remote-control "<name>"`) under whichever account is signed in. Without it the remote list
 * shows the CLI's auto-generated `<hostname>-<random>` name, and `/rename` inside a running chat
 * does not change the remote name — only a launch flag does.
 *
 * [explicit] marks a name the user chose (`/tab`, a tab rename): only that one is also pinned as
 * the session's own display name (`-n`). An auto topic is not pinned, because `-n` would freeze it
 * as the session's name and stop Claude's topic from moving on.
 *
 * The launch command is typed into a host shell the plugin does not choose (git-bash, PowerShell,
 * cmd, or WSL's `sh` nested inside one), and no single escaping is right for all of them. So the
 * name is REDUCED to characters every one of those reads literally inside quotes, never escaped:
 * quotes, `` ` ``, `$`, `\`, `%`, `!` and control characters are dropped, runs of whitespace
 * collapse, and leading dashes go (a name starting with `-` would read as a flag).
 */
internal data class TabLaunchName(val name: String, val explicit: Boolean) {

    /** The flags appended after the session flag, the name wrapped in [quote] — `"` for a host
     *  shell, `'` inside the double-quoted `sh -lc` argument of a WSL launch. */
    fun flags(quote: Char): String = buildString {
        append(" --remote-control ").append(quote).append(name).append(quote)
        if (explicit) append(" -n ").append(quote).append(name).append(quote)
    }

    companion object {
        private const val MAX_LENGTH = 80
        private const val UNSAFE = "\"'`$\\%!"

        /** The launch name for a tab: the user's own name when there is a usable one, else the
         *  cached topic, else null (no flags: the CLI names the chat itself). */
        fun of(userName: String?, cachedTopic: String?): TabLaunchName? {
            usable(userName)?.let { return TabLaunchName(it, explicit = true) }
            return usable(cachedTopic)?.let { TabLaunchName(it, explicit = false) }
        }

        /** A stored name, glyph-free and sanitized, unless it is a default tab title. */
        private fun usable(raw: String?): String? =
            sanitize(raw?.let(TitleModel::stripGlyph))?.takeUnless { ClaudeTabsHelpers.isGenericTabName(it) }

        /** [raw] reduced to shell-literal characters (see the class doc), or null when nothing
         *  usable is left. */
        fun sanitize(raw: String?): String? {
            raw ?: return null
            val kept = raw.map { if (it.isWhitespace()) ' ' else it }.filter { it !in UNSAFE && !it.isISOControl() }
            return String(kept.toCharArray()).trim().replace(Regex("\\s+"), " ")
                .trimStart('-', ' ')
                .take(MAX_LENGTH).trimEnd()
                .takeIf { it.isNotEmpty() }
        }
    }
}
