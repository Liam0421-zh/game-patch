/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * Manages the userscripts stored in the application private directory.
 */

package com.stoutner.privacybrowser.userscripts

import android.content.Context
import android.content.SharedPreferences

import java.io.File

// Define the class constants.
private const val USERSCRIPTS_DIRECTORY = "userscripts"
private const val USERSCRIPT_EXTENSION = ".user.js"
private const val ENABLED_PREFERENCE_PREFIX = "userscript_enabled_"

class UserscriptManager(private val context: Context) {

    // Get the shared preferences used to store the enabled status.
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("userscripts", Context.MODE_PRIVATE)

    // Return the userscripts directory.
    private fun getUserscriptsDirectory(): File {
        return File(context.filesDir, USERSCRIPTS_DIRECTORY)
    }

    // Copy the bundled default scripts into the private directory on first run.
    fun ensureDefaultScripts() {
        // Get the userscripts directory.
        val userscriptsDirectory = getUserscriptsDirectory()

        // Create the directory if it does not exist.
        if (!userscriptsDirectory.exists()) {
            userscriptsDirectory.mkdirs()
        }

        // Copy the bundled default scripts if they have not been copied yet.
        if (!sharedPreferences.getBoolean("default_scripts_copied", false)) {
            // List the bundled default scripts.
            val bundledScripts = context.assets.list("userscripts")?.filter { it.endsWith(USERSCRIPT_EXTENSION) } ?: emptyList()

            // Copy each bundled script.
            bundledScripts.forEach { fileName ->
                try {
                    context.assets.open("userscripts/$fileName").use { inputStream ->
                        val outputFile = File(userscriptsDirectory, fileName)
                        outputFile.outputStream().use { outputStream -> inputStream.copyTo(outputStream) }
                    }
                } catch (_: Exception) {
                    // Skip a script if it could not be copied.
                }
            }

            // Mark the default scripts as copied.
            sharedPreferences.edit().putBoolean("default_scripts_copied", true).apply()
        }
    }

    // Return the list of installed userscripts.
    fun listUserscripts(): List<Userscript> {
        // Get the userscripts directory.
        val userscriptsDirectory = getUserscriptsDirectory()

        // Create the directory if it does not exist.
        if (!userscriptsDirectory.exists()) {
            userscriptsDirectory.mkdirs()
        }

        // Load and parse every userscript.
        return userscriptsDirectory.listFiles()?.filter { it.isFile && it.name.endsWith(USERSCRIPT_EXTENSION) }?.mapNotNull { file ->
            try {
                UserscriptParser.parse(file.name, file.readText(), isEnabled(file.name))
            } catch (_: Exception) {
                // Skip a script that cannot be parsed.
                null
            }
        }?.sortedBy { it.name } ?: emptyList()
    }

    // Import a userscript from its raw content.  Returns the parsed script.
    fun importUserscript(content: String): Userscript {
        // Parse the content to get the script metadata.
        val parsedUserscript = UserscriptParser.parse("", content, true)

        // Generate a unique file name.
        var fileName = sanitizeFileName("${parsedUserscript.name}$USERSCRIPT_EXTENSION")
        var file = File(getUserscriptsDirectory(), fileName)

        // Add a suffix if the file name is already in use.
        var suffix = 1
        while (file.exists()) {
            suffix++
            fileName = sanitizeFileName("${parsedUserscript.name}-$suffix$USERSCRIPT_EXTENSION")
            file = File(getUserscriptsDirectory(), fileName)
        }

        // Write the content to the file.
        file.writeText(content)

        // Return the parsed script with the generated file name.
        return parsedUserscript.copy(fileName = fileName)
    }

    // Delete a userscript.
    fun deleteUserscript(fileName: String) {
        // Delete the file.
        val file = File(getUserscriptsDirectory(), fileName)
        if (file.exists()) {
            file.delete()
        }

        // Remove the enabled status preference.
        sharedPreferences.edit().remove(ENABLED_PREFERENCE_PREFIX + fileName).apply()
    }

    // Return the enabled status of a userscript.
    fun isEnabled(fileName: String): Boolean {
        return sharedPreferences.getBoolean(ENABLED_PREFERENCE_PREFIX + fileName, true)
    }

    // Set the enabled status of a userscript.
    fun setEnabled(fileName: String, enabled: Boolean) {
        sharedPreferences.edit().putBoolean(ENABLED_PREFERENCE_PREFIX + fileName, enabled).apply()
    }

    // Return the content of a userscript.
    fun loadContent(fileName: String): String? {
        // Get the file.
        val file = File(getUserscriptsDirectory(), fileName)

        // Return the content if the file exists.
        return if (file.exists()) file.readText() else null
    }

    // Sanitize a file name for use on the filesystem.
    private fun sanitizeFileName(name: String): String {
        // Replace characters that are not safe for file names.
        val sanitized = name.replace(Regex("[^a-zA-Z0-9._\\- ]"), "-").trim()

        // Return the sanitized name or a fallback if it is empty.
        return sanitized.ifEmpty { "userscript" }
    }
}
