package com.cow.downloader

import android.app.Application

/**
 * Application entry point for Cow.
 *
 * Intentionally initializes no analytics, telemetry, crash-reporting,
 * or persistent URL/history databases to preserve strict user privacy.
 */
class CowApplication : Application()
