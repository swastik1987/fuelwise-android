package app.fuelwise.core.ui.care

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import app.fuelwise.core.designsystem.component.FwBadge
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.model.DocumentType
import app.fuelwise.core.model.ReminderKind

/** A reminder's icon on the colour of its kind, matching the expense categories: upkeep blue, paperwork brown. */
@Composable
@ReadOnlyComposable
fun reminderBadge(kind: ReminderKind): FwBadge {
    val badges = FwTheme.colors.badges
    val color = when (kind) {
        ReminderKind.Service, ReminderKind.EngineOil, ReminderKind.Tyres, ReminderKind.Coolant,
        ReminderKind.Wipers, ReminderKind.Warranty,
        -> badges.upkeep

        ReminderKind.Battery -> badges.battery

        ReminderKind.Insurance, ReminderKind.Puc, ReminderKind.Rc, ReminderKind.Fitness,
        ReminderKind.Licence,
        -> badges.paperwork

        ReminderKind.FastagLowBalance -> badges.other

        ReminderKind.Custom -> badges.insight
    }
    return FwBadge(CareLabels.reminderIcon(kind), color)
}

/** A document's icon on the colour of its kind. */
@Composable
@ReadOnlyComposable
fun documentBadge(type: DocumentType): FwBadge {
    val badges = FwTheme.colors.badges
    val color = when (type) {
        DocumentType.Rc, DocumentType.Insurance, DocumentType.Puc, DocumentType.Loan -> badges.paperwork
        DocumentType.Licence -> badges.personal
        DocumentType.Warranty, DocumentType.ServiceInvoice -> badges.upkeep
        DocumentType.Fastag, DocumentType.Other -> badges.other
    }
    return FwBadge(CareLabels.documentIcon(type), color)
}
