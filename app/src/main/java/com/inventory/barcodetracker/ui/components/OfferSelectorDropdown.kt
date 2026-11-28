package com.inventory.barcodetracker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inventory.barcodetracker.data.local.entity.OfferEntity
import com.inventory.barcodetracker.ui.i18n.LocalAppStrings

@Composable
fun ActiveOfferBadgePill(
    badgeText: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Text(
                text = "🏷️ $badgeText",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(22.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = strings.remove,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfferSelectorDropdown(
    offerType: String,
    currencySymbol: String,
    savedOffers: List<OfferEntity>,
    onSelectBuiltInType: (String) -> Unit,
    onSelectSavedOffer: (OfferEntity) -> Unit,
    modifier: Modifier = Modifier,
    onExpanded: (() -> Unit)? = null,
    collapsible: Boolean = true,
    activeOfferBadge: String = "",
    initialBuyQty: String = "",
    initialPayQty: String = "",
    initialFixedPrice: String = "",
    initialPercentOff: String = "",
    standardUnitPrice: Double = 0.0,
    onSaveNewOffer: ((offerType: String, buyQty: String, payQty: String, fixedPrice: String, percentOff: String) -> Unit)? = null,
    newOfferContent: (@Composable () -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    val libraryOffers = remember(savedOffers) {
        savedOffers.filter { it.offerType != "VOUCHER" }
    }
    var isPickerOpen by remember { mutableStateOf(!collapsible) }
    // 0 = Saved Offers (default when any exist), 1 = New Offer
    var selectedTab by remember {
        mutableIntStateOf(
            if (!collapsible && offerType != "NONE") 1
            else if (libraryOffers.isNotEmpty()) 0
            else 1
        )
    }
    var searchText by remember { mutableStateOf("") }

    // Draft state for New Offer tab when explicit Save Offer confirmation is enabled
    var draftOfferType by remember { mutableStateOf(if (offerType != "NONE") offerType else "NONE") }
    var draftBuyQty by remember { mutableStateOf(initialBuyQty) }
    var draftPayQty by remember { mutableStateOf(initialPayQty) }
    var draftFixedPrice by remember { mutableStateOf(initialFixedPrice) }
    var draftPercentOff by remember { mutableStateOf(initialPercentOff) }

    LaunchedEffect(isPickerOpen) {
        if (isPickerOpen && onSaveNewOffer != null) {
            draftOfferType = if (offerType != "NONE") offerType else "NONE"
            draftBuyQty = initialBuyQty
            draftPayQty = initialPayQty
            draftFixedPrice = initialFixedPrice
            draftPercentOff = initialPercentOff
        }
    }

    LaunchedEffect(isPickerOpen, selectedTab) {
        if (isPickerOpen) {
            onExpanded?.invoke()
        }
    }

    val builtInOfferOptions = remember(currencySymbol, strings.languageCode) {
        listOf(
            "THREE_FOR_TWO" to strings.offerTypeLabel("THREE_FOR_TWO", currencySymbol),
            "MULTI_BUY_FIXED" to strings.offerTypeLabel("MULTI_BUY_FIXED", currencySymbol),
            "REDUCED_PRICE" to strings.offerTypeLabel("REDUCED_PRICE", currencySymbol),
            "PERCENT_OFF" to strings.offerTypeLabel("PERCENT_OFF", currencySymbol)
        )
    }
    val filterQuery = searchText.trim()
    val filteredLibrary = libraryOffers.filter { offer ->
        filterQuery.isEmpty() ||
            offer.title.contains(filterQuery, ignoreCase = true) ||
            offer.getDisplayBadge(currencySymbol).contains(filterQuery, ignoreCase = true) ||
            offer.offerType.contains(filterQuery, ignoreCase = true)
    }

    val displayBadge = activeOfferBadge.ifBlank {
        if (offerType != "NONE") strings.offerTypeLabel(offerType, currencySymbol) else ""
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (collapsible && !isPickerOpen) {
            if (offerType == "NONE" || displayBadge.isBlank()) {
                Surface(
                    onClick = {
                        isPickerOpen = true
                        selectedTab = if (libraryOffers.isNotEmpty()) 0 else 1
                        onExpanded?.invoke()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.addOffer,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActiveOfferBadgePill(
                        badgeText = displayBadge,
                        onClear = { onSelectBuiltInType("NONE") },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            isPickerOpen = true
                            onExpanded?.invoke()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(strings.editOfferBtn, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        AnimatedVisibility(visible = isPickerOpen) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val savedLabel = if (libraryOffers.isNotEmpty()) "${strings.savedOffersTab} (${libraryOffers.size})" else strings.savedOffersTab
                    if (selectedTab == 0) {
                        AppButton(
                            onClick = {
                                selectedTab = 0
                                onExpanded?.invoke()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Text(
                                text = savedLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        AppOutlinedButton(
                            onClick = {
                                selectedTab = 0
                                onExpanded?.invoke()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Text(
                                text = savedLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (selectedTab == 1) {
                        AppButton(
                            onClick = {
                                selectedTab = 1
                                onExpanded?.invoke()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Text(
                                text = strings.newOfferTab,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        AppOutlinedButton(
                            onClick = {
                                selectedTab = 1
                                onExpanded?.invoke()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Text(
                                text = strings.newOfferTab,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (collapsible) {
                        IconButton(
                            onClick = { isPickerOpen = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = strings.hide,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    if (libraryOffers.isEmpty()) {
                        Text(
                            text = strings.noSavedOffersYetHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    } else {
                        AppOutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            placeholder = { Text(strings.searchOfferPlaceholder) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = if (searchText.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { searchText = "" },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = strings.clearOfferSearchDesc,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp)
                            ) {
                                if (filteredLibrary.isNotEmpty()) {
                                    filteredLibrary.forEachIndexed { idx, offer ->
                                        val badge = offer.getDisplayBadge(currencySymbol)
                                        val offerDisplay = if (offer.title.isNotBlank() && !offer.title.equals(badge, ignoreCase = true)) {
                                            "${offer.title} ($badge)"
                                        } else {
                                            badge
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onSelectSavedOffer(offer)
                                                    searchText = ""
                                                    if (collapsible) isPickerOpen = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocalOffer,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = offerDisplay,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (idx < filteredLibrary.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = strings.noMatchingOffers,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp)
                        ) {
                            val activeTypeForList = if (onSaveNewOffer != null) draftOfferType else offerType
                            builtInOfferOptions.forEachIndexed { idx, (typeKey, label) ->
                                val isSelected = activeTypeForList == typeKey
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (onSaveNewOffer != null) {
                                                if (draftOfferType != typeKey) {
                                                    draftOfferType = typeKey
                                                    draftBuyQty = if (typeKey == "THREE_FOR_TWO" || typeKey == "MULTI_BUY_FIXED") "1" else ""
                                                    draftPayQty = if (typeKey == "THREE_FOR_TWO") "1" else ""
                                                    draftFixedPrice = ""
                                                    draftPercentOff = ""
                                                }
                                            } else {
                                                onSelectBuiltInType(typeKey)
                                            }
                                            onExpanded?.invoke()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (idx < builtInOfferOptions.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (onSaveNewOffer != null) {
                        if (draftOfferType != "NONE") {
                            OfferDetailsEditor(
                                offerType = draftOfferType,
                                currencySymbol = currencySymbol,
                                offerBuyQty = draftBuyQty,
                                onBuyQtyChange = { draftBuyQty = it },
                                offerPayQty = draftPayQty,
                                onPayQtyChange = { draftPayQty = it },
                                offerFixedPrice = draftFixedPrice,
                                onFixedPriceChange = { draftFixedPrice = it },
                                offerPercentOff = draftPercentOff,
                                onPercentOffChange = { draftPercentOff = it },
                                standardUnitPrice = standardUnitPrice
                            )
                            val canSaveOffer = isOfferInputValid(
                                offerType = draftOfferType,
                                buyQtyText = draftBuyQty,
                                payQtyText = draftPayQty,
                                fixedPriceText = draftFixedPrice,
                                percentOffText = draftPercentOff
                            )
                            AppButton(
                                onClick = {
                                    onSaveNewOffer(
                                        draftOfferType,
                                        draftBuyQty,
                                        draftPayQty,
                                        draftFixedPrice,
                                        draftPercentOff
                                    )
                                    if (collapsible) isPickerOpen = false
                                },
                                enabled = canSaveOffer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.saveOffer, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        newOfferContent?.invoke()
                    }
                }
            }
        }
    }
}
