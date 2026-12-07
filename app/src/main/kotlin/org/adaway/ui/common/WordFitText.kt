package org.adaway.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Text as wide as its parent, shrunk from the size of [style] down to [minFontSize] until none of
 * its words breaks in the middle and it fits in [maxLines]. An automatic size does not avoid the
 * first: it accepts a word cut over two lines as long as the lines fit, which large fonts do to the
 * words of a narrow card. The width is known once laid out, so the text shows from the next frame on.
 */
@Composable
fun WordFitText(text: String, style: TextStyle, minFontSize: TextUnit, maxLines: Int, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    val fontSize = remember(text, style, minFontSize, width, density) {
        val words = text.split(' ').filter(String::isNotEmpty)
        var size = style.fontSize
        fun fits(): Boolean {
            val sized = style.copy(fontSize = size)
            return words.none { word -> measurer.measure(word, sized, softWrap = false, maxLines = 1).size.width > width } &&
                !measurer.measure(text, sized, maxLines = maxLines, constraints = Constraints(maxWidth = width)).didOverflowHeight
        }
        while (width > 0 && size > minFontSize && !fits()) size = (size.value - 1).sp
        size
    }
    BasicText(
        text,
        style = style.copy(fontSize = fontSize),
        maxLines = maxLines,
        modifier = modifier.fillMaxWidth().onSizeChanged { width = it.width }.alpha(if (width == 0) 0f else 1f),
    )
}
