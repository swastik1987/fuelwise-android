package app.fuelwise.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.designsystem.theme.FwTint

/** A small coloured label saying where something stands: "Overdue" red, "Due" amber, "Valid" green. */
@Composable
fun FwTag(label: String, tint: FwTint, modifier: Modifier = Modifier) {
    Text(
        label,
        style = FwTheme.type.caption,
        color = tint.content,
        modifier = modifier
            .background(tint.container, FwTheme.radius.pill)
            .padding(horizontal = FwTheme.spacing.entryCardV, vertical = FwTheme.spacing.xxs),
    )
}
