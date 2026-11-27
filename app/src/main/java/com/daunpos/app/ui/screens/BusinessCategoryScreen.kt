package com.daunpos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.ui.components.CircleActionButton
import com.daunpos.app.ui.components.IconSquircle
import com.daunpos.app.ui.components.SoftPillBadge
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.GreenTintSelected
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.components.DaunPOSButton as Button

@Composable
fun BusinessCategoryScreen(
    initialCategory: BusinessCategory = BusinessCategory.FNB,
    onBack: () -> Unit,
    onCategorySelected: (BusinessCategory) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    val scrollState = rememberScrollState()
    val compactLayout = LocalConfiguration.current.screenWidthDp >= 600

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .padding(bottom = 92.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleActionButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                SoftPillBadge(text = "Langkah 1 dari 2")
            }

            Spacer(modifier = Modifier.height(if (compactLayout) 12.dp else 18.dp))

            Text(
                text = "Pilih Kategori Bisnis",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "Antarmuka kasir dan alur transaksi akan otomatis disesuaikan secara cerdas dengan jenis usaha Anda.",
                fontSize = 13.5.sp,
                color = InkSoft,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(if (compactLayout) 14.dp else 20.dp))

            BusinessCategoryCard(
                category = BusinessCategory.FNB,
                compactLayout = compactLayout,
                icon = Icons.Filled.Restaurant,
                isSelected = selectedCategory == BusinessCategory.FNB,
                onClick = { selectedCategory = BusinessCategory.FNB }
            )

            Spacer(modifier = Modifier.height(if (compactLayout) 8.dp else 12.dp))

            BusinessCategoryCard(
                category = BusinessCategory.RETAIL,
                compactLayout = compactLayout,
                icon = Icons.Filled.Storefront,
                isSelected = selectedCategory == BusinessCategory.RETAIL,
                onClick = { selectedCategory = BusinessCategory.RETAIL }
            )

            Spacer(modifier = Modifier.height(if (compactLayout) 8.dp else 12.dp))

            BusinessCategoryCard(
                category = BusinessCategory.SERVICE,
                compactLayout = compactLayout,
                icon = Icons.Filled.MiscellaneousServices,
                isSelected = selectedCategory == BusinessCategory.SERVICE,
                onClick = { selectedCategory = BusinessCategory.SERVICE }
            )
        }

        // Seamless White Sticky Bottom CTA Dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), ambientColor = Color(0x18101828))
                .background(Color.White)
                .border(1.dp, LineSoft)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = { onCategorySelected(selectedCategory) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GreenDeep,
                    contentColor = Color.White
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Lanjutkan ke Setup Profil",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Lanjut",
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusinessCategoryCard(
    category: BusinessCategory,
    icon: ImageVector,
    compactLayout: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isSelected) 7.dp else 3.dp,
                shape = shape,
                ambientColor = if (isSelected) Color(0x362F7D32) else Color(0x14101828),
                spotColor = if (isSelected) Color(0x362F7D32) else Color(0x14101828)
            )
            .clip(shape)
            .background(if (isSelected) GreenTintSelected else Color.White)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) GreenDeep else LineSoft,
                shape = shape
            )
            .clickable { onClick() }
            .padding(if (compactLayout) 12.dp else 16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconSquircle(
                        icon = icon,
                        size = if (compactLayout) 42.dp else 46.dp,
                        iconSize = 22.dp,
                        cornerRadius = 14.dp,
                        useBrandGradient = isSelected
                    )

                    Spacer(modifier = Modifier.width(if (compactLayout) 10.dp else 13.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.title,
                            fontSize = if (compactLayout) 15.5.sp else 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = category.subtitle,
                            fontSize = if (compactLayout) 11.5.sp else 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkSoft,
                            maxLines = 2,
                            lineHeight = if (compactLayout) 15.sp else 16.sp
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) GreenDeep else Color.Transparent)
                        .border(if (isSelected) 0.dp else 1.5.dp, if (isSelected) Color.Transparent else Line, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Terpilih",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compactLayout) 6.dp else 9.dp))

            Text(
                text = category.description,
                fontSize = if (compactLayout) 12.sp else 12.5.sp,
                color = InkSoft,
                lineHeight = if (compactLayout) 16.sp else 18.sp
            )

            Spacer(modifier = Modifier.height(if (compactLayout) 8.dp else 11.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                category.features.take(3).forEach { feature ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) Color.White else Bg)
                            .border(1.dp, if (isSelected) GreenDeep.copy(alpha = 0.22f) else LineSoft, RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = feature,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) GreenDeep else InkSoft,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
