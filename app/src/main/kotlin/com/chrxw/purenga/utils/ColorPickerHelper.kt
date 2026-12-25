package com.chrxw.purenga.utils

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout


object ColorPickerHelper {

    private val PALETTE = intArrayOf(
        0xFFF44336.toInt(), 0xFFE91E63.toInt(), 0xFF9C27B0.toInt(), 0xFF673AB7.toInt(),
        0xFF3F51B5.toInt(), 0xFF2196F3.toInt(), 0xFF03A9F4.toInt(), 0xFF00BCD4.toInt(),
        0xFF009688.toInt(), 0xFF4CAF50.toInt(), 0xFF8BC34A.toInt(), 0xFFCDDC39.toInt(),
        0xFFFFEB3B.toInt(), 0xFFFFC107.toInt(), 0xFFFF9800.toInt(), 0xFFFF5722.toInt(),
        0xFF795548.toInt(), 0xFF9E9E9E.toInt(), 0xFF607D8B.toInt(), 0xFF000000.toInt()
    )

    fun show(context: Context, initialColor: Int = Color.WHITE, onConfirm: (Int) -> Unit) {
        val density = context.resources.displayMetrics.density
        val size = (44 * density).toInt()
        val gap = (6 * density).toInt()

        var selected = initialColor
        val swatches = mutableListOf<View>()

        fun View.paint(color: Int, isSelected: Boolean) {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
                setStroke(
                    if (isSelected) (3 * density).toInt() else (1 * density).toInt(),
                    if (isSelected) 0xFF6200EE.toInt() else 0x33000000
                )
            }
            alpha = if (isSelected) 1f else 0.8f
        }

        val grid = GridLayout(context).apply {
            columnCount = 5
            setPadding(gap * 3, gap * 3, gap * 3, gap)
        }

        PALETTE.forEach { color ->
            val swatch = View(context).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = size
                    height = size
                    setMargins(gap, gap, gap, gap)
                }
                setOnClickListener {
                    selected = color
                    swatches.forEachIndexed { i, v -> v.paint(PALETTE[i], PALETTE[i] == selected) }
                }
            }
            swatch.paint(color, color == selected)
            swatches += swatch
            grid.addView(swatch)
        }

        AlertDialog.Builder(context)
            .setTitle("选择颜色")
            .setView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(grid) })
            .setPositiveButton("确定") { _, _ -> onConfirm(selected) }
            .setNegativeButton("取消", null)
            .show()
    }
}