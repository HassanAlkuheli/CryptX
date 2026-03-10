package com.cryptx.cryptx

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Hilt-enabled Application class.
 * Triggers Hilt code generation and serves as the parent component container.
 */
@HiltAndroidApp
class CryptXApplication : Application()
