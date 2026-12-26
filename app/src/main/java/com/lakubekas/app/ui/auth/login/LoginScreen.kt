package com.lakubekas.app.ui.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lakubekas.app.R
import com.lakubekas.app.core.util.asString
import com.lakubekas.app.ui.common.BrandMark
import com.lakubekas.app.ui.components.LbButton
import com.lakubekas.app.ui.components.LbPasswordField
import com.lakubekas.app.ui.components.LbTextField
import com.lakubekas.app.ui.theme.Danger
import com.lakubekas.app.ui.theme.DividerColor
import com.lakubekas.app.ui.theme.Ink
import com.lakubekas.app.ui.theme.InkSecondary
import com.lakubekas.app.ui.theme.InkTertiary
import com.lakubekas.app.ui.theme.StatusSuccessBg
import com.lakubekas.app.ui.theme.StatusSuccessInk

@Composable
fun LoginScreen(
    onLoggedIn: (isAdmin: Boolean) -> Unit,
    onContinueAsGuest: () -> Unit,
    onRegister: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginEvent.LoggedIn -> onLoggedIn(event.isAdmin)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandMark()
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.headlineMedium)

        if (state.justRegistered) {
            Text(
                text = stringResource(R.string.login_registered_info),
                style = MaterialTheme.typography.bodyMedium,
                color = StatusSuccessInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StatusSuccessBg, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            )
        }

        LbTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            placeholder = stringResource(R.string.field_email),
            leadingIcon = Icons.Outlined.Email,
            error = state.emailError?.asString(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        )
        LbPasswordField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            placeholder = stringResource(R.string.field_password),
            error = state.passwordError?.asString(),
            imeAction = ImeAction.Done,
            onImeAction = {
                focusManager.clearFocus()
                viewModel.submit()
            },
        )

        state.generalError?.let { message ->
            Text(message.asString(), color = Danger, style = MaterialTheme.typography.bodyMedium)
        }

        LbButton(
            text = stringResource(R.string.login_button),
            onClick = {
                focusManager.clearFocus()
                viewModel.submit()
            },
            loading = state.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = DividerColor)
            Text(stringResource(R.string.login_or), color = InkSecondary, style = MaterialTheme.typography.labelMedium)
            HorizontalDivider(modifier = Modifier.weight(1f), color = DividerColor)
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onContinueAsGuest) {
                Text(stringResource(R.string.login_as_guest), color = Ink, style = MaterialTheme.typography.labelLarge)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.login_no_account), color = InkTertiary, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRegister) {
                Text(stringResource(R.string.login_register_link), color = Ink, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
