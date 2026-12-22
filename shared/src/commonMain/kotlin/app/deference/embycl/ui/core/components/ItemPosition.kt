package app.deference.embycl.ui.core.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Where a card sits in a group of cards stacked with a small gap: the group's
 * outer corners are round, the corners between cards are tight.
 */
sealed class ItemPosition {
    data object Top : ItemPosition()
    data object Middle : ItemPosition()
    data object Bottom : ItemPosition()
    data object Alone : ItemPosition()

    /**
     * A getter on purpose. A stored property would be computed while each
     * object is still being constructed, before `when` can match it, and
     * would throw [NoWhenBranchMatchedException].
     */
    val shape: Shape
        get() = when (this) {
            Top -> TopShape
            Middle -> MiddleShape
            Bottom -> BottomShape
            Alone -> AloneShape
        }

    companion object {
        /** The position of item [index] in a group whose last item is at [lastIndex]. */
        fun of(
            index: Int,
            lastIndex: Int,
        ): ItemPosition = when {
            lastIndex == 0 -> Alone
            index == 0 -> Top
            index == lastIndex -> Bottom
            else -> Middle
        }
    }
}

private val OuterCorner = 24.dp
private val InnerCorner = 4.dp

private val TopShape = RoundedCornerShape(
    topStart = OuterCorner,
    topEnd = OuterCorner,
    bottomStart = InnerCorner,
    bottomEnd = InnerCorner,
)

private val MiddleShape = RoundedCornerShape(size = InnerCorner)

private val BottomShape = RoundedCornerShape(
    topStart = InnerCorner,
    topEnd = InnerCorner,
    bottomStart = OuterCorner,
    bottomEnd = OuterCorner,
)

private val AloneShape = RoundedCornerShape(size = OuterCorner)
