package br.com.shortstopfree.core

/** Um app monitorado. wholeApp = o app inteiro é um feed de vídeos curtos. */
enum class Target(
    val label: String,
    val packages: List<String>,
    val wholeApp: Boolean,
    val viewIds: List<String> = emptyList(),
) {
    INSTAGRAM(
        "Instagram Reels",
        listOf("com.instagram.android"),
        false,
        listOf("clips_viewer_view_pager", "clips_video_container"),
    ),
    YOUTUBE(
        "YouTube Shorts",
        listOf("com.google.android.youtube"),
        false,
        listOf("reel_recycler", "reel_player_page_container"),
    ),
    TIKTOK(
        "TikTok",
        listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go"),
        true,
    ),
    FACEBOOK("Facebook Reels (experimental)", listOf("com.facebook.katana"), false),
    KWAI("Kwai", listOf("com.kwai.video"), true);

    companion object {
        fun fromPackage(pkg: String): Target? = entries.firstOrNull { pkg in it.packages }
    }
}
