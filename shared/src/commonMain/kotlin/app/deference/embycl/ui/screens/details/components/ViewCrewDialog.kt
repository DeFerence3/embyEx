package app.deference.embycl.ui.screens.details.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.deference.embycl.ui.core.components.dialog.PlayerDialog
import app.deference.embycl.ui.screens.details.model.PersonUi

@Composable
internal fun ViewCrewDialog(
    person: PersonUi,
    onDismiss: () -> Unit,
) {
    PlayerDialog(
        onDismissRequest = onDismiss
    ){
        PersonTile(
            person = person,
            index = 1,
            width = 240.dp,
        )
    }
}
