package com.lakubekas.app.ui.product.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.ProductDetail
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.ProductStatusBadge
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.FieldLabel
import com.lakubekas.app.ui.components.InputSheet
import com.lakubekas.app.ui.components.LbBottomSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbChip
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbTextField
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.NetImage
import com.lakubekas.app.ui.components.RatingSummary
import com.lakubekas.app.ui.components.SheetError
import com.lakubekas.app.ui.components.SheetTitle
import com.lakubekas.app.ui.components.StatusBadge
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.navigation.AppMode
import com.lakubekas.app.ui.theme.DangerContainer
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InkTertiary
import com.lakubekas.app.ui.theme.StatusPendingBg
import com.lakubekas.app.ui.theme.StatusPendingInk
import com.lakubekas.app.ui.theme.Tile

private enum class DetailSheet { Offer, Report, Delete, Archive, Block }

@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    onOpenSeller: (Int) -> Unit,
    onOpenOffer: (Int) -> Unit,
    onOpenTransaction: (Int) -> Unit,
    onBuy: (productId: Int) -> Unit,
    onEdit: (productId: Int) -> Unit,
    onRequireLogin: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ProductDetailViewModel = viewModel(factory = ProductDetailViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<DetailSheet?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LaunchedEffect(state.closeSheetSignal) { if (state.closeSheetSignal > 0) sheet = null }
    CollectEvents(viewModel.events, onShowMessage, onFinish = onBack) { event ->
        if (event is UiEvent.OpenOffer) onOpenOffer(event.id)
    }

    val product = state.product
    when {
        state.isLoading && product == null -> LoadingView()
        product == null -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back)) }
            ErrorView(message = state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
        }
        else -> {
            val requireMember: (() -> Unit) -> () -> Unit = { action -> { if (mode == AppMode.Guest) onRequireLogin() else action() } }
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Gallery(
                        product = product,
                        showFavorite = !product.isOwner && mode != AppMode.Admin,
                        onBack = onBack,
                        onToggleFavorite = requireMember { viewModel.toggleFavorite() },
                    )
                    ProductInfo(product = product, onOpenSeller = onOpenSeller)
                    if (!product.isOwner && mode != AppMode.Admin) {
                        TextButton(
                            onClick = requireMember {
                                viewModel.clearSheetError()
                                sheet = DetailSheet.Report
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.detail_report), color = InkSecondary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
                HorizontalDivider(color = DividerColor)
                ActionBar(
                    product = product,
                    mode = mode,
                    onOffer = requireMember {
                        viewModel.clearSheetError()
                        sheet = DetailSheet.Offer
                    },
                    onBuy = requireMember { onBuy(product.id) },
                    onOpenOffer = { product.myOffer?.let { onOpenOffer(it.id) } },
                    onOpenTransaction = { product.myTransactionId?.let(onOpenTransaction) },
                    onEdit = { onEdit(product.id) },
                    onArchive = { sheet = DetailSheet.Archive },
                    onDelete = {
                        viewModel.clearSheetError()
                        sheet = DetailSheet.Delete
                    },
                    onBlock = {
                        viewModel.clearSheetError()
                        sheet = DetailSheet.Block
                    },
                )
            }

            val sheetError = state.sheetError?.asString()
            when (sheet) {
                DetailSheet.Offer -> OfferSheet(
                    listedPrice = product.price,
                    loading = state.isBusy,
                    serverError = sheetError,
                    onSend = viewModel::sendOffer,
                    onDismiss = { sheet = null },
                )
                DetailSheet.Report -> ReportSheet(
                    loading = state.isBusy,
                    serverError = sheetError,
                    onSend = viewModel::sendReport,
                    onDismiss = { sheet = null },
                )
                DetailSheet.Delete -> LbConfirmSheet(
                    title = stringResource(R.string.product_delete_title),
                    message = sheetError ?: stringResource(R.string.product_delete_message),
                    confirmText = stringResource(R.string.product_delete_yes),
                    onConfirm = viewModel::delete,
                    onDismiss = { sheet = null },
                    loading = state.isBusy,
                )
                DetailSheet.Archive -> {
                    val archive = product.status == "active"
                    LbConfirmSheet(
                        title = stringResource(if (archive) R.string.product_archive_title else R.string.product_unarchive_title),
                        message = sheetError ?: stringResource(if (archive) R.string.product_archive_message else R.string.product_unarchive_message),
                        confirmText = stringResource(if (archive) R.string.product_archive_yes else R.string.product_unarchive_yes),
                        onConfirm = { viewModel.setArchived(archive) },
                        onDismiss = { sheet = null },
                        loading = state.isBusy,
                    )
                }
                DetailSheet.Block -> if (product.status == "blocked") {
                    LbConfirmSheet(
                        title = stringResource(R.string.admin_unblock_title),
                        message = sheetError ?: stringResource(R.string.admin_unblock_message),
                        confirmText = stringResource(R.string.admin_unblock_yes),
                        onConfirm = { viewModel.setBlocked(false, null) },
                        onDismiss = { sheet = null },
                        loading = state.isBusy,
                    )
                } else {
                    InputSheet(
                        title = stringResource(R.string.admin_block_title),
                        message = stringResource(R.string.admin_block_message),
                        confirmText = stringResource(R.string.admin_block_yes),
                        placeholder = stringResource(R.string.field_reason),
                        loading = state.isBusy,
                        serverError = sheetError,
                        validate = { value -> Validators.reason(value)?.let { stringResource(it) } },
                        onConfirm = { viewModel.setBlocked(true, it) },
                        onDismiss = { sheet = null },
                    )
                }
                null -> Unit
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Gallery(
    product: ProductDetail,
    showFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val images = product.images
    val pagerState = rememberPagerState(pageCount = { images.size.coerceAtLeast(1) })
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(Tile),
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            NetImage(
                url = images.getOrNull(page)?.url,
                contentDescription = stringResource(R.string.detail_photo_n, page + 1, product.title),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CircleIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Ink)
            }
            if (showFavorite) {
                val favorited = product.favoriteId != null
                CircleIconButton(onClick = onToggleFavorite, dark = true) {
                    Icon(
                        imageVector = if (favorited) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(if (favorited) R.string.action_unfavorite else R.string.action_favorite),
                        tint = Color.White,
                    )
                }
            }
        }
        if (images.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(images.size) { index ->
                    Box(
                        modifier = Modifier
                            .size(if (index == pagerState.currentPage) 10.dp else 7.dp)
                            .background(if (index == pagerState.currentPage) Ink else InkTertiary, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun CircleIconButton(onClick: () -> Unit, dark: Boolean = false, content: @Composable () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = if (dark) Ink else Color.White, modifier = Modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductInfo(product: ProductDetail, onOpenSeller: (Int) -> Unit) {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (product.status == "blocked") {
            Surface(color = DangerContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Block, contentDescription = null, tint = Danger)
                    Text(
                        text = stringResource(R.string.detail_blocked_reason, product.blockReason ?: "-"),
                        color = Danger,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (product.status != "active") ProductStatusBadge(product.status)
            StatusBadge(stringResource(Labels.condition(product.condition)), Tile, Ink)
            if (product.isNegotiable) StatusBadge(stringResource(R.string.label_negotiable), StatusPendingBg, StatusPendingInk)
            StatusBadge(product.category.name, Tile, Ink)
        }
        Text(product.title, style = MaterialTheme.typography.headlineSmall)
        Text(Formatters.rupiah(product.price), style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(16.dp))
                Text(product.cityName, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.Visibility, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.detail_views, product.viewCount), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }
        Text(
            text = stringResource(R.string.detail_posted, DateFormats.date(product.createdAt), DateFormats.dateTime(product.updatedAt)),
            style = MaterialTheme.typography.bodySmall,
            color = InkTertiary,
        )
        HorizontalDivider(color = DividerColor)
        Text(stringResource(R.string.detail_description), style = MaterialTheme.typography.titleMedium)
        Text(product.description, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        HorizontalDivider(color = DividerColor)

        val seller = product.seller
        LbCard(onClick = { onOpenSeller(seller.id) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UserAvatar(name = seller.name, avatarUrl = seller.avatarUrl, size = 52.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(seller.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.detail_seller_meta, seller.city ?: "-", DateFormats.monthYear(seller.createdAt)),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                    RatingSummary(average = Formatters.rating(seller.ratingAvg), count = seller.ratingCount)
                }
                Text(stringResource(R.string.detail_seller_sold, seller.soldCount), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Tombol bawah sesuai peran dan status barang (REQ-SRC-05). */
@Composable
private fun ActionBar(
    product: ProductDetail,
    mode: AppMode,
    onOffer: () -> Unit,
    onBuy: () -> Unit,
    onOpenOffer: () -> Unit,
    onOpenTransaction: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onBlock: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            mode == AppMode.Admin -> LbButton(
                text = stringResource(if (product.status == "blocked") R.string.admin_unblock_yes else R.string.admin_block_yes),
                onClick = onBlock,
                style = if (product.status == "blocked") LbButtonStyle.Primary else LbButtonStyle.Danger,
                leadingIcon = Icons.Outlined.Block,
                modifier = Modifier.weight(1f),
            )
            product.isOwner -> {
                if (product.status == "active" || product.status == "archived") {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete), tint = Danger)
                    }
                    LbButton(
                        text = stringResource(if (product.status == "active") R.string.product_archive_yes else R.string.product_unarchive_yes),
                        onClick = onArchive,
                        style = LbButtonStyle.Outline,
                        leadingIcon = if (product.status == "active") Icons.Outlined.Archive else Icons.Outlined.Unarchive,
                        modifier = Modifier.weight(1f),
                    )
                    LbButton(
                        text = stringResource(R.string.action_edit),
                        onClick = onEdit,
                        leadingIcon = Icons.Outlined.Edit,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.detail_owner_locked, stringResource(Labels.productStatus(product.status))),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            product.myTransactionId != null -> LbButton(
                text = stringResource(R.string.detail_view_transaction),
                onClick = onOpenTransaction,
                modifier = Modifier.weight(1f),
            )
            product.myOffer != null -> {
                LbButton(
                    text = stringResource(R.string.detail_view_offer, stringResource(Labels.offerStatus(product.myOffer.status))),
                    onClick = onOpenOffer,
                    modifier = Modifier.weight(1f),
                )
            }
            !product.isActive || product.hasRunningTransaction -> Text(
                text = stringResource(R.string.detail_unavailable),
                style = MaterialTheme.typography.titleSmall,
                color = InkSecondary,
                modifier = Modifier.weight(1f),
            )
            else -> {
                if (product.isNegotiable) {
                    LbButton(
                        text = stringResource(R.string.detail_offer),
                        onClick = onOffer,
                        style = LbButtonStyle.Outline,
                        modifier = Modifier.weight(1f),
                    )
                }
                LbButton(text = stringResource(R.string.detail_buy), onClick = onBuy, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** REQ-OFR-01, REQ-OFR-02: harga tawaran + pesan opsional, peringatan bila di bawah 50% harga iklan. */
@Composable
private fun OfferSheet(
    listedPrice: Long,
    loading: Boolean,
    serverError: String?,
    onSend: (Long, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var price by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val parsed = Formatters.parsePrice(price)
    val priceError = if (submitted) Validators.offerPrice(parsed, listedPrice) else null
    val messageError = Validators.maxLength(message, 300)

    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.offer_sheet_title))
        Text(stringResource(R.string.offer_sheet_listed, Formatters.rupiah(listedPrice)), color = InkSecondary)
        FieldLabel(stringResource(R.string.offer_price))
        LbTextField(
            value = price,
            onValueChange = { price = Formatters.digitsOnly(it) },
            placeholder = stringResource(R.string.offer_price_placeholder),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            error = priceError?.let { stringResource(it) },
        )
        if (parsed != null && parsed > 0) Text(Formatters.rupiah(parsed), style = MaterialTheme.typography.titleMedium)
        if (Validators.isLowOffer(parsed, listedPrice)) {
            Surface(color = StatusPendingBg, shape = MaterialTheme.shapes.small) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Warning, contentDescription = null, tint = StatusPendingInk)
                    Text(stringResource(R.string.offer_low_warning), color = StatusPendingInk, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        FieldLabel(stringResource(R.string.offer_message))
        LbTextField(
            value = message,
            onValueChange = { message = it.take(300) },
            placeholder = stringResource(R.string.offer_message_placeholder),
            singleLine = false,
            minLines = 2,
            error = messageError?.let { stringResource(it) },
        )
        if (serverError != null) SheetError(serverError)
        LbButton(
            text = stringResource(R.string.offer_send),
            loading = loading,
            onClick = {
                submitted = true
                if (Validators.offerPrice(parsed, listedPrice) == null && messageError == null && parsed != null) onSend(parsed, message)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** REQ-RPT-01: alasan + keterangan 10–500 karakter. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportSheet(
    loading: Boolean,
    serverError: String?,
    onSend: (reason: String, description: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf<String?>(null) }
    var description by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val descriptionError = if (submitted) Validators.reportDescription(description) else null

    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.report_sheet_title))
        Text(stringResource(R.string.report_sheet_message), color = InkSecondary, style = MaterialTheme.typography.bodyMedium)
        FieldLabel(stringResource(R.string.report_reason))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Labels.REPORT_REASONS.forEach { key ->
                LbChip(label = stringResource(Labels.reportReason(key)), selected = reason == key, onClick = { reason = key })
            }
        }
        if (submitted && reason == null) SheetError(stringResource(R.string.validation_report_reason))
        FieldLabel(stringResource(R.string.report_description))
        LbTextField(
            value = description,
            onValueChange = { description = it.take(500) },
            placeholder = stringResource(R.string.report_description_placeholder),
            singleLine = false,
            minLines = 3,
            error = descriptionError?.let { stringResource(it) },
        )
        if (serverError != null) SheetError(serverError)
        LbButton(
            text = stringResource(R.string.report_send),
            loading = loading,
            onClick = {
                submitted = true
                val selected = reason
                if (selected != null && Validators.reportDescription(description) == null) onSend(selected, description)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
