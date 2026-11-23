package org.aether.browser.tabs

import org.aether.browser.engine.BrowserSession

data class ClosedTabResult(
    val closedTab: BrowserTab,
    val activeTab: BrowserTab?
)

/**
 * Owns tab ordering and active-tab selection.
 *
 * It deliberately contains no GeckoView or Android UI types, which keeps the
 * tab behavior independently testable and engine-neutral.
 */
class TabManager {
    private val mutableTabs = mutableListOf<BrowserTab>()

    val tabs: List<BrowserTab>
        get() = mutableTabs.toList()

    var activeTabId: Long? = null
        private set

    fun add(tab: BrowserTab) {
        require(mutableTabs.none { it.id == tab.id }) {
            "A tab with this ID already exists."
        }
        mutableTabs.add(tab)
        if (activeTabId == null) {
            activeTabId = tab.id
        }
    }

    fun select(tabId: Long): BrowserTab? {
        val tab = mutableTabs.firstOrNull { it.id == tabId } ?: return null
        activeTabId = tab.id
        return tab
    }

    fun activeTab(): BrowserTab? =
        mutableTabs.firstOrNull { it.id == activeTabId }

    fun findById(tabId: Long): BrowserTab? =
        mutableTabs.firstOrNull { it.id == tabId }

    fun findBySession(session: BrowserSession): BrowserTab? =
        mutableTabs.firstOrNull { it.session === session }

    /**
     * Removes a tab. If it was active, the tab to its right is selected;
     * otherwise the new last tab is selected.
     */
    fun close(tabId: Long): ClosedTabResult? {
        val index = mutableTabs.indexOfFirst { it.id == tabId }
        if (index < 0) return null

        val closed = mutableTabs.removeAt(index)
        if (activeTabId == closed.id) {
            val next = mutableTabs.getOrNull(index) ?: mutableTabs.lastOrNull()
            activeTabId = next?.id
        }

        return ClosedTabResult(closed, activeTab())
    }

    fun activeIndex(): Int =
        mutableTabs.indexOfFirst { it.id == activeTabId }

    fun clear(): List<BrowserTab> {
        val removed = mutableTabs.toList()
        mutableTabs.clear()
        activeTabId = null
        return removed
    }
}
