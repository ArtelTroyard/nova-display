// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ConfirmScreen
import net.minecraft.network.chat.CommonComponents

/**
 * Asks before a display is deleted, on vanilla's own yes / no screen. Each callback decides which
 * screen comes next: [onConfirm] after Delete, [onCancel] after Cancel or Escape.
 *
 * [linked] tells the player that only this half of a Sync Group goes.
 */
internal fun confirmDelete(linked: Boolean, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val message = if (linked) ClientMessage.UI_DELETE_CONFIRM_LINKED else ClientMessage.UI_DELETE_CONFIRM_MESSAGE
    Screens.setScreen(
        Minecraft.getInstance(),
        ConfirmScreen(
            { confirmed -> if (confirmed) onConfirm() else onCancel() },
            ClientMessage.UI_DELETE_CONFIRM_TITLE.component(),
            message.component(),
            ClientMessage.BUTTON_DELETE.component(),
            CommonComponents.GUI_CANCEL,
        ),
    )
}
