package com.lakubekas.app.ui.product.form

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.Formatters
import com.lakubekas.app.core.util.Labels
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.local.AdDraft
import com.lakubekas.app.data.repository.FormPhoto
import com.lakubekas.app.ui.common.CategoryIcons
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.RegionPickerSheet
import com.lakubekas.app.ui.components.ErrorView
import com.lakubekas.app.ui.components.FieldLabel
import com.lakubekas.app.ui.components.LabeledField
import com.lakubekas.app.ui.components.LbBottomSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LbChip
import com.lakubekas.app.ui.components.LbSwitchRow
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.NetImage
import com.lakubekas.app.ui.components.OptionSheet
import com.lakubekas.app.ui.components.SelectField
import com.lakubekas.app.ui.components.SheetTitle
import com.lakubekas.app.ui.components.rememberPhotoPicker
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.DangerContainer
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InputFill
import com.lakubekas.app.core.util.DateFormats
import java.time.Instant

private enum class FormSheet { Category, City, Drafts }

/**
 * @param onBack null = dibuka dari tab Jual (tanpa tombol kembali)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductFormScreen(
    onBack: (() -> Unit)?,
    onPosted: (productId: Int) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ProductFormViewModel = viewModel(factory = ProductFormViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<FormSheet?>(null) }
    val permissionDenied = stringResource(R.string.camera_permission_denied)
    val picker = rememberPhotoPicker(
        maxItems = state.remainingPhotos.coerceAtLeast(1),
        onPicked = viewModel::addPhotos,
        onPermissionDenied = { onShowMessage(permissionDenied) },
    )

    CollectEvents(viewModel.events, onShowMessage, onFinish = { onBack?.invoke() }) { event ->
        if (event is UiEvent.OpenProduct) onPosted(event.id)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(
            title = stringResource(if (state.isEdit) R.string.form_title_edit else R.string.title_sell),
            onBack = onBack,
        )
        when {
            state.isLoading -> LoadingView()
            state.loadError != null -> ErrorView(message = state.loadError?.asString().orEmpty(), onRetry = viewModel::loadProduct)
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                state.lockedMessage?.let { message ->
                    Surface(color = DangerContainer, shape = MaterialTheme.shapes.medium) {
                        Text(message.asString(), color = Danger, modifier = Modifier.padding(14.dp))
                    }
                }
                if (!state.isEdit && state.drafts.isNotEmpty()) {
                    DraftBanner(
                        count = state.drafts.size,
                        editingDraft = state.draftId != null,
                        onOpen = { sheet = FormSheet.Drafts },
                        onNew = viewModel::startNew,
                    )
                }

                // ---- Foto 1–5 ----
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel(stringResource(R.string.form_photos, state.photos.size))
                    PhotoStrip(
                        photos = state.photos,
                        canAdd = state.remainingPhotos > 0,
                        onAdd = picker.openSourceSheet,
                        onRemove = viewModel::removePhoto,
                        onMove = viewModel::movePhoto,
                    )
                    Text(stringResource(R.string.form_photos_hint), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    state.errors["images"]?.let { Text(it.asString(), color = Danger, style = MaterialTheme.typography.bodySmall) }
                }

                LabeledField(
                    label = stringResource(R.string.form_product_title),
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    placeholder = stringResource(R.string.form_product_title_placeholder),
                    error = state.errors["title"]?.asString(),
                    supporting = stringResource(R.string.form_counter, state.title.length, 80),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                SelectField(
                    label = stringResource(R.string.form_category),
                    value = state.categoryName,
                    placeholder = stringResource(R.string.form_category_placeholder),
                    onClick = { sheet = FormSheet.Category },
                    error = state.errors["categoryId"]?.asString(),
                    leadingIcon = CategoryIcons.of(state.categories.firstOrNull { it.id == state.categoryId }?.icon),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel(stringResource(R.string.form_condition))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Labels.CONDITIONS.forEach { condition ->
                            LbChip(
                                label = stringResource(Labels.condition(condition)),
                                selected = state.condition == condition,
                                onClick = { viewModel.onConditionChange(condition) },
                            )
                        }
                    }
                    state.errors["condition"]?.let { Text(it.asString(), color = Danger, style = MaterialTheme.typography.bodySmall) }
                }
                LabeledField(
                    label = stringResource(R.string.form_price),
                    value = state.price,
                    onValueChange = viewModel::onPriceChange,
                    placeholder = stringResource(R.string.form_price_placeholder),
                    error = state.errors["price"]?.asString(),
                    supporting = Formatters.parsePrice(state.price)?.let { Formatters.rupiah(it) } ?: stringResource(R.string.form_price_hint),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                LbSwitchRow(
                    title = stringResource(R.string.form_negotiable),
                    subtitle = stringResource(R.string.form_negotiable_hint),
                    checked = state.isNegotiable,
                    onCheckedChange = viewModel::onNegotiableChange,
                )
                LabeledField(
                    label = stringResource(R.string.form_description),
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    placeholder = stringResource(R.string.form_description_placeholder),
                    error = state.errors["description"]?.asString(),
                    singleLine = false,
                    minLines = 4,
                    supporting = stringResource(R.string.form_counter, state.description.length, 2000),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                SelectField(
                    label = stringResource(R.string.form_city),
                    value = state.cityName.ifBlank { null },
                    placeholder = stringResource(R.string.form_city_placeholder),
                    onClick = { sheet = FormSheet.City },
                    error = state.errors["cityName"]?.asString(),
                    leadingIcon = Icons.Outlined.LocationOn,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!state.isEdit) {
                        LbButton(
                            text = stringResource(R.string.form_save_draft),
                            onClick = viewModel::saveDraft,
                            style = LbButtonStyle.Outline,
                            loading = state.isSavingDraft,
                            enabled = !state.isSaving,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    LbButton(
                        text = stringResource(if (state.isEdit) R.string.form_save_changes else R.string.form_post),
                        onClick = viewModel::submit,
                        loading = state.isSaving,
                        enabled = state.lockedMessage == null && !state.isSavingDraft,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    when (sheet) {
        FormSheet.Category -> OptionSheet(
            title = stringResource(R.string.form_category),
            options = state.categories,
            label = { it.name },
            icon = { CategoryIcons.of(it.icon) },
            selected = { it.id == state.categoryId },
            onSelect = {
                viewModel.onCategoryChange(it.id)
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        FormSheet.City -> RegionPickerSheet(
            onPicked = { _, city ->
                viewModel.onCityChange(city.name)
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        FormSheet.Drafts -> {
            val untitled = stringResource(R.string.draft_untitled)
            OptionSheet(
            title = stringResource(R.string.form_drafts_title),
            options = state.drafts,
            label = { draft -> draftLabel(draft, untitled) },
            icon = { Icons.Outlined.Drafts },
            selected = { it.id == state.draftId },
            onSelect = {
                viewModel.loadDraft(it.id)
                sheet = null
            },
            onDismiss = { sheet = null },
            )
        }
        null -> Unit
    }

    if (state.showProhibitedNotice && !state.isEdit) {
        ProhibitedNoticeSheet(onDismiss = viewModel::dismissProhibitedNotice)
    }
}

/** Judul draf + waktu simpan untuk daftar pilihan draf. */
private fun draftLabel(draft: AdDraft, untitled: String): String {
    val title = draft.title.ifBlank { untitled }
    val saved = DateFormats.dateTime(Instant.ofEpochMilli(draft.savedAt).atZone(DateFormats.WIB))
    return "$title\n$saved"
}

@Composable
private fun DraftBanner(count: Int, editingDraft: Boolean, onOpen: () -> Unit, onNew: () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.5.dp, DividerColor)) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Drafts, contentDescription = null, tint = Ink)
            Text(
                text = stringResource(if (editingDraft) R.string.form_editing_draft else R.string.form_draft_banner, count),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (editingDraft) {
                LbButton(text = stringResource(R.string.form_new), onClick = onNew, style = LbButtonStyle.Gray)
            } else {
                LbButton(text = stringResource(R.string.form_continue_draft), onClick = onOpen)
            }
        }
    }
}

/** Foto iklan: tambah, hapus, dan geser urutan (foto pertama = sampul). */
@Composable
private fun PhotoStrip(
    photos: List<FormPhoto>,
    canAdd: Boolean,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (index: Int, offset: Int) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(photos) { index, photo ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    NetImage(
                        url = when (photo) {
                            is FormPhoto.Remote -> photo.url
                            is FormPhoto.Local -> photo.uri
                        },
                        contentDescription = stringResource(R.string.form_photo_n, index + 1),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.size(104.dp),
                    )
                    IconButton(onClick = { onRemove(index) }, modifier = Modifier.align(Alignment.TopEnd)) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(Ink, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.form_photo_remove),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    if (index == 0) {
                        Text(
                            text = stringResource(R.string.form_cover),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .background(Ink, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Row {
                    IconButton(onClick = { onMove(index, -1) }, enabled = index > 0) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(R.string.form_photo_left))
                    }
                    IconButton(onClick = { onMove(index, 1) }, enabled = index < photos.lastIndex) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(R.string.form_photo_right))
                    }
                }
            }
        }
        if (canAdd) {
            item {
                Surface(
                    onClick = onAdd,
                    shape = RoundedCornerShape(18.dp),
                    color = InputFill,
                    modifier = Modifier
                        .size(104.dp)
                        .border(1.5.dp, DividerColor, RoundedCornerShape(18.dp)),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null, tint = Ink)
                        Text(stringResource(R.string.form_add_photo), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

/** SRS 6.5: ketentuan barang terlarang ditampilkan saat pertama kali memasang iklan. */
@Composable
private fun ProhibitedNoticeSheet(onDismiss: () -> Unit) {
    LbBottomSheet(onDismiss = onDismiss) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Ink, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Gavel, contentDescription = null, tint = Color.White)
            }
        }
        SheetTitle(stringResource(R.string.prohibited_title))
        Text(stringResource(R.string.prohibited_intro), style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        Text(stringResource(R.string.prohibited_list), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.prohibited_footer), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        LbButton(text = stringResource(R.string.prohibited_ok), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}
