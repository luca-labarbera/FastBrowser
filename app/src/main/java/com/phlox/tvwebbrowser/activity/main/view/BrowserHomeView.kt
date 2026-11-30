package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.phlox.tvwebbrowser.Config
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.databinding.ViewBrowserHomeBinding
import com.phlox.tvwebbrowser.model.HomePageLink

/** Native start page; navigation and bookmark storage remain owned by TV Bro. */
class BrowserHomeView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    FrameLayout(context, attrs) {
    val binding = ViewBrowserHomeBinding.inflate(LayoutInflater.from(context), this)
    var onNavigate: ((HomePageLink) -> Unit)? = null
    var onEdit: ((Int) -> Unit)? = null
    var onSearch: ((String) -> Unit)? = null
    private val face = ResourcesCompat.getFont(context, R.font.browser_font)

    init {
        setBackgroundResource(R.drawable.home_background)
        val input = binding.homeSearch
        val keyboard = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        input.setOnClickListener {
            input.requestFocus()
            keyboard.showSoftInput(input, 0)
        }
        input.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                if (event.action == KeyEvent.ACTION_UP) input.performClick()
                true
            } else false
        }
        input.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_GO ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP)) {
                input.text.toString().trim().takeIf { it.isNotEmpty() }?.let {
                    keyboard.hideSoftInputFromWindow(input.windowToken, 0)
                    input.text.clear()
                    onSearch?.invoke(it)
                }
                true
            } else false
        }
    }

    fun focusSearch() = binding.homeSearch.requestFocus()

    fun showProtection(enabled: Boolean, loading: Boolean) {
        binding.homeProtection.setText(when {
            !enabled -> R.string.home_protection_off
            loading -> R.string.home_protection_loading
            else -> R.string.home_protection_on
        })
    }

    fun renderLinks(links: List<HomePageLink>, mode: Config.HomePageLinksMode) {
        val focusedIndex = binding.homeLinks.focusedChild?.tag
        binding.homeLinksTitle.setText(if (mode == Config.HomePageLinksMode.BOOKMARKS)
            R.string.bookmarks else R.string.history)
        binding.homeLinks.removeAllViews()
        links.forEachIndexed { index, link ->
            val tile = LinearLayout(context).apply {
                id = generateViewId()
                tag = index
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(18), dp(10), dp(18), dp(10))
                isFocusable = true
                isClickable = true
                contentDescription = "${link.title}, ${link.url}"
                setBackgroundResource(R.drawable.button_bg_selector)
                setOnClickListener { onNavigate?.invoke(link) }
                if (mode == Config.HomePageLinksMode.BOOKMARKS) {
                    setOnLongClickListener { onEdit?.invoke(link.order ?: index); true }
                }
                setOnFocusChangeListener { _, focused ->
                    animate().scaleX(if (focused) 1.035f else 1f)
                        .scaleY(if (focused) 1.035f else 1f).setDuration(140).start()
                }
            }
            tile.addView(TextView(context).apply {
                text = link.title
                typeface = Typeface.create(face, Typeface.NORMAL)
                textSize = 19f
                setTextColor(0xFFF6F8FC.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            tile.addView(TextView(context).apply {
                text = Uri.parse(link.url).host?.removePrefix("www.") ?: link.url
                typeface = face
                textSize = 13f
                setTextColor(0xFFAFBED3.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(4), 0, 0)
            })
            binding.homeLinks.addView(tile, GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(index % 4, 1f)
            ).apply {
                width = 0
                height = dp(76)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
            if (focusedIndex == index) tile.requestFocus()
        }
        val add = Button(context, null, 0, R.style.HomeAction).apply {
            text = "+  ${context.getString(R.string.new_bookmark)}"
            setOnClickListener { onEdit?.invoke((links.mapNotNull { it.order }.maxOrNull() ?: -1) + 1) }
        }
        if (mode == Config.HomePageLinksMode.BOOKMARKS) {
            binding.homeLinks.addView(add, GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(links.size % 4, 1f)
            ).apply { width = 0; height = dp(52); setMargins(dp(4), dp(8), dp(4), 0) })
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
