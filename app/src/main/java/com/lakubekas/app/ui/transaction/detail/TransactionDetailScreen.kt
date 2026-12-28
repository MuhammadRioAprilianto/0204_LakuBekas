package com.lakubekas.app.ui.transaction.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Upload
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.DateFormats
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.model.Transaction
import com.lakubekas.app.data.repository.TransactionRepository
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.TransactionStatusBadge
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.InfoRow
import com.lakubekas.app.ui.components.InputSheet
import com.lakubekas.app.ui.components.LabeledField
import com.lakubekas.app.ui.components.LbBottomSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbConfirmSheet
import com.lakubekas.app.ui.components.LbDatePickerDialog
import com.lakubekas.app.ui.components.LbTimePickerDialog
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.NetImage
import com.lakubekas.app.ui.components.OptionSheet
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.RatingStars
import com.lakubekas.app.ui.components.SectionHeader
import com.lakubekas.app.ui.components.SelectField
import com.lakubekas.app.ui.components.SheetError
import com.lakubekas.app.ui.components.SheetTitle
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.components.rememberPhotoPicker
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import java.time.LocalDate

private enum class TrxSheet { Confirm, Handover, Complete, Cancel, Schedule }

@Composable
fun TransactionDetailScreen(
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onReview: (transactionId: Int) -> Unit,
    onOpenReceipt: (fileName: String) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: TransactionDetailViewModel = viewModel(factory = TransactionDetailViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<TrxSheet?>(null) }
    val permissionDenied = stringResource(R.string.camera_permission_denied)
    val proofPicker = rememberPhotoPicker(
        maxItems = 1,
        onPicked = { uris -> uris.firstOrNull()?.let(viewModel::uploadProof) },
        onPermissionDenied = { onShowMessage(permissionDenied) },
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    LaunchedEffect(state.closeSheetSignal) { if (state.closeSheetSignal > 0) sheet = null }
    CollectEvents(viewModel.events, onShowMessage)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_transaction_detail), onBack = onBack)
        val trx = state.transaction
        when {
            state.isLoading && trx == null -> LoadingView()
            trx == null -> ErrorView(message = state.error?.asString().orEmpty(), onRetry = viewModel::load)
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(trx.code, style = MaterialTheme.typography.titleMedium)
                        Text(DateFormats.dateTime(trx.createdAt), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    TransactionStatusBadge(trx.status)
                }
                LbCard(onClick = { onOpenProduct(trx.product.id) }) {
                    ProductMiniRow(
                        title = trx.product.title,
                        thumbnailUrl = trx.product.thumbnailUrl,
                        subtitle = stringResource(Labels.condition(trx.product.condition)),
                    )
                }
                CounterpartCard(trx)
                LbCard {
                    InfoRow(stringResource(R.string.receipt_final_price), Formatters.rupiah(trx.finalPrice))
                    InfoRow(stringResource(R.string.receipt_handover), stringResource(Labels.handover(trx.handoverMethod)))
                    InfoRow(stringResource(R.string.receipt_payment), stringResource(Labels.payment(trx.paymentMethod)))
                    InfoRow(stringResource(R.string.receipt_schedule), DateFormats.dateTime(trx.meetingTime))
                    InfoRow(stringResource(R.string.receipt_address), trx.addressSnapshot)
                    trx.note?.takeIf { it.isNotBlank() }?.let { InfoRow(stringResource(R.string.checkout_note), it) }
                }
                if (trx.status == "cancelled") {
                    LbCard {
                        Text(
                            text = stringResource(
                                if (trx.cancelledBy == null) R.string.trx_cancelled_system
                                else if (trx.cancelledByMe) R.string.trx_cancelled_by_me
                                else R.string.trx_cancelled_by_other,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = Danger,
                        )
                        Text(trx.cancelReason.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (trx.paymentMethod == "transfer") {
                    PaymentProofSection(
                        trx = trx,
                        uploading = state.isUploading,
                        onUpload = proofPicker.openSourceSheet,
                    )
                }
                trx.review?.let { review ->
                    LbCard {
                        SectionHeader(title = stringResource(R.string.trx_review_title))
                        RatingStars(review.rating)
                        review.comment?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
                HistorySection(trx)
                TransactionActions(
                    trx = trx,
                    receiptName = state.receiptName,
                    savingReceipt = state.isSavingReceipt,
                    onSheet = { target ->
                        viewModel.clearSheetError()
                        if (target == TrxSheet.Schedule) viewModel.loadAddresses()
                        sheet = target
                    },
                    onReview = { onReview(trx.id) },
                    onSaveReceipt = viewModel::saveReceipt,
                    onOpenReceipt = onOpenReceipt,
                )
            }
        }
    }

    val trx = state.transaction ?: return
    val error = state.sheetError?.asString()
    when (sheet) {
        TrxSheet.Confirm -> LbConfirmSheet(
            title = stringResource(R.string.trx_confirm_title),
            message = error ?: stringResource(R.string.trx_confirm_message),
            confirmText = stringResource(R.string.trx_confirm_yes),
            loading = state.isBusy,
            onConfirm = { viewModel.changeStatus(TransactionRepository.CONFIRM) },
            onDismiss = { sheet = null },
        )
        TrxSheet.Handover -> LbConfirmSheet(
            title = stringResource(R.string.trx_handover_title),
            message = error ?: stringResource(R.string.trx_handover_message),
            confirmText = stringResource(R.string.trx_handover_yes),
            loading = state.isBusy,
            onConfirm = { viewModel.changeStatus(TransactionRepository.HANDOVER) },
            onDismiss = { sheet = null },
        )
        TrxSheet.Complete -> LbConfirmSheet(
            title = stringResource(R.string.trx_complete_title),
            message = error ?: stringResource(R.string.trx_complete_message),
            confirmText = stringResource(R.string.trx_complete_yes),
            loading = state.isBusy,
            onConfirm = { viewModel.changeStatus(TransactionRepository.COMPLETE) },
            onDismiss = { sheet = null },
        )
        TrxSheet.Cancel -> InputSheet(
            title = stringResource(R.string.trx_cancel_title),
            message = stringResource(R.string.trx_cancel_message),
            confirmText = stringResource(R.string.trx_cancel_yes),
            placeholder = stringResource(R.string.field_reason),
            loading = state.isBusy,
            serverError = error,
            validate = { value -> Validators.reason(value)?.let { stringResource(it) } },
            onConfirm = viewModel::cancel,
            onDismiss = { sheet = null },
        )
        TrxSheet.Schedule -> ScheduleSheet(
            trx = trx,
            addresses = state.addresses,
            loading = state.isBusy,
            error = error,
            onSave = viewModel::updateSchedule,
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun CounterpartCard(trx: Transaction) {
    val uriHandler = LocalUriHandler.current
    LbCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UserAvatar(name = trx.counterpart.name, avatarUrl = trx.counterpart.avatarUrl, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (trx.isBuyer) R.string.receipt_seller else R.string.receipt_buyer),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
                Text(trx.counterpart.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = trx.counterpart.phone ?: stringResource(R.string.trx_phone_hidden),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
            }
            trx.counterpart.phone?.let { phone ->
                IconButton(onClick = { runCatching { uriHandler.openUri("tel:$phone") } }) {
                    Icon(Icons.Outlined.Phone, contentDescription = stringResource(R.string.trx_call), tint = Ink)
                }
            }
        }
    }
}

@Composable
private fun PaymentProofSection(trx: Transaction, uploading: Boolean, onUpload: () -> Unit) {
    val canUpload = trx.isBuyer && trx.status in listOf("waiting", "confirmed", "handover")
    LbCard {
        SectionHeader(title = stringResource(R.string.trx_proof_title))
        if (trx.paymentProofUrl != null) {
            NetImage(
                url = trx.paymentProofUrl,
                contentDescription = stringResource(R.string.trx_proof_title),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            )
        } else {
            Text(
                text = stringResource(if (trx.isBuyer) R.string.trx_proof_empty_buyer else R.string.trx_proof_empty_seller),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
            )
        }
        if (canUpload) {
            LbButton(
                text = stringResource(if (trx.paymentProofUrl == null) R.string.trx_proof_upload else R.string.trx_proof_replace),
                onClick = onUpload,
                loading = uploading,
                style = LbButtonStyle.Outline,
                leadingIcon = Icons.Outlined.Upload,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Riwayat status transaksi (REQ-TRX-04). */
@Composable
private fun HistorySection(trx: Transaction) {
    if (trx.history.isEmpty()) return
    LbCard {
        SectionHeader(title = stringResource(R.string.trx_history))
        trx.history.forEachIndexed { index, event ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(if (index == trx.history.lastIndex) Ink else DividerColor, CircleShape),
                    )
                    if (index < trx.history.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(28.dp)
                                .background(DividerColor),
                        )
                    }
                }
                Column {
                    Text(stringResource(Labels.transactionEvent(event.type)), style = MaterialTheme.typography.titleSmall)
                    Text(DateFormats.dateTime(event.createdAt), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
            }
        }
    }
}

/** Aksi sesuai peran & status (Gambar B.3) + nota PDF. */
@Composable
private fun TransactionActions(
    trx: Transaction,
    receiptName: String?,
    savingReceipt: Boolean,
    onSheet: (TrxSheet) -> Unit,
    onReview: () -> Unit,
    onSaveReceipt: () -> Unit,
    onOpenReceipt: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 16.dp)) {
        val primary: Pair<Int, TrxSheet>? = when {
            !trx.isBuyer && trx.status == "waiting" -> R.string.trx_action_confirm to TrxSheet.Confirm
            !trx.isBuyer && trx.status == "confirmed" -> R.string.trx_action_handover to TrxSheet.Handover
            trx.isBuyer && trx.status == "handover" -> R.string.trx_action_complete to TrxSheet.Complete
            else -> null
        }
        primary?.let { (label, target) ->
            LbButton(text = stringResource(label), onClick = { onSheet(target) }, modifier = Modifier.fillMaxWidth())
        }
        if (trx.isBuyer && trx.status == "waiting") {
            LbButton(
                text = stringResource(R.string.trx_action_schedule),
                onClick = { onSheet(TrxSheet.Schedule) },
                style = LbButtonStyle.Outline,
                leadingIcon = Icons.Outlined.CalendarMonth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (trx.isBuyer && trx.status == "completed") {
            LbButton(
                text = stringResource(
                    when {
                        trx.review == null -> R.string.trx_action_review
                        trx.review.canEdit -> R.string.trx_action_edit_review
                        else -> R.string.trx_action_view_review
                    }
                ),
                onClick = onReview,
                leadingIcon = Icons.Outlined.RateReview,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        LbButton(
            text = stringResource(if (receiptName != null) R.string.trx_receipt_open else R.string.trx_receipt_save),
            onClick = { if (receiptName != null) onOpenReceipt(receiptName) else onSaveReceipt() },
            loading = savingReceipt,
            style = LbButtonStyle.Gray,
            leadingIcon = Icons.Outlined.PictureAsPdf,
            modifier = Modifier.fillMaxWidth(),
        )
        if (receiptName != null) {
            LbButton(
                text = stringResource(R.string.trx_receipt_update),
                onClick = onSaveReceipt,
                loading = savingReceipt,
                style = LbButtonStyle.Outline,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (trx.status == "waiting" || trx.status == "confirmed") {
            LbButton(
                text = stringResource(R.string.trx_action_cancel),
                onClick = { onSheet(TrxSheet.Cancel) },
                style = LbButtonStyle.Danger,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private enum class SchedulePicker { Address, Date, Time }

/** Sheet ubah jadwal, alamat/titik temu, dan catatan (pembeli, status Menunggu Konfirmasi). */
@Composable
private fun ScheduleSheet(
    trx: Transaction,
    addresses: List<com.lakubekas.app.data.model.Address>,
    loading: Boolean,
    error: String?,
    onSave: (addressId: Int, meeting: java.time.ZonedDateTime, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val initial = DateFormats.parse(trx.meetingTime)
    var addressId by rememberSaveable { mutableStateOf(trx.addressId) }
    var date by rememberSaveable { mutableStateOf(initial?.toLocalDate()?.toString()) }
    var hour by rememberSaveable { mutableStateOf(initial?.hour ?: 16) }
    var minute by rememberSaveable { mutableStateOf(initial?.minute ?: 0) }
    var note by rememberSaveable { mutableStateOf(trx.note.orEmpty()) }
    var picker by rememberSaveable { mutableStateOf<SchedulePicker?>(null) }
    val selected = addresses.firstOrNull { it.id == addressId }
    val localDate = date?.let { LocalDate.parse(it) }

    LbBottomSheet(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.trx_action_schedule))
        SelectField(
            label = stringResource(R.string.checkout_address),
            value = selected?.let { "${it.label} · ${it.detail}" } ?: trx.addressSnapshot,
            placeholder = stringResource(R.string.checkout_address_placeholder),
            onClick = { picker = SchedulePicker.Address },
            leadingIcon = Icons.Outlined.Place,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectField(
                label = stringResource(R.string.checkout_date),
                value = localDate?.let { DateFormats.date(it) },
                placeholder = stringResource(R.string.checkout_date_placeholder),
                onClick = { picker = SchedulePicker.Date },
                leadingIcon = Icons.Outlined.CalendarMonth,
                modifier = Modifier.weight(1f),
            )
            SelectField(
                label = stringResource(R.string.checkout_time),
                value = "%02d.%02d".format(hour, minute),
                placeholder = "",
                onClick = { picker = SchedulePicker.Time },
                leadingIcon = Icons.Outlined.AccessTime,
                modifier = Modifier.weight(0.8f),
            )
        }
        LabeledField(
            label = stringResource(R.string.checkout_note),
            value = note,
            onValueChange = { note = it.take(255) },
            placeholder = stringResource(R.string.checkout_note_placeholder),
            singleLine = false,
        )
        if (error != null) SheetError(error)
        LbButton(
            text = stringResource(R.string.action_save),
            loading = loading,
            onClick = {
                val id = addressId
                if (id != null && localDate != null) onSave(id, localDate.atTime(hour, minute).atZone(DateFormats.WIB), note)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    when (picker) {
        SchedulePicker.Address -> OptionSheet(
            title = stringResource(R.string.checkout_choose_address),
            options = addresses,
            label = { "${it.label}\n${it.detail}, ${it.cityName}" },
            selected = { it.id == addressId },
            onSelect = {
                addressId = it.id
                picker = null
            },
            onDismiss = { picker = null },
        )
        SchedulePicker.Date -> LbDatePickerDialog(
            initial = localDate,
            allowPast = false,
            onPicked = {
                date = it.toString()
                picker = null
            },
            onDismiss = { picker = null },
        )
        SchedulePicker.Time -> LbTimePickerDialog(
            initialHour = hour,
            initialMinute = minute,
            onPicked = { h, m ->
                hour = h
                minute = m
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}
