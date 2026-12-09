package com.example.ocr

import android.graphics.Rect

enum class FollowButtonState(val label: String) {
    FOLLOWING_VERIFIED("Following Verified"),
    NOT_FOLLOWED("Not Following Yet"),
    PROFILE_NOT_DETECTED("No TikTok Profile")
}

data class OcrTextLine(
    val text: String,
    val bounds: Rect?
)

data class OcrAnalysisResult(
    val state: FollowButtonState,
    val detectedHandle: String?,
    val matchedTrackedHandle: String?,
    val isTikTokProfileLayout: Boolean,
    val followingButtonDetected: Boolean,
    val followButtonDetected: Boolean,
    val confidenceScore: Int,
    val reason: String,
    val rawSnippet: String
)

object TikTokFollowParser {

    private val handleRegex = Regex("@([a-zA-Z0-9._]{2,32})")
    private val ignoredHudKeywords = listOf(
        "followperk",
        "scan now",
        "auto-ocr",
        "enable ocr",
        "next target",
        "pts awarded"
    )

    fun analyze(
        lines: List<OcrTextLine>,
        imageHeight: Int,
        trackedHandles: List<String>,
        preferredTargetHandle: String? = null,
        overlayExcludeRect: Rect? = null
    ): OcrAnalysisResult {
        val filteredLines = lines.filter { line ->
            val trimmed = line.text.trim()
            if (trimmed.isEmpty()) return@filter false
            val lower = trimmed.lowercase()
            if (ignoredHudKeywords.any { lower.contains(it) }) return@filter false
            if (overlayExcludeRect != null && line.bounds != null && Rect.intersects(overlayExcludeRect, line.bounds)) {
                return@filter false
            }
            true
        }

        if (filteredLines.isEmpty()) {
            return OcrAnalysisResult(
                state = FollowButtonState.PROFILE_NOT_DETECTED,
                detectedHandle = null,
                matchedTrackedHandle = null,
                isTikTokProfileLayout = false,
                followingButtonDetected = false,
                followButtonDetected = false,
                confidenceScore = 0,
                reason = "No readable text found on screen.",
                rawSnippet = ""
            )
        }

        val rawSnippet = filteredLines.joinToString(" | ") { it.text.trim() }.take(260)

        // 1. Detect TikTok profile stats row ("Following", "Followers", "Likes")
        val followersLines = filteredLines.filter { isExactOrCleanToken(it.text, setOf("followers", "follower")) }
        val likesLines = filteredLines.filter { isExactOrCleanToken(it.text, setOf("likes", "like")) }
        val followingLines = filteredLines.filter { isExactOrCleanToken(it.text, setOf("following")) }

        val statsRowY: Int? = listOfNotNull(
            followersLines.firstOrNull()?.bounds?.centerY(),
            likesLines.firstOrNull()?.bounds?.centerY()
        ).takeIf { it.isNotEmpty() }?.average()?.toInt()

        val hasProfileStats = followersLines.isNotEmpty() || likesLines.isNotEmpty()

        // 2. Extract @handles visible on screen
        val extractedHandles = buildList {
            for (line in filteredLines) {
                for (match in handleRegex.findAll(line.text)) {
                    val h = match.groupValues[1].trim('.').lowercase()
                    if (h.length >= 2) add(h)
                }
            }
        }.distinct()

        // Match against tracked handles (exact @handle or handle substring in text)
        val normalizedTracked = trackedHandles.map { it.removePrefix("@").lowercase() }
        val normalizedPreferred = preferredTargetHandle?.removePrefix("@")?.lowercase()

        val matchedTracked = findBestHandleMatch(
            extractedHandles = extractedHandles,
            allLines = filteredLines,
            preferredHandle = normalizedPreferred,
            trackedHandles = normalizedTracked
        )
        val detectedHandle = matchedTracked ?: extractedHandles.firstOrNull()
        val isTikTokProfileLayout = hasProfileStats || extractedHandles.isNotEmpty()

        // 3. Identify Follow vs Following / Friends / Message action button
        val rowTolerancePx = (imageHeight * 0.035f).toInt().coerceAtLeast(24)

        val unfollowedButtonLines = filteredLines.filter { line ->
            val clean = cleanAlpha(line.text)
            (clean == "follow" || clean == "follow back") &&
                (statsRowY == null || line.bounds == null || line.bounds.top >= statsRowY - rowTolerancePx)
        }

        // A "Following" button is distinct from the "Following" count label in the stats row:
        // Either it sits strictly below the Followers/Likes stats row, OR there are >= 2 "Following"
        // labels (stats + button), OR there's a standalone "Following" not horizontally aligned with Followers.
        val followingActionLines = followingLines.filter { line ->
            val y = line.bounds?.centerY()
            when {
                statsRowY != null && y != null -> y > statsRowY + rowTolerancePx
                statsRowY == null && !hasProfileStats -> true
                else -> false
            }
        }
        val hasDuplicateFollowing = followingLines.size >= 2

        val friendsOrRequestedLines = filteredLines.filter { line ->
            val clean = cleanAlpha(line.text)
            (clean == "friends" || clean == "requested") &&
                (statsRowY == null || line.bounds == null || line.bounds.top >= statsRowY - rowTolerancePx)
        }

        val messageButtonLines = filteredLines.filter { line ->
            val clean = cleanAlpha(line.text)
            clean == "message" &&
                (statsRowY == null || line.bounds == null || line.bounds.top >= statsRowY - rowTolerancePx)
        }

        val hasExplicitFollowingButton = followingActionLines.isNotEmpty() ||
            hasDuplicateFollowing ||
            friendsOrRequestedLines.isNotEmpty()

        // On newer TikTok UI versions, tapping Follow turns the action button into "Message" + check icon
        // and removes the "Follow" button while profile stats (Followers + Likes) remain visible.
        val hasMessageConfirmedState = messageButtonLines.isNotEmpty() &&
            unfollowedButtonLines.isEmpty() &&
            followersLines.isNotEmpty() &&
            likesLines.isNotEmpty()

        val followingDetected = hasExplicitFollowingButton || hasMessageConfirmedState
        val followButtonDetected = unfollowedButtonLines.isNotEmpty() && !hasExplicitFollowingButton

        return when {
            followingDetected -> {
                val confidence = buildConfidence(
                    base = if (hasExplicitFollowingButton) 86 else 78,
                    hasProfileStats = hasProfileStats,
                    hasHandle = detectedHandle != null,
                    matchedTarget = matchedTracked != null
                )
                val badgeWord = when {
                    followingActionLines.isNotEmpty() || hasDuplicateFollowing -> "'Following'"
                    friendsOrRequestedLines.isNotEmpty() -> "'${friendsOrRequestedLines.first().text.trim()}'"
                    else -> "'Message' (followed state)"
                }
                val handleDesc = detectedHandle?.let { "@$it" } ?: "TikTok profile"
                OcrAnalysisResult(
                    state = FollowButtonState.FOLLOWING_VERIFIED,
                    detectedHandle = detectedHandle,
                    matchedTrackedHandle = matchedTracked,
                    isTikTokProfileLayout = isTikTokProfileLayout,
                    followingButtonDetected = true,
                    followButtonDetected = false,
                    confidenceScore = confidence,
                    reason = "Detected $badgeWord button on $handleDesc",
                    rawSnippet = rawSnippet
                )
            }

            followButtonDetected -> {
                val confidence = buildConfidence(
                    base = 76,
                    hasProfileStats = hasProfileStats,
                    hasHandle = detectedHandle != null,
                    matchedTarget = matchedTracked != null
                )
                val handleDesc = detectedHandle?.let { "@$it" } ?: "profile"
                OcrAnalysisResult(
                    state = FollowButtonState.NOT_FOLLOWED,
                    detectedHandle = detectedHandle,
                    matchedTrackedHandle = matchedTracked,
                    isTikTokProfileLayout = isTikTokProfileLayout,
                    followingButtonDetected = false,
                    followButtonDetected = true,
                    confidenceScore = confidence,
                    reason = "Saw 'Follow' button on $handleDesc — tap Follow to earn points",
                    rawSnippet = rawSnippet
                )
            }

            else -> {
                val reason = if (isTikTokProfileLayout) {
                    val handleDesc = detectedHandle?.let { "@$it" } ?: "TikTok screen"
                    "Viewing $handleDesc, waiting for Follow/Following button in view"
                } else {
                    "Open a TikTok profile so ML Kit can scan the Following button"
                }
                OcrAnalysisResult(
                    state = FollowButtonState.PROFILE_NOT_DETECTED,
                    detectedHandle = detectedHandle,
                    matchedTrackedHandle = matchedTracked,
                    isTikTokProfileLayout = isTikTokProfileLayout,
                    followingButtonDetected = false,
                    followButtonDetected = false,
                    confidenceScore = if (isTikTokProfileLayout) 40 else 10,
                    reason = reason,
                    rawSnippet = rawSnippet
                )
            }
        }
    }

    private fun findBestHandleMatch(
        extractedHandles: List<String>,
        allLines: List<OcrTextLine>,
        preferredHandle: String?,
        trackedHandles: List<String>
    ): String? {
        val candidates = buildList {
            if (!preferredHandle.isNullOrBlank()) add(preferredHandle)
            addAll(trackedHandles)
        }.distinct()

        // Direct @handle match first
        for (candidate in candidates) {
            if (extractedHandles.any { handlesMatch(it, candidate) }) {
                return candidate
            }
        }

        // Fallback: check OCR text lines (in case ML Kit dropped the '@' glyph)
        val combinedCompact = allLines.joinToString(" ") { it.text.lowercase() }
        for (candidate in candidates) {
            if (candidate.length >= 4 && combinedCompact.contains(candidate)) {
                return candidate
            }
        }
        return null
    }

    private fun handlesMatch(detected: String, expected: String): Boolean {
        if (detected == expected) return true
        val normDetected = detected.replace("0", "o").replace("1", "l")
        val normExpected = expected.replace("0", "o").replace("1", "l")
        return normDetected == normExpected
    }

    private fun isExactOrCleanToken(raw: String, targets: Set<String>): Boolean {
        val cleaned = cleanAlpha(raw)
        return cleaned in targets
    }

    private fun cleanAlpha(raw: String): String {
        return raw.lowercase()
            .replace(Regex("[^a-z ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun buildConfidence(
        base: Int,
        hasProfileStats: Boolean,
        hasHandle: Boolean,
        matchedTarget: Boolean
    ): Int {
        var score = base
        if (hasProfileStats) score += 5
        if (hasHandle) score += 4
        if (matchedTarget) score += 4
        return score.coerceIn(0, 99)
    }
}
