package com.zovera.tv.innertube.models.body

import com.zovera.tv.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class ResolveUrlBody(
    val context: Context,
    val url: String,
)
