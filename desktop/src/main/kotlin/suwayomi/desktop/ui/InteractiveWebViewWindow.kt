package suwayomi.desktop.ui

import eu.kanade.tachiyomi.network.NetworkHelper
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Cookie
import okhttp3.HttpUrl
import org.cef.CefClient
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.browser.CefRendering
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefRenderHandlerAdapter
import org.cef.network.CefCookieManager
import suwayomi.tachidesk.global.impl.KcefWebView.Companion.toCefCookie
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import xyz.nulldev.androidcompat.webkit.CefHelper
import xyz.nulldev.androidcompat.webkit.dispose
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Graphics
import java.awt.Rectangle
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.JTextField
import javax.swing.SwingUtilities

/**
 * Interactive Komikku-style Chromium WebView window powered by Suwayomi's bundled JCEF.
 * Syncs cookies between NetworkHelper.cookieStore and Chromium's global cookie manager.
 */
object InteractiveWebViewWindow {
    private val logger = KotlinLogging.logger {}
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun open(
        initialUrl: String,
        title: String = "WebView (Chromium)",
        onCookiesSynced: (() -> Unit)? = null,
    ) {
        scope.launch {
            runCatching {
                val networkHelper = Injekt.get<NetworkHelper>()
                val client = CefHelper.createClient()

                // Push existing OkHttp cookies into Chromium first
                CefCookieManager.getGlobalManager().apply {
                    networkHelper.cookieStore.getStoredCookies().forEach { cookie ->
                        runCatching {
                            setCookie("https://" + cookie.domain.removePrefix("."), cookie.toCefCookie())
                        }
                    }
                }

                SwingUtilities.invokeLater {
                    createAndShowFrame(client, initialUrl, title, onCookiesSynced)
                }
            }.onFailure { err ->
                logger.error(err) { "Failed to open interactive Chromium WebView for $initialUrl" }
            }
        }
    }

    private fun syncCookiesToOkHttp() {
        val networkHelper = Injekt.get<NetworkHelper>()
        CefCookieManager.getGlobalManager().visitAllCookies { cefCookie, _, _, _ ->
            runCatching {
                val cleanHost = cefCookie.domain.removePrefix(".")
                if (cleanHost.isNotBlank()) {
                    val cookieBuilder =
                        Cookie
                            .Builder()
                            .name(cefCookie.name)
                            .value(cefCookie.value)
                            .path(cefCookie.path.ifBlank { "/" })
                    if (cefCookie.domain.startsWith(".")) {
                        cookieBuilder.domain(cleanHost)
                    } else {
                        cookieBuilder.hostOnlyDomain(cleanHost)
                    }
                    if (cefCookie.secure) cookieBuilder.secure()
                    if (cefCookie.httponly) cookieBuilder.httpOnly()
                    if (cefCookie.hasExpires && cefCookie.expires != null) {
                        cookieBuilder.expiresAt(cefCookie.expires.time)
                    }
                    val url =
                        HttpUrl
                            .Builder()
                            .scheme(if (cefCookie.secure) "https" else "http")
                            .host(cleanHost)
                            .build()
                    networkHelper.cookieStore.addAll(url, listOf(cookieBuilder.build()))
                }
            }
            true
        }
    }

    private fun createAndShowFrame(
        client: CefClient,
        initialUrl: String,
        title: String,
        onCookiesSynced: (() -> Unit)?,
    ) {
        val frame = JFrame("WebView — $title")
        frame.defaultCloseOperation = JFrame.DISPOSE_ON_CLOSE
        frame.setSize(1120, 780)
        frame.setLocationRelativeTo(null)
        frame.layout = BorderLayout()

        var viewWidth = 1100
        var viewHeight = 700
        val currentImage = java.util.concurrent.atomic.AtomicReference<BufferedImage?>(null)

        val canvasPanel =
            object : JPanel() {
                init {
                    background = Color(0x18, 0x1A, 0x20)
                    isFocusable = true
                    preferredSize = Dimension(viewWidth, viewHeight)
                }

                override fun paintComponent(g: Graphics) {
                    super.paintComponent(g)
                    val img = currentImage.get()
                    if (img != null) {
                        g.drawImage(img, 0, 0, null)
                    }
                }
            }

        val renderHandler =
            object : CefRenderHandlerAdapter() {
                override fun getViewRect(browser: CefBrowser?): Rectangle = Rectangle(0, 0, viewWidth.coerceAtLeast(1), viewHeight.coerceAtLeast(1))

                override fun onPaint(
                    browser: CefBrowser?,
                    popup: Boolean,
                    dirtyRects: Array<out Rectangle>?,
                    buffer: ByteBuffer?,
                    width: Int,
                    height: Int,
                ) {
                    if (buffer == null || width <= 0 || height <= 0) return
                    val img = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
                    val pixels = (img.raster.dataBuffer as DataBufferInt).data
                    buffer.order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(pixels, 0, pixels.size.coerceAtMost(buffer.remaining() / 4))
                    currentImage.set(img)
                    canvasPanel.repaint()
                }
            }

        val urlField = JTextField(initialUrl)

        client.addDisplayHandler(
            object : CefDisplayHandlerAdapter() {
                override fun onAddressChange(
                    browser: CefBrowser?,
                    cefFrame: CefFrame?,
                    url: String?,
                ) {
                    if (url != null) {
                        SwingUtilities.invokeLater { urlField.text = url }
                    }
                }
            },
        )

        val browser =
            client
                .createBrowser(
                    initialUrl,
                    CefRendering.CefRenderingWithHandler(renderHandler, canvasPanel),
                    false,
                ).apply {
                    createImmediately()
                }

        // Top toolbar
        val toolbar = JPanel(BorderLayout(6, 0))
        val navButtons = JPanel(FlowLayout(FlowLayout.LEFT, 4, 4))
        val backBtn = JButton("<").apply { addActionListener { if (browser.canGoBack()) browser.goBack() } }
        val fwdBtn = JButton(">").apply { addActionListener { if (browser.canGoForward()) browser.goForward() } }
        val reloadBtn = JButton("Reload").apply { addActionListener { browser.reload() } }
        navButtons.add(backBtn)
        navButtons.add(fwdBtn)
        navButtons.add(reloadBtn)

        urlField.addActionListener {
            val target = urlField.text.trim()
            if (target.isNotEmpty()) browser.loadURL(target)
        }

        val doneBtn =
            JButton("Simpan Cookies & Tutup").apply {
                addActionListener {
                    syncCookiesToOkHttp()
                    onCookiesSynced?.invoke()
                    frame.dispose()
                }
            }

        toolbar.add(navButtons, BorderLayout.WEST)
        toolbar.add(urlField, BorderLayout.CENTER)
        toolbar.add(doneBtn, BorderLayout.EAST)

        // Resize handling
        canvasPanel.addComponentListener(
            object : java.awt.event.ComponentAdapter() {
                override fun componentResized(e: java.awt.event.ComponentEvent) {
                    viewWidth = canvasPanel.width.coerceAtLeast(100)
                    viewHeight = canvasPanel.height.coerceAtLeast(100)
                    browser.wasResized(viewWidth, viewHeight)
                }
            },
        )

        // Mouse & Wheel forwarding
        val mouseAdapter =
            object : MouseAdapter() {
                override fun mousePressed(e: MouseEvent) {
                    canvasPanel.requestFocusInWindow()
                    browser.sendMouseEvent(e)
                }

                override fun mouseReleased(e: MouseEvent) {
                    browser.sendMouseEvent(e)
                }

                override fun mouseMoved(e: MouseEvent) {
                    browser.sendMouseEvent(e)
                }

                override fun mouseDragged(e: MouseEvent) {
                    browser.sendMouseEvent(e)
                }

                override fun mouseWheelMoved(e: MouseWheelEvent) {
                    browser.sendMouseWheelEvent(e)
                }
            }
        canvasPanel.addMouseListener(mouseAdapter)
        canvasPanel.addMouseMotionListener(mouseAdapter)
        canvasPanel.addMouseWheelListener(mouseAdapter)

        // Keyboard forwarding
        canvasPanel.addKeyListener(
            object : KeyAdapter() {
                override fun keyPressed(e: KeyEvent) {
                    browser.sendKeyEvent(e)
                }

                override fun keyReleased(e: KeyEvent) {
                    browser.sendKeyEvent(e)
                }

                override fun keyTyped(e: KeyEvent) {
                    browser.sendKeyEvent(e)
                }
            },
        )

        frame.addWindowListener(
            object : WindowAdapter() {
                override fun windowClosing(e: WindowEvent) {
                    syncCookiesToOkHttp()
                    onCookiesSynced?.invoke()
                }

                override fun windowClosed(e: WindowEvent) {
                    scope.launch {
                        runCatching { browser.close(true) }
                        runCatching { client.dispose() }
                    }
                }
            },
        )

        frame.add(toolbar, BorderLayout.NORTH)
        frame.add(canvasPanel, BorderLayout.CENTER)
        frame.isVisible = true
        browser.setFocus(true)
        browser.wasResized(viewWidth, viewHeight)
    }
}
