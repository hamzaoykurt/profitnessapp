package com.cosmibit.profitness.presentation.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/** Dokunurken parmak bu kadar kayabilir; varsayılan eşikte (8dp) sheet/kart sürüklemesi dokunuşu yutuyordu. */
private val DokunmaPayi = 20.dp

/** Odaksız sayı alanının tamamı (etiket, birim, boşluk dahil) tek dokunuşta klavyeyi açar. */
@Composable
internal fun Modifier.dokununcaOdakla(odak: FocusRequester, odakta: Boolean): Modifier {
    val klavye = LocalSoftwareKeyboardController.current
    val odaktaNow by rememberUpdatedState(odakta)
    return pointerInput(odak) {
        awaitEachGesture {
            val ilk = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            while (true) {
                val olay = awaitPointerEvent(PointerEventPass.Initial)
                val p = olay.changes.firstOrNull { it.id == ilk.id } ?: break
                if (olay.changes.size > 1 || (p.position - ilk.position).getDistance() > DokunmaPayi.toPx() ||
                    p.uptimeMillis - ilk.uptimeMillis > viewConfiguration.longPressTimeoutMillis
                ) break
                if (p.changedToUpIgnoreConsumed()) {
                    // Odaktayken imleci alan kendisi yerleştirir; yalnız (kapanıyorsa) klavye geri çağrılır.
                    if (!odaktaNow) { p.consume(); odak.requestFocus() }
                    klavye?.show()
                    break
                }
            }
        }
    }
}

/** Klavye kapanınca odak bırakılır (imleç asılı kalmaz); boş yere dokunmak da klavyeyi kapatır. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Modifier.klavyeyiBirak(): Modifier {
    val odakYoneticisi = LocalFocusManager.current
    val girisModu = LocalInputModeManager.current
    val ime = WindowInsets.ime
    val hedef = WindowInsets.imeAnimationTarget
    val yogunluk = LocalDensity.current
    LaunchedEffect(ime, hedef, yogunluk) {
        var acikti = false
        // Hedef de sorulur: kapanırken yeniden dokunulursa klavye geri açılır, odak bırakılmaz.
        snapshotFlow { ime.getBottom(yogunluk) > 0 || hedef.getBottom(yogunluk) > 0 }.collect { acik ->
            // Fiziksel klavye modunda bırakılan odak hemen aynı alana döner ve klavyeyi yeniden açar.
            if (acikti && !acik && girisModu.inputMode == InputMode.Touch) odakYoneticisi.clearFocus()
            acikti = acik
        }
    }
    return pointerInput(Unit) { detectTapGestures { odakYoneticisi.clearFocus() } }
}

/**
 * Sayı girişi. Yazılan metin yerelde tutulur: ViewModel'den bir kare geç ve biçimlenmiş dönen değer yazım sırasında
 * alanı ezip klavyeyi yeniden başlatmaz; dış değer odak yokken ya da [disDegisim] artınca (±) alınır.
 */
@Composable
internal fun SayiMetinAlani(
    value: String,
    onValueChange: (String) -> Unit,
    temizle: (String) -> String,
    odak: FocusRequester,
    odakta: Boolean,
    onOdak: (Boolean) -> Unit,
    textStyle: TextStyle,
    keyboardType: KeyboardType,
    accent: Color,
    hizalama: Alignment,
    modifier: Modifier = Modifier,
    disDegisim: Int = 0,
    placeholder: @Composable () -> Unit
) {
    var yerel by remember { mutableStateOf(TextFieldValue(value)) }
    var disBekliyor by remember { mutableStateOf(false) }
    LaunchedEffect(disDegisim) { if (disDegisim > 0) disBekliyor = true }
    LaunchedEffect(value, odakta) {
        if ((!odakta || disBekliyor) && yerel.text != value) yerel = TextFieldValue(value, TextRange(value.length))
        disBekliyor = false
    }
    // Damla tutamaç ayrı penceredir, klavye kayarken alanın gerisinde kalıyordu: çizilmez.
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(Color.Transparent, accent.copy(0.4f))) {
    BasicTextField(
        value = yerel,
        onValueChange = { yeni ->
            val temiz = temizle(yeni.text)
            val degisti = temiz != yerel.text
            yerel = if (temiz == yeni.text) yeni else TextFieldValue(temiz, TextRange(temiz.length))
            if (degisti) onValueChange(temiz)
        },
        textStyle = textStyle,
        cursorBrush = SolidColor(accent),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        modifier = modifier
            .focusRequester(odak)
            .onFocusChanged {
                if (it.isFocused && !odakta) yerel = yerel.copy(selection = TextRange(yerel.text.length))
                onOdak(it.isFocused)
            },
        decorationBox = { inner ->
            Box(contentAlignment = hizalama) {
                if (yerel.text.isEmpty()) placeholder()
                inner()
            }
        }
    )
    }
}
