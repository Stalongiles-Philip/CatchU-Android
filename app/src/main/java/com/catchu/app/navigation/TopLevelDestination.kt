package com.catchu.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.catchu.app.R

/** The tabs in the bottom navigation bar of the Main graph, in display order. */
enum class TopLevelDestination(val route: Any, @DrawableRes val icon: Int, @StringRes val label: Int) {
    Friends(FriendsRoute, R.drawable.ic_friends, R.string.nav_friends),
    Meetings(MeetingsRoute, R.drawable.ic_meetings, R.string.nav_meetings),
    Profile(ProfileRoute, R.drawable.ic_profile, R.string.nav_profile)
}
