package com.lifeos.core.ai

import android.graphics.Bitmap
import com.lifeos.core.ai.model.ExpenseCategorizationResult
import com.lifeos.core.ai.model.FoodAnalysisResult
import com.lifeos.core.common.model.TripOffer

/**
 * Interfaz de alto nivel para las capacidades de IA de LifeOS.
 * Las features deben depender de esta interfaz y no del cliente concreto (Gemini).
 */
interface LifeOSAiAssistant {

    /**
     * Analiza una foto de comida y devuelve información nutricional estimada.
     * Devuelve null si la IA está deshabilitada o si el análisis falla.
     */
    suspend fun analyzeFood(bitmap: Bitmap): FoodAnalysisResult?

    /**
     * Categoriza un gasto a partir de texto libre (por ejemplo, descripción o boleta).
     * Devuelve null si la IA está deshabilitada o si la categorización falla.
     */
    suspend fun categorizeExpense(text: String): ExpenseCategorizationResult?

    /**
     * Analiza una oferta de conductor (Uber) desde una captura de pantalla.
     */
    suspend fun parseOfferImage(bitmap: Bitmap): TripOffer?
}

