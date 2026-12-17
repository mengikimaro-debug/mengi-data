package tz.mengidata.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    // Detect explicit standalone bank names before normalization collapses CRDB/NMB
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
    PaymentBrandKind.MPESA -> Color(0xFFE60000)
    PaymentBrandKind.TIGO_PESA -> Color(0xFF0052B4)
    PaymentBrandKind.AIRTEL_MONEY -> Color(0xFFE40000)
    PaymentBrandKind.HALOPESA -> Color(0xFFFF6A00)
    PaymentBrandKind.AZAMPESA -> Color(0xFF0F40B8)
    PaymentBrandKind.TPESA -> Color(0xFF0062BE)
    PaymentBrandKind.CRDB_NMB -> Color(0xFF00843D)
    PaymentBrandKind.CRDB -> Color(0xFF00843D)
    PaymentBrandKind.NMB -> Color(0xFF004B8D)
    PaymentBrandKind.NBC -> Color(0xFF00205B)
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
 * Authentic, vector-crisp Tanzania mobile money & bank brand badge.
 * Scales smoothly from compact chips (18.dp–20.dp) to prominent Wallet account cards (36.dp–44.dp).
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
    val corner = (size.value * 0.28f).dp
    val shape = RoundedCornerShape(corner)
    val borderStroke = BorderStroke(
        width = if (size >= 30.dp) 0.9.dp else 0.6.dp,
        color = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.10f)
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
        shadowElevation = if (size >= 30.dp && !isDark) 2.dp else 0.dp,
        modifier = a11yModifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            when (kind) {
                PaymentBrandKind.MPESA -> MPesaBrandArt(size)
                PaymentBrandKind.TIGO_PESA -> TigoPesaBrandArt(size)
                PaymentBrandKind.AIRTEL_MONEY -> AirtelMoneyBrandArt(size)
                PaymentBrandKind.HALOPESA -> HaloPesaBrandArt(size)
                PaymentBrandKind.AZAMPESA -> AzamPesaBrandArt(size)
                PaymentBrandKind.TPESA -> TPesaBrandArt(size)
                PaymentBrandKind.CRDB_NMB -> CrdbNmbBrandArt(size)
                PaymentBrandKind.CRDB -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF009645),
                    bottomColor = Color(0xFF006E32),
                    accentColor = Color(0xFFA7F3D0),
                    code = if (size >= 32.dp) "CRDB" else "C"
                )
                PaymentBrandKind.NMB -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF005AA8),
                    bottomColor = Color(0xFF003870),
                    accentColor = Color(0xFFF37021),
                    code = if (size >= 32.dp) "NMB" else "N"
                )
                PaymentBrandKind.NBC -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF002D7A),
                    bottomColor = Color(0xFF001A4D),
                    accentColor = Color(0xFFE4002B),
                    code = if (size >= 32.dp) "NBC" else "N"
                )
                PaymentBrandKind.EXIM -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF007CE0),
                    bottomColor = Color(0xFF0055A4),
                    accentColor = Color(0xFF78BE20),
                    code = if (size >= 32.dp) "EXIM" else "E"
                )
                PaymentBrandKind.ABSA -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFFC81856),
                    bottomColor = Color(0xFF8F0E3C),
                    accentColor = Color(0xFFFF8A50),
                    code = if (size >= 32.dp) "ABSA" else "A"
                )
                PaymentBrandKind.EQUITY -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFFB33230),
                    bottomColor = Color(0xFF7E1F1E),
                    accentColor = Color(0xFFF5D0A9),
                    code = "EQ"
                )
                PaymentBrandKind.STANBIC -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF0044CC),
                    bottomColor = Color(0xFF002880),
                    accentColor = Color(0xFF60A5FA),
                    code = "SB"
                )
                PaymentBrandKind.DTB -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFFE30613),
                    bottomColor = Color(0xFFA8040E),
                    accentColor = Color(0xFFFDE047),
                    code = if (size >= 32.dp) "DTB" else "D"
                )
                PaymentBrandKind.KCB -> MonogramBankArt(
                    size = size,
                    topColor = Color(0xFF004B5C),
                    bottomColor = Color(0xFF00303B),
                    accentColor = Color(0xFF8CC63F),
                    code = if (size >= 32.dp) "KCB" else "K"
                )
                PaymentBrandKind.BANK_GENERIC -> GenericBankBrandArt(size)
                PaymentBrandKind.LIPA_NAMBA -> LipaNambaBrandArt(size)
                PaymentBrandKind.CASH -> CashBrandArt(size)
                PaymentBrandKind.CARD -> CardBrandArt(size)
                PaymentBrandKind.CHEQUE -> ChequeBrandArt(size)
                PaymentBrandKind.DEPENDS -> DependsBrandArt(size)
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
            fontSize = spSize,
            lineHeight = spSize,
            letterSpacing = (-0.3).sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        ),
        modifier = modifier
    )
}

/**
 * M-Pesa (Vodacom Tanzania): Signature Crimson Red + Vodacom curve highlight + M-Pesa emerald bar + bold "M".
 */
@Composable
private fun MPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFEF0B18), Color(0xFFC4000C))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Subtle Vodacom top-right highlight arc
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = 200f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.12f, h * 0.08f),
                size = Size(w * 0.78f, h * 0.78f),
                style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
            )
            // Signature M-Pesa emerald green accent bar at bottom
            drawRoundRect(
                color = Color(0xFF2ED458),
                topLeft = Offset(w * 0.22f, h * 0.78f),
                size = Size(w * 0.56f, h * 0.11f),
                cornerRadius = CornerRadius(h * 0.06f, h * 0.06f)
            )
        }
        BrandMonogramText(
            text = "M",
            badgeSize = size,
            color = Color.White,
            scaleFactor = 0.50f
        )
    }
}

/**
 * Tigo Pesa / Mixx by Yas (Tanzania): Deep Royal Navy + signature Tigo Yellow smile arc + Cyan spark + "TP".
 */
@Composable
private fun TigoPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF004BA0), Color(0xFF002966))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Vibrant Tigo/Mixx Yellow smile arc below monogram
            drawArc(
                color = Color(0xFFFFD100),
                startAngle = 22f,
                sweepAngle = 136f,
                useCenter = false,
                topLeft = Offset(w * 0.14f, h * 0.42f),
                size = Size(w * 0.72f, h * 0.46f),
                style = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
            )
            // Bright cyan accent dot top-right
            drawCircle(
                color = Color(0xFF00C2FF),
                radius = w * 0.085f,
                center = Offset(w * 0.80f, h * 0.20f)
            )
        }
        BrandMonogramText(
            text = if (size >= 24.dp) "TP" else "T",
            badgeSize = size,
            color = Color.White,
            scaleFactor = if (size >= 24.dp) 0.40f else 0.48f
        )
    }
}

/**
 * Airtel Money (Tanzania): Signature Airtel Red + flowing white Airtel wave + crisp lowercase "a".
 */
@Composable
private fun AirtelMoneyBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFED0000), Color(0xFFBA0000))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Iconic sweeping Airtel wave arc
            val wave = Path().apply {
                moveTo(w * 0.16f, h * 0.76f)
                cubicTo(
                    w * 0.34f, h * 0.90f,
                    w * 0.72f, h * 0.86f,
                    w * 0.84f, h * 0.62f
                )
            }
            drawPath(
                path = wave,
                color = Color.White.copy(alpha = 0.86f),
                style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
            )
        }
        BrandMonogramText(
            text = "a",
            badgeSize = size,
            color = Color.White,
            scaleFactor = 0.56f
        )
    }
}

/**
 * HaloPesa (Halotel Tanzania): Vibrant Halotel Orange + radiant yellow-white halo ring + bold "H".
 */
@Composable
private fun HaloPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFF7A00), Color(0xFFE65100))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Radiant Halo outer ring
            drawCircle(
                color = Color(0xFFFFEA8A).copy(alpha = 0.78f),
                radius = minOf(w, h) * 0.38f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = w * 0.065f)
            )
        }
        BrandMonogramText(
            text = "H",
            badgeSize = size,
            color = Color.White,
            scaleFactor = 0.46f
        )
    }
}

/**
 * AzamPesa (AzamPay Tanzania): Deep Azam Royal Blue + Sky-Blue & Gold dynamic swoosh + "AP".
 */
@Composable
private fun AzamPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1246C4), Color(0xFF08226E))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Sky-blue diagonal swoosh
            val swoosh = Path().apply {
                moveTo(w * 0.14f, h * 0.80f)
                quadraticTo(w * 0.52f, h * 0.68f, w * 0.86f, h * 0.78f)
            }
            drawPath(
                path = swoosh,
                color = Color(0xFF38BDF8),
                style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
            )
            // Gold top accent pill
            drawRoundRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(w * 0.64f, h * 0.14f),
                size = Size(w * 0.22f, h * 0.09f),
                cornerRadius = CornerRadius(h * 0.05f, h * 0.05f)
            )
        }
        BrandMonogramText(
            text = if (size >= 24.dp) "AP" else "A",
            badgeSize = size,
            color = Color.White,
            scaleFactor = if (size >= 24.dp) 0.40f else 0.48f
        )
    }
}

/**
 * T-Pesa (TTCL Tanzania): TTCL Royal Blue + Golden Yellow twin telecom arcs + bold "T".
 */
@Composable
private fun TPesaBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0064C8), Color(0xFF003B7A))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Golden telecom signal wave top-right
            drawArc(
                color = Color(0xFFF7B500),
                startAngle = 275f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(w * 0.46f, h * 0.10f),
                size = Size(w * 0.44f, h * 0.44f),
                style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
            )
            // Golden bottom accent underline
            drawRoundRect(
                color = Color(0xFFF7B500),
                topLeft = Offset(w * 0.24f, h * 0.79f),
                size = Size(w * 0.52f, h * 0.095f),
                cornerRadius = CornerRadius(h * 0.05f, h * 0.05f)
            )
        }
        BrandMonogramText(
            text = "T",
            badgeSize = size,
            color = Color.White,
            scaleFactor = 0.50f
        )
    }
}

/**
 * CRDB / NMB Dual Bank Brand Crest: Diagonal split of CRDB Emerald Green (#00843D) & NMB Royal Blue (#004B8D)
 * with NMB Vibrant Orange (#F37021) divider stripe and crisp bold "CN" bank monogram.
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
            // Top-left CRDB Emerald Green
            val crdbHalf = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(0f, h)
                close()
            }
            drawPath(path = crdbHalf, color = Color(0xFF00843D))

            // Bottom-right NMB Royal Blue
            val nmbHalf = Path().apply {
                moveTo(w, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = nmbHalf, color = Color(0xFF004B8D))

            // Crisp NMB Orange diagonal accent ribbon
            drawLine(
                color = Color(0xFFF37021),
                start = Offset(w * 0.06f, h * 0.94f),
                end = Offset(w * 0.94f, h * 0.06f),
                strokeWidth = w * 0.085f,
                cap = StrokeCap.Round
            )
        }
        BrandMonogramText(
            text = if (size >= 24.dp) "CN" else "B",
            badgeSize = size,
            color = Color.White,
            scaleFactor = if (size >= 24.dp) 0.40f else 0.48f
        )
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
                topLeft = Offset(w * 0.18f, h * 0.78f),
                size = Size(w * 0.64f, h * 0.10f),
                cornerRadius = CornerRadius(h * 0.05f, h * 0.05f)
            )
        }
        val scale = when {
            code.length >= 4 -> 0.27f
            code.length == 3 -> 0.32f
            code.length == 2 -> 0.40f
            else -> 0.50f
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
 * Benki (Bank Transfer): Executive Sapphire Gradient + crisp architectural bank columns & gold roof line.
 */
@Composable
private fun GenericBankBrandArt(size: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1D4ED8), Color(0xFF102A68))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawRoundRect(
                color = Color(0xFFFBBF24),
                topLeft = Offset(w * 0.22f, h * 0.80f),
                size = Size(w * 0.56f, h * 0.08f),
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
                    colors = listOf(Color(0xFF0F9D6B), Color(0xFF0A6646))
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
            val stroke = Stroke(width = w * 0.075f)
            // Top-left QR finder
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pad, pad),
                size = Size(cell, cell),
                cornerRadius = r,
                style = stroke
            )
            // Top-right QR finder
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w - pad - cell, pad),
                size = Size(cell, cell),
                cornerRadius = r,
                style = stroke
            )
            // Bottom-left QR finder
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pad, h - pad - cell),
                size = Size(cell, cell),
                cornerRadius = r,
                style = stroke
            )
            // Bottom-right gold payment dot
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
                    colors = listOf(Color(0xFF16A34A), Color(0xFF157338))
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
