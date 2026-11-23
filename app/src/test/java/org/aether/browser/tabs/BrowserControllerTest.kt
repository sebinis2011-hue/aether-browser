package org.aether.browser.tabs

import org.aether.browser.engine.BrowserSession
import org.aether.browser.navigation.NavigationResolver
import org.aether.browser.persistence.BrowserStateRepository
import org.aether.browser.persistence.SavedBrowserState
import org.aether.browser.persistence.SavedTabState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserControllerTest {
    @Test
    fun initializeCreatesAnAboutBlankTabWhenNoStateExists() {
        val fixture = Fixture()

        fixture.controller.initialize()

        val tab = fixture.controller.activeTab
        assertTrue(tab != null)
        assertEquals(1, fixture.controller.tabCount)
        assertEquals(listOf("about:blank"), fixture.host.sessions.single().loadedUrls)
        assertSame(tab?.session, fixture.host.attachedSession)
    }

    @Test
    fun createAndSelectTabsAttachOnlyTheSelectedSession() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val first = fixture.controller.activeTab!!
        val second = fixture.controller.createTab("https://second.example")

        assertSame(second, fixture.controller.activeTab)
        assertSame(second.session, fixture.host.attachedSession)
        assertEquals(1, fixture.host.detachCount)
        assertEquals(2, fixture.host.attachCount)
        assertEquals(listOf("https://second.example"), (second.session as FakeSession).loadedUrls)

        assertTrue(fixture.controller.selectTab(first.id))
        assertSame(first, fixture.controller.activeTab)
        assertSame(first.session, fixture.host.attachedSession)
        assertEquals(2, fixture.host.detachCount)
        assertEquals(3, fixture.host.attachCount)
    }

    @Test
    fun closingTheActiveTabAttachesItsReplacementAndClosesTheOldSession() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val first = fixture.controller.activeTab!!
        val second = fixture.controller.createTab()
        val third = fixture.controller.createTab()

        assertTrue(fixture.controller.selectTab(second.id))
        assertTrue(fixture.controller.closeTab(second.id))

        assertEquals(listOf(first.id, third.id), fixture.controller.tabs.map { it.id })
        assertSame(third, fixture.controller.activeTab)
        assertSame(third.session, fixture.host.attachedSession)
        assertEquals(1, (second.session as FakeSession).closeCount)
    }

    @Test
    fun closingAnInactiveTabDoesNotDetachTheActiveSession() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val first = fixture.controller.activeTab!!
        val second = fixture.controller.createTab()

        assertTrue(fixture.controller.closeTab(first.id))

        assertSame(second, fixture.controller.activeTab)
        assertSame(second.session, fixture.host.attachedSession)
        assertEquals(1, fixture.host.detachCount)
        assertEquals(1, (first.session as FakeSession).closeCount)
    }

    @Test
    fun closingTheLastTabCreatesANewBlankTab() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val original = fixture.controller.activeTab!!

        assertTrue(fixture.controller.closeTab(original.id))

        val replacement = fixture.controller.activeTab
        assertTrue(replacement != null)
        assertFalse(replacement === original)
        assertEquals(1, fixture.controller.tabCount)
        assertEquals(1, (original.session as FakeSession).closeCount)
        assertSame(replacement?.session, fixture.host.attachedSession)
    }

    @Test
    fun initializeRestoresAllTabsAndSelectsThePreviouslyActiveOne() {
        val fixture = Fixture(
            initialState = SavedBrowserState(
                tabs = listOf(
                    SavedTabState(11L, "snapshot-one"),
                    SavedTabState(29L, "snapshot-two")
                ),
                activeTabId = 29L
            )
        )

        fixture.controller.initialize()

        assertEquals(listOf(11L, 29L), fixture.controller.tabs.map { it.id })
        assertEquals(listOf("snapshot-one", "snapshot-two"), fixture.host.sessions.map { it.serializedState })
        assertEquals(29L, fixture.controller.activeTabId)
        assertSame(fixture.host.sessions[1], fixture.host.attachedSession)
        assertEquals(3L, fixture.host.nextSessionId)
        assertFalse((fixture.host.sessions[0]).isOpen)
        assertTrue((fixture.host.sessions[1]).isOpen)
    }

    @Test
    fun keepsOnlyTheSelectedAndTwoMostRecentlyUsedNativeSessionsOpen() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val tabs = mutableListOf(fixture.controller.activeTab!!)

        repeat(4) {
            tabs += fixture.controller.createTab()
        }

        assertEquals(5, fixture.controller.tabCount)
        assertEquals(3, fixture.host.sessions.count { it.isOpen })
        assertTrue(fixture.host.sessions[0].suspendCount > 0)
        assertTrue(fixture.host.sessions[1].suspendCount > 0)

        assertTrue(fixture.controller.selectTab(tabs.first().id))
        assertTrue(tabs.first().session.isOpen)
        assertEquals(3, fixture.host.sessions.count { it.isOpen })
    }

    @Test
    fun navigationRejectsUnsafeSchemesAndLoadsResolvedHttpsUrls() {
        val fixture = Fixture()
        fixture.controller.initialize()

        val session = fixture.host.sessions.single()
        assertEquals(listOf("about:blank"), session.loadedUrls)

        assertNull(fixture.controller.navigate("javascript:alert(1)"))
        assertEquals(
            "Unsafe schemes must not trigger an additional navigation.",
            listOf("about:blank"),
            session.loadedUrls
        )

        assertEquals(
            "https://example.org/",
            fixture.controller.navigate("example.org")
        )
        assertEquals(
            listOf("about:blank", "https://example.org/"),
            session.loadedUrls
        )
    }

    @Test
    fun backNavigationDelegatesOnlyWhenTheSessionHasBackHistory() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val session = fixture.host.sessions.single()

        session.setNavigationCapabilities(canGoBack = false, canGoForward = false)
        assertFalse(fixture.controller.goBack())
        assertEquals(0, session.goBackCount)

        session.setNavigationCapabilities(canGoBack = true, canGoForward = false)
        assertTrue(fixture.controller.goBack())
        assertEquals(1, session.goBackCount)
    }

    @Test
    fun forwardNavigationDelegatesOnlyWhenTheSessionHasForwardHistory() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val session = fixture.host.sessions.single()

        assertFalse(fixture.controller.goForward())
        assertEquals(0, session.goForwardCount)

        session.setNavigationCapabilities(canGoBack = true, canGoForward = true)
        assertTrue(fixture.controller.goForward())
        assertEquals(1, session.goForwardCount)
    }

    @Test
    fun stopFlushesSessionsAndStartReactivatesTheDisplayedSession() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val session = fixture.host.sessions.single()

        fixture.controller.onStop()
        assertEquals(1, session.flushCount)
        assertFalse(session.visible)

        fixture.controller.onStart()
        assertTrue(session.visible)
    }

    @Test
    fun destroyDetachesAndClosesEverySessionAndRejectsFurtherNavigation() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val first = fixture.host.sessions.single()
        val firstTabId = fixture.controller.activeTab!!.id
        val second = fixture.controller.createTab()

        fixture.controller.destroy()

        assertNull(fixture.host.attachedSession)
        assertEquals(1, first.closeCount)
        assertEquals(1, (second.session as FakeSession).closeCount)
        assertNull(fixture.controller.navigate("https://example.org"))
        assertFalse(fixture.controller.selectTab(firstTabId))
    }

    @Test
    fun callbacksFromClosedSessionsAreIgnored() {
        val fixture = Fixture()
        fixture.controller.initialize()
        val closedSession = fixture.host.sessions.single()
        val tabId = fixture.controller.activeTab!!.id
        fixture.controller.closeTab(tabId)
        val savedStateCount = fixture.stateStore.savedSessionStates.size

        closedSession.publishState("late-snapshot")

        assertEquals(savedStateCount, fixture.stateStore.savedSessionStates.size)
        assertFalse(fixture.stateStore.savedSessionStates.containsKey(tabId))
    }

    private class Fixture(
        initialState: SavedBrowserState = SavedBrowserState(emptyList(), null)
    ) {
        val host = FakeBrowserSessionHost()
        val stateStore = FakeBrowserStateRepository(initialState)
        val controller = BrowserController(
            sessionHost = host,
            stateStore = stateStore,
            navigationResolver = NavigationResolver()
        )
    }

    private class FakeBrowserSessionHost : BrowserSessionHost {
        val sessions = mutableListOf<FakeSession>()
        var attachedSession: BrowserSession? = null
            private set
        var attachCount = 0
            private set
        var detachCount = 0
            private set
        var nextSessionId = 1L
            private set

        override fun createSession(
            onStateChanged: (BrowserSession) -> Unit,
            serializedState: String?
        ): BrowserSession {
            val session = FakeSession(serializedState, onStateChanged)
            sessions += session
            nextSessionId += 1
            return session
        }

        override fun attach(session: BrowserSession) {
            attachedSession = session
            session.setVisible(true)
            attachCount += 1
        }

        override fun detach(session: BrowserSession) {
            if (attachedSession === session) {
                attachedSession = null
            }
            session.setVisible(false)
            detachCount += 1
        }
    }

    private class FakeBrowserStateRepository(
        initialState: SavedBrowserState
    ) : BrowserStateRepository {
        private var state = initialState
        val savedSessionStates = mutableMapOf<Long, String>()

        override fun load(): SavedBrowserState = state.copy(
            tabs = state.tabs.map { tab ->
                tab.copy(
                    serializedSessionState =
                        savedSessionStates[tab.id] ?: tab.serializedSessionState
                )
            }
        )

        override fun saveTabIndex(tabs: List<SavedTabState>, activeTabId: Long?) {
            state = SavedBrowserState(tabs, activeTabId)
        }

        override fun saveSessionState(tabId: Long, serializedState: String) {
            savedSessionStates[tabId] = serializedState
        }

        override fun removeSessionState(tabId: Long) {
            savedSessionStates.remove(tabId)
        }

        override fun removeTab(tabId: Long) {
            savedSessionStates.remove(tabId)
            val remaining = state.tabs.filterNot { it.id == tabId }
            val activeId = state.activeTabId?.takeIf { id -> remaining.any { it.id == id } }
            state = SavedBrowserState(remaining, activeId)
        }
    }

    private class FakeSession(
        initialState: String?,
        private val onStateChanged: (BrowserSession) -> Unit
    ) : BrowserSession {
        override var url: String = ""
            private set
        override var title: String = "Nueva pestaña"
            private set
        override var isLoading: Boolean = false
            private set
        override var canGoBack: Boolean = true
            private set
        override var canGoForward: Boolean = false
            private set
        override var serializedState: String? = initialState
            private set
        override var isOpen: Boolean = false
            private set
        var suspendCount = 0
            private set
        val loadedUrls = mutableListOf<String>()
        var closeCount = 0
            private set
        var flushCount = 0
            private set
        var visible = false
            private set
        var goBackCount = 0
            private set
        var goForwardCount = 0
            private set

        override fun load(url: String) {
            this.url = url
            loadedUrls += url
        }

        override fun goBack() {
            goBackCount += 1
        }

        override fun goForward() {
            goForwardCount += 1
        }

        override fun restoreState(serializedState: String): Boolean {
            this.serializedState = serializedState
            return true
        }

        override fun flushState() {
            flushCount += 1
        }

        override fun setVisible(visible: Boolean) {
            this.visible = visible
            if (visible) isOpen = true
        }

        override fun suspendSession() {
            if (isOpen) {
                suspendCount += 1
                isOpen = false
                visible = false
            }
        }

        override fun close() {
            closeCount += 1
            isOpen = false
        }

        fun publishState(value: String) {
            serializedState = value
            onStateChanged(this)
        }

        fun setNavigationCapabilities(canGoBack: Boolean, canGoForward: Boolean) {
            this.canGoBack = canGoBack
            this.canGoForward = canGoForward
            onStateChanged(this)
        }
    }
}
