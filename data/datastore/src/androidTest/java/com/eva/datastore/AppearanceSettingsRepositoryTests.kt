package com.eva.datastore

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.eva.datastore.domain.DataStoreProvider
import com.eva.datastore.domain.enums.AppPaletteStyle
import com.eva.datastore.domain.enums.AppThemeMode
import com.eva.datastore.domain.repository.AppearanceSettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
internal class AppearanceSettingsRepositoryTests {

    @Inject
    lateinit var appearanceRepo: AppearanceSettingsRepository

    @Inject
    lateinit var provider: DataStoreProvider

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @BeforeTest
    fun setUp() = hiltRule.inject()

    @AfterTest
    fun tearDown() = runBlocking {
        provider.cleanUp()
    }

    @Test
    fun check_default_appearance_settings() = runTest {
        appearanceRepo.settingsFlow.test(timeout = 5.seconds) {
            val defaults = awaitItem()
            assertEquals(AppThemeMode.SYSTEM, defaults.themeMode, "Theme mode defaults to system")
            assertEquals(true, defaults.useDynamicColor, "Dynamic color is enabled by default")
            assertEquals(false, defaults.useAmoledPalette, "Amoled palette is disabled by default")
            assertEquals(
                null,
                defaults.seedColor,
                "Seed color starts unset so the app seed is used",
            )
            assertEquals(
                AppPaletteStyle.EXPRESSIVE,
                defaults.paletteStyle,
                "Palette style defaults to expressive",
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun run_basic_updates_in_appearance_settings() = runTest {
        appearanceRepo.settingsFlow.test(timeout = 5.seconds) {

            awaitItem()

            appearanceRepo.onThemeModeChange(AppThemeMode.DARK)
            assertEquals(AppThemeMode.DARK, awaitItem().themeMode, "Theme mode is dark")

            appearanceRepo.onThemeModeChange(AppThemeMode.LIGHT)
            assertEquals(AppThemeMode.LIGHT, awaitItem().themeMode, "Theme mode is light")

            appearanceRepo.onDynamicColorChange(false)
            assertEquals(false, awaitItem().useDynamicColor, "Dynamic color is disabled")

            appearanceRepo.onAmoledPaletteChange(true)
            assertEquals(true, awaitItem().useAmoledPalette, "Amoled palette is enabled")

            appearanceRepo.onSeedColorChange(0xFFDE6E9CL)
            assertEquals(0xFFDE6E9CL, awaitItem().seedColor, "Seed color is pink")

            appearanceRepo.onPaletteStyleChange(AppPaletteStyle.VIBRANT)
            assertEquals(
                AppPaletteStyle.VIBRANT,
                awaitItem().paletteStyle,
                "Palette style is vibrant",
            )

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun unset_seed_color_stays_unset() = runTest {
        appearanceRepo.settingsFlow.test(timeout = 5.seconds) {
            awaitItem()

            appearanceRepo.onSeedColorChange(0xFFDE6E9CL)
            assertEquals(0xFFDE6E9CL, awaitItem().seedColor, "Seed color is pink")

            // a color without alpha is treated as unset by proto
            appearanceRepo.onSeedColorChange(0L)
            assertEquals(
                null,
                awaitItem().seedColor,
                "Zero seed color clears the stored seed",
            )

            cancelAndIgnoreRemainingEvents()
        }
    }
}
