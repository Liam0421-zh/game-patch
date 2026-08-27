/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * JS bridge that powers the Via-style homepage (search + bookmark shortcuts).
 */

package com.stoutner.privacybrowser.views

import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView

import androidx.preference.PreferenceManager

import com.stoutner.privacybrowser.R
import com.stoutner.privacybrowser.helpers.BookmarksDatabaseHelper
import com.stoutner.privacybrowser.helpers.BOOKMARK_NAME
import com.stoutner.privacybrowser.helpers.BOOKMARK_URL
import com.stoutner.privacybrowser.helpers.FAVORITE_ICON
import com.stoutner.privacybrowser.helpers.IS_FOLDER

import org.json.JSONArray
import org.json.JSONObject

import java.net.URLEncoder

// Define the JavaScript object name exposed to the web page.
const val HOMEPAGE_JS_BRIDGE_OBJECT_NAME = "HomepageBridge"

// Define the maximum number of bookmarks returned to the homepage.
private const val MAX_BOOKMARKS = 30

// Define the maximum favorite icon size returned to the homepage (bytes).
// Larger icons are skipped so that the base64 encoding does not block the JS thread.
private const val MAX_FAVORITE_ICON_SIZE = 20000

class HomepageJsBridge(private val webView: NestedScrollWebView) {

    @JavascriptInterface
    fun getBookmarks(): String {
        // Load the top-level bookmarks.
        val bookmarksDatabaseHelper = BookmarksDatabaseHelper(webView.context)
        val bookmarksCursor = bookmarksDatabaseHelper.getBookmarksByDisplayOrder(0L)

        // Build the JSON array.
        val bookmarksJsonArray = JSONArray()
        var bookmarkCount = 0

        // Process each bookmark.
        while (bookmarksCursor.moveToNext() && (bookmarkCount < MAX_BOOKMARKS)) {
            // Skip folders.
            if (bookmarksCursor.getInt(bookmarksCursor.getColumnIndexOrThrow(IS_FOLDER)) == 1) {
                continue
            }

            // Get the bookmark information.
            val bookmarkName = bookmarksCursor.getString(bookmarksCursor.getColumnIndexOrThrow(BOOKMARK_NAME))
            val bookmarkUrl = bookmarksCursor.getString(bookmarksCursor.getColumnIndexOrThrow(BOOKMARK_URL))

            // Encode the favorite icon as base64 if it is small enough.
            val favoriteIconBlob = bookmarksCursor.getBlob(bookmarksCursor.getColumnIndexOrThrow(FAVORITE_ICON))
            val favoriteIconBase64 = if ((favoriteIconBlob != null) && favoriteIconBlob.isNotEmpty() && (favoriteIconBlob.size <= MAX_FAVORITE_ICON_SIZE))
                Base64.encodeToString(favoriteIconBlob, Base64.NO_WRAP)
            else
                ""

            // Build the bookmark JSON object.
            val bookmarkJsonObject = JSONObject()
            bookmarkJsonObject.put("name", bookmarkName)
            bookmarkJsonObject.put("url", bookmarkUrl)
            bookmarkJsonObject.put("icon", favoriteIconBase64)

            // Add the bookmark to the array.
            bookmarksJsonArray.put(bookmarkJsonObject)

            // Increment the bookmark count.
            bookmarkCount++
        }

        // Close the cursor.
        bookmarksCursor.close()

        // Return the bookmarks JSON.
        return bookmarksJsonArray.toString()
    }

    @JavascriptInterface
    fun search(query: String) {
        // Do nothing if the query is empty.
        if (query.isEmpty()) {
            return
        }

        // Get the shared preferences.
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(webView.context)

        // Get the search string.
        val searchString = sharedPreferences.getString(webView.context.getString(R.string.search_key), webView.context.getString(R.string.search_default_value))!!

        // Build the search URL.
        val searchUrl = if (searchString == webView.context.getString(R.string.custom_url_item))
            sharedPreferences.getString(webView.context.getString(R.string.search_custom_url_key), "")!!
        else
            searchString

        // Encode the query.
        val encodedQuery = URLEncoder.encode(query, Charsets.UTF_8.name())

        // Build the complete search URL.
        val searchUrlComplete = searchUrl + encodedQuery

        // Open the search results in a new tab, or in the current WebView if no callback is set.
        // This must be run on the main thread.
        webView.post {
            val openInNewTabListener = webView.onOpenInNewTab
            if (openInNewTabListener != null)
                openInNewTabListener(searchUrlComplete)
            else
                webView.loadUrl(searchUrlComplete)
        }
    }

    @JavascriptInterface
    fun openUrl(url: String) {
        // Do nothing if the URL is empty.
        if (url.isEmpty()) {
            return
        }

        // Open the URL in a new tab, or in the current WebView if no callback is set.
        // This must be run on the main thread.
        webView.post {
            val openInNewTabListener = webView.onOpenInNewTab
            if (openInNewTabListener != null)
                openInNewTabListener(url)
            else
                webView.loadUrl(url)
        }
    }
}
