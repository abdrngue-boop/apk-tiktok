package com.example

import android.graphics.Rect
import com.example.ocr.FollowButtonState
import com.example.ocr.OcrTextLine
import com.example.ocr.TikTokFollowParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TikTokFollowParserTest {

    @Test
    fun unfollowedProfile_doesNotFalsePositiveOnFollowingStatLabel() {
        val lines = listOf(
            OcrTextLine("@khaby.lame", Rect(200, 300, 600, 350)),
            OcrTextLine("78", Rect(120, 400, 180, 440)),
            OcrTextLine("Following", Rect(90, 450, 230, 485)),
            OcrTextLine("162.4M", Rect(360, 400, 500, 440)),
            OcrTextLine("Followers", Rect(350, 450, 510, 485)),
            OcrTextLine("2.4B", Rect(640, 400, 740, 440)),
            OcrTextLine("Likes", Rect(640, 450, 740, 485)),
            OcrTextLine("Follow", Rect(280, 560, 540, 630))
        )

        val result = TikTokFollowParser.analyze(
            lines = lines,
            imageHeight = 1600,
            trackedHandles = listOf("khaby.lame", "tiktok"),
            preferredTargetHandle = "khaby.lame"
        )

        assertEquals(FollowButtonState.NOT_FOLLOWED, result.state)
        assertEquals("khaby.lame", result.matchedTrackedHandle)
        assertTrue(result.followButtonDetected)
    }

    @Test
    fun followedProfile_detectsFollowingActionButtonBelowStatsRow() {
        val lines = listOf(
            OcrTextLine("@tiktok", Rect(220, 300, 520, 350)),
            OcrTextLine("Following", Rect(90, 450, 230, 485)),
            OcrTextLine("Followers", Rect(350, 450, 510, 485)),
            OcrTextLine("Likes", Rect(640, 450, 740, 485)),
            OcrTextLine("Following", Rect(260, 580, 520, 640))
        )

        val result = TikTokFollowParser.analyze(
            lines = lines,
            imageHeight = 1600,
            trackedHandles = listOf("tiktok", "zachking"),
            preferredTargetHandle = "tiktok"
        )

        assertEquals(FollowButtonState.FOLLOWING_VERIFIED, result.state)
        assertEquals("tiktok", result.matchedTrackedHandle)
        assertTrue(result.followingButtonDetected)
    }

    @Test
    fun followedProfile_detectsMessageButtonWhenFollowAbsent() {
        val lines = listOf(
            OcrTextLine("@zachking", Rect(220, 300, 520, 350)),
            OcrTextLine("Following", Rect(90, 450, 230, 485)),
            OcrTextLine("Followers", Rect(350, 450, 510, 485)),
            OcrTextLine("Likes", Rect(640, 450, 740, 485)),
            OcrTextLine("Message", Rect(260, 580, 520, 640))
        )

        val result = TikTokFollowParser.analyze(
            lines = lines,
            imageHeight = 1600,
            trackedHandles = listOf("zachking"),
            preferredTargetHandle = "zachking"
        )

        assertEquals(FollowButtonState.FOLLOWING_VERIFIED, result.state)
        assertEquals("zachking", result.matchedTrackedHandle)
    }
}
