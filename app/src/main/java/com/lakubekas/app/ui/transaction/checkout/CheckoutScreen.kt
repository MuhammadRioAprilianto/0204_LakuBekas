package com.lakubekas.app.ui.transaction.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.FieldLabel
import com.lakubekas.app.ui.components.InfoRow
import com.lakubekas.app.ui.components.LabeledField
import com.lakubekas.app.ui.components.LbBottomSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbCard
import com.lakubekas.app.ui.components.LbChip
import com.lakubekas.app.ui.components.LbDatePickerDialog
import com.lakubekas.app.ui.components.LbTimePickerDialog
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.OptionSheet
import com.lakubekas.app.ui.components.ProductMiniRow
import com.lakubekas.app.ui.components.SelectField
import com.lakubekas.app.ui.components.SheetTitle
import com.lakubekas.app.ui.profile.SafetyTipsList
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.InkSecondary

private enum class CheckoutPicker { Address, Date, Time }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    onCreated: (transactionId: Int) -> Unit,
    onAddAddress: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: CheckoutViewModel = viewModel(factory = CheckoutViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picker by rememberSaveable { mutableStateOf<CheckoutPicker?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.loadAddresses() }
    CollectEvents(viewModel.events, onShowMessage) { event ->
        if (event is UiEvent.OpenTransaction) onCreated(event.id)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.title_checkout), onBack = onBack)
        val item = state.item
        when {
            state.isLoading -> LoadingView()
            item == null -> ErrorView(message = state.loadError?.asString().orEmpty(), onRetry = viewModel::loadItem)
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                LbCard {
                    ProductMiniRow(
                        title = item.title,
                        thumbnailUrl = item.thumbnailUrl,
                        subtitle = stringResource(R.string.checkout_seller, item.sellerName),
                    )
                    HorizontalDivider()
                    if (item.fromOffer) {
                        InfoRow(stringResource(R.string.checkout_listed_price), Formatters.rupiah(item.listedPrice))
                    }
                    InfoRow(
                        stringResource(if (item.fromOffer) R.string.checkout_deal_price else R.string.checkout_price),
                        Formatters.rupiah(item.finalPrice),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel(stringResource(R.string.checkout_handover))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Labels.HANDOVER_METHODS.forEach { method ->
                            LbChip(
                                label = stringResource(Labels.handover(method)),
                                selected = state.handoverMethod == method,
                                onClick = { viewModel.onHandover(method) },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel(stringResource(R.string.checkout_payment))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Labels.PAYMENT_METHODS.forEach { method ->
                            val disabled = method == "cash" && state.handoverMethod == "shipping"
                            if (!disabled) {
                                LbChip(
                                    label = stringResource(Labels.payment(method)),
                                    selected = state.paymentMethod == method,
                                    onClick = { viewModel.onPayment(method) },
                                )
                            }
                        }
                    }
                    Text(stringResource(R.string.checkout_payment_hint), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    state.errors["paymentMethod"]?.let { Text(it.asString(), color = Danger, style = MaterialTheme.typography.bodySmall) }
                }

                SelectField(
                    label = stringResource(if (state.handoverMethod == "cod") R.string.checkout_meeting_point else R.string.checkout_address),
                    value = state.selectedAddress?.let { "${it.label} · ${it.detail}, ${it.cityName}" },
                    placeholder = stringResource(R.string.checkout_address_placeholder),
                    onClick = { picker = CheckoutPicker.Address },
                    error = state.errors["addressId"]?.asString(),
                    leadingIcon = Icons.Outlined.Place,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SelectField(
                        label = stringResource(R.string.checkout_date),
                        value = state.date?.let { DateFormats.date(it) },
                        placeholder = stringResource(R.string.checkout_date_placeholder),
                        onClick = { picker = CheckoutPicker.Date },
                        leadingIcon = Icons.Outlined.CalendarMonth,
                        modifier = Modifier.weight(1f),
                    )
                    SelectField(
                        label = stringResource(R.string.checkout_time),
                        value = "%02d.%02d".format(state.hour, state.minute),
                        placeholder = "",
                        onClick = { picker = CheckoutPicker.Time },
                        leadingIcon = Icons.Outlined.AccessTime,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                state.errors["meetingTime"]?.let { Text(it.asString(), color = Danger, style = MaterialTheme.typography.bodySmall) }
                LabeledField(
                    label = stringResource(R.string.checkout_note),
                    value = state.note,
                    onValueChange = viewModel::onNote,
                    placeholder = stringResource(R.string.checkout_note_placeholder),
                    singleLine = false,
                    minLines = 2,
                )
                LbButton(
                    text = stringResource(R.string.checkout_submit),
                    onClick = viewModel::submit,
                    loading = state.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    when (picker) {
        CheckoutPicker.Address -> OptionSheet(
            title = stringResource(R.string.checkout_choose_address),
            options = state.addresses,
            label = { "${it.label}${if (it.isMeetingPoint) " ★" else ""}\n${it.detail}, ${it.cityName}" },
            icon = { Icons.Outlined.Place },
            selected = { it.id == state.addressId },
            onSelect = {
                viewModel.onAddress(it.id)
                picker = null
            },
            onDismiss = { picker = null },
            header = {
                if (state.addresses.isEmpty()) {
                    Text(stringResource(R.string.checkout_no_address), color = InkSecondary)
                }
            },
            footer = {
                LbButton(
                    text = stringResource(R.string.address_add),
                    onClick = {
                        picker = null
                        onAddAddress()
                    },
                    style = LbButtonStyle.Outline,
                    leadingIcon = Icons.Outlined.Add,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
        CheckoutPicker.Date -> LbDatePickerDialog(
            initial = state.date,
            allowPast = false,
            onPicked = {
                viewModel.onDate(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        CheckoutPicker.Time -> LbTimePickerDialog(
            initialHour = state.hour,
            initialMinute = state.minute,
            onPicked = { h, m ->
                viewModel.onTime(h, m)
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }

    if (state.showSafetyTips) {
        LbBottomSheet(onDismiss = viewModel::dismissSafetyTips) {
            SheetTitle(stringResource(R.string.title_safety_tips))
            SafetyTipsList()
            LbButton(text = stringResource(R.string.safety_ok), onClick = viewModel::dismissSafetyTips, modifier = Modifier.fillMaxWidth())
        }
    }
}
