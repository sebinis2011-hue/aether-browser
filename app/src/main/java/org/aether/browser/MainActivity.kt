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
import org.aether.browser.persistence.BrowserStateStore
import org.aether.browser.tabs.BrowserController
import org.aether.browser.tabs.BrowserSessionHost
import org.aether.browser.tabs.BrowserTab

class MainActivity : ComponentActivity() {
    private lateinit var browserEngine: BrowserEngine
    private lateinit var browserStateStore: BrowserStateStore
    private lateinit var browserView: View
    private lateinit var controller: BrowserController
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
        controller = BrowserController(
            sessionHost = createSessionHost(),
            stateStore = browserStateStore,
            onChanged = ::refreshBrowserUi
        )
        registerBackNavigation()
        controller.initialize()
        refreshBrowserUi()
    }

    private fun createSessionHost(): BrowserSessionHost =
        object : BrowserSessionHost {
            override fun createSession(
                onStateChanged: (BrowserSession) -> Unit,
                serializedState: String?
            ): BrowserSession = browserEngine.createSession(
                onStateChanged = { session ->
                    runOnUiThread {
                        if (::controller.isInitialized && !isDestroyed) {
                            onStateChanged(session)
                        }
                    }
                },
                serializedState = serializedState
            )

            override fun attach(session: BrowserSession) {
                browserEngine.attach(browserView, session)
            }

            override fun detach(session: BrowserSession) {
                browserEngine.detach(browserView, session)
            }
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
                controller.createTab()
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

    private fun navigate(input: String) {
        val target = controller.navigate(input) ?: return
        addressBar.setText(target)
        addressBar.clearFocus()
        hideKeyboard()
    }

    private fun navigateBack() {
        controller.goBack()
    }

    private fun refreshBrowserUi() {
        if (!::tabsStrip.isInitialized || isDestroyed) return
        renderTabs()
        updateActiveTabUi()
    }

    private fun renderTabs() {
        tabsStrip.removeAllViews()

        controller.tabs.forEachIndexed { index, tab ->
            val tabItem = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val selectButton = Button(this).apply {
                text = (index + 1).toString() + " · " + tabLabel(tab)
                isAllCaps = false
                textSize = 11f
                isSelected = tab.id == controller.activeTabId
                alpha = if (isSelected) 1f else 0.78f
                contentDescription = "Cambiar a pestaña " + (index + 1)
                setPadding(dp(8), 0, dp(8), 0)
                setOnClickListener { controller.selectTab(tab.id) }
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
                setOnClickListener { controller.closeTab(tab.id) }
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

        val host = runCatching {
            android.net.Uri.parse(tab.session.url).host
        }.getOrNull()
        return host?.take(16) ?: "Nueva"
    }

    private fun updateActiveTabUi() {
        val active = controller.activeTab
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
            "Aether · " + controller.tabCount + " pestaña(s)"
        }
    }

    private fun hideKeyboard() {
        val inputManager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        inputManager.hideSoftInputFromWindow(addressBar.windowToken, 0)
    }

    private fun registerBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!controller.goBack()) {
                    finish()
                }
            }
        })
    }

    override fun onStart() {
        super.onStart()
        if (::controller.isInitialized) controller.onStart()
    }

    override fun onStop() {
        if (::controller.isInitialized) controller.onStop()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::controller.isInitialized) controller.flushAndSaveState()
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        if (::controller.isInitialized) controller.destroy()
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
