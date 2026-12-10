package lt.mipt.hydromap.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

fun applySystemBarInsets(root: View) {
    val l = root.paddingLeft; val t = root.paddingTop; val r = root.paddingRight; val btm = root.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        v.updatePadding(left = l + bars.left, top = t + bars.top, right = r + bars.right, bottom = btm + bars.bottom)
        insets
    }
}
