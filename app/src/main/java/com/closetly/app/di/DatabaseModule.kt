package com.closetly.app.di

import android.content.Context
import androidx.room.Room
import com.closetly.app.core.database.ClosetlyDatabase
import com.closetly.app.data.local.dao.OutfitDao
import com.closetly.app.data.local.dao.OutfitWearLogDao
import com.closetly.app.data.local.dao.PlannedOutfitDao
import com.closetly.app.data.local.dao.RecommendationFeedbackDao
import com.closetly.app.data.local.dao.WardrobeItemDao
import com.closetly.app.data.local.dao.WishlistItemDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ClosetlyDatabase {
        return Room.databaseBuilder(
            context,
            ClosetlyDatabase::class.java,
            "closetly_db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideWardrobeItemDao(db: ClosetlyDatabase): WardrobeItemDao = db.wardrobeItemDao()

    @Provides
    fun provideOutfitDao(db: ClosetlyDatabase): OutfitDao = db.outfitDao()

    @Provides
    fun provideOutfitWearLogDao(db: ClosetlyDatabase): OutfitWearLogDao = db.outfitWearLogDao()

    @Provides
    fun providePlannedOutfitDao(db: ClosetlyDatabase): PlannedOutfitDao = db.plannedOutfitDao()

    @Provides
    fun provideWishlistItemDao(db: ClosetlyDatabase): WishlistItemDao = db.wishlistItemDao()

    @Provides
    fun provideRecommendationFeedbackDao(db: ClosetlyDatabase): RecommendationFeedbackDao =
        db.recommendationFeedbackDao()
}
