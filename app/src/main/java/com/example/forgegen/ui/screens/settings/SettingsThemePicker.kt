package com.example.forgegen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

/* ============================================================================
 * USTAWIENIA: WYBÓR MOTYWU (3.13.0), część strony "Appearance"
 *
 * Co tu jest: kafelki motywów z żywym podglądem, wybór jasny/ciemny, a pod nimi to, co ma dany motyw: żywioły
 * (Elemental), bohaterowie i własny obraz (AnimeHero) oraz ruchome tło.
 *
 * Jak to działa: kafelek rysuje tę samą scenę co tło aplikacji (forgeStyle z ui/theme/ForgeStyle.kt), tylko mniejszą,
 * więc podgląd zawsze zgadza się z motywem. Stuknięcie zapisuje ustawienie, MainActivity czyta je jako stan
 * i cała aplikacja maluje się od nowa w nowych kolorach.
 *
 * Do poczytania: Canvas i DrawScope w Compose (rysowanie kodem), CompositionLocal (jak LocalForgeStyle trafia do
 * każdego ekranu bez podawania go w parametrach), PickVisualMedia (systemowy wybór zdjęcia bez pytania o zgodę).
 * ============================================================================ */

// Pozycje motywu na stronie Appearance; te zależne od stylu są na liście tylko wtedy, gdy ten styl jest wybrany.
@Composable
internal fun SettingsUiState.themeSettings(): List<SettingItem> {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val style = ThemeStyle.of(config.themeStyle)
    val hero = ThemeHero.of(config.themeHero)

    return settingsOf {
        // Cztery style: własny wygląd aplikacji, Vice, Elemental i AnimeHero.
        add(SettingsPage.APPEARANCE, THEME_GROUP, "theme style forge vice neon elemental animehero anime hero wallpaper colors look") {
            ThemeTiles(config) { viewModel.saveConfig(config.copy(themeStyle = it.name)) }
        }
        // Jasny, ciemny albo jak w telefonie; działa dla każdego stylu.
        add(SettingsPage.APPEARANCE, THEME_GROUP, "theme brightness dark light system") {
            BrightnessChoice(config.themeMode) { viewModel.saveConfig(config.copy(themeMode = it)) }
        }
        // Elemental: który żywioł.
        if (style == ThemeStyle.ELEMENTAL) {
            add(SettingsPage.APPEARANCE, "Elemental", "theme element fire water earth air") {
                PickRow("Element") {
                    ThemeElement.entries.forEach { element ->
                        PreviewTile(
                            config = config.copy(themeElement = element.name),
                            label = element.label,
                            selected = element == ThemeElement.of(config.themeElement),
                        ) { viewModel.saveConfig(config.copy(themeElement = element.name)) }
                    }
                }
            }
        }
        // AnimeHero: jeden z trzech bohaterów aplikacji albo własny obraz z telefonu.
        if (style == ThemeStyle.ANIME_HERO) {
            add(SettingsPage.APPEARANCE, "AnimeHero", "theme hero ronin star mage kitsune my picture wallpaper photo own image") {
                HeroChoice(viewModel, config, hero)
            }
            if (hero == ThemeHero.MY_PICTURE) {
                add(SettingsPage.APPEARANCE, "AnimeHero", "theme picture dimming darken wallpaper readable") {
                    PictureDimming(config.themePictureDim) { viewModel.saveConfig(config.copy(themePictureDim = it)) }
                }
                add(SettingsPage.APPEARANCE, "AnimeHero", "theme colors from picture wallpaper accent") {
                    SwitchPreference(
                        title = "Colors from the Picture",
                        subtitle = "The buttons and labels take the picture's strongest color",
                        checked = config.themeColorsFromPicture,
                        onCheckedChange = { viewModel.saveConfig(config.copy(themeColorsFromPicture = it)) },
                    )
                }
            }
        }
        // Ruch w tle (iskry, płatki, gwiazdy); własny obraz i zwykły wygląd nie mają nic, co by się ruszało.
        if (style != ThemeStyle.FORGE && !(style == ThemeStyle.ANIME_HERO && hero == ThemeHero.MY_PICTURE)) {
            add(SettingsPage.APPEARANCE, style.label, "theme moving background animation motion battery") {
                SwitchPreference(
                    title = "Moving Background",
                    subtitle = "Rests while the queue works, in battery saver and with Android's animations off",
                    checked = config.themeMotion,
                    onCheckedChange = { viewModel.saveConfig(config.copy(themeMotion = it)) },
                )
            }
        }
    }
}

internal const val THEME_GROUP = "Theme"

// Rząd kafelków przewijany w bok, pod wspólnym tytułem.
@Composable
private fun PickRow(
    title: String,
    tiles: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Text(title, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp),
        ) { tiles() }
    }
}

// Style aplikacji; pod nazwą wybranego stylu krótki opis.
@Composable
private fun ThemeTiles(
    config: AppConfig,
    onPick: (ThemeStyle) -> Unit,
) {
    val chosen = ThemeStyle.of(config.themeStyle)
    Column {
        PickRow("Style") {
            ThemeStyle.entries.forEach { style ->
                PreviewTile(config.copy(themeStyle = style.name), style.label, selected = style == chosen) { onPick(style) }
            }
        }
        Text(
            chosen.about,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        )
    }
}

// Mały ekran aplikacji w danym motywie: tło, dwie karty i główny przycisk. Wybrany ma ramkę i znaczek.
@Composable
private fun PreviewTile(
    config: AppConfig,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val dark = MaterialTheme.colorScheme.onSurface.isLight()
    val context = LocalContext.current
    val hasPicture = config.wantsOwnPicture && ThemePicture.version(context).collectAsStateWithLifecycle().value != 0L
    val style =
        remember(
            config.themeStyle,
            config.themeElement,
            config.themeHero,
            config.themePictureColor,
            config.themePictureDim,
            config.themeColorsFromPicture,
            hasPicture,
            dark,
        ) {
            forgeStyle(config, dark, hasPicture)
        }
    PickTile(label, selected, onClick) {
        if (hasPicture) {
            ThemeBackdrop(style, moving = false)
        } else {
            Box(Modifier.fillMaxSize().background(style.solid))
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                scene {
                    style.art?.invoke(this)
                    style.motion?.invoke(this, 0f)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize().padding(8.dp)) {
            repeat(2) { i ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (i == 0) 14.dp else 30.dp)
                        .background(style.colors.surface, RoundedCornerShape(6.dp)),
                )
            }
            Box(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().height(14.dp).background(style.accent, RoundedCornerShape(5.dp)))
        }
    }
}

// Ramka kafelka wspólna dla podglądów i dla "wybierz obraz"; czytnik ekranu mówi nazwę i czy jest wybrany.
@Composable
private fun PickTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val line = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(TILE_WIDTH).selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Box(
            Modifier
                .size(TILE_WIDTH, TILE_HEIGHT)
                .clip(shape)
                .border(if (selected) 3.dp else 1.dp, line, shape),
        ) {
            content()
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(50))
                            .size(26.dp),
                )
            }
        }
        Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

private val TILE_WIDTH = 84.dp
private val TILE_HEIGHT = 150.dp

// Jasny czy ciemny motyw widać po kolorze tekstu: jasny tekst oznacza ciemne tło.
private fun androidx.compose.ui.graphics.Color.isLight() = contrast(this, androidx.compose.ui.graphics.Color.Black) > 8f

// Trzy przyciski obok siebie zamiast okna z listą (do 3.12.0).
@Composable
private fun BrightnessChoice(
    mode: String,
    onPick: (String) -> Unit,
) {
    LabelledColumn("Brightness") {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val modes = listOf(THEME_SYSTEM, THEME_LIGHT, THEME_DARK)
            modes.forEachIndexed { index, value ->
                SegmentedButton(
                    selected = mode == value,
                    onClick = { onPick(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                    icon = {},
                    label = { Text(value, maxLines = 1, fontSize = 13.sp) },
                )
            }
        }
    }
}

@Composable
private fun LabelledColumn(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text(title, fontSize = 16.sp)
        content()
    }
}

// Bohaterowie i własny obraz. Ostatni kafelek otwiera systemowy wybór zdjęcia; gdy obraz już jest, pierwsze stuknięcie
// wraca do niego, a kolejne pozwala wybrać inny.
@Composable
private fun HeroChoice(
    viewModel: ForgeViewModel,
    config: AppConfig,
    chosen: ThemeHero,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val hasPicture = ThemePicture.version(context).collectAsStateWithLifecycle().value != 0L
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                busy = true
                scope.launch {
                    val color = ThemePicture.use(context, uri)
                    busy = false
                    if (color == null) {
                        viewModel.showToast("This picture could not be opened")
                    } else {
                        viewModel.saveConfig(viewModel.config.value.copy(themeHero = ThemeHero.MY_PICTURE.name, themePictureColor = color))
                    }
                }
            }
        }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    Column {
        PickRow("Hero") {
            ThemeHero.entries.filter { it != ThemeHero.MY_PICTURE }.forEach { hero ->
                PreviewTile(config.copy(themeHero = hero.name), hero.label, selected = hero == chosen) {
                    viewModel.saveConfig(config.copy(themeHero = hero.name))
                }
            }
            if (hasPicture) {
                PreviewTile(
                    config.copy(themeHero = ThemeHero.MY_PICTURE.name),
                    ThemeHero.MY_PICTURE.label,
                    selected =
                        chosen == ThemeHero.MY_PICTURE,
                ) {
                    if (chosen == ThemeHero.MY_PICTURE) pick() else viewModel.saveConfig(config.copy(themeHero = ThemeHero.MY_PICTURE.name))
                }
            } else {
                PickTile(ThemeHero.MY_PICTURE.label, selected = false, onClick = { if (!busy) pick() }) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text(
            when {
                busy -> "Preparing the picture..."
                hasPicture && chosen == ThemeHero.MY_PICTURE ->
                    "Tap My Picture again to choose another one, or use the wallpaper button over any image in the gallery."
                else -> "My Picture takes any image on the phone. Over an image in the gallery the wallpaper button does the same."
            },
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        )
    }
}

// Jak mocno przykryć obraz, żeby tekst był czytelny. Suwak zapisuje wynik dopiero po puszczeniu palca.
@Composable
private fun PictureDimming(
    percent: Int,
    onChange: (Int) -> Unit,
) {
    var shown by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    LabelledColumn("Picture Dimming · ${shown.toInt()}%") {
        Slider(
            value = shown,
            onValueChange = { shown = it },
            onValueChangeFinished = { onChange(shown.toInt()) },
            valueRange = 0f..ThemePictureDim.MAX.toFloat(),
        )
    }
}
