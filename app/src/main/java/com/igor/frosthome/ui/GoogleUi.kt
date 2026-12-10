package com.igor.frosthome.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igor.frosthome.LauncherViewModel
import com.igor.frosthome.system.GoogleAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Muda quando a foto da conta é baixada de novo (para as telas recarregarem). */
object GooglePhotoVersion {
    val value = androidx.compose.runtime.mutableIntStateOf(0)
}

/** Foto redonda da conta Google (ou a inicial do nome). */
@Composable
fun GoogleAvatar(name: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ver = GooglePhotoVersion.value.intValue
    val photo by produceState<ImageBitmap?>(null, ver) {
        value = withContext(Dispatchers.IO) { GoogleAccount.loadPhoto(context)?.asImageBitmap() }
    }
    val p = photo
    if (p != null) {
        Image(p, name, contentScale = ContentScale.Crop, modifier = modifier.size(size).clip(CircleShape))
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.size(size).clip(CircleShape).background(Color(0xFF5B7CFA)),
        ) {
            Text(
                name.trim().take(1).uppercase().ifEmpty { "?" },
                color = Color.White, fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Pede acesso à conta Google, mostrando a tela do Google só quando precisa.
 * Devolve uma função: connect(escopos) { token -> ... }.
 */
@Composable
fun rememberGoogleConnect(): (List<String>, (String) -> Unit) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pending = remember { arrayOfNulls<(String) -> Unit>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        when (val o = GoogleAccount.fromIntent(context, res.data)) {
            is GoogleAccount.Outcome.Token -> pending[0]?.invoke(o.token)
            is GoogleAccount.Outcome.Failed -> Toast.makeText(context, o.message, Toast.LENGTH_LONG).show()
            is GoogleAccount.Outcome.NeedsUi -> Unit
        }
        pending[0] = null
    }
    return remember<(List<String>, (String) -> Unit) -> Unit> {
        { scopes, onToken ->
            scope.launch {
                when (val o = GoogleAccount.authorize(context, scopes)) {
                    is GoogleAccount.Outcome.Token -> onToken(o.token)
                    is GoogleAccount.Outcome.NeedsUi -> {
                        pending[0] = onToken
                        runCatching { launcher.launch(IntentSenderRequest.Builder(o.intent.intentSender).build()) }
                    }
                    is GoogleAccount.Outcome.Failed -> Toast.makeText(context, o.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

/** Entra com Google: pega nome, e-mail e foto e guarda nos ajustes. */
fun googleSignIn(
    context: android.content.Context,
    vm: LauncherViewModel,
    connect: (List<String>, (String) -> Unit) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    extraScopes: List<String> = emptyList(),
    onDone: () -> Unit = {},
) {
    connect(GoogleAccount.LOGIN + extraScopes) { token ->
        scope.launch {
            val p = GoogleAccount.profile(token)
            if (p == null) {
                Toast.makeText(context, "Não foi possível ler a conta", Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (p.photoUrl.isNotEmpty() && GoogleAccount.savePhoto(context, p.photoUrl)) GooglePhotoVersion.value.intValue++
            vm.updateSettings { it.copy(googleEmail = p.email, googleName = p.name, userName = it.userName.ifBlank { p.name.substringBefore(" ") }) }
            Toast.makeText(context, "Conectado como ${p.email}", Toast.LENGTH_SHORT).show()
            onDone()
        }
    }
}
