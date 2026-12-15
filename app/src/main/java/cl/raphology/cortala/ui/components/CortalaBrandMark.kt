package cl.raphology.cortala.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import cl.raphology.cortala.R

/**
 * Insignia oficial de ¡Córtala Po! (El Manotazo) reutilizada en Inicio y Acerca de.
 */
@Composable
fun CortalaBrandMark(
    modifier: Modifier = Modifier,
    isProtected: Boolean = true
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(percent = 24))
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_brand_cortala_po),
            contentDescription = if (isProtected) "¡Córtala Po! activo" else "¡Córtala Po!",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
