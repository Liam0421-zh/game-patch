/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * JS bridge that implements the Greasemonkey-style GM_* API used by userscripts.
 */

package com.stoutner.privacybrowser.views

import android.content.Context
import android.content.SharedPreferences
import android.webkit.JavascriptInterface
import android.webkit.WebView

import org.json.JSONObject

import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.Locale

// Define the JavaScript object name exposed to the web page.
const val USERSCRIPT_JS_BRIDGE_OBJECT_NAME = "__userscriptBridge"

// Define the callback function name used to deliver GM_xmlhttpRequest results.
const val USERSCRIPT_GM_REQUEST_CALLBACK = "__GM_REQUEST_CALLBACK"

class UserscriptJsBridge(private val webView: NestedScrollWebView) {

    // Get the shared preferences used to store the GM values.
    private val sharedPreferences: SharedPreferences = webView.context.getSharedPreferences("userscript_gm_values", Context.MODE_PRIVATE)

    // Use a small thread pool for the GM_xmlhttpRequest requests.
    private val requestThreadPool: ExecutorService = Executors.newFixedThreadPool(4)

    @JavascriptInterface
    fun setValue(scriptId: String, key: String, value: String) {
        // Store the value.
        sharedPreferences.edit().putString(getPreferenceKey(scriptId, key), value).apply()
    }

    @JavascriptInterface
    fun getValue(scriptId: String, key: String): String? {
        // Return the stored value or null if it does not exist.
        return sharedPreferences.getString(getPreferenceKey(scriptId, key), null)
    }

    @JavascriptInterface
    fun deleteValue(scriptId: String, key: String) {
        // Remove the stored value.
        sharedPreferences.edit().remove(getPreferenceKey(scriptId, key)).apply()
    }

    @JavascriptInterface
    fun gmXmlhttpRequest(requestId: String, scriptId: String, detailsJson: String) {
        // Parse the request details off the main thread.
        requestThreadPool.execute {
            var event = "onerror"
            var status = 0
            var statusText = ""
            var responseText = ""
            var responseHeaders = "{}"

            try {
                // Parse the request details.
                val details = JSONObject(detailsJson)
                val urlString = details.optString("url", "")
                val method = details.optString("method", "GET").uppercase(Locale.ENGLISH)
                val timeout = details.optInt("timeout", 30000)

                // Build the request headers.
                val headersObject = details.optJSONObject("headers")
                val headerMap = mutableMapOf<String, String>()
                headersObject?.keys()?.forEach { headerName ->
                    headersObject.optString(headerName).let { headerValue ->
                        if (headerValue.isNotEmpty()) headerMap[headerName] = headerValue
                    }
                }

                // Open the connection.
                val connection = URL(urlString).openConnection() as HttpURLConnection
                connection.requestMethod = method
                connection.connectTimeout = timeout
                connection.readTimeout = timeout
                connection.instanceFollowRedirects = true

                // Set the request headers.
                headerMap.forEach { (headerName, headerValue) -> connection.setRequestProperty(headerName, headerValue) }

                // Write the request body for methods that support it.
                val dataString = details.optString("data", "")
                if (dataString.isNotEmpty() && (method == "POST" || method == "PUT" || method == "PATCH")) {
                    connection.doOutput = true
                    connection.outputStream.use { outputStream ->
                        outputStream.write(dataString.toByteArray(Charsets.UTF_8))
                    }
                }

                // Read the response.
                status = connection.responseCode
                statusText = connection.responseMessage ?: ""

                // Read the response body.
                val inputStream = if (status in 200..299) connection.inputStream else connection.errorStream
                responseText = inputStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

                // Build the response headers JSON.
                val headersJson = JSONObject()
                connection.headerFields.forEach { (headerName, headerValues) ->
                    if (headerName != null && headerValues.isNotEmpty()) {
                        headersJson.put(headerName, headerValues.joinToString(","))
                    }
                }
                responseHeaders = headersJson.toString()

                // Set the success event.
                event = "onload"

                // Disconnect the connection.
                connection.disconnect()
            } catch (_: Exception) {
                event = "onerror"
                statusText = "Network Error"
            }

            // Deliver the result to the web page on the main thread.
            webView.post {
                val callbackScript = "window.$USERSCRIPT_GM_REQUEST_CALLBACK(" +
                    "${JSONObject.quote(requestId)}, ${JSONObject.quote(event)}, " +
                    "$status, ${JSONObject.quote(statusText)}, " +
                    "${JSONObject.quote(responseText)}, ${JSONObject.quote(responseHeaders)})"

                // Invoke the JavaScript callback.
                webView.evaluateJavascript(callbackScript, null)
            }
        }
    }

    // Build the preference key that isolates the value by script.
    private fun getPreferenceKey(scriptId: String, key: String): String {
        return "$scriptId|$key"
    }
}
