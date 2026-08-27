/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * Parses the metadata block of a Tampermonkey-style userscript.
 */

package com.stoutner.privacybrowser.userscripts

// Define the metadata block markers.
private const val USERSCRIPT_BLOCK_START = "==UserScript=="
private const val USERSCRIPT_BLOCK_END = "==/UserScript=="

// Define the default values.
private const val DEFAULT_NAME = "unnamed"
private const val DEFAULT_NAMESPACE = ""
private const val DEFAULT_VERSION = "1.0"
private const val DEFAULT_DESCRIPTION = ""
private const val DEFAULT_MATCH = "https://*/*"

object UserscriptParser {

    // Parse a userscript file content into a `Userscript`.
    fun parse(fileName: String, content: String, enabled: Boolean): Userscript {
        // Split the content into the metadata block and the body.
        val metadataBlock = extractMetadataBlock(content)
        val body = extractBody(content)

        // Parse the metadata keys.
        val metadata = parseMetadata(metadataBlock)

        // Read the values.
        val name = metadata["name"]?.firstOrNull()?.trim()?.ifEmpty { null } ?: DEFAULT_NAME
        val namespace = metadata["namespace"]?.firstOrNull()?.trim() ?: DEFAULT_NAMESPACE
        val version = metadata["version"]?.firstOrNull()?.trim() ?: DEFAULT_VERSION
        val description = metadata["description"]?.firstOrNull()?.trim() ?: DEFAULT_DESCRIPTION
        val matchPatterns = metadata["match"] ?: listOf(DEFAULT_MATCH)
        val includePatterns = metadata["include"] ?: emptyList()
        val excludePatterns = metadata["exclude"] ?: emptyList()
        val runAt = metadata["run-at"]?.firstOrNull()?.trim()?.let { rawValue ->
            UserscriptRunAt.entries.firstOrNull { it.value == rawValue }
        } ?: UserscriptRunAt.DOCUMENT_END
        val grantedApis = metadata["grant"] ?: listOf(UserscriptGrant.UNSAFE_WINDOW)

        // Return the parsed userscript.
        return Userscript(
            fileName = fileName,
            name = name,
            namespace = namespace,
            version = version,
            description = description,
            matchPatterns = matchPatterns,
            includePatterns = includePatterns,
            excludePatterns = excludePatterns,
            runAt = runAt,
            grantedApis = grantedApis,
            enabled = enabled,
            body = body
        )
    }

    // Extract the `==UserScript==` metadata block.
    private fun extractMetadataBlock(content: String): String {
        // Find the start and end markers.
        val startIndex = content.indexOf(USERSCRIPT_BLOCK_START)
        val endIndex = content.indexOf(USERSCRIPT_BLOCK_END, startIndex + USERSCRIPT_BLOCK_START.length)

        // Return the metadata block if both markers were found.
        return if (startIndex >= 0 && endIndex > startIndex) {
            content.substring(startIndex + USERSCRIPT_BLOCK_START.length, endIndex)
        } else {
            ""
        }
    }

    // Extract the script body (everything after the metadata block).
    private fun extractBody(content: String): String {
        // Find the metadata end marker.
        val endIndex = content.indexOf(USERSCRIPT_BLOCK_END)

        // Return the body if the marker was found.
        return if (endIndex >= 0) {
            content.substring(endIndex + USERSCRIPT_BLOCK_END.length)
        } else {
            content
        }
    }

    // Parse the metadata keys into a map of key to value list.
    private fun parseMetadata(metadataBlock: String): Map<String, List<String>> {
        // Initialize the metadata map.
        val metadataMap = mutableMapOf<String, MutableList<String>>()

        // Process each line of the metadata block.
        metadataBlock.lineSequence().forEach { line ->
            // Check if the line contains a metadata key.
            val matchResult = METADATA_LINE_REGEX.find(line)

            // Add the value to the map if the key was found.
            matchResult?.let { result ->
                val key = result.groupValues[1].lowercase()
                val value = result.groupValues[2]

                // Add the value to the map.
                metadataMap.getOrPut(key) { mutableListOf() }.add(value)
            }
        }

        // Return the metadata map.
        return metadataMap
    }

    // Match lines like `// @match https://example.com/*`.
    private val METADATA_LINE_REGEX = Regex("""//\s*@(\S+)\s+(.*)""")
}
