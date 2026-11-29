package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.IvaaLogoMonogram
import com.example.ui.theme.*
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val eyebrow: String,
    val title: String,
    val description: String,
    @DrawableRes val imageRes: Int
)

private val ivaaOnboardingSlides = listOf(
    OnboardingSlide(
        eyebrow = "IVAA ARCHITECTS & INTERIORS",
        title = "Welcome to IVAA",
        description = "Luxury architecture and thoughtfully designed spaces where timeless proportion meets modern living.",
        imageRes = R.drawable.img_onboard_welcome
    ),
    OnboardingSlide(
        eyebrow = "ARCHITECTURAL EXCELLENCE",
        title = "Architecture",
        description = "Bespoke residential villas, urban penthouses, and iconic commercial spaces sculpted around natural light.",
        imageRes = R.drawable.img_portfolio_villa
    ),
    OnboardingSlide(
        eyebrow = "CURATED LIVING SPACES",
        title = "Interior Design",
        description = "Luxury living rooms, serene master bedrooms, Calacatta kitchens, and refined modern interiors crafted in natural stone and oak.",
        imageRes = R.drawable.img_portfolio_interior
    ),
    OnboardingSlide(
        eyebrow = "END-TO-END EXECUTION",
        title = "Construction & Renovation",
        description = "Complete civil construction, luxury remodeling, and transparent turnkey project management delivered under one roof.",
        imageRes = R.drawable.img_onboard_construction
    ),
    OnboardingSlide(
        eyebrow = "DESIGN • BUILD • MANAGE",
        title = "Let's Build Your Dream",
        description = "Explore our architectural services, book a private studio consultation, and follow your dream space from concept to handover.",
        imageRes = R.drawable.img_portfolio_commercial
    )
)

@Composable
fun IvaaOnboardingSlidesScreen(
    onFinished: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { ivaaOnboardingSlides.size })
    val scope = rememberCoroutineScope()
    val isLastSlide = pagerState.currentPage == ivaaOnboardingSlides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCharcoal)
    ) {
        // Full-bleed swipeable architectural photography pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val slide = ivaaOnboardingSlides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = slide.imageRes),
                    contentDescription = slide.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Refined top vignette for logo/skip legibility + warm deep bottom editorial gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x8C171614),
                                0.28f to Color(0x14171614),
                                0.56f to Color(0x88171614),
                                0.80f to Color(0xE8171614),
                                1.0f to Color(0xFA141311)
                            )
                        )
                )
            }
        }

        // Top Bar: Brand pill + Skip action (hidden on final slide)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = PureWhite.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IvaaLogoMonogram(size = 22.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "IVAA",
                        fontFamily = CormorantDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 3.sp,
                        color = DeepCharcoal
                    )
                }
            }

            if (!isLastSlide) {
                Surface(
                    onClick = onFinished,
                    shape = RoundedCornerShape(999.dp),
                    color = PureWhite.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("onboarding_skip_btn")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Bottom Editorial Content + Indicators + Next / Get Started CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 26.dp)
        ) {
            val activeSlide = ivaaOnboardingSlides[pagerState.currentPage]

            AnimatedContent(
                targetState = activeSlide,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 5 })
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "onboarding_slide_copy"
            ) { slide ->
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(2.dp)
                                .background(ChampagneGold, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = slide.eyebrow,
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold,
                            letterSpacing = 2.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp, lineHeight = 40.sp),
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = slide.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite.copy(alpha = 0.86f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Page indicators + Next / Get Started button row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(ivaaOnboardingSlides.size) { index ->
                        val selected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (selected) 28.dp else 8.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "indicator_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(
                                    if (selected) ChampagneGold else PureWhite.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                if (isLastSlide) {
                    Button(
                        onClick = onFinished,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = DeepCharcoal
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("onboarding_get_started_btn")
                    ) {
                        Text(
                            text = "Get Started",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Get Started",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhite,
                            contentColor = DeepCharcoal
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("onboarding_next_btn")
                    ) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Next slide",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
