package org.aether.browser

import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import org.aether.browser.engine.BrowserEngine
import org.aether.browser.engine.BrowserSession
import org.aether.browser.engine.gecko.GeckoViewBrowserEngine
import org.aether.browser.navigation.NavigationResolver
import org.aether.browser.persistence.BrowserStateStore
import org.aether.browser.persistence.SavedTabState
import org.aether.browser.tabs.BrowserTab
import org.aether.browser.tabs.TabManager

class MainActivity : ComponentActivity() {
    companion object {
        private const val DEFAULT_START_URL = "about:blank"
    }

    private val tabManager = TabManager()
    private val navigationResolver = NavigationResolver()
    private var nextTabId = 1L
    private var attachedSession: BrowserSession? = null

    private lateinit var browserEngine: BrowserEngine
    private lateinit var browserStateStore: BrowserStateStore
    private lateinit var browserView: View
    private lateinit var addressBar: EditText
    private lateinit var backButton: Button
    private lateinit var tabsStrip: LinearLayout
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        browserStateStore = BrowserStateStore(applicationContext)
        browserEngine = GeckoViewBrowserEngine(applicationContext)
        browserView = browserEngine.createView(this)

        buildBrowserUi()
        registerBackNavigation()
        restoreTabs()
    }

    private fun buildBrowserUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFF7F8FA.toInt())
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }

        backButton = Button(this).apply {
            text = "←"
            isAllCaps = false
            textSize = 18f
            contentDescription = "Volver"
            setOnClickListener { navigateBack() }
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(48))
        }

        addressBar = EditText(this).apply {
            hint = "Buscar o escribir dirección"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
            setOnEditorActionListener { _, actionId, _ ->
                if (
                    actionId == EditorInfo.IME_ACTION_GO ||
                    actionId == EditorInfo.IME_ACTION_DONE ||
                    actionId == EditorInfo.IME_ACTION_SEARCH
                ) {
                    navigate(addressBar.text.toString())
                    true
                } else {
                    false
                }
            }
        }

        val goButton = Button(this).apply {
            text = "Ir"
            isAllCaps = false
            setOnClickListener { navigate(addressBar.text.toString()) }
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(48))
        }

        toolbar.addView(backButton)
        toolbar.addView(addressBar)
        toolbar.addView(goButton)

        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(6), 0)
        }

        val tabsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        }
        tabsStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tabsScroll.addView(tabsStrip)

        val newTabButton = Button(this).apply {
            text = "+"
            isAllCaps = false
            textSize = 20f
            contentDescription = "Nueva pestaña"
            setOnClickListener {
                createTab()
                addressBar.requestFocus()
            }
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(44))
        }

        tabsRow.addView(tabsScroll)
        tabsRow.addView(newTabButton)

        browserView.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        )

        statusText = TextView(this).apply {
            text = "Aether"
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }

        root.addView(toolbar)
        root.addView(tabsRow)
        root.addView(browserView)
        root.addView(statusText)
        setContentView(root)
    }

    private fun restoreTabs() {
        val saved = browserStateStore.load()
        if (saved.tabs.isEmpty()) {
            createTab(DEFAULT_START_URL)
            return
        }

        saved.tabs.forEach { tab ->
            createTab(
                initialState = tab.serializedSessionState,
                tabId = tab.id,
                select = false
            )
        }

        val activeId = saved.activeTabId ?: tabManager.tabs.firstOrNull()?.id
        activeId?.let(::showTab)
        saveCurrentState()
    }

    private fun createTab(
        initialUrl: String? = null,
        initialState: String? = null,
        tabId: Long? = null,
        select: Boolean = true
    ): BrowserTab {
        val id = tabId ?: nextTabId++
        nextTabId = maxOf(nextTabId, id + 1)

        val session = browserEngine.createSession(
            onStateChanged = ::onBrowserSessionChanged,
            serializedState = initialState
        )
        if (!initialState.isNullOrBlank() && session.serializedState == null) {
            browserStateStore.removeSessionState(id)
        }

        val tab = BrowserTab(id, session)
        tabManager.add(tab)

        if (select || attachedSession == null) {
            showTab(tab.id)
        }

        if (!initialUrl.isNullOrBlank()) {
            session.load(initialUrl)
        }

        renderTabs()
        updateActiveTabUi()
        saveCurrentState()
        return tab
    }

    private fun showTab(tabId: Long) {
        val target = tabManager.findById(tabId) ?: return
        if (attachedSession === target.session) {
            tabManager.select(tabId)
            renderTabs()
            updateActiveTabUi()
            saveCurrentState()
            return
        }

        attachedSession?.let { current ->
            browserEngine.detach(browserView, current)
        }

        val selected = tabManager.select(tabId) ?: return
        browserEngine.attach(browserView, selected.session)
        attachedSession = selected.session

        renderTabs()
        updateActiveTabUi()
        saveCurrentState()
    }

    private fun closeTab(tabId: Long) {
        val tab = tabManager.findById(tabId) ?: return
        val wasDisplayed = attachedSession === tab.session

        if (wasDisplayed) {
            browserEngine.detach(browserView, tab.session)
            attachedSession = null
        }

        val result = tabManager.close(tabId) ?: return
        result.closedTab.session.close()
        browserStateStore.removeTab(tabId)

        if (wasDisplayed) {
            val replacement = result.activeTab
            if (replacement != null) {
                showTab(replacement.id)
            } else {
                createTab()
            }
        } else {
            renderTabs()
            updateActiveTabUi()
            saveCurrentState()
        }
    }

    private fun navigate(input: String) {
        val target = navigationResolver.resolve(input) ?: return
        val activeTab = tabManager.activeTab() ?: createTab()
        addressBar.setText(target)
        addressBar.clearFocus()
        hideKeyboard()
        activeTab.session.load(target)
    }

    private fun navigateBack() {
        val active = tabManager.activeTab() ?: return
        if (active.session.canGoBack) {
            active.session.goBack()
        }
    }

    private fun onBrowserSessionChanged(session: BrowserSession) {
        runOnUiThread {
            val tab = tabManager.findBySession(session) ?: return@runOnUiThread
            session.serializedState?.let { state ->
                browserStateStore.saveSessionState(tab.id, state)
            }
            renderTabs()
            if (tabManager.activeTab()?.session === session) {
                updateActiveTabUi()
            }
        }
    }

    private fun saveCurrentState() {
        if (!::browserStateStore.isInitialized) return
        val savedTabs = tabManager.tabs.map { tab ->
            SavedTabState(tab.id, tab.session.serializedState)
        }
        browserStateStore.saveTabIndex(savedTabs, tabManager.activeTabId)
    }

    private fun renderTabs() {
        if (!::tabsStrip.isInitialized) return
        tabsStrip.removeAllViews()

        tabManager.tabs.forEachIndexed { index, tab ->
            val tabItem = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val selectButton = Button(this).apply {
                text = (index + 1).toString() + " · " + tabLabel(tab)
                isAllCaps = false
                textSize = 11f
                isSelected = tab.id == tabManager.activeTabId
                alpha = if (isSelected) 1f else 0.78f
                contentDescription = "Cambiar a pestaña " + (index + 1)
                setPadding(dp(8), 0, dp(8), 0)
                setOnClickListener { showTab(tab.id) }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(42)
                )
            }

            val closeButton = Button(this).apply {
                text = "×"
                isAllCaps = false
                textSize = 14f
                contentDescription = "Cerrar pestaña " + (index + 1)
                setPadding(0, 0, 0, 0)
                setOnClickListener { closeTab(tab.id) }
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(42))
            }

            tabItem.addView(selectButton)
            tabItem.addView(closeButton)
            tabsStrip.addView(
                tabItem,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(44)
                ).apply {
                    marginEnd = dp(4)
                }
            )
        }
    }

    private fun tabLabel(tab: BrowserTab): String {
        val title = tab.session.title.trim()
        if (title.isNotEmpty() && title != "Nueva pestaña") {
            return title.take(16)
        }

        val host = runCatching { android.net.Uri.parse(tab.session.url).host }.getOrNull()
        return host?.take(16) ?: "Nueva"
    }

    private fun updateActiveTabUi() {
        val active = tabManager.activeTab()
        if (active == null) {
            backButton.isEnabled = false
            statusText.text = "Aether"
            if (!addressBar.hasFocus()) addressBar.setText("")
            return
        }

        if (!addressBar.hasFocus()) {
            val currentUrl = active.session.url
            addressBar.setText(
                if (currentUrl == "about:blank") "" else currentUrl
            )
        }

        backButton.isEnabled = active.session.canGoBack
        statusText.text = if (active.session.isLoading) {
            "Cargando…"
        } else {
            "Aether · " + tabManager.tabs.size + " pestaña(s)"
        }
    }

    private fun hideKeyboard() {
        val inputManager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        inputManager.hideSoftInputFromWindow(addressBar.windowToken, 0)
    }

    private fun registerBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val active = tabManager.activeTab()
                if (active?.session?.canGoBack == true) {
                    active.session.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    override fun onStart() {
        super.onStart()
        attachedSession?.setVisible(true)
    }

    override fun onStop() {
        tabManager.tabs.forEach { it.session.flushState() }
        attachedSession?.setVisible(false)
        saveCurrentState()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        tabManager.tabs.forEach { it.session.flushState() }
        saveCurrentState()
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        attachedSession?.let { current ->
            if (::browserView.isInitialized && ::browserEngine.isInitialized) {
                browserEngine.detach(browserView, current)
            }
        }
        attachedSession = null
        tabManager.clear().forEach { it.session.close() }
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
