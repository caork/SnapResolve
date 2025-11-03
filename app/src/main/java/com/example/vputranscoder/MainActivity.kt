package com.example.vputranscoder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.vputranscoder.ui.TranscodeScreen
import com.example.vputranscoder.ui.theme.VpuTranscoderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TranscodeViewModel by viewModels {
        TranscodeViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val openDocumentLauncher =
            registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                uri ?: return@registerForActivityResult
                contentResolver.takePersistableUriPermissionIfNeeded(uri)
                viewModel.onInputPicked(uri)
            }

        val createDocumentLauncher =
            registerForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri: Uri? ->
                uri ?: return@registerForActivityResult
                viewModel.onOutputPicked(uri)
            }

        setContent {
            val state by viewModel.uiState.collectAsState()

            VpuTranscoderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TranscodeScreen(
                        state = state,
                        onPickInput = {
                            openDocumentLauncher.launch(arrayOf("video/*"))
                        },
                        onPickOutput = {
                            val suggestedName = viewModel.suggestOutputName()
                            createDocumentLauncher.launch(suggestedName)
                        },
                        onCodecSelected = viewModel::onCodecSelected,
                        onSettingsChanged = viewModel::onSettingsChanged,
                        onProfileSelected = viewModel::onProfileSelected,
                        onProfileSave = { viewModel.saveActiveProfile() },
                        onProfileSaveAs = viewModel::saveProfileAs,
                        onProfileDelete = viewModel::deleteProfile,
                        onResetProfile = viewModel::onResetProfile,
                        onStartTranscode = { viewModel.startTranscode() },
                        onDismissError = viewModel::clearError,
                        onCancel = viewModel::cancelTranscode
                    )
                }
            }
        }
    }

    private fun android.content.ContentResolver.takePersistableUriPermissionIfNeeded(uri: Uri) {
        try {
            takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Ignore if persistable permission is not supported by the provider.
        }
    }
}
