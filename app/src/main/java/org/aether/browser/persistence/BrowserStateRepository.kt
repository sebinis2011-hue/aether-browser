package org.aether.browser.persistence

interface BrowserStateRepository {
    fun load(): SavedBrowserState
    fun saveTabIndex(tabs: List<SavedTabState>, activeTabId: Long?)
    fun saveSessionState(tabId: Long, serializedState: String)
    fun removeSessionState(tabId: Long)
    fun removeTab(tabId: Long)
}
