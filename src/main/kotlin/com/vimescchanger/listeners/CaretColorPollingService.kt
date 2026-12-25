package com.vimescchanger.listeners

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.ProjectManager
import com.sun.jna.Pointer
import com.vimescchanger.im.Switchers
import com.vimescchanger.im.jna.NativeLibs
import com.vimescchanger.indicators.IndicatorUpdater
import com.vimescchanger.model.ImState
import com.vimescchanger.settings.VimEscSettings
import com.vimescchanger.util.VimEscLogger
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Polls the live Windows IME mode and refreshes the caret color + status bar
 * as soon as it changes.
 *
 * Caret movement alone is not enough: toggling the IME with Shift does not
 * move the caret, so the color would stay stale until the next keystroke.
 * A short periodic poll catches the change immediately.
 *
 * The native read is done on a background thread and only the (rare) UI update
 * is posted to the EDT, so this stays cheap.
 */
@Service(Service.Level.APP)
class CaretColorPollingService : Disposable {
    private val switcher by lazy { Switchers.create() }
    private val scheduler = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "VimEscChanger-IME-Poll").apply { isDaemon = true }
    }
    private val inFlight = AtomicBoolean(false)

    @Volatile
    private var lastState: ImState = ImState.UNKNOWN

    init {
        scheduler.scheduleAtFixedRate(
            { poll() }, POLL_DELAY_MS, POLL_INTERVAL_MS, TimeUnit.MILLISECONDS
        )
    }

    private fun poll() {
        if (!inFlight.compareAndSet(false, true)) return
        try {
            val app = ApplicationManager.getApplication()
            if (app.isDisposed) return
            val settings = VimEscSettings.getInstance().state
            if (!settings.enabled || !settings.showCaretColor) return
            if (!switcher.isSupported()) return

            // Use GetForegroundWindow() (the active IDE window) rather than the
            // focus owner: on ESC / popup transitions the focus owner can be a
            // transient JWindow with no IME context. readCurrent tries multiple
            // candidate handles internally for robustness.
            val fg = NativeLibs.user32.GetForegroundWindow() ?: return
            val state = switcher.readCurrent(Pointer.nativeValue(fg))
            if (state == ImState.UNKNOWN || state == lastState) return

            lastState = state
            VimEscLogger.info("IME poll -> $state")
            app.invokeLater {
                if (app.isDisposed) return@invokeLater
                ProjectManager.getInstance().openProjects
                    .filter { !it.isDisposed }
                    .forEach { IndicatorUpdater.update(it, state) }
            }
        } catch (t: Throwable) {
            VimEscLogger.warn("IME poll failed", t)
        } finally {
            inFlight.set(false)
        }
    }

    /** Record a state we applied ourselves (e.g. ESC -> English) so polling
     * won't treat it as a fresh change and update twice. */
    fun noteState(state: ImState) {
        lastState = state
    }

    /** Last observed IME state, used to tint newly opened editors immediately. */
    fun currentState(): ImState = lastState

    override fun dispose() {
        scheduler.shutdownNow()
    }

    companion object {
        private const val POLL_DELAY_MS = 200L
        private const val POLL_INTERVAL_MS = 100L

        @JvmStatic
        fun getInstance(): CaretColorPollingService =
            ApplicationManager.getApplication().getService(CaretColorPollingService::class.java)
    }
}
