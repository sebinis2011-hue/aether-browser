package org.aether.browser.engine

import android.content.Context
import android.view.View

/**
 * Small contract between the browser UI and its rendering engine.
 *
 * The Android UI depends on these interfaces rather than GeckoView classes.
 */
interface BrowserEngine {
    fun createView(context: Context): View

    fun createSession(onStateChanged: (BrowserSession) -> Unit): BrowserSession

    fun attach(view: View, session: BrowserSession)

    fun detach(view: View, session: BrowserSession)
}

/** Operations and state required by Aether's current browser UI. */
interface BrowserSession {
    val url: String
    val title: String
    val isLoading: Boolean
    val canGoBack: Boolean

    fun load(url: String)

    fun goBack()

    /** Indicates whether this session is currently displayed by the browser UI. */
    fun setVisible(visible: Boolean)

    fun close()
}
