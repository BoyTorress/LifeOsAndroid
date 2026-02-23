package com.lifeos.core.common

/**
 * Interfaz de logging simple para desacoplar la lógica de negocio
 * de android.util.Log y permitir testeo más sencillo.
 */
interface Logger {
    fun d(tag: String, message: String, throwable: Throwable? = null)
    fun i(tag: String, message: String, throwable: Throwable? = null)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

