package com.jimz.jimztune.ui.components

import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.data.search.SearchSource

/** Pemisah jenis hasil: "Lagu" (rilis biasa dari YouTube Music) dan "YouTube" (video/unggahan YouTube). */
@Composable
fun SourceToggle(selected: SearchSource, onSelect: (SearchSource) -> Unit, accent: Color, textColor: Color, modifier: Modifier = Modifier) {
    Row(modifier.clip(PackCircle).background(textColor.copy(alpha = 0.08f)).padding(3.dp)) {
        listOf(SearchSource.MUSIC to "Lagu", SearchSource.YOUTUBE to "YouTube").forEach { (src, label) ->
            val on = selected == src
            Text(
                label,
                color = if (on) Color.Black else textColor.copy(alpha = 0.75f),
                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp,
                modifier = Modifier.clip(PackCircle).background(if (on) accent else Color.Transparent)
                    .clickable { onSelect(src) }.padding(horizontal = 20.dp, vertical = 7.dp)
            )
        }
    }
}
