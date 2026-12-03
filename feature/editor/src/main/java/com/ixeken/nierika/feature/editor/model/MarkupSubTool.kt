package com.ixeken.nierika.feature.editor.model

import androidx.annotation.DrawableRes
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons

/**
 * Subherramientas disponibles dentro de la suite unificada de Marcado / Markup.
 */
enum class MarkupSubTool(@param:DrawableRes val icon: Int, val titleResId: Int) {
    DRAW(NierikaIcons.Gesture, R.string.editor_tool_draw),
    TEXT(NierikaIcons.Title, R.string.editor_tool_text)
}
