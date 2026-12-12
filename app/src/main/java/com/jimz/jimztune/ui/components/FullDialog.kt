package com.jimz.jimztune.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Dialog layar penuh yang aman dari bilah sistem. Inset dibaca dari jendela aplikasi (di luar Dialog, karena di dalam
 * Dialog inset sering terbaca nol) lalu diberikan ke isi sebagai PaddingValues, ditambah napas bawah supaya tombol
 * paling bawah tidak pernah menempel/tertutup navbar HP.
 */
@Composable
fun FullDialog(onClose: () -> Unit, extraBottom: Dp = 30.dp, content: @Composable (PaddingValues) -> Unit) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottom = (if (nav < 24.dp) 24.dp else nav) + extraBottom
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false)
    ) {
        ImmersiveEffect()
        content(PaddingValues(top = top, bottom = bottom))
    }
}
