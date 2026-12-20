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
/*    val tileWidth = when (LocalDeviceConfiguration.current) {
        DeviceConfiguration.MOBILE_PORTRAIT -> 240
        DeviceConfiguration.MOBILE_LANDSCAPE -> 240
        DeviceConfiguration.TABLET_PORTRAIT -> 240
        DeviceConfiguration.TABLET_LANDSCAPE -> 240
        DeviceConfiguration.DESKTOP -> 240
    }.dp*/

    PlayerDialog(
        onDismiss = onDismiss
    ){
        PersonTile(
            person = person,
            index = 1,
            width = 240.dp,
        )
    }
}
