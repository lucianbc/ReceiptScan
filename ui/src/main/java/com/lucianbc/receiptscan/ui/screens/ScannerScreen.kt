package com.lucianbc.receiptscan.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lucianbc.receiptscan.ui.components.DashedDivider
import com.lucianbc.receiptscan.ui.theme.ReceiptPaperInk
import com.lucianbc.receiptscan.ui.theme.ReceiptPaperSurface
import com.lucianbc.receiptscan.ui.theme.ReceiptScanTheme
import com.lucianbc.receiptscan.ui.theme.ScannerBackground
import com.lucianbc.receiptscan.ui.theme.ScannerSurface

@Composable
fun ScannerScreen(
    flashOn: Boolean,
    isScanning: Boolean,
    onCloseClick: () -> Unit,
    onToggleFlash: () -> Unit,
    onCaptureClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onAutoCropClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScannerBackground)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ScannerCircleButton(
                onClick = onCloseClick,
                backgroundColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.testTag("scanner_close"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close scanner",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.14f),
            ) {
                Text(
                    text = if (isScanning) {
                        "Extracting items on-device…"
                    } else {
                        "Align receipt inside frame"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }

            ScannerCircleButton(
                onClick = onToggleFlash,
                backgroundColor = if (flashOn) {
                    Color(0xFFF59E0B)
                } else {
                    Color.White.copy(alpha = 0.14f)
                },
                modifier = Modifier.testTag("scanner_flash"),
            ) {
                Icon(
                    imageVector = if (flashOn) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    contentDescription = "Toggle flash",
                    tint = if (flashOn) Color(0xFF111111) else Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Viewfinder frame
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(296.dp)
                .height(380.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF283040), ScannerSurface),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Simulated receipt target
            Column(
                modifier = Modifier
                    .width(196.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ReceiptPaperSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "MEGA IMAGE",
                    color = ReceiptPaperInk,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                DashedDivider(color = ReceiptPaperInk.copy(alpha = 0.35f))
                ScannerReceiptLine("Avocado x2", "16.80")
                ScannerReceiptLine("Kombucha", "12.50")
                ScannerReceiptLine("Granola", "21.20")
                ScannerReceiptLine("Espresso", "9.50")
                DashedDivider(color = ReceiptPaperInk.copy(alpha = 0.35f))
                ScannerReceiptLine("TOTAL", "60.00", bold = true)
            }

            // Corner alignment guides
            val guideColor = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val len = 30.dp.toPx()
                val stroke = 4.dp.toPx()
                // Top-left
                drawLine(guideColor, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
                // Top-right
                drawLine(guideColor, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(size.width, 0f), Offset(size.width, len), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(guideColor, Offset(0f, size.height), Offset(len, size.height), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(0f, size.height), Offset(0f, size.height - len), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(guideColor, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke, StrokeCap.Round)
                drawLine(guideColor, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke, StrokeCap.Round)
            }

            if (isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ScannerBackground.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Text(
                                text = "Running ML Vision OCR…",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        }

        // Shutter bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onGalleryClick)
                    .padding(6.dp)
                    .testTag("scanner_gallery"),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = "Import from gallery",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "Gallery",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }

            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape)
                    .clickable(enabled = !isScanning, onClick = onCaptureClick)
                    .padding(7.dp)
                    .testTag("scanner_capture"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(if (isScanning) MaterialTheme.colorScheme.primary else Color.White),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAutoCropClick)
                    .padding(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Crop,
                        contentDescription = "Auto-crop",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "Auto-crop",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun ScannerCircleButton(
    onClick: () -> Unit,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ScannerReceiptLine(
    label: String,
    price: String,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = ReceiptPaperInk,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = price,
            color = ReceiptPaperInk,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScannerViewfinderPreview() {
    ReceiptScanTheme(darkTheme = false) {
        ScannerScreen(
            flashOn = false,
            isScanning = false,
            onCloseClick = {},
            onToggleFlash = {},
            onCaptureClick = {},
            onGalleryClick = {},
            onAutoCropClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScannerScanningPreview() {
    ReceiptScanTheme(darkTheme = false) {
        ScannerScreen(
            flashOn = true,
            isScanning = true,
            onCloseClick = {},
            onToggleFlash = {},
            onCaptureClick = {},
            onGalleryClick = {},
            onAutoCropClick = {},
        )
    }
}
