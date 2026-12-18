package com.zovera.tv.ui

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.zovera.tv.ui.components.layout.navigation.MediaNavigator
import com.zovera.tv.ui.screens.post.POST_ROUTE_ARG
import com.zovera.tv.ui.screens.post.PostScreen
import com.zovera.tv.utils.YouTubeLink

internal const val POST_ROUTE_PATTERN = "post/{$POST_ROUTE_ARG}"

internal fun communityPostRoute(postId: String): String = "post/${Uri.encode(postId)}"

/** A community post opened on its own, from a `/post/` link. */
internal fun NavGraphBuilder.postRoutes(
    navController: NavHostController,
    mediaNavigator: MediaNavigator,
) {
    page(POST_ROUTE_PATTERN, arguments = listOf(navArgument(POST_ROUTE_ARG) { type = NavType.StringType })) {
        PostScreen(
            onBack = { navController.popBackStack() },
            onVideoClick = { video -> mediaNavigator.openLink(YouTubeLink.Video(video.id, isMusic = false)) },
            onChannelClick = mediaNavigator::openChannel,
        )
    }
}
