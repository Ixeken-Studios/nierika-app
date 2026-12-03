package com.ixeken.nierika.feature.editor.model

import androidx.annotation.DrawableRes
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons

/**
 * Representa las categorias principales de edicion mostradas en la barra unificada del editor.
 */
enum class EditorTool(@param:DrawableRes val icon: Int, val titleResId: Int) {
    EDIT(NierikaIcons.MovieEdit, R.string.editor_tool_edit),
    CROP(NierikaIcons.Crop, R.string.editor_tool_crop),
    ADJUST(NierikaIcons.Tune, R.string.editor_tool_adjust),
    CANVAS(NierikaIcons.AspectRatio, R.string.editor_tool_canvas),
    MARKUP(NierikaIcons.Draw, R.string.editor_tool_markup)
}

/**
 * Sub-herramientas temporales y de audio agrupadas dentro de la pestana Edit de video.
 */
enum class EditVideoSubTool(@param:DrawableRes val icon: Int, val titleResId: Int) {
    TRIM(NierikaIcons.ContentCut, R.string.video_tool_trim),
    AUDIO(NierikaIcons.VolumeUp, R.string.video_tool_audio),
    SPEED(NierikaIcons.Speed, R.string.video_cd_speed)
}
