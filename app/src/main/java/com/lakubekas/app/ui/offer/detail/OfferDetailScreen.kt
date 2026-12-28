package com.lakubekas.app.ui.offer.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.Offer
import com.lakubekas.app.data.model.OfferMessage
import com.lakubekas.app.data.repository.OfferRepository
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.OfferStatusBadge
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.InfoRow
import com.lakubekas.app.ui.components.InputSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbRefreshBox
import com.lakubekas.app.ui.components.LbTextField
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InkTertiary
import com.lakubekas.app.ui.theme.InputFill
import com.lakubekas.app.ui.theme.StatusPendingInk
import com.lakubekas.app.ui.theme.Tile
import kotlinx.coroutines.delay

private enum class OfferSheet { Accept, Reject, Counter, UpdatePrice, Cancel }

@Composable
fun OfferDetailScreen(
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onCheckout: (offerId: Int) -> Unit,
    onOpenTransaction: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: OfferDetailViewModel = viewModel(factory = OfferDetailViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<OfferSheet?>(null) }
    val listState = rememberLazyListState()

    CollectEvents(viewModel.events, onShowMessage)
    LaunchedEffect(state.closeSheetSignal) { if (state.closeSheetSignal > 0) sheet = null }
    // REQ-OFR-08: muat ulang thread setiap 10 detik selama halaman terbuka
    LaunchedEffect(Unit) {
        viewModel.load()
        while (true) {
            delay(OfferDetailViewModel.POLL_INTERVAL_MS)
            viewModel.poll()
        }
    }
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.size + 1)
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        LbTopBar(title = stringResource(R.string.title_offer_detail), onBack = onBack)
        val offer = state.offer
        when {
            state.isLoading && offer == null -> LoadingView()
            offer == null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = viewModel::load)
            else -> {
                LbRefreshBox(isRefreshing = state.isRefreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item { OfferSummary(offer = offer, onOpenProduct = { onOpenProduct(offer.product.id) }) }
                        item {
                            Text(
                                stringResource(R.string.offer_thread_title),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(state.messages, key = { it.id }) { message -> MessageBubble(message) }
                        item { Box(Modifier.padding(4.dp)) }
                    }
                }
                HorizontalDivider(color = DividerColor)
                OfferActions(
                    offer = offer,
                    onSheet = {
                        viewModel.clearSheetError()
                        sheet = it
                    },
                    onCheckout = { onCheckout(offer.id) },
                    onOpenTransaction = { offer.transactionId?.let(onOpenTransaction) },
                )
                if (offer.isOpen) {
                    MessageInput(
                        value = state.draft,
                        sending = state.isSending,
                        onValueChange = viewModel::onDraftChange,
                        onSend = viewModel::sendMessage,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.offer_thread_closed),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    )
                }

                val error = state.sheetError?.asString()
                when (sheet) {
                    OfferSheet.Accept -> LbConfirmSheet(
                        title = stringResource(R.string.offer_accept_title),
                        message = error ?: stringResource(
                            R.string.offer_accept_message,
                            Formatters.rupiah(if (offer.isBuyer) offer.counterPrice ?: offer.offeredPrice else offer.offeredPrice),
                        ),
                        confirmText = stringResource(R.string.offer_accept_yes),
                        loading = state.isBusy,
                        onConfirm = { viewModel.respond(OfferRepository.ACCEPT) },
                        onDismiss = { sheet = null },
                    )
                    OfferSheet.Reject -> LbConfirmSheet(
                        title = stringResource(R.string.offer_reject_title),
                        message = error ?: stringResource(R.string.offer_reject_message),
                        confirmText = stringResource(R.string.offer_reject_yes),
                        loading = state.isBusy,
                        onConfirm = { viewModel.respond(OfferRepository.REJECT) },
                        onDismiss = { sheet = null },
                    )
                    OfferSheet.Cancel -> LbConfirmSheet(
                        title = stringResource(R.string.offer_cancel_title),
                        message = error ?: stringResource(R.string.offer_cancel_message),
                        confirmText = stringResource(R.string.offer_cancel_yes),
                        loading = state.isBusy,
                        onConfirm = viewModel::cancel,
                        onDismiss = { sheet = null },
                    )
                    OfferSheet.Counter -> InputSheet(
                        title = stringResource(R.string.offer_counter_title),
                        message = stringResource(
                            R.string.offer_counter_message,
                            Formatters.rupiah(offer.offeredPrice),
                            Formatters.rupiah(offer.product.price),
                        ),
                        confirmText = stringResource(R.string.offer_counter_send),
                        placeholder = stringResource(R.string.offer_price_placeholder),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        loading = state.isBusy,
                        serverError = error,
                        transform = Formatters::digitsOnly,
                        validate = { value ->
                            val price = Formatters.parsePrice(value)
                            if (price == null || price <= offer.offeredPrice || price >= offer.product.price) {
                                stringResource(R.string.validation_counter_range)
                            } else {
                                null
                            }
                        },
                        extraContent = { value -> PricePreview(value) },
                        onConfirm = { value -> Formatters.parsePrice(value)?.let { viewModel.respond(OfferRepository.COUNTER, it) } },
                        onDismiss = { sheet = null },
                    )
                    OfferSheet.UpdatePrice -> InputSheet(
                        title = stringResource(if (offer.status == "countered") R.string.offer_reoffer_title else R.string.offer_update_title),
                        message = stringResource(R.string.offer_sheet_listed, Formatters.rupiah(offer.product.price)),
                        confirmText = stringResource(R.string.offer_send),
                        placeholder = stringResource(R.string.offer_price_placeholder),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        loading = state.isBusy,
                        serverError = error,
                        transform = Formatters::digitsOnly,
                        validate = { value ->
                            Validators.offerPrice(Formatters.parsePrice(value), offer.product.price)?.let { stringResource(it) }
                        },
                        extraContent = { value ->
                            PricePreview(value)
                            if (Validators.isLowOffer(Formatters.parsePrice(value), offer.product.price)) {
                                Text(stringResource(R.string.offer_low_warning), color = StatusPendingInk, style = MaterialTheme.typography.bodySmall)
                            }
                        },
                        onConfirm = { value -> Formatters.parsePrice(value)?.let { viewModel.updatePrice(it, "") } },
                        onDismiss = { sheet = null },
                    )
                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun PricePreview(value: String) {
    Formatters.parsePrice(value)?.takeIf { it > 0 }?.let {
        Text(Formatters.rupiah(it), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun OfferSummary(offer: Offer, onOpenProduct: () -> Unit) {
    LbCard(onClick = onOpenProduct) {
        ProductMiniRow(
            title = offer.product.title,
            thumbnailUrl = offer.product.thumbnailUrl,
            subtitle = stringResource(R.string.offers_listed_price, Formatters.rupiah(offer.product.price)),
            trailing = { OfferStatusBadge(offer.status) },
        )
        HorizontalDivider(color = DividerColor)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UserAvatar(name = offer.counterpart.name, avatarUrl = offer.counterpart.avatarUrl, size = 36.dp)
            Text(
                text = stringResource(if (offer.isBuyer) R.string.offers_seller_label else R.string.offers_buyer_label, offer.counterpart.name),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        InfoRow(stringResource(R.string.offer_buyer_price), Formatters.rupiah(offer.offeredPrice))
        offer.counterPrice?.let { InfoRow(stringResource(R.string.offer_counter_price), Formatters.rupiah(it)) }
        offer.finalPrice?.let { InfoRow(stringResource(R.string.offer_final_price), Formatters.rupiah(it)) }
        if (offer.expiresAt != null && (offer.status == "pending" || offer.status == "accepted")) {
            Text(
                text = stringResource(R.string.offer_expires, DateFormats.dateTime(offer.expiresAt)),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
            )
        }
    }
}

/** Tombol aksi sesuai peran dan status (Gambar B.2). */
@Composable
private fun OfferActions(
    offer: Offer,
    onSheet: (OfferSheet) -> Unit,
    onCheckout: () -> Unit,
    onOpenTransaction: () -> Unit,
) {
    val buttons: List<Triple<Int, LbButtonStyle, () -> Unit>> = when {
        !offer.isBuyer && offer.status == "pending" -> listOf(
            Triple(R.string.offer_action_reject, LbButtonStyle.Danger) { onSheet(OfferSheet.Reject) },
            Triple(R.string.offer_action_counter, LbButtonStyle.Outline) { onSheet(OfferSheet.Counter) },
            Triple(R.string.offer_action_accept, LbButtonStyle.Primary) { onSheet(OfferSheet.Accept) },
        )
        offer.isBuyer && offer.status == "pending" -> listOf(
            Triple(R.string.offer_action_cancel, LbButtonStyle.Danger) { onSheet(OfferSheet.Cancel) },
            Triple(R.string.offer_action_update, LbButtonStyle.Primary) { onSheet(OfferSheet.UpdatePrice) },
        )
        offer.isBuyer && offer.status == "countered" -> listOf(
            Triple(R.string.offer_action_reject, LbButtonStyle.Danger) { onSheet(OfferSheet.Reject) },
            Triple(R.string.offer_action_reoffer, LbButtonStyle.Outline) { onSheet(OfferSheet.UpdatePrice) },
            Triple(R.string.offer_action_accept, LbButtonStyle.Primary) { onSheet(OfferSheet.Accept) },
        )
        offer.transactionId != null -> listOf(Triple(R.string.offer_action_view_trx, LbButtonStyle.Primary, onOpenTransaction))
        offer.isBuyer && offer.status == "accepted" -> listOf(Triple(R.string.offer_action_checkout, LbButtonStyle.Primary, onCheckout))
        else -> emptyList()
    }
    val info = when {
        !offer.isBuyer && offer.status == "countered" -> R.string.offer_info_wait_buyer
        !offer.isBuyer && offer.status == "accepted" && offer.transactionId == null -> R.string.offer_info_wait_checkout
        else -> null
    }
    if (buttons.isEmpty() && info == null) return
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        info?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = InkSecondary) }
        if (buttons.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                buttons.forEach { (label, style, action) ->
                    LbButton(text = stringResource(label), onClick = action, style = style, modifier = Modifier.weight(1f))
                }
            }
        }
        if (offer.isBuyer && offer.status == "countered") {
            LbButton(
                text = stringResource(R.string.offer_action_cancel),
                onClick = { onSheet(OfferSheet.Cancel) },
                style = LbButtonStyle.Gray,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MessageBubble(message: OfferMessage) {
    if (message.isSystem) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = message.message,
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Tile, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        return
    }
    val mine = message.isMine
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = message.message,
            color = if (mine) Color.White else Ink,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(
                    if (mine) Ink else InputFill,
                    RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (mine) 18.dp else 4.dp, bottomEnd = if (mine) 4.dp else 18.dp),
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
        Text(
            text = (if (mine) "" else (message.senderName ?: "") + " · ") + DateFormats.time(message.createdAt),
            style = MaterialTheme.typography.labelSmall,
            color = InkTertiary,
            modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
        )
    }
}

@Composable
private fun MessageInput(value: String, sending: Boolean, onValueChange: (String) -> Unit, onSend: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LbTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = stringResource(R.string.offer_message_input),
            singleLine = false,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onSend, enabled = value.isNotBlank() && !sending) {
            Icon(
                Icons.AutoMirrored.Outlined.Send,
                contentDescription = stringResource(R.string.action_send),
                tint = if (value.isNotBlank()) Ink else InkTertiary,
            )
        }
    }
}
