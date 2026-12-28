package id.nido.downloader.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object NidoSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val touchTarget = 48.dp
    val primaryButtonHeight = 56.dp
    val maxContentWidth = 640.dp
}

object NidoMotion {
    const val feedbackMs = 100
    const val enterMs = 250
    const val exitMs = 150
}

val NidoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val NidoPillShape = RoundedCornerShape(999.dp)
val NidoSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
