package com.zulfikar.coachapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.R

@Composable
fun BrandWordmark(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 24.dp
) {
    Image(
        painter = painterResource(
            id = if (isDarkTheme) R.drawable.logo_lasthopes_coach_dark else R.drawable.logo_lasthopes_coach
        ),
        contentDescription = "lasthopes.coach",
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height)
    )
}
