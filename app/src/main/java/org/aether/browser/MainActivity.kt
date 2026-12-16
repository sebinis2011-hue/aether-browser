package org.aether.browser

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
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
    private lateinit var forwardButton: Button
    private lateinit var tabsCountButton: Button
    private lateinit var tabOverview: LinearLayout
    private lateinit var tabOverviewCount: TextView
    private lateinit var tabList: LinearLayout
    private lateinit var statusText: TextView
    private var lastTabRenderSignature: String? = null
    private var browserUiRefreshPending = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        browserStateStore = BrowserStateStore(applicationContext)
        browserEngine = GeckoViewBrowserEngine(applicationContext)
        browserView = browserEngine.createView(this)

        buildBrowserUi()
        controller = BrowserController(
            sessionHost = createSessionHost(),
            stateStore = browserStateStore,
            onChanged = ::scheduleBrowserUiRefresh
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
            setBackgroundColor(0xFFF2F4F8.toInt())
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(0xFFFFFFFF.toInt())
            elevation = dp(2).toFloat()
        }

        backButton = Button(this).apply {
            text = "‹"
            isAllCaps = false
            textSize = 24f
            contentDescription = "Retroceder una página"
            setOnClickListener { controller.goBack() }
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(48))
            background = roundedBackground(0xFFEAF0F7.toInt(), 14)
            setTextColor(0xFF26364A.toInt())
            minWidth = 0
            minHeight = 0
        }

        forwardButton = Button(this).apply {
            text = "›"
            isAllCaps = false
            textSize = 24f
            contentDescription = "Avanzar una página"
            setOnClickListener { controller.goForward() }
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(48))
            background = roundedBackground(0xFFEAF0F7.toInt(), 14)
            setTextColor(0xFF26364A.toInt())
            minWidth = 0
            minHeight = 0
        }

        addressBar = EditText(this).apply {
            hint = "Buscar o escribir dirección"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginStart = dp(6)
                marginEnd = dp(6)
            }
            background = roundedBackground(0xFFF7F9FC.toInt(), 16, 0xFFDCE4EE.toInt())
            setPadding(dp(14), 0, dp(14), 0)
            setTextColor(0xFF1D2938.toInt())
            setHintTextColor(0xFF7A8797.toInt())
            minHeight = dp(48)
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
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            background = roundedBackground(0xFF315F91.toInt(), 14)
            setTextColor(0xFFFFFFFF.toInt())
            minWidth = 0
            minHeight = 0
        }

        toolbar.addView(backButton)
        toolbar.addView(forwardButton)
        toolbar.addView(addressBar)
        toolbar.addView(goButton)

        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }

        tabsCountButton = Button(this).apply {
            text = "Pestañas · 0"
            isAllCaps = false
            textSize = 13f
            contentDescription = "Mostrar todas las pestañas abiertas"
            setOnClickListener { showTabOverview() }
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
            background = roundedBackground(0xFFFFFFFF.toInt(), 14, 0xFFE0E6EE.toInt())
            setTextColor(0xFF26364A.toInt())
            minWidth = 0
            minHeight = 0
        }

        val newTabButton = Button(this).apply {
            text = "+"
            isAllCaps = false
            textSize = 20f
            contentDescription = "Abrir una pestaña nueva"
            setOnClickListener {
                controller.createTab()
                hideTabOverview()
            }
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(44))
            background = roundedBackground(0xFFDCEAF8.toInt(), 14)
            setTextColor(0xFF244F7A.toInt())
            minWidth = 0
            minHeight = 0
        }

        tabsRow.addView(tabsCountButton)
        tabsRow.addView(newTabButton)

        val contentFrame = FrameLayout(this)
        browserView.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        contentFrame.addView(browserView)

        tabOverview = buildTabOverview()
        contentFrame.addView(
            tabOverview,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        statusText = TextView(this).apply {
            text = "Aether"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xFF526174.toInt())
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = roundedBackground(0xFFE9EEF5.toInt(), 12)
        }

        root.addView(toolbar)
        root.addView(tabsRow)
        root.addView(
            contentFrame,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        root.addView(statusText)
        setContentView(root)
    }

    private fun buildTabOverview(): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = roundedBackground(0xFFF9FAFC.toInt(), 22)
            visibility = View.GONE
            isClickable = true
            elevation = dp(8).toFloat()
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f)
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "Pestañas abiertas"
            textSize = 19f
            setTextColor(0xFF17212B.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        tabOverviewCount = TextView(this).apply {
            text = "0 abiertas"
            textSize = 12f
            setTextColor(0xFF5E6B78.toInt())
        }

        heading.addView(title)
        heading.addView(tabOverviewCount)

        val doneButton = Button(this).apply {
            text = "Listo"
            isAllCaps = false
            contentDescription = "Cerrar el organizador de pestañas"
            background = roundedBackground(0xFFEAF0F7.toInt(), 14)
            setTextColor(0xFF26364A.toInt())
            minWidth = 0
            minHeight = 0
            setOnClickListener { hideTabOverview() }
        }

        header.addView(heading)
        header.addView(doneButton)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }

        tabList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(
            tabList,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(10), 0, 0)
        }

        val addTabButton = Button(this).apply {
            text = "+ Nueva pestaña"
            isAllCaps = false
            background = roundedBackground(0xFF315F91.toInt(), 14)
            setTextColor(0xFFFFFFFF.toInt())
            minWidth = 0
            minHeight = 0
            setOnClickListener {
                controller.createTab()
                hideTabOverview()
            }
        }
        footer.addView(addTabButton)

        panel.addView(header)
        panel.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        panel.addView(footer)
        return panel
    }

    private fun navigate(input: String) {
        val target = controller.navigate(input) ?: return
        addressBar.setText(target)
        addressBar.clearFocus()
        hideKeyboard()
        hideTabOverview()
    }

    private fun showTabOverview() {
        lastTabRenderSignature = null
        renderTabs()
        tabOverview.visibility = View.VISIBLE
    }

    private fun hideTabOverview() {
        if (::tabOverview.isInitialized) {
            tabOverview.visibility = View.GONE
        }
    }

    /** Coalesce bursts of GeckoView callbacks into one UI update per frame. */
    private fun scheduleBrowserUiRefresh() {
        if (browserUiRefreshPending || isDestroyed) return
        browserUiRefreshPending = true
        window.decorView.postOnAnimation {
            browserUiRefreshPending = false
            if (!isDestroyed && ::controller.isInitialized) refreshBrowserUi()
        }
    }

    private fun refreshBrowserUi() {
        if (!::tabList.isInitialized || isDestroyed) return
        updateTabCountUi()
        // GeckoView can emit frequent progress/navigation callbacks. Do not
        // rebuild every tab row while the overview is hidden.
        if (tabOverview.visibility == View.VISIBLE) renderTabs()
        updateActiveTabUi()
    }

    private fun updateTabCountUi() {
        val count = controller.tabCount
        tabsCountButton.text = "Pestañas · $count"
        tabsCountButton.contentDescription = "Mostrar $count pestañas abiertas"
        tabOverviewCount.text =
            if (count == 1) "1 pestaña abierta" else "$count pestañas abiertas"
    }

    private fun renderTabs() {
        val tabs = controller.tabs
        updateTabCountUi()
        val signature = buildString {
            append(controller.activeTabId)
            tabs.forEach { tab ->
                append('|').append(tab.id)
                    .append(':').append(tab.session.title)
                    .append(':').append(tab.session.url)
            }
        }
        if (signature == lastTabRenderSignature) return
        lastTabRenderSignature = signature
        tabList.removeAllViews()

        tabs.forEachIndexed { index, tab ->
            val isActive = tab.id == controller.activeTabId
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(8), dp(10))
                background = roundedBackground(
                    if (isActive) 0xFFE4EEF9.toInt() else 0xFFFFFFFF.toInt(),
                    16,
                    if (isActive) 0xFF9AB8D8.toInt() else 0xFFE4E9F0.toInt()
                )
                contentDescription = "Pestaña ${index + 1}: ${tabLabel(tab)}"
            }

            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, dp(8), 0)
                layoutParams = LinearLayout.LayoutParams(0, dp(64), 1f)
            }

            val name = TextView(this).apply {
                text = (if (isActive) "ACTIVA · " else "") + tabLabel(tab)
                textSize = 14f
                setTextColor(0xFF17212B.toInt())
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }

            val url = TextView(this).apply {
                text = tab.session.url.ifBlank { "Nueva pestaña" }
                textSize = 11f
                setTextColor(0xFF5E6B78.toInt())
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }

            details.addView(name)
            details.addView(url)

            val closeButton = Button(this).apply {
                text = "×"
                isAllCaps = false
                textSize = 20f
                contentDescription = "Cerrar pestaña ${index + 1}"
                setOnClickListener { controller.closeTab(tab.id) }
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(48))
                background = roundedBackground(0xFFF0F3F7.toInt(), 12)
                setTextColor(0xFF526174.toInt())
                minWidth = 0
                minHeight = 0
            }

            card.addView(details)
            card.addView(closeButton)
            card.setOnClickListener {
                controller.selectTab(tab.id)
                hideTabOverview()
            }

            tabList.addView(
                card,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(8)
                }
            )
        }
    }

    private fun tabLabel(tab: BrowserTab): String {
        val title = tab.session.title.trim()
        if (title.isNotEmpty() && title != "Nueva pestaña") {
            return title.take(48)
        }

        val host = runCatching {
            android.net.Uri.parse(tab.session.url).host
        }.getOrNull()
        return host?.take(48) ?: "Nueva pestaña"
    }

    private fun updateActiveTabUi() {
        val active = controller.activeTab
        if (active == null) {
            backButton.isEnabled = false
            forwardButton.isEnabled = false
            statusText.text = "Aether"
            if (!addressBar.hasFocus()) addressBar.setText("")
            return
        }

        if (!addressBar.hasFocus()) {
            val currentUrl = active.session.url
            val displayUrl = if (currentUrl == "about:blank") "" else currentUrl
            if (addressBar.text.toString() != displayUrl) {
                addressBar.setText(displayUrl)
            }
        }

        backButton.isEnabled = active.session.canGoBack
        forwardButton.isEnabled = active.session.canGoForward
        statusText.text = if (active.session.isLoading) {
            "Cargando…"
        } else {
            "Aether · ${controller.tabCount} pestaña(s)"
        }
    }

    private fun hideKeyboard() {
        val inputManager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        inputManager.hideSoftInputFromWindow(addressBar.windowToken, 0)
    }

    private fun registerBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (tabOverview.visibility == View.VISIBLE) {
                    hideTabOverview()
                } else if (!controller.goBack()) {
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

    private fun roundedBackground(
        fillColor: Int,
        radiusDp: Int,
        strokeColor: Int? = null
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(fillColor)
        strokeColor?.let { setStroke(dp(1), it) }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}