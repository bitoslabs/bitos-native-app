package space.bitos.app.player

import android.content.Context
import android.view.LayoutInflater
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import space.bitos.app.R

/**
 * Inflates a TextureView-backed [PlayerView] for Compose surfaces (pagers,
 * overlays, dialogs). Using `texture_view` prevents Android's hardware
 * `SurfaceView` Z-order bleed-through over Compose bottom sheets, stories,
 * and navigation transitions.
 */
fun createTexturePlayerView(
    context: Context,
    useController: Boolean = false,
    resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT,
    transparentShutter: Boolean = true,
): PlayerView {
    val view = LayoutInflater.from(context).inflate(R.layout.texture_player_view, null) as PlayerView
    view.useController = useController
    view.resizeMode = resizeMode
    if (transparentShutter) {
        view.setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
    }
    return view
}
