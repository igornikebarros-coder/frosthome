package com.igor.frosthome.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil

/** Guarda tudo em SharedPreferences (JSON simples). Também exporta/importa temas e backups. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("frosthome", Context.MODE_PRIVATE)

    data class Saved(
        val drawer: List<String>,
        val folders: Map<String, Folder>,
        val home: List<HomeItem>,
        val pageCount: Int,
        val dock: List<String>,
        val settings: Settings,
        val hidden: Set<String>,
        val tabs: List<DrawerTab>,
        val overrides: Map<String, IconOverride>,
        val stacks: Map<String, List<Int>>,
        val pairs: Map<String, Pair<String, String>>,
        val firstRun: Boolean,
    )

    fun load(): Saved {
        val firstRun = !prefs.contains("drawer")
        val settingsJson = JSONObject(prefs.getString("settings", "{}") ?: "{}")
        val settings = settingsFrom(settingsJson)
        val home: List<HomeItem>
        val pages: Int
        if (prefs.contains("homeItems")) {
            home = homeFrom(JSONArray(prefs.getString("homeItems", "[]") ?: "[]"))
            pages = prefs.getInt("pageCount", 1)
        } else {
            home = migrateHome(settings, settingsJson.optBoolean("showClock", true), firstRun)
            pages = 1
        }
        return Saved(
            drawer = strings(prefs.getString("drawer", "[]")),
            folders = foldersFrom(JSONArray(prefs.getString("folders", "[]") ?: "[]")),
            home = home,
            pageCount = pages.coerceAtLeast(1),
            dock = strings(prefs.getString("dock", "[]")),
            settings = settings,
            hidden = strings(prefs.getString("hidden", "[]")).toSet(),
            tabs = tabsFrom(JSONArray(prefs.getString("tabs", "[]") ?: "[]")),
            overrides = overridesFrom(JSONObject(prefs.getString("overrides", "{}") ?: "{}")),
            stacks = stacksFrom(prefs.getString("stacks", "{}")),
            pairs = pairsFrom(prefs.getString("pairs", "{}")),
            firstRun = firstRun,
        )
    }

    /** Converte o layout antigo (lista de apps + widgets empilhados) para a grade livre. */
    private fun migrateHome(s: Settings, showClock: Boolean, firstRun: Boolean): List<HomeItem> {
        val cols = s.homeColumns
        val rows = s.homeRows
        val items = mutableListOf<HomeItem>()
        if (showClock || firstRun) items += HomeItem(Ids.CLOCK, 0, 0, 0, cols, 2)
        // widgets antigos
        runCatching {
            val a = JSONArray(prefs.getString("widgets", "[]") ?: "[]")
            for (i in 0 until a.length()) {
                val v = a.get(i)
                val (id, hDp) = when (v) {
                    is JSONObject -> v.getInt("id") to v.optInt("h", 0)
                    is Number -> v.toInt() to 0
                    else -> continue
                }
                val h = if (hDp > 0) ceil(hDp / 90.0).toInt().coerceIn(1, rows) else 2
                val pos = HomeGrid.findFree(items, 0, cols, h, cols, rows) ?: continue
                items += HomeItem(Ids.widget(id), 0, pos.first, pos.second, cols, h)
            }
        }
        // apps antigos: nas linhas de baixo, em ordem de leitura
        val apps = strings(prefs.getString("home", "[]"))
        val appRows = ceil(apps.size / cols.toDouble()).toInt()
        apps.forEachIndexed { i, id ->
            val x = i % cols
            val y = rows - appRows + i / cols
            if (HomeGrid.fits(items, 0, x, y, 1, 1, cols, rows)) items += HomeItem(id, 0, x, y)
            else HomeGrid.findFree(items, 0, 1, 1, cols, rows, preferBottom = true)?.let { items += HomeItem(id, 0, it.first, it.second) }
        }
        return items
    }

    fun save(s: LauncherState) {
        prefs.edit()
            .putString("drawer", JSONArray(s.drawer).toString())
            .putString("dock", JSONArray(s.dock).toString())
            .putString("homeItems", homeJson(s.home).toString())
            .putInt("pageCount", s.pageCount)
            .putString("folders", foldersJson(s.folders).toString())
            .putString("settings", settingsJson(s.settings).toString())
            .putString("hidden", JSONArray(s.hidden.toList()).toString())
            .putString("tabs", tabsJson(s.tabs).toString())
            .putString("overrides", overridesJson(s.overrides).toString())
            .putString("stacks", stacksJson(s.stacks).toString())
            .putString("pairs", pairsJson(s.pairs).toString())
            .apply()
    }

    // ---------- exportar / importar ----------

    /** Tema = só o visual. Backup = visual + layout completo (widgets não vão, pois são do aparelho). */
    fun export(s: LauncherState, fullBackup: Boolean): String {
        val o = JSONObject()
        o.put("type", if (fullBackup) "frosthome-backup" else "frosthome-theme")
        o.put("version", 4)
        o.put("settings", settingsJson(s.settings))
        if (fullBackup) {
            o.put("drawer", JSONArray(s.drawer))
            o.put("dock", JSONArray(s.dock))
            o.put("homeItems", homeJson(s.home.filterNot { Ids.isHostWidget(it.id) }))
            o.put("pageCount", s.pageCount)
            o.put("folders", foldersJson(s.folders))
            o.put("hidden", JSONArray(s.hidden.toList()))
            o.put("tabs", tabsJson(s.tabs))
            o.put("overrides", overridesJson(s.overrides.mapValues { it.value.copy(image = null) }))
            o.put("pairs", pairsJson(s.pairs))
        }
        return o.toString(2)
    }

    /** Aplica um arquivo exportado sobre o estado atual. Retorna null se o arquivo não for válido. */
    fun import(json: String, current: LauncherState): LauncherState? = runCatching {
        val o = JSONObject(json)
        val type = o.optString("type")
        if (type != "frosthome-theme" && type != "frosthome-backup") return null
        // O backup automático é deste aparelho (pasta escolhida aqui): não vem do arquivo
        val settings = settingsFrom(o.optJSONObject("settings") ?: JSONObject())
            .copy(
                autoBackup = current.settings.autoBackup, backupUri = current.settings.backupUri,
                googleEmail = current.settings.googleEmail, googleName = current.settings.googleName,
                googleDrive = current.settings.googleDrive, googleGmail = current.settings.googleGmail,
            )
        if (type == "frosthome-theme") return current.copy(settings = settings)
        val keptWidgets = current.home.filter { Ids.isHostWidget(it.id) }
        current.copy(
            settings = settings,
            drawer = o.optJSONArray("drawer")?.let { strings(it.toString()) } ?: current.drawer,
            dock = o.optJSONArray("dock")?.let { strings(it.toString()) } ?: current.dock,
            home = (o.optJSONArray("homeItems")?.let(::homeFrom) ?: current.home.filterNot { Ids.isHostWidget(it.id) }) + keptWidgets,
            pageCount = o.optInt("pageCount", current.pageCount).coerceAtLeast(1),
            folders = o.optJSONArray("folders")?.let(::foldersFrom) ?: current.folders,
            pairs = o.optJSONObject("pairs")?.let { pairsFrom(it.toString()) } ?: current.pairs,
            hidden = o.optJSONArray("hidden")?.let { strings(it.toString()).toSet() } ?: current.hidden,
            tabs = o.optJSONArray("tabs")?.let(::tabsFrom) ?: current.tabs,
            overrides = o.optJSONObject("overrides")?.let(::overridesFrom) ?: current.overrides,
        )
    }.getOrNull()

    // ---------- JSON ----------

    private fun strings(json: String?): List<String> = runCatching {
        val a = JSONArray(json ?: "[]")
        List(a.length()) { a.getString(it) }
    }.getOrDefault(emptyList())

    private fun homeJson(items: List<HomeItem>) = JSONArray().apply {
        items.forEach { put(JSONObject().put("id", it.id).put("p", it.page).put("x", it.x).put("y", it.y).put("w", it.w).put("h", it.h)) }
    }

    private fun homeFrom(a: JSONArray): List<HomeItem> = (0 until a.length()).mapNotNull { i ->
        runCatching {
            val o = a.getJSONObject(i)
            HomeItem(o.getString("id"), o.optInt("p", 0), o.optInt("x", 0), o.optInt("y", 0), o.optInt("w", 1).coerceAtLeast(1), o.optInt("h", 1).coerceAtLeast(1))
        }.getOrNull()
    }

    private fun foldersJson(f: Map<String, Folder>) = JSONArray().apply {
        f.values.forEach { x ->
            put(
                JSONObject().put("id", x.id).put("name", x.name).put("shape", x.shape.name).put("style", x.style.name)
                    .put("apps", JSONArray(x.apps)).put("locked", x.locked).put("alpha", x.alpha)
            )
        }
    }

    private fun pairsJson(m: Map<String, Pair<String, String>>) = JSONObject().apply {
        m.forEach { (k, v) -> put(k, JSONArray(listOf(v.first, v.second))) }
    }

    private fun pairsFrom(json: String?): Map<String, Pair<String, String>> = runCatching {
        val o = JSONObject(json ?: "{}")
        o.keys().asSequence().mapNotNull { k ->
            val a = o.getJSONArray(k)
            if (a.length() == 2) k to (a.getString(0) to a.getString(1)) else null
        }.toMap()
    }.getOrDefault(emptyMap())

    private fun stacksJson(m: Map<String, List<Int>>) = JSONObject().apply {
        m.forEach { (k, v) -> put(k, JSONArray(v)) }
    }

    private fun stacksFrom(json: String?): Map<String, List<Int>> = runCatching {
        val o = JSONObject(json ?: "{}")
        o.keys().asSequence().associateWith { k ->
            val a = o.getJSONArray(k)
            List(a.length()) { a.getInt(it) }
        }.filterValues { it.isNotEmpty() }
    }.getOrDefault(emptyMap())

    private fun foldersFrom(a: JSONArray): Map<String, Folder> = (0 until a.length()).mapNotNull { i ->
        runCatching {
            val o = a.getJSONObject(i)
            Folder(
                id = o.getString("id"),
                name = o.optString("name", "Pasta"),
                shape = enumOr(o.optString("shape"), FolderShape.Squircle),
                style = enumOr(o.optString("style"), FolderStyle.Grid2),
                apps = strings(o.optJSONArray("apps")?.toString()),
                locked = o.optBoolean("locked", false),
                alpha = o.optBoolean("alpha", false),
            )
        }.getOrNull()
    }.associateBy { it.id }

    private fun tabsJson(t: List<DrawerTab>) = JSONArray().apply {
        t.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("apps", JSONArray(it.apps))) }
    }

    private fun tabsFrom(a: JSONArray): List<DrawerTab> = (0 until a.length()).mapNotNull { i ->
        runCatching {
            val o = a.getJSONObject(i)
            DrawerTab(o.getString("id"), o.optString("name", "Aba"), strings(o.optJSONArray("apps")?.toString()))
        }.getOrNull()
    }

    private fun overridesJson(m: Map<String, IconOverride>) = JSONObject().apply {
        m.forEach { (k, v) ->
            put(k, JSONObject().apply {
                v.label?.let { put("label", it) }
                v.packName?.let { put("pack", it) }
                v.drawable?.let { put("drawable", it) }
                v.image?.let { put("image", it) }
            })
        }
    }

    private fun overridesFrom(o: JSONObject): Map<String, IconOverride> = o.keys().asSequence().mapNotNull { k ->
        runCatching {
            val v = o.getJSONObject(k)
            k to IconOverride(
                label = v.optString("label").ifEmpty { null },
                packName = v.optString("pack").ifEmpty { null },
                drawable = v.optString("drawable").ifEmpty { null },
                image = v.optString("image").ifEmpty { null },
            )
        }.getOrNull()
    }.toMap()

    private fun settingsJson(st: Settings) = JSONObject().apply {
        put("uiStyle", st.uiStyle.name)
        put("themeColors", st.themeColors.name)
        put("blur", st.blur)
        put("glassOpacity", st.glassOpacity.name)
        put("blurTint", st.blurTint.name)
        put("blurDensity", st.blurDensity)
        put("tintSchedule", st.tintSchedule.name)
        put("dayStart", st.dayStart)
        put("nightStart", st.nightStart)
        put("privateApps", JSONArray(st.privateApps.toList()))
        put("todayWidgets", JSONArray(st.todayWidgets))
        put("todayV2", true)
        put("todaySizes", JSONObject().apply { st.todaySizes.forEach { (k, v) -> put(k, v) } })
        put("autoBackup", st.autoBackup)
        put("backupUri", st.backupUri)
        put("googleEmail", st.googleEmail)
        put("googleName", st.googleName)
        put("googleDrive", st.googleDrive)
        put("googleGmail", st.googleGmail)
        put("liveWallpaper", st.liveWallpaper)
        put("liveScene", st.liveScene.name)
        put("liveSeed", st.liveSeed)
        put("liveWeather", st.liveWeather)
        put("liveLock", st.liveLock)
        put("oneHandSwipe", st.oneHandSwipe)
        put("widgetKeepRatio", st.widgetKeepRatio)
        put("widgetCorner", st.widgetCorner)
        put("widgetBackdrop", st.widgetBackdrop)
        put("glassLight", st.glassLight)
        put("onboarded", st.onboarded)
        put("newsSources", JSONArray(st.newsSources))
        put("showNews", st.showNews)
        put("wallRotateHours", st.wallRotateHours)
        put("focusGray", st.focusGray)
        put("weeklyBackup", st.weeklyBackup)
        put("searchHistory", st.searchHistory)
        put("drawerLabels", st.drawerLabels)
        put("folderNames", st.folderNames.name)
        put("folderIconScale", st.folderIconScale)
        put("folderBg", st.folderBg.name)
        put("bouncy", st.bouncy)
        put("smartDock", st.smartDock)
        put("smartDockCount", st.smartDockCount)
        put("cascadeIcons", st.cascadeIcons)
        put("unlockAnim", st.unlockAnim)
        put("unlockMs", st.unlockMs)
        put("drawerWave", st.drawerWave)
        put("widget3d", st.widget3d)
        put("touchGlow", st.touchGlow)
        put("ecoMode", st.ecoMode.name)
        put("folderAlphaAll", st.folderAlphaAll)
        put("routines", JSONArray().apply {
            st.routines.forEach { r ->
                put(
                    JSONObject().put("id", r.id).put("name", r.name).put("start", r.start).put("end", r.end)
                        .put("days", JSONArray(r.days.toList())).put("page", r.page).put("dock", JSONArray(r.dock))
                        .put("focus", r.focus).put("enabled", r.enabled)
                )
            }
        })
        put("glassIcons", st.glassIcons.name)
        put("glassIconTone", st.glassIconTone.name)
        put("glassIconColor", st.glassIconColor)
        put("glassIconOpacity", st.glassIconOpacity)
        put("appearanceStyle", st.appearanceStyle.name)
        put("tintColorMode", st.tintColorMode.name)
        put("tintHue", st.tintHue.toDouble())
        put("tintSaturation", st.tintSaturation.toDouble())
        put("tintCustomArgb", st.tintCustomArgb)
        put("materialFinish", st.materialFinish.name)
        put("iconGestures", JSONObject(st.iconGestures as Map<*, *>))
        put("drawerBlur", st.drawerBlur)
        put("folderBlur", st.folderBlur)
        put("infinitePages", st.infinitePages)
        put("dockPadding", st.dockPadding)
        put("dockMargin", st.dockMargin)
        put("dockLift", st.dockLift)
        put("dockAlign", st.dockAlign)
        put("drawerColumns", st.drawerColumns)
        put("homeColumns", st.homeColumns)
        put("homeRows", st.homeRows)
        put("gridMargin", st.gridMargin)
        put("widgetGap", st.widgetGap)
        put("iconSizeDp", st.iconSizeDp)
        put("showLabels", st.showLabels)
        put("pageTransition", st.pageTransition.name)
        put("showPageDots", st.showPageDots)
        put("todayPage", st.todayPage)
        put("leftPage", st.leftPage.name)
        put("pageIconMotion", st.pageIconMotion)
        put("returnAnimation", st.returnAnimation.name)
        put("openTint", st.openTint.name)
        put("openDensity", st.openDensity)
        put("userName", st.userName)
        put("parallax", st.parallax.name)
        put("iconPack", st.iconPack)
        put("originalIcons", st.originalIcons)
        put("iconShape", st.iconShape.name)
        put("themedIcons", st.themedIcons)
        put("badgeStyle", st.badgeStyle.name)
        put("appTheme", st.appTheme.name)
        put("badgeColor", st.badgeColor.name)
        put("badgeScale", st.badgeScale)
        put("badgeLeft", st.badgeLeft)
        put("badgePulse", st.badgePulse)
        put("rotation", st.rotation.name)
        put("bankShield", st.bankShield)
        put("animSpeed", st.animSpeed.name)
        put("softBlur", st.softBlur)
        put("softGlow", st.softGlow)
        put("softRim", st.softRim)
        put("glassSolid", st.glassSolid)
        put("glassSolidColor", st.glassSolidColor)
        put("glassSolidAlpha", st.glassSolidAlpha)
        put("glassShadow", st.glassShadow)
        put("dockGlass", st.dockGlass)
        put("popupGlass", st.popupGlass)
        put("labelOutline", st.labelOutline)
        put("iconFrame", st.iconFrame)
        put("trayRadius", st.trayRadius)
        put("pressFeel", st.pressFeel)
        put("pageIconDp", st.pageIconDp)
        put("folderLayout", st.folderLayout)
        put("folderDistancePct", st.folderDistancePct)
        put("folderSpeedPct", st.folderSpeedPct)
        put("drawerView", st.drawerView)
        put("accentFromWallpaper", st.accentFromWallpaper)
        put("icon3d", st.icon3d)
        put("drawerOpenAnim", st.drawerOpenAnim)
        put("bankApps", org.json.JSONArray(st.bankApps.toList()))
        put("folderStagger", st.folderStagger)
        put("dragTilt", st.dragTilt)
        put("notifWiggle", st.notifWiggle)
        put("openAnimation", st.openAnimation.name)
        put("iconSwipeUp", st.iconSwipeUp)
        put("autoTabs", st.autoTabs)
        put("showSuggestions", st.showSuggestions)
        put("drawerDragToHome", st.drawerDragToHome)
        put("searchContacts", st.searchContacts)
        put("searchWeb", st.searchWeb)
        put("protectHidden", st.protectHidden)
        put("clock24h", st.clock24h)
        put("defaultFolderShape", st.defaultFolderShape.name)
        put("defaultFolderStyle", st.defaultFolderStyle.name)
        put("folderOpenMode", st.folderOpenMode.name)
        put("folderColumns", st.folderColumns)
        put("folderSize", st.folderSize)
        put("folderWidthPct", st.folderWidthPct)
        put("folderHeightPct", st.folderHeightPct)
        put("drawerFolderPct", st.drawerFolderPct)
        put("liquidRefraction", st.liquidRefraction)
        put("liquidFrost", st.liquidFrost)
        put("liquidHighlight", st.liquidHighlight)
        put("liquidTint", st.liquidTint)
        put("liquidDispersion", st.liquidDispersion)
        put("liquidTouch", st.liquidTouch)
        put("dockEnabled", st.dockEnabled)
        put("dockStyle", st.dockStyle.name)
        put("dockShape", st.dockShape.name)
        put("dockMaxIcons", st.dockMaxIcons)
        put("dockCorner", st.dockCorner)
        put("dockLabels", st.dockLabels)
        put("dockIconScale", st.dockIconScale)
        put("gestures", JSONObject(st.gestures as Map<*, *>))
        put("focusApps", JSONArray(st.focusApps.toList()))
        put("focusManual", st.focusManual)
        put("focusSchedule", st.focusSchedule)
        put("focusStart", st.focusStart)
        put("focusEnd", st.focusEnd)
        put("focusDays", st.focusDays)
    }

    private fun settingsFrom(o: JSONObject): Settings = runCatching {
        val d = Settings()
        // Gestos: formato novo, ou converte os ajustes antigos (toque duplo / deslizar para baixo)
        val gestures = HashMap(d.gestures)
        o.optJSONObject("gestures")?.let { g -> g.keys().forEach { k -> gestures[k] = g.optString(k, gestures[k] ?: "none") } }
            ?: run {
                when (o.optString("doubleTap")) { "None" -> gestures[Gesture.DoubleTap.name] = "none" }
                when (o.optString("swipeDown")) {
                    "Search" -> gestures[Gesture.SwipeDown.name] = "search"
                    "None" -> gestures[Gesture.SwipeDown.name] = "none"
                }
            }
        Settings(
            // "Sólido" virou "Desfoque"
            uiStyle = enumOr(o.optString("uiStyle").let { if (it == "Solid") "Blur" else it }, d.uiStyle),
            themeColors = enumOr(o.optString("themeColors"), d.themeColors),
            blur = o.optBoolean("blur", d.blur),
            glassOpacity = enumOr(o.optString("glassOpacity"), d.glassOpacity),
            drawerBlur = o.optInt("drawerBlur", d.drawerBlur),
            folderBlur = o.optInt("folderBlur", d.folderBlur),
            infinitePages = o.optBoolean("infinitePages", d.infinitePages),
            dockPadding = o.optInt("dockPadding", d.dockPadding),
            dockLift = o.optInt("dockLift", d.dockLift),
            dockAlign = o.optInt("dockAlign", d.dockAlign),
            dockMargin = o.optInt("dockMargin", d.dockMargin),
            drawerColumns = o.optInt("drawerColumns", d.drawerColumns),
            homeColumns = o.optInt("homeColumns", d.homeColumns),
            homeRows = o.optInt("homeRows", d.homeRows),
            gridMargin = o.optInt("gridMargin", d.gridMargin),
            widgetGap = o.optInt("widgetGap", d.widgetGap),
            iconSizeDp = o.optInt("iconSizeDp", d.iconSizeDp),
            showLabels = o.optBoolean("showLabels", d.showLabels),
            pageTransition = enumOr(o.optString("pageTransition"), d.pageTransition),
            showPageDots = o.optBoolean("showPageDots", d.showPageDots),
            todayPage = o.optBoolean("todayPage", d.todayPage),
            leftPage = enumOr(o.optString("leftPage"), if (o.optBoolean("todayPage", true)) LeftPage.Today else LeftPage.None),
            pageIconMotion = o.optBoolean("pageIconMotion", d.pageIconMotion),
            returnAnimation = enumOr(o.optString("returnAnimation"), d.returnAnimation),
            openTint = enumOr(o.optString("openTint"), d.openTint),
            openDensity = o.optInt("openDensity", d.openDensity),
            userName = o.optString("userName", d.userName),
            parallax = enumOr(o.optString("parallax"), d.parallax),
            iconPack = o.optString("iconPack", d.iconPack),
            originalIcons = o.optBoolean("originalIcons", d.originalIcons),
            iconShape = enumOr(o.optString("iconShape"), d.iconShape),
            themedIcons = o.optBoolean("themedIcons", d.themedIcons),
            badgeStyle = enumOr(o.optString("badgeStyle"), d.badgeStyle),
            appTheme = enumOr(o.optString("appTheme"), d.appTheme),
            badgeColor = enumOr(o.optString("badgeColor"), d.badgeColor),
            badgeScale = o.optInt("badgeScale", d.badgeScale),
            badgeLeft = o.optBoolean("badgeLeft", d.badgeLeft),
            badgePulse = o.optBoolean("badgePulse", d.badgePulse),
            rotation = enumOr(o.optString("rotation"), d.rotation),
            bankShield = o.optBoolean("bankShield", d.bankShield),
            animSpeed = enumOr(o.optString("animSpeed"), d.animSpeed),
            softBlur = o.optInt("softBlur", d.softBlur),
            softGlow = o.optInt("softGlow", d.softGlow),
            softRim = o.optBoolean("softRim", d.softRim),
            glassSolid = o.optBoolean("glassSolid", d.glassSolid),
            glassSolidColor = o.optInt("glassSolidColor", d.glassSolidColor),
            glassSolidAlpha = o.optInt("glassSolidAlpha", d.glassSolidAlpha),
            glassShadow = o.optInt("glassShadow", d.glassShadow),
            dockGlass = o.optInt("dockGlass", d.dockGlass),
            popupGlass = o.optInt("popupGlass", d.popupGlass),
            labelOutline = o.optBoolean("labelOutline", d.labelOutline),
            iconFrame = o.optBoolean("iconFrame", d.iconFrame),
            trayRadius = o.optInt("trayRadius", d.trayRadius),
            pressFeel = o.optString("pressFeel", d.pressFeel),
            pageIconDp = o.optString("pageIconDp", d.pageIconDp),
            folderLayout = o.optString("folderLayout", d.folderLayout),
            folderDistancePct = o.optInt("folderDistancePct", d.folderDistancePct),
            folderSpeedPct = o.optInt("folderSpeedPct", d.folderSpeedPct),
            drawerView = o.optString("drawerView", d.drawerView),
            accentFromWallpaper = o.optBoolean("accentFromWallpaper", d.accentFromWallpaper),
            icon3d = o.optBoolean("icon3d", d.icon3d),
            drawerOpenAnim = o.optString("drawerOpenAnim", d.drawerOpenAnim),
            bankApps = o.optJSONArray("bankApps")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: d.bankApps,
            folderStagger = o.optBoolean("folderStagger", d.folderStagger),
            dragTilt = o.optBoolean("dragTilt", d.dragTilt),
            notifWiggle = o.optBoolean("notifWiggle", d.notifWiggle),
            openAnimation = enumOr(o.optString("openAnimation"), d.openAnimation),
            iconSwipeUp = o.optBoolean("iconSwipeUp", d.iconSwipeUp),
            autoTabs = o.optBoolean("autoTabs", d.autoTabs),
            showSuggestions = o.optBoolean("showSuggestions", d.showSuggestions),
            drawerDragToHome = o.optBoolean("drawerDragToHome", d.drawerDragToHome),
            searchContacts = o.optBoolean("searchContacts", d.searchContacts),
            searchWeb = o.optBoolean("searchWeb", d.searchWeb),
            protectHidden = o.optBoolean("protectHidden", d.protectHidden),
            clock24h = o.optBoolean("clock24h", d.clock24h),
            defaultFolderShape = enumOr(o.optString("defaultFolderShape"), d.defaultFolderShape),
            defaultFolderStyle = enumOr(o.optString("defaultFolderStyle"), d.defaultFolderStyle),
            folderOpenMode = enumOr(o.optString("folderOpenMode"), d.folderOpenMode),
            folderColumns = o.optInt("folderColumns", d.folderColumns),
            folderSize = o.optString("folderSize", d.folderSize),
            folderWidthPct = if (!o.has("folderSize") && o.optInt("folderWidthPct", 90) == 90) d.folderWidthPct else o.optInt("folderWidthPct", d.folderWidthPct),
            folderHeightPct = if (!o.has("folderSize") && o.optInt("folderHeightPct", 60) == 60) d.folderHeightPct else o.optInt("folderHeightPct", d.folderHeightPct),
            drawerFolderPct = o.optInt("drawerFolderPct", d.drawerFolderPct),
            liquidRefraction = o.optInt("liquidRefraction", d.liquidRefraction),
            liquidFrost = o.optInt("liquidFrost", d.liquidFrost),
            liquidHighlight = o.optInt("liquidHighlight", d.liquidHighlight),
            liquidTint = o.optInt("liquidTint", d.liquidTint),
            liquidDispersion = o.optInt("liquidDispersion", d.liquidDispersion),
            liquidTouch = o.optBoolean("liquidTouch", d.liquidTouch),
            dockEnabled = o.optBoolean("dockEnabled", d.dockEnabled),
            dockStyle = enumOr(o.optString("dockStyle").let { if (it == "Solid") "Blur" else it }, d.dockStyle),
            blurTint = enumOr(o.optString("blurTint"), d.blurTint),
            blurDensity = o.optInt("blurDensity", d.blurDensity),
            tintSchedule = enumOr(o.optString("tintSchedule"), d.tintSchedule),
            dayStart = o.optInt("dayStart", d.dayStart),
            nightStart = o.optInt("nightStart", d.nightStart),
            privateApps = strings(o.optJSONArray("privateApps")?.toString()).toSet(),
            // Antes os widgets da página Hoje ficavam numa lista só deles; agora as seções entram junto
            todayWidgets = strings(o.optJSONArray("todayWidgets")?.toString()).let { old ->
                if (o.optBoolean("todayV2", false)) old
                else listOf("t:summary") + old + TodayDefaults.drop(1)
            },
            todaySizes = o.optJSONObject("todaySizes")?.let { j -> j.keys().asSequence().associateWith { j.optInt(it, 2) } } ?: emptyMap(),
            autoBackup = o.optBoolean("autoBackup", d.autoBackup),
            backupUri = o.optString("backupUri", d.backupUri),
            googleEmail = o.optString("googleEmail", d.googleEmail),
            googleName = o.optString("googleName", d.googleName),
            googleDrive = o.optBoolean("googleDrive", d.googleDrive),
            googleGmail = o.optBoolean("googleGmail", d.googleGmail),
            liveWallpaper = o.optBoolean("liveWallpaper", d.liveWallpaper),
            liveScene = enumOr(o.optString("liveScene"), d.liveScene),
            liveSeed = o.optInt("liveSeed", d.liveSeed),
            liveWeather = o.optBoolean("liveWeather", d.liveWeather),
            liveLock = o.optBoolean("liveLock", d.liveLock),
            oneHandSwipe = o.optBoolean("oneHandSwipe", d.oneHandSwipe),
            widgetKeepRatio = o.optBoolean("widgetKeepRatio", d.widgetKeepRatio),
            widgetCorner = o.optInt("widgetCorner", d.widgetCorner),
            widgetBackdrop = o.optBoolean("widgetBackdrop", d.widgetBackdrop),
            glassLight = o.optBoolean("glassLight", d.glassLight),
            // Quem já usava o Nimbus antes desta versão não vê a apresentação
            onboarded = o.optBoolean("onboarded", o.has("homeColumns")),
            newsSources = strings(o.optJSONArray("newsSources")?.toString()),
            showNews = o.optBoolean("showNews", d.showNews),
            wallRotateHours = o.optInt("wallRotateHours", d.wallRotateHours),
            focusGray = o.optBoolean("focusGray", d.focusGray),
            weeklyBackup = o.optBoolean("weeklyBackup", d.weeklyBackup),
            searchHistory = o.optBoolean("searchHistory", d.searchHistory),
            drawerLabels = o.optBoolean("drawerLabels", d.drawerLabels),
            folderNames = enumOr(o.optString("folderNames"), d.folderNames),
            folderIconScale = o.optInt("folderIconScale", d.folderIconScale),
            folderBg = enumOr(o.optString("folderBg"), d.folderBg),
            bouncy = o.optBoolean("bouncy", d.bouncy),
            smartDock = o.optBoolean("smartDock", d.smartDock),
            smartDockCount = o.optInt("smartDockCount", d.smartDockCount),
            cascadeIcons = o.optBoolean("cascadeIcons", d.cascadeIcons),
            unlockAnim = o.optString("unlockAnim", d.unlockAnim),
            unlockMs = o.optInt("unlockMs", d.unlockMs),
            drawerWave = o.optBoolean("drawerWave", d.drawerWave),
            widget3d = o.optBoolean("widget3d", d.widget3d),
            touchGlow = o.optBoolean("touchGlow", d.touchGlow),
            ecoMode = enumOr(o.optString("ecoMode"), d.ecoMode),
            folderAlphaAll = o.optBoolean("folderAlphaAll", d.folderAlphaAll),
            routines = o.optJSONArray("routines")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    runCatching {
                        val r = a.getJSONObject(i)
                        val days = r.optJSONArray("days")?.let { dd -> (0 until dd.length()).map { dd.getInt(it) }.toSet() } ?: emptySet()
                        Routine(
                            id = r.getString("id"), name = r.optString("name", "Rotina"),
                            start = r.optInt("start", 540), end = r.optInt("end", 1080), days = days,
                            page = r.optInt("page", -1), dock = strings(r.optJSONArray("dock")?.toString()),
                            focus = r.optBoolean("focus"), enabled = r.optBoolean("enabled", true),
                        )
                    }.getOrNull()
                }
            } ?: d.routines,
            glassIcons = enumOr(o.optString("glassIcons"), d.glassIcons),
            glassIconTone = enumOr(o.optString("glassIconTone"), d.glassIconTone),
            glassIconColor = o.optLong("glassIconColor", d.glassIconColor),
            glassIconOpacity = o.optInt("glassIconOpacity", d.glassIconOpacity),
            appearanceStyle = enumOr(o.optString("appearanceStyle"), d.appearanceStyle),
            tintColorMode = enumOr(o.optString("tintColorMode"), d.tintColorMode),
            tintHue = o.optDouble("tintHue", d.tintHue.toDouble()).toFloat().coerceIn(0f, 360f),
            tintSaturation = o.optDouble("tintSaturation", d.tintSaturation.toDouble()).toFloat().coerceIn(0f, 1f),
            tintCustomArgb = o.optLong("tintCustomArgb", d.tintCustomArgb),
            materialFinish = enumOr(o.optString("materialFinish"), d.materialFinish),
            iconGestures = o.optJSONObject("iconGestures")?.let { g -> g.keys().asSequence().associateWith { g.optString(it) } } ?: d.iconGestures,
            dockShape = enumOr(o.optString("dockShape"), d.dockShape),
            dockMaxIcons = o.optInt("dockMaxIcons", d.dockMaxIcons),
            dockCorner = o.optInt("dockCorner", d.dockCorner),
            dockLabels = o.optBoolean("dockLabels", d.dockLabels),
            dockIconScale = o.optInt("dockIconScale", d.dockIconScale),
            gestures = gestures,
            focusApps = strings(o.optJSONArray("focusApps")?.toString()).toSet(),
            focusManual = o.optBoolean("focusManual", d.focusManual),
            focusSchedule = o.optBoolean("focusSchedule", d.focusSchedule),
            focusStart = o.optInt("focusStart", d.focusStart),
            focusEnd = o.optInt("focusEnd", d.focusEnd),
            focusDays = o.optInt("focusDays", d.focusDays),
        )
    }.getOrDefault(Settings())

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
