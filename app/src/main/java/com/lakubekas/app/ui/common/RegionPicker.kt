package com.lakubekas.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.data.local.WilayahRepository
import com.lakubekas.app.data.model.Region
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.components.LbBottomSheet
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbButtonStyle
import com.lakubekas.app.ui.components.LoadingView
import com.lakubekas.app.ui.components.OptionSheet
import com.lakubekas.app.ui.components.SearchField
import com.lakubekas.app.ui.components.SheetError
import com.lakubekas.app.ui.components.SheetTitle
import com.lakubekas.app.ui.theme.InkSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegionPickerState(
    val isLoading: Boolean = false,
    val provinces: List<Region> = emptyList(),
    val cities: List<Region> = emptyList(),
    val province: Region? = null,
    val error: UiText? = null,
    val fromCache: Boolean = false,
)

/** Memuat provinsi dan kabupaten/kota dari API wilayah, dengan cadangan cache file lokal (REQ-FILE-07). */
class RegionPickerViewModel(private val repository: WilayahRepository) : ViewModel() {

    private val _state = MutableStateFlow(RegionPickerState())
    val state: StateFlow<RegionPickerState> = _state.asStateFlow()

    fun loadProvinces() {
        if (_state.value.provinces.isNotEmpty()) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.provinces()) {
                is ApiResult.Success -> _state.update {
                    it.copy(isLoading = false, provinces = result.data, fromCache = result.message == WilayahRepository.MESSAGE_FROM_CACHE)
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = result.message) }
            }
        }
    }

    fun selectProvince(province: Region) {
        _state.update { it.copy(province = province, cities = emptyList(), isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.regencies(province.id)) {
                is ApiResult.Success -> _state.update {
                    it.copy(isLoading = false, cities = result.data, fromCache = result.message == WilayahRepository.MESSAGE_FROM_CACHE)
                }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = result.message) }
            }
        }
    }

    fun backToProvinces() {
        _state.update { it.copy(province = null, cities = emptyList(), error = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { RegionPickerViewModel(container().wilayahRepository) }
        }
    }
}

/**
 * Bottom sheet dua langkah: pilih provinsi, lalu kabupaten/kota.
 * Dipakai di formulir alamat (REQ-PRF-03), kota iklan, dan kota profil.
 */
@Composable
fun RegionPickerSheet(
    onPicked: (province: Region, city: Region) -> Unit,
    onDismiss: () -> Unit,
    viewModel: RegionPickerViewModel = viewModel(factory = RegionPickerViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) {
        viewModel.backToProvinces()
        viewModel.loadProvinces()
    }

    val province = state.province
    val source = if (province == null) state.provinces else state.cities
    val filtered = source.filter { it.name.contains(query.trim(), ignoreCase = true) }

    if (state.isLoading || state.error != null) {
        LbBottomSheet(onDismiss = onDismiss) {
            SheetTitle(stringResource(if (province == null) R.string.region_pick_province else R.string.region_pick_city))
            if (state.isLoading) {
                LoadingView()
            } else {
                SheetError(state.error?.asString().orEmpty())
                LbButton(
                    text = stringResource(R.string.action_retry),
                    style = LbButtonStyle.Outline,
                    onClick = { if (province == null) viewModel.loadProvinces() else viewModel.selectProvince(province) },
                )
            }
        }
        return
    }

    OptionSheet(
        title = stringResource(if (province == null) R.string.region_pick_province else R.string.region_pick_city),
        options = filtered,
        label = { it.name },
        onSelect = { region ->
            query = ""
            if (province == null) viewModel.selectProvince(region) else onPicked(province, region)
        },
        onDismiss = onDismiss,
        header = {
            if (province != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = {
                        query = ""
                        viewModel.backToProvinces()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                    Text(province.name, style = MaterialTheme.typography.titleSmall)
                }
            }
            SearchField(value = query, onValueChange = { query = it }, placeholder = stringResource(R.string.region_search))
            if (state.fromCache) {
                Text(stringResource(R.string.region_from_cache), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        },
    )
}
