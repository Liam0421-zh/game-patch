/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * Matches a URL against the `@match`, `@include`, and `@exclude` patterns of a userscript.
 */

package com.stoutner.privacybrowser.userscripts

object UserscriptMatcher {

    // Check if a userscript should run on the given URL.
    fun shouldRun(userscript: Userscript, url: String): Boolean {
        // Do not run on non-HTTP URLs.
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return false
        }

        // Apply the exclude patterns first.
        if (userscript.excludePatterns.any { patternMatches(it, url) }) {
            return false
        }

        // Match against the include patterns, if any are present.
        if (userscript.includePatterns.isNotEmpty()) {
            return userscript.includePatterns.any { patternMatches(it, url) }
        }

        // Match against the match patterns (which always have a default).
        return userscript.matchPatterns.any { patternMatches(it, url) }
    }

    // Check if a single pattern matches the URL.
    fun patternMatches(pattern: String, url: String): Boolean {
        // Regex patterns use a partial match while URL patterns use a full match.
        if (pattern.startsWith("/") && pattern.endsWith("/") && pattern.length > 2) {
            return patternToRegex(pattern).find(url) != null
        }

        // Match the full URL.
        return patternToRegex(pattern).matches(url)
    }

    // Convert a `@match`/`@include` pattern to a regex.
    fun patternToRegex(pattern: String): Regex {
        // Handle regex patterns of the form `/regex/`.
        if (pattern.startsWith("/") && pattern.endsWith("/") && pattern.length > 2) {
            return try {
                Regex(pattern.substring(1, pattern.length - 1))
            } catch (_: IllegalArgumentException) {
                Regex(".*")
            }
        }

        // Convert a URL pattern.
        return urlPatternToRegex(pattern)
    }

    // Convert a URL pattern with wildcards to a regex.
    private fun urlPatternToRegex(pattern: String): Regex {
        // Split the pattern into scheme, host, and path.
        val schemeIndex = pattern.indexOf("://")
        val scheme = if (schemeIndex >= 0) pattern.substring(0, schemeIndex) else "*"
        val rest = if (schemeIndex >= 0) pattern.substring(schemeIndex + 3) else pattern
        val firstSlash = rest.indexOf('/')
        val host = if (firstSlash >= 0) rest.substring(0, firstSlash) else rest
        val path = if (firstSlash >= 0) rest.substring(firstSlash) else "/*"

        // Convert the scheme.
        val schemeRegex = when (scheme) {
            "*" -> "https?"
            else -> escapeForRegex(scheme)
        }

        // Convert the host.
        val hostRegex = buildHostRegex(host)

        // Convert the path.
        val pathRegex = wildcardToRegex(path)

        // Build the full regex.
        return Regex("^$schemeRegex://$hostRegex$pathRegex")
    }

    // Build a regex for the host portion of a pattern.
    private fun buildHostRegex(host: String): String {
        return when {
            host == "*" -> "[^/]+"
            host.startsWith("*.") -> "(?:[^/]*\\.)?${escapeForRegex(host.substring(2))}"
            host.contains("*") -> {
                // Replace the wildcard inside the host with a broad match.
                host.split(".").joinToString("\\.") { part ->
                    if (part == "*") "(?:[^/]+)?" else escapeForRegex(part)
                }
            }
            else -> escapeForRegex(host)
        }
    }

    // Convert a path pattern to a regex, escaping everything except the wildcards.
    private fun wildcardToRegex(path: String): String {
        // Build the regex string.
        val regexBuilder = StringBuilder()

        // Process each character.
        path.forEach { character ->
            when (character) {
                '*' -> regexBuilder.append(".*")
                else -> regexBuilder.append(Regex.escape(character.toString()))
            }
        }

        // Return the regex string.
        return regexBuilder.toString()
    }

    // Escape a string for use in a regex.
    private fun escapeForRegex(input: String): String {
        return Regex.escape(input)
    }
}
