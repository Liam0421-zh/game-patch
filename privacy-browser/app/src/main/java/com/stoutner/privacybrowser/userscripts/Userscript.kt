/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * Data class describing a single userscript (Tampermonkey-style).
 */

package com.stoutner.privacybrowser.userscripts

// Define the `@run-at` values.
enum class UserscriptRunAt(val value: String) {
    DOCUMENT_START("document-start"),
    DOCUMENT_END("document-end"),
    DOCUMENT_IDLE("document-idle"),
    CONTEXT_MENU("context-menu"),
    NONE("none")
}

// Define the `@grant` API names.
object UserscriptGrant {
    const val GM_SET_VALUE = "GM_setValue"
    const val GM_GET_VALUE = "GM_getValue"
    const val GM_DELETE_VALUE = "GM_deleteValue"
    const val GM_XMLHTTPREQUEST = "GM_xmlhttpRequest"
    const val GM_LOG = "GM_log"
    const val UNSAFE_WINDOW = "unsafeWindow"
}

// Describe a userscript.
data class Userscript(
    val fileName: String,
    val name: String,
    val namespace: String,
    val version: String,
    val description: String,
    val matchPatterns: List<String>,
    val includePatterns: List<String>,
    val excludePatterns: List<String>,
    val runAt: UserscriptRunAt,
    val grantedApis: List<String>,
    val enabled: Boolean,
    val body: String
) {

    // Return the unique script ID used to isolate GM storage.
    fun getScriptId(): String = "$namespace|$name"
}
