package com.lakubekas.app.ui.auth.register

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbPasswordField
import com.lakubekas.app.ui.components.LbTextField
import com.lakubekas.app.ui.components.LbTopBar
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InkTertiary

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onRegistered: (email: String) -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = RegisterViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val next = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is RegisterEvent.Registered -> onRegistered(event.email)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LbTopBar(title = "", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.register_title), style = MaterialTheme.typography.displaySmall)

            LbTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                placeholder = stringResource(R.string.field_name),
                leadingIcon = Icons.Outlined.Person,
                error = state.nameError?.asString(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                keyboardActions = next,
            )
            LbTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                placeholder = stringResource(R.string.field_email),
                leadingIcon = Icons.Outlined.Email,
                error = state.emailError?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                keyboardActions = next,
            )
            LbTextField(
                value = state.phone,
                onValueChange = viewModel::onPhoneChange,
                placeholder = stringResource(R.string.field_phone),
                leadingIcon = Icons.Outlined.Phone,
                error = state.phoneError?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                keyboardActions = next,
            )
            LbPasswordField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                placeholder = stringResource(R.string.field_password),
                error = state.passwordError?.asString(),
                imeAction = ImeAction.Next,
                onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
            )
            LbPasswordField(
                value = state.passwordConfirm,
                onValueChange = viewModel::onPasswordConfirmChange,
                placeholder = stringResource(R.string.field_password_confirm),
                error = state.passwordConfirmError?.asString(),
                imeAction = ImeAction.Done,
                onImeAction = {
                    focusManager.clearFocus()
                    viewModel.submit()
                },
            )
            Text(
                text = stringResource(R.string.register_hint),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
            )

            state.generalError?.let { message ->
                Text(message.asString(), color = Danger, style = MaterialTheme.typography.bodyMedium)
            }

            LbButton(
                text = stringResource(R.string.register_button),
                onClick = {
                    focusManager.clearFocus()
                    viewModel.submit()
                },
                loading = state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.register_have_account), color = InkTertiary, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onBack) {
                    Text(stringResource(R.string.register_login_link), color = Ink, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
