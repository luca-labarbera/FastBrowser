package com.phlox.tvwebbrowser.activity.main.view

import android.app.Application
import android.view.ContextThemeWrapper
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import com.phlox.tvwebbrowser.Config
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.model.HomePageLink
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(application = Application::class, sdk = [28])
class BrowserHomeViewTest {
    @Test fun remoteOkActivatesTheSearchFieldOnce() {
        val home = BrowserHomeView(ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.AppTheme))
        val input = home.binding.homeSearch
        var activations = 0
        input.setOnClickListener { activations++ }
        input.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        input.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
        assertEquals(1, activations)
    }

    @Test fun searchSubmitsFromTheHomeFieldAndIgnoresBlankInput() {
        val home = BrowserHomeView(ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.AppTheme))
        val queries = mutableListOf<String>()
        home.onSearch = { queries.add(it) }
        val input = home.binding.homeSearch
        input.setText("   ")
        input.onEditorAction(EditorInfo.IME_ACTION_GO)
        assertTrue(queries.isEmpty())
        input.setText("  example.org  ")
        input.onEditorAction(EditorInfo.IME_ACTION_GO)
        assertEquals(listOf("example.org"), queries)
        assertEquals("", input.text.toString())
    }

    @Test fun bookmarksKeepNavigationEditingAndAddActions() {
        val home = BrowserHomeView(ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.AppTheme))
        val link = HomePageLink("Example", "https://example.org", order = 5)
        var opened: HomePageLink? = null
        var edited: Int? = null
        home.onNavigate = { opened = it }
        home.onEdit = { edited = it }
        home.renderLinks(listOf(link), Config.HomePageLinksMode.BOOKMARKS)
        assertEquals(2, home.binding.homeLinks.childCount)
        home.binding.homeLinks.getChildAt(0).performClick()
        assertSame(link, opened)
        home.binding.homeLinks.getChildAt(0).performLongClick()
        assertEquals(5, edited)
        home.binding.homeLinks.getChildAt(1).performClick()
        assertEquals(6, edited)
        home.renderLinks(emptyList(), Config.HomePageLinksMode.BOOKMARKS)
        assertEquals(1, home.binding.homeLinks.childCount)
    }

    @Test fun historyTilesDoNotOfferBookmarkEditing() {
        val home = BrowserHomeView(ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.AppTheme))
        home.renderLinks(listOf(HomePageLink("Example", "https://example.org")), Config.HomePageLinksMode.LATEST_HISTORY)
        assertEquals(1, home.binding.homeLinks.childCount)
        assertFalse(home.binding.homeLinks.getChildAt(0).isLongClickable)
        home.showProtection(false, true)
        assertEquals(home.context.getString(R.string.home_protection_off), home.binding.homeProtection.text)
    }
}
