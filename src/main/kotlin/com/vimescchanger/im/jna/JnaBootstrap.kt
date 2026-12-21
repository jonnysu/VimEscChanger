package com.vimescchanger.im.jna

/**
 * Makes the plugin's bundled JNA load its own native library instead of
 * colliding with the IDE platform's JNA.
 *
 * The IDE is launched with:
 *   -Djna.noclasspath=true -Djna.nosys=true
 *   -Djna.boot.library.path=<idea>/lib/jna/<arch>
 * and the platform classloader has already loaded that jnidispatch.dll.
 * When our plugin classloader calls System.load on the same path, the JVM
 * rejects it ("already loaded in another classloader"); JNA swallows that
 * error and, with jna.noclasspath=true, has no classpath fallback left, so
 * Native.<clinit> throws UnsatisfiedLinkError on every caret move.
 *
 * Setting jna.noclasspath=false re-enables the classpath fallback, which
 * extracts our bundled dll into a unique temp file and loads it in our own
 * classloader. The IDE's JNA is already initialized, so changing this global
 * property here does not affect it.
 */
object JnaBootstrap {
    @Volatile
    private var initialized = false

    /** Call before the first reference to com.sun.jna.Native. Idempotent. */
    fun ensure() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            if (java.lang.Boolean.getBoolean("jna.noclasspath")) {
                System.setProperty("jna.noclasspath", "false")
            }
            initialized = true
        }
    }
}
