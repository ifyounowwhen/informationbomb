package com.chessarenaplus.app.feature.account

import android.graphics.BitmapFactory
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.PieceIcon
import com.chessarenaplus.app.core.designsystem.theme.ClubGreen
import com.chessarenaplus.app.core.designsystem.theme.Cream
import com.chessarenaplus.app.domain.model.AccountError
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext

/** Fotoğraf, hazır taş, baş harf veya (profil yokken) kişi simgesi. Yanında ad yazdığı için okunmaz. */
@Composable
fun AvatarImage(profile: Profile?, photo: ByteArray?, size: Dp, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, photo) {
        value = photo?.let {
            withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
        }
    }
    Surface(color = ClubGreen, contentColor = Cream, shape = CircleShape, modifier = modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) {
            val avatar = profile?.avatar
            val image = bitmap.takeIf { avatar is Avatar.Photo }
            when {
                image != null -> Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                avatar is Avatar.Piece ->
                    PieceIcon(Piece(PieceColor.WHITE, avatar.type), null, Modifier.size(size * 0.75f))
                !profile?.username.isNullOrEmpty() -> Text(
                    profile.username.first().uppercase(),
                    style = if (size > 60.dp) {
                        MaterialTheme.typography.headlineMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                )
                else -> Icon(painterResource(R.drawable.ic_nav_profile), null, Modifier.size(size * 0.6f))
            }
        }
    }
}

@Composable
internal fun EmailField(value: String, onValueChange: (String) -> Unit, imeAction: ImeAction, onDone: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.account_email)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.EmailAddress },
    )
}

@Composable
internal fun UsernameField(value: String, onValueChange: (String) -> Unit, imeAction: ImeAction, onDone: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.account_username)) },
        supportingText = { Text(stringResource(R.string.account_username_rule)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** [isNew] kayıt ve şifre değiştirmede: kuralı gösterir ve şifre yöneticisine yeni şifre önertir. */
@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    isNew: Boolean = false,
    @StringRes label: Int = R.string.account_password,
) {
    var visible by remember { mutableStateOf(false) }
    // rememberTextFieldState şifreyi ekran durumuyla birlikte diske yazabilirdi.
    val state = remember { TextFieldState(value) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.drop(1).collect { currentOnValueChange(it) }
    }
    OutlinedSecureTextField(
        state = state,
        label = { Text(stringResource(label)) },
        supportingText = if (isNew) {
            { Text(stringResource(R.string.account_password_rule)) }
        } else {
            null
        },
        trailingIcon = {
            TextButton({ visible = !visible }) {
                Text(stringResource(if (visible) R.string.action_hide else R.string.action_show))
            }
        },
        textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        onKeyboardAction = { onDone() },
        modifier = Modifier.fillMaxWidth().semantics {
            contentType = if (isNew) ContentType.NewPassword else ContentType.Password
        },
    )
}

@Composable
internal fun SubmitButton(
    @StringRes label: Int,
    busy: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled && !busy) {
        if (busy) {
            CircularProgressIndicator(
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
                modifier = Modifier.padding(end = 12.dp).size(18.dp),
            )
        }
        Text(stringResource(label))
    }
}

/** Ekran okuyucu hatayı kendiliğinden söyler. */
@Composable
internal fun ErrorText(error: AccountError?) {
    if (error != null) {
        Text(
            stringResource(error.text),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@get:StringRes
internal val AccountError.text: Int
    get() = when (this) {
        AccountError.NO_CONNECTION -> R.string.error_no_connection
        AccountError.SERVER -> R.string.error_server
        AccountError.SERVER_NOT_READY -> R.string.error_server_not_ready
        AccountError.INVALID_CREDENTIALS -> R.string.error_invalid_credentials
        AccountError.EMAIL_NOT_CONFIRMED -> R.string.error_email_not_confirmed
        AccountError.EMAIL_INVALID -> R.string.error_email_invalid
        AccountError.EMAIL_NOT_ALLOWED -> R.string.error_email_not_allowed
        AccountError.PASSWORD_TOO_SHORT -> R.string.error_password_too_short
        AccountError.PASSWORD_WEAK -> R.string.error_password_weak
        AccountError.PASSWORD_SAME -> R.string.error_password_same
        AccountError.USERNAME_INVALID -> R.string.error_username_invalid
        AccountError.USERNAME_TAKEN -> R.string.error_username_taken
        AccountError.RATE_LIMITED -> R.string.error_rate_limited
        AccountError.SIGNUP_DISABLED -> R.string.error_signup_disabled
        AccountError.SESSION_EXPIRED -> R.string.error_session_expired
        AccountError.LINK_EXPIRED -> R.string.error_link_expired
        AccountError.LINK_OTHER_DEVICE -> R.string.error_link_other_device
        AccountError.PHOTO_UNREADABLE -> R.string.error_photo_unreadable
    }
