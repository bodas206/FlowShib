package com.zovera.tv.ui.screens.settings.appearance.player

import dagger.hilt.android.lifecycle.HiltViewModel
import com.zovera.tv.data.local.CoverShape
import com.zovera.tv.data.local.DEFAULT_FULLSCREEN_SEEKBAR_PADDING_DP
import com.zovera.tv.data.local.DEFAULT_PORTRAIT_SEEKBAR_PADDING_DP
import com.zovera.tv.data.local.DefaultCoverShapes
import com.zovera.tv.data.local.DefaultMiniBarButtons
import com.zovera.tv.data.local.FullscreenSidePanelWidth
import com.zovera.tv.data.local.GestureOverlayStyle
import com.zovera.tv.data.local.IdleProgressBar
import com.zovera.tv.data.local.ImmersiveArtworkLook
import com.zovera.tv.data.local.LYRICS_ALIGN_CENTER
import com.zovera.tv.data.local.LyricsAnimationStyle
import com.zovera.tv.data.local.LyricsBackdrop
import com.zovera.tv.data.local.LyricsBackgroundStyle
import com.zovera.tv.data.local.LyricsGlow
import com.zovera.tv.data.local.MiniBarBackground
import com.zovera.tv.data.local.MiniBarButton
import com.zovera.tv.data.local.MiniBarProgress
import com.zovera.tv.data.local.MiniBarSwipeAction
import com.zovera.tv.data.local.MiniCoverMotion
import com.zovera.tv.data.local.MiniCoverShape
import com.zovera.tv.data.local.MiniCoverTap
import com.zovera.tv.data.local.MiniLongPress
import com.zovera.tv.data.local.MusicButtonStyle
import com.zovera.tv.data.local.MusicCoverTap
import com.zovera.tv.data.local.MusicPlainControlColors
import com.zovera.tv.data.local.MusicPlayerBackgroundStyle
import com.zovera.tv.data.local.PlayerOverlayPreferences
import com.zovera.tv.data.local.PlayerPreferences
import com.zovera.tv.data.local.PlayerRowButton
import com.zovera.tv.data.local.QueueSwipeAction
import com.zovera.tv.data.local.ScrubPreviewStyle
import com.zovera.tv.data.local.SeekbarPaddingMode
import com.zovera.tv.data.local.ShortsPlayerUiMode
import com.zovera.tv.data.local.SliderStyle
import com.zovera.tv.data.local.defaultPlayerRowButtons
import com.zovera.tv.data.music.artwork.ArtworkLoopQuality
import com.zovera.tv.data.music.artwork.ArtworkSource
import com.zovera.tv.ui.screens.settings.SettingsViewModel
import javax.inject.Inject

@HiltViewModel
class PlayerAppearanceViewModel
    @Inject
    constructor(
        private val preferences: PlayerPreferences,
    ) : SettingsViewModel() {
        private val overlayDefaults = PlayerOverlayPreferences()

        val sliderStyle = preferences.sliderStyle.asState(SliderStyle.COMPACT)
        val portraitSeekbarMode = preferences.portraitSeekbarPaddingMode.asState(SeekbarPaddingMode.FULL_WIDTH)
        val portraitSeekbarCustom = preferences.portraitSeekbarCustomPaddingDp.asState(DEFAULT_PORTRAIT_SEEKBAR_PADDING_DP)
        val fullscreenSeekbarMode = preferences.fullscreenSeekbarPaddingMode.asState(SeekbarPaddingMode.DEFAULT)
        val fullscreenSeekbarCustom = preferences.fullscreenSeekbarCustomPaddingDp.asState(DEFAULT_FULLSCREEN_SEEKBAR_PADDING_DP)
        val idleProgressBar = preferences.idleProgressBar.asState(overlayDefaults.idleProgressBar)
        val scrubPreview = preferences.scrubPreviewStyle.asState(overlayDefaults.scrubPreviewStyle)
        val frameStepButtons = preferences.frameStepButtonsEnabled.asState(overlayDefaults.frameStepButtonsEnabled)
        val musicBackground = preferences.musicPlayerBackgroundStyle.asState(MusicPlayerBackgroundStyle.BLUR_GRADIENT)
        val hideMusicArtwork = preferences.hideMusicPlayerArtwork.asState(false)
        val followLightTheme = preferences.musicPlayerFollowLightTheme.asState(false)
        val lyricsOnCover = preferences.immersiveLyricsOnCover.asState(false)
        val lyricsBackdrop = preferences.musicLyricsBackdrop.asState(LyricsBackdrop.HIDE_ART)
        val immersiveLook = preferences.immersiveArtworkLook.asState(ImmersiveArtworkLook.FILL)
        val immersiveFullArtwork = preferences.immersiveFullArtwork.asState(false)
        val lyricLine = preferences.musicPlayerLyricLine.asState(false)
        val hideTitle = preferences.musicPlayerHideTitle.asState(false)
        val musicCoverTap = preferences.musicCoverTap.asState(MusicCoverTap.FULLSCREEN)
        val musicButtonStyle = preferences.musicButtonStyle.asState(MusicButtonStyle.MODERN)
        val artworkControlColors = preferences.musicArtworkControlColors.asState(true)
        val animatedArtwork = preferences.animatedArtwork.asState(false)
        val animatedArtworkWifiOnly = preferences.animatedArtworkWifiOnly.asState(true)
        val animatedArtworkQuality = preferences.animatedArtworkQuality.asState(ArtworkLoopQuality.AUTO)
        val animatedArtworkSource = preferences.animatedArtworkSource.asState(ArtworkSource.APPLE_MUSIC)
        val animatedArtworkCanvasFirst = preferences.animatedArtworkCanvasFirst.asState(false)
        val animatedArtworkMusicVideo = preferences.animatedArtworkMusicVideo.asState(false)
        val plainControlColors = preferences.musicPlainControlColors.asState(MusicPlainControlColors.MONOCHROME)
        val playerButtons = preferences.musicPlayerButtons.asState(defaultPlayerRowButtons(sleepTimerButton = false))
        val miniCoverShape = preferences.miniCoverShape.asState(MiniCoverShape.MORPHING)
        val miniCoverMotion = preferences.miniCoverMotion.asState(MiniCoverMotion.ON_PLAY)
        val miniCoverShapes = preferences.miniCoverShapes.asState(DefaultCoverShapes)
        val miniCoverPausedShape = preferences.miniCoverPausedShape.asState(CoverShape.CIRCLE)
        val miniBarProgress = preferences.miniBarProgress.asState(MiniBarProgress.NONE)
        val miniCoverRing = preferences.miniCoverRing.asState(true)
        val miniBarButtons = preferences.miniBarButtons.asState(DefaultMiniBarButtons)
        val miniCoverTap = preferences.miniCoverTap.asState(MiniCoverTap.OPEN)
        val miniLongPress = preferences.miniLongPress.asState(MiniLongPress.NOTHING)
        val miniBarBackground = preferences.miniBarBackground.asState(MiniBarBackground.TINTED)
        val lyricsAnimationStyle = preferences.lyricsAnimationStyle.asState(LyricsAnimationStyle.CADENCE)
        val lyricsGlow = preferences.lyricsGlow.asState(LyricsGlow.NORMAL)
        val lyricsBlurOtherLines = preferences.lyricsBlurOtherLines.asState(true)
        val lyricsBackground = preferences.lyricsBackground.asState(LyricsBackgroundStyle.SOLID)
        val lyricsTextAlign = preferences.lyricsTextAlign.asState(LYRICS_ALIGN_CENTER)
        val splitTransport = preferences.musicSplitTransport.asState(true)
        val classicPlainPlay = preferences.musicClassicPlainPlay.asState(false)
        val adaptivePlayerSize = preferences.adaptivePlayerSizeEnabled.asState(true)
        val playerScrollAway = preferences.playerScrollAwayEnabled.asState(false)
        val ambientMode = preferences.videoAmbientModeEnabled.asState(false)
        val ambientGlow = preferences.videoAmbientGlowEnabled.asState(false)
        val immersiveGlow = preferences.videoAmbientImmersiveEnabled.asState(false)
        val immersiveScrollDim = preferences.videoAmbientImmersiveScrollDim.asState(true)
        val glowInBatterySaver = preferences.videoAmbientGlowInBatterySaver.asState(false)
        val ambientResponsive = preferences.videoAmbientResponsive.asState(false)
        val videoArtworkColors = preferences.videoArtworkColors.asState(true)
        val groupedQualitySelector = preferences.groupedQualitySelectorEnabled.asState(false)
        val paidPromotionLabel = preferences.paidPromotionLabel.asState(false)
        val gestureOverlay = preferences.gestureOverlayStyle.asState(GestureOverlayStyle.CIRCULAR)
        val fullscreenSidePanelWidth = preferences.fullscreenSidePanelWidth.asState(FullscreenSidePanelWidth.DEFAULT)
        val fullscreenZoomToFill = preferences.fullscreenZoomToFill.asState(false)
        val shortsUiMode = preferences.shortsPlayerUiMode.asState(ShortsPlayerUiMode.DEFAULT)
        val miniPlayerScale = preferences.miniPlayerScale.asState(MiniPlayerSize.NORMAL.scale)
        val miniPlayerSkip = preferences.miniPlayerShowSkipControls.asState(false)
        val miniPlayerNextPrev = preferences.miniPlayerShowNextPrevControls.asState(false)
        val miniBarSwipeLeft = preferences.miniBarSwipeLeftAction.asState(MiniBarSwipeAction.CLOSE)
        val miniBarSwipeRight = preferences.miniBarSwipeRightAction.asState(MiniBarSwipeAction.CLOSE)
        val queueSwipeLeft = preferences.queueSwipeLeftAction.asState(QueueSwipeAction.PLAY_NEXT)
        val queueSwipeRight = preferences.queueSwipeRightAction.asState(QueueSwipeAction.REMOVE)

        fun setSliderStyle(value: SliderStyle) = write { preferences.setSliderStyle(value) }

        fun setPortraitSeekbarMode(value: SeekbarPaddingMode) = write { preferences.setPortraitSeekbarPaddingMode(value) }

        fun setPortraitSeekbarCustom(value: Int) = write { preferences.setPortraitSeekbarCustomPaddingDp(value) }

        fun setFullscreenSeekbarMode(value: SeekbarPaddingMode) = write { preferences.setFullscreenSeekbarPaddingMode(value) }

        fun setFullscreenSeekbarCustom(value: Int) = write { preferences.setFullscreenSeekbarCustomPaddingDp(value) }

        fun setIdleProgressBar(value: IdleProgressBar) = write { preferences.setIdleProgressBar(value) }

        fun setScrubPreview(value: ScrubPreviewStyle) = write { preferences.setScrubPreviewStyle(value) }

        fun setFrameStepButtons(value: Boolean) = write { preferences.setFrameStepButtonsEnabled(value) }

        fun setMusicBackground(value: MusicPlayerBackgroundStyle) = write { preferences.setMusicPlayerBackgroundStyle(value) }

        fun setHideMusicArtwork(value: Boolean) = write { preferences.setHideMusicPlayerArtwork(value) }

        fun setFollowLightTheme(value: Boolean) = write { preferences.setMusicPlayerFollowLightTheme(value) }

        fun setLyricsOnCover(value: Boolean) = write { preferences.setImmersiveLyricsOnCover(value) }

        fun setLyricsBackdrop(value: LyricsBackdrop) = write { preferences.setMusicLyricsBackdrop(value) }

        fun setImmersiveLook(value: ImmersiveArtworkLook) = write { preferences.setImmersiveArtworkLook(value) }

        fun setImmersiveFullArtwork(value: Boolean) = write { preferences.setImmersiveFullArtwork(value) }

        fun setLyricLine(value: Boolean) = write { preferences.setMusicPlayerLyricLine(value) }

        fun setHideTitle(value: Boolean) = write { preferences.setMusicPlayerHideTitle(value) }

        fun setMusicCoverTap(value: MusicCoverTap) = write { preferences.setMusicCoverTap(value) }

        fun setMusicButtonStyle(value: MusicButtonStyle) = write { preferences.setMusicButtonStyle(value) }

        fun setArtworkControlColors(value: Boolean) = write { preferences.setMusicArtworkControlColors(value) }

        fun setAnimatedArtwork(value: Boolean) = write { preferences.setAnimatedArtwork(value) }

        fun setAnimatedArtworkWifiOnly(value: Boolean) = write { preferences.setAnimatedArtworkWifiOnly(value) }

        fun setAnimatedArtworkMusicVideo(value: Boolean) = write { preferences.setAnimatedArtworkMusicVideo(value) }

        fun setAnimatedArtworkQuality(value: ArtworkLoopQuality) = write { preferences.setAnimatedArtworkQuality(value) }

        fun setAnimatedArtworkSource(value: ArtworkSource) = write { preferences.setAnimatedArtworkSource(value) }

        fun setAnimatedArtworkCanvasFirst(value: Boolean) = write { preferences.setAnimatedArtworkCanvasFirst(value) }

        fun setPlainControlColors(value: MusicPlainControlColors) = write { preferences.setMusicPlainControlColors(value) }

        fun setPlayerButtons(value: List<PlayerRowButton>) = write { preferences.setMusicPlayerButtons(value) }

        fun setMiniCoverShape(value: MiniCoverShape) = write { preferences.setMiniCoverShape(value) }

        fun setMiniCoverMotion(value: MiniCoverMotion) = write { preferences.setMiniCoverMotion(value) }

        /** Adds or removes [shape]; the last one left can't be removed. */
        fun toggleMiniCoverShape(shape: CoverShape) =
            write {
                val current = miniCoverShapes.value
                val next = if (shape in current) current - shape else current + shape
                if (next.isNotEmpty()) preferences.setMiniCoverShapes(next)
            }

        fun setMiniCoverPausedShape(shape: CoverShape?) = write { preferences.setMiniCoverPausedShape(shape) }

        fun setMiniBarProgress(value: MiniBarProgress) = write { preferences.setMiniBarProgress(value) }

        fun setMiniCoverRing(value: Boolean) = write { preferences.setMiniCoverRing(value) }

        fun setMiniBarButtons(value: List<MiniBarButton>) = write { preferences.setMiniBarButtons(value) }

        fun setMiniCoverTap(value: MiniCoverTap) = write { preferences.setMiniCoverTap(value) }

        fun setMiniLongPress(value: MiniLongPress) = write { preferences.setMiniLongPress(value) }

        fun setMiniBarBackground(value: MiniBarBackground) = write { preferences.setMiniBarBackground(value) }

        fun setLyricsAnimationStyle(value: LyricsAnimationStyle) = write { preferences.setLyricsAnimationStyle(value) }

        fun setLyricsGlow(value: LyricsGlow) = write { preferences.setLyricsGlow(value) }

        fun setLyricsBlurOtherLines(value: Boolean) = write { preferences.setLyricsBlurOtherLines(value) }

        fun setLyricsBackground(value: LyricsBackgroundStyle) = write { preferences.setLyricsBackground(value) }

        fun setLyricsTextAlign(value: String) = write { preferences.setLyricsTextAlign(value) }

        fun setSplitTransport(value: Boolean) = write { preferences.setMusicSplitTransport(value) }

        fun setClassicPlainPlay(value: Boolean) = write { preferences.setMusicClassicPlainPlay(value) }

        fun setAdaptivePlayerSize(value: Boolean) = write { preferences.setAdaptivePlayerSizeEnabled(value) }

        fun setPlayerScrollAway(value: Boolean) = write { preferences.setPlayerScrollAwayEnabled(value) }

        fun setAmbientMode(value: Boolean) = write { preferences.setVideoAmbientModeEnabled(value) }

        fun setAmbientGlow(value: Boolean) = write { preferences.setVideoAmbientGlowEnabled(value) }

        fun setImmersiveGlow(value: Boolean) = write { preferences.setVideoAmbientImmersiveEnabled(value) }

        fun setImmersiveScrollDim(value: Boolean) = write { preferences.setVideoAmbientImmersiveScrollDim(value) }

        fun setGlowInBatterySaver(value: Boolean) = write { preferences.setVideoAmbientGlowInBatterySaver(value) }

        fun setAmbientResponsive(value: Boolean) = write { preferences.setVideoAmbientResponsive(value) }

        fun setVideoArtworkColors(value: Boolean) = write { preferences.setVideoArtworkColors(value) }

        fun setGroupedQualitySelector(value: Boolean) = write { preferences.setGroupedQualitySelectorEnabled(value) }

        fun setPaidPromotionLabel(value: Boolean) = write { preferences.setPaidPromotionLabel(value) }

        fun setGestureOverlay(value: GestureOverlayStyle) = write { preferences.setGestureOverlayStyle(value) }

        fun setFullscreenSidePanelWidth(value: FullscreenSidePanelWidth) = write { preferences.setFullscreenSidePanelWidth(value) }

        fun setFullscreenZoomToFill(value: Boolean) = write { preferences.setFullscreenZoomToFill(value) }

        fun setShortsUiMode(value: ShortsPlayerUiMode) = write { preferences.setShortsPlayerUiMode(value) }

        fun setMiniPlayerSize(value: MiniPlayerSize) = write { preferences.setMiniPlayerScale(value.scale) }

        fun setMiniPlayerSkip(value: Boolean) = write { preferences.setMiniPlayerShowSkipControls(value) }

        fun setMiniPlayerNextPrev(value: Boolean) = write { preferences.setMiniPlayerShowNextPrevControls(value) }

        fun setMiniBarSwipeLeft(value: MiniBarSwipeAction) = write { preferences.setMiniBarSwipeLeftAction(value) }

        fun setMiniBarSwipeRight(value: MiniBarSwipeAction) = write { preferences.setMiniBarSwipeRightAction(value) }

        fun setQueueSwipeLeft(value: QueueSwipeAction) = write { preferences.setQueueSwipeLeftAction(value) }

        fun setQueueSwipeRight(value: QueueSwipeAction) = write { preferences.setQueueSwipeRightAction(value) }
    }

/** The three mini player sizes the setting offers, stored as the player's scale factor. */
enum class MiniPlayerSize(
    val scale: Float,
) {
    SMALL(0.35f),
    NORMAL(0.45f),
    LARGE(0.55f),
    ;

    companion object {
        fun nearest(scale: Float): MiniPlayerSize = entries.minBy { kotlin.math.abs(it.scale - scale) }
    }
}
