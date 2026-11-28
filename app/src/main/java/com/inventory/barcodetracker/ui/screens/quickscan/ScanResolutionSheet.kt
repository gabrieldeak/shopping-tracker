package com.inventory.barcodetracker.ui.screens.quickscan

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import com.inventory.barcodetracker.ui.components.AppButton
import com.inventory.barcodetracker.ui.components.AppFilledTonalButton
import com.inventory.barcodetracker.ui.components.AppOutlinedButton
import com.inventory.barcodetracker.ui.components.AppOutlinedTextField
import com.inventory.barcodetracker.ui.components.AppQuantityField
import com.inventory.barcodetracker.ui.components.OfferDetailsEditor
import com.inventory.barcodetracker.ui.components.OfferSelectorDropdown
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.inventory.barcodetracker.data.local.entity.OfferEntity
import com.inventory.barcodetracker.data.local.entity.PieceEntity
import com.inventory.barcodetracker.data.local.entity.ProductEntity
import com.inventory.barcodetracker.data.local.entity.formatOfferBadge
import com.inventory.barcodetracker.service.OfferRecognitionService
import com.inventory.barcodetracker.service.TextRecognitionService
import com.inventory.barcodetracker.ui.components.OcrTextEditDialog
import com.inventory.barcodetracker.ui.i18n.LocalAppStrings
import com.inventory.barcodetracker.ui.theme.StockLowRed
import com.inventory.barcodetracker.ui.theme.StockLowRedContainer
import com.inventory.barcodetracker.ui.theme.StockOkGreen
import com.inventory.barcodetracker.ui.theme.StockOkGreenContainer
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanResolutionSheet(
    state: ScannedItemState,
    currencySymbol: String = "$",
    savedOffers: List<OfferEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSkipLookupToManual: () -> Unit = {},
    onAdjustPieceStock: (barcode: String, delta: Int) -> Unit,
    onAdjustProductStock: (sku: String, delta: Int) -> Unit,
    onCreatePiece: (PieceEntity) -> Unit,
    onCreateProduct: (ProductEntity) -> Unit,
    onNavigateToProductBom: (sku: String) -> Unit,
) {
    if (state is ScannedItemState.Idle) return
    val strings = LocalAppStrings.current

    val sheetScrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .verticalScroll(sheetScrollState)
        ) {
            when (state) {
                is ScannedItemState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "${strings.lookingUpBarcode} ${state.barcode}...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.checkingOnlineCatalogs,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onSkipLookupToManual) {
                            Text(strings.cancelAndEnterManually)
                        }
                    }
                }
                is ScannedItemState.FoundPiece -> {
                    PieceResolutionContent(
                        piece = state.piece,
                        currencySymbol = currencySymbol,
                        savedOffers = savedOffers,
                        scrollState = sheetScrollState,
                        onAdjustStock = { delta -> onAdjustPieceStock(state.piece.barcode, delta) },
                        onUpdatePiece = onCreatePiece,
                        onDismiss = onDismiss
                    )
                }
                is ScannedItemState.FoundProduct -> {
                    ProductResolutionContent(
                        product = state.product,
                        onAdjustStock = { delta -> onAdjustProductStock(state.product.productSku, delta) },
                        onViewBom = { onNavigateToProductBom(state.product.productSku) },
                        onDismiss = onDismiss
                    )
                }
                is ScannedItemState.NotFound -> {
                    NotFoundResolutionContent(
                        scannedBarcode = state.barcode,
                        initialName = state.initialName,
                        initialBrand = state.initialBrand,
                        initialCategory = state.initialCategory,
                        apisUnavailable = state.apisUnavailable,
                        currencySymbol = currencySymbol,
                        savedOffers = savedOffers,
                        scrollState = sheetScrollState,
                        onCreatePiece = { piece ->
                            onCreatePiece(piece)
                        },
                        onCreateProduct = { product ->
                            onCreateProduct(product)
                        },
                        onDismiss = onDismiss
                    )
                }
                ScannedItemState.Idle -> {}
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PieceResolutionContent(
    piece: PieceEntity,
    currencySymbol: String = "$",
    savedOffers: List<OfferEntity> = emptyList(),
    scrollState: ScrollState = rememberScrollState(),
    onAdjustStock: (Int) -> Unit,
    onUpdatePiece: (PieceEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()
    var showOfferEditor by remember { mutableStateOf(false) }
    var offerCardTopPx by remember { mutableIntStateOf(0) }

    var offerType by remember(piece) { mutableStateOf(piece.offerType) }
    var offerBuyQty by remember(piece) { mutableStateOf(if (piece.offerBuyQty == 0) "" else piece.offerBuyQty.toString()) }
    var offerPayQty by remember(piece) { mutableStateOf(if (piece.offerPayQty == 0) "" else piece.offerPayQty.toString()) }
    var offerFixedPrice by remember(piece) { mutableStateOf(if (piece.offerFixedPrice == 0.0) "" else String.format(Locale.US, "%.2f", piece.offerFixedPrice)) }
    var offerPercentOff by remember(piece) { mutableStateOf(if (piece.offerPercentOff == 0.0) "" else String.format(Locale.US, "%.0f", piece.offerPercentOff)) }
    var detectedOfferMessage by remember { mutableStateOf<String?>(null) }

    val cameraOfferLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let { bmp ->
            coroutineScope.launch {
                val lines = TextRecognitionService.processImage(bmp)
                val recognizedOffer = OfferRecognitionService.parseOfferFromText(lines)
                if (recognizedOffer != null) {
                    offerType = recognizedOffer.offerType
                    if (recognizedOffer.buyQty > 0) offerBuyQty = recognizedOffer.buyQty.toString()
                    if (recognizedOffer.payQty > 0) offerPayQty = recognizedOffer.payQty.toString()
                    if (recognizedOffer.fixedPrice > 0.0) offerFixedPrice = String.format(Locale.US, "%.2f", recognizedOffer.fixedPrice)
                    if (recognizedOffer.percentOff > 0.0) offerPercentOff = String.format(Locale.US, "%.0f", recognizedOffer.percentOff)
                    detectedOfferMessage = String.format(Locale.US, strings.autoDetectedOfferFmt, recognizedOffer.detectedText)
                } else {
                    detectedOfferMessage = strings.couldNotMatchDeal
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = strings.itemIdentified,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = piece.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = strings.close)
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("${strings.barcodeLabel} ${piece.barcode}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (piece.description.isNotBlank()) {
                Text(piece.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (piece.unitPrice > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, strings.unitPriceFmt, currencySymbol, piece.unitPrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (piece.offerType != "NONE" && piece.offerDescription.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "🏷️ ${piece.offerDescription}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Cart Quantity & Total Cost Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = strings.quantityInShoppingBasket,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = String.format(Locale.US, strings.inCartFmt, piece.stockQuantity),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            if (piece.unitPrice > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.itemSubtotal,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = String.format(Locale.US, "%s%.2f", currencySymbol, piece.calculatedTotal),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (piece.savings > 0) {
                        Text(
                            text = String.format(Locale.US, strings.savedFmt, currencySymbol, piece.savings),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Quick Offer Toggle / Manage Offer Button
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> offerCardTopPx = coords.positionInParent().y.toInt() },
        colors = CardDefaults.cardColors(
            containerColor = if (showOfferEditor) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (piece.offerType == "NONE" || piece.offerDescription.isBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.addStoreOfferLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    com.inventory.barcodetracker.ui.components.ActiveOfferBadgePill(
                        badgeText = piece.offerDescription,
                        onClear = {
                            offerType = "NONE"
                            offerBuyQty = ""
                            offerPayQty = ""
                            offerFixedPrice = ""
                            offerPercentOff = ""
                            detectedOfferMessage = null
                            showOfferEditor = false
                            onUpdatePiece(
                                piece.copy(
                                    offerType = "NONE",
                                    offerBuyQty = 0,
                                    offerPayQty = 0,
                                    offerFixedPrice = 0.0,
                                    offerPercentOff = 0.0
                                )
                            )
                        },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))

                if (showOfferEditor) {
                    AppOutlinedButton(
                        onClick = { showOfferEditor = false },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            strings.hide,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    AppButton(
                        onClick = { showOfferEditor = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            if (piece.offerType == "NONE") strings.setOfferBtn else strings.editOfferBtn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (showOfferEditor) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.storeSpecialOfferTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { cameraOfferLauncher.launch(null) }) {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = strings.scanOfferLabelDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (detectedOfferMessage != null) {
                    Text(
                        text = detectedOfferMessage!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                OfferSelectorDropdown(
                    offerType = offerType,
                    currencySymbol = currencySymbol,
                    savedOffers = savedOffers,
                    collapsible = false,
                    onSelectBuiltInType = { typeKey ->
                        offerType = typeKey
                        detectedOfferMessage = null
                        if (typeKey == "NONE") {
                            offerBuyQty = ""
                            offerPayQty = ""
                            offerFixedPrice = ""
                            offerPercentOff = ""
                        }
                    },
                    onSelectSavedOffer = { offer ->
                        offerType = offer.offerType
                        offerBuyQty = if (offer.buyQty > 0) offer.buyQty.toString() else ""
                        offerPayQty = if (offer.payQty > 0) offer.payQty.toString() else ""
                        offerFixedPrice = if (offer.fixedPrice > 0.0) String.format(Locale.US, "%.2f", offer.fixedPrice) else ""
                        offerPercentOff = if (offer.percentOff > 0.0) String.format(Locale.US, "%.0f", offer.percentOff) else ""
                        detectedOfferMessage = String.format(Locale.US, strings.selectedDealFmt, offer.title)
                    },
                    onExpanded = {
                        coroutineScope.launch {
                            kotlinx.coroutines.delay(150)
                            scrollState.animateScrollTo(maxOf(offerCardTopPx, scrollState.maxValue))
                            kotlinx.coroutines.delay(220)
                            scrollState.animateScrollTo(maxOf(offerCardTopPx, scrollState.maxValue))
                        }
                    },
                    newOfferContent = {
                        OfferDetailsEditor(
                            offerType = offerType,
                            currencySymbol = currencySymbol,
                            offerBuyQty = offerBuyQty,
                            onBuyQtyChange = { offerBuyQty = it },
                            offerPayQty = offerPayQty,
                            onPayQtyChange = { offerPayQty = it },
                            offerFixedPrice = offerFixedPrice,
                            onFixedPriceChange = { offerFixedPrice = it },
                            offerPercentOff = offerPercentOff,
                            onPercentOffChange = { offerPercentOff = it },
                            standardUnitPrice = piece.unitPrice
                        )
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                AppButton(
                    onClick = {
                        val updatedPiece = piece.copy(
                            offerType = offerType,
                            offerBuyQty = offerBuyQty.toIntOrNull() ?: 0,
                            offerPayQty = offerPayQty.toIntOrNull() ?: 0,
                            offerFixedPrice = offerFixedPrice.toDoubleOrNull() ?: 0.0,
                            offerPercentOff = offerPercentOff.toDoubleOrNull() ?: 0.0
                        )
                        onUpdatePiece(updatedPiece)
                        showOfferEditor = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.applyAndSaveOffer)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        text = strings.adjustQuantityInCart,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppOutlinedButton(
            onClick = { onAdjustStock(-1) },
            modifier = Modifier.weight(1f),
            enabled = piece.stockQuantity > 0
        ) {
            Text("- 1", fontWeight = FontWeight.Bold)
        }

        AppOutlinedButton(
            onClick = { onAdjustStock(-5) },
            modifier = Modifier.weight(1f),
            enabled = piece.stockQuantity >= 5
        ) {
            Text("- 5", fontWeight = FontWeight.Bold)
        }

        AppButton(
            onClick = { onAdjustStock(+1) },
            modifier = Modifier.weight(1f)
        ) {
            Text("+ 1", fontWeight = FontWeight.Bold)
        }

        AppButton(
            onClick = { onAdjustStock(+5) },
            modifier = Modifier.weight(1f)
        ) {
            Text("+ 5", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProductResolutionContent(
    product: ProductEntity,
    onAdjustStock: (Int) -> Unit,
    onViewBom: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = strings.assembledProduct,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = strings.close)
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text("SKU: ${product.productSku}", style = MaterialTheme.typography.bodyMedium)
    if (product.description.isNotBlank()) {
        Text(product.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Spacer(modifier = Modifier.height(12.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(strings.stockInHand, style = MaterialTheme.typography.labelMedium)
                Text(String.format(Locale.US, strings.unitsFmt, product.stockQuantity), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(strings.targetProduction, style = MaterialTheme.typography.labelMedium)
                Text(String.format(Locale.US, strings.unitsFmt, product.targetProductionCount), style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppOutlinedButton(
            onClick = { onAdjustStock(-1) },
            modifier = Modifier.weight(1f),
            enabled = product.stockQuantity > 0
        ) {
            Text("- 1", fontWeight = FontWeight.Bold)
        }

        AppButton(
            onClick = { onAdjustStock(+1) },
            modifier = Modifier.weight(1f)
        ) {
            Text("+ 1", fontWeight = FontWeight.Bold)
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    AppFilledTonalButton(
        onClick = {
            onDismiss()
            onViewBom()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(strings.viewProductComponents)
        Spacer(modifier = Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotFoundResolutionContent(
    scannedBarcode: String,
    initialName: String = "",
    initialBrand: String = "",
    initialCategory: String = "Grocery",
    apisUnavailable: Boolean = false,
    currencySymbol: String = "$",
    savedOffers: List<OfferEntity> = emptyList(),
    scrollState: ScrollState = rememberScrollState(),
    onCreatePiece: (PieceEntity) -> Unit,
    onCreateProduct: (ProductEntity) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()
    var offerCardTopPx by remember { mutableIntStateOf(0) }
    var name by remember(scannedBarcode, initialName) { mutableStateOf(initialName) }
    var unitPriceText by remember { mutableStateOf("") }
    var quantityText by remember(scannedBarcode) { mutableStateOf("1") }
    var category by remember(scannedBarcode, initialCategory) { mutableStateOf(initialCategory.ifEmpty { "Grocery" }) }
    var notes by remember(scannedBarcode, initialBrand) { mutableStateOf(initialBrand) }

    var offerType by remember { mutableStateOf("NONE") }
    var offerBuyQty by remember { mutableStateOf("") }
    var offerPayQty by remember { mutableStateOf("") }
    var offerFixedPrice by remember { mutableStateOf("") }
    var offerPercentOff by remember { mutableStateOf("") }
    var detectedOfferMessage by remember { mutableStateOf<String?>(null) }

    var ocrTextCandidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var editableOcrText by remember { mutableStateOf("") }
    var showOcrChoiceDialog by remember { mutableStateOf(false) }

    val cameraOcrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let { bmp ->
            coroutineScope.launch {
                val detected = TextRecognitionService.processImage(bmp)
                if (detected.isNotEmpty()) {
                    ocrTextCandidates = detected
                    editableOcrText = detected.joinToString(" ")
                    showOcrChoiceDialog = true
                }
            }
        }
    }

    val cameraOfferLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let { bmp ->
            coroutineScope.launch {
                val lines = TextRecognitionService.processImage(bmp)
                val recognizedOffer = OfferRecognitionService.parseOfferFromText(lines)
                if (recognizedOffer != null) {
                    offerType = recognizedOffer.offerType
                    if (recognizedOffer.buyQty > 0) offerBuyQty = recognizedOffer.buyQty.toString()
                    if (recognizedOffer.payQty > 0) offerPayQty = recognizedOffer.payQty.toString()
                    if (recognizedOffer.fixedPrice > 0.0) offerFixedPrice = String.format(Locale.US, "%.2f", recognizedOffer.fixedPrice)
                    if (recognizedOffer.percentOff > 0.0) offerPercentOff = String.format(Locale.US, "%.0f", recognizedOffer.percentOff)
                    detectedOfferMessage = String.format(Locale.US, strings.autoDetectedOfferFmt, recognizedOffer.detectedText)
                } else {
                    detectedOfferMessage = strings.couldNotMatchDeal
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = strings.unrecognizedBarcode,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = scannedBarcode,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = strings.close)
        }
    }

    if (apisUnavailable) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.apisUnavailableInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    AppOutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(strings.itemNameRequiredLabel) },
        placeholder = { Text(strings.itemNamePlaceholder) },
        trailingIcon = {
            IconButton(onClick = { cameraOcrLauncher.launch(null) }) {
                Icon(
                    Icons.Default.PhotoCamera,
                    contentDescription = strings.scanProductNameDesc,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppOutlinedTextField(
            value = unitPriceText,
            onValueChange = { unitPriceText = it },
            label = { Text(String.format(Locale.US, strings.priceLabelFmt, currencySymbol)) },
            prefix = { Text(currencySymbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
            singleLine = true
        )

        AppQuantityField(
            value = quantityText,
            onValueChange = { quantityText = it },
            label = strings.qtyLabel,
            minValue = 1,
            allowEmpty = false,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    AppOutlinedTextField(
        value = category,
        onValueChange = { category = it },
        label = { Text(strings.categorySectionLabel) },
        placeholder = { Text(strings.categoryPlaceholder) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )

    Spacer(modifier = Modifier.height(8.dp))

    AppOutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(strings.notesBrandLabel) },
        modifier = Modifier.fillMaxWidth(),
        maxLines = 2
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Store Special Offer / Multi-Buy Card
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> offerCardTopPx = coords.positionInParent().y.toInt() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.storeSpecialOfferOptional,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = { cameraOfferLauncher.launch(null) }) {
                    Icon(
                        Icons.Default.PhotoCamera,
                        contentDescription = strings.scanOfferLabelDesc,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (detectedOfferMessage != null) {
                Text(
                    text = detectedOfferMessage!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            val activeOfferBadge = if (offerType != "NONE") {
                formatOfferBadge(
                    offerType = offerType,
                    buyQty = offerBuyQty.toIntOrNull() ?: 0,
                    payQty = offerPayQty.toIntOrNull() ?: 0,
                    fixedPrice = offerFixedPrice.toDoubleOrNull() ?: 0.0,
                    percentOff = offerPercentOff.toDoubleOrNull() ?: 0.0,
                    currencySymbol = currencySymbol,
                )
            } else ""

            OfferSelectorDropdown(
                offerType = offerType,
                currencySymbol = currencySymbol,
                savedOffers = savedOffers,
                activeOfferBadge = activeOfferBadge,
                initialBuyQty = offerBuyQty,
                initialPayQty = offerPayQty,
                initialFixedPrice = offerFixedPrice,
                initialPercentOff = offerPercentOff,
                standardUnitPrice = unitPriceText.toDoubleOrNull() ?: 0.0,
                onSelectBuiltInType = { typeKey ->
                    offerType = typeKey
                    detectedOfferMessage = null
                    if (typeKey == "NONE") {
                        offerBuyQty = ""
                        offerPayQty = ""
                        offerFixedPrice = ""
                        offerPercentOff = ""
                    }
                },
                onSelectSavedOffer = { offer ->
                    offerType = offer.offerType
                    offerBuyQty = if (offer.buyQty > 0) offer.buyQty.toString() else ""
                    offerPayQty = if (offer.payQty > 0) offer.payQty.toString() else ""
                    offerFixedPrice = if (offer.fixedPrice > 0.0) String.format(Locale.US, "%.2f", offer.fixedPrice) else ""
                    offerPercentOff = if (offer.percentOff > 0.0) String.format(Locale.US, "%.0f", offer.percentOff) else ""
                    detectedOfferMessage = "Selected deal: \"${offer.title}\""
                },
                onSaveNewOffer = { newType, newBuy, newPay, newFixed, newPct ->
                    offerType = newType
                    offerBuyQty = newBuy
                    offerPayQty = newPay
                    offerFixedPrice = newFixed
                    offerPercentOff = newPct
                    detectedOfferMessage = null
                },
                onExpanded = {
                    coroutineScope.launch {
                        kotlinx.coroutines.delay(150)
                        scrollState.animateScrollTo(scrollState.maxValue)
                        kotlinx.coroutines.delay(220)
                        scrollState.animateScrollTo(scrollState.maxValue)
                    }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    AppButton(
        onClick = {
            if (name.isBlank()) return@AppButton
            val qty = maxOf(1, quantityText.toIntOrNull() ?: 1)
            val price = unitPriceText.toDoubleOrNull() ?: 0.0
            onCreatePiece(
                PieceEntity(
                    barcode = scannedBarcode,
                    name = name.trim(),
                    description = notes.trim(),
                    location = if (category.isBlank()) "Grocery" else category.trim(),
                    stockQuantity = maxOf(1, qty),
                    minStockThreshold = 0,
                    unitPrice = price,
                    offerType = offerType,
                    offerBuyQty = offerBuyQty.toIntOrNull() ?: 0,
                    offerPayQty = offerPayQty.toIntOrNull() ?: 0,
                    offerFixedPrice = offerFixedPrice.toDoubleOrNull() ?: 0.0,
                    offerPercentOff = offerPercentOff.toDoubleOrNull() ?: 0.0
                )
            )
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = name.isNotBlank()
    ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.saveItemAndAddToCart)
    }

    if (showOcrChoiceDialog) {
        OcrTextEditDialog(
            initialText = editableOcrText,
            linesDetected = ocrTextCandidates,
            onDismiss = { showOcrChoiceDialog = false },
            onConfirm = { editedName ->
                name = editedName
                showOcrChoiceDialog = false
            }
        )
    }
}
