package org.aether.browser.engine.gecko

import android.content.Context
import android.view.View
import org.aether.browser.engine.BrowserEngine
import org.aether.browser.engine.BrowserSession
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/**
 * GeckoView implementation of Aether's engine contract.
 *
 * The runtime is process-scoped. Tab wrappers are cheap and can exist without
 * opening native GeckoSessions. A native session is opened only when its tab
 * is attached to the single GeckoView.
 */
private const val GECKOVIEW_SESSION_STATE_PREFIX = "geckoview:152.0.20260713164047:"

class GeckoViewBrowserEngine(context: Context) : BrowserEngine {
    companion object {
        @Volatile
        private var sharedRuntime: GeckoRuntime? = null

        private fun getOrCreateRuntime(context: Context): GeckoRuntime {
            return synchronized(GeckoViewBrowserEngine::class.java) {
                sharedRuntime ?: GeckoRuntime.create(context.applicationContext).also {
                    sharedRuntime = it
                }
            }
        }
    }

    private val runtime = getOrCreateRuntime(context)

    override fun createView(context: Context): View = GeckoView(context)

    override fun createSession(
        onStateChanged: (BrowserSession) -> Unit,
        serializedState: String?
    ): BrowserSession = GeckoBrowserSession(runtime, onStateChanged, serializedState)

    override fun attach(view: View, session: BrowserSession) {
        val geckoView = view as? GeckoView
            ?: throw IllegalArgumentException("GeckoViewBrowserEngine requires a GeckoView.")
        val geckoSession = session as? GeckoBrowserSession
            ?: throw IllegalArgumentException("Session was not created by GeckoViewBrowserEngine.")

        if (geckoView.session != null) {
            geckoView.releaseSession()
        }

        geckoView.setSession(geckoSession.openIfNeeded())
        geckoSession.setVisible(true)
    }

    override fun detach(view: View, session: BrowserSession) {
        val geckoView = view as? GeckoView
            ?: throw IllegalArgumentException("GeckoViewBrowserEngine requires a GeckoView.")
        val geckoSession = session as? GeckoBrowserSession
            ?: throw IllegalArgumentException("Session was not created by GeckoViewBrowserEngine.")

        if (geckoView.session === geckoSession.nativeSession) {
            geckoView.releaseSession()
        }
        geckoSession.setVisible(false)
    }
}

private class GeckoBrowserSession(
    private val runtime: GeckoRuntime,
    private val onStateChanged: (BrowserSession) -> Unit,
    initialSerializedState: String?
) : BrowserSession {
    internal var nativeSession: GeckoSession? = null
        private set

    private var permanentlyClosed = false
    private var suspendAfterStateFlush = false

    override var url: String = ""
        private set

    override var title: String = "Nueva pestaña"
        private set

    override var isLoading: Boolean = false
        private set

    override var canGoBack: Boolean = false
        private set

    override var canGoForward: Boolean = false
        private set

    override val isOpen: Boolean
        get() = nativeSession?.isOpen == true

    override var serializedState: String? = initialSerializedState
        private set

    /**
     * Opens the native GeckoSession only when the tab is actually displayed.
     * Restored tabs therefore do not all allocate Gecko resources at startup.
     */
    fun openIfNeeded(): GeckoSession {
        check(!permanentlyClosed) { "This browser session has been closed." }
        nativeSession?.takeIf { it.isOpen }?.let { return it }

        val session = GeckoSession()
        nativeSession = session
        installDelegates(session)
        session.open(runtime)

        val savedState = serializedState
        if (!savedState.isNullOrBlank()) {
            val engineState = savedState.removePrefix(GECKOVIEW_SESSION_STATE_PREFIX)
            val restored = if (savedState.startsWith(GECKOVIEW_SESSION_STATE_PREFIX)) {
                runCatching { GeckoSession.SessionState.fromString(engineState) }.getOrNull()
            } else {
                null
            }

            if (restored != null) {
                session.restoreState(restored)
            } else {
                serializedState = null
                onStateChanged(this)
            }
        }

        return session
    }

    private fun installDelegates(session: GeckoSession) {
        session.setContentDelegate(object : GeckoSession.ContentDelegate {
            override fun onTitleChange(sessionFromCallback: GeckoSession, value: String?) {
                if (isCurrent(sessionFromCallback)) updateTitle(value)
            }
        })

        session.setNavigationDelegate(object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                sessionFromCallback: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (isCurrent(sessionFromCallback)) updateUrl(url)
            }

            override fun onCanGoBack(sessionFromCallback: GeckoSession, canGoBack: Boolean) {
                if (isCurrent(sessionFromCallback)) updateCanGoBack(canGoBack)
            }

            override fun onCanGoForward(sessionFromCallback: GeckoSession, canGoForward: Boolean) {
                if (isCurrent(sessionFromCallback)) updateCanGoForward(canGoForward)
            }
        })

        session.setProgressDelegate(object : GeckoSession.ProgressDelegate {
            override fun onPageStart(sessionFromCallback: GeckoSession, url: String) {
                if (isCurrent(sessionFromCallback)) updateLoading(true)
            }

            override fun onPageStop(sessionFromCallback: GeckoSession, success: Boolean) {
                if (isCurrent(sessionFromCallback)) updateLoading(false)
            }

            override fun onSessionStateChange(
                sessionFromCallback: GeckoSession,
                sessionState: GeckoSession.SessionState
            ) {
                if (isCurrent(sessionFromCallback)) {
                    updateSerializedState(sessionState.toString())
                }
            }
        })
    }

    private fun isCurrent(session: GeckoSession): Boolean =
        !permanentlyClosed && nativeSession === session

    override fun load(url: String) {
        openIfNeeded().loadUri(url)
    }

    override fun goBack() {
        nativeSession?.takeIf { it.isOpen && canGoBack }?.goBack()
    }

    override fun goForward() {
        nativeSession?.takeIf { it.isOpen && canGoForward }?.goForward()
    }

    override fun restoreState(serializedState: String): Boolean {
        if (!serializedState.startsWith(GECKOVIEW_SESSION_STATE_PREFIX)) return false
        val engineState = serializedState.removePrefix(GECKOVIEW_SESSION_STATE_PREFIX)
        val restored = runCatching {
            GeckoSession.SessionState.fromString(engineState)
        }.getOrNull() ?: return false

        this.serializedState = serializedState
        nativeSession?.takeIf { it.isOpen }?.restoreState(restored)
        return true
    }

    override fun flushState() {
        nativeSession?.takeIf { it.isOpen }?.flushSessionState()
    }

    /**
     * GeckoView flushes session state asynchronously when a session becomes
     * inactive. Close the native session only after that snapshot is delivered
     * and the app has had a chance to persist it.
     */
    override fun suspendSession() {
        val session = nativeSession?.takeIf { it.isOpen } ?: return
        suspendAfterStateFlush = true
        session.setFocused(false)
        session.setActive(false)
    }

    override fun setVisible(visible: Boolean) {
        if (visible) {
            suspendAfterStateFlush = false
            val session = openIfNeeded()
            session.setActive(true)
            session.setFocused(true)
        } else {
            nativeSession?.takeIf { it.isOpen }?.let { session ->
                session.setFocused(false)
                session.setActive(false)
            }
        }
    }

    override fun close() {
        permanentlyClosed = true
        suspendAfterStateFlush = false
        closeNativeSession()
    }

    private fun closeNativeSession() {
        val session = nativeSession ?: return
        nativeSession = null
        if (session.isOpen) session.close()
    }

    private fun updateUrl(value: String?) {
        url = value.orEmpty()
        onStateChanged(this)
    }

    private fun updateTitle(value: String?) {
        title = value?.takeIf { it.isNotBlank() } ?: "Nueva pestaña"
        onStateChanged(this)
    }

    private fun updateLoading(value: Boolean) {
        isLoading = value
        onStateChanged(this)
    }

    private fun updateCanGoBack(value: Boolean) {
        canGoBack = value
        onStateChanged(this)
    }

    private fun updateCanGoForward(value: Boolean) {
        canGoForward = value
        onStateChanged(this)
    }

    private fun updateSerializedState(value: String?) {
        serializedState = value?.let { GECKOVIEW_SESSION_STATE_PREFIX + it }
        onStateChanged(this)

        if (suspendAfterStateFlush) {
            suspendAfterStateFlush = false
            closeNativeSession()
        }
    }
}
