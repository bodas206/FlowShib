package com.zovera.tv.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.zovera.tv.data.local.PlayerPreferences
import com.zovera.tv.data.repository.YouTubeRepository
import com.zovera.tv.platform.memory.DeviceTier
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides
    @Singleton
    fun provideYouTubeRepository(
        playerPreferences: PlayerPreferences,
        deviceTier: DeviceTier,
    ): YouTubeRepository = YouTubeRepository.getInstance(playerPreferences).also { it.limitWatchCache(deviceTier.watchCacheEntries) }

    @Provides
    @Singleton
    fun provideSubscriptionRepository(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.local.SubscriptionRepository =
        com.zovera.tv.data.local.SubscriptionRepository
            .getInstance(context)

    @Provides
    @Singleton
    fun provideLikedVideosRepository(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.local.LikedVideosRepository =
        com.zovera.tv.data.local.LikedVideosRepository
            .getInstance(context)

    @Provides
    @Singleton
    fun provideViewHistory(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.local.ViewHistory =
        com.zovera.tv.data.local.ViewHistory
            .getInstance(context)

    @Provides
    @Singleton
    fun provideHomeFeedCacheRepository(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.local.HomeFeedCacheRepository =
        com.zovera.tv.data.local
            .HomeFeedCacheRepository(context)

    @Provides
    @Singleton
    fun provideMusicPlaylistRepository(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.music.PlaylistRepository =
        com.zovera.tv.data.music
            .PlaylistRepository(context)

    // VideoDownloadManager is now @Singleton @Inject — Hilt provides it automatically
    @Provides
    @Singleton
    fun providePlayerPreferences(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.local.PlayerPreferences =
        com.zovera.tv.data.local
            .PlayerPreferences(context)

    /** Transitional: the music player manager still reaches the queue store through getInstance, so this hands injected consumers the same instance. */
    @Provides
    @Singleton
    fun provideQueuePersistence(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.local.QueuePersistence =
        com.zovera.tv.data.local.QueuePersistence
            .getInstance(context)

    /**
     * Transitional: [com.zovera.tv.data.local.BackupRepository] still builds its own
     * collaborators, so it is provided here rather than injected through its constructor. One
     * instance serves the whole app.
     */
    @Provides
    @Singleton
    fun provideBackupRepository(
        @ApplicationContext context: Context,
    ): com.zovera.tv.data.local.BackupRepository =
        com.zovera.tv.data.local
            .BackupRepository(context)
}
