package com.zein.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread

class MainActivity : Activity() {

    companion object {
        private const val REQ_PICK_SKIN = 701
        private const val REQ_IMPORT_FILE = 702
    }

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
    private lateinit var modSearchBox: EditText
    private lateinit var profilesListWrap: LinearLayout
    private lateinit var versionsListWrap: LinearLayout
    private lateinit var accountsListWrap: LinearLayout
    private lateinit var accountsCountTag: TextView
    private lateinit var authFormContainer: FrameLayout
    private val authTabBtns = mutableMapOf<String, Button>()
    private val authForms = mutableMapOf<String, View>()
    private lateinit var msStatusText: TextView

    private lateinit var hudStudioWrap: LinearLayout
    private lateinit var consoleText: TextView

    private lateinit var launchModal: FrameLayout
    private lateinit var modalSub: TextView
    private lateinit var modalStatus: TextView
    private lateinit var modalPct: TextView
    private lateinit var modalBar: ProgressBar
    private lateinit var modalLog: TextView
    private lateinit var modalLogScroll: ScrollView

    private val allVersions = mutableListOf<McVersionItem>()
    private var modsSubMode = "browse"
    private var modProjectType = "mod"
    private var importTargetType = "mod"
    private var versionSearch = ""
    private var pickingSkinForAccId: String? = null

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
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        })

        val homeHud = RelativeLayout(this).apply {
            setPadding(dp(20), dp(14), dp(20), dp(14))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val accPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = pillBg("#AA111827", 22, "#38FFFFFF"); setPadding(dp(8), dp(6), dp(14), dp(6))
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP); addRule(RelativeLayout.ALIGN_PARENT_START)
            }
            setOnClickListener { openPanel("accounts", "Accounts & Skins") }
        }
        topAvatar = ZeinAvatarView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { rightMargin = dp(8) } }
        topPlayerName = TextView(this).apply { textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) }
        accPill.addView(topAvatar); accPill.addView(topPlayerName)
        homeHud.addView(accPill)

        val topRight = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP); addRule(RelativeLayout.ALIGN_PARENT_END)
            }
        }
        topRight.addView(Button(this).apply {
            text = "HUD"; textSize = 11f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = pillBg("#AA111827", 18, "#38FFFFFF"); setPadding(dp(12), 0, dp(12), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply { rightMargin = dp(8) }
            setOnClickListener { openPanel("hud", "Zein PvP HUD Studio") }
        })
        topRight.addView(Button(this).apply {
            text = "Import"; textSize = 11f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = pillBg("#AA111827", 18, "#38FFFFFF"); setPadding(dp(12), 0, dp(12), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36))
            setOnClickListener { openPanel("import", "Import Hub & Console") }
        })
        homeHud.addView(topRight)

        val navPill = LinearLayout(this).apply {
            id = View.generateViewId(); orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = pillBg("#CC0B111C", 26, "#30FFFFFF"); setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); addRule(RelativeLayout.ALIGN_PARENT_START)
            }
        }
        listOf(
            Triple("home", "⌂", "Home"),
            Triple("mods", "⬇", "Mods"),
            Triple("accounts", "◈", "Accounts"),
            Triple("settings", "⚙", "Settings")
        ).forEach { (key, icon, label) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(14), dp(4), dp(14), dp(4))
                layoutParams = LinearLayout.LayoutParams(dp(74), dp(42))
                setOnClickListener { if (key == "home") closePanel() else openPanel(key, label) }
            }
            val ic = TextView(this).apply { text = icon; textSize = 13f; gravity = Gravity.CENTER; setTextColor(Color.WHITE) }
            val lb = TextView(this).apply { text = label; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER }
            item.addView(ic); item.addView(lb)
            dockNavBtns[key] = item; dockNavLabels[key] = lb; navPill.addView(item)
        }
        homeHud.addView(navPill)

        val instanceBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                addRule(RelativeLayout.ABOVE, navPill.id); addRule(RelativeLayout.ALIGN_PARENT_START); bottomMargin = dp(14)
            }
        }
        instanceBox.addView(TextView(this).apply {
            text = "ACTIVE INSTANCE"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#CBD5E1")); letterSpacing = 0.16f
        })
        val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        instanceTitle = TextView(this).apply {
            textSize = 26f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); setShadowLayer(8f, 0f, 3f, Color.BLACK)
        }
        titleRow.addView(instanceTitle)
        titleRow.addView(Button(this).apply {
            text = "▾"; textSize = 13f; setTextColor(Color.WHITE); background = pillBg("#99111827", 16, "#40FFFFFF")
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { leftMargin = dp(10) }
            setOnClickListener { openPanel("profiles", "Profiles & Versions") }
        })
        titleRow.addView(Button(this).apply {
            text = "✎"; textSize = 12f; setTextColor(Color.WHITE); background = pillBg("#99111827", 16, "#40FFFFFF")
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { leftMargin = dp(6) }
            setOnClickListener { showEditProfileDialog() }
        })
        instanceBox.addView(titleRow)
        instanceMeta = TextView(this).apply { textSize = 12f; setTextColor(Color.parseColor("#E2E8F0")) }
        instanceRam = TextView(this).apply { textSize = 11f; setTextColor(Color.parseColor("#CBD5E1")); setPadding(0, dp(3), 0, 0) }
        instanceBox.addView(instanceMeta); instanceBox.addView(instanceRam)
        homeHud.addView(instanceBox)

        playBtn = Button(this).apply {
            id = View.generateViewId(); text = "▶   PLAY"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accentPillBg(26)
            layoutParams = RelativeLayout.LayoutParams(dp(168), dp(52)).apply {
                addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); addRule(RelativeLayout.ALIGN_PARENT_END)
            }
            setOnClickListener { startLaunchModal() }
        }
        homeHud.addView(playBtn)

        homeSkinView = ZeinSkinView(this).apply {
            layoutParams = RelativeLayout.LayoutParams(dp(120), dp(165)).apply {
                addRule(RelativeLayout.ABOVE, playBtn.id); addRule(RelativeLayout.ALIGN_PARENT_END); rightMargin = dp(20); bottomMargin = dp(8)
            }
            setOnClickListener { openPanel("accounts", "Accounts & Skins") }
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
            setBackgroundColor(Color.parseColor("#B305080F")); visibility = View.GONE; isClickable = true
            setPadding(dp(22), dp(14), dp(22), dp(14))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pillBg("#EB0D131F", 18, "#33FFFFFF"); setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(8)) }
        overlayTitle = TextView(this).apply {
            textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        head.addView(overlayTitle)
        head.addView(Button(this).apply {
            text = "✕  Home"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#1E293B", 12, "#475569")
            setPadding(dp(12), 0, dp(12), 0); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32))
            setOnClickListener { closePanel() }
        })
        card.addView(head)

        val bodyFrame = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        panelBodies["mods"] = buildModsBody()
        panelBodies["profiles"] = buildProfilesBody()
        panelBodies["accounts"] = buildAccountsBody()
        panelBodies["settings"] = buildSettingsBody()
        panelBodies["hud"] = buildHudBody()
        panelBodies["import"] = buildImportBody()
        panelBodies.values.forEach { bodyFrame.addView(it) }
        card.addView(bodyFrame); host.addView(card)
        return host
    }

    private fun buildAccountsBody(): View {
        val split = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        // Left: Saved Accounts List
        val leftCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pillBg("#090E18", 14, "#1E293B"); setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.46f).apply { rightMargin = dp(10) }
        }
        val leftHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(8)) }
        leftHead.addView(TextView(this).apply { text = "Accounts"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
        accountsCountTag = TextView(this).apply {
            textSize = 10f; setTextColor(Color.parseColor("#CBD5E1")); background = pillBg("#1E293B", 8, "#334155"); setPadding(dp(8), dp(3), dp(8), dp(3))
        }
        leftHead.addView(accountsCountTag); leftCol.addView(leftHead)

        val accScroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        accountsListWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        accScroll.addView(accountsListWrap); leftCol.addView(accScroll)

        leftCol.addView(Button(this).apply {
            text = "Upload Skin (.png) for Active"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
            background = pillBg("#132033", 10, "#06B6D4"); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)).apply { topMargin = dp(6) }
            setOnClickListener {
                pickingSkinForAccId = store.activeAccount().id
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/png" }, REQ_PICK_SKIN)
            }
        })

        // Right: Add Account (Microsoft | Ely.by | Offline)
        val rightCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pillBg("#090E18", 14, "#1E293B"); setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.54f)
        }
        rightCol.addView(TextView(this).apply { text = "Add Account"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); setPadding(0, 0, 0, dp(8)) })

        val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(10)) }
        listOf("microsoft" to "Microsoft", "elyby" to "Ely.by", "offline" to "Offline").forEachIndexed { idx, (key, lbl) ->
            val b = Button(this).apply {
                text = lbl; textSize = 11f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { if (idx < 2) rightMargin = dp(6) }
                setOnClickListener { switchAuthTab(key) }
            }
            authTabBtns[key] = b; tabRow.addView(b)
        }
        rightCol.addView(tabRow)

        val formScroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        authFormContainer = FrameLayout(this)

        // 1. Offline Form
        val offForm = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        offForm.addView(TextView(this).apply { text = "Add Offline Mode"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        offForm.addView(TextView(this).apply { text = "Local profile for single-player, LAN, and offline servers."; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(2), 0, dp(10)) })
        val offUserIn = EditText(this).apply {
            hint = "Username (3-16 chars)"; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(12), dp(8), dp(12), dp(8)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)).apply { bottomMargin = dp(12) }
        }
        offForm.addView(offUserIn)
        offForm.addView(Button(this).apply {
            text = "Add Offline Profile"; textSize = 12f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accentPillBg(10); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40))
            setOnClickListener {
                try {
                    val acc = ZeinAuth.createOffline(offUserIn.text.toString())
                    val list = store.getAccounts(); list.add(acc); store.saveAccounts(list); store.activeAccountId = acc.id
                    offUserIn.setText(""); refreshHomeUI(); renderAccounts()
                    Toast.makeText(this@MainActivity, "Active offline account: ${acc.name}", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) { Toast.makeText(this@MainActivity, e.message, Toast.LENGTH_SHORT).show() }
            }
        })

        // 2. Ely.by Form
        val elyForm = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        elyForm.addView(TextView(this).apply { text = "Sign in with Ely.by"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        elyForm.addView(TextView(this).apply { text = "Custom skins & Ely.by account authentication."; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(2), 0, dp(8)) })
        val elyUser = EditText(this).apply {
            hint = "Ely.by username or email"; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(12), dp(8), dp(12), dp(8)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)).apply { bottomMargin = dp(8) }
        }
        val elyPassRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(10)) }
        val elyPass = EditText(this).apply {
            hint = "Password"; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(12), dp(8), dp(12), dp(8)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { rightMargin = dp(6) }
        }
        val ely2Fa = EditText(this).apply {
            hint = "2FA Code (optional)"; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(10), dp(8), dp(10), dp(8)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 0.9f)
        }
        elyPassRow.addView(elyPass); elyPassRow.addView(ely2Fa)
        val elyBtn = Button(this).apply {
            text = "Sign in with Ely.by"; textSize = 12f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accentPillBg(10); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40))
        }
        elyBtn.setOnClickListener {
            elyBtn.isEnabled = false; elyBtn.text = "Signing in..."
            thread {
                try {
                    val acc = ZeinAuth.signInElyBy(this, elyUser.text.toString(), elyPass.text.toString(), ely2Fa.text.toString())
                    val list = store.getAccounts(); list.add(acc); store.saveAccounts(list); store.activeAccountId = acc.id
                    runOnUiThread {
                        elyPass.setText(""); elyBtn.isEnabled = true; elyBtn.text = "Sign in with Ely.by"
                        refreshHomeUI(); renderAccounts()
                        Toast.makeText(this, "Signed in Ely.by: ${acc.name}", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        elyBtn.isEnabled = true; elyBtn.text = "Sign in with Ely.by"
                        Toast.makeText(this, "Ely.by: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        elyForm.addView(elyUser); elyForm.addView(elyPassRow); elyForm.addView(elyBtn)

        // 3. Microsoft Form
        val msForm = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        msForm.addView(TextView(this).apply { text = "Sign in with Microsoft"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        msForm.addView(TextView(this).apply { text = "Official Xbox Live & Minecraft Java auth (needs approved Azure Client ID)."; textSize = 10f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(2), 0, dp(8)) })
        val msCidIn = EditText(this).apply {
            setText(store.msClientId); hint = "Azure App Client ID (GUID)"; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(12), dp(8), dp(12), dp(8)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)).apply { bottomMargin = dp(8) }
        }
        msStatusText = TextView(this).apply { text = ""; textSize = 11f; setTextColor(Color.parseColor("#38BDF8")); setPadding(0, 0, 0, dp(8)) }
        val msBtn = Button(this).apply {
            text = "Continue with Microsoft"; textSize = 12f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accentPillBg(10); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40))
        }
        msBtn.setOnClickListener {
            val cid = msCidIn.text.toString().trim()
            store.msClientId = cid
            msBtn.isEnabled = false; msStatusText.text = "Requesting device code..."
            thread {
                try {
                    val dc = ZeinAuth.requestMicrosoftDeviceCode(cid)
                    runOnUiThread {
                        msStatusText.text = "Enter code: ${dc.userCode} at ${dc.verifyUri}"
                        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dc.verifyUri))) }
                    }
                    val acc = ZeinAuth.completeMicrosoftLogin(this, cid, dc.deviceCode, dc.intervalSec)
                    val list = store.getAccounts(); list.add(acc); store.saveAccounts(list); store.activeAccountId = acc.id
                    runOnUiThread {
                        msBtn.isEnabled = true; msStatusText.text = "Signed in as ${acc.name}!"
                        refreshHomeUI(); renderAccounts()
                    }
                } catch (e: Exception) {
                    runOnUiThread { msBtn.isEnabled = true; msStatusText.text = "Error: ${e.message}" }
                }
            }
        }
        msForm.addView(msCidIn); msForm.addView(msStatusText); msForm.addView(msBtn)

        authForms["microsoft"] = msForm; authForms["elyby"] = elyForm; authForms["offline"] = offForm
        authForms.values.forEach { authFormContainer.addView(it) }
        formScroll.addView(authFormContainer); rightCol.addView(formScroll)

        split.addView(leftCol); split.addView(rightCol)
        switchAuthTab("offline")
        return split
    }

    private fun switchAuthTab(key: String) {
        authForms.forEach { (k, v) -> v.visibility = if (k == key) View.VISIBLE else View.GONE }
        authTabBtns.forEach { (k, b) ->
            b.background = if (k == key) accentPillBg(10) else pillBg("#131C2B", 10, "#334155")
        }
    }

    private fun buildModsBody(): View {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val topTabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        listOf("browse" to "Modrinth Browse", "installed" to "Installed").forEach { (m, l) ->
            topTabs.addView(Button(this).apply {
                text = l; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#132033", 10, "#334155")
                layoutParams = LinearLayout.LayoutParams(dp(135), dp(32)).apply { rightMargin = dp(6) }
                setOnClickListener { modsSubMode = m; refreshModsTab() }
            })
        }
        listOf("mod" to "Mods", "resourcepack" to "Packs", "shader" to "Shaders").forEach { (t, l) ->
            topTabs.addView(Button(this).apply {
                text = l; textSize = 11f; isAllCaps = false; setTextColor(Color.parseColor("#38BDF8")); background = pillBg("#091521", 10, "#155E75")
                layoutParams = LinearLayout.LayoutParams(dp(76), dp(32)).apply { rightMargin = dp(5) }
                setOnClickListener { modProjectType = t; refreshModsTab() }
            })
        }
        wrap.addView(topTabs)
        val searchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        modSearchBox = EditText(this).apply {
            hint = "Search Modrinth (e.g. sodium, iris, bsl)..."; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(12), dp(6), dp(12), dp(6)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { rightMargin = dp(8) }
        }
        searchRow.addView(modSearchBox)
        searchRow.addView(Button(this).apply {
            text = "Search"; textSize = 11f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accentPillBg(10); layoutParams = LinearLayout.LayoutParams(dp(90), dp(36))
            setOnClickListener { modsSubMode = "browse"; refreshModsTab() }
        })
        wrap.addView(searchRow)
        val scroll = ScrollView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        modsListWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(modsListWrap); wrap.addView(scroll)
        return wrap
    }

    private fun buildProfilesBody(): View {
        val scroll = ScrollView(this)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(8)) }
        top.addView(Button(this).apply {
            text = "+ New Profile"; textSize = 11f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accentPillBg(10); layoutParams = LinearLayout.LayoutParams(dp(125), dp(34)).apply { rightMargin = dp(8) }
            setOnClickListener { showAddProfileDialog() }
        })
        val search = EditText(this).apply {
            hint = "Filter Mojang versions..."; textSize = 12f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = pillBg("#070B12", 10, "#334155"); setPadding(dp(10), dp(6), dp(10), dp(6)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { versionSearch = s?.toString()?.trim() ?: ""; renderVersionsList() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        top.addView(search); wrap.addView(top)
        profilesListWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(profilesListWrap)
        wrap.addView(TextView(this).apply { text = "Quick Switch Mojang Version"; textSize = 12f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(10), 0, dp(6)) })
        versionsListWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(versionsListWrap); scroll.addView(wrap)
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
                    store.ramMb = (p + 1) * 1024; ramLabel.text = "Allocated RAM: ${String.format("%.1f", store.ramMb / 1024f)} GB (${store.ramMb} MB)"; refreshHomeUI()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        wrap.addView(ramLabel); wrap.addView(seek)
        wrap.addView(TextView(this).apply { text = "Java Renderer"; textSize = 12f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(4), 0, dp(6)) })
        val renRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("MobileGlues", "GL4ES", "ANGLE", "Zink").forEachIndexed { i, r ->
            renRow.addView(Button(this).apply {
                text = r; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#132033", 10, "#334155")
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { if (i < 3) rightMargin = dp(6) }
                setOnClickListener { store.rendererName = r; refreshHomeUI(); Toast.makeText(this@MainActivity, "Renderer: $r", Toast.LENGTH_SHORT).show() }
            })
        }
        wrap.addView(renRow)
        wrap.addView(TextView(this).apply { text = "Accent Color"; textSize = 12f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(12), 0, dp(6)) })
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

    private fun buildHudBody(): View {
        val scroll = ScrollView(this)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(TextView(this).apply { text = "Saved into zein-hud-config.json for ZeinClient.jar"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, 0, 0, dp(10)) })
        hudStudioWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(hudStudioWrap); scroll.addView(wrap)
        return wrap
    }

    private fun buildImportBody(): View {
        val scroll = ScrollView(this)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(10)) }
        listOf("mod" to "Import Mod (.jar)", "resourcepack" to "Import Pack (.zip)", "shader" to "Import Shader (.zip)").forEachIndexed { i, (t, lbl) ->
            row.addView(Button(this).apply {
                text = lbl; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = pillBg("#132033", 10, "#06B6D4")
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { if (i < 2) rightMargin = dp(8) }
                setOnClickListener {
                    importTargetType = t
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }, REQ_IMPORT_FILE)
                }
            })
        }
        wrap.addView(row)
        consoleText = TextView(this).apply {
            text = "[ZEIN] Auth (Offline / Ely.by / Microsoft) + Modrinth ready.\n"; textSize = 11f; typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#CBD5E1")); background = pillBg("#070B12", 10, "#1E293B"); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        wrap.addView(consoleText); scroll.addView(wrap)
        return scroll
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if (requestCode == REQ_PICK_SKIN) {
            val accId = pickingSkinForAccId ?: store.activeAccount().id
            runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    val bmp = BitmapFactory.decodeStream(input) ?: return
                    val norm = ZeinSkinHelper.normalizeSkin(bmp)
                    val outDir = File(filesDir, "skins").apply { mkdirs() }
                    FileOutputStream(File(outDir, "$accId.png")).use { norm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                    refreshHomeUI(); renderAccounts()
                    Toast.makeText(this, "Skin updated!", Toast.LENGTH_SHORT).show()
                }
            }
        } else if (requestCode == REQ_IMPORT_FILE) {
            val prof = store.activeProfile()
            var fileName = "imported_${System.currentTimeMillis()}.jar"
            contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) fileName = c.getString(idx)
            }
            val dest = File(ZeinBackend.folderForType(this, prof.id, importTargetType), fileName)
            contentResolver.openInputStream(uri)?.use { inp -> dest.outputStream().use { out -> inp.copyTo(out) } }
            appendLog("[IMPORT] Saved $fileName")
            Toast.makeText(this, "Imported $fileName!", Toast.LENGTH_SHORT).show()
        }
    }
