// Плитка: версия 6.0 (центр действий, биометрия Android, вход только после сканирования)
package com.example.plitka

import android.animation.ValueAnimator
import android.app.ActivityOptions
import android.content.*
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.app.NotificationManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.os.BatteryManager
import android.os.CancellationSignal
import android.os.PowerManager
import android.provider.MediaStore
import androidx.core.graphics.PathParser
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.animation.ObjectAnimator
import android.text.InputFilter
import android.text.InputType
import android.view.animation.LinearInterpolator
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import java.io.File
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.*
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.core.view.doOnLayout
import androidx.recyclerview.widget.*
import androidx.viewpager2.widget.ViewPager2
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.hypot

private const val MP = ViewGroup.LayoutParams.MATCH_PARENT
private const val WC = ViewGroup.LayoutParams.WRAP_CONTENT

data class AppInfo(val label: String, val pkg: String)
/** id: имя пакета или "@clock" / "@date"; size: 1 малая, 2 средняя, 4 широкая, 5 большая; bare: прозрачный фон */
data class Tile(val id: String, var size: Int, var bare: Boolean = false)
private object SettingsRow

class TileVH(
    val root: FrameLayout, val icon: ImageView, val big: TextView,
    val label: TextView, val back: TextView
) : RecyclerView.ViewHolder(root) {
    var showBack = false
    var live = false
    var labelOn = false
}

class RowVH(v: View, val icon: ImageView, val label: TextView) : RecyclerView.ViewHolder(v)

private const val ICON_CAST = "M2 8V6a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-6M2 12a9 9 0 0 1 8 8M2 16a5 5 0 0 1 4 4M2 20h.01"
private const val ICON_BATT = "M3 7h15v10H3zM18 10h3v4h-3zM7 12h5"
private const val ICON_TORCH = "M9 3h6v5l-2 3v10h-2V11L9 8z"
private const val ICON_NOTE = "M5 3h14v18H5zM9 8h6M9 12h6M9 16h3"
private const val ICON_VPN = "M15 7a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM11 13l-8 8M6 18l2 2"
private const val ICON_PIN = "M12 21s7-6 7-11a7 7 0 1 0-14 0c0 5 7 11 7 11zM12 7.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z"
private const val ICON_PLANE = "M21 16v-2l-8-5V3.5a1.5 1.5 0 0 0-3 0V9l-8 5v2l8-2.5V19l-2 1.5V22l3.5-1 3.5 1v-1.5L13 19v-5.5z"
private const val ICON_CAM = "M4 8h4l2-3h4l2 3h4v11H4zM12 10.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z"
private const val ICON_DATA = "M4 20v-3M9 20v-6M14 20V9M19 20V4"
private const val ICON_HOT = "M12 12h.01M7.8 16.2a6 6 0 0 1 0-8.4M16.2 7.8a6 6 0 0 1 0 8.4M4.9 19.1a10 10 0 0 1 0-14.2M19.1 4.9a10 10 0 0 1 0 14.2"
private const val ICON_MOON = "M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"
private const val ICON_SUN = "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2"
private const val ICON_WIFI = "M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0M12 19.5h.01"
private const val ICON_BT = "M6.5 6.5l11 11L12 23V1l5.5 5.5-11 11"
private const val ICON_ROT = "M4 8a8 8 0 0 1 14-3M20 4v4h-4M20 16a8 8 0 0 1-14 3M4 20v-4h4"
private const val ICON_SET = "M4 7h10M18 7h2M4 17h2M10 17h10M16 4v6M8 14v6"

/** Плитка центра действий: подпись, иконка, состояние (включено/нет) и действие по нажатию. */
private class QTile(val label: String, val icon: String, val state: () -> Boolean, val tap: () -> Unit)

/** Иконка из SVG-пути в клетке 24×24 (обводка). */
class GlyphView(c: Context, pathData: String) : View(c) {
    private val path: Path = try { PathParser.createPathFromPathData(pathData) ?: Path() } catch (e: Exception) { Path() }
    private val out = Path()
    private val m = Matrix()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = Color.WHITE
    }
    override fun onDraw(cv: Canvas) {
        val sc = minOf(width, height) / 24f
        m.setScale(sc, sc)
        path.transform(m, out)
        p.strokeWidth = 1.7f * sc
        cv.drawPath(out, p)
    }
}

private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun smooth(x: Float) = x * x * (3f - 2f * x)

/**
 * Вход как на Lumia 950 (Windows Hello): значок «глаз» (зрачок и веко) смотрит около секунды,
 * веко поворачивается на 180°, зрачок раздваивается, получается смайлик, он подмигивает.
 * time — миллисекунды с начала анимации.
 */
class HelloView(c: Context) : View(c) {
    var time = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    override fun onDraw(cv: Canvas) {
        val t = time
        val appear = smooth(seg(t, 0f, 300f))
        val breath = if (t < 1400f) 1f + 0.05f * sin(t / 1400f * 2f * PI.toFloat() * 1.5f) else 1f
        val antic = smooth(seg(t, 1400f, 1550f))      // небольшой «замах» веком
        val turn = smooth(seg(t, 1550f, 2050f))       // поворот века и превращение в смайлик
        val rot = -20f * antic + 200f * turn
        val wink = smooth(seg(t, 2500f, 2650f)) - smooth(seg(t, 2650f, 2800f))
        val k = minOf(width, height) / 100f * (0.85f + 0.15f * appear) * breath
        cv.save()
        cv.translate(width / 2f, height / 2f)
        cv.scale(k, k)
        p.style = Paint.Style.FILL
        p.color = Color.argb((255 * appear).toInt(), 255, 255, 255)
        val ey = 2f - 11f * turn
        val er = 8f - 2f * turn
        cv.drawCircle(-16f * turn, ey, er, p)                     // зрачок = левый глаз
        val w = 2f * er + 10f * wink
        val h = 2f * er * (1f - 0.65f * wink)
        box.set(16f * turn - w / 2f, ey - h / 2f, 16f * turn + w / 2f, ey + h / 2f)
        cv.drawRoundRect(box, h / 2f, h / 2f, p)                  // правый глаз (подмигивает)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.strokeCap = Paint.Cap.ROUND
        val r = 20f - 3f * turn
        box.set(-r, 2f - r, r, 2f + r)
        cv.save()
        cv.rotate(rot, 0f, 2f)
        cv.drawArc(box, -145f, 110f, false, p)                    // веко, затем улыбка
        cv.restore()
        cv.restore()
    }
}

/** «Радужка»: фото (или нарисованный глаз) в круге, волны и линия сканирования. */
class IrisView(c: Context) : View(c) {
    var bitmap: Bitmap? = null
    var phase = 0f
    var done = 0f
    var flash = 0f
    var ringColor = Color.parseColor("#1E6FD9")
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private fun d(v: Float) = v * resources.displayMetrics.density

    override fun onDraw(cv: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(cx, cy) * 0.74f
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = d(2f)
        for (k in 0..2) {
            val t = (phase + k / 3f) % 1f
            p.color = Color.argb(((1f - t) * 170 * (1f - done)).toInt(), 255, 255, 255)
            cv.drawCircle(cx, cy, r * (1.02f + 0.3f * t), p)
        }
        p.style = Paint.Style.FILL
        val bmp = bitmap
        if (bmp != null) {
            val sh = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val sc = maxOf(2 * r / bmp.width, 2 * r / bmp.height)
            val m = Matrix()
            m.setScale(sc, sc)
            m.postTranslate(cx - bmp.width * sc / 2, cy - bmp.height * sc / 2)
            sh.setLocalMatrix(m)
            p.shader = sh
            cv.drawCircle(cx, cy, r, p)
            p.shader = null
        } else {
            p.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(Color.BLACK, Color.BLACK, ColorUtils.blendARGB(ringColor, Color.WHITE, .35f),
                    ColorUtils.blendARGB(ringColor, Color.BLACK, .55f), Color.BLACK),
                floatArrayOf(0f, .27f, .40f, .86f, 1f), Shader.TileMode.CLAMP
            )
            cv.drawCircle(cx, cy, r, p)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = d(1f)
            p.color = Color.argb(45, 255, 255, 255)
            for (i in 0 until 48) {
                val a = (i * 2 * PI / 48).toFloat()
                cv.drawLine(cx + cos(a) * r * .3f, cy + sin(a) * r * .3f, cx + cos(a) * r * .92f, cy + sin(a) * r * .92f, p)
            }
            p.style = Paint.Style.FILL
            p.color = Color.argb(200, 255, 255, 255)
            cv.drawCircle(cx - r * .14f, cy - r * .14f, r * .06f, p)
        }
        if (done < 1f) {
            cv.save()
            val clip = Path()
            clip.addCircle(cx, cy, r, Path.Direction.CW)
            cv.clipPath(clip)
            val y = cy - r + 2 * r * (0.5f - 0.5f * cos(phase * 2 * PI).toFloat())
            val band = r * .28f
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(0f, y - band, 0f, y + band, intArrayOf(0, Color.argb(130, 255, 255, 255), 0), null, Shader.TileMode.CLAMP)
            cv.drawRect(cx - r, y - band, cx + r, y + band, p)
            p.shader = null
            cv.restore()
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = d(3f)
        p.color = ColorUtils.blendARGB(Color.WHITE, ringColor, done)
        cv.drawCircle(cx, cy, r, p)
        if (flash > 0f) {
            p.style = Paint.Style.FILL
            p.color = Color.argb((flash * 200).toInt(), 255, 255, 255)
            cv.drawCircle(cx, cy, r, p)
        }
    }
}

class TileLayoutManager(
    private val cols: () -> Int,
    private val gap: () -> Int,
    private val sizeOf: (Int) -> Int
) : RecyclerView.LayoutManager(), ItemTouchHelper.ViewDropHandler {
    private var rects = listOf<Rect>()
    private var contentHeight = 0
    private var scrollY = 0

    override fun generateDefaultLayoutParams() = RecyclerView.LayoutParams(WC, WC)
    override fun canScrollVertically() = true
    override fun prepareForDrop(view: View, target: View, x: Int, y: Int) {}

    private fun maxScroll() = maxOf(0, contentHeight + paddingTop + paddingBottom - height)

    private fun compute(count: Int) {
        val c = cols()
        val g = gap()
        val unit = (width - paddingLeft - paddingRight - (c - 1) * g) / c
        val occ = ArrayList<BooleanArray>()
        fun free(r: Int, col: Int, w: Int, h: Int): Boolean {
            for (rr in r until r + h) {
                if (rr >= occ.size) continue
                for (x in col until col + w) if (occ[rr][x]) return false
            }
            return true
        }
        val out = ArrayList<Rect>(count)
        var maxRow = 0
        for (i in 0 until count) {
            val sz = sizeOf(i)
            val w = when (sz) { 1 -> 1; 2 -> 2; else -> 4 }
            val h = when (sz) { 1 -> 1; 5 -> 4; else -> 2 }
            var r = 0
            var cc = 0
            var found = false
            while (!found) {
                cc = 0
                while (cc + w <= c) {
                    if (free(r, cc, w, h)) { found = true; break }
                    cc++
                }
                if (!found) r++
            }
            while (occ.size < r + h) occ.add(BooleanArray(c))
            for (rr in r until r + h) for (x in cc until cc + w) occ[rr][x] = true
            val left = cc * (unit + g)
            val top = r * (unit + g)
            out.add(Rect(left, top, left + w * unit + (w - 1) * g, top + h * unit + (h - 1) * g))
            maxRow = maxOf(maxRow, r + h)
        }
        rects = out
        contentHeight = if (maxRow == 0) 0 else maxRow * (unit + gap()) - gap()
    }

    private fun layoutVisible(recycler: RecyclerView.Recycler) {
        detachAndScrapAttachedViews(recycler)
        for (i in rects.indices) {
            val r = rects[i]
            val top = paddingTop + r.top - scrollY
            val bottom = paddingTop + r.bottom - scrollY
            if (bottom < 0 || top > height) continue
            val v = recycler.getViewForPosition(i)
            addView(v)
            v.measure(
                View.MeasureSpec.makeMeasureSpec(r.width(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(r.height(), View.MeasureSpec.EXACTLY)
            )
            layoutDecoratedWithMargins(v, paddingLeft + r.left, top, paddingLeft + r.right, bottom)
        }
    }

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        compute(state.itemCount)
        scrollY = scrollY.coerceIn(0, maxScroll())
        layoutVisible(recycler)
    }

    override fun scrollVerticallyBy(dy: Int, recycler: RecyclerView.Recycler, state: RecyclerView.State): Int {
        val n = (scrollY + dy).coerceIn(0, maxScroll())
        val d = n - scrollY
        if (d != 0) { scrollY = n; layoutVisible(recycler) }
        return d
    }

    override fun scrollToPosition(position: Int) {
        scrollY = (rects.getOrNull(position)?.top ?: 0).coerceIn(0, maxScroll())
        requestLayout()
    }
}

class MainActivity : AppCompatActivity() {
    private val tiles = mutableListOf<Tile>()
    private var apps = listOf<AppInfo>()
    private var rows = listOf<Any>()          // String = буква, AppInfo = приложение, SettingsRow = пункт настроек
    private var editing = false
    private var awayRv: RecyclerView? = null  // список, который «улетел» при запуске приложения

    // настройки персонализации
    private val palette = listOf("#1E6FD9", "#D6342C", "#2F9E44", "#E8710A", "#8E44AD", "#00897B", "#C2185B", "#5D6B78", "#6D4C41", "#00ACC1")
    private var accent = Color.parseColor("#1E6FD9")
    private var dark = true
    private var wall = false
    private var trans = 0
    private val bg get() = if (dark) Color.BLACK else Color.WHITE
    private val fg get() = if (dark) Color.WHITE else Color.BLACK
    private val tileColor get() = ColorUtils.setAlphaComponent(accent, 255 * (100 - trans) / 100)

    private val handler = Handler(Looper.getMainLooper())
    private var cols = 4                      // 4 крупные или 6 мелких колонок
    private val gap get() = if (cols == 6) dp(3) else dp(4)
    private val unit get() = (resources.displayMetrics.widthPixels - 2 * dp(10) - (cols - 1) * gap) / cols
    private val prefs by lazy { getSharedPreferences("plitka", MODE_PRIVATE) }
    private val thin = Typeface.create("sans-serif-light", Typeface.NORMAL)
    private lateinit var tilesRv: RecyclerView
    private lateinit var listRv: RecyclerView
    private lateinit var pager: ViewPager2
    private lateinit var helper: ItemTouchHelper
    private lateinit var settingsView: ScrollView
    private lateinit var backdrop: View
    private lateinit var lock: LockView
    private var needLock = false
    private var ready = false
    private lateinit var panel: FrameLayout
    private lateinit var pTime: TextView
    private lateinit var pSub: TextView
    private var panelOpen = false
    private var panelCollapsed = false
    private var torchOn = false
    private var cancelSignal: CancellationSignal? = null
    private val qViews = mutableListOf<Pair<View, QTile>>()
    private var irisBmp: Bitmap? = null
    private val pickIris = registerForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) saveIris(uri) }
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            if (i?.action == Intent.ACTION_SCREEN_ON) {
                if (ready && lock.visibility == View.VISIBLE && hasWindowFocus()) lock.playIfNeeded()
            } else { needLock = true; showLockIfNeeded() }
        }
    }
    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) = reload()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun fmt(p: String) = SimpleDateFormat(p, Locale.getDefault()).format(Date())
    private fun animOn() = prefs.getBoolean("anim", true) && ValueAnimator.areAnimatorsEnabled()
    private fun accentOf(a: String): Int =
        if (a == "system" && Build.VERSION.SDK_INT >= 31) resources.getColor(android.R.color.system_accent1_600, theme)
        else Color.parseColor(if (a == "system") palette[0] else a)

    /** Ловим вылет и сохраняем текст ошибки, чтобы показать его при следующем запуске. */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                File(filesDir, "crash.txt").writeText("Android ${Build.VERSION.SDK_INT}, ${Build.MODEL}\n" + e.stackTraceToString())
            } catch (_: Throwable) {}
            prev?.uncaughtException(t, e)
        }
    }

    private fun showCrash(report: String) {
        val title = TextView(this).apply {
            text = "Плитка завершилась с ошибкой"; textSize = 20f; setTextColor(Color.WHITE); setPadding(dp(12), dp(16), dp(12), dp(4))
        }
        val tv = TextView(this).apply {
            text = report.take(7000); textSize = 11f; typeface = Typeface.MONOSPACE
            setTextColor(Color.WHITE); setTextIsSelectable(true); setPadding(dp(12), dp(8), dp(12), dp(12))
        }
        val copy = Button(this).apply {
            text = "Копировать ошибку"
            setOnClickListener {
                (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("crash", report))
                Toast.makeText(this@MainActivity, "Скопировано", Toast.LENGTH_SHORT).show()
            }
        }
        val again = Button(this).apply {
            text = "Запустить снова"
            setOnClickListener { File(filesDir, "crash.txt").delete(); recreate() }
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK) }
        col.addView(title); col.addView(copy); col.addView(again)
        col.addView(ScrollView(this).apply { addView(tv) }, LinearLayout.LayoutParams(MP, 0, 1f))
        setContentView(col)
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val crashFile = File(filesDir, "crash.txt")
        if (crashFile.exists()) { showCrash(crashFile.readText()); return }
        loadPrefs(); loadApps(); loadTiles()
        val pad = dp(10)

        tilesRv = RecyclerView(this).apply {
            layoutManager = TileLayoutManager({ cols }, { gap }, { tiles[it].size })
            adapter = TileAdapter()
            clipToPadding = false
            setPadding(pad, dp(24), pad, dp(80))
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }
        helper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT, 0
        ) {
            override fun isLongPressDragEnabled() = editing
            override fun onMove(rv: RecyclerView, v: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder): Boolean {
                val a = v.bindingAdapterPosition
                val b = t.bindingAdapterPosition
                if (a < 0 || b < 0) return false
                tiles.add(b, tiles.removeAt(a))
                rv.adapter!!.notifyItemMoved(a, b)
                return true
            }
            override fun onSwiped(v: RecyclerView.ViewHolder, d: Int) {}
            override fun clearView(rv: RecyclerView, v: RecyclerView.ViewHolder) {
                super.clearView(rv, v); saveTiles()
            }
        })
        helper.attachToRecyclerView(tilesRv)

        listRv = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = ListAdapter()
            clipToPadding = false
            setPadding(0, dp(24), 0, dp(40))
        }
        pager = ViewPager2(this).apply { adapter = Pages(listOf(tilesRv, listRv)) }
        settingsView = ScrollView(this).apply { visibility = View.GONE; isClickable = true }
        backdrop = View(this)
        val root = GestureRoot(this)
        root.addView(backdrop, FrameLayout.LayoutParams(MP, MP))
        root.addView(pager, FrameLayout.LayoutParams(MP, MP))
        root.addView(settingsView, FrameLayout.LayoutParams(MP, MP))
        panel = buildPanel()
        root.addView(panel, FrameLayout.LayoutParams(MP, MP))
        lock = LockView(this)
        root.addView(lock, FrameLayout.LayoutParams(MP, MP))
        setContentView(root)
        applyTheme()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (panelOpen) closePanel()
                else if (lock.visibility == View.VISIBLE) lock.goBack()
                else if (settingsView.visibility == View.VISIBLE) hideSettings()
                else if (editing) setEditing(false)
                else if (pager.currentItem != 0) pager.currentItem = 0
            }
        })
        val f = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply {
            addAction(Intent.ACTION_PACKAGE_REMOVED); addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, pkgReceiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(this, screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }, ContextCompat.RECEIVER_NOT_EXPORTED)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        tilesRv.doOnLayout { playIn(tilesRv) }   // плитки «въезжают» при запуске
        ready = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)   // кнопка «Домой»
        if (!ready) return
        if (panelOpen) closePanel()
        if (lock.visibility == View.VISIBLE) { lock.goBack(); return }
        if (settingsView.visibility == View.VISIBLE) hideSettings()
        if (editing) setEditing(false)
        if (pager.currentItem != 0) pager.currentItem = 0 else tilesRv.smoothScrollBy(0, -100000)
    }

    override fun onResume() {
        super.onResume()
        if (!ready) return
        handler.post(ticker)
        awayRv?.let { playIn(it); awayRv = null }   // возврат плиток после закрытия приложения
        if (needLock && prefs.getBoolean("lock_on", false) && lock.visibility != View.VISIBLE) showLock(false)
        if (lock.visibility == View.VISIBLE) lock.playIfNeeded()
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (ready && hasFocus && lock.visibility == View.VISIBLE) lock.playIfNeeded()
    }

    override fun onPause() { super.onPause(); handler.removeCallbacks(ticker) }
    override fun onDestroy() {
        super.onDestroy()
        if (ready) { unregisterReceiver(pkgReceiver); unregisterReceiver(screenReceiver) }
    }

    // ---------- тема ----------
    private fun loadPrefs() {
        accent = accentOf(prefs.getString("acc", palette[0]) ?: palette[0])
        dark = prefs.getBoolean("dark", true)
        wall = prefs.getBoolean("wall", false)
        trans = prefs.getInt("tr", 0)
        cols = if (prefs.getInt("cols", 4) == 6) 6 else 4
    }

    private fun applyTheme() {
        loadPrefs()
        backdrop.setBackgroundColor(bg)
        backdrop.visibility = if (wall) View.GONE else View.VISIBLE
        val bar = if (wall) Color.TRANSPARENT else bg
        window.statusBarColor = bar
        window.navigationBarColor = bar
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
        listRv.setBackgroundColor(if (wall) ColorUtils.setAlphaComponent(bg, 0xB8) else Color.TRANSPARENT)
        tilesRv.adapter!!.notifyDataSetChanged(); listRv.adapter!!.notifyDataSetChanged()
    }

    private fun applyGrid() {
        tilesRv.setPadding(dp(10), dp(24), dp(10), dp(80))
        tilesRv.adapter!!.notifyDataSetChanged()
    }

    // ---------- экран настроек ----------
    private fun buildSettings() {
        fun text(t: String, sp: Float, c: Int = fg, light: Boolean = false) = TextView(this).apply {
            text = t; textSize = sp; setTextColor(c); if (light) typeface = thin
        }
        fun head(t: String) = text(t, 14f, Color.parseColor("#8D8D8D")).apply { setPadding(0, dp(22), 0, dp(8)) }
        fun chip(t: String, on: Boolean, f: () -> Unit) = TextView(this).apply {
            text = t; textSize = 16f
            setTextColor(if (on) Color.WHITE else fg)
            setBackgroundColor(if (on) accent else ColorUtils.setAlphaComponent(fg, 0x22))
            setPadding(dp(18), dp(10), dp(18), dp(10))
            setOnClickListener { f() }
        }
        fun sw(t: String, on: Boolean, f: (Boolean) -> Unit) = SwitchCompat(this).apply {
            text = t; textSize = 16f; setTextColor(fg); isChecked = on
            setOnCheckedChangeListener { _, v -> f(v) }
        }
        fun chips(vararg items: View) = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            items.forEach { addView(it, LinearLayout.LayoutParams(WC, WC).apply { rightMargin = dp(8) }) }
        }

        fun inputRow(label: String, key: String, def: String) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(14), 0, 0)
            addView(text(label, 13f, Color.parseColor("#8D8D8D")))
            addView(EditText(this@MainActivity).apply {
                setText(prefs.getString(key, def)); setTextColor(fg); textSize = 18f; setSingleLine()
                setBackgroundColor(ColorUtils.setAlphaComponent(fg, 0x22))
                setPadding(dp(12), dp(10), dp(12), dp(10))
                doAfterTextChanged { prefs.edit().putString(key, it.toString()).apply() }
            })
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(40))
        }
        col.addView(text("Персонализация", 34f, fg, true))

        val prev = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#F6A04D"), Color.parseColor("#C2185B"), Color.parseColor("#2B5876"))
            )
        }
        repeat(3) {
            prev.addView(View(this).apply { setBackgroundColor(tileColor) },
                LinearLayout.LayoutParams(dp(64), dp(64)).apply { rightMargin = dp(8) })
        }
        val squares = (0 until 3).map { prev.getChildAt(it) }
        col.addView(prev, LinearLayout.LayoutParams(MP, WC).apply { topMargin = dp(16) })

        col.addView(head("Цвет акцента"))
        val cur = prefs.getString("acc", palette[0]) ?: palette[0]
        val grid = GridLayout(this).apply { columnCount = 6 }
        val all = palette + (if (Build.VERSION.SDK_INT >= 31) listOf("system") else emptyList())
        for (c in all) {
            val v = View(this).apply {
                background = GradientDrawable().apply {
                    setColor(accentOf(c)); setStroke(dp(3), if (c == cur) fg else Color.TRANSPARENT)
                }
                setOnClickListener { prefs.edit().putString("acc", c).apply(); applyTheme(); buildSettings() }
            }
            grid.addView(v, GridLayout.LayoutParams().apply { width = dp(44); height = dp(44); setMargins(0, 0, dp(8), dp(8)) })
        }
        col.addView(grid)
        if (Build.VERSION.SDK_INT >= 31) col.addView(text("Последний цвет берётся из системных обоев", 12f, Color.parseColor("#8D8D8D")))

        col.addView(head("Тема"))
        col.addView(chips(
            chip("Тёмная", dark) { prefs.edit().putBoolean("dark", true).apply(); applyTheme(); buildSettings() },
            chip("Светлая", !dark) { prefs.edit().putBoolean("dark", false).apply(); applyTheme(); buildSettings() }
        ))

        col.addView(head("Начальный экран"))
        col.addView(text("Размер плиток", 14f).apply { setPadding(0, 0, 0, dp(8)) })
        col.addView(chips(
            chip("Крупные: 4 в ряд", cols == 4) { prefs.edit().putInt("cols", 4).apply(); loadPrefs(); applyGrid(); buildSettings() },
            chip("Мелкие: 6 в ряд", cols == 6) { prefs.edit().putInt("cols", 6).apply(); loadPrefs(); applyGrid(); buildSettings() }
        ))
        col.addView(Space(this), LinearLayout.LayoutParams(MP, dp(12)))
        col.addView(sw("Показывать обои под плитками", wall) { prefs.edit().putBoolean("wall", it).apply(); applyTheme() })
        val tv = text("Прозрачность плиток: $trans%", 14f)
        tv.setPadding(0, dp(16), 0, 0)
        col.addView(tv)
        col.addView(SeekBar(this).apply {
            max = 100; progress = trans
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    trans = p; tv.text = "Прозрачность плиток: $p%"
                    squares.forEach { it.setBackgroundColor(tileColor) }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {
                    prefs.edit().putInt("tr", trans).apply(); tilesRv.adapter!!.notifyDataSetChanged()
                }
            })
        })

        col.addView(head("Анимации"))
        col.addView(sw("Анимации плиток и запуска приложений", prefs.getBoolean("anim", true)) { prefs.edit().putBoolean("anim", it).apply() })

        col.addView(head("Экран блокировки"))
        col.addView(sw("Включить экран блокировки Плитки", prefs.getBoolean("lock_on", false)) { prefs.edit().putBoolean("lock_on", it).apply() })
        col.addView(text("Появляется после выключения экрана. Это оформление лаунчера, а не защита телефона: настоящую блокировку задаёт система.", 12f, Color.parseColor("#8D8D8D")).apply { setPadding(0, dp(6), 0, dp(6)) })
        val mode = prefs.getString("lock_mode", "iris")
        col.addView(text("Способ входа", 14f).apply { setPadding(0, dp(10), 0, dp(8)) })
        col.addView(chips(
            chip("Радужка", mode == "iris") { prefs.edit().putString("lock_mode", "iris").apply(); buildSettings() },
            chip("ПИН-код", mode == "pin") {
                prefs.edit().putString("lock_mode", "pin").apply()
                if (!prefs.contains("pin_hash")) askPin { buildSettings() } else buildSettings()
            },
            chip("Android", mode == "android") { prefs.edit().putString("lock_mode", "android").apply(); buildSettings() }
        ))
        col.addView(text("Радужка — имитация. Android — настоящее подтверждение: система сама запросит отпечаток или лицо, что настроено на телефоне.", 12f, Color.parseColor("#8D8D8D")).apply { setPadding(0, dp(6), 0, 0) })
        val style = prefs.getString("iris_style", "lumia")
        col.addView(text("Анимация входа", 14f).apply { setPadding(0, dp(16), 0, dp(8)) })
        col.addView(chips(
            chip("Как на Lumia", style != "photo") { prefs.edit().putString("iris_style", "lumia").apply(); buildSettings() },
            chip("С фото радужки", style == "photo") { prefs.edit().putString("iris_style", "photo").apply(); buildSettings() }
        ))
        val after = prefs.getString("lock_after", "swipe")
        col.addView(text("После сканирования (стиль «Как на Lumia»)", 14f).apply { setPadding(0, dp(16), 0, dp(8)) })
        col.addView(chips(
            chip("Ждать свайп", after != "auto") { prefs.edit().putString("lock_after", "swipe").apply(); buildSettings() },
            chip("Открыть сразу", after == "auto") { prefs.edit().putString("lock_after", "auto").apply(); buildSettings() }
        ))
        col.addView(text("Фото радужки (для стиля «С фото»)", 14f).apply { setPadding(0, dp(16), 0, dp(8)) })
        val irisRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val prevBox = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#1B3A5C")) }
        if (style == "photo") prevBox.addView(IrisView(this).apply { bitmap = irisBitmap(); ringColor = accent; done = 1f }, FrameLayout.LayoutParams(MP, MP))
        else prevBox.addView(HelloView(this).apply { time = 2300f }, FrameLayout.LayoutParams(MP, MP))
        irisRow.addView(prevBox, LinearLayout.LayoutParams(dp(96), dp(96)))
        irisRow.addView(chips(
            chip("Выбрать фото", false) { pickIris.launch("image/*") },
            chip("Убрать", false) { File(filesDir, "iris.jpg").delete(); irisBmp = null; buildSettings() }
        ).apply { orientation = LinearLayout.VERTICAL }, LinearLayout.LayoutParams(WC, WC).apply { leftMargin = dp(12) })
        col.addView(irisRow)
        col.addView(inputRow("Имя пользователя", "user", "Пользователь"))
        col.addView(inputRow("Название устройства", "device", Build.MODEL))
        col.addView(chips(
            chip(if (prefs.contains("pin_hash")) "Сменить ПИН-код" else "Задать ПИН-код", false) { askPin { buildSettings() } },
            chip("Удалить ПИН", false) { prefs.edit().remove("pin_hash").apply(); buildSettings() }
        ).apply { setPadding(0, dp(16), 0, 0) })
        col.addView(chips(chip("Показать экран блокировки", false) { showLock() }).apply { setPadding(0, dp(16), 0, 0) })

        col.addView(head("Центр действий"))
        col.addView(sw("Шторка быстрых действий: свайп вниз у верхнего края", prefs.getBoolean("qs_on", true)) { prefs.edit().putBoolean("qs_on", it).apply() })

        col.addView(head("Раскладка"))
        col.addView(chips(chip("Сбросить плитки", false) {
            prefs.edit().remove("tiles").apply(); tiles.clear(); loadTiles(); tilesRv.adapter!!.notifyDataSetChanged()
            Toast.makeText(this, "Плитки сброшены", Toast.LENGTH_SHORT).show()
        }))

        settingsView.setBackgroundColor(bg)
        settingsView.removeAllViews()
        settingsView.addView(col)
    }

    private fun showSettings() {
        buildSettings()
        settingsView.visibility = View.VISIBLE
        settingsView.cameraDistance = 12000f * resources.displayMetrics.density
        settingsView.pivotX = 0f
        if (animOn()) {
            settingsView.rotationY = -75f; settingsView.alpha = 0f
            settingsView.animate().rotationY(0f).alpha(1f).setDuration(260).setInterpolator(DecelerateInterpolator()).start()
        } else { settingsView.rotationY = 0f; settingsView.alpha = 1f }
    }

    private fun hideSettings() {
        if (animOn()) settingsView.animate().rotationY(-75f).alpha(0f).setDuration(200)
            .setInterpolator(AccelerateInterpolator()).withEndAction { settingsView.visibility = View.GONE }.start()
        else settingsView.visibility = View.GONE
    }

    // ---------- центр действий (шторка как в Windows 10 Mobile) ----------
    private fun canOpenPanel() = ready && !panelOpen && prefs.getBoolean("qs_on", true) &&
        lock.visibility != View.VISIBLE && settingsView.visibility != View.VISIBLE && !editing

    private fun startSafe(i: Intent) {
        try { closePanel(); startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (e: Exception) { Toast.makeText(this, "Не удалось открыть", Toast.LENGTH_SHORT).show() }
    }

    private fun sysIntent(action: String): () -> Unit = { startSafe(Intent(action)) }

    private fun toggleTorch() {
        try {
            val cm = getSystemService(CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            if (id == null) { Toast.makeText(this, "Вспышка не найдена", Toast.LENGTH_SHORT).show(); return }
            torchOn = !torchOn
            cm.setTorchMode(id, torchOn)
        } catch (e: Exception) {
            torchOn = false
            Toast.makeText(this, "Не удалось включить фонарик", Toast.LENGTH_SHORT).show()
        }
    }

    private fun quickTiles(): List<QTile> {
        fun gs(k: String, d: Int = 0) = try { Settings.Global.getInt(contentResolver, k, d) } catch (e: Exception) { d }
        fun ss(k: String, d: Int = 0) = try { Settings.System.getInt(contentResolver, k, d) } catch (e: Exception) { d }
        return listOf(
            QTile("Подключиться", ICON_CAST, { false }, sysIntent(Settings.ACTION_CAST_SETTINGS)),
            QTile("Экономия заряда", ICON_BATT, { (getSystemService(POWER_SERVICE) as PowerManager).isPowerSaveMode }, sysIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS)),
            QTile("Фонарик", ICON_TORCH, { torchOn }, { toggleTorch() }),
            QTile("Заметка", ICON_NOTE, { false }, { startSafe(Intent("android.intent.action.CREATE_NOTE")) }),
            QTile("Виртуальная сеть (VPN)", ICON_VPN, { false }, sysIntent(Settings.ACTION_VPN_SETTINGS)),
            QTile("Расположение", ICON_PIN, { (getSystemService(LOCATION_SERVICE) as LocationManager).isLocationEnabled }, sysIntent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)),
            QTile("Режим «В самолёте»", ICON_PLANE, { gs(Settings.Global.AIRPLANE_MODE_ON) == 1 }, sysIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)),
            QTile("Камера", ICON_CAM, { false }, { startSafe(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) }),
            QTile("Передача данных", ICON_DATA, { false }, sysIntent(Settings.ACTION_WIRELESS_SETTINGS)),
            QTile("Мобильный хот-спот", ICON_HOT, { false }, sysIntent(Settings.ACTION_WIRELESS_SETTINGS)),
            QTile("Выключено", ICON_MOON, { (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL }, sysIntent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)),
            QTile("Автоматическая яркость", ICON_SUN, { ss(Settings.System.SCREEN_BRIGHTNESS_MODE) == 1 }, sysIntent(Settings.ACTION_DISPLAY_SETTINGS)),
            QTile("Wi-Fi", ICON_WIFI, { gs("wifi_on") != 0 }, sysIntent(Settings.ACTION_WIFI_SETTINGS)),
            QTile("Bluetooth", ICON_BT, { gs("bluetooth_on") != 0 }, sysIntent(Settings.ACTION_BLUETOOTH_SETTINGS)),
            QTile("Блокировка вращения", ICON_ROT, { ss(Settings.System.ACCELEROMETER_ROTATION, 1) == 0 }, sysIntent(Settings.ACTION_DISPLAY_SETTINGS)),
            QTile("Все параметры", ICON_SET, { false }, sysIntent(Settings.ACTION_SETTINGS))
        )
    }

    private fun buildPanel(): FrameLayout {
        val p = object : FrameLayout(this) {
            private var y0 = 0f
            override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
                if (e.actionMasked == MotionEvent.ACTION_DOWN) y0 = e.y
                if (e.actionMasked == MotionEvent.ACTION_MOVE && e.y - y0 < -dp(40)) { closePanel(); return true }
                return false
            }
        }
        p.setBackgroundColor(Color.argb(250, 0, 0, 0))
        p.visibility = View.GONE
        p.isClickable = true
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), 0, dp(8), dp(40)) }

        // шапка: сигнал и Wi-Fi слева, время, заряд и дата справа
        val head = FrameLayout(this)
        val left = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), dp(12), 0, 0) }
        left.addView(GlyphView(this, ICON_DATA), LinearLayout.LayoutParams(dp(22), dp(22)))
        left.addView(GlyphView(this, ICON_WIFI), LinearLayout.LayoutParams(dp(22), dp(22)).apply { leftMargin = dp(8) })
        head.addView(left, FrameLayout.LayoutParams(WC, WC, Gravity.START))
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END; setPadding(0, dp(6), dp(8), 0) }
        pTime = TextView(this).apply { textSize = 22f; typeface = thin; setTextColor(Color.WHITE); gravity = Gravity.END }
        pSub = TextView(this).apply { textSize = 13f; setTextColor(Color.argb(200, 255, 255, 255)); gravity = Gravity.END }
        right.addView(pTime); right.addView(pSub)
        head.addView(right, FrameLayout.LayoutParams(WC, WC, Gravity.END))
        col.addView(head, LinearLayout.LayoutParams(MP, WC))

        // быстрые действия 4×4
        val grid = GridLayout(this).apply { columnCount = 4 }
        val w = (resources.displayMetrics.widthPixels - dp(16)) / 4 - dp(4)
        qViews.clear()
        for (q in quickTiles()) {
            val t = FrameLayout(this)
            t.addView(GlyphView(this, q.icon), FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP or Gravity.START).apply { setMargins(dp(10), dp(10), 0, 0) })
            t.addView(TextView(this).apply {
                text = q.label; textSize = 12f; setTextColor(Color.WHITE); maxLines = 3
                setPadding(dp(10), 0, dp(6), dp(8))
            }, FrameLayout.LayoutParams(MP, WC, Gravity.BOTTOM))
            t.setOnClickListener { q.tap(); refreshPanel() }
            grid.addView(t, GridLayout.LayoutParams().apply { width = w; height = (w * 0.78f).toInt(); setMargins(dp(2), dp(2), dp(2), dp(2)) })
            qViews.add(Pair(t, q))
        }
        col.addView(grid, LinearLayout.LayoutParams(WC, WC).apply { topMargin = dp(18) })

        // «Очистить все» и «Свернуть»
        val row = FrameLayout(this)
        val clear = TextView(this).apply { text = "Очистить все ✕"; textSize = 17f; setTextColor(accent); setPadding(dp(8), dp(8), dp(8), dp(8)) }
        clear.setOnClickListener { Toast.makeText(this, "Уведомлений нет", Toast.LENGTH_SHORT).show() }
        val collapse = TextView(this).apply { text = "Свернуть ▲"; textSize = 17f; setTextColor(accent); setPadding(dp(8), dp(8), dp(8), dp(8)) }
        collapse.setOnClickListener {
            panelCollapsed = !panelCollapsed
            for (i in 4 until grid.childCount) grid.getChildAt(i).visibility = if (panelCollapsed) View.GONE else View.VISIBLE
            collapse.text = if (panelCollapsed) "Развернуть ▼" else "Свернуть ▲"
        }
        row.addView(clear, FrameLayout.LayoutParams(WC, WC, Gravity.START))
        row.addView(collapse, FrameLayout.LayoutParams(WC, WC, Gravity.END))
        col.addView(row, LinearLayout.LayoutParams(MP, WC).apply { topMargin = dp(14) })
        col.addView(TextView(this).apply {
            text = "Нет новых уведомлений"; textSize = 15f; setTextColor(Color.argb(160, 255, 255, 255)); setPadding(dp(8), dp(24), 0, 0)
        })
        p.addView(col, FrameLayout.LayoutParams(MP, WC))

        // нижняя полоса: нажатие или свайп вверх закрывает шторку
        val handle = FrameLayout(this).apply { setBackgroundColor(accent) }
        handle.addView(TextView(this).apply { text = "≡"; textSize = 18f; setTextColor(Color.WHITE); gravity = Gravity.CENTER }, FrameLayout.LayoutParams(MP, MP))
        handle.setOnClickListener { closePanel() }
        p.addView(handle, FrameLayout.LayoutParams(MP, dp(28), Gravity.BOTTOM))
        return p
    }

    private fun refreshPanel() {
        pTime.text = fmt("HH:mm")
        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val pct = if (bi == null) 0 else bi.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / maxOf(1, bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100))
        pSub.text = "$pct%   ${fmt("dd.MM")}"
        for ((v, q) in qViews) {
            val on = try { q.state() } catch (e: Exception) { false }
            v.setBackgroundColor(if (on) accent else Color.parseColor("#333333"))
        }
    }

    private fun openPanel() {
        if (panelOpen) return
        panelOpen = true
        refreshPanel()
        panel.animate().cancel()
        panel.visibility = View.VISIBLE
        if (animOn()) {
            panel.translationY = -resources.displayMetrics.heightPixels.toFloat()
            panel.animate().translationY(0f).setDuration(240).setInterpolator(DecelerateInterpolator()).start()
        } else panel.translationY = 0f
    }

    private fun closePanel() {
        if (!panelOpen) return
        panelOpen = false
        panel.animate().cancel()
        if (animOn()) panel.animate().translationY(-resources.displayMetrics.heightPixels.toFloat()).setDuration(200)
            .setInterpolator(AccelerateInterpolator()).withEndAction { panel.visibility = View.GONE }.start()
        else panel.visibility = View.GONE
    }

    // ---------- системная биометрия (отпечаток или лицо, что настроено в Android) ----------
    private fun askSystemAuth(onOk: () -> Unit, onEnd: () -> Unit) {
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Нужен Android 11 или новее", Toast.LENGTH_SHORT).show(); onOk(); return
        }
        val auth = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val bm = getSystemService(BiometricManager::class.java)
        if (bm == null || bm.canAuthenticate(auth) != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, "Отпечаток или лицо не настроены в системе: экран блокировки пропущен", Toast.LENGTH_LONG).show()
            onOk(); return
        }
        val prompt = BiometricPrompt.Builder(this)
            .setTitle("Плитка").setSubtitle("Подтвердите, что это вы")
            .setAllowedAuthenticators(auth).build()
        val signal = CancellationSignal()
        cancelSignal = signal
        prompt.authenticate(signal, mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) { onOk() }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) { onEnd() }
        })
    }

    // ---------- экран блокировки ----------
    /** play = true: сразу запустить анимацию (кнопка в настройках); false: ждём, когда экран реально включат. */
    private fun showLock(play: Boolean = true) {
        if (settingsView.visibility == View.VISIBLE) settingsView.visibility = View.GONE
        closePanel()
        lock.reset()
        lock.visibility = View.VISIBLE
        pager.visibility = View.INVISIBLE
        if (play) lock.playIfNeeded()
    }

    private fun showLockIfNeeded() { if (prefs.getBoolean("lock_on", false)) showLock(false) }

    private fun hash(s: String) = MessageDigest.getInstance("SHA-256").digest("plitka:$s".toByteArray())
        .joinToString("") { "%02x".format(it) }

    private fun irisBitmap(): Bitmap? {
        if (irisBmp == null) {
            val f = File(filesDir, "iris.jpg")
            if (f.exists()) irisBmp = BitmapFactory.decodeFile(f.path)
        }
        return irisBmp
    }

    private fun saveIris(uri: Uri) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1000) sample *= 2
            val bmp = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return
            File(filesDir, "iris.jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            irisBmp = null
            buildSettings()
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show()
        }
    }

    private fun askPin(after: () -> Unit) {
        val et = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "4–6 цифр"
            filters = arrayOf(InputFilter.LengthFilter(6))
        }
        androidx.appcompat.app.AlertDialog.Builder(this).setTitle("ПИН-код").setView(et)
            .setPositiveButton("Сохранить") { _, _ ->
                val v = et.text.toString()
                if (v.length in 4..6) prefs.edit().putString("pin_hash", hash(v)).putInt("pin_len", v.length).apply()
                else Toast.makeText(this, "ПИН-код должен состоять из 4–6 цифр", Toast.LENGTH_SHORT).show()
                after()
            }
            .setNegativeButton("Отмена") { _, _ -> after() }
            .show()
    }

    // ---------- анимации «турникет» ----------
    /** Плитки/строки поворачиваются вокруг левого края экрана и исчезают; нажатая — последней. */
    private fun turnAway(rv: RecyclerView, tapped: View) {
        awayRv = rv
        val kids = (0 until rv.childCount).map { rv.getChildAt(it) }
        kids.sortedByDescending { hypot((it.left - tapped.left).toFloat(), (it.top - tapped.top).toFloat()) }
            .forEachIndexed { idx, v ->
                v.cameraDistance = 12000f * resources.displayMetrics.density
                v.pivotX = -v.left.toFloat(); v.pivotY = v.height / 2f
                v.animate().rotationY(-75f).alpha(0f).setStartDelay(minOf(idx * 10L, 150L))
                    .setDuration(200).setInterpolator(AccelerateInterpolator()).start()
            }
    }

    /** Обратное движение: плитки «въезжают» по очереди. */
    private fun playIn(rv: RecyclerView) {
        val kids = (0 until rv.childCount).map { rv.getChildAt(it) }
        if (!animOn()) { kids.forEach { it.alpha = 1f; it.rotationY = 0f }; return }
        kids.forEachIndexed { idx, v ->
            v.cameraDistance = 12000f * resources.displayMetrics.density
            v.pivotX = -v.left.toFloat(); v.pivotY = v.height / 2f
            v.rotationY = -75f; v.alpha = 0f
            v.animate().rotationY(0f).alpha(1f).setStartDelay(minOf(idx * 18L, 260L))
                .setDuration(280).setInterpolator(DecelerateInterpolator())
                .withEndAction { v.pivotX = v.width / 2f; v.pivotY = v.height / 2f }.start()
        }
    }

    // ---------- данные ----------
    private fun loadApps() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(i, 0)
            .map { AppInfo(it.loadLabel(packageManager).toString(), it.activityInfo.packageName) }
            .filter { it.pkg != packageName }
            .distinctBy { it.pkg }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        val out = mutableListOf<Any>()
        out += SettingsRow
        var cur = ""
        for (a in apps) {
            val c = a.label.firstOrNull()?.takeIf { it.isLetter() }?.uppercase() ?: "#"
            if (c != cur) { cur = c; out += c }
            out += a
        }
        rows = out
    }

    private fun loadTiles() {
        val s = prefs.getString("tiles", null)
        val installed = apps.map { it.pkg }.toSet()
        if (s == null) {
            tiles += Tile("@clock", 2); tiles += Tile("@date", 2)
            apps.take(8).forEach { tiles += Tile(it.pkg, 1) }
        } else s.split(";").filter { it.isNotEmpty() }.forEach {
            val parts = it.split("|")
            val id = parts[0]
            if (id.startsWith("@") || id in installed) tiles += Tile(id, parts[1].toInt(), parts.getOrNull(2) == "1")
        }
    }

    private fun saveTiles() =
        prefs.edit().putString("tiles", tiles.joinToString(";") { "${it.id}|${it.size}|${if (it.bare) 1 else 0}" }).apply()

    private fun reload() {
        loadApps()
        val inst = apps.map { it.pkg }.toSet()
        tiles.removeAll { !it.id.startsWith("@") && it.id !in inst }
        tilesRv.adapter!!.notifyDataSetChanged(); listRv.adapter!!.notifyDataSetChanged(); saveTiles()
    }

    private fun labelOf(pkg: String) = apps.firstOrNull { it.pkg == pkg }?.label ?: pkg

    private fun setEditing(v: Boolean) { editing = v; tilesRv.adapter!!.notifyDataSetChanged() }

    private fun launch(id: String, from: View? = null, rv: RecyclerView? = null) {
        val i = try {
            when (id) {
                "@clock" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
                "@date" -> Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                else -> packageManager.getLaunchIntentForPackage(id)
            }
        } catch (e: Exception) { null }
        if (i == null) { Toast.makeText(this, "Не удалось открыть", Toast.LENGTH_SHORT).show(); return }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // приложение «вырастает» из нажатой плитки
        val opts = from?.let { ActivityOptions.makeScaleUpAnimation(it, 0, 0, it.width, it.height).toBundle() }
        if (from != null && rv != null && animOn()) {
            turnAway(rv, from)
            handler.postDelayed({ start(i, opts) }, 170)
        } else start(i, opts)
    }

    private fun start(i: Intent, o: Bundle?) {
        try { startActivity(i, o) } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть", Toast.LENGTH_SHORT).show()
            awayRv?.let { playIn(it) }; awayRv = null
        }
    }

    private fun togglePin(pkg: String) {
        val i = tiles.indexOfFirst { it.id == pkg }
        if (i >= 0) {
            tiles.removeAt(i); tilesRv.adapter!!.notifyItemRemoved(i)
        } else {
            tiles += Tile(pkg, 2); tilesRv.adapter!!.notifyItemInserted(tiles.size - 1)
            pager.currentItem = 0; tilesRv.scrollToPosition(tiles.size - 1)
        }
        saveTiles()
    }

    // ---------- живые плитки ----------
    private val ticker = object : Runnable {
        var n = 0
        override fun run() {
            n++
            if (lock.visibility == View.VISIBLE && lock.state == 0) lock.refresh()
            if (panelOpen) refreshPanel()
            holders().forEach { vh ->
                val p = vh.bindingAdapterPosition
                if (p >= 0) setTexts(vh, tiles[p])
            }
            if (n % 4 == 0 && !editing) {
                holders().filter { val p = it.bindingAdapterPosition; p >= 0 && tiles[p].size > 1 }
                    .randomOrNull()?.let { flip(it) }
            }
            handler.postDelayed(this, 1000)
        }
    }

    private fun holders() = (0 until tilesRv.childCount).map { tilesRv.getChildViewHolder(tilesRv.getChildAt(it)) as TileVH }

    private fun setTexts(vh: TileVH, t: Tile) {
        when (t.id) {
            "@clock" -> { vh.big.text = fmt("HH:mm"); vh.label.text = fmt("EEEE"); vh.back.text = fmt("d MMMM") }
            "@date" -> { vh.big.text = fmt("d"); vh.label.text = fmt("EEEE, LLLL"); vh.back.text = fmt("LLLL yyyy") }
            else -> { vh.label.text = labelOf(t.id); vh.back.text = labelOf(t.id) }
        }
    }

    private fun applyFace(vh: TileVH) {
        val front = !vh.showBack
        vh.back.visibility = if (front) View.GONE else View.VISIBLE
        vh.big.visibility = if (front && vh.live) View.VISIBLE else View.GONE
        vh.icon.visibility = if (front && !vh.live) View.VISIBLE else View.GONE
        vh.label.visibility = if (front && vh.labelOn) View.VISIBLE else View.GONE
    }

    private fun flip(vh: TileVH) {
        val r = vh.root
        r.pivotX = r.width / 2f; r.pivotY = r.height / 2f
        r.cameraDistance = 9000f * resources.displayMetrics.density
        r.animate().rotationX(90f).setDuration(180).withEndAction {
            vh.showBack = !vh.showBack
            applyFace(vh)
            r.rotationX = -90f
            r.animate().rotationX(0f).setDuration(180).start()
        }.start()
    }

    // ---------- меню ----------
    private fun tileMenu(v: View, vh: TileVH) {
        val cur = tiles.getOrNull(vh.bindingAdapterPosition)
        PopupMenu(this, v).apply {
            menu.add(0, 1, 0, "Маленькая"); menu.add(0, 2, 1, "Средняя")
            menu.add(0, 4, 2, "Широкая"); menu.add(0, 5, 3, "Большая")
            menu.add(0, 20, 4, if (cur?.bare == true) "Вернуть фон плитки" else "Прозрачный фон")
            menu.add(0, 11, 5, "Открепить")
            setOnMenuItemClickListener {
                val p = vh.bindingAdapterPosition
                if (p >= 0) {
                    when (it.itemId) {
                        11 -> { tiles.removeAt(p); tilesRv.adapter!!.notifyItemRemoved(p) }
                        20 -> { tiles[p].bare = !tiles[p].bare; tilesRv.adapter!!.notifyItemChanged(p) }
                        else -> { tiles[p].size = it.itemId; tilesRv.adapter!!.notifyItemChanged(p) }
                    }
                    saveTiles()
                }
                true
            }
        }.show()
    }

    private fun appMenu(v: View, a: AppInfo) {
        PopupMenu(this, v).apply {
            val pinned = tiles.any { it.id == a.pkg }
            menu.add(0, 1, 0, if (pinned) "Открепить от начального экрана" else "Закрепить на начальном экране")
            menu.add(0, 2, 1, "О приложении"); menu.add(0, 3, 2, "Удалить")
            setOnMenuItemClickListener {
                val uri = Uri.parse("package:${a.pkg}")
                when (it.itemId) {
                    1 -> togglePin(a.pkg)
                    2 -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                    3 -> startActivity(Intent(Intent.ACTION_DELETE, uri))
                }
                true
            }
        }.show()
    }

    // ---------- адаптеры ----------
    inner class TileAdapter : RecyclerView.Adapter<TileVH>() {
        override fun getItemCount() = tiles.size

        override fun onCreateViewHolder(p: ViewGroup, t: Int): TileVH {
            val c = p.context
            val root = FrameLayout(c)
            val icon = ImageView(c)
            val big = TextView(c).apply {
                textSize = 40f; setTextColor(Color.WHITE); typeface = thin; setPadding(dp(10), 0, dp(10), dp(22))
            }
            val label = TextView(c).apply { textSize = 12f; setTextColor(Color.WHITE); setPadding(dp(8), 0, dp(8), dp(6)) }
            val back = TextView(c).apply {
                textSize = 22f; setTextColor(Color.WHITE); typeface = thin
                gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), 0, dp(10), 0)
            }
            listOf(big, label, back).forEach { it.setShadowLayer(4f, 0f, 1f, Color.argb(140, 0, 0, 0)) }
            root.addView(icon, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER))
            root.addView(big, FrameLayout.LayoutParams(MP, MP, Gravity.BOTTOM or Gravity.START))
            root.addView(label, FrameLayout.LayoutParams(MP, MP, Gravity.BOTTOM or Gravity.START))
            root.addView(back, FrameLayout.LayoutParams(MP, MP))
            return TileVH(root, icon, big, label, back)
        }

        override fun onBindViewHolder(vh: TileVH, p: Int) {
            val t = tiles[p]
            vh.root.setBackgroundColor(if (t.bare) Color.TRANSPARENT else tileColor)
            vh.root.alpha = 1f; vh.root.rotationX = 0f; vh.root.rotationY = 0f
            vh.root.scaleX = if (editing) 0.94f else 1f
            vh.root.scaleY = vh.root.scaleX
            vh.showBack = false
            vh.live = t.id.startsWith("@")
            vh.labelOn = vh.live || t.size > 1
            vh.label.gravity = Gravity.BOTTOM or Gravity.START
            vh.big.textSize = when { t.size == 1 -> if (cols == 6) 15f else 22f; cols == 6 -> 30f; else -> 40f }
            vh.label.textSize = if (cols == 6) 11f else 12f
            if (!vh.live) {
                val side = if (t.size == 1) (unit * 0.5f).toInt() else minOf(unit, if (t.size == 5) dp(80) else dp(64))
                vh.icon.layoutParams = FrameLayout.LayoutParams(side, side, Gravity.CENTER)
                try { vh.icon.setImageDrawable(packageManager.getApplicationIcon(t.id)) } catch (e: Exception) {}
            }
            setTexts(vh, t); applyFace(vh)
            // «вдавливание» плитки при касании
            vh.root.setOnTouchListener { v, e ->
                if (!editing && animOn()) when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.pivotX = v.width / 2f; v.pivotY = v.height / 2f
                        v.cameraDistance = 9000f * resources.displayMetrics.density
                        v.animate().rotationY((e.x / v.width - .5f) * 18f).rotationX(-(e.y / v.height - .5f) * 18f)
                            .scaleX(.95f).scaleY(.95f).setDuration(90).start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.animate().rotationX(0f).rotationY(0f).scaleX(1f).scaleY(1f).setDuration(150).start()
                }
                false
            }
            vh.root.setOnClickListener { if (editing) tileMenu(it, vh) else launch(t.id, it, tilesRv) }
            vh.root.setOnLongClickListener { if (editing) false else { setEditing(true); true } }
        }
    }

    inner class ListAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = rows.size
        override fun getItemViewType(p: Int) = when (rows[p]) { is String -> 0; is AppInfo -> 1; else -> 2 }

        override fun onCreateViewHolder(parent: ViewGroup, t: Int): RecyclerView.ViewHolder {
            val c = parent.context
            if (t == 0) {
                val tv = TextView(c).apply {
                    textSize = 24f; gravity = Gravity.CENTER; typeface = thin
                    background = GradientDrawable()
                    layoutParams = RecyclerView.LayoutParams(dp(44), dp(44)).apply { setMargins(dp(14), dp(12), 0, dp(2)) }
                }
                return object : RecyclerView.ViewHolder(tv) {}
            }
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), 0, dp(14), 0); layoutParams = RecyclerView.LayoutParams(MP, dp(56))
            }
            val iv = ImageView(c).apply { setPadding(dp(5), dp(5), dp(5), dp(5)) }
            val tv = TextView(c).apply { textSize = 20f; typeface = thin }
            row.addView(iv, LinearLayout.LayoutParams(dp(40), dp(40)))
            row.addView(tv, LinearLayout.LayoutParams(WC, WC).apply { leftMargin = dp(14) })
            return RowVH(row, iv, tv)
        }

        override fun onBindViewHolder(h: RecyclerView.ViewHolder, p: Int) {
            val r = rows[p]
            h.itemView.alpha = 1f; h.itemView.rotationY = 0f
            if (r is String) {
                val tv = h.itemView as TextView
                tv.text = r; tv.setTextColor(accent)
                (tv.background as GradientDrawable).setStroke(dp(2), accent)
                return
            }
            h as RowVH
            h.icon.setBackgroundColor(accent)
            h.label.setTextColor(fg)
            if (r is SettingsRow) {
                h.label.text = "Настройки Плитки"
                h.icon.setImageResource(android.R.drawable.ic_menu_preferences)
                h.icon.setColorFilter(Color.WHITE)
                h.itemView.setOnClickListener { showSettings() }
                h.itemView.setOnLongClickListener(null)
                return
            }
            val a = r as AppInfo
            h.label.text = a.label
            h.icon.clearColorFilter()
            try { h.icon.setImageDrawable(packageManager.getApplicationIcon(a.pkg)) } catch (e: Exception) {}
            h.itemView.setOnClickListener { launch(a.pkg, it, listRv) }
            h.itemView.setOnLongClickListener { appMenu(it, a); true }
        }
    }

    /** Корневой контейнер: свайп вниз от верхнего края открывает центр действий. */
    inner class GestureRoot(c: Context) : FrameLayout(c) {
        private var sx = 0f
        private var sy = 0f
        private var armed = false
        override fun dispatchTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { sx = e.x; sy = e.y; armed = sy < dp(80) && canOpenPanel() }
                MotionEvent.ACTION_MOVE -> if (armed) {
                    val dy = e.y - sy
                    if (dy > dp(28) && dy > abs(e.x - sx) * 1.5f) {
                        armed = false
                        val cancel = MotionEvent.obtain(e)
                        cancel.action = MotionEvent.ACTION_CANCEL
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                        openPanel()
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> armed = false
            }
            return super.dispatchTouchEvent(e)
        }
    }

    /** Экран блокировки: время и дата, свайп вверх, затем радужка (имитация) или ПИН-код. */
    inner class LockView(c: Context) : FrameLayout(c) {
        var state = 0                       // 0 — экран блокировки, 1 — вход
        private val entered = StringBuilder()
        private var anim: ValueAnimator? = null
        private var downY = 0f
        private val timeTv = TextView(c).apply { textSize = 84f; typeface = thin; setTextColor(Color.WHITE); includeFontPadding = false }
        private val dateTv = TextView(c).apply { textSize = 22f; typeface = thin; setTextColor(Color.WHITE) }
        private val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(28), dp(40), dp(28), 0) }
        private val hint = TextView(c).apply { text = "↑\nПроведите вверх"; gravity = Gravity.CENTER; textSize = 14f; setTextColor(Color.WHITE) }
        private val sign = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE; isClickable = true; setPadding(dp(24), dp(72), dp(24), dp(24))
        }
        private val nameTv = TextView(c).apply { textSize = 30f; typeface = thin; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        private val devTv = TextView(c).apply { textSize = 14f; setTextColor(Color.argb(180, 255, 255, 255)); gravity = Gravity.CENTER }
        private val iris = IrisView(c)
        private val hello = HelloView(c)
        private val helloText = TextView(c).apply { textSize = 22f; typeface = thin; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        private var played = false
        private var prompting = false
        private val status = TextView(c).apply { textSize = 18f; typeface = thin; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        private val dots = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        private val keypad = GridLayout(c).apply { columnCount = 3 }
        private val backBtn = TextView(c).apply { text = "Назад"; textSize = 16f; setTextColor(Color.WHITE); setPadding(dp(16), dp(12), dp(16), dp(12)) }

        private val scanDone = Runnable {
            status.text = "Здравствуйте, ${prefs.getString("user", "Пользователь")}"
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 450
                addUpdateListener {
                    val v = it.animatedValue as Float
                    iris.done = v
                    iris.flash = (if (v < .3f) v / .3f else (1f - v) / .7f) * .8f
                    iris.invalidate()
                }
                start()
            }
            this@MainActivity.handler.postDelayed(doUnlock, 1000)
        }
        private val doUnlock = Runnable { unlock() }

        private fun pinMode() = prefs.getString("lock_mode", "iris") == "pin" && prefs.contains("pin_hash")

        fun refresh() {
            timeTv.text = fmt("HH:mm")
            dateTv.text = fmt("EEEE, d MMMM")
        }

        fun reset() {
            anim?.cancel()
            this@MainActivity.handler.removeCallbacks(scanDone); this@MainActivity.handler.removeCallbacks(doUnlock)
            col.animate().cancel(); sign.animate().cancel(); hint.animate().cancel()
            state = 0; entered.clear()
            status.alpha = 1f
            val l = lumiaOn()
            hello.visibility = if (l) View.VISIBLE else View.GONE
            helloText.visibility = if (l) View.VISIBLE else View.GONE
            helloText.alpha = 0f; hello.time = 0f; hello.invalidate()
            timeTv.setPadding(0, if (l) dp(8) else dp(40), 0, 0)
            played = false
            prompting = false
            cancelSignal?.cancel()
            hint.text = if (androidOn()) "↑\nПроведите вверх, чтобы подтвердить личность" else "↑\nПроведите вверх"
            rotationY = 0f; alpha = 1f
            col.translationY = 0f; col.alpha = 1f; hint.alpha = 1f; hint.visibility = View.VISIBLE
            sign.visibility = View.GONE
            setBackgroundColor(if (wall) Color.argb(100, 0, 0, 0) else Color.BLACK)
            refresh()
        }

        fun goBack() { if (state == 1) reset() }

        /** Лёгкий режим «как на Lumia»: анимация на самом экране блокировки, свайп вверх сразу открывает. */
        private fun androidOn() = prefs.getString("lock_mode", "iris") == "android"
        private fun lumiaOn() = !pinMode() && !androidOn() && prefs.getString("iris_style", "lumia") != "photo"

        private fun snapBack() {
            col.animate().translationY(0f).alpha(1f).setDuration(180).start()
            hint.animate().alpha(1f).setDuration(180).start()
        }

        /** Системное подтверждение: Android сам спросит отпечаток или лицо. */
        fun requestBiometric() {
            if (state != 0 || prompting) return
            prompting = true
            askSystemAuth({ prompting = false; unlock() }, { prompting = false })
        }

        /** Запускает анимацию глаза и смайлика сразу, как только экран блокировки виден. */
        fun playIfNeeded() {
            if (state != 0 || played || visibility != View.VISIBLE) return
            if (androidOn()) {
                played = true
                this@MainActivity.handler.postDelayed({ if (visibility == View.VISIBLE && state == 0) requestBiometric() }, 350)
                return
            }
            if (!lumiaOn()) return
            played = true
            anim?.cancel()
            helloText.text = "Здравствуйте, ${prefs.getString("user", "Пользователь")}"
            helloText.alpha = 0f
            hello.time = 0f
            anim = ValueAnimator.ofFloat(0f, 3300f).apply {
                duration = 3300; interpolator = LinearInterpolator()
                addUpdateListener {
                    val t = it.animatedValue as Float
                    hello.time = t; hello.invalidate()
                    helloText.alpha = smooth(seg(t, 1500f, 1900f))
                }
                start()
            }
            if (prefs.getString("lock_after", "swipe") == "auto") this@MainActivity.handler.postDelayed(doUnlock, 3800)
        }

        private fun enter() {
            state = 1
            val pin = pinMode()
            nameTv.text = prefs.getString("user", "Пользователь")
            devTv.text = prefs.getString("device", Build.MODEL)
            iris.visibility = if (pin) View.GONE else View.VISIBLE
            nameTv.visibility = View.VISIBLE
            dots.visibility = if (pin) View.VISIBLE else View.GONE
            keypad.visibility = dots.visibility
            entered.clear(); updateDots()
            hint.visibility = View.GONE
            sign.alpha = 0f; sign.visibility = View.VISIBLE
            sign.animate().alpha(1f).setDuration(220).start()
            col.animate().alpha(0f).translationY(-dp(40).toFloat()).setDuration(220).start()
            if (pin) status.text = "Введите ПИН-код" else startScan()
        }

        private fun startScan() {
            status.text = "Распознавание…"
            iris.bitmap = irisBitmap(); iris.ringColor = accent; iris.done = 0f; iris.flash = 0f
            anim?.cancel()
            anim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1100; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
                addUpdateListener { iris.phase = it.animatedValue as Float; iris.invalidate() }
                start()
            }
            this@MainActivity.handler.postDelayed(scanDone, 2300)
        }

        private fun updateDots() {
            dots.removeAllViews()
            val len = prefs.getInt("pin_len", 4)
            for (i in 0 until len) {
                val dot = View(context)
                dot.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setStroke(dp(2), Color.WHITE)
                    setColor(if (i < entered.length) Color.WHITE else Color.TRANSPARENT)
                }
                dots.addView(dot, LinearLayout.LayoutParams(dp(14), dp(14)).apply { setMargins(dp(7), 0, dp(7), 0) })
            }
        }

        private fun press(d: String) {
            val len = prefs.getInt("pin_len", 4)
            if (entered.length >= len) return
            entered.append(d); updateDots()
            if (entered.length == len) {
                if (hash(entered.toString()) == prefs.getString("pin_hash", "")) {
                    status.text = "Здравствуйте, ${prefs.getString("user", "Пользователь")}"
                    this@MainActivity.handler.postDelayed(doUnlock, 500)
                } else {
                    status.text = "Неверный ПИН-код"
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    val s = dp(10).toFloat()
                    ObjectAnimator.ofFloat(dots, "translationX", 0f, -s, s, -s * .7f, s * .7f, 0f).setDuration(350).start()
                    this@MainActivity.handler.postDelayed({ entered.clear(); updateDots(); status.text = "Введите ПИН-код" }, 600)
                }
            }
        }

        /** Разблокировка: экран «поворачивается» как турникет, плитки въезжают. */
        fun unlock() {
            anim?.cancel()
            this@MainActivity.handler.removeCallbacks(scanDone); this@MainActivity.handler.removeCallbacks(doUnlock)
            needLock = false
            pager.visibility = View.VISIBLE
            if (animOn()) {
                cameraDistance = 12000f * resources.displayMetrics.density
                pivotX = 0f
                animate().rotationY(-75f).alpha(0f).setDuration(260).setInterpolator(AccelerateInterpolator())
                    .withEndAction { visibility = View.GONE; reset() }.start()
                playIn(tilesRv)
            } else { visibility = View.GONE; reset() }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (state != 0) return super.onTouchEvent(e)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> downY = e.rawY
                MotionEvent.ACTION_MOVE -> {
                    val dy = minOf(0f, e.rawY - downY)
                    col.translationY = dy
                    col.alpha = (1f + dy / (height * 0.7f)).coerceIn(0f, 1f)
                    hint.alpha = col.alpha
                }
                MotionEvent.ACTION_UP -> {
                    val dy = e.rawY - downY
                    val swiped = dy < -dp(110)
                    val tapped = abs(dy) < dp(8)
                    if (androidOn()) { snapBack(); if (swiped || tapped) requestBiometric() }
                    else if (lumiaOn()) { if (swiped && hello.time >= 3300f) unlock() else snapBack() }
                    else if (swiped || tapped) enter()
                    else {
                        col.animate().translationY(0f).alpha(1f).setDuration(180).start()
                        hint.animate().alpha(1f).setDuration(180).start()
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    col.animate().translationY(0f).alpha(1f).setDuration(180).start()
                    hint.alpha = 1f
                }
            }
            return true
        }

        init {
            col.addView(hello, LinearLayout.LayoutParams(dp(150), dp(150)).apply { gravity = Gravity.CENTER_HORIZONTAL })
            col.addView(helloText, LinearLayout.LayoutParams(MP, WC).apply { topMargin = -dp(14) })
            col.addView(timeTv); col.addView(dateTv)
            addView(col, FrameLayout.LayoutParams(MP, WC))
            addView(hint, FrameLayout.LayoutParams(MP, WC, Gravity.BOTTOM).apply { bottomMargin = dp(36) })
            sign.addView(nameTv); sign.addView(devTv)
            sign.addView(iris, LinearLayout.LayoutParams(dp(220), dp(220)).apply { topMargin = dp(36) })
            sign.addView(status, LinearLayout.LayoutParams(WC, WC).apply { topMargin = dp(12) })
            sign.addView(dots, LinearLayout.LayoutParams(WC, WC).apply { topMargin = dp(28) })
            sign.addView(keypad, LinearLayout.LayoutParams(WC, WC).apply { topMargin = dp(24) })
            sign.addView(backBtn, LinearLayout.LayoutParams(WC, WC).apply { topMargin = dp(8) })
            addView(sign, FrameLayout.LayoutParams(MP, MP))
            backBtn.setOnClickListener { goBack() }
            for (k in listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫")) {
                val key: View = if (k.isEmpty()) View(c) else TextView(c).apply {
                    text = k; textSize = 26f; typeface = thin; gravity = Gravity.CENTER
                    setTextColor(Color.WHITE); setBackgroundColor(Color.argb(45, 255, 255, 255))
                    setOnClickListener {
                        if (k == "⌫") { if (entered.isNotEmpty()) { entered.deleteCharAt(entered.length - 1); updateDots() } }
                        else press(k)
                    }
                }
                keypad.addView(key, GridLayout.LayoutParams().apply { width = dp(76); height = dp(60); setMargins(dp(4), dp(4), dp(4), dp(4)) })
            }
            visibility = View.GONE
            reset()
        }
    }

    class Pages(private val views: List<View>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = views.size
        override fun getItemViewType(p: Int) = p
        override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
            views[t].layoutParams = RecyclerView.LayoutParams(MP, MP)
            return object : RecyclerView.ViewHolder(views[t]) {}
        }
        override fun onBindViewHolder(h: RecyclerView.ViewHolder, p: Int) {}
    }
}
