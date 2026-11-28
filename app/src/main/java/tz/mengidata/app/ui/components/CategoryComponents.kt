package tz.mengidata.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsReport
import tz.mengidata.app.data.accounting.CategoryBreakdownItem
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.ContrastAccessibility
import tz.mengidata.app.ui.theme.LocalMengiColors
import java.util.Locale

fun categoryIconForKey(key: String): ImageVector = when (key.trim().lowercase(Locale.ROOT)) {
    // Commerce, Sales & Retail
    "store" -> Icons.Rounded.Storefront
    "cart" -> Icons.Rounded.ShoppingCart
    "shop_bag" -> Icons.Rounded.ShoppingBag
    "inventory" -> Icons.Rounded.Inventory2
    "qr" -> Icons.Rounded.QrCode2
    "sell" -> Icons.Rounded.Sell
    "loyalty" -> Icons.Rounded.Loyalty
    "pos" -> Icons.Rounded.PointOfSale
    // Finance, Banking, Mobile Money & Tax
    "payments" -> Icons.Rounded.Payments
    "bank" -> Icons.Rounded.AccountBalance
    "card" -> Icons.Rounded.CreditCard
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "savings" -> Icons.Rounded.Savings
    "monetization" -> Icons.Rounded.MonetizationOn
    "receipt" -> Icons.AutoMirrored.Rounded.ReceiptLong
    "trend" -> Icons.AutoMirrored.Rounded.TrendingUp
    "analytics" -> Icons.Rounded.Analytics
    "percent" -> Icons.Rounded.Percent
    "currency" -> Icons.Rounded.CurrencyExchange
    // Work, Services & Office
    "work" -> Icons.Rounded.WorkOutline
    "handshake" -> Icons.Rounded.Handshake
    "people" -> Icons.Rounded.Groups
    "person" -> Icons.Rounded.Person
    "badge" -> Icons.Rounded.Badge
    "laptop" -> Icons.Rounded.LaptopMac
    "print" -> Icons.Rounded.Print
    "calendar" -> Icons.Rounded.CalendarMonth
    "description" -> Icons.Rounded.Description
    "gavel" -> Icons.Rounded.Gavel
    // Home, Property & Utilities
    "home" -> Icons.Rounded.HomeWork
    "apartment" -> Icons.Rounded.Apartment
    "bolt" -> Icons.Rounded.Bolt
    "water" -> Icons.Rounded.WaterDrop
    "wifi" -> Icons.Rounded.Wifi
    "phone" -> Icons.Rounded.PhoneAndroid
    "solar" -> Icons.Rounded.SolarPower
    "fire" -> Icons.Rounded.LocalFireDepartment
    "cleaning" -> Icons.Rounded.CleaningServices
    "yard" -> Icons.Rounded.Yard
    "chair" -> Icons.Rounded.Chair
    // Transport, Auto & Logistics
    "truck" -> Icons.Rounded.LocalShipping
    "car" -> Icons.Rounded.DirectionsCar
    "bike" -> Icons.AutoMirrored.Rounded.DirectionsBike
    "bus" -> Icons.Rounded.DirectionsBus
    "flight" -> Icons.Rounded.Flight
    "fuel" -> Icons.Rounded.LocalGasStation
    "route" -> Icons.Rounded.Route
    // Food, Cafe & Hospitality
    "food" -> Icons.Rounded.Restaurant
    "coffee" -> Icons.Rounded.LocalCafe
    "bakery" -> Icons.Rounded.BakeryDining
    "grocery" -> Icons.Rounded.LocalGroceryStore
    "hotel" -> Icons.Rounded.Hotel
    "celebration" -> Icons.Rounded.Celebration
    // Health, Care & Fashion
    "medical" -> Icons.Rounded.MedicalServices
    "pharmacy" -> Icons.Rounded.LocalPharmacy
    "fitness" -> Icons.Rounded.FitnessCenter
    "spa" -> Icons.Rounded.Spa
    "checkroom" -> Icons.Rounded.Checkroom
    "child" -> Icons.Rounded.ChildCare
    // Industry, Construction, Farming & Livestock
    "build" -> Icons.Rounded.Build
    "handyman" -> Icons.Rounded.Handyman
    "engineering" -> Icons.Rounded.Engineering
    "factory" -> Icons.Rounded.Factory
    "agriculture" -> Icons.Rounded.Agriculture
    "eco" -> Icons.Rounded.Eco
    "pets" -> Icons.Rounded.Pets
    // Education, Media, Marketing & Security
    "school" -> Icons.Rounded.School
    "book" -> Icons.AutoMirrored.Rounded.MenuBook
    "campaign" -> Icons.Rounded.Campaign
    "camera" -> Icons.Rounded.PhotoCamera
    "music" -> Icons.Rounded.MusicNote
    "tv" -> Icons.Rounded.Tv
    "sports" -> Icons.Rounded.SportsSoccer
    "shield" -> Icons.Rounded.Security
    "lock" -> Icons.Rounded.Lock
    "gift" -> Icons.Rounded.CardGiftcard
    "charity" -> Icons.Rounded.VolunteerActivism
    "star" -> Icons.Rounded.Star
    else -> Icons.AutoMirrored.Rounded.Label
}

fun categoryIconLabel(key: String, lang: AppLanguage): String = when (key.trim().lowercase(Locale.ROOT)) {
    "store" -> tr(lang, "Duka / Mauzo", "Shop / Store")
    "cart" -> tr(lang, "Kikapu / Ununuzi", "Shopping Cart")
    "shop_bag" -> tr(lang, "Bidhaa / Mfuko", "Shopping Bag")
    "inventory" -> tr(lang, "Mzigo / Stoo", "Inventory / Stock")
    "qr" -> tr(lang, "Lipa Namba / QR", "QR / Merchant")
    "sell" -> tr(lang, "Bei / Punguzo", "Price / Sale")
    "loyalty" -> tr(lang, "Wateja / Zawadi", "Loyalty")
    "pos" -> tr(lang, "Mashine ya Mauzo", "POS Terminal")
    "payments" -> tr(lang, "Malipo / Pesa", "Payments / Cash")
    "bank" -> tr(lang, "Benki / Kodi", "Bank / Tax")
    "card" -> tr(lang, "Kadi / Makato", "Card / Fees")
    "wallet" -> tr(lang, "Pochi / Salio", "Wallet")
    "savings" -> tr(lang, "Akiba", "Savings")
    "monetization" -> tr(lang, "Sarafu / Faida", "Coins / Profit")
    "receipt" -> tr(lang, "Risiti / Bili", "Receipt / Bill")
    "trend" -> tr(lang, "Kamisheni / Ukuaji", "Growth / Trend")
    "analytics" -> tr(lang, "Uchambuzi / Gawio", "Analytics / Dividend")
    "percent" -> tr(lang, "Asilimia / Riba", "Percent / Interest")
    "currency" -> tr(lang, "Kubadili Fedha", "Currency Exchange")
    "work" -> tr(lang, "Kazi / Huduma", "Work / Service")
    "handshake" -> tr(lang, "Ushauri / Mkataba", "Consulting / Deal")
    "people" -> tr(lang, "Wafanyakazi / Timu", "Staff / Team")
    "person" -> tr(lang, "Mtu Binafsi", "Individual")
    "badge" -> tr(lang, "Kitambulisho / Ajira", "Staff Badge")
    "laptop" -> tr(lang, "Ofisi / Kompyuta", "Office / Laptop")
    "print" -> tr(lang, "Stationery / Printa", "Printing")
    "calendar" -> tr(lang, "Ratiba / Mwezi", "Calendar")
    "description" -> tr(lang, "Nyaraka / Ripoti", "Documents")
    "gavel" -> tr(lang, "Sheria / Leseni", "Legal / License")
    "home" -> tr(lang, "Nyumbani / Pango", "Home / Rent")
    "apartment" -> tr(lang, "Jengo / Ofisi", "Building / Office")
    "bolt" -> tr(lang, "Umeme / LUKU", "Electricity")
    "water" -> tr(lang, "Maji / DAWASA", "Water")
    "wifi" -> tr(lang, "Mtandao / Wi-Fi", "Internet / Wi-Fi")
    "phone" -> tr(lang, "Simu / Vocha", "Phone / Airtime")
    "solar" -> tr(lang, "Sola / Nishati", "Solar Power")
    "fire" -> tr(lang, "Gesi / Jiko", "Gas / Cooking")
    "cleaning" -> tr(lang, "Usafi", "Cleaning")
    "yard" -> tr(lang, "Bustani / Mazingira", "Garden / Yard")
    "chair" -> tr(lang, "Samani / Viti", "Furniture")
    "truck" -> tr(lang, "Usafiri / Mizigo", "Transport / Truck")
    "car" -> tr(lang, "Gari / Taxi", "Car / Ride")
    "bike" -> tr(lang, "Bodaboda / Baiskeli", "Bike / Courier")
    "bus" -> tr(lang, "Basi / Nauli", "Bus / Commute")
    "flight" -> tr(lang, "Safari / Ndege", "Travel / Flight")
    "fuel" -> tr(lang, "Mafuta / Sheli", "Fuel / Petrol")
    "route" -> tr(lang, "Usambazaji / Njia", "Delivery Route")
    "food" -> tr(lang, "Chakula / Mgahawa", "Food / Dining")
    "coffee" -> tr(lang, "Chai / Kahawa", "Tea / Coffee")
    "bakery" -> tr(lang, "Vitafunwa / Mkate", "Bakery")
    "grocery" -> tr(lang, "Soko / Mboga", "Groceries")
    "hotel" -> tr(lang, "Malazi / Hoteli", "Hotel / Lodging")
    "celebration" -> tr(lang, "Sherehe / Tukio", "Events")
    "medical" -> tr(lang, "Afya / Hospitali", "Health / Medical")
    "pharmacy" -> tr(lang, "Dawa / Famasi", "Pharmacy")
    "fitness" -> tr(lang, "Mazoezi / Gym", "Fitness / Gym")
    "spa" -> tr(lang, "Saluni / Urembo", "Salon / Beauty")
    "checkroom" -> tr(lang, "Mavazi / Nguo", "Clothing / Fashion")
    "child" -> tr(lang, "Watoto / Familia", "Children / Family")
    "build" -> tr(lang, "Matengenezo / Spea", "Repairs / Tools")
    "handyman" -> tr(lang, "Fundi / Ukarabati", "Handyman")
    "engineering" -> tr(lang, "Ujenzi / Vifaa", "Construction")
    "factory" -> tr(lang, "Kiwanda / Uzalishaji", "Factory")
    "agriculture" -> tr(lang, "Kilimo / Mazao", "Agriculture")
    "eco" -> tr(lang, "Mbegu / Mbolea", "Eco / Farming")
    "pets" -> tr(lang, "Mifugo / Wanyama", "Livestock / Pets")
    "school" -> tr(lang, "Elimu / Shule", "Education / School")
    "book" -> tr(lang, "Vitabu / Mafunzo", "Books / Courses")
    "campaign" -> tr(lang, "Masoko / Matangazo", "Marketing / Ads")
    "camera" -> tr(lang, "Picha / Video", "Photo / Media")
    "music" -> tr(lang, "Burudani / Muziki", "Music / Audio")
    "tv" -> tr(lang, "King'amuzi / TV", "TV / Subscription")
    "sports" -> tr(lang, "Michezo", "Sports")
    "shield" -> tr(lang, "Ulinzi / Bima", "Security / Shield")
    "lock" -> tr(lang, "Usalama / Vault", "Lock / Safety")
    "gift" -> tr(lang, "Zawadi / Bonasi", "Gift / Bonus")
    "charity" -> tr(lang, "Michango / Sadaka", "Charity / Giving")
    "star" -> tr(lang, "Maalum / Bora", "Special / Star")
    else -> tr(lang, "Lebo / Kundi", "Tag / Category")
}

fun categoryIconForName(categoryName: String): ImageVector {
    val lower = categoryName.trim().lowercase(Locale.ROOT)
    return when {
        lower.contains("kodi ya pango") || lower.contains("nyumbani") || lower.contains("pango") || lower.contains("rent") || lower.contains("household") -> Icons.Rounded.HomeWork
        lower.contains("umeme") || lower.contains("luku") || lower.contains("utilities") -> Icons.Rounded.Bolt
        lower.contains("maji") || lower.contains("dawasa") || lower.contains("water") -> Icons.Rounded.WaterDrop
        lower.contains("mtandao") || lower.contains("internet") || lower.contains("wifi") -> Icons.Rounded.Wifi
        lower.contains("simu") || lower.contains("vocha") || lower.contains("phone") -> Icons.Rounded.PhoneAndroid
        lower.contains("mishahara") || lower.contains("mshahara") || lower.contains("posho") || lower.contains("salar") || lower.contains("payroll") -> Icons.Rounded.Groups
        lower.contains("manunuzi") || lower.contains("stock") || lower.contains("inventory") -> Icons.Rounded.Inventory2
        lower.contains("mauzo") || lower.contains("duka") || lower.contains("sales") -> Icons.Rounded.Storefront
        lower.contains("huduma") || lower.contains("service") -> Icons.Rounded.WorkOutline
        lower.contains("ushauri") || lower.contains("consult") -> Icons.Rounded.Handshake
        lower.contains("kamisheni") || lower.contains("commission") -> Icons.AutoMirrored.Rounded.TrendingUp
        lower.contains("riba") || lower.contains("gawio") || lower.contains("dividend") -> Icons.Rounded.Analytics
        lower.contains("usafiri") || lower.contains("mizigo") || lower.contains("transport") || lower.contains("delivery") -> Icons.Rounded.LocalShipping
        lower.contains("mafuta") || lower.contains("fuel") -> Icons.Rounded.LocalGasStation
        lower.contains("chakula") || lower.contains("food") -> Icons.Rounded.Restaurant
        lower.contains("kahawa") || lower.contains("chai") || lower.contains("coffee") -> Icons.Rounded.LocalCafe
        lower.contains("matengenezo") || lower.contains("maintenance") -> Icons.Rounded.Build
        lower.contains("ukarabati") || lower.contains("fundi") -> Icons.Rounded.Handyman
        lower.contains("ujenzi") || lower.contains("construction") -> Icons.Rounded.Engineering
        lower.contains("kilimo") || lower.contains("mazao") || lower.contains("mifugo") || lower.contains("agriculture") -> Icons.Rounded.Agriculture
        lower.contains("masoko") || lower.contains("matangazo") || lower.contains("marketing") -> Icons.Rounded.Campaign
        lower.contains("leseni") || lower.contains("sheria") || lower.contains("license") -> Icons.Rounded.Gavel
        lower.contains("kodi") || lower.contains("vibali") || lower.contains("tra") || lower.contains("tax") -> Icons.Rounded.AccountBalance
        lower.contains("makato") || lower.contains("kadi") || lower.contains("fees") -> Icons.Rounded.CreditCard
        lower.contains("ulinzi") || lower.contains("security") -> Icons.Rounded.Security
        lower.contains("usafi") || lower.contains("mazingira") || lower.contains("cleaning") -> Icons.Rounded.CleaningServices
        lower.contains("afya") || lower.contains("bima") || lower.contains("health") || lower.contains("insurance") -> Icons.Rounded.MedicalServices
        lower.contains("dawa") || lower.contains("pharmacy") -> Icons.Rounded.LocalPharmacy
        lower.contains("mavazi") || lower.contains("nguo") || lower.contains("saluni") || lower.contains("fashion") -> Icons.Rounded.Checkroom
        lower.contains("elimu") || lower.contains("mafunzo") || lower.contains("shule") || lower.contains("ada") || lower.contains("school") -> Icons.Rounded.School
        lower.contains("safari") || lower.contains("malazi") || lower.contains("hotel") || lower.contains("travel") -> Icons.Rounded.Flight
        lower.contains("ruzuku") || lower.contains("michango") || lower.contains("sadaka") || lower.contains("charity") -> Icons.Rounded.VolunteerActivism
        lower.contains("zawadi") || lower.contains("bonasi") || lower.contains("gift") -> Icons.Rounded.CardGiftcard
        lower.contains("mkopo") || lower.contains("marejesho") || lower.contains("loan") -> Icons.Rounded.Payments
        lower.contains("ofisi") || lower.contains("office") -> Icons.Rounded.LaptopMac
        lower.contains("akiba") || lower.contains("saving") -> Icons.Rounded.Savings
        lower.contains("bili") || lower.contains("ankara") || lower.contains("bill") || lower.contains("invoice") -> Icons.AutoMirrored.Rounded.ReceiptLong
        else -> Icons.AutoMirrored.Rounded.Label
    }
}

private data class IconDomainGroup(
    val id: String,
    val labelSw: String,
    val labelEn: String,
    val keys: List<String>
)

private val iconDomainGroups: List<IconDomainGroup> = listOf(
    IconDomainGroup(
        id = "all",
        labelSw = "Zote",
        labelEn = "All",
        keys = CategoryAnalyticsEngine.iconKeyOptions
    ),
    IconDomainGroup(
        id = "commerce",
        labelSw = "Biashara & Duka",
        labelEn = "Shop & Sales",
        keys = listOf("store", "cart", "shop_bag", "inventory", "qr", "sell", "loyalty", "pos")
    ),
    IconDomainGroup(
        id = "finance",
        labelSw = "Fedha & Kodi",
        labelEn = "Finance & Tax",
        keys = listOf("payments", "bank", "card", "wallet", "savings", "monetization", "receipt", "trend", "analytics", "percent", "currency")
    ),
    IconDomainGroup(
        id = "work",
        labelSw = "Kazi & Ofisi",
        labelEn = "Work & Office",
        keys = listOf("work", "handshake", "people", "person", "badge", "laptop", "print", "calendar", "description", "gavel")
    ),
    IconDomainGroup(
        id = "home",
        labelSw = "Nyumbani & Bili",
        labelEn = "Home & Utilities",
        keys = listOf("home", "apartment", "bolt", "water", "wifi", "phone", "solar", "fire", "cleaning", "yard", "chair")
    ),
    IconDomainGroup(
        id = "transport",
        labelSw = "Usafiri & Chakula",
        labelEn = "Transport & Food",
        keys = listOf("truck", "car", "bike", "bus", "flight", "fuel", "route", "food", "coffee", "bakery", "grocery", "hotel", "celebration")
    ),
    IconDomainGroup(
        id = "industry",
        labelSw = "Afya, Kilimo & Ujenzi",
        labelEn = "Health, Farm & Trades",
        keys = listOf("medical", "pharmacy", "fitness", "spa", "checkroom", "child", "build", "handyman", "engineering", "factory", "agriculture", "eco", "pets")
    ),
    IconDomainGroup(
        id = "education",
        labelSw = "Elimu, Masoko & Mengine",
        labelEn = "School, Ads & More",
        keys = listOf("school", "book", "campaign", "camera", "music", "tv", "sports", "shield", "lock", "gift", "charity", "star", "tag")
    )
)

fun parseHexColorSafe(hex: String, fallback: Color = Color(0xFF334B63)): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        val parsed = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or parsed).toInt())
            8 -> Color(parsed.toInt())
            else -> fallback
        }
    }.getOrDefault(fallback)
}

@Composable
fun accessibleCategoryAccent(hex: String): Color {
    val primaryFallback = MaterialTheme.colorScheme.primary
    val surfaceBg = MaterialTheme.colorScheme.surface
    return remember(hex, primaryFallback, surfaceBg) {
        val raw = parseHexColorSafe(hex, primaryFallback)
        ContrastAccessibility.ensureAccessibleForeground(
            preferred = raw,
            background = surfaceBg,
            minRatio = ContrastAccessibility.WCAG_AA_LARGE
        )
    }
}

@Composable
fun CategoryAnalyticsCard(
    report: CategoryAnalyticsReport,
    currency: String,
    language: AppLanguage,
    maxVisibleItems: Int = 6,
    onCategoryClick: ((categoryName: String, type: String) -> Unit)? = null,
    onManageCategories: (() -> Unit)? = null,
    onExportCategoryCsv: (() -> Unit)? = null
) {
    val colors = LocalMengiColors.current
    var showExpense by remember { mutableStateOf(true) }

    val items = if (showExpense) report.expenseBreakdown else report.incomeBreakdown
    val activeTotal = if (showExpense) report.totalExpense else report.totalIncome
    val visibleItems = remember(items, maxVisibleItems) { items.take(maxVisibleItems) }

    MengiCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(language, "Uchambuzi wa Makundi", "Category Breakdown"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Mapato na matumizi kwa makundi ya biashara",
                        "Grouped business income & expenses"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onExportCategoryCsv != null) {
                    Surface(
                        onClick = onExportCategoryCsv,
                        shape = CircleShape,
                        color = colors.subtleSurface,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("export_category_analytics_csv_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = tr(language, "Hamisha CSV ya makundi", "Export category CSV"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                if (onManageCategories != null) {
                    Surface(
                        onClick = onManageCategories,
                        shape = CircleShape,
                        color = colors.subtleSurface,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("manage_categories_icon_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = tr(language, "Simamia makundi", "Manage categories"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OneUiSegmentedTabs(
            options = listOf(
                tr(language, "Matumizi (${report.expenseBreakdown.size})", "Expenses (${report.expenseBreakdown.size})"),
                tr(language, "Mapato (${report.incomeBreakdown.size})", "Income (${report.incomeBreakdown.size})")
            ),
            selectedIndex = if (showExpense) 0 else 1,
            onSelect = { showExpense = it == 0 },
            testTags = listOf("analytics_tab_expense", "analytics_tab_income")
        )

        Spacer(Modifier.height(14.dp))

        if (visibleItems.isEmpty()) {
            Surface(
                color = colors.subtleSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        language,
                        "Hakuna miamala katika kipindi hiki bado.",
                        "No categorized transactions in this period yet."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showExpense) {
                        tr(language, "Jumla ya Matumizi", "Total Expenses")
                    } else {
                        tr(language, "Jumla ya Mapato", "Total Income")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatMoney(activeTotal, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (showExpense) colors.expense else colors.income
                )
            }

            Spacer(Modifier.height(10.dp))

            // Multi-Segment One UI Pill Proportion Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                visibleItems.forEach { item ->
                    val segColor = accessibleCategoryAccent(item.colorHex)
                    val weight = (item.sharePercent / 100f).coerceAtLeast(0.03f)
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxHeight()
                            .background(segColor)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                visibleItems.forEach { item ->
                    CategoryBreakdownRow(
                        item = item,
                        currency = currency,
                        language = language,
                        onClick = onCategoryClick?.let { cb -> { cb(item.categoryName, item.type) } }
                    )
                }
            }

            if (items.size > visibleItems.size) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr(
                        language,
                        "+ makundi mengine ${items.size - visibleItems.size}",
                        "+ ${items.size - visibleItems.size} more categories"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRow(
    item: CategoryBreakdownItem,
    currency: String,
    language: AppLanguage,
    onClick: (() -> Unit)?
) {
    val colors = LocalMengiColors.current
    val accent = accessibleCategoryAccent(item.colorHex)
    val shareFraction = remember(item.sharePercent) {
        (item.sharePercent / 100f).coerceIn(0.02f, 1f)
    }
    val displayCategory = remember(item.categoryName, language) {
        FormatUtils.localizedCategory(item.categoryName, language)
    }
    val formattedTotal = remember(item.totalAmount, currency) {
        FormatUtils.formatCompactMoney(item.totalAmount, currency)
    }
    val formattedShare = remember(item.sharePercent) {
        String.format(Locale.US, "%.1f%%", item.sharePercent)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(vertical = 3.dp, horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val surfaceColor = MaterialTheme.colorScheme.surface
            val solidIconTileBg = remember(surfaceColor, accent, colors.isDark) {
                lerp(surfaceColor, accent, if (colors.isDark) 0.24f else 0.14f)
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(solidIconTileBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconForKey(item.iconKey),
                    contentDescription = displayCategory,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayCategory,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val countLabel = tr(
                    language,
                    "${item.transactionCount} miamala",
                    "${item.transactionCount} ${if (item.transactionCount == 1) "entry" else "entries"}"
                )
                val budgetNote = if (item.monthlyBudget > 0.0) {
                    val pct = (item.budgetRatio * 100f).toInt()
                    " · " + tr(language, "Bajeti $pct%", "Budget $pct%")
                } else ""
                Text(
                    text = countLabel + budgetNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.isOverBudget) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedTotal,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formattedShare,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(colors.subtleSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(shareFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryManagerSheet(
    categories: List<TransactionCategoryEntity>,
    initialType: String = "expense",
    currency: String = "TZS",
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSaveCategory: (TransactionCategoryEntity, previousName: String?) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    onRestoreDefaults: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val colors = LocalMengiColors.current

    var activeType by remember(initialType) { mutableStateOf(initialType) }
    var editing by remember { mutableStateOf<TransactionCategoryEntity?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var iconKey by remember { mutableStateOf("tag") }
    var selectedIconDomain by remember { mutableStateOf("all") }
    var showAllIconsExpanded by remember { mutableStateOf(false) }
    var colorHex by remember { mutableStateOf(CategoryAnalyticsEngine.paletteHexOptions.first()) }
    var budgetText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val visibleCats = remember(categories, activeType) {
        categories.filter { it.type == activeType }
    }

    val activeDomainKeys = remember(selectedIconDomain) {
        iconDomainGroups.firstOrNull { it.id == selectedIconDomain }?.keys
            ?: CategoryAnalyticsEngine.iconKeyOptions
    }

    fun resetForm() {
        editing = null
        nameInput = ""
        iconKey = "tag"
        colorHex = if (activeType == "income") "#2C4C70" else "#334B63"
        budgetText = ""
        errorText = null
    }
    val hasUnsavedInput = nameInput.isNotBlank() || budgetText.isNotBlank()

    Dialog(
        onDismissRequest = {
            if (!hasUnsavedInput) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !hasUnsavedInput,
            dismissOnClickOutside = !hasUnsavedInput,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 345.dp)
                .heightIn(max = 465.dp)
                .testTag("category_manager_small_dialog")
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "cat_mgr_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(language, "Simamia Makundi ya Biashara", "Manage Business Categories"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (onRestoreDefaults != null) {
                                FilledTonalButton(
                                    onClick = onRestoreDefaults,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("restore_default_categories_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Autorenew,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = tr(language, "Rudisha Yote", "Restore All"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("close_category_manager_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr(language, "Funga", "Close"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                    OneUiSegmentedTabs(
                        options = listOf(
                            tr(language, "Matumizi (${categories.count { !it.isIncome }})", "Expenses (${categories.count { !it.isIncome }})"),
                            tr(language, "Mapato (${categories.count { it.isIncome }})", "Income (${categories.count { it.isIncome }})")
                        ),
                        selectedIndex = if (activeType == "expense") 0 else 1,
                        onSelect = { idx ->
                            activeType = if (idx == 0) "expense" else "income"
                            resetForm()
                        },
                        testTags = listOf("cat_mgr_tab_expense", "cat_mgr_tab_income")
                    )

                    // Create / Edit Form Card
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (editing == null) {
                                        tr(language, "Ongeza Kundi Jipya", "Create New Category")
                                    } else {
                                        val editedDisplay = FormatUtils.localizedCategory(editing!!.name, language)
                                        tr(language, "Hariri Kundi: $editedDisplay", "Edit Category: $editedDisplay")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = categoryIconForKey(iconKey),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = categoryIconLabel(iconKey, language),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it; errorText = null },
                                label = { Text(tr(language, "Jina la kundi *", "Category name *")) },
                                placeholder = { Text(tr(language, "mf. Mafuta na Usafirishaji", "e.g. Fuel & Delivery")) },
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("category_name_input")
                            )

                            OutlinedTextField(
                                value = budgetText,
                                onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(tr(language, "Bajeti / Lengo la Mwezi (Hiari)", "Monthly Budget / Target (Optional)")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("category_budget_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(
                                        language,
                                        "Chagua Aikoni za Kila Aina (${activeDomainKeys.size}/${CategoryAnalyticsEngine.iconKeyOptions.size})",
                                        "Pick Any Icon (${activeDomainKeys.size}/${CategoryAnalyticsEngine.iconKeyOptions.size})"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = { showAllIconsExpanded = !showAllIconsExpanded },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("toggle_icon_grid_mode_btn")
                                ) {
                                    Text(
                                        text = if (showAllIconsExpanded) {
                                            tr(language, "Funga Gridi", "Compact")
                                        } else {
                                            tr(language, "Ona Zote", "Expand All")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Domain filter chips for browsing all 72 icon types effortlessly
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                iconDomainGroups.forEach { grp ->
                                    val selectedGroup = selectedIconDomain == grp.id
                                    FilterChip(
                                        selected = selectedGroup,
                                        onClick = { selectedIconDomain = grp.id },
                                        shape = CircleShape,
                                        label = {
                                            Text(
                                                text = "${tr(language, grp.labelSw, grp.labelEn)} (${grp.keys.size})",
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.testTag("icon_domain_${grp.id}")
                                    )
                                }
                            }

                            if (showAllIconsExpanded || selectedIconDomain != "all") {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    activeDomainKeys.forEach { key ->
                                        val selected = iconKey == key
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.surface
                                                )
                                                .border(
                                                    width = if (selected) 1.8.dp else 0.8.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder,
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable { iconKey = key }
                                                .testTag("pick_icon_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = categoryIconForKey(key),
                                                contentDescription = categoryIconLabel(key, language),
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                val iconRows = remember(activeDomainKeys) {
                                    val rowSize = (activeDomainKeys.size + 3) / 4
                                    activeDomainKeys.chunked(rowSize.coerceAtLeast(1))
                                }
                                Column(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    iconRows.forEach { rowKeys ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            rowKeys.forEach { key ->
                                                val selected = iconKey == key
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                                            else MaterialTheme.colorScheme.surface
                                                        )
                                                        .border(
                                                            width = if (selected) 1.8.dp else 0.8.dp,
                                                            color = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder,
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable { iconKey = key }
                                                        .testTag("pick_icon_$key"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = categoryIconForKey(key),
                                                        contentDescription = categoryIconLabel(key, language),
                                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = tr(language, "Chagua Rangi", "Pick Color"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CategoryAnalyticsEngine.paletteHexOptions.forEach { hex ->
                                    val swatch = remember(hex) { parseHexColorSafe(hex) }
                                    val selected = colorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else colors.cardBorder,
                                                shape = CircleShape
                                            )
                                            .clickable { colorHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (errorText != null) {
                                Text(
                                    text = errorText!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (editing != null) {
                                    OutlinedButton(
                                        onClick = { resetForm() },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text(tr(language, "Ghairi", "Cancel"))
                                    }
                                }
                                Button(
                                    onClick = {
                                        val clean = nameInput.trim()
                                        if (clean.length < 2) {
                                            errorText = tr(language, "Weka jina la kundi.", "Enter a valid category name.")
                                            return@Button
                                        }
                                        val budgetVal = budgetText.toDoubleOrNull() ?: 0.0
                                        val current = editing
                                        val entity = (current ?: TransactionCategoryEntity(
                                            id = "",
                                            name = clean,
                                            type = activeType
                                        )).copy(
                                            name = clean,
                                            type = activeType,
                                            iconKey = iconKey,
                                            colorHex = colorHex,
                                            monthlyBudget = budgetVal
                                        )
                                        onSaveCategory(entity, current?.name)
                                        resetForm()
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_category_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (editing == null) tr(language, "Ongeza", "Add Category")
                                        else tr(language, "Sasisha", "Update")
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Text(
                        text = tr(
                            language,
                            "Makundi yaliyopo (${visibleCats.size})",
                            "Existing categories (${visibleCats.size})"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            itemsIndexed(
                items = visibleCats,
                key = { _, cat -> cat.id },
                contentType = { _, _ -> "category_row" }
            ) { _, cat ->
                val accent = accessibleCategoryAccent(cat.colorHex)
                val surfaceColor = MaterialTheme.colorScheme.surface
                val solidTileBg = remember(surfaceColor, accent, colors.isDark) {
                    lerp(surfaceColor, accent, if (colors.isDark) 0.24f else 0.14f)
                }
                val displayName = remember(cat.name, language) {
                    FormatUtils.localizedCategory(cat.name, language)
                }
                val formattedBudget = remember(cat.monthlyBudget, currency) {
                    if (cat.monthlyBudget > 0.0) FormatUtils.formatCompactMoney(cat.monthlyBudget, currency) else ""
                }
                val isFallback = cat.name == "Mapato mengine" || cat.name == "Matumizi mengine" || cat.name == "Mengineyo"
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.subtleSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(solidTileBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIconForKey(cat.iconKey),
                                contentDescription = displayName,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (formattedBudget.isNotEmpty()) {
                                Text(
                                    text = tr(language, "Bajeti", "Budget") + ": $formattedBudget",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                editing = cat
                                nameInput = cat.name
                                iconKey = cat.iconKey
                                colorHex = cat.colorHex
                                budgetText = if (cat.monthlyBudget > 0.0) FormatUtils.formatEditableAmount(cat.monthlyBudget, currency) else ""
                                errorText = null
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = tr(language, "Hariri", "Edit"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!isFallback) {
                            IconButton(
                                onClick = { onDeleteCategory(cat.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = tr(language, "Futa", "Delete"),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "cat_mgr_footer") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Text(tr(language, "Funga", "Close"))
                    }
                }
            }
        }
        }
    }
}

/**
 * Pure Small-Size Pop-View Category Selector for Bills, Transactions, and Pending Transactions:
 * Displays a compact selector card showing the active category icon & name; tapping it opens
 * a small-size floating Pop-View Dialog (CompactCategoryGridPopDialog) with both a horizontal
 * line and a compact 3-column small grid.
 */
@Composable
fun CompactCategoryPickerField(
    label: String,
    categories: List<TransactionCategoryEntity>,
    selectedCategoryName: String,
    language: AppLanguage,
    onSelectCategory: (String) -> Unit,
    onOpenCategoryManager: (() -> Unit)? = null,
    newCategoryButtonTestTag: String = "editor_new_category_chip",
    popGridButtonTestTag: String = "editor_category_pop_grid_btn"
) {
    val colors = LocalMengiColors.current
    var showPopGrid by remember { mutableStateOf(false) }

    val selectedMeta = remember(categories, selectedCategoryName) {
        categories.firstOrNull { it.name.equals(selectedCategoryName, ignoreCase = true) }
    }
    val currentAccent = accessibleCategoryAccent(selectedMeta?.colorHex ?: "#2C4C70")
    val surfaceColor = MaterialTheme.colorScheme.surface
    val badgeBg = remember(surfaceColor, currentAccent, colors.isDark) {
        lerp(surfaceColor, currentAccent, if (colors.isDark) 0.26f else 0.14f)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (onOpenCategoryManager != null) {
                Surface(
                    onClick = onOpenCategoryManager,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag(newCategoryButtonTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr(language, "+ Kundi Jipya", "+ New Category"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Compact Pop-View Trigger Selector Card (no horizontal swipe clutter inside the form)
        Surface(
            onClick = { showPopGrid = true },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.2.dp, currentAccent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(popGridButtonTestTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedMeta != null) {
                                categoryIconForKey(selectedMeta.iconKey)
                            } else {
                                categoryIconForName(selectedCategoryName)
                            },
                            contentDescription = null,
                            tint = currentAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.localizedCategory(selectedCategoryName, language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr(
                                language,
                                "Pop-List ndogo (${categories.size} makundi)",
                                "Small Pop-List (${categories.size} categories)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr(language, "Chagua ▾", "Select ▾"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }

    if (showPopGrid) {
        CompactCategoryGridPopDialog(
            title = label,
            categories = categories,
            selectedCategoryName = selectedCategoryName,
            language = language,
            onSelectCategory = { picked ->
                onSelectCategory(picked)
                showPopGrid = false
            },
            onOpenCategoryManager = if (onOpenCategoryManager != null) {
                {
                    showPopGrid = false
                    onOpenCategoryManager()
                }
            } else {
                null
            },
            onDismiss = { showPopGrid = false }
        )
    }
}

@Composable
fun CompactCategoryGridPopDialog(
    title: String,
    categories: List<TransactionCategoryEntity>,
    selectedCategoryName: String,
    language: AppLanguage,
    onSelectCategory: (String) -> Unit,
    onOpenCategoryManager: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    var compactViewMode by remember { mutableStateOf("list") } // "list" | "grid" | "horizontal"
    val rows = remember(categories) { categories.chunked(3) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .heightIn(max = 365.dp)
                .testTag("compact_category_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Small-size Pop-List / Pop-View Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "Chagua Kundi", "Select Category"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Cycle between Pop-List (Orodha), Small Grid (Gridi), and Horizontal Line (Mstari)
                    Surface(
                        onClick = {
                            compactViewMode = when (compactViewMode) {
                                "list" -> "grid"
                                "grid" -> "horizontal"
                                else -> "list"
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.height(26.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = when (compactViewMode) {
                                    "list" -> tr(language, "Orodha", "List")
                                    "grid" -> tr(language, "Gridi", "Grid")
                                    else -> tr(language, "Mstari", "Line")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    if (onOpenCategoryManager != null) {
                        Surface(
                            onClick = onOpenCategoryManager,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.height(26.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = tr(language, "Kundi", "New"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(2.dp))
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Compact Horizontal Line Strip at top of Pop-View
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                        val accent = accessibleCategoryAccent(cat.colorHex)
                        Surface(
                            onClick = { onSelectCategory(cat.name) },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else colors.subtleSurface,
                            border = BorderStroke(
                                width = 0.8.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder
                            ),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIconForKey(cat.iconKey),
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else accent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = FormatUtils.localizedCategory(cat.name, language),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.cardBorder, thickness = 0.7.dp)

                when (compactViewMode) {
                    "list" -> {
                        // Small-Size Compact Vertical Pop-List
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            categories.forEach { cat ->
                                val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                                val accent = accessibleCategoryAccent(cat.colorHex)
                                val rowBg = if (selected) {
                                    lerp(surfaceColor, accent, if (colors.isDark) 0.28f else 0.15f)
                                } else {
                                    colors.subtleSurface
                                }
                                Surface(
                                    onClick = { onSelectCategory(cat.name) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = rowBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.3.dp else 0.7.dp,
                                        color = if (selected) accent else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(
                                                        lerp(surfaceColor, accent, if (colors.isDark) 0.25f else 0.14f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = categoryIconForKey(cat.iconKey),
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = FormatUtils.localizedCategory(cat.name, language),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "horizontal" -> {
                        // Multi-row horizontal scroll strips grouped by 6 items per line
                        val horizontalLines = remember(categories) { categories.chunked(6) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            horizontalLines.forEach { lineCats ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    lineCats.forEach { cat ->
                                        val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                                        val accent = accessibleCategoryAccent(cat.colorHex)
                                        Surface(
                                            onClick = { onSelectCategory(cat.name) },
                                            shape = CircleShape,
                                            color = if (selected) {
                                                lerp(surfaceColor, accent, if (colors.isDark) 0.30f else 0.16f)
                                            } else {
                                                colors.subtleSurface
                                            },
                                            border = BorderStroke(
                                                width = if (selected) 1.4.dp else 0.8.dp,
                                                color = if (selected) accent else colors.cardBorder
                                            ),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = categoryIconForKey(cat.iconKey),
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = FormatUtils.localizedCategory(cat.name, language),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Small-Size 3-Column Compact Grid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    rowItems.forEach { cat ->
                                        val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                                        val accent = accessibleCategoryAccent(cat.colorHex)
                                        val tileBg = if (selected) {
                                            lerp(surfaceColor, accent, if (colors.isDark) 0.30f else 0.16f)
                                        } else {
                                            colors.subtleSurface
                                        }
                                        Surface(
                                            onClick = { onSelectCategory(cat.name) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = tileBg,
                                            border = BorderStroke(
                                                width = if (selected) 1.4.dp else 0.8.dp,
                                                color = if (selected) accent else colors.cardBorder
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            lerp(surfaceColor, accent, if (colors.isDark) 0.25f else 0.14f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = categoryIconForKey(cat.iconKey),
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    text = FormatUtils.localizedCategory(cat.name, language),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


