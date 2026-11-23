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
 * The runtime is process-scoped; individual GeckoSessions are tab-scoped.
 * No GeckoView object is retained by the runtime owner.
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
    ): BrowserSession {
        val nativeSession = GeckoSession()
        val browserSession = GeckoBrowserSession(nativeSession, onStateChanged)

        nativeSession.setContentDelegate(object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                browserSession.updateTitle(title)
            }
        })

        nativeSession.setNavigationDelegate(object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                browserSession.updateUrl(url)
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                browserSession.updateCanGoBack(canGoBack)
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                browserSession.updateCanGoForward(canGoForward)
            }
        })

        nativeSession.setProgressDelegate(object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                browserSession.updateLoading(true)
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                browserSession.updateLoading(false)
            }

            override fun onSessionStateChange(
                session: GeckoSession,
                sessionState: GeckoSession.SessionState
            ) {
                browserSession.updateSerializedState(sessionState.toString())
            }
        })

        nativeSession.open(runtime)
        if (!serializedState.isNullOrBlank()) {
            browserSession.restoreState(serializedState)
        }
        nativeSession.setActive(false)
        return browserSession
    }

    override fun attach(view: View, session: BrowserSession) {
        val geckoView = view as? GeckoView
            ?: throw IllegalArgumentException("GeckoViewBrowserEngine requires a GeckoView.")
        val geckoSession = session as? GeckoBrowserSession
            ?: throw IllegalArgumentException("Session was not created by GeckoViewBrowserEngine.")

        if (geckoView.session != null) {
            geckoView.releaseSession()
        }

        geckoView.setSession(geckoSession.nativeSession)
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
    internal val nativeSession: GeckoSession,
    private val onStateChanged: (BrowserSession) -> Unit
) : BrowserSession {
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

    override var serializedState: String? = null
        private set

    override fun load(url: String) {
        if (nativeSession.isOpen) {
            nativeSession.loadUri(url)
        }
    }

    override fun goBack() {
        if (nativeSession.isOpen && canGoBack) {
            nativeSession.goBack()
        }
    }

    override fun goForward() {
        if (nativeSession.isOpen && canGoForward) {
            nativeSession.goForward()
        }
    }

    override fun restoreState(serializedState: String): Boolean {
        if (!serializedState.startsWith(GECKOVIEW_SESSION_STATE_PREFIX)) return false
        val engineState = serializedState.removePrefix(GECKOVIEW_SESSION_STATE_PREFIX)
        val restored = runCatching {
            GeckoSession.SessionState.fromString(engineState)
        }.getOrNull() ?: return false

        this.serializedState = serializedState
        nativeSession.restoreState(restored)
        return true
    }

    override fun flushState() {
        if (nativeSession.isOpen) {
            nativeSession.flushSessionState()
        }
    }

    override fun setVisible(visible: Boolean) {
        if (nativeSession.isOpen) {
            nativeSession.setActive(visible)
            nativeSession.setFocused(visible)
        }
    }

    override fun close() {
        if (nativeSession.isOpen) {
            nativeSession.close()
        }
    }

    fun updateUrl(value: String?) {
        url = value.orEmpty()
        onStateChanged(this)
    }

    fun updateTitle(value: String?) {
        title = value?.takeIf { it.isNotBlank() } ?: "Nueva pestaña"
        onStateChanged(this)
    }

    fun updateLoading(value: Boolean) {
        isLoading = value
        onStateChanged(this)
    }

    fun updateCanGoBack(value: Boolean) {
        canGoBack = value
        onStateChanged(this)
    }

    fun updateCanGoForward(value: Boolean) {
        canGoForward = value
        onStateChanged(this)
    }

    fun updateSerializedState(value: String?) {
        serializedState = value?.let { GECKOVIEW_SESSION_STATE_PREFIX + it }
        onStateChanged(this)
    }
}
