package com.zein.launcher

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.io.File
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var store: ZeinStore
    private lateinit var topAvatar: ZeinAvatarView
    private lateinit var topPlayerName: TextView
    private lateinit var homeSkinView: ZeinSkinView
    private lateinit var instanceTitle: TextView
    private lateinit var instanceMeta: TextView
    private lateinit var instanceRam: TextView
    private lateinit var playBtn: Button

    private val dockNavBtns = mutableMapOf<String, LinearLayout>()
    private val dockNavLabels = mutableMapOf<String, TextView>()

    private lateinit var overlayHost: FrameLayout
    private lateinit var overlayTitle: TextView
    private val panelBodies = mutableMapOf<String, View>()

    private lateinit var modsListWrap: LinearLayout
    private lateinit var versionsListWrap: LinearLayout
    private lateinit var accountsListWrap: LinearLayout
    private lateinit var hubServersWrap: LinearLayout
    private lateinit var consoleText: TextView

    private lateinit var launchModal: FrameLayout
    private lateinit var modalSub: TextView
    private lateinit var modalStatus: TextView
    private lateinit var modalPct: TextView
    private lateinit var modalBar: ProgressBar
    private lateinit var modalLog: TextView
    private lateinit var modalLogScroll: ScrollView

    private val allVersions = mutableListOf<McVersionItem>()
    private var versionFilter = "release"
    private var versionSearch = ""

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun pillBg(fill: String, rDp: Int = 20, stroke: String = "#33FFFFFF"): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fill))
            cornerRadius = dp(rDp).toFloat()
            setStroke(dp(1), Color.parseColor(stroke))
        }
    }

    private fun accentPillBg(rDp: Int = 24): GradientDrawable {
        val (c1, c2) = store.accentColors()
        return GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dp(rDp).toFloat() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ZeinStore(this)

        val root = FrameLayout(this)
        root.addView(ZeinBackdropView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        })

        val homeHud = RelativeLayout(this).apply {
            setPadding(dp(20), dp(14), dp(20), dp(14))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val accPill = LinearLayout(this).apply {
            id = View.generateViewId()
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg("#AA111827", 22, "#38FFFFFF")
            setPadding(dp(8), dp(6), dp(14), dp(6))
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP)
                addRule(RelativeLayout.ALIGN_PARENT_START)
            }
            setOnClickListener { openPanel("accounts", "Accounts & Skin") }
        }
        topAvatar = ZeinAvatarView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { rightMargin = dp(8) }
        }
        topPlayerName = TextView(this).apply {
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        accPill.addView(topAvatar)
        accPill.addView(topPlayerName)
        homeHud.addView(accPill)

        val infoBtn = Button(this).apply {
            text = "i"
            textSize = 14f
            isAllCaps = false
            typeface = Typeface.SERIF
            setTextColor(Color.WHITE)
            background = pillBg("#AA111827", 20, "#38FFFFFF")
            layoutParams = RelativeLayout.LayoutParams(dp(38), dp(38)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP)
                addRule(RelativeLayout.ALIGN_PARENT_END)
            }
            setOnClickListener { openPanel("hub", "Zein Hub & Live Log") }
        }
        homeHud.addView(infoBtn)

        val navPill = LinearLayout(this).apply {
            id = View.generateViewId()
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg("#CC0B111C", 26, "#30FFFFFF")
            setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                addRule(RelativeLayout.ALIGN_PARENT_START)
            }
        }
        listOf(
            Triple("home", "⌂", "Home"),
            Triple("mods", "⬇", "Mods"),
            Triple("accounts", "☺", "Accounts"),
            Triple("settings", "⚙", "Settings")
        ).forEach { (key, icon, label) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(4), dp(14), dp(4))
                layoutParams = LinearLayout.LayoutParams(dp(74), dp(42))
                setOnClickListener { if (key == "home") closePanel() else openPanel(key, label) }
            }
            val ic = TextView(this).apply { text = icon; textSize = 13f; gravity = Gravity.CENTER; setTextColor(Color.WHITE) }
            val lb = TextView(this).apply { text = label; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
            item.addView(ic); item.addView(lb)
            dockNavBtns[key] = item; dockNavLabels[key] = lb
            navPill.addView(item)
        }
        homeHud.addView(navPill)

        val instanceBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ABOVE, navPill.id)
                addRule(RelativeLayout.ALIGN_PARENT_START)
                bottomMargin = dp(14)
            }
        }
        instanceBox.addView(TextView(this).apply {
            text = "ACTIVE INSTANCE"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#CBD5E1"))
            letterSpacing = 0.16f
        })

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(2))
        }
        instanceTitle = TextView(this).apply {
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setShadowLayer(8f, 0f, 3f, Color.BLACK)
        }
        val pickVerBtn = Button(this).apply {
            text = "▾"
            textSize = 13f
            setTextColor(Color.WHITE)
            background = pillBg("#99111827", 16, "#40FFFFFF")
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { leftMargin = dp(10) }
            setOnClickListener { openPanel("versions", "Select Version") }
        }
        val editInstBtn = Button(this).apply {
            text = "✎"
            textSize = 12f
            setTextColor(Color.WHITE)
            background = pillBg("#99111827", 16, "#40FFFFFF")
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { leftMargin = dp(6) }
            setOnClickListener { showEditInstanceDialog() }
        }
        titleRow.addView(instanceTitle); titleRow.addView(pickVerBtn); titleRow.addView(editInstBtn)
        instanceBox.addView(titleRow)

        instanceMeta = TextView(this).apply { textSize = 12f; setTextColor(Color.parseColor("#E2E8F0")) }
        instanceRam = TextView(this).apply { textSize = 11f; setTextColor(Color.parseColor("#CBD5E1")); setPadding(0, dp(3), 0, 0) }
        instanceBox.addView(instanceMeta); instanceBox.addView(instanceRam)
        homeHud.addView(instanceBox)

        playBtn = Button(this).apply {
            id = View.generateViewId()
            text = "▶   PLAY"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = accentPillBg(26)
            layoutParams = RelativeLayout.LayoutParams(dp(168), dp(52)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                addRule(RelativeLayout.ALIGN_PARENT_END)
            }
            setOnClickListener { startLaunchModal() }
        }
        homeHud.addView(playBtn)

        homeSkinView = ZeinSkinView(this).apply {
            layoutParams = RelativeLayout.LayoutParams(dp(120), dp(155)).apply {
                addRule(RelativeLayout.ABOVE, playBtn.id)
                addRule(RelativeLayout.ALIGN_PARENT_END)
                rightMargin = dp(20); bottomMargin = dp(8)
            }
            setOnClickListener { openPanel("accounts", "Accounts & Skin") }
        }
        homeHud.addView(homeSkinView)
        root.addView(homeHud)

        overlayHost = buildOverlayHost()
        launchModal = buildLaunchModal()
        root.addView(overlayHost); root.addView(launchModal)
        setContentView(root)

        highlightDock("home")
        refreshHomeUI()
        fetchMojangVersions()
    }

    private fun buildOverlayHost(): FrameLayout {
        val host = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#B305080F"))
            visibility = View.GONE
            isClickable = true
            setPadding(dp(28), dp(18), dp(28), dp(18))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pillBg("#EB0D131F", 18, "#33FFFFFF")
            setPadding(dp(18), dp(14), dp(18), dp(14))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(10)) }
        overlayTitle = TextView(this).apply {
            textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        head.addView(overlayTitle)
        head.addView(Button(this).apply {
            text = "✕  Back to Home"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
            background = pillBg("#1E293B", 12, "#475569"); setPadding(dp(12), 0, dp(12), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32))
            setOnClickListener { closePanel() }
        })
        card.addView(head)

        val bodyFrame = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        panelBodies["mods"] = buildModsBody()
        panelBodies["versions"] = buildVersionsBody()
        panelBodies["accounts"] = buildAccountsBody()
        panelBodies["settings"] = buildSettingsBody()
        panelBodies["hub"] = buildHubBody()
        panelBodies.values.forEach { bodyFrame.addView(it) }
        card.addView(bodyFrame)
        host.addView(card)
        return host
    }

    private fun buildModsBody(): View {
        val scroll = ScrollView(this)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(10)) }
        bar.addView(Button(this).apply {
            text = "Enable All"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
            background = pillBg("#132033", 10, "#334155")
            layoutParams = LinearLayout.LayoutParams(dp(100), dp(34)).apply { rightMargin = dp(8) }
            setOnClickListener { store.getMods().forEach { store.setMod(it.key, true) }; renderMods() }
        })
        bar.addView(Button(this).apply {
            text = "Disable All"; textSize = 11f; isAllCaps = false; setTextColor(Color.parseColor("#FCA5A5"))
            background = pillBg("#261219", 10, "#7F1D1D")
            layoutParams = LinearLayout.LayoutParams(dp(100), dp(34))
            setOnClickListener { store.getMods().forEach { store.setMod(it.key, false) }; renderMods() }
        })
        wrap.addView(bar)
        modsListWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(modsListWrap)
        scroll.addView(wrap)
        return scroll
    }

    private fun buildVersionsBody(): View {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        val search = EditText(this).apply {
            hint = "Search version..."; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(12), dp(6), dp(12), dp(6)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { rightMargin = dp(8) }
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { versionSearch = s?.toString()?.trim() ?: ""; renderVersions() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        row.addView(search)
        listOf("release" to "Releases", "snapshot" to "Snapshots").forEachIndexed { i, (k, l) ->
            row.addView(Button(this).apply {
                text = l; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
                background = pillBg("#132033", 10, "#334155")
                layoutParams = LinearLayout.LayoutParams(dp(90), dp(34)).apply { if (i == 0) rightMargin = dp(6) }
                setOnClickListener { versionFilter = k; renderVersions() }
            })
        }
        wrap.addView(row)
        val scroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        versionsListWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(versionsListWrap); wrap.addView(scroll)
        return wrap
    }

    private fun buildAccountsBody(): View {
        val scroll = ScrollView(this)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(Button(this).apply {
            text = "+ Add New Profile"; textSize = 12f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accentPillBg(10)
            layoutParams = LinearLayout.LayoutParams(dp(160), dp(36)).apply { bottomMargin = dp(10) }
            setOnClickListener { showAddAccountDialog() }
        })
        accountsListWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(accountsListWrap); scroll.addView(wrap)
        return scroll
    }

    private fun buildSettingsBody(): View {
        val scroll = ScrollView(this)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val ramLabel = TextView(this).apply {
            text = "Allocated RAM: ${String.format("%.1f", store.ramMb / 1024f)} GB (${store.ramMb} MB)"
            textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
        }
        val seek = SeekBar(this).apply {
            max = 7; progress = ((store.ramMb / 1024) - 1).coerceIn(0, 7); setPadding(0, dp(8), 0, dp(12))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    store.ramMb = (p + 1) * 1024
                    ramLabel.text = "Allocated RAM: ${String.format("%.1f", store.ramMb / 1024f)} GB (${store.ramMb} MB)"
                    refreshHomeUI()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        wrap.addView(ramLabel); wrap.addView(seek)
        wrap.addView(TextView(this).apply { text = "Renderer"; textSize = 12f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(4), 0, dp(6)) })
        val renRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("ZeinGL", "MobileGlues", "ANGLE").forEachIndexed { i, r ->
            renRow.addView(Button(this).apply {
                text = r; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#132033", 10, "#334155")
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { if (i < 2) rightMargin = dp(6) }
                setOnClickListener { store.rendererName = r; refreshHomeUI(); Toast.makeText(this@MainActivity, "Renderer: $r", Toast.LENGTH_SHORT).show() }
            })
        }
        wrap.addView(renRow)
        wrap.addView(TextView(this).apply { text = "Button Accent Color"; textSize = 12f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(12), 0, dp(6)) })
        val colRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Cyan", "Coral", "Emerald", "Gold").forEachIndexed { i, t ->
            colRow.addView(Button(this).apply {
                text = t; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#132033", 10, "#334155")
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { if (i < 3) rightMargin = dp(6) }
                setOnClickListener { store.accentTheme = t; refreshHomeUI(); Toast.makeText(this@MainActivity, "Theme: $t", Toast.LENGTH_SHORT).show() }
            })
        }
        wrap.addView(colRow); scroll.addView(wrap)
        return scroll
    }

    private fun buildHubBody(): View {
        val scroll = ScrollView(this)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(8)) }
        top.addView(TextView(this).apply {
            text = "Featured Servers"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        top.addView(Button(this).apply {
            text = "+ Add Server"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
            background = accentPillBg(10); layoutParams = LinearLayout.LayoutParams(dp(110), dp(32))
            setOnClickListener { showAddServerDialog() }
        })
        wrap.addView(top)
        hubServersWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(hubServersWrap)
        wrap.addView(TextView(this).apply {
            text = "Console Log"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            setPadding(0, dp(12), 0, dp(6))
        })
        consoleText = TextView(this).apply {
            text = "[ZEIN] Launcher ready.\n"; textSize = 11f; typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#CBD5E1")); background = pillBg("#070B12", 10, "#1E293B")
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        wrap.addView(consoleText); scroll.addView(wrap)
        return scroll
    }

    private fun buildLaunchModal(): FrameLayout {
        val backdrop = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#CC05080F")); visibility = View.GONE; isClickable = true }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pillBg("#0D131F", 18, "#38BDF8"); setPadding(dp(18), dp(16), dp(18), dp(14))
            layoutParams = FrameLayout.LayoutParams(dp(420), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        left.addView(TextView(this).apply { text = "Launching Game"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        modalSub = TextView(this).apply { textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) }
        left.addView(modalSub); head.addView(left)
        modalPct = TextView(this).apply { text = "0%"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.parseColor("#38BDF8")) }
        head.addView(modalPct); card.addView(head)

        modalBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(10); bottomMargin = dp(6) }
        }
        card.addView(modalBar)
        modalStatus = TextView(this).apply { textSize = 11f; setTextColor(Color.parseColor("#CBD5E1")) }
        card.addView(modalStatus)

        modalLogScroll = ScrollView(this).apply {
            background = pillBg("#05080E", 8, "#1E293B"); setPadding(dp(8), dp(8), dp(8), dp(8)); visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(88)).apply { topMargin = dp(8) }
        }
        modalLog = TextView(this).apply { textSize = 10f; typeface = Typeface.MONOSPACE; setTextColor(Color.WHITE) }
        modalLogScroll.addView(modalLog); card.addView(modalLogScroll)

        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; setPadding(0, dp(10), 0, 0) }
        btns.addView(Button(this).apply {
            text = "Live Log"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#132033", 8, "#334155")
            layoutParams = LinearLayout.LayoutParams(dp(84), dp(32)).apply { rightMargin = dp(8) }
            setOnClickListener { modalLogScroll.visibility = if (modalLogScroll.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
        })
        btns.addView(Button(this).apply {
            text = "Close"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#261219", 8, "#7F1D1D")
            layoutParams = LinearLayout.LayoutParams(dp(76), dp(32))
            setOnClickListener { launchModal.visibility = View.GONE }
        })
        card.addView(btns); backdrop.addView(card)
        return backdrop
    }

    private fun openPanel(key: String, title: String) {
        overlayTitle.text = title
        panelBodies.forEach { (k, v) -> v.visibility = if (k == key) View.VISIBLE else View.GONE }
        overlayHost.visibility = View.VISIBLE
        highlightDock(key)
        when (key) {
            "mods" -> renderMods()
            "versions" -> renderVersions()
            "accounts" -> renderAccounts()
            "hub" -> renderHubServers()
        }
    }

    private fun closePanel() { overlayHost.visibility = View.GONE; highlightDock("home") }

    private fun highlightDock(activeKey: String) {
        dockNavBtns.forEach { (k, view) ->
            if (k == activeKey) {
                view.background = pillBg("#28FFFFFF", 18, "#55FFFFFF")
                dockNavLabels[k]?.setTextColor(Color.WHITE)
            } else {
                view.setBackgroundColor(Color.TRANSPARENT)
                dockNavLabels[k]?.setTextColor(Color.parseColor("#94A3B8"))
            }
        }
    }

    private fun refreshHomeUI() {
        val acc = store.activeAccount()
        topAvatar.skinColorName = acc.skinColor
        homeSkinView.skinColorName = acc.skinColor
        topPlayerName.text = "${acc.name}  ▾"
        instanceTitle.text = "${store.selectedVersion} ${store.instanceName}"
        instanceMeta.text = "${store.selectedVersion}  |  ${store.loaderType}  |  Java 21"
        val gb = String.format("%.1f", store.ramMb / 1024f)
        instanceRam.text = "● $gb GB RAM allocated   •   Renderer ${store.rendererName}"
        playBtn.background = accentPillBg(26)
    }

    private fun renderMods() {
        modsListWrap.removeAllViews()
        store.getMods().forEach { m ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = pillBg("#131C2B", 12, "#1E293B"); setPadding(dp(14), dp(10), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(this).apply { text = m.title; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
            col.addView(TextView(this).apply { text = m.desc; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
            val sw = Switch(this).apply {
                isChecked = m.enabled
                setOnCheckedChangeListener { _, on -> store.setMod(m.key, on); appendLog("[MOD] ${m.title} = ${if (on) "ON" else "OFF"}") }
            }
            row.addView(col); row.addView(sw); modsListWrap.addView(row)
        }
    }

    private fun renderVersions() {
        versionsListWrap.removeAllViews()
        allVersions.filter {
            it.type == versionFilter && (versionSearch.isEmpty() || it.id.contains(versionSearch, true))
        }.take(30).forEach { v ->
            val sel = v.id == store.selectedVersion
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = pillBg("#131C2B", 12, if (sel) "#38BDF8" else "#1E293B"); setPadding(dp(14), dp(10), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
            }
            row.addView(TextView(this).apply {
                text = "Minecraft ${v.id} (${v.type})"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(Button(this).apply {
                text = if (sel) "Selected" else "Select"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
                background = if (sel) accentPillBg(8) else pillBg("#1E293B", 8, "#475569")
                layoutParams = LinearLayout.LayoutParams(dp(86), dp(32))
                setOnClickListener { store.selectedVersion = v.id; refreshHomeUI(); closePanel() }
            })
            versionsListWrap.addView(row)
        }
    }

    private fun renderAccounts() {
        accountsListWrap.removeAllViews()
        store.getAccounts().forEach { acc ->
            val active = acc.id == store.activeAccountId
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = pillBg("#131C2B", 12, if (active) "#38BDF8" else "#1E293B"); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            row.addView(ZeinAvatarView(this).apply { skinColorName = acc.skinColor; layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(10) } })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(this).apply { text = acc.name; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
            col.addView(TextView(this).apply { text = "Skin: ${acc.skinColor}"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
            row.addView(col)
            row.addView(Button(this).apply {
                text = if (active) "Active" else "Use"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
                background = if (active) accentPillBg(8) else pillBg("#1E293B", 8, "#475569")
                layoutParams = LinearLayout.LayoutParams(dp(76), dp(32))
                setOnClickListener { store.activeAccountId = acc.id; refreshHomeUI(); renderAccounts() }
            })
            accountsListWrap.addView(row)
        }
    }

    private fun renderHubServers() {
        hubServersWrap.removeAllViews()
        store.getServers().forEach { s ->
            val active = s.ip == store.activeServerIp
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = pillBg("#131C2B", 12, if (active) "#38BDF8" else "#1E293B"); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
            col.addView(TextView(this).apply { text = s.name; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
            col.addView(TextView(this).apply { text = s.ip; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
            row.addView(col)
            row.addView(Button(this).apply {
                text = if (active) "Active" else "Select"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
                background = if (active) accentPillBg(8) else pillBg("#1E293B", 8, "#475569")
                layoutParams = LinearLayout.LayoutParams(dp(76), dp(32))
                setOnClickListener { store.activeServerIp = s.ip; renderHubServers() }
            })
            hubServersWrap.addView(row)
        }
    }

    private fun showEditInstanceDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(10), dp(18), 0) }
        val nameIn = EditText(this).apply { setText(store.instanceName); hint = "Instance Name" }
        val srvIn = EditText(this).apply { setText(store.activeServerIp); hint = "Server IP" }
        box.addView(nameIn); box.addView(srvIn)
        AlertDialog.Builder(this).setTitle("Edit Instance").setView(box)
            .setPositiveButton("Save") { _, _ ->
                store.instanceName = nameIn.text.toString().ifBlank { "ZeinClient" }
                store.activeServerIp = srvIn.text.toString().ifBlank { "play.zeinmc.net" }
                refreshHomeUI()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showAddAccountDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(10), dp(18), 0) }
        val nameIn = EditText(this).apply { hint = "Username (e.g. ZeinPro)" }
        val spin = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Frost", "Cyan", "Emerald", "Crimson", "Gold"))
        }
        box.addView(nameIn); box.addView(spin)
        AlertDialog.Builder(this).setTitle("New Profile").setView(box)
            .setPositiveButton("Create") { _, _ ->
                val list = store.getAccounts()
                val newAcc = ZeinAccount("acc_${System.currentTimeMillis()}", nameIn.text.toString().ifBlank { "ZeinUser" }, spin.selectedItem.toString())
                list.add(newAcc); store.saveAccounts(list); store.activeAccountId = newAcc.id
                refreshHomeUI(); renderAccounts()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showAddServerDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(10), dp(18), 0) }
        val nIn = EditText(this).apply { hint = "Server Name" }
        val ipIn = EditText(this).apply { hint = "Server IP" }
        box.addView(nIn); box.addView(ipIn)
        AlertDialog.Builder(this).setTitle("Add Server").setView(box)
            .setPositiveButton("Add") { _, _ ->
                val list = store.getServers()
                val ip = ipIn.text.toString().ifBlank { "play.zeinmc.net" }
                list.add(ZeinServer(nIn.text.toString().ifBlank { "Custom Server" }, ip))
                store.saveServers(list); store.activeServerIp = ip; renderHubServers()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun startLaunchModal() {
        val ver = store.selectedVersion
        modalLog.text = ""; modalSub.text = "MC $ver (${store.loaderType}) • ${store.ramMb}MB"
        modalBar.progress = 15; modalPct.text = "15%"; modalStatus.text = "Checking Mojang metadata for $ver..."
        launchModal.visibility = View.VISIBLE
        thread {
            try {
                val entry = allVersions.find { it.id == ver }
                val dir = File(filesDir, "zein_mc/versions/$ver").apply { mkdirs() }
                if (entry != null) {
                    val body = URL(entry.url).readText()
                    File(dir, "$ver.json").writeText(body)
                    val mc = JSONObject(body).optString("mainClass", "net.minecraft.client.main.Main")
                    runOnUiThread {
                        modalBar.progress = 100; modalPct.text = "100%"; modalStatus.text = "Verified Java metadata ($mc)"
                        modalLog.append("[ZEIN] Saved $ver.json\n[ZEIN] Active Mods: ${store.getMods().count { it.enabled }}\n")
                    }
                } else {
                    runOnUiThread { modalBar.progress = 100; modalPct.text = "100%"; modalStatus.text = "Profile ready ($ver)" }
                }
            } catch (e: Exception) {
                runOnUiThread { modalStatus.text = "Error: ${e.message}"; modalLog.append("[ERR] ${e.message}\n") }
            }
        }
    }

    private fun appendLog(msg: String) {
        runOnUiThread { if (::consoleText.isInitialized) consoleText.append("$msg\n") }
    }

    private fun fetchMojangVersions() {
        thread {
            try {
                val json = URL("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").readText()
                val arr = JSONObject(json).getJSONArray("versions")
                allVersions.clear()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    allVersions.add(McVersionItem(o.getString("id"), o.getString("type"), o.getString("url")))
                }
                val firstRel = allVersions.firstOrNull { it.type == "release" }
                if (firstRel != null && store.selectedVersion == "26.4.1") store.selectedVersion = firstRel.id
                runOnUiThread { refreshHomeUI() }
                appendLog("[ZEIN] Loaded ${allVersions.size} Mojang versions.")
            } catch (e: Exception) {
                appendLog("[ERR] Manifest: ${e.message}")
            }
        }
    }
}
