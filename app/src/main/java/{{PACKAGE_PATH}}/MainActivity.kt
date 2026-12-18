package {{PACKAGE_NAME}}

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import {{PACKAGE_NAME}}.ui.navigation.AppNavigation
import {{PACKAGE_NAME}}.ui.theme.AppTheme
import {{PACKAGE_NAME}}.updater.AppUpdateManager
import {{PACKAGE_NAME}}.updater.AutoUpdateDialog
import {{PACKAGE_NAME}}.utils.CrashHandler
import {{PACKAGE_NAME}}.utils.ThemeManager

class MainActivity : ComponentActivity() {

    private val enableUpdater: Boolean = "{{ENABLE_UPDATER}}".trim().equals("true", ignoreCase = true)

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashHandler.install(this)
        ThemeManager.init(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (enableUpdater) {
            AppUpdateManager.checkForUpdatesOnLaunch(this)
        }

        setContent {
            AppTheme {
                val updateState by AppUpdateManager.state.collectAsState()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()

                    if (enableUpdater && updateState.shouldShowAutoUpdateDialog) {
                        AutoUpdateDialog(
                            state = updateState,
                            onDismiss = { AppUpdateManager.dismissAutoUpdateDialog() }
                        )
                    }
                }
            }
        }
    }
}
