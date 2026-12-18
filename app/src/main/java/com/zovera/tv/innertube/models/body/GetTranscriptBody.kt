package com.zovera.tv.innertube.models.body

import com.zovera.tv.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class GetTranscriptBody(
    val context: Context,
    val params: String,
)
