package com.zovera.tv.player.stream

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.zovera.tv.data.local.VideoQuality
import com.zovera.tv.innertube.models.response.PlayerResponse
import com.zovera.tv.player.quality.VideoDecoderSupport
import com.zovera.tv.player.stream.model.AudioStream
import com.zovera.tv.player.stream.model.VideoStream

object MergedPlaybackAssembly {
    /**
     * Re-picks the streams for [quality] from a result that is already on screen, over the InnerTube
     * formats the screen kept from the load.
     */
    @OptIn(UnstableApi::class)
    fun selectQualityStreams(
        innerTubeVideoFormats: List<PlayerResponse.StreamingData.Format>,
        innerTubeAudioFormats: List<PlayerResponse.StreamingData.Format>,
        quality: VideoQuality,
        preferredAudioLanguage: String,
        preferredCodecKey: String,
    ): Pair<VideoStream?, AudioStream?> {
        val innerTubeVideoStreams = InnerTubeStreamBridge.convertVideoFormats(innerTubeVideoFormats)
        val innerTubeAudioStreams = InnerTubeStreamBridge.convertAudioFormats(innerTubeAudioFormats)
        return ServicePlaybackStreamSelector.selectStreams(
            videoCandidates = innerTubeVideoStreams,
            audioCandidatesAll = innerTubeAudioStreams,
            preferredQuality = quality,
            preferredAudioLanguage = preferredAudioLanguage,
            preferredCodecKey = preferredCodecKey,
            offered = VideoDecoderSupport::offers,
        )
    }
}
