package com.vimescchanger.core

import com.intellij.openapi.Disposable
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/** Runs the latest task after a quiet period, cancelling any pending one. */
class Debouncer(private val delayProvider: () -> Long) : Disposable {
    private val executor: ScheduledExecutorService =
        Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "VimEscChanger-Debouncer").apply { isDaemon = true }
        }

    @Volatile
    private var future: ScheduledFuture<*>? = null

    fun schedule(task: Runnable) {
        future?.cancel(false)
        val delay = delayProvider().coerceAtLeast(0)
        future = executor.schedule(task, delay, TimeUnit.MILLISECONDS)
    }

    override fun dispose() {
        future?.cancel(false)
        executor.shutdownNow()
    }
}
