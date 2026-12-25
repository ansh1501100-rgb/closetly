package com.closetly.app

import com.closetly.app.core.database.Converters
import com.closetly.app.core.util.ClosetlyExportPayload
import com.closetly.app.data.local.entity.OutfitEntity
import com.closetly.app.data.local.entity.OutfitWearLogEntity
import com.closetly.app.data.local.entity.RecommendationFeedbackEntity
import com.closetly.app.data.local.entity.WardrobeItemEntity
import com.closetly.app.data.local.entity.WishlistItemEntity
import com.closetly.app.data.repository.UserProfilePreferences
import com.closetly.app.domain.recommendation.OutfitRecommendationEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutfitRecommendationEngineTest {

    private fun sampleWardrobe(): List<WardrobeItemEntity> = listOf(
        WardrobeItemEntity(
            id = 1L,
            name = "Ivory Linen Shirt",
            category = "Tops",
            colours = listOf("Ivory"),
            formality = "Casual",
            styleTags = listOf("Minimal", "Casual"),
            laundryStatus = "Clean"
        ),
        WardrobeItemEntity(
            id = 2L,
            name = "Charcoal Chinos",
            category = "Bottoms",
            colours = listOf("Charcoal"),
            formality = "Casual",
            styleTags = listOf("Minimal", "Smart Casual"),
            laundryStatus = "Clean"
        ),
        WardrobeItemEntity(
            id = 3L,
            name = "Sage Trench Coat",
            category = "Outerwear",
            colours = listOf("Sage"),
            formality = "Smart Casual",
            styleTags = listOf("Minimal"),
            laundryStatus = "Clean"
        ),
        WardrobeItemEntity(
            id = 4L,
            name = "White Leather Sneakers",
            category = "Footwear",
            colours = listOf("White"),
            formality = "Casual",
            styleTags = listOf("Casual", "Minimal"),
            laundryStatus = "Clean"
        ),
        WardrobeItemEntity(
            id = 5L,
            name = "Neon Green Tee",
            category = "Tops",
            colours = listOf("Neon Green"),
            formality = "Casual",
            styleTags = listOf("Sporty"),
            laundryStatus = "Clean"
        ),
        WardrobeItemEntity(
            id = 6L,
            name = "Archived Hoodie",
            category = "Tops",
            colours = listOf("Black"),
            isArchived = true
        )
    )

    @Test
    fun generateSuggestions_excludesArchivedAndAvoidedColours() {
        val prefs = UserProfilePreferences(
            styleGoals = setOf("Minimal"),
            fitPreference = "Relaxed",
            avoidedColours = setOf("Neon Green")
        )
        val suggestions = OutfitRecommendationEngine.generateSuggestions(
            items = sampleWardrobe(),
            preferences = prefs,
            occasion = "Casual",
            weatherBand = "Cool"
        )
        assertTrue("Expected at least 1 suggestion", suggestions.isNotEmpty())
        val allIds = suggestions.flatMap { it.items }.map { it.id }.toSet()
        assertFalse("Archived item should not appear", 6L in allIds)
        assertFalse("Avoided colour item should not appear when alternatives exist", 5L in allIds)
        assertTrue("Cool weather should include outerwear", 3L in suggestions.first().items.map { it.id })
        assertTrue("Reason must be non-empty", suggestions.first().reason.isNotBlank())
    }

    @Test
    fun generateSuggestions_respectsDislikeFeedback() {
        val prefs = UserProfilePreferences(styleGoals = setOf("Minimal"))
        val initial = OutfitRecommendationEngine.generateSuggestions(
            items = sampleWardrobe(),
            preferences = prefs,
            occasion = "Casual",
            weatherBand = "Mild"
        )
        val firstSig = initial.first().signature
        val afterDislike = OutfitRecommendationEngine.generateSuggestions(
            items = sampleWardrobe(),
            preferences = prefs,
            occasion = "Casual",
            weatherBand = "Mild",
            feedbackList = listOf(
                RecommendationFeedbackEntity(signature = firstSig, action = "DISLIKE")
            )
        )
        assertFalse("Disliked signature should be filtered out", afterDislike.any { it.signature == firstSig })
    }

    @Test
    fun analyzeWardrobeGaps_detectsMissingOuterwear() {
        val items = listOf(
            WardrobeItemEntity(id = 1, name = "Tee 1", category = "Tops"),
            WardrobeItemEntity(id = 2, name = "Tee 2", category = "Tops"),
            WardrobeItemEntity(id = 3, name = "Tee 3", category = "Tops"),
            WardrobeItemEntity(id = 4, name = "Jeans", category = "Bottoms")
        )
        val gaps = OutfitRecommendationEngine.analyzeWardrobeGaps(items, UserProfilePreferences())
        assertTrue(gaps.any { it.id == "gap_outerwear" })
        assertTrue(gaps.any { it.id == "gap_footwear" })
    }

    @Test
    fun findSimilarWardrobeItems_flagsDuplicateWishlistIntent() {
        val wishlist = WishlistItemEntity(
            title = "Ivory Linen Button Shirt",
            category = "Tops",
            colour = "Ivory"
        )
        val similar = OutfitRecommendationEngine.findSimilarWardrobeItems(wishlist, sampleWardrobe())
        assertEquals(1, similar.size)
        assertEquals(1L, similar.first().id)
    }

    @Test
    fun converters_roundTripStringLists() {
        val converters = Converters()
        val input = listOf("Minimal", "Smart Casual", "Sage")
        val json = converters.fromStringList(input)
        val restored = converters.toStringList(json)
        assertEquals(input, restored)
    }

    @Test
    fun exportPayload_serializesAndDeserializesWithMoshi() {
        val payload = ClosetlyExportPayload(
            exportedAtMillis = 123456789L,
            preferences = UserProfilePreferences(
                isOnboarded = true,
                theme = "light",
                displayName = "Ansh",
                styleGoals = setOf("Minimal", "Casual"),
                favouriteColours = setOf("Ivory", "Sage")
            ),
            wardrobeItems = sampleWardrobe(),
            outfits = listOf(OutfitEntity(id = 1L, name = "Weekend", itemIds = listOf("1", "2"))),
            wearLogs = listOf(OutfitWearLogEntity(id = 1L, outfitId = 1L, outfitName = "Weekend")),
            wishlistItems = listOf(WishlistItemEntity(id = 1L, title = "Linen Blazer", targetPrice = 3500.0))
        )
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(ClosetlyExportPayload::class.java)
        val json = adapter.toJson(payload)
        val decoded = adapter.fromJson(json)
        assertNotNull(decoded)
        assertEquals("Ansh", decoded?.preferences?.displayName)
        assertEquals(6, decoded?.wardrobeItems?.size)
        assertEquals(1, decoded?.outfits?.size)
    }
}
