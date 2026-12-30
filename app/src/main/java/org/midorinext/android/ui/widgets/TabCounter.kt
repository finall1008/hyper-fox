package org.midorinext.android.ui.widgets

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape

private val TabCounterShape = TeakContinuousCornerShape(6.dp)

@Composable
fun TabCounter(tabCount: Int) {
    val tint = LocalContentColor.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp)
            .border(width = 1.8.dp, color = tint, shape = TabCounterShape),
    ) {
        Text(
            text = if (tabCount > 99) ":)" else tabCount.toString(),
            fontSize = if (tabCount > 9) 10.5.sp else 11.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 14.sp,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
