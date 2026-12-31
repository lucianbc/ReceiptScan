package com.lucianbc.receiptscan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucianbc.receiptscan.ui.model.ReceiptCategory
import com.lucianbc.receiptscan.ui.theme.ReceiptScanTheme

fun ReceiptCategory.icon(): ImageVector = when (this) {
    ReceiptCategory.Grocery -> Icons.Outlined.ShoppingCart
    ReceiptCategory.Coffee -> Icons.Outlined.LocalCafe
    ReceiptCategory.Restaurant -> Icons.Outlined.Restaurant
    ReceiptCategory.Transportation -> Icons.Outlined.DirectionsBus
    ReceiptCategory.Snack -> Icons.Outlined.Fastfood
    ReceiptCategory.NotAssigned -> Icons.Outlined.ReceiptLong
}

@Composable
fun CategoryAvatar(
    category: ReceiptCategory,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 12.dp,
) {
    val tint = ReceiptScanTheme.extendedColors.colorFor(category)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = category.icon(),
            contentDescription = category.displayName,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
