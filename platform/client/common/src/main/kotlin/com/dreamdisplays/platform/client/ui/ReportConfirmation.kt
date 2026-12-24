// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ConfirmScreen
import net.minecraft.network.chat.CommonComponents

/**
 * Asks before a display is reported and says who gets the report, on vanilla's own yes / no
 * screen. Each callback decides which screen comes next: [onConfirm] after Report, [onCancel]
 * after Cancel or Escape.
 */
internal fun confirmReport(onCancel: () -> Unit, onConfirm: () -> Unit) {
    Screens.setScreen(
        Minecraft.getInstance(),
        ConfirmScreen(
            { confirmed -> if (confirmed) onConfirm() else onCancel() },
            ClientMessage.UI_REPORT_CONFIRM_TITLE.component(),
            ClientMessage.UI_REPORT_CONFIRM_MESSAGE.component(),
            ClientMessage.BUTTON_REPORT.component(),
            CommonComponents.GUI_CANCEL,
        ),
    )
}
