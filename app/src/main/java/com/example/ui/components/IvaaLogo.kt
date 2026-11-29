package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*

/**
 * Redesigned IVAA Architectural Brand Identity System
 * Uses the bespoke interlocking champagne-gold architectural monogram (`img_ivaa_emblem`).
 */

@Composable
fun IvaaLogoMonogram(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.img_ivaa_emblem),
        contentDescription = "IVAA Architectural Monogram",
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp)),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun IvaaLogoHorizontal(
    iconSize: Dp = 36.dp,
    showSubtitle: Boolean = false,
    textColor: Color = DeepCharcoal,
    subtitleColor: Color = ChampagneGoldDark,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = WarmIvory,
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
            modifier = Modifier.size(iconSize)
        ) {
            IvaaLogoMonogram(size = iconSize)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = "IVAA",
                fontFamily = CormorantDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                letterSpacing = 4.sp,
                color = textColor
            )
            if (showSubtitle) {
                Text(
                    text = "ARCHITECTS & INTERIORS",
                    fontFamily = JakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 8.5.sp,
                    letterSpacing = 2.sp,
                    color = subtitleColor
                )
            }
        }
    }
}

@Composable
fun IvaaLogoFull(
    monogramSize: Dp = 118.dp,
    showTagline: Boolean = true,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryText = if (darkSurface) PureWhite else DeepCharcoal
    val accentText = if (darkSurface) ChampagneGold else ChampagneGoldDark
    val subtleText = if (darkSurface) PureWhite.copy(alpha = 0.78f) else SecondaryGray
    val ruleColor = if (darkSurface) ChampagneGold.copy(alpha = 0.55f) else ChampagneGold.copy(alpha = 0.45f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WarmIvory,
            border = BorderStroke(1.5.dp, ChampagneGold.copy(alpha = 0.7f)),
            shadowElevation = if (darkSurface) 8.dp else 3.dp,
            modifier = Modifier.size(monogramSize)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                IvaaLogoMonogram(size = monogramSize - 12.dp)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "IVAA",
            fontFamily = CormorantDisplayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 38.sp,
            letterSpacing = 9.sp,
            color = primaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "ARCHITECTS & INTERIORS",
            fontFamily = JakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            letterSpacing = 3.2.sp,
            color = accentText,
            textAlign = TextAlign.Center
        )
        if (showTagline) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.width(24.dp).height(1.dp).background(ruleColor))
                Text(
                    text = "DESIGN  •  BUILD  •  MANAGE",
                    fontFamily = JakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 9.5.sp,
                    letterSpacing = 2.2.sp,
                    color = subtleText,
                    textAlign = TextAlign.Center
                )
                Box(modifier = Modifier.width(24.dp).height(1.dp).background(ruleColor))
            }
        }
    }
}

@Composable
fun IvaaLogoSquareBadge(
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(16.dp),
        color = WarmIvory,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
        shadowElevation = 2.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(6.dp)
        ) {
            IvaaLogoMonogram(size = size - 12.dp)
        }
    }
}

@Composable
fun IvaaLogoMonochrome(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val grayscale = ColorMatrix().apply { setToSaturation(0f) }
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = WarmIvory,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_ivaa_emblem),
                contentDescription = "IVAA Monochrome Emblem",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(grayscale)
            )
        }
    }
}

@Composable
fun IvaaLogoWhiteGold(
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.4.dp, ChampagneGold)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            IvaaLogoMonogram(size = size - 16.dp)
        }
    }
}
