package com.vimescchanger

import com.vimescchanger.im.jna.WinLang
import com.sun.jna.Pointer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure HKL/LANGID math — no native calls. */
class JnaDefsTest {
    @Test
    fun hklLowWordIsLangId() {
        assertEquals(0x0409, WinLang.langId(Pointer.createConstant(0x0000000008040409L)))
        assertEquals(0x0804, WinLang.langId(Pointer.createConstant(0x0000000008040804L)))
    }

    @Test
    fun primaryLangIdMasksTenBits() {
        assertEquals(0x0009, WinLang.primaryLangId(0x0409L))
        assertEquals(0x0004, WinLang.primaryLangId(0x0804L))
    }

    @Test
    fun languageMatching() {
        assertTrue(WinLang.isEnglish(0x0409))
        assertTrue(WinLang.isEnglish(0x0809)) // en-GB
        assertTrue(WinLang.isChinese(0x0804))
        assertTrue(WinLang.isChinese(0x0404)) // zh-TW
        assertFalse(WinLang.isEnglish(0x0804))
        assertFalse(WinLang.isChinese(0x0409))
    }
}
