package com.example.liuxueba.ui.auth

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.InetAddresses
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.liuxueba.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Public endpoints and release builds are unaffected by the demo network permission. */
internal fun Context.canAccessConfiguredApi(): Boolean {
    if (!BuildConfig.DEBUG || Build.VERSION.SDK_INT < 37) return true
    val host = BuildConfig.API_BASE_URL.toHttpUrlOrNull()?.host ?: return true
    val localHost = host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")
    val address = runCatching { InetAddresses.parseNumericAddress(host) }.getOrNull()
    val localAddress = address?.let {
        it.isLoopbackAddress || it.isSiteLocalAddress || it.isLinkLocalAddress ||
            // IPv6 unique local addresses have a seven-bit fc00::/7 prefix.
            (it.address.size == 16 && (it.address[0].toInt() and 0xFE) == 0xFC)
    } ?: false
    if (!localHost && !localAddress) return true
    return ContextCompat.checkSelfPermission(
        this, Manifest.permission.ACCESS_LOCAL_NETWORK
    ) == PackageManager.PERMISSION_GRANTED
}

/** Android 17 protects the local API used by debug builds with a runtime permission. */
@Composable
internal fun rememberLocalApiSubmission(
    onGranted: (AuthPage) -> Unit,
    onDenied: () -> Unit
): (AuthPage) -> Unit {
    val context = LocalContext.current
    val currentOnGranted by rememberUpdatedState(onGranted)
    val currentOnDenied by rememberUpdatedState(onDenied)
    var pendingPage by rememberSaveable { mutableStateOf<AuthPage?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val page = pendingPage
        pendingPage = null
        if (page != null) {
            if (granted) currentOnGranted(page) else currentOnDenied()
        }
    }
    return { page ->
        if (context.canAccessConfiguredApi()) {
            onGranted(page)
        } else if (pendingPage == null) {
            pendingPage = page
            launcher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }
}
