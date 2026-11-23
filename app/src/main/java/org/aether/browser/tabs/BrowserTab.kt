package org.aether.browser.tabs

import org.aether.browser.engine.BrowserSession

/** A browser-owned tab backed by an engine session. */
data class BrowserTab(
    val id: Long,
    val session: BrowserSession
)
