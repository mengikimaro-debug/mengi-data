package tz.mengidata.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mengidata.app.R
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.ui.theme.ExpressiveDisplayFamily
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale

private enum class PaymentBrandKind {
    MPESA,
    TIGO_PESA,
    AIRTEL_MONEY,
    HALOPESA,
    AZAMPESA,
    TPESA,
    CRDB_NMB,
    CRDB,
    NMB,
    NBC,
    EXIM,
    ABSA,
    EQUITY,
    STANBIC,
    DTB,
    KCB,
    BANK_GENERIC,
    LIPA_NAMBA,
    CASH,
    CARD,
    CHEQUE,
    DEPENDS
}

private fun resolveBrandKind(rawChannel: String): PaymentBrandKind {
    val rawLower = rawChannel.trim().lowercase(Locale.ROOT)
    when {
        rawLower == "crdb" || rawLower.startsWith("crdb bank") -> return PaymentBrandKind.CRDB
        rawLower == "nmb" || rawLower.startsWith("nmb bank") -> return PaymentBrandKind.NMB
        rawLower.contains("nbc") -> return PaymentBrandKind.NBC
        rawLower.contains("exim") -> return PaymentBrandKind.EXIM
        rawLower.contains("absa") -> return PaymentBrandKind.ABSA
        rawLower.contains("equity") -> return PaymentBrandKind.EQUITY
        rawLower.contains("stanbic") -> return PaymentBrandKind.STANBIC
        rawLower.contains("dtb") || rawLower.contains("diamond trust") -> return PaymentBrandKind.DTB
        rawLower.contains("kcb") -> return PaymentBrandKind.KCB
    }
    return when (FormatUtils.normalizePaymentMethod(rawChannel)) {
        "M-Pesa" -> PaymentBrandKind.MPESA
        "Tigo Pesa" -> PaymentBrandKind.TIGO_PESA
        "Airtel Money" -> PaymentBrandKind.AIRTEL_MONEY
        "HaloPesa" -> PaymentBrandKind.HALOPESA
        "AzamPesa" -> PaymentBrandKind.AZAMPESA
        "T-Pesa" -> PaymentBrandKind.TPESA
        "CRDB / NMB" -> PaymentBrandKind.CRDB_NMB
        "Benki" -> PaymentBrandKind.BANK_GENERIC
        "Lipa Namba" -> PaymentBrandKind.LIPA_NAMBA
        "Taslimu" -> PaymentBrandKind.CASH
        "Kadi" -> PaymentBrandKind.CARD
        "Hundi" -> PaymentBrandKind.CHEQUE
        "Depends" -> PaymentBrandKind.DEPENDS
        else -> when {
            rawLower.contains("mpesa") || rawLower.contains("m-pesa") || rawLower.contains("vodacom") -> PaymentBrandKind.MPESA
            rawLower.contains("tigo") || rawLower.contains("mixx") || rawLower.contains("yas") -> PaymentBrandKind.TIGO_PESA
            rawLower.contains("airtel") -> PaymentBrandKind.AIRTEL_MONEY
            rawLower.contains("halo") -> PaymentBrandKind.HALOPESA
            rawLower.contains("azam") -> PaymentBrandKind.AZAMPESA
            rawLower.contains("t-pesa") || rawLower.contains("tpesa") || rawLower.contains("ttcl") -> PaymentBrandKind.TPESA
            rawLower.contains("crdb") && rawLower.contains("nmb") -> PaymentBrandKind.CRDB_NMB
            rawLower.contains("bank") || rawLower.contains("benki") -> PaymentBrandKind.BANK_GENERIC
            else -> PaymentBrandKind.MPESA
        }
    }
}

/**
 * Signature brand accent color for highlighting selected Wallet cards or badges.
 */
fun paymentBrandAccent(channelKey: String): Color = when (resolveBrandKind(channelKey)) {
    PaymentBrandKind.MPESA -> Color(0xFFE1000A)
    PaymentBrandKind.TIGO_PESA -> Color(0xFF003B87)
    PaymentBrandKind.AIRTEL_MONEY -> Color(0xFFED1C24)
    PaymentBrandKind.HALOPESA -> Color(0xFFF36F21)
    PaymentBrandKind.AZAMPESA -> Color(0xFF0038A8)
    PaymentBrandKind.TPESA -> Color(0xFF0052A5)
    PaymentBrandKind.CRDB_NMB -> Color(0xFF00843D)
    PaymentBrandKind.CRDB -> Color(0xFF00843D)
    PaymentBrandKind.NMB -> Color(0xFF004B8D)
    PaymentBrandKind.NBC -> Color(0xFFDC0028)
    PaymentBrandKind.EXIM -> Color(0xFF0072CE)
    PaymentBrandKind.ABSA -> Color(0xFFAF144B)
    PaymentBrandKind.EQUITY -> Color(0xFFA32A29)
    PaymentBrandKind.STANBIC -> Color(0xFF0033A1)
    PaymentBrandKind.DTB -> Color(0xFFE30613)
    PaymentBrandKind.KCB -> Color(0xFF4F9D24)
    PaymentBrandKind.BANK_GENERIC -> Color(0xFF1D4ED8)
    PaymentBrandKind.LIPA_NAMBA -> Color(0xFF0B8A5C)
    PaymentBrandKind.CASH -> Color(0xFF15803D)
    PaymentBrandKind.CARD -> Color(0xFF1E3A8A)
    PaymentBrandKind.CHEQUE -> Color(0xFF1B5E75)
    PaymentBrandKind.DEPENDS -> Color(0xFFD97706)
}

/**
 * Authentic, ultra-crisp Tanzania mobile money & bank brand badge.
 * Scales smoothly from compact chips (18.dp–20.dp) to prominent Wallet account cards (38.dp–48.dp)
 * with flagship app-icon framing and crisp inner top-edge specular polish.
 */
@Composable
fun PaymentBrandBadge(
    channelKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    contentDescription: String? = null
) {
    val kind = resolveBrandKind(channelKey)
    val isDark = LocalMengiColors.current.isDark
    val corner = (size.value * 0.27f).dp
    val shape = RoundedCornerShape(corner)
    val borderStroke = BorderStroke(
        width = if (size >= 30.dp) 0.9.dp else 0.6.dp,
        color = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.11f)
    )
    val a11yModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = borderStroke,
        shadowElevation = if (size >= 30.dp && !isDark) 3.dp else 0.dp,
        modifier = a11yModifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            when (kind) {
                PaymentBrandKind.MPESA -> MPesaOfficialBrandArt(size)
                PaymentBrandKind.TIGO_PESA -> MixxOfficialBrandArt(size)
                PaymentBrandKind.AIRTEL_MONEY -> OfficialBrandImageArt(R.drawable.brand_airtel_money)
                PaymentBrandKind.HALOPESA -> HaloPesaBrandArt(size)
                PaymentBrandKind.AZAMPESA -> AzamPesaBrandArt(size)
                PaymentBrandKind.TPESA -> TPesaBrandArt(size)
                PaymentBrandKind.CRDB_NMB -> CrdbNmbBrandArt(size)
                PaymentBrandKind.CRDB -> CrdbBankBrandArt(size)
                PaymentBrandKind.NMB -> NmbBankBrandArt(size)
                PaymentBrandKind.NBC -> NbcBankBrandArt(size)
                PaymentBrandKind.EXIM -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF0084EB),
                    bottomColor = Color(0xFF00529E),
                    accentColor = Color(0xFF84CC16),
                    code = if (size >= 30.dp) "EXIM" else "E"
                )
                PaymentBrandKind.ABSA -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFFD61A5B),
                    bottomColor = Color(0xFF8A0C38),
                    accentColor = Color(0xFFFF8C54),
                    code = if (size >= 30.dp) "ABSA" else "A"
                )
                PaymentBrandKind.EQUITY -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFFBD3432),
                    bottomColor = Color(0xFF7A1D1C),
                    accentColor = Color(0xFFF5D0A9),
                    code = "EQ"
                )
                PaymentBrandKind.STANBIC -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF0048D6),
                    bottomColor = Color(0xFF00257A),
                    accentColor = Color(0xFF60A5FA),
                    code = "SB"
                )
                PaymentBrandKind.DTB -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFFE60A17),
                    bottomColor = Color(0xFFA3040D),
                    accentColor = Color(0xFFFDE047),
                    code = if (size >= 30.dp) "DTB" else "D"
                )
                PaymentBrandKind.KCB -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF005669),
                    bottomColor = Color(0xFF002F3B),
                    accentColor = Color(0xFF8CC63F),
                    code = if (size >= 30.dp) "KCB" else "K"
                )
                PaymentBrandKind.BANK_GENERIC -> GenericBankBrandArt(size)
                PaymentBrandKind.LIPA_NAMBA -> LipaNambaBrandArt(size)
                PaymentBrandKind.CASH -> CashBrandArt(size)
                PaymentBrandKind.CARD -> CardBrandArt(size)
                PaymentBrandKind.CHEQUE -> ChequeBrandArt(size)
                PaymentBrandKind.DEPENDS -> DependsBrandArt(size)
            }

            // Subtle flagship top-edge glass sheen for authentic app-icon finish
            if (size >= 28.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.14f),
                                0.34f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.08f)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun BrandMonogramText(
    text: String,
    badgeSize: Dp,
    color: Color = Color.White,
    scaleFactor: Float = 0.48f,
    fontStyle: FontStyle = FontStyle.Normal,
    modifier: Modifier = Modifier
) {
    val spSize = (badgeSize.value * scaleFactor).coerceIn(7.5f, 22f).sp
    Text(
        text = text,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        style = TextStyle(
            fontFamily = ExpressiveDisplayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = fontStyle,
            fontSize = spSize,
            lineHeight = spSize,
            letterSpacing = (-0.3).sp,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.22f),
                offset = Offset(0f, 1.5f),
                blurRadius = 2.5f
            ),
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        ),
        modifier = modifier
    )
}

@Composable
private fun OfficialBrandImageArt(@DrawableRes resId: Int) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * M-Pesa TZ (Vodacom Tanzania): Razor-sharp vector recreation of the official M-Pesa Tanzania app icon —
 * vibrant Vodacom red squircle, crisp white smartphone frame with lush green swooshing banknote,
 * "TZ" tag, and bold white lowercase "m-pesa" wordmark.
 */
@Composable
private fun MPesaOfficialBrandArt(size: Dp) {
    val showWordmark = size >= 30.dp
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFEC0009), Color(0xFFC80006))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Phone geometry — centered vertically when compact, lifted above "m-pesa" when full
            val phoneW = w * if (showWordmark) 0.24f else 0.34f
            val phoneH = h * if (showWordmark) 0.39f else 0.56f
            val phoneLeft = (w - phoneW) * 0.48f
            val phoneTop = h * if (showWordmark) 0.16f else 0.22f
            val phoneCorner = phoneW * 0.14f

            // White phone outer chassis
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(phoneLeft, phoneTop),
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(phoneCorner, phoneCorner)
            )

            // Red inner phone display cutout
            val bezelX = phoneW * 0.14f
            val bezelTop = phoneH * 0.10f
            val screenH = phoneH * 0.64f
            drawRoundRect(
                color = Color(0xFFDC0007),
                topLeft = Offset(phoneLeft + bezelX, phoneTop + bezelTop),
                size = Size(phoneW - bezelX * 2f, screenH),
                cornerRadius = CornerRadius(phoneCorner * 0.45f, phoneCorner * 0.45f)
            )

            // 3 crisp phone keypad dots at bottom chin
            val chinY = phoneTop + bezelTop + screenH + (phoneH - bezelTop - screenH) * 0.52f
            val dotR = phoneW * 0.055f
            drawCircle(Color(0xFFDC0007), dotR, Offset(phoneLeft + phoneW * 0.28f, chinY))
            drawRoundRect(
                color = Color(0xFFDC0007),
                topLeft = Offset(phoneLeft + phoneW * 0.43f, chinY - dotR * 1.15f),
                size = Size(phoneW * 0.14f, dotR * 2.3f),
                cornerRadius = CornerRadius(dotR * 0.4f, dotR * 0.4f)
            )
            drawCircle(Color(0xFFDC0007), dotR, Offset(phoneLeft + phoneW * 0.72f, chinY))

            // Iconic M-Pesa green curved banknote swooshing diagonally across the phone
            val billStartX = phoneLeft - phoneW * 0.22f
            val billMidY = phoneTop + phoneH * 0.46f
            val billEndX = phoneLeft + phoneW * 1.38f
            val billTipY = phoneTop + phoneH * 0.26f

            // Underside darker green shadow fold
            val billFold = Path().apply {
                moveTo(billStartX, billMidY + phoneH * 0.05f)
                quadraticTo(
                    phoneLeft + phoneW * 0.48f, billMidY + phoneH * 0.14f,
                    billEndX, billTipY + phoneH * 0.12f
                )
                lineTo(billEndX - phoneW * 0.16f, billTipY + phoneH * 0.22f)
                quadraticTo(
                    phoneLeft + phoneW * 0.42f, billMidY + phoneH * 0.22f,
                    billStartX + phoneW * 0.08f, billMidY + phoneH * 0.10f
                )
                close()
            }
            drawPath(path = billFold, color = Color(0xFF3E7D11))

            // Main bright lime-emerald banknote leaf
            val billMain = Path().apply {
                moveTo(billStartX, billMidY + phoneH * 0.06f)
                quadraticTo(
                    phoneLeft + phoneW * 0.42f, billMidY - phoneH * 0.03f,
                    phoneLeft + phoneW * 0.76f, phoneTop + phoneH * 0.18f
                )
                lineTo(billEndX, billTipY + phoneH * 0.12f)
                quadraticTo(
                    phoneLeft + phoneW * 0.62f, billMidY + phoneH * 0.18f,
                    billStartX, billMidY + phoneH * 0.06f
                )
                close()
            }
            drawPath(
                path = billMain,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF84CC16), Color(0xFF53A318)),
                    start = Offset(phoneLeft, phoneTop),
                    end = Offset(billEndX, billMidY)
                )
            )
        }

        if (showWordmark) {
            // Tiny crisp "TZ" badge right next to the lower-right of the phone
            Text(
                text = "TZ",
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = ExpressiveDisplayFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.115f).coerceIn(4.5f, 7.5f).sp,
                    lineHeight = (size.value * 0.115f).coerceIn(4.5f, 7.5f).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = (size.value * 0.19f).dp, y = -(size.value * 0.02f).dp)
            )

            // Crisp bold lowercase "m-pesa" wordmark anchored neatly along the bottom
            Text(
                text = "m-pesa",
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = ExpressiveDisplayFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.215f).coerceIn(7.5f, 12.5f).sp,
                    lineHeight = (size.value * 0.215f).coerceIn(7.5f, 12.5f).sp,
                    letterSpacing = (-0.45).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (size.value * 0.14f).dp)
            )
        }
    }
}

/**
 * Mixx by Yas (Mixx Tanzania / Tigo Pesa): Razor-sharp vector recreation of the official Mixx TZ app icon —
 * rich royal Mixx navy backdrop, bold vibrant yellow italic "Mixx" wordmark across the center,
 * and iconic golden-yellow quarter-circle bottom-right corner badge carrying crisp dark-navy "TZ".
 */
@Composable
private fun MixxOfficialBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF00439C), Color(0xFF002B6E))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Official golden-yellow bottom-right quarter-circle badge
            val arcRadius = w * 0.44f
            drawCircle(
                color = Color(0xFFFFD800),
                radius = arcRadius,
                center = Offset(w * 0.98f, h * 0.98f)
            )
        }

        // Bold vibrant yellow italic "Mixx" wordmark centered slightly above the TZ arc
        Text(
            text = if (size >= 22.dp) "Mixx" else "M",
            color = Color(0xFFFFDA00),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = ExpressiveDisplayFamily,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = (size.value * if (size >= 22.dp) 0.305f else 0.48f).coerceIn(7.5f, 17f).sp,
                lineHeight = (size.value * if (size >= 22.dp) 0.305f else 0.48f).coerceIn(7.5f, 17f).sp,
                letterSpacing = (-0.55).sp,
                shadow = Shadow(
                    color = Color(0xFF001A44).copy(alpha = 0.45f),
                    offset = Offset(0.8f, 1.5f),
                    blurRadius = 2f
                ),
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            modifier = Modifier.offset(y = -(size.value * 0.055f).dp)
        )

        if (size >= 28.dp) {
            Text(
                text = "TZ",
                color = Color(0xFF002766),
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = ExpressiveDisplayFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.135f).coerceIn(5f, 8.5f).sp,
                    lineHeight = (size.value * 0.135f).coerceIn(5f, 8.5f).sp,
                    letterSpacing = (-0.2).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = (size.value * 0.095f).dp, bottom = (size.value * 0.075f).dp)
            )
        }
    }
}

/**
 * HaloPesa (Halotel Tanzania): Official vibrant Halotel orange backdrop with crisp twin white
 * signal arcs neatly positioned above a bold "halo" / "pesa" stacked wordmark.
 */
@Composable
private fun HaloPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFF7B1A), Color(0xFFE05200))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Clean twin wireless arcs strictly in the top 28% band (zero overlap with text)
            drawArc(
                color = Color.White.copy(alpha = 0.92f),
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(w * 0.25f, h * 0.10f),
                size = Size(w * 0.50f, h * 0.26f),
                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFFFE57F),
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(w * 0.36f, h * 0.18f),
                size = Size(w * 0.28f, h * 0.16f),
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )
        }
        if (size >= 28.dp) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.offset(y = (size.value * 0.09f).dp)
            ) {
                Text(
                    text = "halo",
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = ExpressiveDisplayFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (size.value * 0.27f).coerceIn(7.5f, 14f).sp,
                        lineHeight = (size.value * 0.25f).coerceIn(7f, 13f).sp,
                        letterSpacing = (-0.4).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
                Text(
                    text = "pesa",
                    color = Color(0xFFFFEB85),
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = ExpressiveDisplayFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic,
                        fontSize = (size.value * 0.21f).coerceIn(6.5f, 11f).sp,
                        lineHeight = (size.value * 0.20f).coerceIn(6f, 10.5f).sp,
                        letterSpacing = (-0.2).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        } else {
            BrandMonogramText(
                text = "H",
                badgeSize = size,
                color = Color.White,
                scaleFactor = 0.48f,
                modifier = Modifier.offset(y = (size.value * 0.08f).dp)
            )
        }
    }
}

/**
 * AzamPesa (AzamPay Tanzania): Official Azam royal blue with crisp bold "azam" / "PESA"
 * and sleek golden curved smile ribbon cleanly below.
 */
@Composable
private fun AzamPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0A4ED6), Color(0xFF002475))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val swoosh = Path().apply {
                moveTo(w * 0.16f, h * 0.80f)
                quadraticTo(w * 0.50f, h * 0.90f, w * 0.84f, h * 0.78f)
            }
            drawPath(
                path = swoosh,
                color = Color(0xFFFFD100),
                style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
            )
        }
        if (size >= 28.dp) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.offset(y = -(size.value * 0.06f).dp)
            ) {
                Text(
                    text = "azam",
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = ExpressiveDisplayFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (size.value * 0.24f).coerceIn(7f, 13f).sp,
                        lineHeight = (size.value * 0.23f).coerceIn(6.5f, 12f).sp,
                        letterSpacing = (-0.35).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
                Text(
                    text = "PESA",
                    color = Color(0xFFFFD833),
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = ExpressiveDisplayFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (size.value * 0.175f).coerceIn(5.5f, 9.5f).sp,
                        lineHeight = (size.value * 0.175f).coerceIn(5.5f, 9.5f).sp,
                        letterSpacing = 0.25.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        } else {
            BrandMonogramText(
                text = "AP",
                badgeSize = size,
                color = Color.White,
                scaleFactor = 0.40f,
                modifier = Modifier.offset(y = -(size.value * 0.05f).dp)
            )
        }
    }
}

/**
 * T-Pesa (TTCL Tanzania): Official TTCL blue & crisp white "T-PESA" mark with golden telecom arc.
 */
@Composable
private fun TPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0062CC), Color(0xFF00397A))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawArc(
                color = Color(0xFFFFCE00),
                startAngle = 278f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(w * 0.52f, h * 0.10f),
                size = Size(w * 0.38f, h * 0.36f),
                style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = Color(0xFFFFCE00),
                topLeft = Offset(w * 0.22f, h * 0.80f),
                size = Size(w * 0.56f, h * 0.08f),
                cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
            )
        }
        if (size >= 30.dp) {
            BrandMonogramText(
                text = "T-PESA",
                badgeSize = size,
                color = Color.White,
                scaleFactor = 0.205f
            )
        } else {
            BrandMonogramText(
                text = "T",
                badgeSize = size,
                color = Color.White,
                scaleFactor = 0.48f
            )
        }
    }
}

/**
 * CRDB Bank (SimBanking Tanzania): Official CRDB emerald green with layered botanical leaf emblem & "CRDB".
 */
@Composable
private fun CrdbBankBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF00A34A), Color(0xFF006B2E))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Twin clean white growth leaves positioned strictly in top band
            val rightLeaf = Path().apply {
                moveTo(w * 0.50f, h * 0.34f)
                quadraticTo(w * 0.52f, h * 0.15f, w * 0.68f, h * 0.14f)
                quadraticTo(w * 0.66f, h * 0.31f, w * 0.50f, h * 0.34f)
                close()
            }
            val leftLeaf = Path().apply {
                moveTo(w * 0.50f, h * 0.34f)
                quadraticTo(w * 0.46f, h * 0.20f, w * 0.34f, h * 0.20f)
                quadraticTo(w * 0.36f, h * 0.33f, w * 0.50f, h * 0.34f)
                close()
            }
            drawPath(path = leftLeaf, color = Color(0xFFA7F3D0))
            drawPath(path = rightLeaf, color = Color.White)
            drawRoundRect(
                color = Color(0xFF86EFAC),
                topLeft = Offset(w * 0.22f, h * 0.82f),
                size = Size(w * 0.56f, h * 0.075f),
                cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
            )
        }
        BrandMonogramText(
            text = if (size >= 28.dp) "CRDB" else "C",
            badgeSize = size,
            color = Color.White,
            scaleFactor = if (size >= 28.dp) 0.255f else 0.46f,
            modifier = Modifier.offset(y = (size.value * 0.10f).dp)
        )
    }
}

/**
 * NMB Bank (NMB Mkononi Tanzania): Official NMB Royal Blue with signature vibrant orange diagonal highlight & "NMB".
 */
@Composable
private fun NmbBankBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF005BB5), Color(0xFF003670))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Vibrant NMB Orange angled corner ribbon top-right
            val ribbon = Path().apply {
                moveTo(w * 0.58f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.38f)
                close()
            }
            drawPath(path = ribbon, color = Color(0xFFF37021))
            // Crisp orange bottom accent bar
            drawRoundRect(
                color = Color(0xFFF37021),
                topLeft = Offset(w * 0.20f, h * 0.80f),
                size = Size(w * 0.60f, h * 0.085f),
                cornerRadius = CornerRadius(h * 0.045f, h * 0.045f)
            )
        }
        BrandMonogramText(
            text = if (size >= 28.dp) "NMB" else "N",
            badgeSize = size,
            color = Color.White,
            scaleFactor = if (size >= 28.dp) 0.30f else 0.48f
        )
    }
}

/**
 * NBC Bank (NBC Kiganjani Tanzania): Official NBC corporate red with crisp white "NBC" & dark charcoal bottom accent.
 */
@Composable
private fun NbcBankBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFE6002C), Color(0xFFB00020))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Clean white & dark navy corporate stripe at base
            drawRoundRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(w * 0.20f, h * 0.80f),
                size = Size(w * 0.60f, h * 0.08f),
                cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
            )
        }
        BrandMonogramText(
            text = if (size >= 28.dp) "NBC" else "N",
            badgeSize = size,
            color = Color.White,
            scaleFactor = if (size >= 28.dp) 0.31f else 0.48f
        )
    }
}

/**
 * CRDB / NMB Dual Bank Brand Crest: Diagonal split of CRDB Emerald Green (#008C3F) & NMB Royal Blue (#004B8D)
 * with crisp NMB Orange divider stripe and legible bank monogram.
 */
@Composable
private fun CrdbNmbBrandArt(size: Dp) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val crdbHalf = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(0f, h)
                close()
            }
            drawPath(path = crdbHalf, color = Color(0xFF008F41))

            val nmbHalf = Path().apply {
                moveTo(w, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = nmbHalf, color = Color(0xFF004C91))

            drawLine(
                color = Color(0xFFF37021),
                start = Offset(w * 0.05f, h * 0.95f),
                end = Offset(w * 0.95f, h * 0.05f),
                strokeWidth = w * 0.08f,
                cap = StrokeCap.Round
            )
        }
        if (size >= 34.dp) {
            Text(
                text = "CRDB",
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = ExpressiveDisplayFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.165f).coerceIn(5.5f, 8.5f).sp,
                    lineHeight = (size.value * 0.165f).coerceIn(5.5f, 8.5f).sp,
                    letterSpacing = (-0.25).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = (size.value * 0.10f).dp, top = (size.value * 0.14f).dp)
            )
            Text(
                text = "NMB",
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = ExpressiveDisplayFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.175f).coerceIn(5.5f, 8.5f).sp,
                    lineHeight = (size.value * 0.175f).coerceIn(5.5f, 8.5f).sp,
                    letterSpacing = (-0.2).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = (size.value * 0.11f).dp, bottom = (size.value * 0.14f).dp)
            )
        } else {
            BrandMonogramText(
                text = if (size >= 24.dp) "CN" else "B",
                badgeSize = size,
                color = Color.White,
                scaleFactor = if (size >= 24.dp) 0.38f else 0.48f
            )
        }
    }
}

@Composable
private fun MonogramBankArt(
    size: Dp,
    topColor: Color,
    bottomColor: Color,
    accentColor: Color,
    code: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = listOf(topColor, bottomColor))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(w * 0.18f, h * 0.80f),
                size = Size(w * 0.64f, h * 0.085f),
                cornerRadius = CornerRadius(h * 0.045f, h * 0.045f)
            )
        }
        val scale = when {
            code.length >= 4 -> 0.255f
            code.length == 3 -> 0.31f
            code.length == 2 -> 0.40f
            else -> 0.48f
        }
        BrandMonogramText(
            text = code,
            badgeSize = size,
            color = Color.White,
            scaleFactor = scale
        )
    }
}

/**
 * Benki (Bank Transfer): Executive Sapphire Gradient + crisp architectural bank columns & gold base line.
 */
@Composable
private fun GenericBankBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1E56E0), Color(0xFF0E296B))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawRoundRect(
                color = Color(0xFFFBBF24),
                topLeft = Offset(w * 0.22f, h * 0.82f),
                size = Size(w * 0.56f, h * 0.075f),
                cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
            )
        }
        Icon(
            imageVector = Icons.Rounded.AccountBalance,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size((size.value * 0.54f).dp)
        )
    }
}

/**
 * Lipa Namba (Tanzania Merchant Till / QR): Emerald Merchant Badge + clean white/gold QR matrix emblem.
 */
@Composable
private fun LipaNambaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF10A36F), Color(0xFF086342))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val pad = w * 0.20f
            val cell = w * 0.24f
            val r = CornerRadius(w * 0.05f, w * 0.05f)
            val stroke = Stroke(width = w * 0.075f, join = StrokeJoin.Round)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pad, pad),
                size = Size(cell, cell),
                cornerRadius = r,
                style = stroke
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w - pad - cell, pad),
                size = Size(cell, cell),
                cornerRadius = r,
                style = stroke
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pad, h - pad - cell),
                size = Size(cell, cell),
                cornerRadius = r,
                style = stroke
            )
            drawRoundRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(w - pad - cell * 0.92f, h - pad - cell * 0.92f),
                size = Size(cell * 0.92f, cell * 0.92f),
                cornerRadius = r
            )
        }
    }
}

/**
 * Taslimu (Cash): Banknote Emerald Badge + crisp white USD ($) emblem.
 */
@Composable
private fun CashBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF16A34A), Color(0xFF147236))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AttachMoney,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size((size.value * 0.66f).dp)
        )
    }
}

/**
 * Kadi (Debit/Credit Card): Deep Card Navy + iconic overlapping Crimson & Gold dual circles.
 */
@Composable
private fun CardBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1E3A8A), Color(0xFF0F1E4A))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val rad = minOf(w, h) * 0.24f
            drawCircle(
                color = Color(0xFFEB001B),
                radius = rad,
                center = Offset(w * 0.38f, h * 0.50f)
            )
            drawCircle(
                color = Color(0xFFF79E1B).copy(alpha = 0.92f),
                radius = rad,
                center = Offset(w * 0.62f, h * 0.50f)
            )
        }
    }
}

/**
 * Hundi (Cheque): Slate Teal Badge + crisp cheque lines.
 */
@Composable
private fun ChequeBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF257691), Color(0xFF164A5C))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val stroke = w * 0.08f
            drawLine(
                color = Color.White,
                start = Offset(w * 0.22f, h * 0.34f),
                end = Offset(w * 0.78f, h * 0.34f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(w * 0.22f, h * 0.52f),
                end = Offset(w * 0.64f, h * 0.52f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFACC15),
                start = Offset(w * 0.52f, h * 0.70f),
                end = Offset(w * 0.78f, h * 0.70f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Depends (Personal Holding Pocket): Warm Amber Badge + person emblem.
 */
@Composable
private fun DependsBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFF59E0B), Color(0xFFB45309))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PersonOutline,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size((size.value * 0.56f).dp)
        )
    }
}
