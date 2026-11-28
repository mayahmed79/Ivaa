package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CormorantDisplayFamily
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JakartaSansFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray

/**
 * Consistent IVAA Brand Identity System (6 Official Variations using the generated IVAA monogram).
 */

// 1. Primary IVAA Monogram Logo
@Composable
fun IvaaLogoMonogram(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.img_ivaa_logo),
        contentDescription = "IVAA Architectural Monogram",
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp)),
        contentScale = ContentScale.Fit
    )
}

// 2. Horizontal Logo with IVAA text
@Composable
fun IvaaLogoHorizontal(
    iconSize: Dp = 36.dp,
    showSubtitle: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        IvaaLogoMonogram(size = iconSize)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = "IVAA",
                fontFamily = CormorantDisplayFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = 4.sp,
                color = DeepCharcoal
            )
            if (showSubtitle) {
                Text(
                    text = "ARCHITECTS & INTERIORS",
                    fontFamily = JakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp,
                    color = ChampagneGold
                )
            }
        }
    }
}

// 3. Full Vertical Logo with Architects & Interiors subtitle + Tagline
@Composable
fun IvaaLogoFull(
    monogramSize: Dp = 128.dp,
    showTagline: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IvaaLogoMonogram(size = monogramSize)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "IVAA",
            fontFamily = CormorantDisplayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 36.sp,
            letterSpacing = 8.sp,
            color = DeepCharcoal,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "ARCHITECTS & INTERIORS",
            fontFamily = JakartaSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 3.2.sp,
            color = ChampagneGold,
            textAlign = TextAlign.Center
        )
        if (showTagline) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(1.dp)
                    .background(HairlineBorder)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "DESIGN. BUILD. MANAGE.",
                fontFamily = JakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 10.sp,
                letterSpacing = 2.6.sp,
                color = SecondaryGray,
                textAlign = TextAlign.Center
            )
        }
    }
}

// 4. Square Android Application Icon Preview Badge
@Composable
fun IvaaLogoSquareBadge(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 2.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            IvaaLogoMonogram(size = size - 16.dp)
        }
    }
}

// 5. Monochrome Logo Variation (for official documents & minimalist headers)
@Composable
fun IvaaLogoMonochrome(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val grayscale = ColorMatrix().apply { setToSaturation(0f) }
    Image(
        painter = painterResource(id = R.drawable.img_ivaa_logo),
        contentDescription = "IVAA Monochrome Emblem",
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp)),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.colorMatrix(grayscale)
    )
}

// 6. White-Background Gold Framed Emblem
@Composable
fun IvaaLogoWhiteGold(
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.2.dp, ChampagneGold)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(10.dp)
        ) {
            IvaaLogoMonogram(size = size - 20.dp)
        }
    }
}
