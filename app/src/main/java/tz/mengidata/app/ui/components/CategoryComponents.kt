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
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Atm
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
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
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diamond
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
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Liquor
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material.icons.rounded.Watch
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
    "barcode" -> Icons.Rounded.QrCodeScanner
    "redeem" -> Icons.Rounded.Redeem
    "diamond" -> Icons.Rounded.Diamond
    "warehouse" -> Icons.Rounded.Warehouse
    "mall" -> Icons.Rounded.LocalMall
    "discount" -> Icons.Rounded.Discount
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
    "atm" -> Icons.Rounded.Atm
    "pie_chart" -> Icons.Rounded.PieChart
    "bar_chart" -> Icons.Rounded.BarChart
    "calc" -> Icons.Rounded.Calculate
    "safe" -> Icons.Rounded.Shield
    "tax" -> Icons.Rounded.AccountBalance
    "mobile_money" -> Icons.Rounded.PhoneAndroid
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
    "headset" -> Icons.Rounded.HeadsetMic
    "call" -> Icons.Rounded.Call
    "email" -> Icons.Rounded.Email
    "attach" -> Icons.Rounded.AttachFile
    "folder" -> Icons.Rounded.Folder
    "cloud" -> Icons.Rounded.Cloud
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
    "bed" -> Icons.Rounded.Bed
    "kitchen" -> Icons.Rounded.Kitchen
    "laundry" -> Icons.Rounded.LocalLaundryService
    "ac" -> Icons.Rounded.AcUnit
    "key" -> Icons.Rounded.Key
    "lightbulb" -> Icons.Rounded.Lightbulb
    "trash" -> Icons.Rounded.Delete
    // Transport, Auto & Logistics
    "truck" -> Icons.Rounded.LocalShipping
    "car" -> Icons.Rounded.DirectionsCar
    "bike" -> Icons.AutoMirrored.Rounded.DirectionsBike
    "bus" -> Icons.Rounded.DirectionsBus
    "flight" -> Icons.Rounded.Flight
    "fuel" -> Icons.Rounded.LocalGasStation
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
    "coffee" -> Icons.Rounded.LocalCafe
    "bakery" -> Icons.Rounded.BakeryDining
    "grocery" -> Icons.Rounded.LocalGroceryStore
    "hotel" -> Icons.Rounded.Hotel
    "celebration" -> Icons.Rounded.Celebration
    "pizza" -> Icons.Rounded.LocalPizza
    "fastfood" -> Icons.Rounded.Fastfood
    "icecream" -> Icons.Rounded.Icecream
    "drink" -> Icons.Rounded.Liquor
    "cake" -> Icons.Rounded.Cake
    "soup" -> Icons.Rounded.SoupKitchen
    // Health, Care & Fashion
    "medical" -> Icons.Rounded.MedicalServices
    "pharmacy" -> Icons.Rounded.LocalPharmacy
    "fitness" -> Icons.Rounded.FitnessCenter
    "spa" -> Icons.Rounded.Spa
    "checkroom" -> Icons.Rounded.Checkroom
    "child" -> Icons.Rounded.ChildCare
    "hospital" -> Icons.Rounded.LocalHospital
    "heart" -> Icons.Rounded.Favorite
    "psychology" -> Icons.Rounded.Psychology
    "watch" -> Icons.Rounded.Watch
    "cut" -> Icons.Rounded.ContentCut
    "baby" -> Icons.Rounded.BabyChangingStation
    // Industry, Construction, Farming & Livestock
    "build" -> Icons.Rounded.Build
    "handyman" -> Icons.Rounded.Handyman
    "engineering" -> Icons.Rounded.Engineering
    "factory" -> Icons.Rounded.Factory
    "agriculture" -> Icons.Rounded.Agriculture
    "eco" -> Icons.Rounded.Eco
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
    "cart" -> tr(lang, "Kikapu / Ununuzi", "Shopping Cart")
    "shop_bag" -> tr(lang, "Bidhaa / Mfuko", "Shopping Bag")
    "inventory" -> tr(lang, "Mzigo / Stoo", "Inventory / Stock")
    "qr" -> tr(lang, "Lipa Namba / QR", "QR / Merchant")
    "sell" -> tr(lang, "Bei / Punguzo", "Price / Sale")
    "loyalty" -> tr(lang, "Wateja / Zawadi", "Loyalty")
    "pos" -> tr(lang, "Mashine ya Mauzo", "POS Terminal")
    "barcode" -> tr(lang, "Skana / Barcode", "Barcode Scanner")
    "redeem" -> tr(lang, "Vocha / Zawadi", "Redeem / Voucher")
    "diamond" -> tr(lang, "Bidhaa za Thamani", "Luxury / Diamond")
    "warehouse" -> tr(lang, "Godown / Bohari", "Warehouse")
    "mall" -> tr(lang, "Supermarket / Mall", "Shopping Mall")
    "discount" -> tr(lang, "Ofa / Punguzo", "Discount / Offer")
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
    "atm" -> tr(lang, "ATM / Kutoa Pesa", "ATM Withdrawal")
    "pie_chart" -> tr(lang, "Mgao / Hisa", "Shares / Pie Chart")
    "bar_chart" -> tr(lang, "Takwimu / Ripoti", "Statistics / Bar Chart")
    "calc" -> tr(lang, "Mahesabu / Bajeti", "Calculator / Budget")
    "safe" -> tr(lang, "Hazina / Bima", "Vault / Safe")
    "tax" -> tr(lang, "TRA / Ushuru", "Tax / Duty")
    "mobile_money" -> tr(lang, "M-Pesa / Simu Pesa", "Mobile Money")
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
    "headset" -> tr(lang, "Huduma kwa Wateja", "Customer Support")
    "call" -> tr(lang, "Simu ya Biashara", "Phone Call")
    "email" -> tr(lang, "Barua Pepe", "Email")
    "attach" -> tr(lang, "Viambatanisho", "Attachments")
    "folder" -> tr(lang, "Faili / Kumbukumbu", "Files / Archive")
    "cloud" -> tr(lang, "Mfumo / Cloud", "Cloud / Hosting")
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
    "bed" -> tr(lang, "Chumba / Samani", "Bedroom / Bedding")
    "kitchen" -> tr(lang, "Vyombo / Jikoni", "Kitchen / Appliances")
    "laundry" -> tr(lang, "Kufulia / Dobi", "Laundry")
    "ac" -> tr(lang, "Kiyoyozi / AC", "Air Conditioning")
    "key" -> tr(lang, "Funguo / Kodi", "Keys / Lease")
    "lightbulb" -> tr(lang, "Taa / Ubunifu", "Lighting")
    "trash" -> tr(lang, "Taka / Usafi", "Waste / Trash")
    "truck" -> tr(lang, "Usafiri / Mizigo", "Transport / Truck")
    "car" -> tr(lang, "Gari / Taxi", "Car / Ride")
    "bike" -> tr(lang, "Baiskeli", "Bicycle")
    "bus" -> tr(lang, "Basi / Nauli", "Bus / Commute")
    "flight" -> tr(lang, "Safari / Ndege", "Travel / Flight")
    "fuel" -> tr(lang, "Mafuta / Sheli", "Fuel / Petrol")
    "route" -> tr(lang, "Usambazaji / Njia", "Delivery Route")
    "train" -> tr(lang, "Treni / SGR", "Train / Rail")
    "boat" -> tr(lang, "Meli / Bandari", "Ship / Marine")
    "motorcycle" -> tr(lang, "Bodaboda / Pikipiki", "Motorcycle / Courier")
    "tractor" -> tr(lang, "Trekta / Mashine", "Tractor / Heavy")
    "parking" -> tr(lang, "Maegesho / Ushuru", "Parking / Toll")
    "luggage" -> tr(lang, "Mizigo ya Safari", "Luggage")
    "map" -> tr(lang, "Ramani / Safari", "Map / Trip")
    "food" -> tr(lang, "Chakula / Mgahawa", "Food / Dining")
    "coffee" -> tr(lang, "Chai / Kahawa", "Tea / Coffee")
    "bakery" -> tr(lang, "Vitafunwa / Mkate", "Bakery")
    "grocery" -> tr(lang, "Soko / Mboga", "Groceries")
    "hotel" -> tr(lang, "Malazi / Hoteli", "Hotel / Lodging")
    "celebration" -> tr(lang, "Sherehe / Tukio", "Events")
    "pizza" -> tr(lang, "Pizza / Chakula", "Pizza / Snacks")
    "fastfood" -> tr(lang, "Chipsi / Burger", "Fast Food")
    "icecream" -> tr(lang, "Ice Cream / Tamu", "Desserts / Ice Cream")
    "drink" -> tr(lang, "Vinywaji / Soda", "Drinks / Beverages")
    "cake" -> tr(lang, "Keki / Sikukuu", "Cake / Birthday")
    "soup" -> tr(lang, "Supu / Chakula", "Soup / Catering")
    "medical" -> tr(lang, "Afya / Hospitali", "Health / Medical")
    "pharmacy" -> tr(lang, "Dawa / Famasi", "Pharmacy")
    "fitness" -> tr(lang, "Mazoezi / Gym", "Fitness / Gym")
    "spa" -> tr(lang, "Saluni / Urembo", "Salon / Beauty")
    "checkroom" -> tr(lang, "Mavazi / Nguo", "Clothing / Fashion")
    "child" -> tr(lang, "Watoto / Familia", "Children / Family")
    "hospital" -> tr(lang, "Kliniki / Matibabu", "Clinic / Hospital")
    "heart" -> tr(lang, "Ustawi / Afya", "Wellness / Care")
    "psychology" -> tr(lang, "Ushauri / Afya", "Counseling")
    "watch" -> tr(lang, "Saa / Mapambo", "Watch / Accessories")
    "cut" -> tr(lang, "Kinyozi / Kushona", "Barber / Tailor")
    "baby" -> tr(lang, "Mahitaji ya Mtoto", "Baby Care")
    "build" -> tr(lang, "Matengenezo / Spea", "Repairs / Tools")
    "handyman" -> tr(lang, "Fundi / Ukarabati", "Handyman")
    "engineering" -> tr(lang, "Ujenzi / Vifaa", "Construction")
    "factory" -> tr(lang, "Kiwanda / Uzalishaji", "Factory")
    "agriculture" -> tr(lang, "Kilimo / Mazao", "Agriculture")
    "eco" -> tr(lang, "Mbegu / Mbolea", "Eco / Farming")
    "pets" -> tr(lang, "Mifugo / Wanyama", "Livestock / Pets")
    "hardware" -> tr(lang, "Vifaa vya Ujenzi", "Hardware Store")
    "plumbing" -> tr(lang, "Bomba / Maji", "Plumbing")
    "electrical" -> tr(lang, "Fundi Umeme", "Electrical Work")
    "paint" -> tr(lang, "Rangi / Mapambo", "Painting")
    "forest" -> tr(lang, "Mbao / Misitu", "Timber / Forestry")
    "precision" -> tr(lang, "Mashine / Kiwanda", "Machinery")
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
        keys = listOf("store", "cart", "shop_bag", "inventory", "qr", "sell", "loyalty", "pos", "barcode", "redeem", "diamond", "warehouse", "mall", "discount")
    ),
    IconDomainGroup(
        id = "finance",
        labelSw = "Fedha & Kodi",
        labelEn = "Finance & Tax",
        keys = listOf("payments", "bank", "card", "wallet", "savings", "monetization", "receipt", "trend", "analytics", "percent", "currency", "atm", "pie_chart", "bar_chart", "calc", "safe", "tax", "mobile_money")
    ),
    IconDomainGroup(
        id = "work",
        labelSw = "Kazi & Ofisi",
        labelEn = "Work & Office",
        keys = listOf("work", "handshake", "people", "person", "badge", "laptop", "print", "calendar", "description", "gavel", "headset", "call", "email", "attach", "folder", "cloud")
    ),
    IconDomainGroup(
        id = "home",
        labelSw = "Nyumbani & Bili",
        labelEn = "Home & Utilities",
        keys = listOf("home", "apartment", "bolt", "water", "wifi", "phone", "solar", "fire", "cleaning", "yard", "chair", "bed", "kitchen", "laundry", "ac", "key", "lightbulb", "trash")
    ),
    IconDomainGroup(
        id = "transport",
        labelSw = "Usafiri & Chakula",
        labelEn = "Transport & Food",
        keys = listOf("truck", "car", "bike", "bus", "flight", "fuel", "route", "train", "boat", "motorcycle", "tractor", "parking", "luggage", "map", "food", "coffee", "bakery", "grocery", "hotel", "celebration", "pizza", "fastfood", "icecream", "drink", "cake", "soup")
    ),
    IconDomainGroup(
        id = "industry",
        labelSw = "Afya, Kilimo & Ujenzi",
        labelEn = "Health, Farm & Trades",
        keys = listOf("medical", "pharmacy", "fitness", "spa", "checkroom", "child", "hospital", "heart", "psychology", "watch", "cut", "baby", "build", "handyman", "engineering", "factory", "agriculture", "eco", "pets", "hardware", "plumbing", "electrical", "paint", "forest", "precision")
    ),
    IconDomainGroup(
        id = "education",
        labelSw = "Elimu, Masoko & Mengine",
        labelEn = "School, Ads & More",
        keys = listOf("school", "book", "campaign", "camera", "music", "tv", "sports", "shield", "lock", "gift", "charity", "star", "tag", "gamepad", "movie", "mic", "trophy", "verified", "fingerprint")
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

    // Local visual overrides so even when onQuickCustomizeCategory is not wired, the user can immediately customize icons & colors
    var localIconOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var localColorOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val rawItems = if (showExpense) report.expenseBreakdown else report.incomeBreakdown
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
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        language,
                        "Gusa aikoni au rangi kubadilisha mwonekano",
                        "Tap any icon or color to customize"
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
            onSelect = { showExpense = (it == 0) },
            testTags = listOf("analytics_tab_expense", "analytics_tab_income")
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showExpense) tr(language, "Jumla ya Matumizi", "Total Expenses")
                else tr(language, "Jumla ya Mapato", "Total Income"),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = FormatUtils.formatMoney(activeTotal, currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (showExpense) colors.expense else colors.income
            )
        }

        if (items.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = tr(
                    language,
                    "Hakuna data ya makundi katika kipindi hiki bado.",
                    "No category data in this period yet."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(Modifier.height(10.dp))

            // Multi-Segment One UI Pill Proportion Bar
            val barItems = remember(items) { items.take(10) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(11.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                barItems.forEach { item ->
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

            Spacer(Modifier.height(10.dp))

            // Interactive Icon + Color Legend Strip (capped to top 8)
            val legendItems = remember(items) { items.take(8) }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                legendItems.forEach { item ->
                    val chipColor = accessibleCategoryAccent(item.colorHex)
                    val displayName = FormatUtils.localizedCategory(item.categoryName, language)
                    Surface(
                        onClick = { customizingItem = item },
                        shape = CircleShape,
                        color = chipColor.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.48f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(chipColor)
                            )
                            Icon(
                                imageVector = categoryIconForKey(item.iconKey),
                                contentDescription = null,
                                tint = chipColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                visibleItems.forEach { item ->
                    CategoryBreakdownRow(
                        item = item,
                        currency = currency,
                        language = language,
                        onClick = onCategoryClick?.let { cb -> { cb(item.categoryName, item.type) } },
                        onCustomizeIconAndColor = { customizingItem = item }
                    )
                }
            }

            if (items.size > maxVisibleItems) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        language,
                        "+ makundi mengine ${items.size - maxVisibleItems}",
                        "+ ${items.size - maxVisibleItems} more categories"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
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
 * High-performance, truly lazy-virtualized Ledger Analytics section for [LazyColumn].
 * Emits a lightweight summary card + individual lazy category items so Compose only measures
 * and lays out the visible viewport rows instead of inflating 25+ rows in a single frame.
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
        val colors = LocalMengiColors.current
        val activeTotal = if (showExpense) report.totalExpense else report.totalIncome
        val barItems = remember(visibleItems) { visibleItems.take(10) }
        val legendItems = remember(visibleItems) { visibleItems.take(8) }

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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            language,
                            "Gusa aikoni au rangi kubadilisha mwonekano",
                            "Tap any icon or color to customize"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

            Spacer(Modifier.height(12.dp))

            OneUiSegmentedTabs(
                options = listOf(
                    tr(language, "Matumizi (${report.expenseBreakdown.size})", "Expenses (${report.expenseBreakdown.size})"),
                    tr(language, "Mapato (${report.incomeBreakdown.size})", "Income (${report.incomeBreakdown.size})")
                ),
                selectedIndex = if (showExpense) 0 else 1,
                onSelect = { onSelectShowExpense(it == 0) },
                testTags = listOf("analytics_tab_expense", "analytics_tab_income")
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showExpense) tr(language, "Jumla ya Matumizi", "Total Expenses")
                    else tr(language, "Jumla ya Mapato", "Total Income"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatMoney(activeTotal, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (showExpense) colors.expense else colors.income
                )
            }

            if (barItems.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(colors.subtleSurface),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    barItems.forEach { item ->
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

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    legendItems.forEach { item ->
                        val chipColor = accessibleCategoryAccent(item.colorHex)
                        val displayName = FormatUtils.localizedCategory(item.categoryName, language)
                        Surface(
                            onClick = { onCustomizeItem(item) },
                            shape = CircleShape,
                            color = chipColor.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                            border = BorderStroke(1.dp, chipColor.copy(alpha = 0.48f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(chipColor)
                                )
                                Icon(
                                    imageVector = categoryIconForKey(item.iconKey),
                                    contentDescription = null,
                                    tint = chipColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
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
        itemsIndexed(
            items = visibleItems,
            key = { _, item -> "analytics_cat_${item.type}_${item.categoryName}" },
            contentType = { _, _ -> "analytics_cat_row" }
        ) { _, item ->
            MengiCard(contentPadding = 14.dp) {
                CategoryBreakdownRow(
                    item = item,
                    currency = currency,
                    language = language,
                    onClick = { onCategoryClick(item.categoryName, item.type) },
                    onCustomizeIconAndColor = { onCustomizeItem(item) }
                )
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
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp)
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
            .padding(vertical = 2.dp, horizontal = 2.dp),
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
            // Tappable Icon & Color Badge with live color dot
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(solidIconTileBg)
                    .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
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
                    modifier = Modifier.size(21.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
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
                            color = accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = tr(language, "Badili Aikoni na Rangi", "Change Icon & Color"),
                                    tint = accent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = iconSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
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
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedTotal,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
                ) {
                    Text(
                        text = formattedShare,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .heightIn(max = 560.dp)
                .testTag("quick_category_icon_color_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header with live preview badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(activeAccent.copy(alpha = 0.18f))
                                .border(1.5.dp, activeAccent, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIconForKey(selectedIconKey),
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = FormatUtils.localizedCategory(item.categoryName, language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val colorName = selectedColorSpec?.let {
                                tr(language, it.labelSw, it.labelEn)
                            } ?: selectedColorHex
                            Text(
                                text = "${categoryIconLabel(selectedIconKey, language)} · $colorName",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = tr(language, "Funga", "Close"))
                    }
                }

                HorizontalDivider(color = colors.cardBorder)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. ALL COLORS SECTION (48 Distinct Colors)
                    Text(
                        text = tr(
                            language,
                            "Chagua Rangi (${CategoryAnalyticsEngine.paletteHexOptions.size} Rangi Zote)",
                            "Pick Any Color (${CategoryAnalyticsEngine.paletteHexOptions.size} Colors)"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryAnalyticsEngine.colorSwatchCatalog.forEach { spec ->
                            val swatch = remember(spec.hex) { parseHexColorSafe(spec.hex) }
                            val isSelected = selectedColorHex.equals(spec.hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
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
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    // 2. ALL ICONS SECTION (115+ Icons Across All Domains)
                    Text(
                        text = tr(
                            language,
                            "Chagua Aikoni za Kila Aina (${domainKeys.size}/${CategoryAnalyticsEngine.iconKeyOptions.size})",
                            "Pick Any Icon (${domainKeys.size}/${CategoryAnalyticsEngine.iconKeyOptions.size})"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        iconDomainGroups.forEach { grp ->
                            FilterChip(
                                selected = selectedDomain == grp.id,
                                onClick = { selectedDomain = grp.id },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = "${tr(language, grp.labelSw, grp.labelEn)} (${grp.keys.size})",
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        domainKeys.forEach { key ->
                            val isSelected = selectedIconKey == key
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) activeAccent.copy(alpha = 0.20f)
                                        else colors.subtleSurface
                                    )
                                    .border(
                                        width = if (isSelected) 1.8.dp else 0.8.dp,
                                        color = if (isSelected) activeAccent else colors.cardBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedIconKey = key }
                                    .testTag("quick_icon_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconForKey(key),
                                    contentDescription = categoryIconLabel(key, language),
                                    tint = if (isSelected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(tr(language, "Ghairi", "Cancel"))
                    }
                    Button(
                        onClick = { onApply(selectedIconKey, selectedColorHex) },
                        shape = CircleShape,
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryAnalyticsEngine.colorSwatchCatalog.forEach { spec ->
                                    val hex = spec.hex
                                    val swatch = remember(hex) { parseHexColorSafe(hex) }
                                    val selected = colorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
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
                                                contentDescription = tr(language, spec.labelSw, spec.labelEn),
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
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



