/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * JS bridge that simulates the Pointer Lock API on top of Android view pointer capture.
 * Ported from the mCKM project (https://github.com/tsioam/game-patch).
 */

package com.stoutner.privacybrowser.views

import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast

import org.json.JSONObject

// Define the log tag.
private const val GAME_JS_BRIDGE_LOG_TAG = "GameJsBridge"

// Define the callback result constants.
private const val SUCCESS = "{\"code\": 0}"

// Define the JavaScript object name exposed to the web page.
const val GAME_JS_BRIDGE_OBJECT_NAME = "CG_BRIDGE"

class GameJsBridge(private val webView: NestedScrollWebView) {

    // Store the last element ID that requested the pointer lock.
    private var lastLockElementId = ""

    @JavascriptInterface
    fun evalMethod(method: String, params: String, callbackId: String) {
        when (method) {
            "toast" -> {
                // Display a toast on the main thread.
                webView.post { Toast.makeText(webView.context, params, Toast.LENGTH_LONG).show() }

                // Invoke the callback.
                evalCallback(callbackId, "ok")
            }
            "requestPointerLock" -> requestPointerLock(callbackId, params)
            "exitPointerLock" -> exitPointerLock(callbackId, params)
        }
    }

    fun getLastLockElementId(): String {
        // Return the last element ID that requested the pointer lock.
        return lastLockElementId
    }

    private fun requestPointerLock(callbackId: String, elementId: String) {
        // Store the element ID.
        lastLockElementId = elementId

        // Request the pointer capture on the main thread.
        webView.post {
            webView.requestPointerCapture()
            evalCallback(callbackId, SUCCESS)
        }
    }

    private fun exitPointerLock(callbackId: String, elementId: String) {
        // Release the pointer capture on the main thread.
        webView.post {
            webView.releasePointerCapture()
            evalCallback(callbackId, SUCCESS)
        }
    }

    private fun evalCallback(callbackId: String, result: String) {
        // Skip empty callback IDs.
        if (callbackId.isEmpty()) {
            return
        }

        // Build the callback script with properly quoted and escaped arguments.
        val script = "window.CG_EVAL_CALLBACK(${JSONObject.quote(callbackId)}, ${JSONObject.quote(result)})"

        // Invoke the JavaScript callback.
        webView.evaluateJavascript(script, null)
    }
}
