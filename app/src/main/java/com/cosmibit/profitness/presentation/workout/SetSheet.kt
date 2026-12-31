package com.cosmibit.profitness.presentation.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import com.cosmibit.profitness.core.ui.cappedDisplaySp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cosmibit.profitness.core.theme.LocalCamArka
import com.cosmibit.profitness.core.theme.camYuzey
import androidx.compose.ui.unit.sp
import com.cosmibit.profitness.core.theme.AppFontFamily
import com.cosmibit.profitness.core.theme.LocalAppTheme
import com.cosmibit.profitness.core.theme.Sinema
import com.cosmibit.profitness.core.theme.effectiveAccentColor
import com.cosmibit.profitness.core.theme.effectiveOnAccentColor
import com.cosmibit.profitness.core.theme.SinemaCapsuleIconButton
import com.cosmibit.profitness.core.theme.SinemaCapsule
import com.cosmibit.profitness.core.theme.SinemaGoButton
import com.cosmibit.profitness.core.theme.sinemaGlass
import com.cosmibit.profitness.core.theme.sinemaRaised
import com.cosmibit.profitness.core.theme.sinemaUpper
import com.cosmibit.profitness.core.theme.t
import com.cosmibit.profitness.presentation.components.ActivityMetricsPanel
import com.cosmibit.profitness.presentation.components.ActivityTimerSetupPanel
import com.cosmibit.profitness.presentation.components.CompleteActionButton
import com.cosmibit.profitness.presentation.components.FloatingWorkoutTimer
import com.cosmibit.profitness.presentation.components.SayiMetinAlani
import com.cosmibit.profitness.presentation.components.dokununcaOdakla
import com.cosmibit.profitness.presentation.components.formatTimerClock
import com.cosmibit.profitness.presentation.components.klavyeyiBirak
import com.cosmibit.profitness.presentation.components.toDurationSetSecondsLabel
import kotlinx.coroutines.delay

internal enum class SinemaSetKind { Strength, Timed, Activity }

internal fun sinemaSetKind(e: Exercise): SinemaSetKind {
    if (isDurationSetExercise(
            category = e.category, name = e.name, target = e.target, reps = e.reps, sets = e.sets,
            sportTypeRaw = e.sportType, trackingModeRaw = e.trackingMode
        )
    ) return SinemaSetKind.Timed
    return if (isActivityBasedExercise(e)) SinemaSetKind.Activity else SinemaSetKind.Strength
}

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * Cam alt sheet (Liste + Set). İçerik her zaman koyu cam olduğundan tema yerel olarak koyuya çevrilir
 * (açık temada da mevcut panellerin metinleri okunur kalır).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SinemaGlassSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val theme = LocalAppTheme.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val camArka = LocalCamArka.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        shape = SheetShape,
        tonalElevation = 0.dp,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        CompositionLocalProvider(LocalAppTheme provides theme) {
            Column(
                Modifier
                    .fillMaxWidth()
                    // cam: arkası bulanık + yüksek ton, alttaki set satırları okunmaz
                    .camYuzey(SheetShape, 28.dp, camArka, ton = 0.70f)
                    .navigationBarsPadding()
                    .imePadding()
                    .klavyeyiBirak()
            ) {
                Box(
                    Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp).height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(0.30f))
                )
                content()
            }
        }
    }
}

/**
 * Set sheet'i: kuvvet (ağırlık) / süreli set / aktivite; mantık ve alanlar CinematicExerciseCard'dakilerdir.
 * Yapılmamış kuvvet setinde alttaki düğme [onBegin] ile hareket ekranını açar (tamamlama orada).
 */
@Composable
internal fun SetSheet(
    exercise: Exercise,
    setIndex: Int,
    isCompleted: Boolean,
    data: SinemaExerciseData,
    actions: SinemaWorkoutActions,
    onBegin: () -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalAppTheme.current
    val kind = sinemaSetKind(exercise)
    SinemaGlassSheet(onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            when (kind) {
                SinemaSetKind.Strength -> StrengthSetContent(exercise, setIndex, data, actions, onBegin, onDismiss)
                SinemaSetKind.Timed -> TimedSetContent(exercise, setIndex, data, actions, onBegin, onDismiss)
                SinemaSetKind.Activity -> {
                    val spec = remember(exercise.id) { sinemaTrackingSpec(exercise) }
                    ActivityMetricsPanel(
                        durationValue = data.activityDuration,
                        distanceValue = data.activityDistance,
                        elevationValue = data.activityElevation,
                        inclineValue = data.activityIncline,
                        repsValue = data.activityReps,
                        specLabel = spec.sportType.label,
                        supportsDistance = spec.supportsDistance,
                        supportsElevation = spec.supportsElevation,
                        supportsIncline = spec.supportsIncline,
                        supportsReps = spec.supportsReps,
                        isDone = isCompleted,
                        onDurationChanged = { actions.onActivityDurationChanged(exercise, it) },
                        onDistanceChanged = { actions.onActivityDistanceChanged(exercise, it) },
                        onElevationChanged = { actions.onActivityElevationChanged(exercise, it) },
                        onInclineChanged = { actions.onActivityInclineChanged(exercise, it) },
                        onRepsChanged = { actions.onActivityRepsChanged(exercise, it) }
                    )
                    Spacer(Modifier.height(12.dp))
                    ActivityTimerSetupPanel(
                        initialMinutes = data.activityDuration,
                        onStartCountdown = { secs -> actions.onStartTimer(exercise, secs); onDismiss() },
                        onStartStopwatch = { actions.onStartStopwatch(exercise); onDismiss() }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        CompleteActionButton(
                            isCompleted = isCompleted,
                            accent = theme.effectiveAccentColor,
                            onAccent = theme.effectiveOnAccentColor,
                            onClick = { actions.onComplete(exercise); onDismiss() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrengthSetContent(
    exercise: Exercise,
    setIndex: Int,
    data: SinemaExerciseData,
    actions: SinemaWorkoutActions,
    onBegin: () -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalAppTheme.current
    val accent = theme.effectiveAccentColor
    val done = setIndex in data.doneSetIndices
    val defaultWeightKg = when {
        exercise.weightKg > 0f -> exercise.weightKg
        exercise.category.equals("Bodyweight", ignoreCase = true) && data.profileWeightKg > 0f -> data.profileWeightKg
        else -> 0f
    }
    val value = data.setWeights[setIndex] ?: ""
    val loc = if (theme.language == com.cosmibit.profitness.core.theme.AppLanguage.ENGLISH) java.util.Locale.ENGLISH
        else java.util.Locale.forLanguageTag("tr-TR")
    val placeholder = if (defaultWeightKg > 0f) formatWeightNumber(defaultWeightKg, loc) else "0"

    Text(
        theme.t("Set ${setIndex + 1} · ${exercise.reps} tekrar", "Set ${setIndex + 1} · ${exercise.reps} reps")
            .sinemaUpper(theme),
        style = Sinema.Label, color = Color.White.copy(0.70f),
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(12.dp))
    val step = 2.5f
    // Kayıtlı değer "30.0" gibi noktalı gelebilir: tam sayı/ondalık ise yerel biçimde göster (TR: "30", "32,5").
    // Yazım sırasında yarım değerler ("30.", "30,") olduğu gibi kalır.
    val shownValue = if (Regex("""^\d+[.,]\d+$""").matches(value)) formatWeightNumber(value, loc) else value
    StepperField(
        value = shownValue, placeholder = placeholder, unit = "KG", keyboardType = KeyboardType.Decimal, accent = accent,
        temizle = { v -> v.filter { it.isDigit() || it == '.' || it == ',' } },
        // Noktaya çevrilir: ViewModel "32,5"i sayı olarak okuyamıyor, set eski ağırlıkla kaydediliyordu.
        onValueChange = { v -> actions.onSetWeightChanged(exercise, setIndex, v.replace(',', '.')) },
        onNudge = { delta ->
            val base = value.replace(',', '.').toFloatOrNull() ?: defaultWeightKg
            val next = ((base + delta * step).coerceAtLeast(0f))
            val text = if (next % 1f == 0f) next.toInt().toString() else "%.1f".format(java.util.Locale.US, next)
            actions.onSetWeightChanged(exercise, setIndex, text)
        }
    )
    // Tekrar: kayıt/taslak yoksa planlanan değer ön dolu gösterilir (adım 1).
    val plannedReps = leadingInt(exercise.reps)
    val repsValue = data.setReps[setIndex] ?: ""
    Spacer(Modifier.height(10.dp))
    StepperField(
        value = repsValue, placeholder = plannedReps?.toString() ?: "0",
        unit = theme.t("TEKRAR", "REPS"), keyboardType = KeyboardType.Number, accent = accent,
        temizle = { v -> v.filter { it.isDigit() }.take(3) },
        onValueChange = { v -> actions.onSetRepsChanged(exercise, setIndex, v) },
        onNudge = { delta ->
            val base = repsValue.toIntOrNull() ?: plannedReps ?: 0
            actions.onSetRepsChanged(exercise, setIndex, (base + delta.toInt()).coerceIn(0, 999).toString())
        }
    )
    val last = data.lastSessionData[setIndex]
    if (last != null && (last.first != null || last.second != null)) {
        Spacer(Modifier.height(8.dp))
        val kgText = last.first?.let { formatWeightNumber(it, loc) + " kg" }
        val lastText = theme.t("Son: ", "Last: ") + listOfNotNull(
            kgText, last.second?.let { it.toString() + theme.t(" tekrar", " reps") }
        ).joinToString(" × ")
        Text(
            lastText, color = Color.White.copy(0.70f), fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
        )
    }
    Spacer(Modifier.height(20.dp))
    val label = if (done) theme.t("GERİ AL", "UNDO") else theme.t("BAŞLA", "START")
    SinemaGoButton(
        label = label, icon = if (done) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.PlayArrow, dim = done,
        onClick = { if (done) { actions.onToggleSet(exercise, setIndex); onDismiss() } else onBegin() }
    )
}

/** Süreli set: süre burada girilir; hareket ekranında yalnız kronometre durur. */
@Composable
private fun TimedSetContent(
    exercise: Exercise,
    setIndex: Int,
    data: SinemaExerciseData,
    actions: SinemaWorkoutActions,
    onBegin: () -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalAppTheme.current
    val done = setIndex in data.doneSetIndices
    val planned = plannedSeconds(exercise)
    val value = data.setDurations[setIndex] ?: planned
    Text(
        "Set ${setIndex + 1} / ${exercise.sets}".sinemaUpper(theme),
        style = Sinema.Label, color = Color.White.copy(0.70f),
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(12.dp))
    StepperField(
        value = value, placeholder = planned.ifBlank { "60" }, unit = theme.t("SANİYE", "SECONDS"),
        keyboardType = KeyboardType.Number, accent = theme.effectiveAccentColor,
        temizle = { v -> v.filter { it.isDigit() }.take(4) },
        onValueChange = { v -> actions.onSetDurationChanged(exercise, setIndex, v) },
        onNudge = { delta ->
            val base = value.toIntOrNull() ?: planned.toIntOrNull() ?: 60
            actions.onSetDurationChanged(exercise, setIndex, (base + delta.toInt() * 5).coerceIn(0, 9999).toString())
        }
    )
    Spacer(Modifier.height(20.dp))
    SinemaGoButton(
        label = if (done) theme.t("GERİ AL", "UNDO") else theme.t("BAŞLA", "START"),
        icon = if (done) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.PlayArrow, dim = done,
        onClick = { if (done) { actions.onToggleSet(exercise, setIndex); onDismiss() } else onBegin() }
    )
}

private fun plannedSeconds(exercise: Exercise): String =
    exercise.targetDurationSeconds?.toString() ?: exercise.reps.toDurationSetSecondsLabel()

/** ± düğmeli dev rakam alanı (kg ve tekrar için ortak). [onNudge] −1 / +1 çarpanı alır. */
@Composable
private fun StepperField(
    value: String,
    placeholder: String,
    unit: String,
    keyboardType: KeyboardType,
    accent: Color,
    temizle: (String) -> String,
    onValueChange: (String) -> Unit,
    onNudge: (Float) -> Unit
) {
    val theme = LocalAppTheme.current
    val odak = remember { FocusRequester() }
    var odakta by remember { mutableStateOf(false) }
    var nudge by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        SinemaCapsuleIconButton(
            icon = Icons.Rounded.Remove, description = theme.t("Azalt", "Decrease") + " " + unit,
            onClick = { nudge++; onNudge(-1f) }, selected = false, size = 48.dp
        )
        Spacer(Modifier.width(12.dp))
        BoxWithConstraints(Modifier.weight(1f).dokununcaOdakla(odak, odakta), contentAlignment = Alignment.Center) {
            // Alan genişliğe göre küçülür (rakam başına ~0.64em); yazı ölçeği ≤×1.15 (dev rakam kuralı).
            val actual = with(LocalDensity.current) { 64.sp.toDp().value } / 64f
            val chars = maxOf(value.length, placeholder.length, 3)
            val fit = maxWidth.value / (chars * 0.64f * minOf(actual, 1.15f))
            val sp = cappedDisplaySp(minOf(64f, fit).coerceAtLeast(26f), actual)
            val big = TextStyle(
                fontFamily = com.cosmibit.profitness.core.theme.BaslikFontFamily, fontWeight = FontWeight.Black, fontSize = sp.sp,
                fontFeatureSettings = "tnum", textAlign = TextAlign.Center, color = Color.White
            )
            SayiMetinAlani(
                value = value, onValueChange = onValueChange, temizle = temizle,
                odak = odak, odakta = odakta, onOdak = { odakta = it }, disDegisim = nudge,
                textStyle = big, keyboardType = keyboardType, accent = accent, hizalama = Alignment.Center,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(placeholder, style = big.copy(color = Color.White.copy(0.50f)), maxLines = 1) }
            )
        }
        Spacer(Modifier.width(12.dp))
        SinemaCapsuleIconButton(
            icon = Icons.Rounded.Add, description = theme.t("Artır", "Increase") + " " + unit,
            onClick = { nudge++; onNudge(1f) }, selected = false, size = 48.dp
        )
    }
    Text(
        unit, color = Color.White.copy(0.70f), style = Sinema.Label,
        modifier = Modifier.fillMaxWidth().dokununcaOdakla(odak, odakta).padding(top = 2.dp), textAlign = TextAlign.Center
    )
}

/** Hareket ekranındaki kronometre durumu ve düğmeleri (WorkoutContent doldurur). */
internal class SetViewTimer(
    val state: RestTimerState,
    val onTogglePause: () -> Unit,
    /** Geçen süreyi kaydeder, seti/aktiviteyi tamamlar ve kronometreyi kapatır. */
    val onStop: () -> Unit
)

/**
 * Hareket ekranının ("Hareketi gör") set modundaki alt bölümü: kuvvet = girilen kg × tekrar; süreli = süre (küçük) + kronometre;
 * aktivite = süre/mesafe alanları + kronometre. Hepsinde "SETİ TAMAMLA"; kapatmak seti tamamlamaz.
 */
@Composable
internal fun ColumnScope.SetViewPanel(
    exercise: Exercise,
    setIndex: Int,
    isCompleted: Boolean,
    data: SinemaExerciseData,
    actions: SinemaWorkoutActions,
    timer: SetViewTimer,
    onClose: () -> Unit
) {
    val theme = LocalAppTheme.current
    val accent = theme.effectiveAccentColor
    val kind = sinemaSetKind(exercise)
    val done = if (kind == SinemaSetKind.Activity) isCompleted else setIndex in data.doneSetIndices
    // Yalnız bu setin kronometresi; başka hareketinki burada gösterilmez.
    val running = timer.state.takeIf {
        kind != SinemaSetKind.Strength && it.exerciseId == exercise.id && (it.isRunning || it.isPaused) &&
            (kind == SinemaSetKind.Activity || it.setIndex == setIndex)
    }
    // Süreli set kronometreyle tamamlandıysa sayfaya dönülür; aktivitede mesafe girilebilsin diye ekran açık kalır.
    if (kind == SinemaSetKind.Timed) LaunchedEffect(done) { if (done) { delay(700); onClose() } }

    val loc = if (theme.language == com.cosmibit.profitness.core.theme.AppLanguage.ENGLISH) java.util.Locale.ENGLISH
        else java.util.Locale.forLanguageTag("tr-TR")
    val info = when (kind) {
        SinemaSetKind.Strength -> {
            val kg = data.setWeights[setIndex]?.replace(',', '.')?.toFloatOrNull()
                ?: exercise.weightKg.takeIf { it > 0f }
                ?: data.profileWeightKg.takeIf { exercise.category.equals("Bodyweight", ignoreCase = true) && it > 0f }
            val reps = data.setReps[setIndex]?.takeIf { it.isNotBlank() } ?: exercise.reps
            listOfNotNull(kg?.takeIf { it > 0f }?.let { formatWeightNumber(it, loc) + " kg" }, reps + theme.t(" tekrar", " reps"))
                .joinToString(" × ").let { "Set ${setIndex + 1} · $it" }
        }
        SinemaSetKind.Timed -> "Set ${setIndex + 1} / ${exercise.sets}" +
            (data.setDurations[setIndex] ?: plannedSeconds(exercise)).let { if (it.isBlank()) "" else " · $it " + theme.t("sn", "sec") }
        SinemaSetKind.Activity -> null
    }
    if (info != null) {
        Spacer(Modifier.height(6.dp))
        Text(info, color = Color.White.copy(0.82f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
    if (kind != SinemaSetKind.Strength) {
        Spacer(Modifier.height(12.dp))
        val seconds: Int
        if (kind == SinemaSetKind.Timed) {
            seconds = (data.setDurations[setIndex] ?: plannedSeconds(exercise)).toIntOrNull() ?: 0
        } else {
            val spec = remember(exercise.id) { sinemaTrackingSpec(exercise) }
            seconds = ((data.activityDuration.replace(',', '.').toFloatOrNull() ?: 0f) * 60).toInt()
            ActivityMetricsPanel(
                durationValue = data.activityDuration, distanceValue = data.activityDistance,
                elevationValue = data.activityElevation, inclineValue = data.activityIncline, repsValue = data.activityReps,
                specLabel = spec.sportType.label,
                supportsDistance = spec.supportsDistance, supportsElevation = spec.supportsElevation,
                supportsIncline = spec.supportsIncline, supportsReps = spec.supportsReps, isDone = done,
                onDurationChanged = { actions.onActivityDurationChanged(exercise, it) },
                onDistanceChanged = { actions.onActivityDistanceChanged(exercise, it) },
                onElevationChanged = { actions.onActivityElevationChanged(exercise, it) },
                onInclineChanged = { actions.onActivityInclineChanged(exercise, it) },
                onRepsChanged = { actions.onActivityRepsChanged(exercise, it) }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (running != null) {
            FloatingWorkoutTimer(running, light = false, onOpen = {}, onTogglePause = timer.onTogglePause, onStop = timer.onStop)
        } else if (!done) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerStartCapsule(theme.t("Kronometre", "Stopwatch"), Icons.Rounded.Timer, true, Modifier.weight(1f)) {
                    if (kind == SinemaSetKind.Timed) actions.onStartSetStopwatch(exercise, setIndex) else actions.onStartStopwatch(exercise)
                }
                TimerStartCapsule(
                    theme.t("Geri sayım", "Countdown") + if (seconds > 0) " " + formatTimerClock(seconds) else "",
                    Icons.Rounded.HourglassBottom, seconds > 0, Modifier.weight(1f)
                ) {
                    if (kind == SinemaSetKind.Timed) actions.onStartSetTimer(exercise, setIndex, seconds) else actions.onStartTimer(exercise, seconds)
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    var pressed by remember { mutableStateOf(false) }   // çift dokunuş seti geri almasın
    SinemaGoButton(
        label = if (kind == SinemaSetKind.Activity && exercise.sets <= 1) theme.t("TAMAMLA", "COMPLETE") else theme.t("SETİ TAMAMLA", "COMPLETE SET"),
        icon = Icons.Rounded.Check,
        onClick = {
            if (!pressed) {
                pressed = true
                // Kronometre kaydı zaten tamamlar; ayrıca toggle edilirse set geri alınırdı.
                val saved = running != null && running.elapsedSeconds > 0 && exercise.challengeId == null
                if (running != null) timer.onStop()
                if (!done && !saved) {
                    if (kind == SinemaSetKind.Activity) actions.onComplete(exercise) else actions.onToggleSet(exercise, setIndex)
                }
                onClose()
            }
        }
    )
}

@Composable
private fun TimerStartCapsule(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    SinemaCapsule(
        modifier = modifier.alpha(if (enabled) 1f else 0.45f), onClick = onClick, enabled = enabled, height = 48.dp,
        horizontalArrangement = Arrangement.Center, contentPadding = PaddingValues(horizontal = 8.dp)
    ) { fg ->
        Icon(icon, null, tint = LocalAppTheme.current.effectiveAccentColor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
