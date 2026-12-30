package io.github.rahilanw4r.momo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.rahilanw4r.momo.core.datastore.UserPreferences
import io.github.rahilanw4r.momo.core.datastore.UserPreferencesRepository
import io.github.rahilanw4r.momo.core.designsystem.theme.MomoTheme
import io.github.rahilanw4r.momo.ui.navigation.MomoAppRoot
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = UserPreferences(),
            )
            MomoTheme(
                themeMode = prefs.themeMode,
                useDynamicColor = prefs.useDynamicColor,
            ) {
                MomoAppRoot(
                    onboardingCompleted = prefs.onboardingCompleted,
                )
            }
        }
    }
}
