// Плитка: версия 8.0 (строка состояния как в Windows 10 Mobile, выбор приложения для VPN)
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
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.PointF
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.media.AudioManager
import android.media.Image
import android.media.FaceDetector
import android.media.ImageReader
import android.os.HandlerThread
import android.os.SystemClock
import android.telephony.TelephonyManager
import android.util.Size
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.sqrt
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
private class QTile(val label: String, val icon: String, val state: () -> Boolean, val tap: () -> Unit, val hold: (() -> Unit)? = null)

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

private const val ANIM_END = 2850f
private const val ICON_ALARM = "M12 6v6l3 2M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16zM4 4L2 6M20 4l2 2"
private const val ICON_MUTE = "M18 16H5s2-2 2-7a5 5 0 0 1 8-4M13.7 20a2 2 0 0 1-3.4 0M3 3l18 18"

private fun parsePath(d: String): Path = try { PathParser.createPathFromPathData(d) ?: Path() } catch (e: Exception) { Path() }

/** Своя строка состояния в стиле Windows 10 Mobile: сеть, Wi-Fi и данные слева; батарея и время справа. */
class StatusBarView(c: Context) : View(c) {
    var timeText = ""
    var battery = 0
    var charging = false
    var alarm = false
    var muted = false
    var wifi = true
    var data = true
    var signal = 4
    var dual = false
    var sim2Absent = true
    var ink = Color.WHITE
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ip = Paint(Paint.ANTI_ALIAS_FLAG)
    private val m = Matrix()
    private val tmp = Path()
    private val pAlarm = parsePath(ICON_ALARM)
    private val pMute = parsePath(ICON_MUTE)

    private fun glyph(cv: Canvas, path: Path, left: Float, cy: Float, size: Float) {
        m.setScale(size / 24f, size / 24f)
        m.postTranslate(left, cy - size / 2f)
        path.transform(m, tmp)
        ip.style = Paint.Style.STROKE
        ip.strokeCap = Paint.Cap.ROUND
        ip.strokeJoin = Paint.Join.ROUND
        ip.strokeWidth = 2f * size / 24f
        ip.color = ink
        cv.drawPath(tmp, ip)
    }

    /** Маленькая цифра над значком: номер SIM-карты. */
    private fun sup(cv: Canvas, x: Float, cy: Float, d: Float, t: String) {
        tp.style = Paint.Style.FILL
        tp.color = ink
        tp.textSize = 8f * d
        tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = Paint.Align.LEFT
        cv.drawText(t, x, cy - 2f * d, tp)
    }

    private fun bars(cv: Canvas, x0: Float, cy: Float, d: Float, level: Int, num: String): Float {
        sup(cv, x0, cy, d, num)
        var x = x0 + 6f * d
        val filled = (level * 5 + 2) / 4
        for (i in 0 until 5) {
            val h = (3f + 2.2f * i) * d
            ip.style = Paint.Style.FILL
            ip.color = if (i < filled) ink else ColorUtils.setAlphaComponent(ink, 90)
            cv.drawRect(RectF(x, cy + 6f * d - h, x + 2.6f * d, cy + 6f * d), ip)
            x += 3.8f * d
        }
        return x + 7f * d
    }

    private fun noSim(cv: Canvas, x0: Float, cy: Float, d: Float, num: String): Float {
        sup(cv, x0, cy, d, num)
        val x = x0 + 6f * d
        val card = Path()
        card.moveTo(x, cy - 7f * d)
        card.lineTo(x + 7f * d, cy - 7f * d)
        card.lineTo(x + 11f * d, cy - 3f * d)
        card.lineTo(x + 11f * d, cy + 7f * d)
        card.lineTo(x, cy + 7f * d)
        card.close()
        ip.style = Paint.Style.STROKE
        ip.strokeWidth = 1.3f * d
        ip.strokeCap = Paint.Cap.ROUND
        ip.color = ink
        cv.drawPath(card, ip)
        cv.drawCircle(x + 9f * d, cy + 5f * d, 4f * d, ip)
        cv.drawLine(x + 6.2f * d, cy + 7.8f * d, x + 11.8f * d, cy + 2.2f * d, ip)
        return x + 18f * d
    }

    private fun wifiIcon(cv: Canvas, x0: Float, cy: Float, d: Float): Float {
        val cx = x0 + 14f * d
        val by = cy + 6f * d
        ip.style = Paint.Style.STROKE
        ip.strokeWidth = 1.5f * d
        ip.strokeCap = Paint.Cap.ROUND
        ip.color = ink
        for (r in floatArrayOf(5f * d, 9.5f * d, 14f * d)) cv.drawArc(RectF(cx - r, by - r, cx + r, by + r), 180f, 90f, false, ip)
        ip.style = Paint.Style.FILL
        cv.drawCircle(cx, by, 1.6f * d, ip)
        return cx + 9f * d
    }

    private fun waves(cv: Canvas, x0: Float, cy: Float, d: Float): Float {
        ip.style = Paint.Style.STROKE
        ip.strokeWidth = 1.4f * d
        ip.strokeCap = Paint.Cap.ROUND
        ip.color = ink
        for (k in 0..1) {
            val y = cy - 2.5f * d + k * 6f * d
            val w = Path()
            w.moveTo(x0, y)
            for (i in 0 until 4) w.rQuadTo(1.7f * d, if (i % 2 == 0) -3f * d else 3f * d, 3.4f * d, 0f)
            cv.drawPath(w, ip)
        }
        return x0 + 13.6f * d + 9f * d
    }

    override fun onDraw(cv: Canvas) {
        val d = resources.displayMetrics.density
        val cy = height / 2f
        // справа: время (тонкий шрифт) и батарея-прямоугольник
        tp.style = Paint.Style.FILL
        tp.color = ink
        tp.textSize = 19f * d
        tp.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        tp.textAlign = Paint.Align.RIGHT
        val tx = width - 14f * d
        cv.drawText(timeText, tx, cy - (tp.descent() + tp.ascent()) / 2f, tp)
        val br = tx - tp.measureText(timeText) - 14f * d
        val bw = 22f * d
        val bh = 11f * d
        val body = RectF(br - bw, cy - bh / 2f, br, cy + bh / 2f)
        ip.style = Paint.Style.STROKE
        ip.strokeWidth = 1.4f * d
        ip.color = ink
        cv.drawRect(body, ip)
        ip.style = Paint.Style.FILL
        cv.drawRect(RectF(br + 0.5f * d, cy - 2.5f * d, br + 2.5f * d, cy + 2.5f * d), ip)
        val level = battery.coerceIn(0, 100) / 100f
        ip.color = if (battery <= 15 && !charging) Color.rgb(230, 70, 60) else ink
        val iw = bw - 5f * d
        cv.drawRect(RectF(body.left + 2.5f * d, body.top + 2.5f * d, body.left + 2.5f * d + iw * level, body.bottom - 2.5f * d), ip)
        // слева: SIM 1, SIM 2, Wi-Fi, данные, звук, будильник
        var x = 14f * d
        x = bars(cv, x, cy, d, signal, "1")
        if (dual) x = if (sim2Absent) noSim(cv, x, cy, d, "2") else bars(cv, x, cy, d, signal, "2")
        if (wifi) x = wifiIcon(cv, x, cy, d)
        if (data) x = waves(cv, x, cy, d)
        if (muted) { glyph(cv, pMute, x, cy, 14f * d); x += 20f * d }
        if (alarm) glyph(cv, pAlarm, x, cy, 14f * d)
    }
}

/** Простое сравнение лиц: поиск лица, вырезка 48×48, сравнение яркости и границ. Это не настоящая биометрия. */
object FaceMatch {
    const val N = 48

    fun rotate(src: ByteArray, w: Int, h: Int, deg: Int): Triple<ByteArray, Int, Int> {
        if (deg == 0) return Triple(src, w, h)
        val dst = ByteArray(w * h)
        return when (deg) {
            90 -> { for (y in 0 until h) for (x in 0 until w) dst[x * h + (h - 1 - y)] = src[y * w + x]; Triple(dst, h, w) }
            180 -> { for (y in 0 until h) for (x in 0 until w) dst[(h - 1 - y) * w + (w - 1 - x)] = src[y * w + x]; Triple(dst, w, h) }
            270 -> { for (y in 0 until h) for (x in 0 until w) dst[(w - 1 - x) * h + y] = src[y * w + x]; Triple(dst, h, w) }
            else -> Triple(src, w, h)
        }
    }

    private fun norm(v: FloatArray): FloatArray {
        var m = 0f
        for (x in v) m += x
        m /= v.size
        var s = 0f
        for (x in v) s += (x - m) * (x - m)
        val sd = maxOf(sqrt(s / v.size), 1e-3f)
        return FloatArray(v.size) { (v[it] - m) / sd }
    }

    private fun edges(v: FloatArray): FloatArray {
        val o = FloatArray(v.size)
        for (y in 0 until N) for (x in 0 until N) {
            val l = v[y * N + maxOf(x - 1, 0)]
            val r = v[y * N + minOf(x + 1, N - 1)]
            val u = v[maxOf(y - 1, 0) * N + x]
            val d = v[minOf(y + 1, N - 1) * N + x]
            o[y * N + x] = abs(r - l) + abs(d - u)
        }
        return o
    }

    private fun mirror(v: FloatArray) = FloatArray(v.size) { v[(it / N) * N + (N - 1 - it % N)] }
    private fun ncc(a: FloatArray, b: FloatArray): Float { var s = 0f; for (i in a.indices) s += a[i] * b[i]; return s / a.size }

    /** Возвращает пару векторов (яркость, границы) для лица на серой картинке или null, если лица нет. */
    fun vector(gray: ByteArray, w: Int, h: Int): Pair<FloatArray, FloatArray>? {
        val ew = w - (w % 2)
        if (ew < 32 || h < 32) return null
        val bmp = Bitmap.createBitmap(ew, h, Bitmap.Config.RGB_565)
        val px = IntArray(ew * h)
        for (y in 0 until h) for (x in 0 until ew) {
            val g = gray[y * w + x].toInt() and 0xFF
            px[y * ew + x] = (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
        bmp.setPixels(px, 0, ew, 0, 0, ew, h)
        val faces = arrayOfNulls<FaceDetector.Face>(1)
        val n = FaceDetector(ew, h, 1).findFaces(bmp, faces)
        bmp.recycle()
        val f = faces[0]
        if (n < 1 || f == null || f.confidence() < 0.4f) return null
        val mid = PointF()
        f.getMidPoint(mid)
        val ed = f.eyesDistance()
        if (ed < 8f) return null
        val side = ed * 3.0f
        val cx = mid.x
        val cy = mid.y + ed * 0.55f
        val crop = FloatArray(N * N)
        for (j in 0 until N) for (i in 0 until N) {
            var acc = 0f
            for (sj in 0..2) for (si in 0..2) {
                val sx = (cx - side / 2f + (i + (si + 0.5f) / 3f) * side / N).toInt().coerceIn(0, w - 1)
                val sy = (cy - side / 2f + (j + (sj + 0.5f) / 3f) * side / N).toInt().coerceIn(0, h - 1)
                acc += (gray[sy * w + sx].toInt() and 0xFF)
            }
            crop[j * N + i] = acc / 9f
        }
        return Pair(norm(crop), norm(edges(crop)))
    }

    /** Похожесть 0..1: сравнение с эталоном и с его зеркальной копией (берём лучшее). */
    fun score(p: Pair<FloatArray, FloatArray>, r: Pair<FloatArray, FloatArray>): Float {
        val s1 = 0.5f * ncc(p.first, r.first) + 0.5f * ncc(p.second, r.second)
        val s2 = 0.5f * ncc(p.first, mirror(r.first)) + 0.5f * ncc(p.second, mirror(r.second))
        return maxOf(s1, s2)
    }
}

/** Фронтальная камера (Camera2): отдаёт серые кадры раз в ~350 мс. Работает только пока идёт сканирование. */
class FaceCam(
    private val ctx: Context,
    private val onPreview: ((Bitmap) -> Unit)?,
    private val onFrame: (ByteArray, Int, Int, Int) -> Unit
) {
    private var thread: HandlerThread? = null
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var reader: ImageReader? = null
    @Volatile private var closed = false

    @SuppressLint("MissingPermission")
    fun start(fail: (String) -> Unit) {
        try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
            }
            if (id == null) { fail("Нет фронтальной камеры"); return }
            val ch = cm.getCameraCharacteristics(id)
            val rot = ch.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 270
            val sizes = ch.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)?.getOutputSizes(ImageFormat.YUV_420_888)
            val size = sizes?.filter { it.width <= 800 }?.maxByOrNull { it.width * it.height } ?: Size(640, 480)
            val t = HandlerThread("face-cam")
            t.start()
            thread = t
            val h = Handler(t.looper)
            val r = ImageReader.newInstance(size.width, size.height, ImageFormat.YUV_420_888, 2)
            reader = r
            var last = 0L
            var lastPrev = 0L
            r.setOnImageAvailableListener({ rd ->
                val img = try { rd.acquireLatestImage() } catch (e: Exception) { null }
                if (img != null) {
                    try {
                        val now = SystemClock.uptimeMillis()
                        if (!closed && onPreview != null && now - lastPrev >= 66L) {
                            lastPrev = now
                            onPreview.invoke(previewOf(img, rot))
                        }
                        if (!closed && now - last >= 350L) {
                            last = now
                            val plane = img.planes[0]
                            val buf = plane.buffer
                            val w = img.width
                            val hh = img.height
                            val out = ByteArray(w * hh)
                            for (y in 0 until hh) { buf.position(y * plane.rowStride); buf.get(out, y * w, w) }
                            onFrame(out, w, hh, rot)
                        }
                    } catch (e: Exception) {
                    } finally {
                        img.close()
                    }
                }
            }, h)
            cm.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(cam: CameraDevice) {
                    if (closed) { cam.close(); return }
                    device = cam
                    try {
                        cam.createCaptureSession(listOf(r.surface), object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(s: CameraCaptureSession) {
                                if (closed) { s.close(); return }
                                session = s
                                try {
                                    val req = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                                    req.addTarget(r.surface)
                                    s.setRepeatingRequest(req.build(), null, h)
                                } catch (e: Exception) { fail("Ошибка камеры") }
                            }
                            override fun onConfigureFailed(s: CameraCaptureSession) { fail("Камера не запустилась") }
                        }, h)
                    } catch (e: Exception) { fail("Ошибка камеры") }
                }
                override fun onDisconnected(cam: CameraDevice) { cam.close() }
                override fun onError(cam: CameraDevice, error: Int) { cam.close(); fail("Камера недоступна") }
            }, h)
        } catch (e: SecurityException) {
            fail("Нет доступа к камере")
        } catch (e: Exception) {
            fail("Камера недоступна")
        }
    }

    /** Маленький цветной кадр для кружка: повернут «вверх головой» и отзеркален, как в селфи. */
    private fun previewOf(img: Image, rot: Int): Bitmap {
        val w = img.width
        val h = img.height
        val upW = if (rot == 90 || rot == 270) h else w
        val upH = if (rot == 90 || rot == 270) w else h
        val pw = 144
        val ph = maxOf(1, pw * upH / upW)
        val yp = img.planes[0]
        val up = img.planes[1]
        val vp = img.planes[2]
        val yb = yp.buffer
        val ub = up.buffer
        val vb = vp.buffer
        val px = IntArray(pw * ph)
        for (py in 0 until ph) {
            val uy = py * upH / ph
            for (pxi in 0 until pw) {
                val ux = upW - 1 - pxi * upW / pw
                val sx: Int
                val sy: Int
                when (rot) {
                    90 -> { sx = uy; sy = h - 1 - ux }
                    180 -> { sx = w - 1 - ux; sy = h - 1 - uy }
                    270 -> { sx = w - 1 - uy; sy = ux }
                    else -> { sx = ux; sy = uy }
                }
                val yv = yb.get(sy * yp.rowStride + sx).toInt() and 0xFF
                val ui = (sy shr 1) * up.rowStride + (sx shr 1) * up.pixelStride
                val vi = (sy shr 1) * vp.rowStride + (sx shr 1) * vp.pixelStride
                val u = (ub.get(ui).toInt() and 0xFF) - 128
                val v = (vb.get(vi).toInt() and 0xFF) - 128
                val r = (yv + ((1436 * v) shr 10)).coerceIn(0, 255)
                val g = (yv - ((352 * u + 731 * v) shr 10)).coerceIn(0, 255)
                val b = (yv + ((1815 * u) shr 10)).coerceIn(0, 255)
                px[py * pw + pxi] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(px, pw, ph, Bitmap.Config.ARGB_8888)
    }

    fun stop() {
        closed = true
        try { session?.close() } catch (e: Exception) {}
        try { device?.close() } catch (e: Exception) {}
        try { reader?.close() } catch (e: Exception) {}
        thread?.quitSafely()
        session = null; device = null; reader = null; thread = null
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
    var waitMs = -1f      // >= 0: значок «смотрит» и ждёт проверку камерой
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    override fun onDraw(cv: Canvas) {
        val t = time
        val appear = smooth(seg(t, 0f, 300f))
        val breath = if (waitMs >= 0f) 1f + 0.05f * sin(waitMs / 700f * 2f * PI.toFloat())
            else if (t < 1400f) 1f + 0.05f * sin(t / 1400f * 2f * PI.toFloat() * 1.5f) else 1f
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
    private lateinit var statusBar: StatusBarView
    private val statusH by lazy {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) resources.getDimensionPixelSize(id) else dp(28)
    }
    @Volatile private var faceRefCache: Pair<FloatArray, FloatArray>? = null
    private var faceCam: FaceCam? = null
    private val awm by lazy { AppWidgetManager.getInstance(this) }
    private val widgetHost by lazy { AppWidgetHost(this, 1024) }
    private val widgetViews = HashMap<Int, AppWidgetHostView>()
    private var pendingWidgetId = -1
    private var pendingProvider: AppWidgetProviderInfo? = null
    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> onWidgetBound(r.resultCode == RESULT_OK) }
    private val configLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> onWidgetConfigured(r.resultCode == RESULT_OK) }
    private val pickFace = registerForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) saveFace(uri) }
    private val camPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        Toast.makeText(this, if (ok) "Доступ к камере разрешён" else "Без доступа к камере проверка лица работает как имитация", Toast.LENGTH_LONG).show()
        buildSettings()
    }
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
        loadPrefs(); loadApps(); loadTiles(); restoreWidgets()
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
        statusBar = StatusBarView(this)
        root.addView(statusBar, FrameLayout.LayoutParams(MP, statusH, Gravity.TOP))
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
        if (ready && hasFocus) hideSystemBarIfOwn()
        if (ready && hasFocus && lock.visibility == View.VISIBLE) lock.playIfNeeded()
    }

    override fun onStart() {
        super.onStart()
        if (ready) try { widgetHost.startListening() } catch (e: Exception) {}
    }

    override fun onStop() {
        super.onStop()
        if (ready) try { widgetHost.stopListening() } catch (e: Exception) {}
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
        if (ready) lock.pauseScan()
    }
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
        applyStatusBar()
    }

    private fun hideSystemBarIfOwn() {
        if (!prefs.getBoolean("own_sb", true)) return
        val ctl = WindowCompat.getInsetsController(window, window.decorView)
        ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctl.hide(WindowInsetsCompat.Type.statusBars())
    }

    /** Своя строка состояния: системная скрывается, содержимое сдвигается вниз на её высоту. */
    private fun applyStatusBar() {
        val own = prefs.getBoolean("own_sb", true)
        val top = if (own) statusH else 0
        statusBar.visibility = if (own) View.VISIBLE else View.GONE
        for (v in listOf<View>(pager, settingsView, panel, lock)) {
            val lp = v.layoutParams as FrameLayout.LayoutParams
            if (lp.topMargin != top) { lp.topMargin = top; v.layoutParams = lp }
        }
        if (own) {
            hideSystemBarIfOwn()
            if (Build.VERSION.SDK_INT >= 28) {
                val a = window.attributes
                a.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                window.attributes = a
            }
        } else {
            WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.statusBars())
        }
        updateStatusBar()
    }

    private fun updateStatusBar() {
        val sb = statusBar
        sb.timeText = fmt("HH:mm")
        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (bi != null) sb.battery = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / maxOf(1, bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100))
        sb.alarm = try { (getSystemService(ALARM_SERVICE) as AlarmManager).nextAlarmClock != null } catch (e: Exception) { false }
        sb.muted = try { (getSystemService(AUDIO_SERVICE) as AudioManager).ringerMode != AudioManager.RINGER_MODE_NORMAL } catch (e: Exception) { false }
        sb.wifi = try { Settings.Global.getInt(contentResolver, "wifi_on", 0) != 0 } catch (e: Exception) { false }
        val air = try { Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1 } catch (e: Exception) { false }
        sb.signal = if (air) 0 else try { (getSystemService(TELEPHONY_SERVICE) as TelephonyManager).signalStrength?.level ?: 4 } catch (e: Exception) { 4 }
        sb.ink = if (wall || dark) Color.WHITE else Color.BLACK
        sb.data = !air && (try { Settings.Global.getInt(contentResolver, "mobile_data", 1) != 0 } catch (e: Exception) { true })
        val tm = try { getSystemService(TELEPHONY_SERVICE) as TelephonyManager } catch (e: Exception) { null }
        sb.dual = try { tm != null && tm.phoneCount >= 2 } catch (e: Exception) { false }
        sb.sim2Absent = try { tm != null && tm.getSimState(1) == TelephonyManager.SIM_STATE_ABSENT } catch (e: Exception) { true }
        sb.charging = bi != null && bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1).let { it == BatteryManager.BATTERY_STATUS_CHARGING || it == BatteryManager.BATTERY_STATUS_FULL }
        sb.invalidate()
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
            chip("С фото радужки", style == "photo") {
                prefs.edit().putString("iris_style", "photo").apply()
                if (!canUseCamera()) camPerm.launch(Manifest.permission.CAMERA)
                buildSettings()
            }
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
        col.addView(text("Фото лица для проверки камерой (режим «Радужка»)", 14f).apply { setPadding(0, dp(16), 0, dp(8)) })
        val faceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val faceBox = FrameLayout(this).apply { setBackgroundColor(ColorUtils.setAlphaComponent(fg, 0x22)) }
        if (hasFace()) faceBox.addView(ImageView(this).apply {
            setImageBitmap(BitmapFactory.decodeFile(faceFile().path)); scaleType = ImageView.ScaleType.CENTER_CROP
        }, FrameLayout.LayoutParams(MP, MP))
        else faceBox.addView(TextView(this).apply { text = "нет фото"; textSize = 12f; setTextColor(fg); gravity = Gravity.CENTER }, FrameLayout.LayoutParams(MP, MP))
        faceRow.addView(faceBox, LinearLayout.LayoutParams(dp(96), dp(96)))
        faceRow.addView(chips(
            chip("Выбрать фото лица", false) { pickFace.launch("image/*") },
            chip("Убрать", false) { faceFile().delete(); faceRefCache = null; buildSettings() },
            chip(if (canUseCamera()) "Камера: разрешена" else "Разрешить камеру", false) {
                if (!canUseCamera()) camPerm.launch(Manifest.permission.CAMERA)
                else Toast.makeText(this, "Доступ к камере уже есть", Toast.LENGTH_SHORT).show()
            }
        ).apply { orientation = LinearLayout.VERTICAL }, LinearLayout.LayoutParams(WC, WC).apply { leftMargin = dp(12) })
        col.addView(faceRow)
        val thr = prefs.getString("face_thr", "mid")
        col.addView(text("Строгость совпадения", 14f).apply { setPadding(0, dp(12), 0, dp(8)) })
        col.addView(chips(
            chip("Мягко", thr == "soft") { prefs.edit().putString("face_thr", "soft").apply(); buildSettings() },
            chip("Обычно", thr == "mid") { prefs.edit().putString("face_thr", "mid").apply(); buildSettings() },
            chip("Строго", thr == "hard") { prefs.edit().putString("face_thr", "hard").apply(); buildSettings() }
        ))
        col.addView(text("Камера включается только на экране блокировки в режиме «Радужка» и выключается сразу после совпадения или разблокировки. Сравнение простое и не заменяет настоящую защиту. Без фото лица работает имитация.", 12f, Color.parseColor("#8D8D8D")).apply { setPadding(0, dp(6), 0, 0) })
        col.addView(inputRow("Имя пользователя", "user", "Пользователь"))
        col.addView(inputRow("Название устройства", "device", Build.MODEL))
        col.addView(chips(
            chip(if (prefs.contains("pin_hash")) "Сменить ПИН-код" else "Задать ПИН-код", false) { askPin { buildSettings() } },
            chip("Удалить ПИН", false) { prefs.edit().remove("pin_hash").apply(); buildSettings() }
        ).apply { setPadding(0, dp(16), 0, 0) })
        col.addView(chips(chip("Показать экран блокировки", false) { showLock() }).apply { setPadding(0, dp(16), 0, 0) })

        col.addView(head("Строка состояния"))
        col.addView(sw("Своя строка состояния (системная скрывается)", prefs.getBoolean("own_sb", true)) { prefs.edit().putBoolean("own_sb", it).apply(); applyStatusBar() })
        col.addView(head("Виджеты"))
        col.addView(chips(chip("Добавить виджет Android", false) { hideSettings(); showWidgetPicker() }))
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

    /** Пробует открыть по очереди несколько страниц настроек (первая, что сработает). */
    private fun startAny(vararg intents: Intent) {
        for (i in intents) {
            try { closePanel(); startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (e: Exception) {}
        }
        Toast.makeText(this, "Не удалось открыть", Toast.LENGTH_SHORT).show()
    }

    private fun vpnActive(): Boolean = try {
        java.util.Collections.list(java.net.NetworkInterface.getNetworkInterfaces()).any {
            it.isUp && (it.name.startsWith("tun") || it.name.startsWith("ppp") || it.name.startsWith("wg") || it.name.startsWith("tap"))
        }
    } catch (e: Exception) { false }

    /** Нажатие на VPN: открывает выбранное приложение, а если оно не выбрано, то настройки VPN. */
    private fun openVpn() {
        val pkg = prefs.getString("vpn_pkg", null)
        val i = if (pkg != null) packageManager.getLaunchIntentForPackage(pkg) else null
        if (i != null) startAny(i) else startAny(Intent(Settings.ACTION_VPN_SETTINGS))
    }

    /** Удержание VPN: список VPN-приложений, выбор запоминается. */
    private fun chooseVpnApp() {
        val vpn = try { packageManager.queryIntentServices(Intent("android.net.VpnService"), 0).map { it.serviceInfo.packageName }.distinct() } catch (e: Exception) { emptyList() }
        val vpnApps = apps.filter { it.pkg in vpn }
        val names = ArrayList<CharSequence>()
        names.add("Настройки VPN в Android")
        vpnApps.forEach { names.add(it.label) }
        names.add("Другое приложение…")
        androidx.appcompat.app.AlertDialog.Builder(this).setTitle("VPN: что открывать по нажатию")
            .setItems(names.toTypedArray()) { _, i ->
                when {
                    i == 0 -> {
                        prefs.edit().remove("vpn_pkg").apply()
                        Toast.makeText(this, "Будут открываться настройки VPN", Toast.LENGTH_SHORT).show()
                    }
                    i <= vpnApps.size -> {
                        val a = vpnApps[i - 1]
                        prefs.edit().putString("vpn_pkg", a.pkg).apply()
                        Toast.makeText(this, "VPN: ${a.label}", Toast.LENGTH_SHORT).show()
                    }
                    else -> chooseAnyApp()
                }
            }.show()
    }

    private fun chooseAnyApp() {
        val names = Array<CharSequence>(apps.size) { apps[it].label }
        androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Выберите приложение")
            .setItems(names) { _, i ->
                prefs.edit().putString("vpn_pkg", apps[i].pkg).apply()
                Toast.makeText(this, "VPN: ${apps[i].label}", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun quickTiles(): List<QTile> {
        fun gs(k: String, d: Int = 0) = try { Settings.Global.getInt(contentResolver, k, d) } catch (e: Exception) { d }
        fun ss(k: String, d: Int = 0) = try { Settings.System.getInt(contentResolver, k, d) } catch (e: Exception) { d }
        return listOf(
            QTile("Трансляция", ICON_CAST, { false }, sysIntent(Settings.ACTION_CAST_SETTINGS)),
            QTile("Экономия заряда", ICON_BATT, { (getSystemService(POWER_SERVICE) as PowerManager).isPowerSaveMode }, sysIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS)),
            QTile("Фонарик", ICON_TORCH, { torchOn }, { toggleTorch() }),
            QTile("Заметка", ICON_NOTE, { false }, { startSafe(Intent("android.intent.action.CREATE_NOTE")) }),
            QTile("VPN", ICON_VPN, { vpnActive() }, { openVpn() }, { chooseVpnApp() }),
            QTile("Геолокация", ICON_PIN, { (getSystemService(LOCATION_SERVICE) as LocationManager).isLocationEnabled }, sysIntent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)),
            QTile("Авиарежим", ICON_PLANE, { gs(Settings.Global.AIRPLANE_MODE_ON) == 1 }, sysIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)),
            QTile("Камера", ICON_CAM, { false }, { startSafe(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) }),
            QTile("Передача данных", ICON_DATA, { gs("mobile_data", 1) != 0 && gs(Settings.Global.AIRPLANE_MODE_ON) != 1 },
                { startAny(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS)) }),
            QTile("Хот-спот", ICON_HOT, { false }, sysIntent(Settings.ACTION_WIRELESS_SETTINGS)),
            QTile("Не беспокоить", ICON_MOON, { (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL }, sysIntent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)),
            QTile("Автояркость", ICON_SUN, { ss(Settings.System.SCREEN_BRIGHTNESS_MODE) == 1 }, sysIntent(Settings.ACTION_DISPLAY_SETTINGS)),
            QTile("Wi-Fi", ICON_WIFI, { gs("wifi_on") != 0 }, sysIntent(Settings.ACTION_WIFI_SETTINGS)),
            QTile("Bluetooth", ICON_BT, { gs("bluetooth_on") != 0 }, sysIntent(Settings.ACTION_BLUETOOTH_SETTINGS)),
            QTile("Поворот", ICON_ROT, { ss(Settings.System.ACCELEROMETER_ROTATION, 1) == 0 }, sysIntent(Settings.ACTION_DISPLAY_SETTINGS)),
            QTile("Параметры", ICON_SET, { false }, sysIntent(Settings.ACTION_SETTINGS))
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
                text = q.label; textSize = 12f; setTextColor(Color.WHITE); maxLines = 2
                setPadding(dp(10), 0, dp(6), dp(8))
            }, FrameLayout.LayoutParams(MP, WC, Gravity.BOTTOM))
            t.setOnClickListener { q.tap(); refreshPanel() }
            t.setOnLongClickListener { val hd = q.hold; if (hd != null) { hd(); true } else false }
            grid.addView(t, GridLayout.LayoutParams().apply { width = w; height = (w * 0.92f).toInt(); setMargins(dp(2), dp(2), dp(2), dp(2)) })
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

    // ---------- виджеты Android ----------
    private fun isWidget(t: Tile) = t.id.startsWith("@widget:")
    private fun widgetId(t: Tile) = t.id.removePrefix("@widget:").toIntOrNull() ?: -1

    private fun restoreWidgets() {
        val iter = tiles.iterator()
        while (iter.hasNext()) {
            val t = iter.next()
            if (!isWidget(t)) continue
            val id = widgetId(t)
            val info = try { awm.getAppWidgetInfo(id) } catch (e: Exception) { null }
            if (info == null) { iter.remove(); continue }
            try { widgetViews[id] = widgetHost.createView(this, id, info) } catch (e: Exception) { iter.remove() }
        }
    }

    private fun showWidgetPicker() {
        val pm = packageManager
        val list = try { awm.installedProviders.sortedBy { it.loadLabel(pm).lowercase() } } catch (e: Exception) { emptyList() }
        if (list.isEmpty()) { Toast.makeText(this, "Виджеты не найдены", Toast.LENGTH_SHORT).show(); return }
        val names = list.map { p ->
            val app = try { pm.getApplicationLabel(pm.getApplicationInfo(p.provider.packageName, 0)).toString() } catch (e: Exception) { p.provider.packageName }
            "${p.loadLabel(pm)} · $app"
        }
        val items = Array<CharSequence>(names.size) { names[it] }
        androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Выберите виджет")
            .setItems(items) { _, i -> beginWidget(list[i]) }.show()
    }

    private fun beginWidget(info: AppWidgetProviderInfo) {
        val id = widgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        pendingProvider = info
        if (awm.bindAppWidgetIdIfAllowed(id, info.provider)) onWidgetBound(true)
        else bindLauncher.launch(
            Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
        )
    }

    private fun onWidgetBound(ok: Boolean) {
        val id = pendingWidgetId
        val info = pendingProvider
        if (!ok || info == null || id < 0) {
            if (id >= 0) widgetHost.deleteAppWidgetId(id)
            pendingWidgetId = -1
            return
        }
        if (info.configure != null) {
            try {
                configLauncher.launch(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setComponent(info.configure)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                )
                return
            } catch (e: Exception) {}
        }
        addWidgetTile(id, info)
    }

    private fun onWidgetConfigured(ok: Boolean) {
        val id = pendingWidgetId
        val info = pendingProvider
        if (id < 0 || info == null) return
        if (ok) addWidgetTile(id, info) else { widgetHost.deleteAppWidgetId(id); pendingWidgetId = -1 }
    }

    private fun addWidgetTile(id: Int, info: AppWidgetProviderInfo) {
        try {
            widgetViews[id] = widgetHost.createView(this, id, info)
            tiles += Tile("@widget:$id", if (info.minWidth >= 250) 4 else 2)
            tilesRv.adapter!!.notifyItemInserted(tiles.size - 1)
            saveTiles()
            pager.currentItem = 0
            tilesRv.scrollToPosition(tiles.size - 1)
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось добавить виджет", Toast.LENGTH_SHORT).show()
        }
        pendingWidgetId = -1
    }

    // ---------- проверка лица камерой ----------
    private fun faceFile() = File(filesDir, "face.jpg")
    private fun hasFace() = faceFile().exists()
    private fun canUseCamera() = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    /** Проверка камерой включается только в режиме «Радужка», если выбрано фото лица и есть доступ к камере. */
    private fun faceVerify(): Boolean {
        if (prefs.getString("lock_mode", "iris") != "iris" || !hasFace()) return false
        if (!canUseCamera()) {
            Toast.makeText(this, "Нет доступа к камере: проверка лица работает как имитация", Toast.LENGTH_LONG).show()
            return false
        }
        return true
    }

    private fun faceRef(): Pair<FloatArray, FloatArray>? {
        faceRefCache?.let { return it }
        val f = faceFile()
        if (!f.exists()) return null
        val bmp = BitmapFactory.decodeFile(f.path) ?: return null
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val gray = ByteArray(px.size) {
            val c = px[it]
            ((((c shr 16) and 255) * 3 + ((c shr 8) and 255) * 6 + (c and 255)) / 10).toByte()
        }
        for (deg in intArrayOf(0, 90, 270, 180)) {
            val (g, rw, rh) = FaceMatch.rotate(gray, w, h, deg)
            val v = FaceMatch.vector(g, rw, rh)
            if (v != null) { faceRefCache = v; return v }
        }
        return null
    }

    private fun saveFace(uri: Uri) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 900) sample *= 2
            val bmp = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return
            faceFile().outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            faceRefCache = null
            Thread {
                val ok = faceRef() != null
                runOnUiThread {
                    if (!ok) {
                        faceFile().delete()
                        Toast.makeText(this, "Лицо на фото не найдено, выберите другое фото", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Фото лица сохранено", Toast.LENGTH_SHORT).show()
                        if (!canUseCamera()) camPerm.launch(Manifest.permission.CAMERA)
                    }
                    buildSettings()
                }
            }.start()
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startFaceCam(compare: Boolean, onScore: (Float, Boolean) -> Unit, fail: (String) -> Unit, onPreview: ((Bitmap) -> Unit)?) {
        stopFaceCam()
        val prev: ((Bitmap) -> Unit)? = if (onPreview == null) null else { b: Bitmap -> runOnUiThread { onPreview(b) } }
        val cam = FaceCam(this, prev) frame@{ gray, w, h, rot ->
            if (!compare) return@frame
            val ref = faceRef()
            if (ref == null) { runOnUiThread { fail("Лицо на фото не найдено") }; return@frame }
            val (g, rw, rh) = FaceMatch.rotate(gray, w, h, rot)
            val v = FaceMatch.vector(g, rw, rh)
            if (v == null) runOnUiThread { onScore(0f, false) }
            else { val sc = FaceMatch.score(v, ref); runOnUiThread { onScore(sc, true) } }
        }
        faceCam = cam
        cam.start { msg -> runOnUiThread { fail(msg) } }
    }

    private fun stopFaceCam() {
        faceCam?.stop()
        faceCam = null
    }

    // ---------- экран блокировки ----------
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
            updateStatusBar()
            holders().forEach { vh ->
                val p = vh.bindingAdapterPosition
                if (p >= 0) setTexts(vh, tiles[p])
            }
            if (n % 4 == 0 && !editing) {
                holders().filter { val p = it.bindingAdapterPosition; p >= 0 && tiles[p].size > 1 && !isWidget(tiles[p]) }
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
                        11 -> {
                            val rm = tiles.removeAt(p)
                            if (isWidget(rm)) { widgetHost.deleteAppWidgetId(widgetId(rm)); widgetViews.remove(widgetId(rm)) }
                            tilesRv.adapter!!.notifyItemRemoved(p)
                        }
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
            for (i in vh.root.childCount - 1 downTo 0) {
                val ch = vh.root.getChildAt(i)
                if (ch is AppWidgetHostView || ch.tag == "shield") vh.root.removeViewAt(i)
            }
            vh.root.setBackgroundColor(if (t.bare || isWidget(t)) Color.TRANSPARENT else tileColor)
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
            if (isWidget(t)) {
                vh.icon.visibility = View.GONE; vh.label.visibility = View.GONE; vh.big.visibility = View.GONE; vh.back.visibility = View.GONE
                val hv = widgetViews[widgetId(t)]
                if (hv != null) {
                    (hv.parent as? ViewGroup)?.removeView(hv)
                    vh.root.addView(hv, 0, FrameLayout.LayoutParams(MP, MP))
                    val ws = when (t.size) { 1 -> 1; 2 -> 2; else -> 4 }
                    val hs = when (t.size) { 1 -> 1; 5 -> 4; else -> 2 }
                    val dn = resources.displayMetrics.density
                    val wd = ((ws * unit + (ws - 1) * gap) / dn).toInt()
                    val hd = ((hs * unit + (hs - 1) * gap) / dn).toInt()
                    hv.updateAppWidgetSize(null, wd, hd, wd, hd)
                }
                if (editing) {
                    val shield = View(this@MainActivity)
                    shield.tag = "shield"
                    shield.setOnClickListener { tileMenu(it, vh) }
                    vh.root.addView(shield, FrameLayout.LayoutParams(MP, MP))
                }
            }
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
            vh.root.setOnClickListener { if (editing) tileMenu(it, vh) else if (!isWidget(t)) launch(t.id, it, tilesRv) }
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
        private var verifying = false
        private var matched = false
        private var finished = false
        private var failed = false
        private var streak = 0
        private var logical = 0f
        private var waitedMs = 0f
        private var lastNs = 0L
        private var scanStart = 0L
        private val scoreLabel = TextView(c).apply { textSize = 12f; setTextColor(Color.argb(190, 255, 255, 255)); gravity = Gravity.CENTER }
        private val status = TextView(c).apply { textSize = 18f; typeface = thin; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        private val dots = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        private val keypad = GridLayout(c).apply { columnCount = 3 }
        private val backBtn = TextView(c).apply { text = "Назад"; textSize = 16f; setTextColor(Color.WHITE); setPadding(dp(16), dp(12), dp(16), dp(12)) }

        private val scanDone = Runnable {
            stopFaceCam()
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
            this@MainActivity.handler.postDelayed(doUnlock, 450)
        }
        private val doUnlock = Runnable { unlock() }

        private fun threshold() = when (prefs.getString("face_thr", "mid")) { "soft" -> 0.35f; "hard" -> 0.55f; else -> 0.45f }

        /** live = true: кадры камеры показываются в кружке распознавания (стиль «С фото»). */
        private fun startCamera(live: Boolean = false) {
            val show: (Bitmap) -> Unit = { b -> if (state == 1) { iris.bitmap = b; iris.invalidate() } }
            startFaceCam(verifying, { sc, ok -> onFaceScore(sc, ok) }, { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                verifying = false          // камера недоступна: проверка превращается в имитацию
            }, if (live) show else null)
        }

        fun onFaceScore(score: Float, found: Boolean) {
            if (!verifying || matched || failed) return
            val txt = if (found) "Совпадение ${(score * 100).toInt().coerceIn(0, 99)}%" else "Лицо не найдено"
            if (state == 0) scoreLabel.text = txt else status.text = txt
            if (found && score >= threshold()) streak++ else if (found) streak = 0
            if (streak >= 2) { matched = true; scoreLabel.text = ""; stopFaceCam() }
        }

        private fun failScan() {
            failed = true
            stopFaceCam()
            hello.waitMs = -1f
            scoreLabel.text = ""
            helloText.text = "Не удалось распознать. Проведите вверх, чтобы повторить"
            helloText.alpha = 1f
            hello.invalidate()
        }

        private fun onScanFinished() {
            if (prefs.getString("lock_after", "swipe") == "auto") unlock()
        }

        /** Часы анимации: ждёт совпадения лица на «смотрящем» кадре, затем доигрывает до конца без пауз. */
        private val frame = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (visibility != View.VISIBLE || state != 0) return
                val dt = if (lastNs == 0L) 16f else ((frameTimeNanos - lastNs) / 1_000_000f).coerceIn(0f, 80f)
                lastNs = frameTimeNanos
                if (verifying && !matched && logical >= 1400f) {
                    waitedMs += dt
                    hello.waitMs = waitedMs
                    if (waitedMs > 15000f) { failScan(); return }
                } else {
                    hello.waitMs = -1f
                    logical = minOf(logical + dt, if (verifying && !matched) 1400f else ANIM_END)
                }
                hello.time = logical
                hello.invalidate()
                helloText.alpha = smooth(seg(logical, 1500f, 1900f))
                if (logical >= ANIM_END && !finished) { finished = true; onScanFinished(); return }
                Choreographer.getInstance().postFrameCallback(this)
            }
        }

        /** Сканирование в стиле «С фото»: ждём совпадения лица (или имитация), затем сразу открываем. */
        private val poll = object : Runnable {
            override fun run() {
                if (state != 1) return
                if (!verifying || matched) { scanDone.run(); return }
                if (SystemClock.uptimeMillis() - scanStart > 15000L) {
                    stopFaceCam()
                    status.text = "Не удалось распознать"
                    this@MainActivity.handler.postDelayed({ goBack() }, 1200)
                    return
                }
                this@MainActivity.handler.postDelayed(this, 120)
            }
        }

        fun pauseScan() {
            if (visibility != View.VISIBLE) return
            Choreographer.getInstance().removeFrameCallback(frame)
            this@MainActivity.handler.removeCallbacks(poll)
            stopFaceCam()
            if (state == 1) reset()
            played = false
        }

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
            scoreLabel.visibility = if (l) View.VISIBLE else View.GONE
            helloText.alpha = 0f; hello.time = 0f; hello.invalidate()
            timeTv.setPadding(0, if (l) dp(8) else dp(40), 0, 0)
            played = false
            prompting = false
            Choreographer.getInstance().removeFrameCallback(frame)
            this@MainActivity.handler.removeCallbacks(poll)
            stopFaceCam()
            verifying = false; matched = false; finished = false; failed = false; streak = 0
            hello.waitMs = -1f; scoreLabel.text = ""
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
            helloText.text = "Здравствуйте, ${prefs.getString("user", "Пользователь")}"
            helloText.alpha = 0f
            scoreLabel.text = ""
            hello.time = 0f; hello.waitMs = -1f
            logical = 0f; waitedMs = 0f; lastNs = 0L
            matched = false; finished = false; failed = false; streak = 0
            verifying = faceVerify()
            if (verifying) startCamera()
            Choreographer.getInstance().postFrameCallback(frame)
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
            matched = false; failed = false; streak = 0
            verifying = faceVerify()
            scanStart = SystemClock.uptimeMillis()
            if (verifying || canUseCamera()) startCamera(true)      // живая картинка с камеры в кружке
            if (verifying) this@MainActivity.handler.postDelayed(poll, 120)
            else this@MainActivity.handler.postDelayed(scanDone, 2300)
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
            Choreographer.getInstance().removeFrameCallback(frame)
            this@MainActivity.handler.removeCallbacks(poll)
            stopFaceCam()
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
                    else if (lumiaOn()) {
                        if (failed && (swiped || tapped)) { reset(); playIfNeeded() }
                        else if (swiped && finished) unlock() else snapBack()
                    }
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
            col.addView(scoreLabel, LinearLayout.LayoutParams(MP, WC))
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
