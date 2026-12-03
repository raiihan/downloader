package com.cow.downloader.domain.validation

import com.cow.downloader.domain.model.SupportedPlatform
import com.cow.downloader.domain.model.UrlValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {

    @Test
    fun `empty and whitespace input returns Empty`() {
        assertEquals(UrlValidationResult.Empty, UrlValidator.validate(""))
        assertEquals(UrlValidationResult.Empty, UrlValidator.validate("   \n\t "))
    }

    @Test
    fun `valid YouTube watch short and mobile links are detected and normalized`() {
        val watch = UrlValidator.validate("http://m.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(watch is UrlValidationResult.Valid)
        val validWatch = watch as UrlValidationResult.Valid
        assertEquals(SupportedPlatform.YOUTUBE, validWatch.platform)
        assertEquals("https://m.youtube.com/watch?v=dQw4w9WgXcQ", validWatch.normalizedUrl)

        val short = UrlValidator.validate("youtu.be/dQw4w9WgXcQ")
        assertTrue(short is UrlValidationResult.Valid)
        assertEquals(SupportedPlatform.YOUTUBE, (short as UrlValidationResult.Valid).platform)

        val shorts = UrlValidator.validate("https://www.youtube.com/shorts/abc123")
        assertTrue(shorts is UrlValidationResult.Valid)
        assertEquals(SupportedPlatform.YOUTUBE, (shorts as UrlValidationResult.Valid).platform)
    }

    @Test
    fun `valid Facebook video and reel links are detected`() {
        val fbWatch = UrlValidator.validate("https://fb.watch/xyz123/")
        assertTrue(fbWatch is UrlValidationResult.Valid)
        assertEquals(SupportedPlatform.FACEBOOK, (fbWatch as UrlValidationResult.Valid).platform)

        val fbReel = UrlValidator.validate("https://www.facebook.com/reel/987654321")
        assertTrue(fbReel is UrlValidationResult.Valid)
        assertEquals(SupportedPlatform.FACEBOOK, (fbReel as UrlValidationResult.Valid).platform)
    }

    @Test
    fun `valid Instagram reel and post links are detected`() {
        val igReel = UrlValidator.validate("https://www.instagram.com/reel/C123456/")
        assertTrue(igReel is UrlValidationResult.Valid)
        assertEquals(SupportedPlatform.INSTAGRAM, (igReel as UrlValidationResult.Valid).platform)

        val igPost = UrlValidator.validate("https://instagram.com/p/C999999/")
        assertTrue(igPost is UrlValidationResult.Valid)
        assertEquals(SupportedPlatform.INSTAGRAM, (igPost as UrlValidationResult.Valid).platform)
    }

    @Test
    fun `unsupported platform is explicitly rejected`() {
        val result = UrlValidator.validate("https://www.tiktok.com/@creator/video/12345")
        assertTrue(result is UrlValidationResult.UnsupportedPlatform)
        assertEquals("www.tiktok.com", (result as UrlValidationResult.UnsupportedPlatform).host)
    }

    @Test
    fun `homepage without video path and non-http schemes return InvalidFormat`() {
        assertEquals(UrlValidationResult.InvalidFormat, UrlValidator.validate("https://www.youtube.com/"))
        assertEquals(UrlValidationResult.InvalidFormat, UrlValidator.validate("javascript:alert(1)"))
        assertEquals(UrlValidationResult.InvalidFormat, UrlValidator.validate("not a url"))
    }
}
