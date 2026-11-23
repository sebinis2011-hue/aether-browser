package org.aether.browser.engine

import android.content.Context
import android.view.View

/**
 * Small contract between the browser UI and its rendering engine.
 * Engine-specific state remains opaque to the Android UI.
 */
interface BrowserEngine {
    fun createView(context: Context): View

    fun createSession(
        onStateChanged: (BrowserSession) -> Unit,
        serializedState: String? = null
    ): BrowserSession

    fun attach(view: View, session: BrowserSession)

    fun detach(view: View, session: BrowserSession)
}

/** Operations and state required by Aether's current browser UI. */
interface BrowserSession {
    val url: String
    val title: String
    val isLoading: Boolean
    val canGoBack: Boolean
    val canGoForward: Boolean

    /** Whether the underlying engine session is currently open. */
    val isOpen: Boolean

    /** Opaque, engine-owned serialized state. May contain sensitive form data. */
    val serializedState: String?

    fun load(url: String)

    fun goBack()

    fun goForward()

    /** Restores an opaque state produced by this engine implementation. */
    fun restoreState(serializedState: String): Boolean

    /**
     * Releases the live engine session while retaining its latest serializable state.
     * The session must be recreated lazily when this tab is selected again.
     */
    fun suspendSession()

    /** Requests that the engine publish its latest serializable state. */
    fun flushState()

    /** Indicates whether this session is currently displayed by the browser UI. */
    fun setVisible(visible: Boolean)

    fun close()
}
