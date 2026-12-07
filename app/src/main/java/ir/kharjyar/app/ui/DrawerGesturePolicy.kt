package ir.kharjyar.app.ui

/** Only an immersive check disables the drawer's swipe; other screens keep normal gestures. */
internal fun drawerGesturesEnabled(route: String?, checkImmersive: Boolean): Boolean =
    !checkImmersive || (route != "checks" && route != "checks/{checkId}")
