/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.yolo

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.core.graphics.withSave
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.R as materialR
import mozilla.components.compose.base.theme.YoloTheme
import mozilla.components.support.ktx.android.content.getColorFromAttr

/** Turns every settings screen into rounded cards with tonal icon tiles. */
object YoloCards : FragmentManager.FragmentLifecycleCallbacks() {
    override fun onFragmentViewCreated(fm: FragmentManager, f: Fragment, v: View, savedInstanceState: Bundle?) {
        val list = (f as? PreferenceFragmentCompat)?.listView ?: return
        f.setDivider(null)
        val side = list.dp(SIDE_DP).toInt()
        list.updatePadding(left = side, right = side, bottom = list.dp(BOTTOM_DP).toInt())
        list.clipToPadding = false
        list.addItemDecoration(CardDecoration(list))
        list.addOnChildAttachStateChangeListener(
            object : RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(view: View) = tile(view)

                override fun onChildViewDetachedFromWindow(view: View) = Unit
            }
        )
    }

    /** Puts the icon of a row on a coloured rounded square. */
    private fun tile(row: View) {
        val icon = row.findViewById<View>(android.R.id.icon) as? ImageView ?: return
        if (icon.drawable == null || icon.background != null) return
        icon.background =
            GradientDrawable().apply {
                cornerRadius = row.dp(TILE_CORNER_DP) * YoloTheme.cornerScale
                val paints = intArrayOf(materialR.attr.colorPrimaryContainer, materialR.attr.colorTertiaryContainer, materialR.attr.colorSecondaryContainer)
                val position = (row.parent as? RecyclerView)?.getChildAdapterPosition(row) ?: 0
                setColor(row.context.getColorFromAttr(paints[position.coerceAtLeast(0) % paints.size]))
                if (!YoloTheme.material) setStroke(row.dp(LINE_DP).toInt(), row.context.getColorFromAttr(materialR.attr.colorOnSurface))
            }
        val inset = row.dp(TILE_INSET_DP).toInt()
        icon.setPadding(inset, inset, inset, inset)
        icon.imageTintList = ColorStateList.valueOf(row.context.getColorFromAttr(materialR.attr.colorOnPrimaryContainer))
    }

    private class CardDecoration(list: RecyclerView) : RecyclerView.ItemDecoration() {
        private val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = list.context.getColorFromAttr(materialR.attr.colorSurfaceContainer)
            }
        private val line =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = list.dp(LINE_DP)
                color = list.context.getColorFromAttr(materialR.attr.colorOnSurface)
            }
        private val outer = list.dp(OUTER_DP) * YoloTheme.cornerScale
        private val inner = list.dp(if (YoloTheme.material) MATERIAL_INNER_DP else INNER_DP) * YoloTheme.cornerScale
        private val gap = list.dp(GAP_DP).toInt()
        private val extra = list.dp(YoloTheme.density * DENSITY_STEP_DP).toInt()
        private val path = Path()
        private val box = RectF()

        override fun getItemOffsets(out: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
            out.bottom = gap + extra
        }

        override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
            for (i in 0 until parent.childCount) {
                val child = parent.getChildAt(i)
                val position = parent.getChildAdapterPosition(child)
                if (child.height == 0 || !parent.isRow(position)) continue
                val top = if (parent.isRow(position - 1)) inner else outer
                val bottom = if (parent.isRow(position + 1)) inner else outer
                box.set(child.left.toFloat(), child.top.toFloat(), child.right.toFloat(), child.bottom.toFloat())
                // rows of one card share the line between them
                box.bottom += extra
                if (!YoloTheme.material) {
                    if (parent.isRow(position + 1)) box.bottom += gap + line.strokeWidth / 2
                    box.inset(line.strokeWidth / 2, line.strokeWidth / 2)
                    if (parent.isRow(position - 1)) box.top -= line.strokeWidth / 2
                }
                path.rewind()
                path.addRoundRect(
                    box,
                    floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom),
                    Path.Direction.CW,
                )
                line.alpha = (child.alpha * OPAQUE).toInt()
                paint.alpha = (child.alpha * OPAQUE).toInt()
                canvas.withSave {
                    translate(child.translationX, child.translationY)
                    drawPath(path, paint)
                    if (!YoloTheme.material) drawPath(path, line)
                }
            }
        }

        /** Whether [position] holds a setting, as opposed to a group title or nothing. */
        private fun RecyclerView.isRow(position: Int): Boolean {
            val adapter = adapter as? PreferenceGroupAdapter ?: return false
            return position in 0 until adapter.itemCount && adapter.getItem(position) !is PreferenceCategory
        }
    }

    private fun View.dp(value: Float) = value * resources.displayMetrics.density

    private const val SIDE_DP = 12f
    private const val BOTTOM_DP = 24f
    private const val OUTER_DP = 24f
    private const val INNER_DP = 0f
    private const val MATERIAL_INNER_DP = 6f
    private const val LINE_DP = 2f
    private const val GAP_DP = 2f
    private const val DENSITY_STEP_DP = 4f
    private const val TILE_CORNER_DP = 14f
    private const val TILE_INSET_DP = 8f
    private const val OPAQUE = 255
}
