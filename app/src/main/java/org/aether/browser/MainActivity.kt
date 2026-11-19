package org.aether.browser

import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

class MainActivity : ComponentActivity() {
    companion object {
        // GeckoRuntime must be initialized only once per application process.
        private var sharedRuntime: GeckoRuntime? = null
    }

    private lateinit var runtime: GeckoRuntime
    private lateinit var session: GeckoSession
    private lateinit var addressBar: EditText
    private lateinit var browserView: GeckoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runtime = sharedRuntime ?: GeckoRuntime.create(this).also { sharedRuntime = it }
        session = GeckoSession()
        // Required workaround documented by Mozilla for some GeckoView versions.
        session.setContentDelegate(object : GeckoSession.ContentDelegate {})
        session.open(runtime)
        registerBackNavigation()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFF7F8FA.toInt())
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 10, 12, 10)
        }
        addressBar = EditText(this).apply {
            hint = "Buscar o escribir dirección"
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, 48, 1f)
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    navigate(addressBar.text.toString())
                    true
                } else false
            }
        }
        val goButton = Button(this).apply {
            text = "Ir"
            setOnClickListener { navigate(addressBar.text.toString()) }
        }
        toolbar.addView(addressBar)
        toolbar.addView(goButton)

        browserView = GeckoView(this).apply {
            setSession(this@MainActivity.session)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        val status = TextView(this).apply {
            text = "Aether · GeckoView · Sin telemetría propia"
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(8, 6, 8, 6)
        }
        root.addView(toolbar)
        root.addView(browserView)
        root.addView(status)
        setContentView(root)

        if (savedInstanceState == null) navigate("https://example.com")
    }

    private fun navigate(input: String) {
        val value = input.trim()
        if (value.isEmpty()) return
        val target = when {
            value.startsWith("https://", true) || value.startsWith("http://", true) -> value
            value.contains('.') && !value.contains(' ') -> "https://$value"
            else -> Uri.parse("https://www.google.com/search")
                .buildUpon()
                .appendQueryParameter("q", value)
                .build()
                .toString()
        }
        addressBar.setText(target)
        session.loadUri(target)
    }

    private fun registerBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (::session.isInitialized && session.isOpen) {
                    session.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    override fun onDestroy() {
        if (::session.isInitialized && session.isOpen) {
            browserView.releaseSession()
            session.close()
        }
        super.onDestroy()
    }
}
