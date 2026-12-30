package com.dreamdisplays.platform.client.ui.kit

/**
 * Shared visual constants for the Nova Display UI: colors, paddings and control sizes.
 *
 * Nova Display palette: panels and frames in Nova red (#510000), with lighter reds for hover, selection
 * and accents so white text stays readable. Retheme by Artel Troyard.
 */
object UiTheme {
    const val SCREEN_PADDING = 10
    const val PANEL_GAP = 8
    const val PANEL_PADDING_X = 10
    const val PANEL_PADDING_Y = 10
    const val ROW_GAP = 4
    const val CONTROL_BUTTON = 22
    const val ROW_H = CONTROL_BUTTON
    const val RESET_W = CONTROL_BUTTON
    const val CONTROL_W = 130
    const val PANEL_BORDER = 0xFFA82A2A.toInt()
    /** Thin dividers: the sidebar edge, section heading rules. */
    const val PANEL_BORDER_DIM = 0x80A82A2A.toInt()
    /** Fill behind a setting card's always-visible hint. */
    const val HINT_BOX_BG = 0x80000000.toInt()
    /** Footer bar fill. */
    const val FOOTER_BG = 0xA0200000.toInt()
    /** Warning lines on a setting card and the OWNER ONLY badge. */
    const val TEXT_WARNING = 0xFFFFC447.toInt()

    /** Bright yellow of the COMING SOON badge on planned-feature cards. */
    const val COMING_SOON = 0xFFFFE81F.toInt()

    /** The Nova Audio badge: green, so it stands out on the dark red and from the yellow badges. */
    const val NOVA_AUDIO = 0xFF6EF07A.toInt()

    /** The STAFF LOCKOUT badge: aqua, a color no other badge uses. */
    const val STAFF_LOCKOUT = 0xFF5CE6FF.toInt()
    const val ROW_BG = 0x40000000
    const val CARD_BG = 0x60510000
    const val CARD_BG_HOVER = 0xC0731818.toInt()
    const val CARD_BORDER_HOVER = 0xFFFFB3B3.toInt()
    const val HOVER_FILL = 0x30FFFFFF
    const val SCROLLBAR_TRACK = 0xFF2A0000.toInt()
    const val SCROLLBAR_THUMB = 0xFFA83A3A.toInt()
    const val ACTIVE_ROW_FILL = 0x40A83A3A
    const val VIDEO_BACKDROP = 0xFF000000.toInt()
    const val THUMB_DIM_SCRIM = 0x80000000.toInt()
    const val AMBIENT_SCRIM = 0x50000000
    const val PLACEHOLDER_BG = 0xFF1C1C1C.toInt()
    const val PLACEHOLDER_SHIMMER = 0x24FFFFFF
    const val AMBIENT_DEFAULT = 0xFF121212.toInt()
    const val TEXT_PRIMARY = 0xFFFFFFFF.toInt()
    const val TEXT_SECONDARY = 0xFFAAAAAA.toInt()
    const val TEXT_META = 0xFFB8B8B8.toInt()
    const val TEXT_DIM = 0xFFCCCCCC.toInt()
    const val ACCENT_NEW_TAG = 0xFFE53935.toInt()
    const val ACCENT_TWITCH_TAG = 0xFF9146FF.toInt()
    const val ACCENT_VIMEO_TAG = 0xFF17D5FF.toInt()
    const val ACCENT_KICK_TAG = 0xFF53FC18.toInt()
    const val ACCENT_BILIBILI_TAG = 0xFF00A1D6.toInt()
    const val ACCENT_CUSTOM_TAG = 0xFF2E9E7B.toInt()
    const val CUSTOM_ART_TOP = 0xFF243A34.toInt()
    const val CUSTOM_ART_BOTTOM = 0xFF16221E.toInt()
    const val OVERLAY_SCRIM = 0xC0000000.toInt()
    const val ACCENT = 0xFFE04848.toInt()

    /** Toggle switch: the track while off, while disabled, and the knob while off. */
    const val SWITCH_TRACK_OFF = 0xFF2A0C0C.toInt()
    /** A slider's empty track: lighter than the switch track, so it shows on the dark rows. */
    const val SLIDER_TRACK = 0xFF8A5252.toInt()
    const val SWITCH_TRACK_DISABLED = 0xFF4A4040.toInt()
    const val SWITCH_KNOB_OFF = 0xFFB8A8A8.toInt()

    /**
     * Opaque window fills, as in the renders and the design canvas: the screen body, the title
     * bar band, and its bottom rule. The world no longer shows through the menu.
     */
    const val WINDOW_BG = 0xFF170606.toInt()
    const val TITLE_BAR_TOP = 0xFF510000.toInt()
    const val TITLE_BAR_BOTTOM = 0xFF3A0000.toInt()
    const val TITLE_BAR_RULE = 0xFF4A1515.toInt()
    const val ACCENT_VERSION = 0xFFFF8A8A.toInt()
    const val ACCENT_UPDATE = 0xFFFFC447.toInt()
}
