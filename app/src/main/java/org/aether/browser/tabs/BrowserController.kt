package org.aether.browser.tabs

import org.aether.browser.engine.BrowserSession
import org.aether.browser.navigation.NavigationResolver
import org.aether.browser.persistence.BrowserStateRepository
import org.aether.browser.persistence.SavedTabState

/**
 * Engine adapter used by the controller. Keeping Android Views out of this
 * contract allows the browser coordination logic to be tested on the JVM.
 */
interface BrowserSessionHost {
    fun createSession(
        onStateChanged: (BrowserSession) -> Unit,
        serializedState: String? = null
    ): BrowserSession

    fun attach(session: BrowserSession)
    fun detach(session: BrowserSession)
}

/**
 * Owns tab/session coordination, navigation decisions and persistence.
 * The Activity is responsible only for rendering the state exposed here.
 *
 * All methods are expected to be called on the Android main thread. GeckoView
 * callbacks must be marshalled to that thread by the BrowserSessionHost.
 */
class BrowserController(
    private val sessionHost: BrowserSessionHost,
    private val stateStore: BrowserStateRepository,
    private val navigationResolver: NavigationResolver = NavigationResolver(),
    private val onChanged: () -> Unit = {}
) {
    companion object {
        private const val DEFAULT_START_URL = "about:blank"
        private const val MAX_CACHED_INACTIVE_SESSIONS = 2
    }

    private val tabManager = TabManager()
    private var nextTabId = 1L
    private var attachedSession: BrowserSession? = null
    private var initialized = false
    private var destroyed = false
    private val tabAccessOrder = mutableMapOf<Long, Long>()
    private var accessSequence = 0L

    val tabs: List<BrowserTab>
        get() = tabManager.tabs

    val activeTab: BrowserTab?
        get() = tabManager.activeTab()

    val activeTabId: Long?
        get() = tabManager.activeTabId

    val tabCount: Int
        get() = tabManager.tabs.size

    fun initialize() {
        check(!initialized) { "BrowserController is already initialized." }
        check(!destroyed) { "BrowserController has been destroyed." }
        initialized = true

        val saved = stateStore.load()
        if (saved.tabs.isEmpty()) {
            createTab(DEFAULT_START_URL)
            return
        }

        saved.tabs.forEach { savedTab ->
            createTab(
                initialState = savedTab.serializedSessionState,
                tabId = savedTab.id,
                select = false
            )
        }

        val activeId = saved.activeTabId ?: tabManager.tabs.firstOrNull()?.id
        activeId?.let(::selectTab)
        saveCurrentState()
    }

    fun createTab(initialUrl: String? = null): BrowserTab {
        check(initialized) { "BrowserController must be initialized first." }
        check(!destroyed) { "BrowserController has been destroyed." }

        val id = nextTabId++
        return createTabInternal(initialUrl = initialUrl, tabId = id, select = true)
    }

    fun selectTab(tabId: Long): Boolean {
        if (destroyed) return false
        val target = tabManager.findById(tabId) ?: return false

        if (attachedSession !== target.session) {
            attachedSession?.let(sessionHost::detach)
            val selected = tabManager.select(tabId) ?: return false
            sessionHost.attach(selected.session)
            attachedSession = selected.session
        } else {
            tabManager.select(tabId)
        }

        markTabAccess(tabId)
        trimInactiveSessions()
        saveCurrentState()
        onChanged()
        return true
    }

    fun closeTab(tabId: Long): Boolean {
        if (destroyed) return false
        val tab = tabManager.findById(tabId) ?: return false
        val wasDisplayed = attachedSession === tab.session

        if (wasDisplayed) {
            sessionHost.detach(tab.session)
            attachedSession = null
        }

        val result = tabManager.close(tabId) ?: return false
        result.closedTab.session.close()
        tabAccessOrder.remove(tabId)
        stateStore.removeTab(tabId)

        if (wasDisplayed) {
            val replacement = result.activeTab
            if (replacement != null) {
                selectTab(replacement.id)
            } else {
                createTab()
            }
        } else {
            saveCurrentState()
            onChanged()
        }
        return true
    }

    /** Returns the resolved URL, or null when the input is rejected. */
    fun navigate(input: String): String? {
        if (destroyed) return null
        val target = navigationResolver.resolve(input) ?: return null
        val tab = activeTab ?: createTab()
        tab.session.load(target)
        onChanged()
        return target
    }

    fun goBack(): Boolean {
        if (destroyed) return false
        val session = activeTab?.session ?: return false
        if (!session.canGoBack) return false
        session.goBack()
        return true
    }

    fun goForward(): Boolean {
        if (destroyed) return false
        val session = activeTab?.session ?: return false
        if (!session.canGoForward) return false
        session.goForward()
        return true
    }

    fun onStart() {
        if (!destroyed) attachedSession?.setVisible(true)
    }

    /**
     * Flushes engine state and persists the tab index without changing which
     * session is visible. Used for Android instance-state saving as well.
     */
    fun flushAndSaveState() {
        if (destroyed) return
        tabManager.tabs.forEach { it.session.flushState() }
        saveCurrentState()
    }

    fun onStop() {
        if (destroyed) return
        flushAndSaveState()
        attachedSession?.setVisible(false)
    }

    fun destroy() {
        if (destroyed) return
        flushAndSaveState()
        attachedSession?.let(sessionHost::detach)
        attachedSession = null
        tabManager.clear().forEach { it.session.close() }
        destroyed = true
    }

    private fun createTab(
        initialState: String?,
        tabId: Long,
        select: Boolean
    ): BrowserTab = createTabInternal(
        initialUrl = null,
        initialState = initialState,
        tabId = tabId,
        select = select
    )

    private fun createTabInternal(
        initialUrl: String? = null,
        initialState: String? = null,
        tabId: Long,
        select: Boolean
    ): BrowserTab {
        nextTabId = maxOf(nextTabId, tabId + 1)
        val session = sessionHost.createSession(::onBrowserSessionChanged, initialState)
        if (!initialState.isNullOrBlank() && session.serializedState == null) {
            stateStore.removeSessionState(tabId)
        }

        val tab = BrowserTab(tabId, session)
        tabManager.add(tab)

        if (select) {
            selectTab(tab.id)
        }

        if (!initialUrl.isNullOrBlank()) {
            session.load(initialUrl)
        }

        saveCurrentState()
        onChanged()
        return tab
    }

    private fun markTabAccess(tabId: Long) {
        accessSequence += 1
        tabAccessOrder[tabId] = accessSequence
    }

    /**
     * Keep the selected session plus a small LRU cache of recently used
     * inactive sessions. Older sessions are serialized by GeckoView and then
     * closed; their BrowserSession wrappers remain available for lazy restore.
     */
    private fun trimInactiveSessions() {
        val inactiveOpenTabs = tabManager.tabs
            .filter { it.id != tabManager.activeTabId && it.session.isOpen }
            .sortedBy { tabAccessOrder[it.id] ?: Long.MIN_VALUE }

        val excessCount = (inactiveOpenTabs.size - MAX_CACHED_INACTIVE_SESSIONS)
            .coerceAtLeast(0)
        inactiveOpenTabs
            .take(excessCount)
            .forEach { it.session.suspendSession() }
    }

    private fun onBrowserSessionChanged(session: BrowserSession) {
        if (destroyed) return
        val tab = tabManager.findBySession(session) ?: return
        val state = session.serializedState
        if (state == null) {
            stateStore.removeSessionState(tab.id)
        } else {
            stateStore.saveSessionState(tab.id, state)
        }
        onChanged()
    }

    private fun saveCurrentState() {
        val savedTabs = tabManager.tabs.map { tab ->
            SavedTabState(tab.id, tab.session.serializedState)
        }
        stateStore.saveTabIndex(savedTabs, tabManager.activeTabId)
    }
}
