package com.lakubekas.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.lakubekas.app.R
import java.io.File
import java.util.UUID

/** Pengendali pemilihan foto dari galeri atau kamera. */
class PhotoPickerController internal constructor(
    val openSourceSheet: () -> Unit,
)

/**
 * Galeri memakai Android Photo Picker tanpa izin penyimpanan; kamera memakai TakePicture
 * dengan izin CAMERA yang diminta saat dibutuhkan (SRS 4.2 Hardware Interfaces).
 *
 * @param maxItems jumlah foto yang masih boleh dipilih (1 = satu foto)
 */
@Composable
fun rememberPhotoPicker(
    maxItems: Int,
    onPicked: (List<Uri>) -> Unit,
    onPermissionDenied: () -> Unit,
): PhotoPickerController {
    val context = LocalContext.current
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems.coerceAtLeast(2))
    ) { uris -> if (uris.isNotEmpty()) onPicked(uris.take(maxItems)) }

    val singlePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPicked(listOf(uri))
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) onPicked(listOf(Uri.parse(uri)))
        pendingCameraUri = null
    }

    fun launchCamera() {
        val uri = newCameraUri(context)
        pendingCameraUri = uri.toString()
        camera.launch(uri)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else onPermissionDenied()
    }

    if (showSheet) {
        LbBottomSheet(onDismiss = { showSheet = false }) {
            SheetTitle(stringResource(R.string.photo_source_title))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LbButton(
                    text = stringResource(R.string.photo_source_gallery),
                    leadingIcon = Icons.Outlined.PhotoLibrary,
                    style = LbButtonStyle.Outline,
                    onClick = {
                        showSheet = false
                        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        if (maxItems > 1) multiPicker.launch(request) else singlePicker.launch(request)
                    },
                    modifier = Modifier.weight(1f),
                )
                LbButton(
                    text = stringResource(R.string.photo_source_camera),
                    leadingIcon = Icons.Outlined.CameraAlt,
                    onClick = {
                        showSheet = false
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                        if (granted) launchCamera() else permission.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    return remember(maxItems) { PhotoPickerController(openSourceSheet = { showSheet = true }) }
}

/** File sementara untuk hasil kamera di cacheDir/camera/, dibagikan lewat FileProvider. */
private fun newCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
