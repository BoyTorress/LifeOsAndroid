package com.lifeos.core.common

import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementación de Logger basada en android.util.Log.
 * Centraliza el formato y nos permite cambiar la estrategia en un solo lugar.
 */
@Singleton
class AndroidLogger @Inject constructor() : Logger {

    override fun d(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.d(tag, message, throwable)
        } else {
            Log.d(tag, message)
        }
    }

    override fun i(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.i(tag, message, throwable)
        } else {
            Log.i(tag, message)
        }
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.w(tag, message, throwable)
        } else {
            Log.w(tag, message)
        }
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.e(tag, message, throwable)
        } else {
            Log.e(tag, message)
        }
    }
}

