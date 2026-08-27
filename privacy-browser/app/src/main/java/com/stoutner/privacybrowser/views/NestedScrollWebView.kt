/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2019-2026 Soren Stoutner <soren@stoutner.com>
 *
 * This file is part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more
 * details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.stoutner.privacybrowser.views

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.AttributeSet
import android.util.Base64
import android.view.InputDevice
import android.view.MotionEvent
import android.webkit.HttpAuthHandler
import android.webkit.SslErrorHandler
import android.webkit.WebView

import androidx.core.graphics.scale
import androidx.core.view.NestedScrollingChild2
import androidx.core.view.NestedScrollingChildHelper
import androidx.core.view.ViewCompat

import com.stoutner.privacybrowser.activities.MainWebViewActivity
import com.stoutner.privacybrowser.dataclasses.RequestDataClass
import com.stoutner.privacybrowser.userscripts.Userscript
import com.stoutner.privacybrowser.userscripts.UserscriptManager
import com.stoutner.privacybrowser.userscripts.UserscriptMatcher
import com.stoutner.privacybrowser.userscripts.UserscriptRunAt

import org.json.JSONObject

import java.io.IOException
import java.util.Date
import java.util.Locale

import kotlin.collections.ArrayList

// Define the public constants.
const val BLOCKED_REQUESTS = 0
const val ULTRAPRIVACY = 1
const val ULTRALIST = 2
const val EASYLIST = 3
const val EASYPRIVACY = 4
const val FANBOYS_ANNOYANCE_LIST = 5
const val THIRD_PARTY_REQUESTS = 6

// Define the private class constants.
private const val ACCEPT_COOKIES = "accept_cookies"
private const val BLOCK_ALL_THIRD_PARTY_REQUESTS = "block_all_third_party_requests"
private const val CURRENT_DOMAIN_NAME = "current_domain_name"
private const val CURRENT_URL = "current_url"
private const val DOM_STORAGE_ENABLED = "dom_storage_enabled"
private const val DOMAIN_SETTINGS_APPLIED = "domain_settings_applied"
private const val DOMAIN_SETTINGS_DATABASE_ID = "domain_settings_database_id"
private const val DISPLAY_IMAGES = "display_images"
private const val EASYLIST_ENABLED = "easylist_enabled"
private const val EASYPRIVACY_ENABLED = "easyprivacy_enabled"
private const val FANBOYS_ANNOYANCE_LIST_ENABLED = "fanboys_annoyance_list_enabled"
private const val FONT_SIZE = "font_size"
private const val HAS_PINNED_SSL_CERTIFICATE = "has_pinned_ssl_certificate"
private const val IGNORE_PINNED_DOMAIN_INFORMATION = "ignore_pinned_domain_information"
private const val JAVASCRIPT_ENABLED = "javascript_enabled"
private const val PINNED_IP_ADDRESSES = "pinned_ip_addresses"
private const val PINNED_SSL_END_DATE = "pinned_ssl_end_date"
private const val PINNED_SSL_ISSUED_BY_CNAME = "pinned_ssl_issued_by_cname"
private const val PINNED_SSL_ISSUED_BY_ONAME = "pinned_ssl_issued_by_oname"
private const val PINNED_SSL_ISSUED_BY_UNAME = "pinned_ssl_issued_by_uname"
private const val PINNED_SSL_ISSUED_TO_CNAME = "pinned_ssl_issued_to_cname"
private const val PINNED_SSL_ISSUED_TO_ONAME = "pinned_ssl_issued_to_oname"
private const val PINNED_SSL_ISSUED_TO_UNAME = "pinned_ssl_issued_to_uname"
private const val PINNED_SSL_START_DATE = "pinned_ssl_start_date"
private const val SWIPE_TO_REFRESH = "swipe_to_refresh"
private const val ULTRALIST_ENABLED = "ultralist_enabled"
private const val ULTRAPRIVACY_ENABLED = "ultraprivacy_enabled"
private const val USER_AGENT = "user_agent"
private const val WIDE_VIEWPORT = "wide_viewport"

// NestedScrollWebView extends WebView to handle nested scrolls (scrolling the app bar off the screen).  It also stores extra information about the state of the WebView used by Privacy Browser.
class NestedScrollWebView @JvmOverloads constructor(context: Context, attributeSet: AttributeSet? = null, defaultStyle: Int = android.R.attr.webViewStyle) : WebView(context, attributeSet, defaultStyle),
    NestedScrollingChild2 {

    // Define the public variables.
    var acceptCookies = false
    var blockAllThirdPartyRequests = false
    var currentDomainName = ""
    var currentIpAddresses = ""
    var currentUrl = ""
    var domainSettingsApplied = false
    var domainSettingsDatabaseId = 0
    var easyListEnabled = true
    var easyPrivacyEnabled = true
    var fanboysAnnoyanceListEnabled = true
    var httpAuthHandler: HttpAuthHandler? = null
    var ignorePinnedDomainInformation = false
    var pinnedIpAddresses = ""
    var previousFavoriteIconDrawable: Drawable? = null
    var previousWebpageTitle = ""
    var sslErrorHandler: SslErrorHandler? = null
    var swipeToRefresh = false
    var ultraListEnabled = true
    var ultraPrivacyEnabled = true
    var webViewFragmentId: Long = 0

    // Define the private variables.
    private val nestedScrollingChildHelper: NestedScrollingChildHelper = NestedScrollingChildHelper(this)
    private lateinit var favoriteIcon: Bitmap
    private var favoriteIconHeight = 0
    private var previousYPosition = 0  // The previous Y position needs to be tracked between motion events.
    private var hasPinnedSslCertificate = false
    private var pinnedSslIssuedToCName = ""
    private var pinnedSslIssuedToOName = ""
    private var pinnedSslIssuedToUName = ""
    private var pinnedSslIssuedByCName = ""
    private var pinnedSslIssuedByOName = ""
    private var pinnedSslIssuedByUName = ""
    private var pinnedSslStartDate = Date(0)
    private var pinnedSslEndDate = Date(0)
    private val resourceRequestsDataClassArrayList = ArrayList<RequestDataClass>()
    private var blockedRequests = 0
    private var easyListBlockedRequests = 0
    private var easyPrivacyBlockedRequests = 0
    private var fanboysAnnoyanceListBlockedRequests = 0
    private var ultraListBlockedRequests = 0
    private var ultraPrivacyBlockedRequests = 0
    private var thirdPartyBlockedRequests = 0

    // Pointer lock simulation.
    private var currentMouseX = 0f
    private var currentMouseY = 0f

    // Define the game pointer lock tracker.  It is enabled by default so the mCKM functionality works out of the box.
    var gamePointerLockEnabled = true

    // Define the userscript tracker.  It is disabled by default and enabled from the settings.
    var userscriptsEnabled = false

    // Create the JS bridge used by the Pointer Lock simulation.
    val gameJsBridge = GameJsBridge(this)

    // Create the JS bridge used by the userscript GM_* API.
    val userscriptJsBridge = UserscriptJsBridge(this)

    // Create the JS bridge used by the Via-style homepage.
    val homepageJsBridge = HomepageJsBridge(this)

    // Set the callback used by the homepage to open links in a new tab.
    // If this is null, the homepage will load the URL in the current WebView instead.
    var onOpenInNewTab: ((String) -> Unit)? = null

    init {
        // Enable nested scrolling by default.
        nestedScrollingChildHelper.isNestedScrollingEnabled = true

        // Initialize the favorite icon.
        resetFavoriteIcon()

        // Register the JS bridge for the Pointer Lock simulation.
        addJavascriptInterface(gameJsBridge, GAME_JS_BRIDGE_OBJECT_NAME)

        // Register the JS bridge for the userscript GM_* API.
        addJavascriptInterface(userscriptJsBridge, USERSCRIPT_JS_BRIDGE_OBJECT_NAME)

        // Register the JS bridge for the Via-style homepage.
        addJavascriptInterface(homepageJsBridge, HOMEPAGE_JS_BRIDGE_OBJECT_NAME)
    }

    // Favorite or default icon.
    fun resetFavoriteIcon() {
        // Store the default icon bitmap.
        favoriteIcon = MainWebViewActivity.defaultFavoriteIconBitmap

        // Set the favorite icon height to be 0.  This way any favorite icons presented by the website will overwrite it.
        favoriteIconHeight = 0
    }

    fun setFavoriteIcon(icon: Bitmap) {
        // Store the current favorite icon height.
        favoriteIconHeight = icon.height

        // Scale the favorite icon bitmap down if it is larger than 128 in either direction.  Filtering uses bilinear interpolation.
        favoriteIcon = if (icon.height > 128 || icon.width > 128)  // Scale the icon before storing it.
            icon.scale(128, 128)
        else  // Store the icon as presented.
            icon
    }

    fun getFavoriteIcon(): Bitmap {
        // Return the favorite icon.  This is the only way to return a non-nullable variable while retaining the custom initialization and setter functions above.
        return favoriteIcon
    }

    fun getFavoriteIconHeight(): Int {
        // Return the favorite icon height.
        return favoriteIconHeight
    }

    // Reset the handlers.
    fun resetSslErrorHandler() {
        // Reset the current SSL error handler.
        sslErrorHandler = null
    }

    fun resetHttpAuthHandler() {
        // Reset the current HTTP authentication handler.
        httpAuthHandler = null
    }


    // Pinned SSL certificates.
    fun hasPinnedSslCertificate(): Boolean {
        // Return the status of the pinned SSL certificate.
        return hasPinnedSslCertificate
    }

    fun setPinnedSslCertificate(issuedToCName: String, issuedToOName: String, issuedToUName: String, issuedByCName: String, issuedByOName: String, issuedByUName: String, startDate: Date, endDate: Date) {
        // Store the pinned SSL certificate information.
        pinnedSslIssuedToCName = issuedToCName
        pinnedSslIssuedToOName = issuedToOName
        pinnedSslIssuedToUName = issuedToUName
        pinnedSslIssuedByCName = issuedByCName
        pinnedSslIssuedByOName = issuedByOName
        pinnedSslIssuedByUName = issuedByUName
        pinnedSslStartDate = startDate
        pinnedSslEndDate = endDate

        // Set the pinned SSL certificate tracker.
        hasPinnedSslCertificate = true
    }

    fun getPinnedSslCertificate(): Pair<Array<String>, Array<Date>> {
        // Create the SSL certificate string array.
        val sslCertificateStringArray = arrayOf(pinnedSslIssuedToCName, pinnedSslIssuedToOName, pinnedSslIssuedToUName, pinnedSslIssuedByCName, pinnedSslIssuedByOName, pinnedSslIssuedByUName)

        // Create the SSL certificate date array.
        val sslCertificateDateArray = arrayOf(pinnedSslStartDate, pinnedSslEndDate)

        // Return the pinned SSL certificate pair.
        return Pair(sslCertificateStringArray, sslCertificateDateArray)
    }

    fun clearPinnedSslCertificate() {
        // Clear the pinned SSL certificate.
        pinnedSslIssuedToCName = ""
        pinnedSslIssuedToOName = ""
        pinnedSslIssuedToUName = ""
        pinnedSslIssuedByCName = ""
        pinnedSslIssuedByOName = ""
        pinnedSslIssuedByUName = ""
        pinnedSslStartDate = Date(0)
        pinnedSslEndDate = Date(0)

        // Clear the pinned SSL certificate tracker.
        hasPinnedSslCertificate = false
    }


    // Resource requests.
    fun addResourceRequest(resourceRequestDataClass: RequestDataClass) {
        // Add the resource request to the list.
        resourceRequestsDataClassArrayList.add(resourceRequestDataClass)
    }

    fun getResourceRequestsDataClassList(): ArrayList<RequestDataClass> {
        // Return the list of resource requests as an array list.
        return resourceRequestsDataClassArrayList
    }

    fun clearResourceRequestsDataClassList() {
        // Clear the resource requests.
        resourceRequestsDataClassArrayList.clear()
    }


    // Resource request counters.
    fun incrementRequestsCount(filterList: Int) {
        // Increment the count of the indicated filter list.
        when (filterList) {
            BLOCKED_REQUESTS -> blockedRequests++
            ULTRAPRIVACY -> ultraPrivacyBlockedRequests++
            ULTRALIST -> ultraListBlockedRequests++
            EASYLIST -> easyListBlockedRequests++
            EASYPRIVACY -> easyPrivacyBlockedRequests++
            FANBOYS_ANNOYANCE_LIST -> fanboysAnnoyanceListBlockedRequests++
            THIRD_PARTY_REQUESTS -> thirdPartyBlockedRequests++
        }
    }

    fun getRequestsCount(filterList: Int): Int {
        // Return the count of the indicated filter list.
        return when (filterList) {
            BLOCKED_REQUESTS -> blockedRequests
            ULTRAPRIVACY -> ultraPrivacyBlockedRequests
            ULTRALIST -> ultraListBlockedRequests
            EASYLIST -> easyListBlockedRequests
            EASYPRIVACY -> easyPrivacyBlockedRequests
            FANBOYS_ANNOYANCE_LIST -> fanboysAnnoyanceListBlockedRequests
            THIRD_PARTY_REQUESTS -> thirdPartyBlockedRequests
            else -> 0 // Return 0.  This should never be called, but it is required by the return when statement.
        }
    }

    fun resetRequestsCounters() {
        // Reset all the resource request counters.
        blockedRequests = 0
        ultraPrivacyBlockedRequests = 0
        ultraListBlockedRequests = 0
        easyListBlockedRequests = 0
        easyPrivacyBlockedRequests = 0
        fanboysAnnoyanceListBlockedRequests = 0
        thirdPartyBlockedRequests = 0
    }


    // Publicly expose the scroll ranges.
    fun getHorizontalScrollRange(): Int {
        // Return the horizontal scroll range.
        return computeHorizontalScrollRange()
    }

    fun getVerticalScrollRange(): Int {
        // Return the vertical scroll range.
        return computeVerticalScrollRange()
    }

    override fun onOverScrolled(scrollX: Int, scrollY: Int, clampedX: Boolean, clampedY: Boolean) {
        // Run the default commands.
        super.onOverScrolled(scrollX, scrollY, clampedX, clampedY)

        // Display the bottom app bar if it has been hidden and the WebView was over-scrolled at the top of the screen.
        if ((MainWebViewActivity.appBarLayout.translationY != 0f) && (scrollY == 0) && clampedY) {
            // Animate the bottom app bar onto the screen.
            val objectAnimator = ObjectAnimator.ofFloat(MainWebViewActivity.appBarLayout, "translationY", 0f)

            // Make it so.
            objectAnimator.start()
        }
    }

    // Handle touches.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(motionEvent: MotionEvent): Boolean {
        // Run the commands for the given motion event action.
        when (motionEvent.action) {
            MotionEvent.ACTION_DOWN -> {
                // Start nested scrolling along the vertical axis.  `ViewCompat` must be used until the minimum API >= 21.
                startNestedScroll(ViewCompat.SCROLL_AXIS_VERTICAL)

                // Save the current Y position.  Action down will not be called again until a new motion starts.
                previousYPosition = motionEvent.y.toInt()
            }
            MotionEvent.ACTION_MOVE -> {
                // Get the current Y position.
                val currentYMotionPosition = motionEvent.y.toInt()

                // Calculate the pre-scroll delta Y.
                val preScrollDeltaY = previousYPosition - currentYMotionPosition

                // Initialize a variable to track how much of the scroll is consumed.
                val consumedScroll = IntArray(2)

                // Initialize a variable to track the offset in the window.
                val offsetInWindow = IntArray(2)

                // Get the WebView Y position.
                val webViewYPosition = scrollY

                // Set the scroll delta Y to initially be the same as the pre-scroll delta Y.
                var scrollDeltaY = preScrollDeltaY

                // Dispatch the nested pre-school.  This scrolls the app bar if it needs it.  `offsetInWindow` will be returned with an updated value.
                if (dispatchNestedPreScroll(0, preScrollDeltaY, consumedScroll, offsetInWindow)) {
                    // Update the scroll delta Y if some of it was consumed.
                    scrollDeltaY = preScrollDeltaY - consumedScroll[1]
                }

                // Check to see if the WebView is at the top and the scroll action is downward.
                if (webViewYPosition == 0 && scrollDeltaY < 0) {  // Swipe to refresh is being engaged.
                    // Stop the nested scroll so that swipe to refresh has complete control.  This way releasing the scroll to refresh circle doesn't scroll the WebView at the same time.
                    stopNestedScroll()
                } else {  // Swipe to refresh is not being engaged.
                    // Start the nested scroll so that the app bar can scroll off the screen.
                    startNestedScroll(ViewCompat.SCROLL_AXIS_VERTICAL)

                    // Dispatch the nested scroll.  This scrolls the WebView.  The delta Y unconsumed normally controls the swipe refresh layout, but that is handled with the `if` statement above.
                    dispatchNestedScroll(0, scrollDeltaY, 0, 0, offsetInWindow)

                    // Store the current Y position for use in the next action move.
                    previousYPosition -= scrollDeltaY
                }
            }
            else -> stopNestedScroll()  // Stop nested scrolling.
        }

        // Perform a click.  This is required by the Android accessibility guidelines.
        performClick()

        // Run the default commands and return the result.
        return super.onTouchEvent(motionEvent)
    }


    // Track the mouse location when the pointer is not captured.  This is used to restore the position of click events during pointer capture.
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        // Store the mouse location when the pointer is not captured.
        if (((event.source and InputDevice.SOURCE_MOUSE) != 0) && !hasPointerCapture()) {
            currentMouseX = event.x
            currentMouseY = event.y
        }

        // Run the default commands and return the result.
        return super.dispatchGenericMotionEvent(event)
    }

    // Forward captured mouse movement to the web page as Pointer Lock movement events.
    override fun dispatchCapturedPointerEvent(event: MotionEvent): Boolean {
        // Only process the captured pointer events when the Pointer Lock simulation is enabled.
        if (hasPointerCapture() && gamePointerLockEnabled) {
            // Check the action type.
            if ((event.actionMasked == MotionEvent.ACTION_MOVE) || (event.actionMasked == MotionEvent.ACTION_HOVER_MOVE)) {  // The pointer moved.
                // Convert the movement to integers.
                val movementX = event.x.toInt()
                val movementY = event.y.toInt()

                // Build the movement script.
                val movementScript = String.format(Locale.ENGLISH, "window.EVAL_MOVEMENT_CB(%d,%d)", movementX, movementY)

                // Inject the movement into the web page.
                evaluateJavascript(movementScript, null)

                // Consume the event.
                return true
            } else {  // The event is not a movement event.
                // Set the event source to be a mouse so the web page receives a click.
                event.source = InputDevice.SOURCE_MOUSE

                // Restore the last known mouse location.
                event.setLocation(currentMouseX, currentMouseY)
            }
        }

        // Run the default commands and return the result.
        return super.dispatchCapturedPointerEvent(event)
    }

    // Notify the web page when the pointer capture state changes.
    override fun onPointerCaptureChange(hasCapture: Boolean) {
        // Run the default commands.
        super.onPointerCaptureChange(hasCapture)

        // Only notify the web page when the Pointer Lock simulation is enabled.
        if (gamePointerLockEnabled) {
            // Build the pointer lock change script.
            val changeScript = String.format("window.POINTER_LOCK_CHANGE_CB(%s, %s)", hasCapture, JSONObject.quote(gameJsBridge.getLastLockElementId()))

            // Inject the change notification into the web page.
            evaluateJavascript(changeScript, null)
        }
    }

    // Inject the scripts required by the Pointer Lock simulation into the web page.
    fun injectGamePointerLockScripts() {
        // Only inject the scripts when the Pointer Lock simulation is enabled.
        if (!gamePointerLockEnabled) {
            return
        }

        // Inject the enhancement and bridge scripts.  `enhancePC.js` removes touch event traces so that the web page detects a pure PC device.  `inject.js` reimplements the Pointer Lock API on top of the JS bridge.
        for (assetName in arrayOf("enhancePC.js", "inject.js")) {
            // Load the script from the assets.
            val script = loadAsset(assetName)

            // Inject the script if it was loaded successfully.
            script?.let { evaluateJavascript(it, null) }
        }
    }

    // Load an asset file as a string.
    private fun loadAsset(fileName: String): String? {
        // Try to load the asset.
        return try {
            context.assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (_: IOException) {
            // Return null if the asset could not be loaded.
            null
        }
    }

    // Inject the matching userscripts into the web page.  `atDocumentStart` selects the scripts with the matching `@run-at` value.
    fun injectUserscripts(url: String, atDocumentStart: Boolean) {
        // Only inject the scripts when the userscript support is enabled.
        if (!userscriptsEnabled) {
            return
        }

        // Load the matching scripts.
        val userscriptManager = UserscriptManager(context)
        val matchingScripts = userscriptManager.listUserscripts().filter { script ->
            // Only select enabled scripts with the correct `@run-at` value that match the current URL.
            script.enabled &&
                (if (atDocumentStart) script.runAt == UserscriptRunAt.DOCUMENT_START else script.runAt != UserscriptRunAt.DOCUMENT_START) &&
                UserscriptMatcher.shouldRun(script, url)
        }

        // Inject each matching script.
        matchingScripts.forEach { script ->
            // Load the script content.
            val content = userscriptManager.loadContent(script.fileName) ?: return@forEach

            // Build the wrapped script and inject it.
            evaluateJavascript(buildUserscriptWrapper(script, content), null)
        }
    }

    // Build the wrapped userscript that provides the GM_* API and executes the script body.
    private fun buildUserscriptWrapper(userscript: Userscript, content: String): String {
        // Encode the script body as base64 so it can be injected without escaping issues.
        val encodedBody = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        // Build the wrapper script.
        return """
            (function() {
                var scriptId = ${org.json.JSONObject.quote(userscript.getScriptId())};

                function gmSetValue(key, value) {
                    __userscriptBridge.setValue(scriptId, String(key), String(value));
                }

                function gmGetValue(key, defaultValue) {
                    var value = __userscriptBridge.getValue(scriptId, String(key));
                    return (value === null || value === undefined) ? defaultValue : value;
                }

                function gmDeleteValue(key) {
                    __userscriptBridge.deleteValue(scriptId, String(key));
                }

                function gmXmlhttpRequest(details) {
                    var requestId = "gm" + Date.now() + Math.floor(Math.random() * 1000000);
                    var handlers = {};
                    ["onload", "onerror", "ontimeout", "onabort"].forEach(function(name) {
                        if (typeof details[name] === "function") {
                            handlers[name] = details[name];
                        }
                    });
                    window.__GM_CALLBACKS = window.__GM_CALLBACKS || {};
                    window.__GM_CALLBACKS[requestId] = handlers;
                    var payload = {
                        url: details.url,
                        method: details.method || "GET",
                        headers: details.headers || {},
                        data: details.data || "",
                        timeout: details.timeout || 30000
                    };
                    __userscriptBridge.gmXmlhttpRequest(requestId, scriptId, JSON.stringify(payload));
                }

                window.__GM_REQUEST_CALLBACK = window.__GM_REQUEST_CALLBACK || function(requestId, event, status, statusText, responseText, responseHeaders) {
                    var handlers = window.__GM_CALLBACKS && window.__GM_CALLBACKS[requestId];
                    if (!handlers) {
                        return;
                    }
                    if (event === "onload") {
                        if (handlers.onload) {
                            handlers.onload({
                                status: status,
                                statusText: statusText,
                                responseText: responseText,
                                responseHeaders: responseHeaders,
                                readyState: 4,
                                responseHeadersObject: (function() {
                                    try {
                                        return JSON.parse(responseHeaders);
                                    } catch (e) {
                                        return {};
                                    }
                                })()
                            });
                        }
                    } else if (handlers.onerror) {
                        handlers.onerror({
                            status: status,
                            statusText: statusText,
                            readyState: 0
                        });
                    }
                    delete window.__GM_CALLBACKS[requestId];
                };

                window.GM_setValue = gmSetValue;
                window.GM_getValue = gmGetValue;
                window.GM_deleteValue = gmDeleteValue;
                window.GM_xmlhttpRequest = gmXmlhttpRequest;
                window.GM_log = function(message) { console.log("Userscript log: " + message); };
                window.unsafeWindow = window;
                window.GM = {
                    setValue: gmSetValue,
                    getValue: gmGetValue,
                    deleteValue: gmDeleteValue,
                    xmlhttpRequest: gmXmlhttpRequest,
                    log: function(message) { console.log("Userscript log: " + message); }
                };

                try {
                    var encoded = ${org.json.JSONObject.quote(encodedBody)};
                    var binary = atob(encoded);
                    var bytes = new Uint8Array(binary.length);
                    for (var i = 0; i < binary.length; i++) {
                        bytes[i] = binary.charCodeAt(i);
                    }
                    var scriptSource = new TextDecoder("utf-8").decode(bytes);
                    new Function(scriptSource)();
                } catch (e) {
                    console.error("Userscript error: " + e.message);
                }
            })();
        """.trimIndent()
    }


    // Save the state.
    fun saveNestedScrollWebViewState(): Bundle {
        // Create a saved state bundle.
        val savedState = Bundle()

        // Populate the saved state bundle.
        savedState.putBoolean(ACCEPT_COOKIES, acceptCookies)
        savedState.putBoolean(BLOCK_ALL_THIRD_PARTY_REQUESTS, blockAllThirdPartyRequests)
        savedState.putString(CURRENT_DOMAIN_NAME, currentDomainName)
        savedState.putString(CURRENT_URL, currentUrl)
        savedState.putBoolean(DOM_STORAGE_ENABLED, this.settings.domStorageEnabled)
        savedState.putBoolean(DOMAIN_SETTINGS_APPLIED, domainSettingsApplied)
        savedState.putInt(DOMAIN_SETTINGS_DATABASE_ID, domainSettingsDatabaseId)
        savedState.putBoolean(DISPLAY_IMAGES, settings.loadsImagesAutomatically)
        savedState.putBoolean(EASYLIST_ENABLED, easyListEnabled)
        savedState.putBoolean(EASYPRIVACY_ENABLED, easyPrivacyEnabled)
        savedState.putBoolean(FANBOYS_ANNOYANCE_LIST_ENABLED, fanboysAnnoyanceListEnabled)
        savedState.putInt(FONT_SIZE, this.settings.textZoom)
        savedState.putBoolean(HAS_PINNED_SSL_CERTIFICATE, hasPinnedSslCertificate)
        savedState.putBoolean(IGNORE_PINNED_DOMAIN_INFORMATION, ignorePinnedDomainInformation)
        savedState.putBoolean(JAVASCRIPT_ENABLED, this.settings.javaScriptEnabled)
        savedState.putString(PINNED_IP_ADDRESSES, pinnedIpAddresses)
        savedState.putLong(PINNED_SSL_END_DATE, pinnedSslEndDate.time)
        savedState.putString(PINNED_SSL_ISSUED_BY_CNAME, pinnedSslIssuedByCName)
        savedState.putString(PINNED_SSL_ISSUED_BY_ONAME, pinnedSslIssuedByOName)
        savedState.putString(PINNED_SSL_ISSUED_BY_UNAME, pinnedSslIssuedByUName)
        savedState.putString(PINNED_SSL_ISSUED_TO_CNAME, pinnedSslIssuedToCName)
        savedState.putString(PINNED_SSL_ISSUED_TO_ONAME, pinnedSslIssuedToOName)
        savedState.putString(PINNED_SSL_ISSUED_TO_UNAME, pinnedSslIssuedToUName)
        savedState.putLong(PINNED_SSL_START_DATE, pinnedSslStartDate.time)
        savedState.putBoolean(SWIPE_TO_REFRESH, swipeToRefresh)
        savedState.putBoolean(ULTRALIST_ENABLED, ultraListEnabled)
        savedState.putBoolean(ULTRAPRIVACY_ENABLED, ultraPrivacyEnabled)
        savedState.putString(USER_AGENT, this.settings.userAgentString)
        savedState.putBoolean(WIDE_VIEWPORT, this.settings.useWideViewPort)

        // Return the saved state bundle.
        return savedState
    }

    // Restore the state.
    fun restoreNestedScrollWebViewState(savedState: Bundle) {
        // Restore the class variables.
        acceptCookies = savedState.getBoolean(ACCEPT_COOKIES)
        blockAllThirdPartyRequests = savedState.getBoolean(BLOCK_ALL_THIRD_PARTY_REQUESTS)
        currentDomainName = savedState.getString(CURRENT_DOMAIN_NAME)!!
        currentUrl = savedState.getString(CURRENT_URL)!!
        this.settings.domStorageEnabled = savedState.getBoolean(DOM_STORAGE_ENABLED)
        domainSettingsApplied = savedState.getBoolean(DOMAIN_SETTINGS_APPLIED)
        domainSettingsDatabaseId = savedState.getInt(DOMAIN_SETTINGS_DATABASE_ID)
        settings.loadsImagesAutomatically = savedState.getBoolean(DISPLAY_IMAGES)
        easyListEnabled = savedState.getBoolean(EASYLIST_ENABLED)
        easyPrivacyEnabled = savedState.getBoolean(EASYPRIVACY_ENABLED)
        fanboysAnnoyanceListEnabled = savedState.getBoolean(FANBOYS_ANNOYANCE_LIST_ENABLED)
        this.settings.textZoom = savedState.getInt(FONT_SIZE)
        hasPinnedSslCertificate = savedState.getBoolean(HAS_PINNED_SSL_CERTIFICATE)
        ignorePinnedDomainInformation = savedState.getBoolean(IGNORE_PINNED_DOMAIN_INFORMATION)
        this.settings.javaScriptEnabled = savedState.getBoolean(JAVASCRIPT_ENABLED)
        pinnedIpAddresses = savedState.getString(PINNED_IP_ADDRESSES)!!
        pinnedSslEndDate = Date(savedState.getLong(PINNED_SSL_END_DATE))
        pinnedSslIssuedByCName = savedState.getString(PINNED_SSL_ISSUED_BY_CNAME)!!
        pinnedSslIssuedByOName = savedState.getString(PINNED_SSL_ISSUED_BY_ONAME)!!
        pinnedSslIssuedByUName = savedState.getString(PINNED_SSL_ISSUED_BY_UNAME)!!
        pinnedSslIssuedToCName = savedState.getString(PINNED_SSL_ISSUED_TO_CNAME)!!
        pinnedSslIssuedToOName = savedState.getString(PINNED_SSL_ISSUED_TO_ONAME)!!
        pinnedSslIssuedToUName = savedState.getString(PINNED_SSL_ISSUED_TO_UNAME)!!
        pinnedSslStartDate = Date(savedState.getLong(PINNED_SSL_START_DATE))
        swipeToRefresh = savedState.getBoolean(SWIPE_TO_REFRESH)
        ultraListEnabled = savedState.getBoolean(ULTRALIST_ENABLED)
        ultraPrivacyEnabled = savedState.getBoolean(ULTRAPRIVACY_ENABLED)
        this.settings.userAgentString = savedState.getString(USER_AGENT)
        this.settings.useWideViewPort = savedState.getBoolean(WIDE_VIEWPORT)
    }


    // Method from NestedScrollingChild.
    override fun setNestedScrollingEnabled(status: Boolean) {
        // Set the status of the nested scrolling.
        nestedScrollingChildHelper.isNestedScrollingEnabled = status
    }

    // Method from NestedScrollingChild.
    override fun isNestedScrollingEnabled(): Boolean {
        // Return the status of nested scrolling.
        return nestedScrollingChildHelper.isNestedScrollingEnabled
    }

    // Method from NestedScrollingChild.
    override fun startNestedScroll(axes: Int): Boolean {
        // Start a nested scroll along the indicated axes.
        return nestedScrollingChildHelper.startNestedScroll(axes)
    }

    // Method from NestedScrollingChild2.
    override fun startNestedScroll(axes: Int, type: Int): Boolean {
        // Start a nested scroll along the indicated axes for the given type of input which caused the scroll event.
        return nestedScrollingChildHelper.startNestedScroll(axes, type)
    }

    // Method from NestedScrollingChild.
    override fun stopNestedScroll() {
        // Stop the nested scroll.
        nestedScrollingChildHelper.stopNestedScroll()
    }

    // Method from NestedScrollingChild2.
    override fun stopNestedScroll(type: Int) {
        // Stop the nested scroll of the given type of input which caused the scroll event.
        nestedScrollingChildHelper.stopNestedScroll(type)
    }

    // Method from NestedScrollingChild.
    override fun hasNestedScrollingParent(): Boolean {
        // Return the status of the nested scrolling parent.
        return nestedScrollingChildHelper.hasNestedScrollingParent()
    }

    // Method from NestedScrollingChild2.
    override fun hasNestedScrollingParent(type: Int): Boolean {
        // return the status of the nested scrolling parent for the given type of input which caused the scroll event.
        return nestedScrollingChildHelper.hasNestedScrollingParent(type)
    }

    // Method from NestedScrollingChild.
    override fun dispatchNestedPreScroll(deltaX: Int, deltaY: Int, consumed: IntArray?, offsetInWindow: IntArray?): Boolean {
        // Dispatch a nested pre-scroll with the specified deltas, which lets a parent consume some of the scroll if desired.
        return nestedScrollingChildHelper.dispatchNestedPreScroll(deltaX, deltaY, consumed, offsetInWindow)
    }

    // Method from NestedScrollingChild2.
    override fun dispatchNestedPreScroll(deltaX: Int, deltaY: Int, consumed: IntArray?, offsetInWindow: IntArray?, type: Int): Boolean {
        // Dispatch a nested pre-scroll with the specified deltas for the given type of input which caused the scroll event, which lets a parent consume some of the scroll if desired.
        return nestedScrollingChildHelper.dispatchNestedPreScroll(deltaX, deltaY, consumed, offsetInWindow, type)
    }

    // Method from NestedScrollingChild.
    override fun dispatchNestedScroll(deltaXConsumed: Int, deltaYConsumed: Int, deltaXUnconsumed: Int, deltaYUnconsumed: Int, offsetInWindow: IntArray?): Boolean {
        // Dispatch a nested scroll with the specified deltas.
        return nestedScrollingChildHelper.dispatchNestedScroll(deltaXConsumed, deltaYConsumed, deltaXUnconsumed, deltaYUnconsumed, offsetInWindow)
    }

    // Method from NestedScrollingChild2.
    override fun dispatchNestedScroll(deltaXConsumed: Int, deltaYConsumed: Int, deltaXUnconsumed: Int, deltaYUnconsumed: Int, offsetInWindow: IntArray?, type: Int): Boolean {
        // Dispatch a nested scroll with the specified deltas for the given type of input which caused the scroll event.
        return nestedScrollingChildHelper.dispatchNestedScroll(deltaXConsumed, deltaYConsumed, deltaXUnconsumed, deltaYUnconsumed, offsetInWindow, type)
    }

    // Method from NestedScrollingChild.
    override fun dispatchNestedPreFling(velocityX: Float, velocityY: Float): Boolean {
        // Dispatch a nested pre-fling with the specified velocity, which lets a parent consume the fling if desired.
        return nestedScrollingChildHelper.dispatchNestedPreFling(velocityX, velocityY)
    }

    // Method from NestedScrollingChild.
    override fun dispatchNestedFling(velocityX: Float, velocityY: Float, consumed: Boolean): Boolean {
        // Dispatch a nested fling with the specified velocity.
        return nestedScrollingChildHelper.dispatchNestedFling(velocityX, velocityY, consumed)
    }
}
