package org.spotube.spotube.modules.profile

import org.spotube.plugin_interfaces.plugin_apis.metadata.common.Thumbnail
import org.spotube.plugin_interfaces.plugin_apis.metadata.user.MetadataUser
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginAuthState
import org.spotube.spotube.modules.plugin.PluginEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileStateTest {
    private fun user(displayName: String?, username: String = "user1", thumbs: List<Thumbnail> = emptyList()) =
        MetadataUser(id = "1", username = username, displayName = displayName, thumbnails = thumbs, externalUri = null)

    private fun plugin(name: String) = PluginEntry(
        name = name, version = "1.0.0", apiVersion = "2.0.0", description = "", author = "a",
        capabilities = emptyList(), abilities = listOf(PluginAbility.METADATA), contact = "", repository = "",
        bugs = "", license = "")

    @Test
    fun displayNameWinsOverUsername() = assertEquals("Nova Fan", user(" Nova Fan ").toProfileAccount()?.name)

    @Test
    fun blankDisplayNameFallsBackToUsername() = assertEquals("user1", user("  ").toProfileAccount()?.name)

    @Test
    fun noNameAtAllGivesNoAccount() = assertNull(user(null, username = " ").toProfileAccount())

    @Test
    fun avatarIsTheLargestPicture() {
        val account = user("x", thumbs = listOf(Thumbnail("small", 64, 64), Thumbnail("big", 300, 300))).toProfileAccount()
        assertEquals("big", account?.avatarUrl)
    }

    @Test
    fun signedInStateMarksTheActiveService() {
        val spotify = plugin("Spotify")
        val yt = plugin("YouTube Music")
        val state = profileUiState(
            ProfileAccount("me", null), listOf(spotify, yt), spotify,
            PluginAuthState(requiresAuth = true, isLoggedIn = true), isAuthBusy = false, isSheetOpen = true) { null }
        assertEquals("me", state.account?.name)
        assertEquals("Spotify", state.activeServiceName)
        assertEquals(listOf(true, false), state.services.map { it.isActive })
        assertEquals("Spotify", state.activeService?.plugin?.name)
        assertTrue(state.canSignIn)
        assertTrue(state.isSignedIn)
    }

    @Test
    fun staleAccountIsHiddenAfterSignOut() {
        val spotify = plugin("Spotify")
        val state = profileUiState(
            ProfileAccount("me", null), listOf(spotify), spotify,
            PluginAuthState(requiresAuth = true, isLoggedIn = false), isAuthBusy = false, isSheetOpen = false) { null }
        assertNull(state.account)
        assertTrue(state.canSignIn)
        assertFalse(state.isSignedIn)
    }

    @Test
    fun noServiceSelected() {
        val state = profileUiState(null, emptyList(), null, PluginAuthState(), false, false) { null }
        assertNull(state.activeServiceName)
        assertNull(state.activeService)
        assertFalse(state.canSignIn)
    }
}
