package com.closetly.app.domain.recommendation

import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.RecommendationFeedbackEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.data.local.entity.WishlistItemEntity
import com.closetly.app.data.repository.UserProfilePreferences
import kotlin.math.min

data class OutfitSuggestion(
    val signature: String,
    val title: String,
    val items: List<WardrobeItemEntity>,
    val scorePercent: Int,
    val reason: String,
    val colourHarmonyExplanation: String,
    val weatherSuitability: String,
    val optionalSwap: WardrobeItemEntity?,
    val confidence: String // "High", "Medium", "Low"
)

data class WardrobeGapInsight(
    val id: String,
    val title: String,
    val evidence: String,
    val confidence: String,
    val suggestedCategory: String
)

object OutfitRecommendationEngine {

    private val neutralColours = setOf(
        "black", "white", "ivory", "cream", "beige", "taupe", "grey", "gray",
        "charcoal", "navy", "denim", "brown", "tan", "khaki", "olive", "off-white"
    )

    private val warmColours = setOf(
        "red", "terracotta", "rust", "orange", "mustard", "yellow", "gold",
        "camel", "coral", "burgundy", "maroon", "brown", "peach", "olive"
    )

    private val coolColours = setOf(
        "blue", "navy", "slate", "sage", "green", "mint", "teal", "purple",
        "lavender", "plum", "indigo", "cobalt", "emerald"
    )

    /**
     * Generates 3-5 explainable outfit ideas strictly from the user's owned wardrobe items.
     * Scoring weights follow Section 3 of the Closetly spec:
     * - Occasion/formality: 25%
     * - Weather/season: 20%
     * - User-selected style match: 20%
     * - Colour harmony: 15%
     * - Comfort/fit preference match: 10%
     * - Laundry/availability: 5%
     * - Recent-wear variety: 5%
     * Never scores or judges a person's body or attractiveness.
     */
    fun generateSuggestions(
        items: List<WardrobeItemEntity>,
        preferences: UserProfilePreferences,
        occasion: String = "Casual",
        weatherBand: String = "Mild",
        requestedStyle: String? = null,
        recentLogs: List<OutfitWearLogEntity> = emptyList(),
        feedbackList: List<RecommendationFeedbackEntity> = emptyList(),
        allowRepeat: Boolean = false
    ): List<OutfitSuggestion> {
        val activeItems = items.filter { !it.isArchived }
        if (activeItems.isEmpty()) return emptyList()

        // Filter out user-avoided colours as a hard exclusion unless nothing else exists
        val avoidedLower = preferences.avoidedColours.map { it.lowercase() }.toSet()
        val nonExcluded = activeItems.filter { item ->
            item.colours.none { it.lowercase() in avoidedLower }
        }.ifEmpty { activeItems }

        // Prefer clean items; keep laundry items only if category has no clean items
        val tops = partitionCleanFirst(nonExcluded.filter { it.category in listOf("Tops", "Dresses/One-pieces") })
        val bottoms = partitionCleanFirst(nonExcluded.filter { it.category == "Bottoms" })
        val outerwear = partitionCleanFirst(nonExcluded.filter { it.category == "Outerwear" })
        val footwear = partitionCleanFirst(nonExcluded.filter { it.category == "Footwear" })
        val accessories = partitionCleanFirst(nonExcluded.filter { it.category in listOf("Bags", "Accessories") })

        val dislikedSignatures = feedbackList.filter { it.action == "DISLIKE" }.map { it.signature }.toSet()
        val likedStyles = feedbackList.filter { it.action == "LIKE" }.map { it.styleTag.lowercase() }.toSet()
        val dislikedStyles = feedbackList.filter { it.action == "DISLIKE" }.map { it.styleTag.lowercase() }.toSet()
        val recentlyWornOutfitNames = recentLogs.take(5).map { it.outfitName }.toSet()

        val candidateCombos = mutableListOf<OutfitSuggestion>()

        if (tops.isEmpty()) {
            return emptyList()
        }

        val maxTops = min(tops.size, 6)
        val maxBottoms = min(bottoms.size, 5)

        for (tIdx in 0 until maxTops) {
            val top = tops[tIdx]
            val isOnePiece = top.category == "Dresses/One-pieces"

            if (isOnePiece || bottoms.isEmpty()) {
                val baseList = buildList {
                    add(top)
                    selectBestCompanion(outerwear, top, weatherBand, occasion)?.let {
                        if (weatherBand in listOf("Cold", "Cool", "Rainy")) add(it)
                    }
                    selectBestCompanion(footwear, top, weatherBand, occasion)?.let { add(it) }
                    selectBestCompanion(accessories, top, weatherBand, occasion)?.let { add(it) }
                }
                scoreAndAdd(
                    baseList, preferences, occasion, weatherBand, requestedStyle,
                    outerwear, likedStyles, dislikedStyles, dislikedSignatures,
                    recentlyWornOutfitNames, allowRepeat, candidateCombos
                )
            } else {
                for (bIdx in 0 until maxBottoms) {
                    val bottom = bottoms[bIdx]
                    val baseList = buildList {
                        add(top)
                        add(bottom)
                        selectBestCompanion(outerwear, top, weatherBand, occasion)?.let {
                            if (weatherBand in listOf("Cold", "Cool", "Rainy")) add(it)
                        }
                        selectBestCompanion(footwear, top, weatherBand, occasion)?.let { add(it) }
                        selectBestCompanion(accessories, top, weatherBand, occasion)?.let { add(it) }
                    }
                    scoreAndAdd(
                        baseList, preferences, occasion, weatherBand, requestedStyle,
                        outerwear, likedStyles, dislikedStyles, dislikedSignatures,
                        recentlyWornOutfitNames, allowRepeat, candidateCombos
                    )
                }
            }
        }

        return candidateCombos
            .distinctBy { it.signature }
            .sortedByDescending { it.scorePercent }
            .take(5)
    }

    private fun scoreAndAdd(
        outfitItems: List<WardrobeItemEntity>,
        preferences: UserProfilePreferences,
        occasion: String,
        weatherBand: String,
        requestedStyle: String?,
        outerwearPool: List<WardrobeItemEntity>,
        likedStyles: Set<String>,
        dislikedStyles: Set<String>,
        dislikedSignatures: Set<String>,
        recentlyWornNames: Set<String>,
        allowRepeat: Boolean,
        output: MutableList<OutfitSuggestion>
    ) {
        val signature = outfitItems.map { it.id }.sorted().joinToString("-")
        if (signature in dislikedSignatures) return

        // 1. Occasion / Formality (25%)
        val occLower = occasion.lowercase()
        val formalityHits = outfitItems.count {
            it.formality.lowercase().contains(occLower) ||
                it.styleTags.any { tag -> tag.lowercase().contains(occLower) } ||
                (occLower == "casual" && it.formality.isBlank())
        }
        val occasionScore = (formalityHits.toDouble() / outfitItems.size) * 25.0

        // 2. Weather / Season (20%)
        val weatherScore = computeWeatherScore(outfitItems, weatherBand) * 20.0

        // 3. User-selected Style Match (20%)
        val targetStyles = buildSet {
            addAll(preferences.styleGoals.map { it.lowercase() })
            if (!requestedStyle.isNullOrBlank()) add(requestedStyle.lowercase())
        }
        val styleScore = if (targetStyles.isEmpty()) {
            14.0
        } else {
            val matches = outfitItems.count { item ->
                item.styleTags.any { it.lowercase() in targetStyles }
            }
            var raw = (matches.toDouble() / outfitItems.size) * 20.0
            val hasLiked = outfitItems.any { item -> item.styleTags.any { it.lowercase() in likedStyles } }
            val hasDisliked = outfitItems.any { item -> item.styleTags.any { it.lowercase() in dislikedStyles } }
            if (hasLiked) raw = min(20.0, raw + 3.0)
            if (hasDisliked) raw = maxOf(0.0, raw - 4.0)
            raw
        }

        // 4. Colour Harmony (15%)
        val (harmonyScore, harmonyExplanation) = evaluateColourHarmony(outfitItems, preferences)

        // 5. Comfort / Fit preference match (10%)
        val fitLower = preferences.fitPreference.lowercase()
        val fitMatches = outfitItems.count {
            it.notes.lowercase().contains(fitLower) || it.styleTags.any { tag -> tag.lowercase().contains(fitLower) }
        }
        val comfortScore = if (fitMatches > 0) 10.0 else 7.5

        // 6. Laundry / Availability (5%)
        val cleanCount = outfitItems.count { it.laundryStatus.equals("Clean", ignoreCase = true) }
        val laundryScore = (cleanCount.toDouble() / outfitItems.size) * 5.0

        // 7. Variety (5%)
        val lookTitle = buildLookTitle(occasion, requestedStyle, outfitItems)
        val varietyScore = if (!allowRepeat && lookTitle in recentlyWornNames) 1.0 else 5.0

        val total = (occasionScore + weatherScore + styleScore + harmonyScore + comfortScore + laundryScore + varietyScore)
            .toInt()
            .coerceIn(35, 99)

        val optionalSwap = outerwearPool.firstOrNull { it !in outfitItems }
            ?: outfitItems.firstOrNull()?.let { first ->
                null
            }

        val confidence = when {
            outfitItems.size >= 3 && total >= 78 -> "High"
            total >= 60 -> "Medium"
            else -> "Low"
        }

        val reasonParts = mutableListOf<String>()
        if (occasionScore >= 15.0) reasonParts.add("matches your $occasion context")
        if (weatherScore >= 14.0) reasonParts.add("suits $weatherBand weather")
        reasonParts.add(harmonyExplanation.lowercase())
        if (cleanCount < outfitItems.size) reasonParts.add("note: one item is marked in laundry")

        output.add(
            OutfitSuggestion(
                signature = signature,
                title = lookTitle,
                items = outfitItems,
                scorePercent = total,
                reason = reasonParts.joinToString("; ").replaceFirstChar { it.uppercase() } + ".",
                colourHarmonyExplanation = harmonyExplanation,
                weatherSuitability = "$weatherBand weather ready",
                optionalSwap = optionalSwap,
                confidence = confidence
            )
        )
    }

    fun evaluateColourHarmony(
        items: List<WardrobeItemEntity>,
        preferences: UserProfilePreferences
    ): Pair<Double, String> {
        val colours = items.flatMap { it.colours }.map { it.trim().lowercase() }.filter { it.isNotBlank() }
        if (colours.isEmpty()) return 11.0 to "Neutral baseline — add colour tags for deeper palette notes"

        val neutrals = colours.count { c -> neutralColours.any { c.contains(it) } }
        val warm = colours.count { c -> warmColours.any { c.contains(it) } }
        val cool = colours.count { c -> coolColours.any { c.contains(it) } }
        val favBoost = if (colours.any { c -> preferences.favouriteColours.any { it.lowercase() == c } }) 1.5 else 0.0

        return when {
            colours.distinct().size == 1 -> min(15.0, 13.5 + favBoost) to "Monochrome harmony using cohesive tones"
            neutrals >= colours.size - 1 -> min(15.0, 13.5 + favBoost) to "Neutral + accent pairing for easy balance"
            warm > 0 && cool == 0 -> min(15.0, 13.0 + favBoost) to "Analogous warm-toned palette"
            cool > 0 && warm == 0 -> min(15.0, 13.0 + favBoost) to "Analogous cool-toned palette"
            else -> min(15.0, 12.0 + favBoost) to "Warm/cool contrast balanced with wardrobe staples"
        }
    }

    private fun computeWeatherScore(items: List<WardrobeItemEntity>, weatherBand: String): Double {
        val hasOuterwear = items.any { it.category == "Outerwear" }
        return when (weatherBand) {
            "Cold", "Rainy" -> if (hasOuterwear) 0.95 else 0.5
            "Cool" -> if (hasOuterwear) 0.9 else 0.7
            "Warm" -> if (!hasOuterwear) 0.95 else 0.55
            else -> 0.85
        }
    }

    private fun partitionCleanFirst(list: List<WardrobeItemEntity>): List<WardrobeItemEntity> {
        val clean = list.filter { it.laundryStatus.equals("Clean", ignoreCase = true) }
        return clean.ifEmpty { list }
    }

    private fun selectBestCompanion(
        pool: List<WardrobeItemEntity>,
        anchor: WardrobeItemEntity,
        weatherBand: String,
        occasion: String
    ): WardrobeItemEntity? {
        if (pool.isEmpty()) return null
        return pool.firstOrNull { item ->
            item.formality.equals(occasion, ignoreCase = true) ||
                item.styleTags.any { it in anchor.styleTags }
        } ?: pool.first()
    }

    private fun buildLookTitle(occasion: String, style: String?, items: List<WardrobeItemEntity>): String {
        val label = style?.takeIf { it.isNotBlank() } ?: occasion.ifBlank { "Everyday" }
        val lead = items.firstOrNull()?.name ?: "Wardrobe Look"
        return "$label — $lead"
    }

    /**
     * Computes optional wardrobe gap insights strictly from actual owned inventory.
     */
    fun analyzeWardrobeGaps(
        items: List<WardrobeItemEntity>,
        preferences: UserProfilePreferences
    ): List<WardrobeGapInsight> {
        val active = items.filter { !it.isArchived }
        if (active.size < 2) return emptyList()

        val insights = mutableListOf<WardrobeGapInsight>()
        val topsCount = active.count { it.category == "Tops" }
        val bottomsCount = active.count { it.category == "Bottoms" }
        val outerwearCount = active.count { it.category == "Outerwear" }
        val footwearCount = active.count { it.category == "Footwear" }
        val formalItems = active.count {
            it.formality.equals("Formal", ignoreCase = true) ||
                it.styleTags.any { t -> t.equals("Formal", ignoreCase = true) }
        }

        if (topsCount >= 3 && outerwearCount == 0 && "gap_outerwear" !in preferences.dismissedGaps) {
            insights.add(
                WardrobeGapInsight(
                    id = "gap_outerwear",
                    title = "Consider a versatile outer layer",
                    evidence = "You have $topsCount tops in your wardrobe and 0 outerwear items logged.",
                    confidence = "Medium",
                    suggestedCategory = "Outerwear"
                )
            )
        }

        if (topsCount >= 2 && bottomsCount == 0 && "gap_bottoms" !in preferences.dismissedGaps) {
            insights.add(
                WardrobeGapInsight(
                    id = "gap_bottoms",
                    title = "Add bottoms to unlock mix-and-match looks",
                    evidence = "You currently have $topsCount tops and 0 bottoms logged.",
                    confidence = "High",
                    suggestedCategory = "Bottoms"
                )
            )
        }

        if ((topsCount + bottomsCount) >= 3 && footwearCount == 0 && "gap_footwear" !in preferences.dismissedGaps) {
            insights.add(
                WardrobeGapInsight(
                    id = "gap_footwear",
                    title = "Log your everyday footwear",
                    evidence = "Adding 1–2 pairs of shoes lets Closetly complete full outfit combinations.",
                    confidence = "High",
                    suggestedCategory = "Footwear"
                )
            )
        }

        if ("Formal" in preferences.styleGoals && formalItems == 0 && "gap_formal" !in preferences.dismissedGaps) {
            insights.add(
                WardrobeGapInsight(
                    id = "gap_formal",
                    title = "Few formal pieces for your Formal style goal",
                    evidence = "Formal is in your style preferences, but 0 items are tagged Formal.",
                    confidence = "Medium",
                    suggestedCategory = "Tops"
                )
            )
        }

        return insights
    }

    /**
     * Checks if the user already owns something similar to a wishlist item before buying.
     */
    fun findSimilarWardrobeItems(
        wishlistItem: WishlistItemEntity,
        wardrobeItems: List<WardrobeItemEntity>
    ): List<WardrobeItemEntity> {
        val active = wardrobeItems.filter { !it.isArchived }
        val titleWords = wishlistItem.title.lowercase().split(" ").filter { it.length > 2 }.toSet()
        return active.filter { owned ->
            val catMatch = wishlistItem.category.isNotBlank() &&
                owned.category.equals(wishlistItem.category, ignoreCase = true)
            val colourMatch = wishlistItem.colour.isNotBlank() &&
                owned.colours.any { it.equals(wishlistItem.colour, ignoreCase = true) }
            val nameOverlap = titleWords.any { word ->
                owned.name.lowercase().contains(word) || owned.subcategory.lowercase().contains(word)
            }
            (catMatch && colourMatch) || (catMatch && nameOverlap)
        }
    }
}
