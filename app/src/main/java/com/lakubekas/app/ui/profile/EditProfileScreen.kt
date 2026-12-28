package com.lakubekas.app.ui.profile

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.R
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.network.messageOr
import com.lakubekas.app.core.session.SessionManager
import com.lakubekas.app.core.util.UiEvent
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.core.util.toUiText
import com.lakubekas.app.data.repository.UserRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.common.BaseViewModel
import com.lakubekas.app.ui.common.CollectEvents
import com.lakubekas.app.ui.common.RegionPickerSheet
import com.lakubekas.app.ui.components.LabeledField
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.components.SelectField
import com.lakubekas.app.ui.components.UserAvatar
import com.lakubekas.app.ui.components.rememberPhotoPicker
import com.lakubekas.app.ui.theme.Ink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditProfileState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    val errors: Map<String, UiText> = emptyMap(),
    val isSaving: Boolean = false,
    val isUploading: Boolean = false,
)

/** Ubah profil dan avatar (REQ-PRF-01, REQ-PRF-02). */
class EditProfileViewModel(
    private val userRepository: UserRepository,
    sessionManager: SessionManager,
) : BaseViewModel() {

    private val _state = MutableStateFlow(EditProfileState())
    val state: StateFlow<EditProfileState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.current()?.user?.let { u ->
                _state.update {
                    it.copy(name = u.name, email = u.email, phone = u.phone, city = u.city.orEmpty(), bio = u.bio.orEmpty(), avatarUrl = u.avatarUrl)
                }
            }
        }
    }

    fun onName(value: String) = _state.update { it.copy(name = value.take(50), errors = it.errors - "name") }
    fun onPhone(value: String) = _state.update { it.copy(phone = value.take(16), errors = it.errors - "phone") }
    fun onCity(value: String) = _state.update { it.copy(city = value, errors = it.errors - "city") }
    fun onBio(value: String) = _state.update { it.copy(bio = value.take(160), errors = it.errors - "bio") }

    fun uploadAvatar(uri: Uri) {
        _state.update { it.copy(isUploading = true) }
        viewModelScope.launch {
            when (val result = userRepository.uploadAvatar(uri)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isUploading = false, avatarUrl = result.data.avatarUrl) }
                    showMessage(result.messageOr(UiText.Res(R.string.profile_avatar_updated)))
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isUploading = false) }
                    showMessage(result.message)
                }
            }
        }
    }

    fun save() {
        val s = _state.value
        if (s.isSaving) return
        val errors = buildMap<String, UiText> {
            Validators.name(s.name).toUiText()?.let { put("name", it) }
            Validators.phone(s.phone).toUiText()?.let { put("phone", it) }
            Validators.bio(s.bio).toUiText()?.let { put("bio", it) }
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = userRepository.updateProfile(s.name, s.phone, s.city, s.bio)) {
                is ApiResult.Success -> send(UiEvent.Finish(result.messageOr(UiText.Res(R.string.profile_saved))))
                is ApiResult.Error -> {
                    _state.update { it.copy(errors = result.fieldErrors.mapValues { (_, v) -> UiText.Raw(v) }) }
                    showMessage(result.message)
                }
            }
            _state.update { it.copy(isSaving = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                EditProfileViewModel(c.userRepository, c.sessionManager)
            }
        }
    }
}

@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: EditProfileViewModel = viewModel(factory = EditProfileViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pickCity by rememberSaveable { mutableStateOf(false) }
    val permissionDenied = stringResource(R.string.camera_permission_denied)
    val picker = rememberPhotoPicker(
        maxItems = 1,
        onPicked = { uris -> uris.firstOrNull()?.let(viewModel::uploadAvatar) },
        onPermissionDenied = { onShowMessage(permissionDenied) },
    )
    CollectEvents(viewModel.events, onShowMessage, onFinish = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = stringResource(R.string.menu_edit_profile), onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box {
                    UserAvatar(name = state.name, avatarUrl = state.avatarUrl, size = 112.dp)
                    Surface(
                        onClick = picker.openSourceSheet,
                        shape = CircleShape,
                        color = Ink,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isUploading) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Outlined.CameraAlt, contentDescription = stringResource(R.string.profile_change_avatar), tint = Color.White)
                            }
                        }
                    }
                }
            }
            Text(
                text = state.email,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .background(Color.Transparent),
            )
            LabeledField(
                label = stringResource(R.string.field_name),
                value = state.name,
                onValueChange = viewModel::onName,
                placeholder = stringResource(R.string.field_name),
                error = state.errors["name"]?.asString(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            LabeledField(
                label = stringResource(R.string.profile_phone),
                value = state.phone,
                onValueChange = viewModel::onPhone,
                placeholder = stringResource(R.string.field_phone),
                error = state.errors["phone"]?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
            SelectField(
                label = stringResource(R.string.profile_city),
                value = state.city.ifBlank { null },
                placeholder = stringResource(R.string.form_city_placeholder),
                onClick = { pickCity = true },
                error = state.errors["city"]?.asString(),
                leadingIcon = Icons.Outlined.LocationOn,
            )
            LabeledField(
                label = stringResource(R.string.profile_bio),
                value = state.bio,
                onValueChange = viewModel::onBio,
                placeholder = stringResource(R.string.profile_bio_placeholder),
                error = state.errors["bio"]?.asString(),
                singleLine = false,
                minLines = 3,
                supporting = stringResource(R.string.form_counter, state.bio.length, 160),
            )
            LbButton(
                text = stringResource(R.string.action_save),
                onClick = viewModel::save,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (pickCity) {
        RegionPickerSheet(
            onPicked = { _, city ->
                viewModel.onCity(city.name)
                pickCity = false
            },
            onDismiss = { pickCity = false },
        )
    }
}
