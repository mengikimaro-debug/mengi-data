package tz.mengidata.app.data.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tz.mengidata.app.i18n.AppLanguage

class PdfFormatProfileTest {

    @Test
    fun `resolveForScreenWidthDp selects Phone Tablet or Desktop based on screen width`() {
        assertEquals(PdfPageFormat.PHONE_MOBILE, PdfPageFormat.resolveForScreenWidthDp(360))
        assertEquals(PdfPageFormat.PHONE_MOBILE, PdfPageFormat.resolveForScreenWidthDp(599))
        assertEquals(PdfPageFormat.TABLET_READER, PdfPageFormat.resolveForScreenWidthDp(600))
        assertEquals(PdfPageFormat.TABLET_READER, PdfPageFormat.resolveForScreenWidthDp(839))
        assertEquals(PdfPageFormat.DESKTOP_WIDESCREEN, PdfPageFormat.resolveForScreenWidthDp(840))
        assertEquals(PdfPageFormat.DESKTOP_WIDESCREEN, PdfPageFormat.resolveForScreenWidthDp(1440))
    }

    @Test
    fun `resolveEffectiveFormat resolves AUTO_DEVICE dynamically and preserves explicit format`() {
        assertEquals(
            PdfPageFormat.PHONE_MOBILE,
            PdfPageFormat.resolveEffectiveFormat(PdfPageFormat.AUTO_DEVICE, 411)
        )
        assertEquals(
            PdfPageFormat.TABLET_READER,
            PdfPageFormat.resolveEffectiveFormat(PdfPageFormat.AUTO_DEVICE, 768)
        )
        assertEquals(
            PdfPageFormat.DESKTOP_WIDESCREEN,
            PdfPageFormat.resolveEffectiveFormat(PdfPageFormat.AUTO_DEVICE, 1280)
        )
        assertEquals(
            PdfPageFormat.A4_STANDARD,
            PdfPageFormat.resolveEffectiveFormat(PdfPageFormat.A4_STANDARD, 411)
        )
        assertEquals(
            PdfPageFormat.LETTER_US,
            PdfPageFormat.resolveEffectiveFormat(PdfPageFormat.LETTER_US, 1280)
        )
    }

    @Test
    fun `all PdfPageFormat variants have valid dimensions aspect ratios and bilingual labels`() {
        PdfPageFormat.entries.forEach { fmt ->
            assertTrue("Width must be positive for $fmt", fmt.pageWidthPt >= 400)
            assertTrue("Height must be positive for $fmt", fmt.pageHeightPt >= 700)
            assertTrue("Aspect ratio must be valid for $fmt", fmt.aspectRatio in 0.45f..1.5f)
            assertTrue("Swahili label must not be blank", fmt.localizedLabel(AppLanguage.SW).isNotBlank())
            assertTrue("English label must not be blank", fmt.localizedLabel(AppLanguage.EN).isNotBlank())
        }
    }
}
