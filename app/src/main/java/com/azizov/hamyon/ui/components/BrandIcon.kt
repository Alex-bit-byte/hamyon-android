package com.azizov.hamyon.ui.components

import com.azizov.hamyon.ui.theme.HamyonTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R

/** Значок приложения как картинка (светлая и тёмная версии), со скруглением как у значка (reference/ios-design/HamyonMark.swift, BrandIcon). */
@Composable
fun BrandIcon(size: Dp, modifier: Modifier = Modifier, shadow: Boolean = true) {
    val shape = RoundedCornerShape(size * 0.225f)
    Image(
        painterResource(if (HamyonTheme.colors.dark) R.drawable.brand_icon_dark else R.drawable.brand_icon), contentDescription = null,
        modifier = modifier.size(size).shadow(if (shadow) size * 0.08f else 0.dp, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f)).clip(shape),
    )
}
