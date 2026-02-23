package com.lifeos.core.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.lifeos.core.ai.model.ExpenseCategorizationResult
import com.lifeos.core.ai.model.FoodAnalysisResult
import com.lifeos.core.common.model.TripOffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GroqService @Inject constructor(
    private val client: OkHttpClient
) : LifeOSAiAssistant {

    private companion object {
        const val TAG = "GroqService"
        const val API_URL = "https://api.groq.com/openai/v1/chat/completions"
        const val MODEL_TEXT = "llama-3.3-70b-versatile"
        const val MODEL_VISION = "meta-llama/llama-4-maverick-17b-128e-instruct"
    }

    override suspend fun categorizeExpense(text: String): ExpenseCategorizationResult? = withContext(Dispatchers.IO) {
        Log.i(TAG, "💰 Groq categorization START: \"$text\"")

        val apiKey = BuildConfig.GROQ_API_KEY
        if (apiKey.isBlank()) {
            Log.e(TAG, "💰 Missing GROQ_API_KEY")
            return@withContext null
        }

        try {
            val systemPrompt = """
                You are an expense categorization assistant.
                Analyze the input text and extract: amount (number), category (string), description (string), type (gasto/ingreso), date (YYYY-MM-DD or empty).
                Return ONLY a JSON object. No markdown.
                
                Categories: Comida, Transporte, Casa, Servicios, Salud, Ocio, Compras, Educación, Otros.
                If input implies income (salary, payment received), set type="ingreso".
                Default type="gasto".
                
                Example:
                {"amount": 5000, "category": "Comida", "description": "Almuerzo", "type": "gasto", "date": "2026-02-11"}
            """.trimIndent()

            val jsonBody = JSONObject().apply {
                put("model", MODEL_TEXT)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", text)
                    })
                })
                put("temperature", 0)
                put("response_format", JSONObject().put("type", "json_object"))
            }

            val request = Request.Builder()
                .url(API_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (!response.isSuccessful || responseBody == null) {
                Log.e(TAG, "💰 Groq Error ${response.code}: $responseBody")
                return@withContext null
            }

            Log.d(TAG, "💰 Groq Response: $responseBody")
            
            val content = JSONObject(responseBody)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")

            return@withContext parseExpenseJson(content)

        } catch (e: Exception) {
            Log.e(TAG, "💰 Groq Exception", e)
            return@withContext null
        }
    }

    override suspend fun analyzeFood(bitmap: Bitmap): FoodAnalysisResult? = withContext(Dispatchers.IO) {
        Log.i(TAG, "📸 Groq Vision START")
        
        val apiKey = BuildConfig.GROQ_API_KEY
        if (apiKey.isBlank()) return@withContext null

        try {
            val base64Image = encodeImage(bitmap)
            
            val systemPrompt = "Analyze this food image. Return JSON with: food_name, calories(int), protein(int), carbs(int), fat(int), description."

            val jsonBody = JSONObject().apply {
                put("model", MODEL_VISION)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", JSONArray().apply {
                            put(JSONObject().apply {
                                put("type", "text")
                                put("text", systemPrompt)
                            })
                            put(JSONObject().apply {
                                put("type", "image_url")
                                put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Image"))
                            })
                        })
                    })
                })
                put("temperature", 0.1)
            }

            val request = Request.Builder()
                .url(API_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (!response.isSuccessful || responseBody == null) {
                Log.e(TAG, "📸 Groq Vision Error ${response.code}: $responseBody")
                return@withContext null
            }
            
            Log.d(TAG, "📸 Groq Vision Response: $responseBody")

            val content = JSONObject(responseBody)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                
            return@withContext parseFoodJson(content)

        } catch (e: Exception) {
            Log.e(TAG, "📸 Groq Vision Exception", e)
            return@withContext null
        }
    }

    override suspend fun parseOfferImage(bitmap: Bitmap): TripOffer? = withContext(Dispatchers.IO) {
        Log.i(TAG, "🚖 Groq Offer Parsing START")
        
        val apiKey = BuildConfig.GROQ_API_KEY
        if (apiKey.isBlank()) return@withContext null

        try {
            val base64Image = encodeImage(bitmap)
            
            val systemPrompt = """
                You are an Uber Driver Assistant. Analyze the screenshot of a trip offer.
                Extract: 
                - grossPrice (integer CLP, remove $ and dots)
                - pickupDistanceKm (double, numeric only)
                - tripDistanceKm (double, numeric only)
                - estimatedTimeMinutes (integer, numeric only)
                - rawText (summary of the offer)
                
                Handle "Exclusive", "Turbo", or dynamic layouts.
                Return ONLY a JSON object.
                Example:
                {"grossPrice": 5000, "pickupDistanceKm": 1.5, "tripDistanceKm": 12.0, "estimatedTimeMinutes": 25, "rawText": "Oferta exclusiva 5000 CLP"}
            """.trimIndent()

            val jsonBody = JSONObject().apply {
                put("model", MODEL_VISION)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", JSONArray().apply {
                            put(JSONObject().apply {
                                put("type", "text")
                                put("text", systemPrompt)
                            })
                            put(JSONObject().apply {
                                put("type", "image_url")
                                put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Image"))
                            })
                        })
                    })
                })
                put("temperature", 0.1)
                put("response_format", JSONObject().put("type", "json_object"))
            }

            val request = Request.Builder()
                .url(API_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (!response.isSuccessful || responseBody == null) {
                Log.e(TAG, "🚖 Groq Parsing Error ${response.code}: $responseBody")
                return@withContext null
            }
            
            Log.d(TAG, "🚖 Groq Parsing Response: $responseBody")

            val content = JSONObject(responseBody)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                
            return@withContext parseOfferJson(content)

        } catch (e: Exception) {
            Log.e(TAG, "🚖 Groq Parsing Exception", e)
            return@withContext null
        }
    }
    
    private fun encodeImage(bitmap: Bitmap): String {
        // Resize if too big (max 800px on larger side to ensure fast upload)
        val maxDimension = 800
        val scale = if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
            maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
        } else 1f
        
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else bitmap

        val outputStream = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 60, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    private fun parseExpenseJson(jsonText: String): ExpenseCategorizationResult? {
        try {
            // Robust parsing: extract JSON object if surrounded by text
            val cleanJson = if (jsonText.trim().startsWith("{")) {
                jsonText
            } else {
                val start = jsonText.indexOf('{')
                val end = jsonText.lastIndexOf('}')
                if (start != -1 && end != -1) {
                    jsonText.substring(start, end + 1)
                } else {
                    jsonText // Try as is, logic will likely fail in JSONObject constructor
                }
            }
            
            val json = JSONObject(cleanJson)
            return ExpenseCategorizationResult(
                amount = json.optInt("amount", 0),
                category = json.optString("category", "Otros"),
                description = json.optString("description", "Gasto"),
                isIncome = json.optString("type") == "ingreso",
                date = json.optString("date").ifBlank { null }
            )
        } catch (e: Exception) {
            Log.e(TAG, "JSON Parse Error: $jsonText", e)
            return null
        }
    }
    
    private fun parseFoodJson(jsonText: String): FoodAnalysisResult? {
        try {
            // Groq might return text alongside JSON (e.g. "Here is the JSON..."). 
            // Simple extraction logic if needed. Llama 3 is usually chatty unless enforced.
            // Using a simple regex to find JSON block if strict JSON mode failed or wasn't supported on Vision model.
            val cleanJson = if (jsonText.trim().startsWith("{")) jsonText else {
                jsonText.substringAfter("```json").substringBefore("```").trim()
            }
            
            val json = JSONObject(cleanJson)
            return FoodAnalysisResult(
                foodName = json.optString("food_name", "Comida"),
                calories = json.optInt("calories"),
                protein = json.optInt("protein"),
                carbs = json.optInt("carbs"),
                fat = json.optInt("fat"),
                description = json.optString("description")
            )
        } catch (e: Exception) {
             Log.e(TAG, "Food JSON Parse Error: $jsonText", e)
             return null
        }
    }
    private fun parseOfferJson(jsonText: String): TripOffer? {
        try {
            val cleanJson = if (jsonText.trim().startsWith("{")) jsonText else {
                jsonText.substringAfter("```json").substringBefore("```").trim()
            }
            
            val json = JSONObject(cleanJson)
            val grossPrice = json.optInt("grossPrice")
            val pickupDistanceKm = json.optDouble("pickupDistanceKm")
            val tripDistanceKm = json.optDouble("tripDistanceKm")
            val totalDistanceKm = pickupDistanceKm + tripDistanceKm
            val estimatedTimeMinutes = json.optInt("estimatedTimeMinutes")
            val rawText = json.optString("rawText")
            
            // Basic validation: must have price and some distance/time
            if (grossPrice == 0 || (totalDistanceKm == 0.0 && estimatedTimeMinutes == 0)) {
                return null
            }

            return TripOffer(
                pickupDistanceKm = pickupDistanceKm,
                tripDistanceKm = tripDistanceKm,
                totalDistanceKm = totalDistanceKm,
                estimatedTimeMinutes = estimatedTimeMinutes,
                grossPrice = grossPrice,
                rawText = rawText,
                confidence = 0.99f // Groq is our expert
            )
        } catch (e: Exception) {
             Log.e(TAG, "Offer JSON Parse Error: $jsonText", e)
             return null
        }
    }
}