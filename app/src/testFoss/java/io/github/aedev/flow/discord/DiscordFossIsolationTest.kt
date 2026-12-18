package com.zovera.tv.discord

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DiscordFossIsolationTest {
    @Test
    fun `foss classpath excludes functional Discord implementation`() {
        val forbiddenClasses = listOf(
            "com.zovera.tv.discord.DiscordTokenStore",
            "com.zovera.tv.discord.DiscordAuthTokens",
            "com.zovera.tv.discord.DiscordPlaybackSource",
            "com.zovera.tv.discord.DiscordPresenceCoordinator",
            "com.zovera.tv.discord.KizzyDiscordPresenceTransport",
            "com.zovera.tv.discord.KizzyGatewayProtocol",
        )

        forbiddenClasses.forEach { className ->
            assertThat(runCatching { Class.forName(className) }.isFailure).isTrue()
        }
    }

    @Test
    fun `foss runtime reports Discord unavailable`() {
        assertThat(DiscordPresenceRuntime.settingsState.value.isAvailable).isFalse()
        assertThat(DiscordPresenceRuntime.settingsState.value.isEnabled).isFalse()
        assertThat(DiscordPresenceRuntime.settingsState.value.summary)
            .isEqualTo(DiscordSettingsSummary.UNAVAILABLE)
    }
}
