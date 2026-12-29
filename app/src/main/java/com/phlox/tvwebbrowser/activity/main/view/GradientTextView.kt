package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import com.phlox.tvwebbrowser.R

/** Заголовок с переливом от сиреневого к голубому */
class GradientTextView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : AppCompatTextView(context, attrs) {
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val textLayout = layout ?: return
        val start = textLayout.getLineLeft(0) + compoundPaddingLeft
        paint.shader = LinearGradient(start, 0f, start + textLayout.getLineWidth(0), 0f, intArrayOf(
            ContextCompat.getColor(context, R.color.look_lilac), 0xFFA9C8FF.toInt(),
            ContextCompat.getColor(context, R.color.look_sky)), null, Shader.TileMode.CLAMP)
    }
}
