package tz.mengidata.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Atm
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CarRepair
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.Carpenter
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Church
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ConnectingAirports
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Cottage
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Discount
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Liquor
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalCarWash
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.PriceCheck
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RamenDining
import androidx.compose.material.icons.rounded.RealEstateAgent
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.Villa
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Weekend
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import tz.mengidata.app.system.LocalDevicePerformance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mengidata.app.data.accounting.AutoAccountingEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsEngine
import tz.mengidata.app.data.accounting.CategoryAnalyticsReport
import tz.mengidata.app.data.accounting.CategoryBreakdownItem
import tz.mengidata.app.data.accounting.IdentityCheckResult
import tz.mengidata.app.data.accounting.UniqueIdentityGuard
import tz.mengidata.app.data.db.BillEntity
import tz.mengidata.app.data.db.SavingsGoalEntity
import tz.mengidata.app.data.db.TransactionCategoryEntity
import tz.mengidata.app.i18n.AppLanguage
import tz.mengidata.app.i18n.FormatUtils
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.ui.theme.ContrastAccessibility
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.ui.theme.heroDashboardBrush
import java.util.Locale

fun categoryIconForKey(key: String): ImageVector = when (key.trim().lowercase(Locale.ROOT)) {
    // Commerce, Sales & Retail
    "store" -> Icons.Rounded.Storefront
    "store_mall" -> Icons.Rounded.Store
    "cart" -> Icons.Rounded.ShoppingCart
    "shopping_basket" -> Icons.Rounded.ShoppingBasket
    "shop_bag" -> Icons.Rounded.ShoppingBag
    "inventory" -> Icons.Rounded.Inventory2
    "box_delivery" -> Icons.Rounded.MoveToInbox
    "qr" -> Icons.Rounded.QrCode2
    "sell" -> Icons.Rounded.Sell
    "local_offer" -> Icons.Rounded.LocalOffer
    "loyalty" -> Icons.Rounded.Loyalty
    "card_membership" -> Icons.Rounded.CardMembership
    "pos" -> Icons.Rounded.PointOfSale
    "barcode" -> Icons.Rounded.QrCodeScanner
    "redeem" -> Icons.Rounded.Redeem
    "diamond" -> Icons.Rounded.Diamond
    "warehouse" -> Icons.Rounded.Warehouse
    "mall" -> Icons.Rounded.LocalMall
    "discount" -> Icons.Rounded.Discount
    // Finance, Banking, Mobile Money & Tax
    "payments" -> Icons.Rounded.Payments
    "dollar" -> Icons.Rounded.AttachMoney
    "paid" -> Icons.Rounded.Paid
    "euro" -> Icons.Rounded.Euro
    "bank" -> Icons.Rounded.AccountBalance
    "card" -> Icons.Rounded.CreditCard
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "savings" -> Icons.Rounded.Savings
    "monetization" -> Icons.Rounded.MonetizationOn
    "receipt" -> Icons.AutoMirrored.Rounded.ReceiptLong
    "request_quote" -> Icons.Rounded.RequestQuote
    "price_check" -> Icons.Rounded.PriceCheck
    "credit_score" -> Icons.Rounded.CreditScore
    "trend" -> Icons.AutoMirrored.Rounded.TrendingUp
    "analytics" -> Icons.Rounded.Analytics
    "percent" -> Icons.Rounded.Percent
    "currency" -> Icons.Rounded.CurrencyExchange
    "atm" -> Icons.Rounded.Atm
    "pie_chart" -> Icons.Rounded.PieChart
    "bar_chart" -> Icons.Rounded.BarChart
    "calc" -> Icons.Rounded.Calculate
    "safe" -> Icons.Rounded.Shield
    "tax" -> Icons.Rounded.AccountBalance
    "mobile_money" -> Icons.Rounded.PhoneAndroid
    // Work, Services, Tech & Office
    "work" -> Icons.Rounded.WorkOutline
    "business_center" -> Icons.Rounded.BusinessCenter
    "handshake" -> Icons.Rounded.Handshake
    "people" -> Icons.Rounded.Groups
    "person" -> Icons.Rounded.Person
    "badge" -> Icons.Rounded.Badge
    "laptop" -> Icons.Rounded.LaptopMac
    "computer" -> Icons.Rounded.Computer
    "devices" -> Icons.Rounded.Devices
    "code" -> Icons.Rounded.Code
    "sim_card" -> Icons.Rounded.SimCard
    "router" -> Icons.Rounded.Router
    "print" -> Icons.Rounded.Print
    "calendar" -> Icons.Rounded.CalendarMonth
    "description" -> Icons.Rounded.Description
    "gavel" -> Icons.Rounded.Gavel
    "headset" -> Icons.Rounded.HeadsetMic
    "call" -> Icons.Rounded.Call
    "email" -> Icons.Rounded.Email
    "attach" -> Icons.Rounded.AttachFile
    "folder" -> Icons.Rounded.Folder
    "cloud" -> Icons.Rounded.Cloud
    // Home, Property & Utilities
    "home" -> Icons.Rounded.HomeWork
    "villa" -> Icons.Rounded.Villa
    "cottage" -> Icons.Rounded.Cottage
    "real_estate" -> Icons.Rounded.RealEstateAgent
    "apartment" -> Icons.Rounded.Apartment
    "bolt" -> Icons.Rounded.Bolt
    "water" -> Icons.Rounded.WaterDrop
    "wifi" -> Icons.Rounded.Wifi
    "phone" -> Icons.Rounded.PhoneAndroid
    "solar" -> Icons.Rounded.SolarPower
    "fire" -> Icons.Rounded.LocalFireDepartment
    "water_heater" -> Icons.Rounded.Thermostat
    "cleaning" -> Icons.Rounded.CleaningServices
    "yard" -> Icons.Rounded.Yard
    "chair" -> Icons.Rounded.Chair
    "weekend" -> Icons.Rounded.Weekend
    "bed" -> Icons.Rounded.Bed
    "kitchen" -> Icons.Rounded.Kitchen
    "bathtub" -> Icons.Rounded.Bathtub
    "laundry" -> Icons.Rounded.LocalLaundryService
    "ac" -> Icons.Rounded.AcUnit
    "key" -> Icons.Rounded.Key
    "lightbulb" -> Icons.Rounded.Lightbulb
    "trash" -> Icons.Rounded.Delete
    // Transport, Auto & Logistics
    "truck" -> Icons.Rounded.LocalShipping
    "car" -> Icons.Rounded.DirectionsCar
    "taxi" -> Icons.Rounded.LocalTaxi
    "commute" -> Icons.Rounded.Commute
    "car_repair" -> Icons.Rounded.CarRepair
    "car_wash" -> Icons.Rounded.LocalCarWash
    "bike" -> Icons.AutoMirrored.Rounded.DirectionsBike
    "bus" -> Icons.Rounded.DirectionsBus
    "flight" -> Icons.Rounded.Flight
    "airport" -> Icons.Rounded.ConnectingAirports
    "fuel" -> Icons.Rounded.LocalGasStation
    "ev_station" -> Icons.Rounded.EvStation
    "route" -> Icons.Rounded.Route
    "train" -> Icons.Rounded.Train
    "boat" -> Icons.Rounded.DirectionsBoat
    "motorcycle" -> Icons.Rounded.TwoWheeler
    "tractor" -> Icons.Rounded.Agriculture
    "parking" -> Icons.Rounded.LocalParking
    "luggage" -> Icons.Rounded.Luggage
    "map" -> Icons.Rounded.Map
    // Food, Cafe & Hospitality
    "food" -> Icons.Rounded.Restaurant
    "breakfast" -> Icons.Rounded.FreeBreakfast
    "lunch" -> Icons.Rounded.LunchDining
    "dinner" -> Icons.Rounded.DinnerDining
    "ramen" -> Icons.Rounded.RamenDining
    "coffee" -> Icons.Rounded.LocalCafe
    "bakery" -> Icons.Rounded.BakeryDining
    "grocery" -> Icons.Rounded.LocalGroceryStore
    "hotel" -> Icons.Rounded.Hotel
    "celebration" -> Icons.Rounded.Celebration
    "pizza" -> Icons.Rounded.LocalPizza
    "fastfood" -> Icons.Rounded.Fastfood
    "icecream" -> Icons.Rounded.Icecream
    "drink" -> Icons.Rounded.Liquor
    "local_bar" -> Icons.Rounded.LocalBar
    "cake" -> Icons.Rounded.Cake
    "soup" -> Icons.Rounded.SoupKitchen
    // Health, Care, Family, Faith & Fashion
    "medical" -> Icons.Rounded.MedicalServices
    "pharmacy" -> Icons.Rounded.LocalPharmacy
    "medication" -> Icons.Rounded.Medication
    "vaccines" -> Icons.Rounded.Vaccines
    "fitness" -> Icons.Rounded.FitnessCenter
    "self_care" -> Icons.Rounded.SelfImprovement
    "spa" -> Icons.Rounded.Spa
    "checkroom" -> Icons.Rounded.Checkroom
    "child" -> Icons.Rounded.ChildCare
    "family" -> Icons.Rounded.FamilyRestroom
    "hospital" -> Icons.Rounded.LocalHospital
    "heart" -> Icons.Rounded.Favorite
    "psychology" -> Icons.Rounded.Psychology
    "watch" -> Icons.Rounded.Watch
    "cut" -> Icons.Rounded.ContentCut
    "baby" -> Icons.Rounded.BabyChangingStation
    "church" -> Icons.Rounded.Church
    "mosque" -> Icons.Rounded.Mosque
    // Industry, Construction, Farming & Livestock
    "build" -> Icons.Rounded.Build
    "handyman" -> Icons.Rounded.Handyman
    "construction" -> Icons.Rounded.Construction
    "carpenter" -> Icons.Rounded.Carpenter
    "architecture" -> Icons.Rounded.Architecture
    "engineering" -> Icons.Rounded.Engineering
    "factory" -> Icons.Rounded.Factory
    "agriculture" -> Icons.Rounded.Agriculture
    "eco" -> Icons.Rounded.Eco
    "florist" -> Icons.Rounded.LocalFlorist
    "park" -> Icons.Rounded.Park
    "pets" -> Icons.Rounded.Pets
    "hardware" -> Icons.Rounded.Hardware
    "plumbing" -> Icons.Rounded.Plumbing
    "electrical" -> Icons.Rounded.ElectricalServices
    "paint" -> Icons.Rounded.FormatPaint
    "forest" -> Icons.Rounded.Forest
    "precision" -> Icons.Rounded.PrecisionManufacturing
    // Education, Media, Marketing & Security
    "school" -> Icons.Rounded.School
    "book" -> Icons.AutoMirrored.Rounded.MenuBook
    "science" -> Icons.Rounded.Science
    "newspaper" -> Icons.Rounded.Newspaper
    "campaign" -> Icons.Rounded.Campaign
    "camera" -> Icons.Rounded.PhotoCamera
    "music" -> Icons.Rounded.MusicNote
    "headphones" -> Icons.Rounded.Headphones
    "podcasts" -> Icons.Rounded.Podcasts
    "tv" -> Icons.Rounded.Tv
    "sports" -> Icons.Rounded.SportsSoccer
    "shield" -> Icons.Rounded.Security
    "lock" -> Icons.Rounded.Lock
    "gift" -> Icons.Rounded.CardGiftcard
    "charity" -> Icons.Rounded.VolunteerActivism
    "star" -> Icons.Rounded.Star
    "auto_awesome" -> Icons.Rounded.AutoAwesome
    "gamepad" -> Icons.Rounded.SportsEsports
    "movie" -> Icons.Rounded.Movie
    "mic" -> Icons.Rounded.Mic
    "trophy" -> Icons.Rounded.EmojiEvents
    "verified" -> Icons.Rounded.Verified
    "fingerprint" -> Icons.Rounded.Fingerprint
    else -> Icons.AutoMirrored.Rounded.Label
}

fun categoryIconLabel(key: String, lang: AppLanguage): String = when (key.trim().lowercase(Locale.ROOT)) {
    "store" -> tr(lang, "Duka / Mauzo", "Shop / Store")
    "store_mall" -> tr(lang, "Duka Kuu", "Retail Store")
    "cart" -> tr(lang, "Kikapu / Ununuzi", "Shopping Cart")
    "shopping_basket" -> tr(lang, "Kikapu cha Soko", "Market Basket")
    "shop_bag" -> tr(lang, "Bidhaa / Mfuko", "Shopping Bag")
    "inventory" -> tr(lang, "Mzigo / Stoo", "Inventory / Stock")
    "box_delivery" -> tr(lang, "Mzigo Unaoingia", "Incoming Goods")
    "qr" -> tr(lang, "Lipa Namba / QR", "QR / Merchant")
    "sell" -> tr(lang, "Bei / Punguzo", "Price / Sale")
    "local_offer" -> tr(lang, "Lebo ya Bei", "Price Tag")
    "loyalty" -> tr(lang, "Wateja / Zawadi", "Loyalty")
    "card_membership" -> tr(lang, "Uanachama / Kadi", "Membership")
    "pos" -> tr(lang, "Mashine ya Mauzo", "POS Terminal")
    "barcode" -> tr(lang, "Skana / Barcode", "Barcode Scanner")
    "redeem" -> tr(lang, "Vocha / Zawadi", "Redeem / Voucher")
    "diamond" -> tr(lang, "Bidhaa za Thamani", "Luxury / Diamond")
    "warehouse" -> tr(lang, "Godown / Bohari", "Warehouse")
    "mall" -> tr(lang, "Supermarket / Mall", "Shopping Mall")
    "discount" -> tr(lang, "Ofa / Punguzo", "Discount / Offer")
    "payments" -> tr(lang, "Malipo / Pesa", "Payments / Cash")
    "dollar" -> tr(lang, "Dola / Fedha Taslimu", "USD / Cash")
    "paid" -> tr(lang, "Pesa Taslimu", "Paid Cash")
    "euro" -> tr(lang, "Fedha za Kigeni", "Foreign Currency")
    "bank" -> tr(lang, "Benki / Kodi", "Bank / Tax")
    "card" -> tr(lang, "Kadi / Makato", "Card / Fees")
    "wallet" -> tr(lang, "Pochi / Salio", "Wallet")
    "savings" -> tr(lang, "Akiba", "Savings")
    "monetization" -> tr(lang, "Sarafu / Faida", "Coins / Profit")
    "receipt" -> tr(lang, "Risiti / Bili", "Receipt / Bill")
    "request_quote" -> tr(lang, "Nukuu / Bei", "Quote / Estimate")
    "price_check" -> tr(lang, "Malipo Tayari", "Paid / Verified")
    "credit_score" -> tr(lang, "Mkopo / Marejesho", "Credit / Loan")
    "trend" -> tr(lang, "Kamisheni / Ukuaji", "Growth / Trend")
    "analytics" -> tr(lang, "Uchambuzi / Gawio", "Analytics / Dividend")
    "percent" -> tr(lang, "Asilimia / Riba", "Percent / Interest")
    "currency" -> tr(lang, "Kubadili Fedha", "Currency Exchange")
    "atm" -> tr(lang, "ATM / Kutoa Pesa", "ATM Withdrawal")
    "pie_chart" -> tr(lang, "Mgao / Hisa", "Shares / Pie Chart")
    "bar_chart" -> tr(lang, "Takwimu / Ripoti", "Statistics / Bar Chart")
    "calc" -> tr(lang, "Mahesabu / Bajeti", "Calculator / Budget")
    "safe" -> tr(lang, "Hazina / Bima", "Vault / Safe")
    "tax" -> tr(lang, "TRA / Ushuru", "Tax / Duty")
    "mobile_money" -> tr(lang, "M-Pesa / Simu Pesa", "Mobile Money")
    "work" -> tr(lang, "Kazi / Huduma", "Work / Service")
    "business_center" -> tr(lang, "Mkoba / Biashara", "Business Briefcase")
    "handshake" -> tr(lang, "Ushauri / Mkataba", "Consulting / Deal")
    "people" -> tr(lang, "Wafanyakazi / Timu", "Staff / Team")
    "person" -> tr(lang, "Mtu Binafsi", "Individual")
    "badge" -> tr(lang, "Kitambulisho / Ajira", "Staff Badge")
    "laptop" -> tr(lang, "Ofisi / Kompyuta", "Office / Laptop")
    "computer" -> tr(lang, "Kompyuta / IT", "Desktop / IT")
    "devices" -> tr(lang, "Vifaa vya Kielektroniki", "Electronics")
    "code" -> tr(lang, "Programu / Software", "Software / Tech")
    "sim_card" -> tr(lang, "Laini / Bando", "SIM / Bundle")
    "router" -> tr(lang, "Rauta / Fiber", "Router / Fiber")
    "print" -> tr(lang, "Stationery / Printa", "Printing")
    "calendar" -> tr(lang, "Ratiba / Mwezi", "Calendar")
    "description" -> tr(lang, "Nyaraka / Ripoti", "Documents")
    "gavel" -> tr(lang, "Sheria / Leseni", "Legal / License")
    "headset" -> tr(lang, "Huduma kwa Wateja", "Customer Support")
    "call" -> tr(lang, "Simu ya Biashara", "Phone Call")
    "email" -> tr(lang, "Barua Pepe", "Email")
    "attach" -> tr(lang, "Viambatanisho", "Attachments")
    "folder" -> tr(lang, "Faili / Kumbukumbu", "Files / Archive")
    "cloud" -> tr(lang, "Mfumo / Cloud", "Cloud / Hosting")
    "home" -> tr(lang, "Nyumbani / Pango", "Home / Rent")
    "villa" -> tr(lang, "Nyumba / Makazi", "House / Villa")
    "cottage" -> tr(lang, "Makazi / Shamba", "Cottage / Home")
    "real_estate" -> tr(lang, "Dalali / Mali", "Real Estate")
    "apartment" -> tr(lang, "Jengo / Ofisi", "Building / Office")
    "bolt" -> tr(lang, "Umeme / LUKU", "Electricity")
    "water" -> tr(lang, "Maji / DAWASA", "Water")
    "wifi" -> tr(lang, "Mtandao / Wi-Fi", "Internet / Wi-Fi")
    "phone" -> tr(lang, "Simu / Vocha", "Phone / Airtime")
    "solar" -> tr(lang, "Sola / Nishati", "Solar Power")
    "fire" -> tr(lang, "Gesi / Jiko", "Gas / Cooking")
    "water_heater" -> tr(lang, "Joto / Nishati", "Thermostat / Energy")
    "cleaning" -> tr(lang, "Usafi", "Cleaning")
    "yard" -> tr(lang, "Bustani / Mazingira", "Garden / Yard")
    "chair" -> tr(lang, "Samani / Viti", "Furniture")
    "weekend" -> tr(lang, "Sebule / Samani", "Living Room")
    "bed" -> tr(lang, "Chumba / Samani", "Bedroom / Bedding")
    "kitchen" -> tr(lang, "Vyombo / Jikoni", "Kitchen / Appliances")
    "bathtub" -> tr(lang, "Bafu / Usafi", "Bathroom")
    "laundry" -> tr(lang, "Kufulia / Dobi", "Laundry")
    "ac" -> tr(lang, "Kiyoyozi / AC", "Air Conditioning")
    "key" -> tr(lang, "Funguo / Kodi", "Keys / Lease")
    "lightbulb" -> tr(lang, "Taa / Ubunifu", "Lighting")
    "trash" -> tr(lang, "Taka / Usafi", "Waste / Trash")
    "truck" -> tr(lang, "Usafiri / Mizigo", "Transport / Truck")
    "car" -> tr(lang, "Gari / Taxi", "Car / Ride")
    "taxi" -> tr(lang, "Teksi / Uber / Bolt", "Taxi / Ride-hail")
    "commute" -> tr(lang, "Usafiri wa Kila Siku", "Daily Commute")
    "car_repair" -> tr(lang, "Gereji / Gari", "Auto Garage")
    "car_wash" -> tr(lang, "Kuosha Gari", "Car Wash")
    "bike" -> tr(lang, "Baiskeli", "Bicycle")
    "bus" -> tr(lang, "Basi / Nauli", "Bus / Commute")
    "flight" -> tr(lang, "Safari / Ndege", "Travel / Flight")
    "airport" -> tr(lang, "Tiketi ya Ndege", "Air Travel")
    "fuel" -> tr(lang, "Mafuta / Sheli", "Fuel / Petrol")
    "ev_station" -> tr(lang, "Chaji / Nishati", "Charging Station")
    "route" -> tr(lang, "Usambazaji / Njia", "Delivery Route")
    "train" -> tr(lang, "Treni / SGR", "Train / Rail")
    "boat" -> tr(lang, "Meli / Bandari", "Ship / Marine")
    "motorcycle" -> tr(lang, "Bodaboda / Pikipiki", "Motorcycle / Courier")
    "tractor" -> tr(lang, "Trekta / Mashine", "Tractor / Heavy")
    "parking" -> tr(lang, "Maegesho / Ushuru", "Parking / Toll")
    "luggage" -> tr(lang, "Mizigo ya Safari", "Luggage")
    "map" -> tr(lang, "Ramani / Safari", "Map / Trip")
    "food" -> tr(lang, "Chakula / Mgahawa", "Food / Dining")
    "breakfast" -> tr(lang, "Kiamsha Kinywa", "Breakfast")
    "lunch" -> tr(lang, "Chakula cha Mchana", "Lunch")
    "dinner" -> tr(lang, "Chakula cha Jioni", "Dinner")
    "ramen" -> tr(lang, "Chakula Moto", "Hot Meal")
    "coffee" -> tr(lang, "Chai / Kahawa", "Tea / Coffee")
    "bakery" -> tr(lang, "Vitafunwa / Mkate", "Bakery")
    "grocery" -> tr(lang, "Soko / Mboga", "Groceries")
    "hotel" -> tr(lang, "Malazi / Hoteli", "Hotel / Lodging")
    "celebration" -> tr(lang, "Sherehe / Tukio", "Events")
    "pizza" -> tr(lang, "Pizza / Chakula", "Pizza / Snacks")
    "fastfood" -> tr(lang, "Chipsi / Burger", "Fast Food")
    "icecream" -> tr(lang, "Ice Cream / Tamu", "Desserts / Ice Cream")
    "drink" -> tr(lang, "Vinywaji / Soda", "Drinks / Beverages")
    "local_bar" -> tr(lang, "Vinywaji / Starehe", "Bar / Refreshments")
    "cake" -> tr(lang, "Keki / Sikukuu", "Cake / Birthday")
    "soup" -> tr(lang, "Supu / Chakula", "Soup / Catering")
    "medical" -> tr(lang, "Afya / Hospitali", "Health / Medical")
    "pharmacy" -> tr(lang, "Dawa / Famasi", "Pharmacy")
    "medication" -> tr(lang, "Vidonge / Dawa", "Medication")
    "vaccines" -> tr(lang, "Chanjo / Sindano", "Vaccines / Clinic")
    "fitness" -> tr(lang, "Mazoezi / Gym", "Fitness / Gym")
    "self_care" -> tr(lang, "Mapumziko / Afya", "Wellness / Rest")
    "spa" -> tr(lang, "Saluni / Urembo", "Salon / Beauty")
    "checkroom" -> tr(lang, "Mavazi / Nguo", "Clothing / Fashion")
    "child" -> tr(lang, "Watoto / Familia", "Children / Family")
    "family" -> tr(lang, "Familia", "Family")
    "hospital" -> tr(lang, "Kliniki / Matibabu", "Clinic / Hospital")
    "heart" -> tr(lang, "Ustawi / Afya", "Wellness / Care")
    "psychology" -> tr(lang, "Ushauri / Afya", "Counseling")
    "watch" -> tr(lang, "Saa / Mapambo", "Watch / Accessories")
    "cut" -> tr(lang, "Kinyozi / Kushona", "Barber / Tailor")
    "baby" -> tr(lang, "Mahitaji ya Mtoto", "Baby Care")
    "church" -> tr(lang, "Kanisa / Sadaka", "Church / Tithe")
    "mosque" -> tr(lang, "Msikiti / Zaka", "Mosque / Zakat")
    "build" -> tr(lang, "Matengenezo / Spea", "Repairs / Tools")
    "handyman" -> tr(lang, "Fundi / Ukarabati", "Handyman")
    "construction" -> tr(lang, "Vifaa vya Ujenzi", "Construction Tools")
    "carpenter" -> tr(lang, "Seremala / Mbao", "Carpentry")
    "architecture" -> tr(lang, "Ramani / Usanifu", "Architecture")
    "engineering" -> tr(lang, "Ujenzi / Vifaa", "Construction")
    "factory" -> tr(lang, "Kiwanda / Uzalishaji", "Factory")
    "agriculture" -> tr(lang, "Kilimo / Mazao", "Agriculture")
    "eco" -> tr(lang, "Mbegu / Mbolea", "Eco / Farming")
    "florist" -> tr(lang, "Maua / Miche", "Florist / Plants")
    "park" -> tr(lang, "Miti / Mazingira", "Nature / Park")
    "pets" -> tr(lang, "Mifugo / Wanyama", "Livestock / Pets")
    "hardware" -> tr(lang, "Vifaa vya Ujenzi", "Hardware Store")
    "plumbing" -> tr(lang, "Bomba / Maji", "Plumbing")
    "electrical" -> tr(lang, "Fundi Umeme", "Electrical Work")
    "paint" -> tr(lang, "Rangi / Mapambo", "Painting")
    "forest" -> tr(lang, "Mbao / Misitu", "Timber / Forestry")
    "precision" -> tr(lang, "Mashine / Kiwanda", "Machinery")
    "school" -> tr(lang, "Elimu / Shule", "Education / School")
    "book" -> tr(lang, "Vitabu / Mafunzo", "Books / Courses")
    "science" -> tr(lang, "Maabara / Sayansi", "Lab / Science")
    "newspaper" -> tr(lang, "Magazeti / Habari", "News / Press")
    "campaign" -> tr(lang, "Masoko / Matangazo", "Marketing / Ads")
    "camera" -> tr(lang, "Picha / Video", "Photo / Media")
    "music" -> tr(lang, "Burudani / Muziki", "Music / Audio")
    "headphones" -> tr(lang, "Sauti / Vifaa", "Headphones / Audio")
    "podcasts" -> tr(lang, "Redio / Podcast", "Podcast / Broadcast")
    "tv" -> tr(lang, "King'amuzi / TV", "TV / Subscription")
    "sports" -> tr(lang, "Michezo", "Sports")
    "shield" -> tr(lang, "Ulinzi / Bima", "Security / Shield")
    "lock" -> tr(lang, "Usalama / Vault", "Lock / Safety")
    "gift" -> tr(lang, "Zawadi / Bonasi", "Gift / Bonus")
    "charity" -> tr(lang, "Michango / Sadaka", "Charity / Giving")
    "star" -> tr(lang, "Maalum / Bora", "Special / Star")
    "auto_awesome" -> tr(lang, "Maalum / Premium", "Premium / Sparkle")
    "gamepad" -> tr(lang, "Michezo ya Video", "Gaming")
    "movie" -> tr(lang, "Sinema / Filamu", "Movies / Cinema")
    "mic" -> tr(lang, "Sauti / Tangazo", "Studio / Podcast")
    "trophy" -> tr(lang, "Tuzo / Ushindi", "Awards / Trophy")
    "verified" -> tr(lang, "Rasmi / Imethibitishwa", "Verified / Official")
    "fingerprint" -> tr(lang, "Utambulisho / Ulinzi", "Biometric / ID")
    else -> tr(lang, "Lebo / Kundi", "Tag / Category")
}

fun categoryIconForName(categoryName: String): ImageVector {
    val key = CategoryAnalyticsEngine.resolveSmartIconKey(categoryName, null)
    return categoryIconForKey(key)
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
        keys = listOf("store", "store_mall", "cart", "shopping_basket", "shop_bag", "inventory", "box_delivery", "qr", "sell", "local_offer", "loyalty", "card_membership", "pos", "barcode", "redeem", "diamond", "warehouse", "mall", "discount")
    ),
    IconDomainGroup(
        id = "finance",
        labelSw = "Fedha & Kodi",
        labelEn = "Finance & Tax",
        keys = listOf("payments", "dollar", "paid", "euro", "bank", "card", "wallet", "savings", "monetization", "receipt", "request_quote", "price_check", "credit_score", "trend", "analytics", "percent", "currency", "atm", "pie_chart", "bar_chart", "calc", "safe", "tax", "mobile_money")
    ),
    IconDomainGroup(
        id = "work",
        labelSw = "Kazi, Tech & Ofisi",
        labelEn = "Work, Tech & Office",
        keys = listOf("work", "business_center", "handshake", "people", "person", "badge", "laptop", "computer", "devices", "code", "sim_card", "router", "print", "calendar", "description", "gavel", "headset", "call", "email", "attach", "folder", "cloud")
    ),
    IconDomainGroup(
        id = "home",
        labelSw = "Nyumbani & Bili",
        labelEn = "Home & Utilities",
        keys = listOf("home", "villa", "cottage", "real_estate", "apartment", "bolt", "water", "wifi", "phone", "solar", "fire", "water_heater", "cleaning", "yard", "chair", "weekend", "bed", "kitchen", "bathtub", "laundry", "ac", "key", "lightbulb", "trash")
    ),
    IconDomainGroup(
        id = "transport",
        labelSw = "Usafiri & Chakula",
        labelEn = "Transport & Food",
        keys = listOf("truck", "car", "taxi", "commute", "car_repair", "car_wash", "bike", "bus", "flight", "airport", "fuel", "ev_station", "route", "train", "boat", "motorcycle", "tractor", "parking", "luggage", "map", "food", "breakfast", "lunch", "dinner", "ramen", "coffee", "bakery", "grocery", "hotel", "celebration", "pizza", "fastfood", "icecream", "drink", "local_bar", "cake", "soup")
    ),
    IconDomainGroup(
        id = "industry",
        labelSw = "Afya, Imani, Kilimo & Ujenzi",
        labelEn = "Health, Faith, Farm & Trades",
        keys = listOf("medical", "pharmacy", "medication", "vaccines", "fitness", "self_care", "spa", "checkroom", "child", "family", "hospital", "heart", "psychology", "watch", "cut", "baby", "church", "mosque", "build", "handyman", "construction", "carpenter", "architecture", "engineering", "factory", "agriculture", "eco", "florist", "park", "pets", "hardware", "plumbing", "electrical", "paint", "forest", "precision")
    ),
    IconDomainGroup(
        id = "education",
        labelSw = "Elimu, Masoko & Mengine",
        labelEn = "School, Ads & More",
        keys = listOf("school", "book", "science", "newspaper", "campaign", "camera", "music", "headphones", "podcasts", "tv", "sports", "shield", "lock", "gift", "charity", "star", "auto_awesome", "tag", "gamepad", "movie", "mic", "trophy", "verified", "fingerprint")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryAnalyticsCard(
    report: CategoryAnalyticsReport,
    currency: String,
    language: AppLanguage,
    maxVisibleItems: Int = 8,
    onCategoryClick: ((categoryName: String, type: String) -> Unit)? = null,
    onManageCategories: (() -> Unit)? = null,
    onExportCategoryCsv: (() -> Unit)? = null,
    onQuickCustomizeCategory: ((categoryName: String, type: String, iconKey: String, colorHex: String) -> Unit)? = null
) {
    val colors = LocalMengiColors.current
    var showExpense by remember { mutableStateOf(true) }
    var customizingItem by remember { mutableStateOf<CategoryBreakdownItem?>(null) }

    var localIconOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var localColorOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val rawItems = if (showExpense) {
        report.realExpenseBreakdown.ifEmpty { report.expenseBreakdown }
    } else {
        report.realIncomeBreakdown.ifEmpty { report.incomeBreakdown }
    }
    val items = remember(rawItems, localIconOverrides, localColorOverrides) {
        if (localIconOverrides.isEmpty() && localColorOverrides.isEmpty()) {
            rawItems
        } else {
            rawItems.map { item ->
                val key = "${item.type}:${item.categoryName.lowercase()}"
                item.copy(
                    iconKey = localIconOverrides[key] ?: item.iconKey,
                    colorHex = localColorOverrides[key] ?: item.colorHex
                )
            }
        }
    }
    val visibleItems = remember(items, maxVisibleItems) { items.take(maxVisibleItems) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AnalyticsHeroSummaryPanel(
            report = report,
            showExpense = showExpense,
            onSelectShowExpense = { showExpense = it },
            items = items,
            currency = currency,
            language = language,
            onCustomizeItem = { customizingItem = it },
            onManageCategories = onManageCategories,
            onExportCategoryCsv = onExportCategoryCsv
        )

        if (items.isNotEmpty()) {
            MengiCard(contentPadding = 0.dp) {
                visibleItems.forEachIndexed { idx, item ->
                    PremiumReveal(delayMillis = (idx * 30).coerceAtMost(120)) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            CategoryBreakdownRow(
                                item = item,
                                isTopRank = idx == 0,
                                currency = currency,
                                language = language,
                                onClick = onCategoryClick?.let { cb -> { cb(item.categoryName, item.type) } },
                                onCustomizeIconAndColor = { customizingItem = item }
                            )
                        }
                    }
                    if (idx < visibleItems.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                            thickness = 0.7.dp,
                            color = colors.cardBorder.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            if (items.size > maxVisibleItems) {
                Text(
                    text = tr(
                        language,
                        "+ makundi mengine ${items.size - maxVisibleItems}",
                        "+ ${items.size - maxVisibleItems} more categories"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }

    customizingItem?.let { target ->
        QuickCategoryIconColorPickerDialog(
            item = target,
            language = language,
            onApply = { newIconKey, newColorHex ->
                val mapKey = "${target.type}:${target.categoryName.lowercase()}"
                localIconOverrides = localIconOverrides + (mapKey to newIconKey)
                localColorOverrides = localColorOverrides + (mapKey to newColorHex)
                onQuickCustomizeCategory?.invoke(target.categoryName, target.type, newIconKey, newColorHex)
                customizingItem = null
            },
            onDismiss = { customizingItem = null }
        )
    }
}

/**
 * Obsidian Jet Black · Smoke Grey Analytics Hero Panel with animated Cherry Red partial neon edge,
 * live sweeping donut chart, animated totals, and interactive legend chips.
 */
@Composable
private fun AnalyticsHeroSummaryPanel(
    report: CategoryAnalyticsReport,
    showExpense: Boolean,
    onSelectShowExpense: (Boolean) -> Unit,
    items: List<CategoryBreakdownItem>,
    currency: String,
    language: AppLanguage,
    onCustomizeItem: (CategoryBreakdownItem) -> Unit,
    onManageCategories: (() -> Unit)?,
    onExportCategoryCsv: (() -> Unit)?
) {
    val colors = LocalMengiColors.current
    val activeTotal = if (showExpense) report.realOperatingExpense else report.realOperatingIncome
    val hasSavingsFlow = if (showExpense) report.totalSavingsOutflow > 0.005 else report.savingsWithdrawalsIn > 0.005
    val topCategory = items.firstOrNull()
    val totalEntries = remember(items) { items.sumOf { it.transactionCount } }
    val barItems = remember(items) { items.take(8) }
    val legendItems = remember(items) { items.take(8) }

    HeroDashboardCard(
        contentPadding = 18.dp,
        contentSpacing = 14.dp,
        modifier = Modifier.testTag("analytics_hero_card")
    ) {
                // Header Row: Unified Executive Eyebrow + Accessible Smoked Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroDashboardEyebrow(
                        icon = Icons.Rounded.Category,
                        text = tr(language, "UCHAMBUZI WA MAKUNDI", "CATEGORY ANALYTICS"),
                        subtitle = tr(
                            language,
                            "Gusa aikoni au rangi kubadilisha mwonekano",
                            "Tap any icon or color to customize"
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    if (onExportCategoryCsv != null || onManageCategories != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onExportCategoryCsv != null) {
                                androidx.compose.material3.IconButton(
                                    onClick = onExportCategoryCsv,
                                    modifier = Modifier.testTag("export_category_analytics_csv_btn")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.heroTileBg,
                                        border = BorderStroke(1.dp, colors.heroTileBorder),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.TableChart,
                                                contentDescription = tr(language, "Hamisha CSV ya makundi", "Export category CSV"),
                                                tint = Color(0xFFFFFFFF),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (onManageCategories != null) {
                                androidx.compose.material3.IconButton(
                                    onClick = onManageCategories,
                                    modifier = Modifier.testTag("manage_categories_icon_btn")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Category,
                                                contentDescription = tr(language, "Simamia makundi", "Manage categories"),
                                                tint = Color(0xFFFFFFFF),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Expense vs Income Segmented Switcher
                val expCount = report.realExpenseBreakdown.ifEmpty { report.expenseBreakdown }.size
                val incCount = report.realIncomeBreakdown.ifEmpty { report.incomeBreakdown }.size
                OneUiSegmentedTabs(
                    options = listOf(
                        tr(language, "Matumizi ($expCount)", "Expenses ($expCount)"),
                        tr(language, "Mapato ($incCount)", "Income ($incCount)")
                    ),
                    selectedIndex = if (showExpense) 0 else 1,
                    onSelect = { onSelectShowExpense(it == 0) },
                    testTags = listOf("analytics_tab_expense", "analytics_tab_income")
                )

                // Hero Visual Row: Animated Radial Donut Chart + Live KPI Summary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnimatedCategoryDonutChart(
                        items = barItems,
                        showExpense = showExpense,
                        totalCategoryCount = items.size,
                        language = language,
                        modifier = Modifier.size(116.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (showExpense) {
                                    tr(language, "Matumizi Halisi (bila Akiba)", "Real Expenses (Excl. Savings)")
                                } else {
                                    tr(language, "Mapato Halisi (bila Akiba)", "Real Income (Excl. Savings)")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD6D6DE)
                            )
                            AnimatedMoneyText(
                                amount = activeTotal,
                                currency = currency,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFFFFF)
                            )
                            if (hasSavingsFlow) {
                                val savNote = if (showExpense) {
                                    "${tr(language, "Akiba Iliyowekwa", "Savings Deposited")}: ${FormatUtils.formatCompactMoney(report.totalSavingsOutflow, currency)}"
                                } else {
                                    "${tr(language, "Toa Akiba", "Savings Withdrawn")}: +${FormatUtils.formatCompactMoney(report.savingsWithdrawalsIn, currency)}"
                                }
                                Text(
                                    text = savNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFC8C8D4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (topCategory != null) {
                            val topAccent = accessibleCategoryAccent(topCategory.colorHex)
                            val topName = FormatUtils.localizedCategory(topCategory.categoryName, language)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.heroTileBg,
                                border = BorderStroke(1.dp, colors.heroTileBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (showExpense) colors.expense else topAccent)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr(language, "Kundi Kuu · $totalEntries miamala", "Top · $totalEntries entries"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFD4D4DC),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$topName (${String.format(Locale.US, "%.0f%%", topCategory.sharePercent)})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFFFFF),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Real In vs Out Net Operating Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.heroTileBg,
                    border = BorderStroke(1.dp, colors.heroTileBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Kiliingia Halisi", "Real In"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD0D0DC),
                                maxLines = 1
                            )
                            Text(
                                text = FormatUtils.formatCompactMoney(report.realOperatingIncome, currency),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7FD9B3),
                                maxLines = 1
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(language, "Kilichotoka Halisi", "Real Out"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD0D0DC),
                                maxLines = 1
                            )
                            Text(
                                text = FormatUtils.formatCompactMoney(report.realOperatingExpense, currency),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF49AA8),
                                maxLines = 1
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = tr(language, "Baki Halisi", "Real Net"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD0D0DC),
                                maxLines = 1
                            )
                            Text(
                                text = FormatUtils.formatCompactMoney(report.realOperatingNet, currency),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFFFFF),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Multi-Segment Proportion Strip + Spacious Interactive Category Bar
                if (barItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.36f)),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        barItems.forEach { item ->
                            val segColor = accessibleCategoryAccent(item.colorHex)
                            val targetWeight = (item.sharePercent / 100f).coerceAtLeast(0.03f)
                            val animWeight by animateFloatAsState(
                                targetValue = targetWeight,
                                animationSpec = tween(420, easing = FastOutSlowInEasing),
                                label = "analytics_seg_${item.categoryName}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(animWeight.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(segColor)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        legendItems.forEach { item ->
                            val chipColor = accessibleCategoryAccent(item.colorHex)
                            val displayName = FormatUtils.localizedCategory(item.categoryName, language)
                            val pctText = String.format(Locale.US, "%.0f%%", item.sharePercent)
                            Surface(
                                onClick = { onCustomizeItem(item) },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.heroTileBg,
                                border = BorderStroke(1.2.dp, chipColor.copy(alpha = 0.58f)),
                                modifier = Modifier.heightIn(min = 38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(chipColor.copy(alpha = 0.24f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIconForKey(item.iconKey),
                                            contentDescription = null,
                                            tint = chipColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = "$displayName · $pctText",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF3F6FC),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
    }
}

/**
 * Animated Radial Donut Chart for Category Analytics with smooth sweep-in and
 * a delicate orbiting Cherry Red optical arc on Expense mode.
 */
@Composable
private fun AnimatedCategoryDonutChart(
    items: List<CategoryBreakdownItem>,
    showExpense: Boolean,
    totalCategoryCount: Int,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val perf = LocalDevicePerformance.current
    val animationsActive = perf.animationScale > 0.01f
    val sweepAnim = remember(showExpense, items.size) { Animatable(if (animationsActive) 0f else 1f) }
    LaunchedEffect(showExpense, items, animationsActive) {
        if (!animationsActive) {
            sweepAnim.snapTo(1f)
        } else {
            sweepAnim.snapTo(0f)
            sweepAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = perf.scaledDuration(680).coerceIn(280, 780),
                    easing = MengiMotion.EmphasizedDecelerate
                )
            )
        }
    }

    val orbitAngle: Float = if (animationsActive) {
        val inf = rememberInfiniteTransition(label = "donut_cherry_orbit")
        val a by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "donut_cherry_orbit_deg"
        )
        a
    } else {
        -45f
    }

    val segmentColors = items.map { accessibleCategoryAccent(it.colorHex) }
    val topShare = items.firstOrNull()?.sharePercent ?: 0f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 4f || size.height <= 4f) return@Canvas
            val strokePx = 11.dp.toPx()
            val outerHaloInset = 2.dp.toPx()
            val inset = strokePx / 2f + outerHaloInset + 3.dp.toPx()
            val arcSize = Size(
                width = (size.width - inset * 2f).coerceAtLeast(1f),
                height = (size.height - inset * 2f).coerceAtLeast(1f)
            )
            val topLeft = Offset(inset, inset)

            // Matte clean donut chart without orbiting glow rings

            // Base track
            drawArc(
                color = Color(0xFF1E1E24),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            if (items.isNotEmpty()) {
                val totalPct = items.sumOf { if (it.sharePercent.isFinite()) it.sharePercent.toDouble().coerceAtLeast(0.0) else 0.0 }
                    .toFloat().coerceAtLeast(1f)
                val gapDeg = if (items.size > 1) 4.5f else 0f
                val maxAvailableDeg = (360f - gapDeg * items.size).coerceAtLeast(180f)
                val safeSweep = if (sweepAnim.value.isFinite()) sweepAnim.value.coerceIn(0f, 1f) else 1f
                val revealDeg = 360f * safeSweep
                var cursor = -90f
                var drawnSoFar = 0f

                items.forEachIndexed { idx, item ->
                    val safeShare = if (item.sharePercent.isFinite()) item.sharePercent.coerceAtLeast(0f) else 0f
                    val segSweep = ((safeShare / totalPct) * maxAvailableDeg).coerceAtLeast(4f)
                    val remaining = (revealDeg - drawnSoFar).coerceAtLeast(0f)
                    val visibleSweep = segSweep.coerceAtMost(remaining)
                    if (visibleSweep > 0.5f) {
                        drawArc(
                            color = segmentColors.getOrElse(idx) {
                                if (showExpense) Color(0xFFEB949E) else Color(0xFF4CA883)
                            },
                            startAngle = cursor,
                            sweepAngle = visibleSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    cursor += segSweep + gapDeg
                    drawnSoFar += segSweep + gapDeg
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (items.isNotEmpty()) "${topShare.toInt()}%" else "0%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFFFFF)
            )
            Text(
                text = tr(language, "$totalCategoryCount makundi", "$totalCategoryCount cats"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD6D6DE),
                maxLines = 1
            )
        }
    }
}

/**
 * High-performance, truly lazy-virtualized Ledger Analytics section for [LazyColumn].
 * Renders an Obsidian Jet Black hero analytics panel with animated Cherry Red edge & radial donut,
 * followed by a crisp grouped statement card of animated category breakdown rows.
 */
fun LazyListScope.categoryAnalyticsLazyItems(
    report: CategoryAnalyticsReport,
    showExpense: Boolean,
    onSelectShowExpense: (Boolean) -> Unit,
    visibleItems: List<CategoryBreakdownItem>,
    totalCategoryCount: Int,
    currency: String,
    language: AppLanguage,
    onCategoryClick: (categoryName: String, type: String) -> Unit,
    onCustomizeItem: (CategoryBreakdownItem) -> Unit,
    onManageCategories: () -> Unit,
    onExportCategoryCsv: () -> Unit
) {
    item(key = "analytics_summary_header", contentType = "analytics_header") {
        PremiumReveal(delayMillis = 0) {
            AnalyticsHeroSummaryPanel(
                report = report,
                showExpense = showExpense,
                onSelectShowExpense = onSelectShowExpense,
                items = visibleItems,
                currency = currency,
                language = language,
                onCustomizeItem = onCustomizeItem,
                onManageCategories = onManageCategories,
                onExportCategoryCsv = onExportCategoryCsv
            )
        }
    }

    if (visibleItems.isEmpty()) {
        item(key = "analytics_empty_state", contentType = "analytics_empty") {
            MengiCard {
                Text(
                    text = tr(
                        language,
                        "Hakuna data ya makundi katika kipindi hiki bado.",
                        "No category data in this period yet."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        item(key = "analytics_breakdown_list_header", contentType = "analytics_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "ORODHA YA MAKUNDI", "CATEGORY BREAKDOWN"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = tr(language, "${visibleItems.size} makundi", "${visibleItems.size} categories"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        itemsIndexed(
            items = visibleItems,
            key = { _, item -> "analytics_cat_${item.type}_${item.categoryName}" },
            contentType = { _, _ -> "analytics_cat_row" }
        ) { idx, item ->
            PremiumReveal(delayMillis = (idx * 28).coerceAtMost(130)) {
                MengiCard(contentPadding = 14.dp) {
                    CategoryBreakdownRow(
                        item = item,
                        isTopRank = idx == 0,
                        currency = currency,
                        language = language,
                        onClick = { onCategoryClick(item.categoryName, item.type) },
                        onCustomizeIconAndColor = { onCustomizeItem(item) }
                    )
                }
            }
        }

        if (totalCategoryCount > visibleItems.size) {
            item(key = "analytics_more_footer", contentType = "analytics_footer") {
                Text(
                    text = tr(
                        language,
                        "+ makundi mengine ${totalCategoryCount - visibleItems.size}",
                        "+ ${totalCategoryCount - visibleItems.size} more categories"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRow(
    item: CategoryBreakdownItem,
    isTopRank: Boolean = false,
    currency: String,
    language: AppLanguage,
    onClick: (() -> Unit)?,
    onCustomizeIconAndColor: (() -> Unit)? = null
) {
    val colors = LocalMengiColors.current
    val accent = accessibleCategoryAccent(item.colorHex)
    val shareFraction = remember(item.sharePercent) {
        (item.sharePercent / 100f).coerceIn(0.02f, 1f)
    }
    val displayCategory = remember(item.categoryName, language) {
        FormatUtils.localizedCategory(item.categoryName, language)
    }
    val iconSubtitle = remember(item.iconKey, language) {
        categoryIconLabel(item.iconKey, language)
    }
    val formattedShare = remember(item.sharePercent) {
        String.format(Locale.US, "%.1f%%", item.sharePercent)
    }
    val barColor = if (item.isOverBudget) colors.expense else accent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(vertical = 2.dp, horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val surfaceColor = MaterialTheme.colorScheme.surface
            val solidIconTileBg = remember(surfaceColor, accent, colors.isDark) {
                lerp(surfaceColor, accent, if (colors.isDark) 0.22f else 0.12f)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(solidIconTileBg)
                    .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(15.dp))
                    .then(
                        if (onCustomizeIconAndColor != null) {
                            Modifier.clickable { onCustomizeIconAndColor() }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconForKey(item.iconKey),
                    contentDescription = displayCategory,
                    tint = accent,
                    modifier = Modifier.size(23.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.5.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayCategory,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (onCustomizeIconAndColor != null) {
                        Surface(
                            onClick = onCustomizeIconAndColor,
                            shape = CircleShape,
                            color = colors.subtleSurface,
                            border = BorderStroke(0.9.dp, accent.copy(alpha = 0.40f)),
                            modifier = Modifier.heightIn(min = 26.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = tr(language, "Badili Aikoni na Rangi", "Change Icon & Color"),
                                    tint = accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = iconSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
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
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimatedMoneyText(
                    amount = item.totalAmount,
                    currency = currency,
                    compact = true,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = if (colors.isDark) 0.22f else 0.13f),
                    border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = formattedShare,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        AnimatedMetricProgressBar(
            targetFraction = shareFraction,
            fillColor = barColor,
            trackColor = colors.subtleSurface,
            height = 8.dp,
            shimmerHighlight = isTopRank || item.isOverBudget,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCategoryIconColorPickerDialog(
    item: CategoryBreakdownItem,
    language: AppLanguage,
    onApply: (iconKey: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMengiColors.current
    var selectedIconKey by remember(item.iconKey) { mutableStateOf(item.iconKey) }
    var selectedColorHex by remember(item.colorHex) { mutableStateOf(item.colorHex) }
    var selectedDomain by remember { mutableStateOf("all") }

    val activeAccent = accessibleCategoryAccent(selectedColorHex)
    val domainKeys = remember(selectedDomain) {
        iconDomainGroups.firstOrNull { it.id == selectedDomain }?.keys
            ?: CategoryAnalyticsEngine.iconKeyOptions
    }
    val selectedColorSpec = remember(selectedColorHex) {
        CategoryAnalyticsEngine.colorSwatchCatalog.firstOrNull {
            it.hex.equals(selectedColorHex, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = OneUiDialogShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 0.dp else 6.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 430.dp)
                .heightIn(max = 650.dp)
                .testTag("quick_category_icon_color_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with rich live preview badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(activeAccent.copy(alpha = if (colors.isDark) 0.24f else 0.14f))
                                .border(1.6.dp, activeAccent, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIconForKey(selectedIconKey),
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = FormatUtils.localizedCategory(item.categoryName, language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val colorName = selectedColorSpec?.let {
                                tr(language, it.labelSw, it.labelEn)
                            } ?: selectedColorHex
                            Text(
                                text = "${categoryIconLabel(selectedIconKey, language)} · $colorName",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = activeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                HorizontalDivider(color = colors.cardBorder)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. ALL COLORS SECTION (76 Distinct Colors)
                    Text(
                        text = tr(
                            language,
                            "Chagua Rangi (${CategoryAnalyticsEngine.paletteHexOptions.size} Rangi Zote)",
                            "Pick Any Color (${CategoryAnalyticsEngine.paletteHexOptions.size} Colors)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        CategoryAnalyticsEngine.colorSwatchCatalog.forEach { spec ->
                            val swatch = remember(spec.hex) { parseHexColorSafe(spec.hex) }
                            val isSelected = selectedColorHex.equals(spec.hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (isSelected) 2.8.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else colors.cardBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorHex = spec.hex }
                                    .testTag("quick_color_${spec.hex.removePrefix("#")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = tr(language, spec.labelSw, spec.labelEn),
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    // 2. ALL ICONS SECTION (185 Icons Across All Domains)
                    Text(
                        text = tr(
                            language,
                            "Chagua Aikoni za Kila Aina (${domainKeys.size}/${CategoryAnalyticsEngine.iconKeyOptions.size})",
                            "Pick Any Icon (${domainKeys.size}/${CategoryAnalyticsEngine.iconKeyOptions.size})"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconDomainGroups.forEach { grp ->
                            FilterChip(
                                selected = selectedDomain == grp.id,
                                onClick = { selectedDomain = grp.id },
                                shape = ReUiButtonShape,
                                label = {
                                    Text(
                                        text = "${tr(language, grp.labelSw, grp.labelEn)} (${grp.keys.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selectedDomain == grp.id) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        val pickerSurface = MaterialTheme.colorScheme.surface
                        domainKeys.forEach { key ->
                            val isSelected = selectedIconKey == key
                            val iconUniqueHex = remember(key) { CategoryAnalyticsEngine.uniqueColorHexForIcon(key) }
                            val iconOwnAccent = accessibleCategoryAccent(iconUniqueHex)
                            val tileAccent = if (isSelected) activeAccent else iconOwnAccent
                            val tileBg = remember(pickerSurface, tileAccent, isSelected, colors.isDark) {
                                if (isSelected) tileAccent
                                else lerp(pickerSurface, tileAccent, if (colors.isDark) 0.20f else 0.11f)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tileBg)
                                    .border(
                                        width = if (isSelected) 2.2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else tileAccent.copy(alpha = if (colors.isDark) 0.45f else 0.34f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedIconKey = key
                                        selectedColorHex = iconUniqueHex
                                    }
                                    .testTag("quick_icon_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconForKey(key),
                                    contentDescription = categoryIconLabel(key, language),
                                    tint = if (isSelected) Color.White else tileAccent,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = ReUiButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"), fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onApply(selectedIconKey, selectedColorHex) },
                        shape = ReUiButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("apply_quick_category_style_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(language, "Hifadhi", "Apply"), fontWeight = FontWeight.Bold)
                    }
                }
            }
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
    existingBills: List<BillEntity> = emptyList(),
    existingGoals: List<SavingsGoalEntity> = emptyList(),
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

    val uniqueCheck = remember(nameInput, categories, existingBills, existingGoals, editing?.id) {
        UniqueIdentityGuard.checkCategoryNameAvailability(
            candidateName = nameInput,
            existingCategories = categories,
            existingBills = existingBills,
            existingGoals = existingGoals,
            editingCategoryId = editing?.id
        )
    }

    val visibleCats = remember(categories, activeType) {
        UniqueIdentityGuard.deduplicateCategories(categories).filter { it.type == activeType }
    }

    val activeDomainKeys = remember(selectedIconDomain) {
        iconDomainGroups.firstOrNull { it.id == selectedIconDomain }?.keys
            ?: CategoryAnalyticsEngine.iconKeyOptions
    }

    fun pickNextUnusedColorHex(forIconKey: String): String {
        val usedHexes = categories.map { it.colorHex.trim().uppercase() }.toSet()
        val iconOwn = CategoryAnalyticsEngine.uniqueColorHexForIcon(forIconKey).uppercase()
        if (iconOwn !in usedHexes) return iconOwn
        return CategoryAnalyticsEngine.paletteHexOptions
            .firstOrNull { it.uppercase() !in usedHexes }
            ?: iconOwn
    }

    fun resetForm() {
        editing = null
        nameInput = ""
        iconKey = "tag"
        colorHex = pickNextUnusedColorHex("tag")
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
            shape = OneUiDialogShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 0.dp else 6.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp)
                .widthIn(max = 440.dp)
                .heightIn(max = 700.dp)
                .testTag("category_manager_small_dialog")
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "cat_mgr_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(language, "Simamia Makundi ya Biashara", "Manage Business Categories"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (onRestoreDefaults != null) {
                                FilledTonalButton(
                                    onClick = onRestoreDefaults,
                                    shape = ReUiButtonShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("restore_default_categories_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Autorenew,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = tr(language, "Rudisha Yote", "Restore All"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("close_category_manager_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr(language, "Funga", "Close"),
                                    modifier = Modifier.size(21.dp)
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
                    val formPreviewAccent = accessibleCategoryAccent(colorHex)
                    val formSurface = MaterialTheme.colorScheme.surface
                    val formBadgeBg = remember(formSurface, formPreviewAccent, colors.isDark) {
                        lerp(formSurface, formPreviewAccent, if (colors.isDark) 0.28f else 0.14f)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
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
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = formBadgeBg,
                                    border = BorderStroke(1.2.dp, formPreviewAccent.copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = categoryIconForKey(iconKey),
                                            contentDescription = null,
                                            tint = formPreviewAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = categoryIconLabel(iconKey, language),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = formPreviewAccent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it; errorText = null },
                                label = { Text(tr(language, "Jina la kundi (Moja tu) *", "Category name (Single unique) *")) },
                                placeholder = { Text(tr(language, "mf. Mafuta na Usafirishaji", "e.g. Fuel & Delivery")) },
                                singleLine = true,
                                isError = uniqueCheck.isValidLength && !uniqueCheck.isAvailable,
                                shape = OneUiFieldShape,
                                colors = oneUiTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("category_name_input")
                            )

                            UniqueHandleStatusBar(
                                check = uniqueCheck,
                                language = language,
                                entityTypeSw = "Kundi",
                                entityTypeEn = "Category",
                                onSelectSuggestion = null,
                                testTag = "category_unique_handle_status"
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
                                        shape = ReUiButtonShape,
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
                                        val iconUniqueHex = remember(key) { CategoryAnalyticsEngine.uniqueColorHexForIcon(key) }
                                        val iconAccent = accessibleCategoryAccent(if (selected) colorHex else iconUniqueHex)
                                        val tileBg = remember(formSurface, iconAccent, selected, colors.isDark) {
                                            if (selected) iconAccent
                                            else lerp(formSurface, iconAccent, if (colors.isDark) 0.20f else 0.11f)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tileBg)
                                                .border(
                                                    width = if (selected) 2.2.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onSurface else iconAccent.copy(alpha = if (colors.isDark) 0.45f else 0.34f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable {
                                                    iconKey = key
                                                    colorHex = iconUniqueHex
                                                }
                                                .testTag("pick_icon_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = categoryIconForKey(key),
                                                contentDescription = categoryIconLabel(key, language),
                                                tint = if (selected) Color.White else iconAccent,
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
                                                val iconUniqueHex = remember(key) { CategoryAnalyticsEngine.uniqueColorHexForIcon(key) }
                                                val iconAccent = accessibleCategoryAccent(if (selected) colorHex else iconUniqueHex)
                                                val tileBg = remember(formSurface, iconAccent, selected, colors.isDark) {
                                                    if (selected) iconAccent
                                                    else lerp(formSurface, iconAccent, if (colors.isDark) 0.20f else 0.11f)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(tileBg)
                                                        .border(
                                                            width = if (selected) 2.2.dp else 1.dp,
                                                            color = if (selected) MaterialTheme.colorScheme.onSurface else iconAccent.copy(alpha = if (colors.isDark) 0.45f else 0.34f),
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable {
                                                            iconKey = key
                                                            colorHex = iconUniqueHex
                                                        }
                                                        .testTag("pick_icon_$key"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = categoryIconForKey(key),
                                                        contentDescription = categoryIconLabel(key, language),
                                                        tint = if (selected) Color.White else iconAccent,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val pickedColorSpec = remember(colorHex) {
                                CategoryAnalyticsEngine.colorSwatchCatalog.firstOrNull {
                                    it.hex.equals(colorHex, ignoreCase = true)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(
                                        language,
                                        "Chagua Rangi (${CategoryAnalyticsEngine.paletteHexOptions.size} Rangi Zote)",
                                        "Pick Color (${CategoryAnalyticsEngine.paletteHexOptions.size} Colors)"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (pickedColorSpec != null) {
                                    Text(
                                        text = tr(language, pickedColorSpec.labelSw, pickedColorSpec.labelEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accessibleCategoryAccent(colorHex)
                                    )
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                CategoryAnalyticsEngine.colorSwatchCatalog.forEach { spec ->
                                    val hex = spec.hex
                                    val swatch = remember(hex) { parseHexColorSafe(hex) }
                                    val selected = colorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.8.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else colors.cardBorder,
                                                shape = CircleShape
                                            )
                                            .clickable { colorHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = tr(language, spec.labelSw, spec.labelEn),
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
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
                                        shape = ReUiButtonShape,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text(tr(language, "Ghairi", "Cancel"))
                                    }
                                }
                                Button(
                                    onClick = {
                                        val clean = nameInput.trim().removePrefix("@").trim()
                                        if (clean.length < 2) {
                                            errorText = tr(language, "Weka jina la kundi lenye angalau herufi 2.", "Enter a valid category name (min 2 chars).")
                                            return@Button
                                        }
                                        if (!uniqueCheck.isAvailable) {
                                            errorText = tr(
                                                language,
                                                "Marufuku kujirudia! Jina '${uniqueCheck.conflictExistingName}' tayari linatumika (${uniqueCheck.conflictEntityLabelSw}). Chagua jina la kipekee ili kulinda hesabu.",
                                                "Duplicate forbidden! '${uniqueCheck.conflictExistingName}' is already in use (${uniqueCheck.conflictEntityLabelEn}). Pick a unique name to protect accounting records."
                                            )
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
                                    enabled = nameInput.trim().length >= 2 && uniqueCheck.isAvailable,
                                    shape = ReUiButtonShape,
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(solidTileBg)
                                .border(1.1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIconForKey(cat.iconKey),
                                contentDescription = displayName,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (formattedBudget.isNotEmpty()) {
                                Text(
                                    text = tr(language, "Bajeti", "Budget") + ": $formattedBudget",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = categoryIconLabel(cat.iconKey, language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
    val currentAccent = accessibleCategoryAccent(selectedMeta?.colorHex ?: "#2563EB")
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardTintBg = remember(surfaceColor, currentAccent, colors.isDark) {
        lerp(surfaceColor, currentAccent, if (colors.isDark) 0.14f else 0.06f)
    }
    val badgeBg = remember(surfaceColor, currentAccent, colors.isDark) {
        lerp(surfaceColor, currentAccent, if (colors.isDark) 0.30f else 0.16f)
    }
    val quickBarCategories = remember(categories, selectedCategoryName) {
        val selected = categories.firstOrNull { it.name.equals(selectedCategoryName, ignoreCase = true) }
        val ordered = if (selected != null) {
            listOf(selected) + categories.filterNot { it.id == selected.id }
        } else {
            categories
        }
        ordered.take(14)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (onOpenCategoryManager != null) {
                Surface(
                    onClick = onOpenCategoryManager,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (colors.isDark) 0.85f else 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag(newCategoryButtonTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr(language, "Kundi Jipya", "New Category"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Spacious Selected Category Showcase Card
        Surface(
            onClick = { showPopGrid = true },
            shape = RoundedCornerShape(18.dp),
            color = cardTintBg,
            border = BorderStroke(1.5.dp, currentAccent.copy(alpha = 0.65f)),
            shadowElevation = if (colors.isDark) 0.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(popGridButtonTestTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeBg)
                        .border(1.2.dp, currentAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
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
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = FormatUtils.localizedCategory(selectedCategoryName, language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr(
                            language,
                            "Gusa kuona makundi yote (${categories.size})",
                            "Tap to browse all ${categories.size} categories"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = currentAccent,
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tr(language, "Badili", "Select"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Spacious, High-Legibility Horizontal Category Bar for 1-Tap Switching
        if (quickBarCategories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickBarCategories.forEach { cat ->
                    val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                    val accent = accessibleCategoryAccent(cat.colorHex)
                    val pillBg = if (selected) {
                        accent
                    } else {
                        lerp(surfaceColor, accent, if (colors.isDark) 0.12f else 0.05f)
                    }
                    val iconContainerBg = if (selected) {
                        Color.White.copy(alpha = 0.22f)
                    } else {
                        lerp(surfaceColor, accent, if (colors.isDark) 0.28f else 0.14f)
                    }
                    Surface(
                        onClick = { onSelectCategory(cat.name) },
                        shape = RoundedCornerShape(14.dp),
                        color = pillBg,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else accent.copy(alpha = if (colors.isDark) 0.36f else 0.26f)
                        ),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 7.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(iconContainerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconForKey(cat.iconKey),
                                    contentDescription = null,
                                    tint = if (selected) Color.White else accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = FormatUtils.localizedCategory(cat.name, language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (categories.size > quickBarCategories.size) {
                    Surface(
                        onClick = { showPopGrid = true },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tr(language, "Zote (${categories.size})", "All (${categories.size})"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = OneUiDialogShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 0.dp else 8.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 430.dp)
                .heightIn(max = 620.dp)
                .testTag("compact_category_pop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Spacious Category Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tr(language, "Chagua Kundi", "Select Category"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$title · ${tr(language, "${categories.size} makundi", "${categories.size} categories")}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr(language, "Funga", "Close"),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Clear View Mode Switcher + New Category Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val viewModes = listOf(
                        Triple("list", tr(language, "Orodha", "List"), Icons.Rounded.ViewList),
                        Triple("grid", tr(language, "Gridi", "Grid"), Icons.Rounded.GridView),
                        Triple("horizontal", tr(language, "Mstari", "Bar"), Icons.Rounded.ViewStream)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            viewModes.forEach { (modeKey, modeLabel, modeIcon) ->
                                val isActive = compactViewMode == modeKey
                                Surface(
                                    onClick = { compactViewMode = modeKey },
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = modeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (onOpenCategoryManager != null) {
                        Surface(
                            onClick = onOpenCategoryManager,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = tr(language, "Kundi", "New"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // Upgraded Spacious Horizontal Category Bar at top of Dialog
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                        val accent = accessibleCategoryAccent(cat.colorHex)
                        val chipBg = if (selected) {
                            accent
                        } else {
                            lerp(surfaceColor, accent, if (colors.isDark) 0.13f else 0.06f)
                        }
                        val iconBadgeBg = if (selected) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            lerp(surfaceColor, accent, if (colors.isDark) 0.28f else 0.15f)
                        }
                        Surface(
                            onClick = { onSelectCategory(cat.name) },
                            shape = RoundedCornerShape(14.dp),
                            color = chipBg,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else accent.copy(alpha = if (colors.isDark) 0.38f else 0.28f)
                            ),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 7.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(iconBadgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIconForKey(cat.iconKey),
                                        contentDescription = null,
                                        tint = if (selected) Color.White else accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = FormatUtils.localizedCategory(cat.name, language),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.cardBorder, thickness = 0.8.dp)

                when (compactViewMode) {
                    "list" -> {
                        // Spacious High-Legibility Category List
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                                val accent = accessibleCategoryAccent(cat.colorHex)
                                val rowBg = if (selected) {
                                    lerp(surfaceColor, accent, if (colors.isDark) 0.26f else 0.13f)
                                } else {
                                    colors.subtleSurface
                                }
                                val iconTileBg = if (selected) {
                                    accent
                                } else {
                                    lerp(surfaceColor, accent, if (colors.isDark) 0.28f else 0.15f)
                                }
                                Surface(
                                    onClick = { onSelectCategory(cat.name) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = rowBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) accent else colors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 58.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .background(iconTileBg)
                                                    .border(
                                                        width = 1.dp,
                                                        color = accent.copy(alpha = 0.45f),
                                                        shape = RoundedCornerShape(13.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = categoryIconForKey(cat.iconKey),
                                                    contentDescription = null,
                                                    tint = if (selected) Color.White else accent,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = FormatUtils.localizedCategory(cat.name, language),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = categoryIconLabel(cat.iconKey, language),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "horizontal" -> {
                        // Spacious Multi-Row Horizontal Category Bars
                        val horizontalLines = remember(categories) { categories.chunked(5) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            horizontalLines.forEach { lineCats ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    lineCats.forEach { cat ->
                                        val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                                        val accent = accessibleCategoryAccent(cat.colorHex)
                                        val pillBg = if (selected) {
                                            accent
                                        } else {
                                            lerp(surfaceColor, accent, if (colors.isDark) 0.14f else 0.06f)
                                        }
                                        val iconBg = if (selected) {
                                            Color.White.copy(alpha = 0.22f)
                                        } else {
                                            lerp(surfaceColor, accent, if (colors.isDark) 0.28f else 0.15f)
                                        }
                                        Surface(
                                            onClick = { onSelectCategory(cat.name) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = pillBg,
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) accent else accent.copy(alpha = 0.36f)
                                            ),
                                            modifier = Modifier.heightIn(min = 46.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 8.dp, end = 13.dp, top = 7.dp, bottom = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(iconBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = categoryIconForKey(cat.iconKey),
                                                        contentDescription = null,
                                                        tint = if (selected) Color.White else accent,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Text(
                                                    text = FormatUtils.localizedCategory(cat.name, language),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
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
                        // Spacious 3-Column Visual Category Grid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    rowItems.forEach { cat ->
                                        val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                                        val accent = accessibleCategoryAccent(cat.colorHex)
                                        val tileBg = if (selected) {
                                            lerp(surfaceColor, accent, if (colors.isDark) 0.28f else 0.14f)
                                        } else {
                                            colors.subtleSurface
                                        }
                                        val badgeFill = if (selected) {
                                            accent
                                        } else {
                                            lerp(surfaceColor, accent, if (colors.isDark) 0.28f else 0.15f)
                                        }
                                        Surface(
                                            onClick = { onSelectCategory(cat.name) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = tileBg,
                                            border = BorderStroke(
                                                width = if (selected) 1.8.dp else 1.dp,
                                                color = if (selected) accent else colors.cardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 96.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(badgeFill)
                                                        .border(
                                                            width = 1.dp,
                                                            color = accent.copy(alpha = 0.45f),
                                                            shape = RoundedCornerShape(13.dp)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = categoryIconForKey(cat.iconKey),
                                                        contentDescription = null,
                                                        tint = if (selected) Color.White else accent,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                                Text(
                                                    text = FormatUtils.localizedCategory(cat.name, language),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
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

/**
 * Social-Media @username-style live availability banner for Categories, Bills, Savings Goals,
 * Invoices, and Transactions. Shows live availability status and 1-tap unique alternatives
 * when a duplicate name is detected.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniqueHandleStatusBar(
    check: IdentityCheckResult,
    language: AppLanguage,
    entityTypeSw: String = "Jina",
    entityTypeEn: String = "Name",
    onSelectSuggestion: ((String) -> Unit)? = null,
    autoResolveMode: Boolean = false,
    testTag: String = "unique_handle_status_bar"
) {
    val colors = LocalMengiColors.current
    if (!check.isValidLength) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (autoResolveMode) Icons.Rounded.Autorenew else Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (autoResolveMode) {
                    tr(
                        language,
                        "Ulinzi wa jina otomatiki: Mfumo unahakikisha $entityTypeSw halijirudii kiotomatiki.",
                        "Auto unique name: The system automatically guarantees no duplicate $entityTypeEn."
                    )
                } else {
                    tr(
                        language,
                        "Sheria ya @username: Marufuku $entityTypeSw kujirudia ndani ya mfumo ili kulinda hesabu.",
                        "@username rule: Duplicate $entityTypeEn names are strictly forbidden to protect accounting accuracy."
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val statusColor = when {
        check.isAvailable -> colors.income
        autoResolveMode -> colors.warning
        else -> colors.expense
    }
    val containerColor = statusColor.copy(alpha = if (colors.isDark) 0.20f else 0.11f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when {
                        check.isAvailable -> Icons.Rounded.Verified
                        autoResolveMode -> Icons.Rounded.Autorenew
                        else -> Icons.Rounded.Lock
                    },
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            check.isAvailable -> tr(
                                language,
                                "✓ ${check.displayHandle} linapatikana — Jina la kipekee",
                                "✓ ${check.displayHandle} is available — Unique handle"
                            )
                            autoResolveMode -> tr(
                                language,
                                "⚡ Otomatiki: '${check.conflictExistingName}' lipo tayari — litahifadhiwa kama: ${check.autoResolvedName}",
                                "⚡ Auto-unique: '${check.conflictExistingName}' exists — will auto-save as: ${check.autoResolvedName}"
                            )
                            else -> {
                                val conflictLabel = tr(language, check.conflictEntityLabelSw, check.conflictEntityLabelEn)
                                tr(
                                    language,
                                    "✕ Marufuku kujirudia! ${check.displayHandle} tayari lipo kwenye $conflictLabel",
                                    "✕ Duplicate forbidden! ${check.displayHandle} is already taken in $conflictLabel"
                                )
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    if (!check.isAvailable && !autoResolveMode) {
                        Text(
                            text = tr(
                                language,
                                "Kila kundi linajitegemea peke yake — kundi '${check.conflictExistingName}' tayari lipo na haliruhusiwi kuzalisha nakala kama 2, 3, 4 au 5.",
                                "Each category stands alone as one — '${check.conflictExistingName}' already exists and numbered copies (2, 3, 4, 5) are not allowed."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!check.isAvailable && check.suggestions.isNotEmpty() && onSelectSuggestion != null) {
                Text(
                    text = if (autoResolveMode) {
                        tr(
                            language,
                            "Au chagua jina lingine la haraka:",
                            "Or pick another unique name:"
                        )
                    } else {
                        tr(
                            language,
                            "Gusa kutumia jina la kipekee linalopatikana:",
                            "Tap an available unique alternative:"
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    check.suggestions.forEachIndexed { idx, suggestion ->
                        Surface(
                            onClick = { onSelectSuggestion(suggestion) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, colors.income.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("${testTag}_suggestion_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.income,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Live automatic category-match indicator displayed whenever the user types any word
 * matching an existing category (custom or default) or everyday Swahili/English keyword.
 */
@Composable
fun AutoCategoryMatchPill(
    match: tz.mengidata.app.data.accounting.AutoCategoryMatch?,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    testTag: String = "auto_category_match_pill"
) {
    if (match == null) return
    val accent = accessibleCategoryAccent(match.category.colorHex)
    val label = FormatUtils.localizedCategory(match.category.name, language)
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = categoryIconForKey(match.category.iconKey),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = tr(
                    language,
                    "⚡ Auto-Kundi: $label",
                    "⚡ Auto-Category: $label"
                ),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}



