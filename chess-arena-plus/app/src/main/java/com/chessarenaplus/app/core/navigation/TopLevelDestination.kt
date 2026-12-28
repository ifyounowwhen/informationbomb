package com.chessarenaplus.app.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.chessarenaplus.app.R

enum class TopLevelDestination(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    HOME("home", R.string.nav_home, R.drawable.ic_nav_home),
    PLAY("play", R.string.nav_play, R.drawable.ic_nav_play),
    TRAINING("training", R.string.nav_training, R.drawable.ic_nav_training),
    LEADERBOARD("leaderboard", R.string.nav_leaderboard, R.drawable.ic_nav_leaderboard),
    PROFILE("profile", R.string.nav_profile, R.drawable.ic_nav_profile),
}
