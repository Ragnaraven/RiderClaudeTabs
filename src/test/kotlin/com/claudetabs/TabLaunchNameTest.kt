package com.claudetabs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A resumed tab carries its name into Remote Control, under any signed-in account. Pinned: which
 * stored name wins, that only a user-chosen name is pinned as the session name, that the name can
 * never break out of the host shell's quoting, and that a WSL launch nests it safely.
 */
class TabLaunchNameTest {

    private val sid = "11111111-2222-4333-8444-555555555555"

    @Test fun userName_outranksTopic_andIsPinnedAsSessionName() {
        val n = TabLaunchName.of("Tab A", "some topic")!!
        assertEquals(TabLaunchName("Tab A", explicit = true), n)
        assertEquals(
            "claude --resume $sid --remote-control \"Tab A\" -n \"Tab A\"",
            OwnedTerminalSpawner.launchCommand(sid, OwnedTerminalSpawner.Mode.RESUME, n),
        )
    }

    @Test fun topicOnly_namesRemote_butIsNotPinned() {
        val cmd = OwnedTerminalSpawner.launchCommand(sid, OwnedTerminalSpawner.Mode.RESUME, TabLaunchName.of(null, "Fix Login Flow"))
        assertTrue(cmd.endsWith("--remote-control \"Fix Login Flow\""))
        assertFalse(cmd.contains(" -n "))
    }

    @Test fun genericOrBlankNames_fallThrough_orGiveNoFlags() {
        assertEquals(TabLaunchName("Real Topic", explicit = false), TabLaunchName.of("Claude Code", "Real Topic"))
        assertNull(TabLaunchName.of("Local", null))
        assertNull(TabLaunchName.of("  ", "Claude"))
        assertEquals(
            "claude --resume $sid",
            OwnedTerminalSpawner.launchCommand(sid, OwnedTerminalSpawner.Mode.RESUME, TabLaunchName.of(null, null)),
        )
    }

    @Test fun newSession_neverCarriesAName() {
        val cmd = OwnedTerminalSpawner.launchCommand(sid, OwnedTerminalSpawner.Mode.NEW, TabLaunchName("Tab A", true))
        assertEquals("claude --session-id $sid", cmd)
    }

    @Test fun glyphIsStripped_fromAStoredName() {
        assertEquals("Tab A", TabLaunchName.of("${TitleModel.STAR} Tab A", null)!!.name)
    }

    @Test fun shellSpecialCharacters_areDropped_neverEscaped() {
        val hostile = "a\"b'c`d\$e\\f%g!h\ni\tj"
        val safe = TabLaunchName.sanitize(hostile)!!
        assertTrue(safe.none { it in "\"'`$\\%!" || it.isISOControl() })
        assertEquals("abcdefgh i j", safe)
    }

    @Test fun leadingDashes_areDropped_soTheNameCannotReadAsAFlag() {
        assertEquals("p print", TabLaunchName.sanitize("--p print"))
        assertNull(TabLaunchName.sanitize("---"))
    }

    @Test fun longNames_areCapped() {
        assertTrue(TabLaunchName.sanitize("x".repeat(500))!!.length <= 80)
    }

    @Test fun wslResume_singleQuotesTheName_insideTheShArgument() {
        val cmd = ClaudeTabsHelpers.buildWslResumeCommand("DistroA", sid, "UserA", TabLaunchName("Tab A", true))
        assertTrue(cmd.contains("--resume $sid --remote-control 'Tab A' -n 'Tab A'"))
        // The whole sh script is still ONE double-quoted host argument: exactly two '"' after -lc.
        val script = cmd.substringAfter("sh -lc ")
        assertEquals(2, script.count { it == '"' })
        assertTrue(script.startsWith("\"") && script.endsWith("\""))
    }
}
