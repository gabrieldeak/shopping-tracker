package com.inventory.barcodetracker.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.inventory.barcodetracker.data.local.entity.OfferEntity
import com.inventory.barcodetracker.data.local.entity.PieceEntity
import com.inventory.barcodetracker.data.local.entity.ShoppingListEntity
import com.inventory.barcodetracker.data.local.entity.formatOfferBadge
import com.inventory.barcodetracker.service.OfferRecognitionService
import com.inventory.barcodetracker.service.TextRecognitionService
import com.inventory.barcodetracker.ui.i18n.LocalAppStrings
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AddItemsToBasketDialog(
    shoppingLists: List<ShoppingListEntity>,
    selectedCount: Int,
    onDismiss: () -> Unit,
    onConfirmAdd: (List<Long>, Int) -> Unit,
    initialCheckedListIds: Set<Long>? = null,
    itemSubtitle: String? = null,
    currencySymbol: String = "",
    savedOffers: List<OfferEntity> = emptyList(),
    onConfirmAddWithOffer: ((List<Long>, Int, OfferEntity?) -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()
    val dialogScrollState = rememberScrollState()
    var offerSectionTopPx by remember { mutableIntStateOf(0) }
    val checkedListIds = remember { mutableStateMapOf<Long, Boolean>() }
    var quantityToAdd by remember { mutableIntStateOf(1) }

    var showOfferEditor by remember { mutableStateOf(false) }
    var offerType by remember { mutableStateOf("NONE") }
    var offerBuyQty by remember { mutableStateOf("") }
    var offerPayQty by remember { mutableStateOf("") }
    var offerFixedPrice by remember { mutableStateOf("") }
    var offerPercentOff by remember { mutableStateOf("") }
    var selectedOfferTitle by remember { mutableStateOf("") }

    val currentOfferBadge = if (offerType != "NONE") {
        formatOfferBadge(
            offerType = offerType,
            buyQty = offerBuyQty.toIntOrNull() ?: 0,
            payQty = offerPayQty.toIntOrNull() ?: 0,
            fixedPrice = offerFixedPrice.toDoubleOrNull() ?: 0.0,
            percentOff = offerPercentOff.toDoubleOrNull() ?: 0.0,
            currencySymbol = currencySymbol,
        )
    } else ""

    LaunchedEffect(shoppingLists, initialCheckedListIds) {
        if (checkedListIds.isEmpty()) {
            val preselected = initialCheckedListIds?.takeIf { it.isNotEmpty() }
            shoppingLists.forEach { list ->
                checkedListIds[list.id] = preselected?.contains(list.id) ?: true
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.addToBasketsTitle)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (onConfirmAddWithOffer != null) 460.dp else 380.dp)
                    .then(if (onConfirmAddWithOffer != null) Modifier.verticalScroll(dialogScrollState) else Modifier)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!itemSubtitle.isNullOrBlank()) {
                    Text(
                        text = itemSubtitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    String.format(Locale.US, strings.addToBasketsPromptFmt, selectedCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (shoppingLists.isEmpty()) {
                    Text(
                        strings.noBasketsExistYet,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.qtyLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            QuantityStepperInput(
                                quantity = quantityToAdd,
                                onQuantityChange = { quantityToAdd = maxOf(1, it) }
                            )
                        }
                    }

                    if (onConfirmAddWithOffer != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords -> offerSectionTopPx = coords.positionInParent().y.toInt() }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (offerType == "NONE" || currentOfferBadge.isBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Default.LocalOffer,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.addStoreOfferLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else {
                                        ActiveOfferBadgePill(
                                            badgeText = currentOfferBadge,
                                            onClear = {
                                                offerType = "NONE"
                                                offerBuyQty = ""
                                                offerPayQty = ""
                                                offerFixedPrice = ""
                                                offerPercentOff = ""
                                                selectedOfferTitle = ""
                                                showOfferEditor = false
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
                                                if (offerType == "NONE") strings.setOfferBtn else strings.editOfferBtn,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                if (showOfferEditor) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    OfferSelectorDropdown(
                                        offerType = offerType,
                                        currencySymbol = currencySymbol,
                                        savedOffers = savedOffers,
                                        collapsible = false,
                                        initialBuyQty = offerBuyQty,
                                        initialPayQty = offerPayQty,
                                        initialFixedPrice = offerFixedPrice,
                                        initialPercentOff = offerPercentOff,
                                        onSelectBuiltInType = { typeKey ->
                                            offerType = typeKey
                                            selectedOfferTitle = ""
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
                                            selectedOfferTitle = offer.title
                                            showOfferEditor = false
                                        },
                                        onSaveNewOffer = { newType, newBuy, newPay, newFixed, newPct ->
                                            offerType = newType
                                            offerBuyQty = newBuy
                                            offerPayQty = newPay
                                            offerFixedPrice = newFixed
                                            offerPercentOff = newPct
                                            selectedOfferTitle = ""
                                            showOfferEditor = false
                                        },
                                        onExpanded = {
                                            coroutineScope.launch {
                                                kotlinx.coroutines.delay(150)
                                                dialogScrollState.animateScrollTo(offerSectionTopPx)
                                                kotlinx.coroutines.delay(220)
                                                dialogScrollState.animateScrollTo(offerSectionTopPx)
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            shoppingLists.forEach { list ->
                                val isChecked = checkedListIds[list.id] == true
                                Card(
                                    onClick = { checkedListIds[list.id] = !isChecked },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isChecked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checkedListIds[list.id] = it }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            list.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(shoppingLists, key = { it.id }) { list ->
                                val isChecked = checkedListIds[list.id] == true
                                Card(
                                    onClick = { checkedListIds[list.id] = !isChecked },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isChecked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checkedListIds[list.id] = it }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            list.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            AppButton(
                onClick = {
                    val targetIds = checkedListIds.filterValues { it }.keys.toList()
                    if (onConfirmAddWithOffer != null) {
                        val chosenOffer = if (offerType != "NONE") {
                            OfferEntity(
                                title = selectedOfferTitle.ifBlank { currentOfferBadge },
                                offerType = offerType,
                                buyQty = offerBuyQty.toIntOrNull() ?: 0,
                                payQty = offerPayQty.toIntOrNull() ?: 0,
                                fixedPrice = offerFixedPrice.toDoubleOrNull() ?: 0.0,
                                percentOff = offerPercentOff.toDoubleOrNull() ?: 0.0,
                            )
                        } else null
                        onConfirmAddWithOffer(targetIds, quantityToAdd, chosenOffer)
                    } else {
                        onConfirmAdd(targetIds, quantityToAdd)
                    }
                },
                enabled = checkedListIds.any { it.value }
            ) {
                Text(strings.addItems)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun ScannedPieceAddDialog(
    piece: PieceEntity,
    shoppingLists: List<ShoppingListEntity>,
    currencySymbol: String,
    savedOffers: List<OfferEntity>,
    initialCheckedListIds: Set<Long>? = null,
    onDismiss: () -> Unit,
    onConfirmAdd: (List<Long>, Int, PieceEntity) -> Unit,
) {
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()
    val dialogScrollState = rememberScrollState()
    var offerSectionTopPx by remember { mutableIntStateOf(0) }
    val checkedListIds = remember { mutableStateMapOf<Long, Boolean>() }
    var quantityToAdd by remember(piece.barcode) { mutableIntStateOf(1) }

    var showOfferEditor by remember(piece.barcode) { mutableStateOf(false) }
    var offerType by remember(piece.barcode) { mutableStateOf(piece.offerType) }
    var offerBuyQty by remember(piece.barcode) { mutableStateOf(if (piece.offerBuyQty == 0) "" else piece.offerBuyQty.toString()) }
    var offerPayQty by remember(piece.barcode) { mutableStateOf(if (piece.offerPayQty == 0) "" else piece.offerPayQty.toString()) }
    var offerFixedPrice by remember(piece.barcode) { mutableStateOf(if (piece.offerFixedPrice == 0.0) "" else String.format(Locale.US, "%.2f", piece.offerFixedPrice)) }
    var offerPercentOff by remember(piece.barcode) { mutableStateOf(if (piece.offerPercentOff == 0.0) "" else String.format(Locale.US, "%.0f", piece.offerPercentOff)) }
    var detectedOfferMessage by remember(piece.barcode) { mutableStateOf<String?>(null) }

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

    LaunchedEffect(shoppingLists, initialCheckedListIds) {
        if (checkedListIds.isEmpty()) {
            val preselected = initialCheckedListIds?.takeIf { it.isNotEmpty() }
            shoppingLists.forEach { list ->
                checkedListIds[list.id] = preselected?.contains(list.id) ?: true
            }
        }
    }

    val currentOfferBadge = if (offerType != "NONE") {
        formatOfferBadge(
            offerType = offerType,
            buyQty = offerBuyQty.toIntOrNull() ?: 0,
            payQty = offerPayQty.toIntOrNull() ?: 0,
            fixedPrice = offerFixedPrice.toDoubleOrNull() ?: 0.0,
            percentOff = offerPercentOff.toDoubleOrNull() ?: 0.0,
            currencySymbol = currencySymbol,
        )
    } else ""

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.addToBasketsTitle)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(dialogScrollState)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val pricePart = if (piece.unitPrice > 0) String.format(Locale.US, " • %s%.2f", currencySymbol, piece.unitPrice) else ""
                Text(
                    text = "${piece.name}$pricePart",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Quantity Stepper
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.qtyLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        QuantityStepperInput(
                            quantity = quantityToAdd,
                            onQuantityChange = { quantityToAdd = maxOf(1, it) }
                        )
                    }
                }

                // Store Special Offer Toggle & Editor
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords -> offerSectionTopPx = coords.positionInParent().y.toInt() }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (offerType == "NONE" || currentOfferBadge.isBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.addStoreOfferLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                ActiveOfferBadgePill(
                                    badgeText = currentOfferBadge,
                                    onClear = {
                                        offerType = "NONE"
                                        offerBuyQty = ""
                                        offerPayQty = ""
                                        offerFixedPrice = ""
                                        offerPercentOff = ""
                                        detectedOfferMessage = null
                                        showOfferEditor = false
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
                                        if (offerType == "NONE") strings.setOfferBtn else strings.editOfferBtn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (showOfferEditor) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.storeSpecialOfferTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { cameraOfferLauncher.launch(null) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PhotoCamera,
                                        contentDescription = strings.scanOfferLabelDesc,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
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

                            OfferSelectorDropdown(
                                offerType = offerType,
                                currencySymbol = currencySymbol,
                                savedOffers = savedOffers,
                                collapsible = false,
                                initialBuyQty = offerBuyQty,
                                initialPayQty = offerPayQty,
                                initialFixedPrice = offerFixedPrice,
                                initialPercentOff = offerPercentOff,
                                standardUnitPrice = piece.unitPrice,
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
                                    showOfferEditor = false
                                },
                                onSaveNewOffer = { newType, newBuy, newPay, newFixed, newPct ->
                                    offerType = newType
                                    offerBuyQty = newBuy
                                    offerPayQty = newPay
                                    offerFixedPrice = newFixed
                                    offerPercentOff = newPct
                                    detectedOfferMessage = null
                                    showOfferEditor = false
                                },
                                onExpanded = {
                                    coroutineScope.launch {
                                        kotlinx.coroutines.delay(150)
                                        dialogScrollState.animateScrollTo(offerSectionTopPx)
                                        kotlinx.coroutines.delay(220)
                                        dialogScrollState.animateScrollTo(offerSectionTopPx)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }

                // Target Basket(s)
                if (shoppingLists.isEmpty()) {
                    Text(
                        strings.noBasketsExistYet,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shoppingLists.forEach { list ->
                            val isChecked = checkedListIds[list.id] == true
                            Card(
                                onClick = { checkedListIds[list.id] = !isChecked },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChecked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checkedListIds[list.id] = it }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        list.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            AppButton(
                onClick = {
                    val targetIds = checkedListIds.filterValues { it }.keys.toList()
                    val updatedPiece = piece.copy(
                        offerType = offerType,
                        offerBuyQty = if (offerType == "NONE") 0 else (offerBuyQty.toIntOrNull() ?: 0),
                        offerPayQty = if (offerType == "NONE") 0 else (offerPayQty.toIntOrNull() ?: 0),
                        offerFixedPrice = if (offerType == "NONE") 0.0 else (offerFixedPrice.toDoubleOrNull() ?: 0.0),
                        offerPercentOff = if (offerType == "NONE") 0.0 else (offerPercentOff.toDoubleOrNull() ?: 0.0),
                    )
                    onConfirmAdd(targetIds, quantityToAdd, updatedPiece)
                },
                enabled = checkedListIds.any { it.value }
            ) {
                Text(strings.addItems)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
