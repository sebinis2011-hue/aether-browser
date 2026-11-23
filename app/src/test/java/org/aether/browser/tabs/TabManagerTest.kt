package org.aether.browser.tabs

import org.aether.browser.engine.BrowserSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class TabManagerTest {
    @Test
    fun firstAddedTabBecomesActive() {
        val manager = TabManager()
        val first = BrowserTab(1L, FakeBrowserSession())

        manager.add(first)

        assertSame(first, manager.activeTab())
        assertEquals(0, manager.activeIndex())
    }

    @Test
    fun selectingAnotherTabChangesActiveTab() {
        val manager = TabManager()
        val first = BrowserTab(1L, FakeBrowserSession())
        val second = BrowserTab(2L, FakeBrowserSession())
        manager.add(first)
        manager.add(second)

        assertSame(second, manager.select(second.id))
        assertSame(second, manager.activeTab())
    }

    @Test
    fun closingActiveTabSelectsTheTabToItsRight() {
        val manager = TabManager()
        val first = BrowserTab(1L, FakeBrowserSession())
        val second = BrowserTab(2L, FakeBrowserSession())
        val third = BrowserTab(3L, FakeBrowserSession())
        manager.add(first)
        manager.add(second)
        manager.add(third)
        manager.select(second.id)

        val result = manager.close(second.id)

        assertSame(second, result?.closedTab)
        assertSame(third, result?.activeTab)
        assertEquals(listOf(first, third), manager.tabs)
    }

    @Test
    fun closingInactiveTabKeepsCurrentSelection() {
        val manager = TabManager()
        val first = BrowserTab(1L, FakeBrowserSession())
        val second = BrowserTab(2L, FakeBrowserSession())
        manager.add(first)
        manager.add(second)
        manager.select(second.id)

        val result = manager.close(first.id)

        assertSame(second, result?.activeTab)
        assertSame(second, manager.activeTab())
    }

    @Test
    fun closingLastTabClearsActiveSelection() {
        val manager = TabManager()
        val onlyTab = BrowserTab(1L, FakeBrowserSession())
        manager.add(onlyTab)

        val result = manager.close(onlyTab.id)

        assertSame(onlyTab, result?.closedTab)
        assertNull(result?.activeTab)
        assertNull(manager.activeTab())
        assertEquals(-1, manager.activeIndex())
    }

    private class FakeBrowserSession : BrowserSession {
        override val url: String = ""
        override val title: String = "Nueva pestaña"
        override val isLoading: Boolean = false
        override val canGoBack: Boolean = false
        override val canGoForward: Boolean = false
        override val isOpen: Boolean = false
        override val serializedState: String? = null

        override fun load(url: String) = Unit
        override fun goBack() = Unit
        override fun goForward() = Unit
        override fun restoreState(serializedState: String) = false
        override fun flushState() = Unit
        override fun setVisible(visible: Boolean) = Unit
        override fun suspendSession() = Unit
        override fun close() = Unit
    }
}
