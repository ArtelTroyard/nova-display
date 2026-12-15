package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.compat.minecraft.resource.identifier
import com.dreamdisplays.platform.client.compat.minecraft.resource.vanillaIdentifier
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
//?}
import net.minecraft.client.Minecraft
//? if >=1.20.2 {
import net.minecraft.client.gui.components.WidgetSprites
//?} else
/*import com.dreamdisplays.platform.client.ui.WidgetSprites
import com.dreamdisplays.platform.client.ui.blitSprite*/
//? if >=1.21.11 {
import net.minecraft.client.input.MouseButtonEvent
//? if >=26.4 {
import com.dreamdisplays.platform.client.compat.render.RenderPipelines
//?}
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines
//?}
//?}
import net.minecraft.network.chat.Component
//? if >=1.21.11 {
import net.minecraft.resources.Identifier
//?} else
/*import net.minecraft.resources.ResourceLocation as Identifier*/
//? if >=1.21.11 {
import net.minecraft.util.ARGB
//?}
import kotlin.math.min

/**
 * Vanilla-styled button with a centered mod icon.
 *
 * The icon is a per-frame lambda so stateful buttons (play / pause)
 * can swap it live.
 */
class IconButton(
    private val icon: () -> Identifier,
    private val sprites: WidgetSprites = DEFAULT_SPRITES,
    // 4 px a side: the icon sits a size smaller inside its button than before (#130).
    private val margin: Int = 4,
    /**
     * Draws only the icon, tinted Nova red, with a faint highlight on hover instead of the button
     * box: the setting cards' reset / lock glyph, as in the renders.
     */
    private val flat: Boolean = false,
    private val onPress: () -> Unit,
) : UiWidget(emptyText()) {

    constructor(icon: String, onPress: () -> Unit) :
            this(icon = { modIcon(icon) }, onPress = onPress)

    override fun handlesWholeWidgetCursor(): Boolean = false

    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        onPress()
        playDownSound(Minecraft.getInstance().soundManager)
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        onPress()
        playDownSound(Minecraft.getInstance().soundManager)
        return true
    }*/

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0) return
        if (flat) {
            if (isHovered && active) g.fill(x + 2, y + 2, x + width - 2, y + height - 2, UiTheme.HOVER_FILL)
        } else {
            //? if >=26.4 {
            val sprite = sprites.get(active, isHighlighted)
            //?} else
            /*val sprite = sprites.get(active, isHoveredOrFocused)*/
            //? if >=1.21.11 {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, ARGB.white(alpha))
            //?} else
            /*g.blitSprite(sprite, x, y, width, height)*/
        }

        val iconSide = min(width - 2 * margin, height - 2 * margin)
        val dx = x + width / 2 - iconSide / 2
        val dy = y + height / 2 - iconSide / 2
        //? if >=1.21.11 {
        val tint = when {
            !flat -> ARGB.white(alpha)
            active -> UiTheme.ACCENT
            else -> UiTheme.TEXT_SECONDARY
        }
        g.blitSprite(RenderPipelines.GUI_TEXTURED, icon(), dx, dy, iconSide, iconSide, tint)
        //?} else
        /*g.blitSprite(icon(), dx, dy, iconSide, iconSide)*/
        //? if >=1.21.11 {
        if (isHovered) {
            g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        }
        //?}
    }

    companion object {
        val DEFAULT_SPRITES = WidgetSprites(
            vanillaIdentifier("widget/button"),
            vanillaIdentifier("widget/button_disabled"),
            vanillaIdentifier("widget/button_highlighted"),
        )

        val RED_SPRITES = WidgetSprites(
            identifier(DreamDisplaysInit.ASSETS, "widgets/red_button"),
            identifier(DreamDisplaysInit.ASSETS, "widgets/red_button_disabled"),
            identifier(DreamDisplaysInit.ASSETS, "widgets/red_button_highlighted"),
        )

        fun modIcon(name: String): Identifier = identifier(DreamDisplaysInit.ASSETS, name)

        /** A setting card's borderless reset (or lock) glyph: see [flat]. */
        fun flatGlyph(icon: () -> Identifier, onPress: () -> Unit): IconButton =
            IconButton(icon = icon, margin = 6, flat = true, onPress = onPress)

        /** [flatGlyph] with the refresh (reset to default) icon. */
        fun resetGlyph(onPress: () -> Unit): IconButton = flatGlyph({ modIcon("refresh") }, onPress)
    }
}
