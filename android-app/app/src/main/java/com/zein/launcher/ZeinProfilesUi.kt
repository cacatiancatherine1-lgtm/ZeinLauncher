package com.zein.launcher

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

object ZeinProfilesUi {

    private lateinit var cardsRow: LinearLayout
    private lateinit var configTitle: TextView
    private lateinit var configPath: TextView
    private lateinit var nameInput: EditText
    private lateinit var loaderFabricBtn: Button
    private lateinit var loaderVanillaBtn: Button
    private val presetBtns = mutableMapOf<String, Button>()
    private val iconBtns = mutableMapOf<String, Button>()
    private lateinit var verPickBtn: Button

    private var editingProfileId: String = ""
    private var draftLoader = "Fabric"
    private var draftPreset = "Balanced"
    private var draftIcon = "⚡"
    private var draftMcVer = "1.21.1"

    private fun dp(ctx: Activity, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    private fun pill(ctx: Activity, fill: String, r: Int = 12, stroke: String = "#1E293B"): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fill))
            cornerRadius = dp(ctx, r).toFloat()
            setStroke(dp(ctx, 1), Color.parseColor(stroke))
        }
    }

    private fun accent(ctx: Activity, store: ZeinStore, r: Int = 10): GradientDrawable {
        val (c1, c2) = store.accentColors()
        return GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.parseColor(c1), Color.parseColor(c2)))
            .apply { cornerRadius = dp(ctx, r).toFloat() }
    }

    fun build(
        ctx: Activity,
        store: ZeinStore,
        onRefreshHome: () -> Unit,
        onLaunch: () -> Unit,
        onClose: () -> Unit,
        onShowVersions: (onPicked: (String) -> Unit) -> Unit
    ): View {
        val root = ScrollView(ctx)
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        // Header
        val head = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(ctx, 8))
        }
        val titleCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(ctx).apply { text = "Play & Profiles"; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        titleCol.addView(TextView(ctx).apply { text = "Switch, configure, and launch your Zein Minecraft instances."; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
        head.addView(titleCol)
        head.addView(Button(ctx).apply {
            text = "+ New Profile"; textSize = 11f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accent(ctx, store, 10); layoutParams = LinearLayout.LayoutParams(dp(ctx, 118), dp(ctx, 34))
            setOnClickListener {
                val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(ctx, 16), dp(ctx, 8), dp(ctx, 16), 0) }
                val nIn = EditText(ctx).apply { hint = "Profile Name (e.g. Zein SMP)" }
                val vIn = EditText(ctx).apply { setText("1.21.1"); hint = "MC Version" }
                box.addView(nIn); box.addView(vIn)
                AlertDialog.Builder(ctx).setTitle("Create Profile").setView(box)
                    .setPositiveButton("Create") { _, _ ->
                        val list = store.getProfiles()
                        val np = ZeinProfile("prof_${System.currentTimeMillis()}", nIn.text.toString().ifBlank { "Zein Custom" }, vIn.text.toString().ifBlank { "1.21.1" }, "Fabric", "Balanced", "Java 21", "★")
                        list.add(np); store.saveProfiles(list); store.activeProfileId = np.id
                        render(ctx, store, onRefreshHome, onLaunch, onClose)
                        onRefreshHome()
                    }.setNegativeButton("Cancel", null).show()
            }
        })
        wrap.addView(head)

        // Horizontal Profile Cards Scroller
        val hScroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(ctx, 10) }
        }
        cardsRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        hScroll.addView(cardsRow)
        wrap.addView(hScroll)

        // Configure Panel
        val cfg = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; background = pill(ctx, "#090E18", 14, "#1E293B")
            setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12))
        }
        val cfgHead = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val cfgTitleCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        configTitle = TextView(ctx).apply { textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) }
        configPath = TextView(ctx).apply { textSize = 10f; setTextColor(Color.parseColor("#64748B")) }
        cfgTitleCol.addView(configTitle); cfgTitleCol.addView(configPath)
        cfgHead.addView(cfgTitleCol)

        cfgHead.addView(Button(ctx).apply {
            text = "Files"; textSize = 10f; isAllCaps = false; setTextColor(Color.WHITE); background = pill(ctx, "#131C2B", 8, "#334155")
            layoutParams = LinearLayout.LayoutParams(dp(ctx, 64), dp(ctx, 30)).apply { rightMargin = dp(ctx, 6) }
            setOnClickListener {
                AlertDialog.Builder(ctx).setTitle("Profile Files")
                    .setMessage(ZeinBackend.inspectFilesText(ctx, editingProfileId))
                    .setPositiveButton("OK", null).show()
            }
        })
        cfgHead.addView(Button(ctx).apply {
            text = "Save Changes"; textSize = 10f; isAllCaps = false; setTextColor(Color.WHITE); background = pill(ctx, "#131C2B", 8, "#06B6D4")
            layoutParams = LinearLayout.LayoutParams(dp(ctx, 98), dp(ctx, 30)).apply { rightMargin = dp(ctx, 6) }
            setOnClickListener {
                saveDraft(ctx, store, onRefreshHome, onLaunch, onClose)
                Toast.makeText(ctx, "Saved profile!", Toast.LENGTH_SHORT).show()
            }
        })
        cfgHead.addView(Button(ctx).apply {
            text = "▶ Launch"; textSize = 11f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            background = accent(ctx, store, 8); layoutParams = LinearLayout.LayoutParams(dp(ctx, 88), dp(ctx, 30))
            setOnClickListener {
                saveDraft(ctx, store, onRefreshHome, onLaunch, onClose)
                store.activeProfileId = editingProfileId
                onRefreshHome(); onLaunch()
            }
        })
        cfg.addView(cfgHead)

        // Two-Column Form inside Configure
        val cols = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(ctx, 10), 0, 0) }
        val leftForm = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(ctx, 12) }
        }
        leftForm.addView(TextView(ctx).apply { text = "Profile Name"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
        nameInput = EditText(ctx).apply {
            textSize = 12f; setTextColor(Color.WHITE); background = pill(ctx, "#070B12", 8, "#334155")
            setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 10), dp(ctx, 6)); isSingleLine = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 36)).apply { topMargin = dp(ctx, 4); bottomMargin = dp(ctx, 8) }
        }
        leftForm.addView(nameInput)

        leftForm.addView(TextView(ctx).apply { text = "Mod Loader & Minecraft Version"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
        val loaderRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(ctx, 4), 0, 0) }
        loaderFabricBtn = Button(ctx).apply {
            text = "Fabric"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 32), 1f).apply { rightMargin = dp(ctx, 6) }
            setOnClickListener { draftLoader = "Fabric"; refreshDraftButtons(ctx, store) }
        }
        loaderVanillaBtn = Button(ctx).apply {
            text = "Vanilla"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 32), 1f).apply { rightMargin = dp(ctx, 6) }
            setOnClickListener { draftLoader = "Vanilla"; refreshDraftButtons(ctx, store) }
        }
        verPickBtn = Button(ctx).apply {
            textSize = 11f; isAllCaps = false; setTextColor(Color.parseColor("#38BDF8")); background = pill(ctx, "#070B12", 8, "#334155")
            layoutParams = LinearLayout.LayoutParams(dp(ctx, 76), dp(ctx, 32))
            setOnClickListener {
                onShowVersions { picked -> draftMcVer = picked; verPickBtn.text = picked }
            }
        }
        loaderRow.addView(loaderFabricBtn); loaderRow.addView(loaderVanillaBtn); loaderRow.addView(verPickBtn)
        leftForm.addView(loaderRow)

        val rightForm = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        rightForm.addView(TextView(ctx).apply { text = "Optimization Preset"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
        val pRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(ctx, 4), 0, dp(ctx, 8)) }
        presetBtns.clear()
        listOf("Low-End", "Balanced", "Competitive").forEachIndexed { i, pName ->
            val b = Button(ctx).apply {
                text = pName; textSize = 10f; isAllCaps = false; setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 32), 1f).apply { if (i < 2) rightMargin = dp(ctx, 5) }
                setOnClickListener { draftPreset = pName; refreshDraftButtons(ctx, store) }
            }
            presetBtns[pName] = b; pRow.addView(b)
        }
        rightForm.addView(pRow)

        rightForm.addView(TextView(ctx).apply { text = "Profile Icon"; textSize = 11f; setTextColor(Color.parseColor("#94A3B8")) })
        val iRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(ctx, 4), 0, 0) }
        iconBtns.clear()
        listOf("⚡", "⚔", "🛡", "❄", "🔥", "★").forEachIndexed { i, ic ->
            val b = Button(ctx).apply {
                text = ic; textSize = 13f; setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(dp(ctx, 36), dp(ctx, 32)).apply { if (i < 5) rightMargin = dp(ctx, 5) }
                setOnClickListener { draftIcon = ic; refreshDraftButtons(ctx, store) }
            }
            iconBtns[ic] = b; iRow.addView(b)
        }
        rightForm.addView(iRow)

        cols.addView(leftForm); cols.addView(rightForm)
        cfg.addView(cols)
        wrap.addView(cfg)
        root.addView(wrap)
        return root
    }

    fun render(
        ctx: Activity,
        store: ZeinStore,
        onRefreshHome: () -> Unit,
        onLaunch: () -> Unit,
        onClose: () -> Unit
    ) {
        val list = store.getProfiles()
        if (editingProfileId.isEmpty() || list.none { it.id == editingProfileId }) {
            editingProfileId = store.activeProfile().id
        }
        val activeId = store.activeProfile().id
        cardsRow.removeAllViews()

        list.forEach { p ->
            val isEditing = p.id == editingProfileId
            val isActive = p.id == activeId
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                background = pill(ctx, "#121A2A", 14, if (isEditing) "#06B6D4" else "#1E293B")
                setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10))
                layoutParams = LinearLayout.LayoutParams(dp(ctx, 200), ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = dp(ctx, 8) }
                setOnClickListener { editingProfileId = p.id; render(ctx, store, onRefreshHome, onLaunch, onClose) }
            }
            val top = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            top.addView(TextView(ctx).apply { text = "${p.icon} ${p.name}"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
            if (isActive) {
                top.addView(TextView(ctx).apply { text = "ACTIVE"; textSize = 9f; setTextColor(Color.parseColor("#10B981")) })
            }
            card.addView(top)
            card.addView(TextView(ctx).apply {
                text = "${p.mcVersion} • ${p.loader} • ${p.preset}"
                textSize = 10f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(ctx, 4), 0, dp(ctx, 8))
            })

            val btns = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            btns.addView(Button(ctx).apply {
                text = if (isActive) "▶ Play" else "Select"; textSize = 10f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                background = if (isActive) accent(ctx, store, 8) else pill(ctx, "#1E293B", 8, "#475569")
                layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 30), 1f).apply { rightMargin = dp(ctx, 6) }
                setOnClickListener {
                    store.activeProfileId = p.id; editingProfileId = p.id; onRefreshHome()
                    if (isActive) onLaunch() else render(ctx, store, onRefreshHome, onLaunch, onClose)
                }
            })
            if (list.size > 1) {
                btns.addView(Button(ctx).apply {
                    text = "✕"; textSize = 10f; setTextColor(Color.parseColor("#FCA5A5")); background = pill(ctx, "#261219", 8, "#7F1D1D")
                    layoutParams = LinearLayout.LayoutParams(dp(ctx, 32), dp(ctx, 30))
                    setOnClickListener {
                        val updated = store.getProfiles().filterNot { it.id == p.id }
                        store.saveProfiles(updated)
                        if (store.activeProfileId == p.id) store.activeProfileId = updated.first().id
                        editingProfileId = store.activeProfile().id
                        onRefreshHome(); render(ctx, store, onRefreshHome, onLaunch, onClose)
                    }
                })
            }
            card.addView(btns)
            cardsRow.addView(card)
        }

        val cur = list.find { it.id == editingProfileId } ?: list.first()
        configTitle.text = "Configure: ${cur.name}"
        configPath.text = "instances/${cur.id} • ${cur.mcVersion} (${cur.loader})"
        nameInput.setText(cur.name)
        draftLoader = cur.loader; draftPreset = cur.preset; draftIcon = cur.icon; draftMcVer = cur.mcVersion
        verPickBtn.text = draftMcVer
        refreshDraftButtons(ctx, store)
    }

    private fun refreshDraftButtons(ctx: Activity, store: ZeinStore) {
        loaderFabricBtn.background = if (draftLoader == "Fabric") accent(ctx, store, 8) else pill(ctx, "#131C2B", 8, "#334155")
        loaderVanillaBtn.background = if (draftLoader == "Vanilla") accent(ctx, store, 8) else pill(ctx, "#131C2B", 8, "#334155")
        presetBtns.forEach { (k, b) -> b.background = if (k == draftPreset) accent(ctx, store, 8) else pill(ctx, "#131C2B", 8, "#334155") }
        iconBtns.forEach { (k, b) -> b.background = if (k == draftIcon) accent(ctx, store, 8) else pill(ctx, "#131C2B", 8, "#334155") }
    }

    private fun saveDraft(ctx: Activity, store: ZeinStore, onRefreshHome: () -> Unit, onLaunch: () -> Unit, onClose: () -> Unit) {
        val list = store.getProfiles()
        list.find { it.id == editingProfileId }?.apply {
            name = nameInput.text.toString().ifBlank { name }
            loader = draftLoader; preset = draftPreset; icon = draftIcon; mcVersion = draftMcVer
        }
        store.saveProfiles(list); onRefreshHome(); render(ctx, store, onRefreshHome, onLaunch, onClose)
    }
}
