/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2018-2026 Soren Stoutner <soren@stoutner.com>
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

package com.stoutner.privacybrowser.activities

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView

import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.preference.PreferenceManager

import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout

import com.stoutner.privacybrowser.BuildConfig
import com.stoutner.privacybrowser.R
import com.stoutner.privacybrowser.helpers.EXPORT_SUCCESSFUL
import com.stoutner.privacybrowser.helpers.IMPORT_EXPORT_SCHEMA_VERSION
import com.stoutner.privacybrowser.helpers.IMPORT_SUCCESSFUL
import com.stoutner.privacybrowser.helpers.ImportExportBookmarksHelper
import com.stoutner.privacybrowser.helpers.ImportExportDatabaseHelper

import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays

import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

import kotlin.system.exitProcess

// Define the encryption constants.
private const val NO_ENCRYPTION = 0
private const val PASSWORD_ENCRYPTION = 1
private const val OPENPGP_ENCRYPTION = 2

// Define the saved instance state constants.
private const val BOOKMARKS_IMPORT_EXPORT_BUTTON_STRING = "bookmarks_import_export_button_string"
private const val BOOKMARKS_IMPORT_EXPORT_BUTTON_VISIBILITY = "bookmarks_import_export_button_visibility"
private const val BOOKMARKS_URI_LINEARLAYOUT_VISIBILITY = "bookmarks_uri_linearlayout_visibility"
private const val BOOKMARKS_URI_STRING = "booksmarks_uri_string"
private const val ENCRYPTION_PASSWORD_TEXTINPUTLAYOUT_VISIBILITY = "encryption_password_textinputlayout_visibility"
private const val OPEN_KEYCHAIN_IMPORT_INSTRUCTIONS_TEXTVIEW_VISIBILITY = "open_keychian_import_instructions_textview_visibility"
private const val OPEN_KEYCHAIN_REQUIRED_TEXTVIEW_VISIBILITY = "open_keychain_required_textview_visibilty"
private const val SETTINGS_FILE_LOCATION_CARDVIEW_VISIBILITY = "settings_file_location_cardview_visibility"
private const val SETTINGS_IMPORT_EXPORT_BUTTON_TEXT = "settings_import_export_button_text"
private const val SETTINGS_IMPORT_EXPORT_BUTTON_VISIBILITY = "settings_import_export_button_visibility"
private const val SETTINGS_URI_LINEARLAYOUT_VISIBILITY = "settings_uri_linearlayout_visibility"
private const val SETTINGS_URI_STRING = "settings_uri_string"

class ImportExportActivity : AppCompatActivity() {
    // Define the class views.
    private lateinit var bookmarksUriEditText: EditText
    private lateinit var bookmarksImportExportButton: Button
    private lateinit var bookmarksImportRadioButton: RadioButton
    private lateinit var bookmarksUriLinearLayout: LinearLayout
    private lateinit var encryptionPasswordEditText: EditText
    private lateinit var encryptionPasswordTextInputLayout: TextInputLayout
    private lateinit var encryptionSpinner: Spinner
    private lateinit var openKeychainImportInstructionsTextView: TextView
    private lateinit var openKeychainRequiredTextView: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var settingsFileLocationCardView: CardView
    private lateinit var settingsImportExportButton: Button
    private lateinit var settingsImportRadioButton: RadioButton
    private lateinit var settingsUriEditText: EditText
    private lateinit var settingsUriLinearLayout: LinearLayout

    // Define the class variables.
    private lateinit var fileProviderDirectory: File
    private var openKeychainInstalled = false
    private lateinit var temporaryPgpEncryptedImportFile: File
    private lateinit var temporaryPreEncryptedExportFile: File

    // Define the result launchers.  They must be defined before `onCreate()` is run or the app will crash.
    private val settingsBrowseForImportActivityResultLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { fileUri: Uri? ->
        // Only do something if the user didn't press back from the file picker.
        if (fileUri != null) {
            // Convert the URI to a string.
            val fileUriString = fileUri.toString()

            // Set the settings URI text.
            settingsUriEditText.setText(fileUriString)

            // Move the cursor to the end of the URI edit text.
            settingsUriEditText.setSelection(fileUriString.length)
        }
    }

    private val settingsBrowseForExportActivityResultLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { fileUri: Uri? ->
        // Only do something if the user didn't press back from the file picker.
        if (fileUri != null) {
            // Convert the URI to a string.
            val fileUriString = fileUri.toString()

            // Set the settings URI text.
            settingsUriEditText.setText(fileUriString)

            // Move the cursor to the end of the Uri edit text.
            settingsUriEditText.setSelection(fileUriString.length)
        }
    }

    private val bookmarksBrowseForImportActivityResultLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { fileUri: Uri? ->
        // Only do something if the user didn't press back from the file picker.
        if (fileUri != null) {
            // Get the file name string from the URI.
            val fileNameString = fileUri.toString()

            // Set the bookmarks URI text.
            bookmarksUriEditText.setText(fileNameString)

            // Move the cursor to the end of the URI edit text.
            bookmarksUriEditText.setSelection(fileNameString.length)

            // Scroll to the bottom.
            scrollView.post {
                scrollView.scrollY = scrollView.height
            }
        }
    }

    private val bookmarksBrowseForExportActivityResultLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { fileUri: Uri? ->
        // Only do something if the user didn't press back from the file picker.
        if (fileUri != null) {
            // Get the file name string from the URI.
            val fileNameString = fileUri.toString()

            // Set the bookmarks URI text.
            bookmarksUriEditText.setText(fileNameString)

            // Move the cursor to the end of the file name edit text.
            bookmarksUriEditText.setSelection(fileNameString.length)

            // Scroll to the bottom.
            scrollView.post {
                scrollView.scrollY = scrollView.height
            }
        }
    }

    private val openKeychainDecryptActivityResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Delete the temporary PGP encrypted import file.
        if (temporaryPgpEncryptedImportFile.exists())
            temporaryPgpEncryptedImportFile.delete()

        // Delete the file provider directory if it exists.
        if (fileProviderDirectory.exists())
            fileProviderDirectory.delete()
    }

    private val openKeychainEncryptActivityResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Delete the temporary pre-encrypted export file if it exists.
        if (temporaryPreEncryptedExportFile.exists())
            temporaryPreEncryptedExportFile.delete()

        // Delete the file provider directory if it exists.
        if (fileProviderDirectory.exists())
            fileProviderDirectory.delete()
    }

    public override fun onCreate(savedInstanceState: Bundle?) {
        // Get a handle for the shared preferences.
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)

        // Get the preferences.
        val allowScreenshots = sharedPreferences.getBoolean(getString(R.string.allow_screenshots_key), false)
        val bottomAppBar = sharedPreferences.getBoolean(getString(R.string.bottom_app_bar_key), false)

        // Disable screenshots if not allowed.
        if (!allowScreenshots)
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        // Run the default commands.
        super.onCreate(savedInstanceState)

        // Set the content view.
        if (bottomAppBar)
            setContentView(R.layout.import_export_bottom_appbar)
        else
            setContentView(R.layout.import_export_top_appbar)

        // Get a handle for the toolbar.
        val toolbar = findViewById<Toolbar>(R.id.import_export_toolbar)

        // Set the support action bar.
        setSupportActionBar(toolbar)

        // Get a handle for the action bar.
        val actionBar = supportActionBar!!

        // Display the home arrow on the support action bar.
        actionBar.setDisplayHomeAsUpEnabled(true)

        // Find out if OpenKeychain is installed.
        openKeychainInstalled = try {
            // If the safe call (`?.`) is null, the Elvis operator (`?"`) returns the following value instead, which is `false`.
            packageManager.getPackageInfo("org.sufficientlysecure.keychain", 0).versionName?.isNotEmpty() ?: false
        } catch (_: PackageManager.NameNotFoundException) {
            // The package is not installed
            false
        }

        // Get handles for the views.
        scrollView = findViewById(R.id.scrollview)
        encryptionSpinner = findViewById(R.id.encryption_spinner)
        encryptionPasswordTextInputLayout = findViewById(R.id.encryption_password_textinputlayout)
        encryptionPasswordEditText = findViewById(R.id.encryption_password_edittext)
        openKeychainRequiredTextView = findViewById(R.id.openkeychain_required_textview)
        settingsFileLocationCardView = findViewById(R.id.settings_file_location_cardview)
        settingsImportRadioButton = findViewById(R.id.settings_import_radiobutton)
        val settingsExportRadioButton = findViewById<RadioButton>(R.id.settings_export_radiobutton)
        settingsUriLinearLayout = findViewById(R.id.settings_uri_linearlayout)
        settingsUriEditText = findViewById(R.id.settings_uri_edittext)
        val settingsFileNameTextView = findViewById<TextView>(R.id.settings_file_name_textview)
        openKeychainImportInstructionsTextView = findViewById(R.id.openkeychain_import_instructions_textview)
        settingsImportExportButton = findViewById(R.id.settings_import_export_button)
        bookmarksImportRadioButton = findViewById(R.id.bookmarks_import_radiobutton)
        bookmarksUriLinearLayout = findViewById(R.id.bookmarks_uri_linearlayout)
        bookmarksUriEditText = findViewById(R.id.bookmarks_uri_edittext)
        val bookmarksFileNameTextView = findViewById<TextView>(R.id.bookmarks_file_name_textview)
        bookmarksImportExportButton = findViewById(R.id.bookmarks_import_export_button)

        // Create an array adapter for the spinner.
        val encryptionArrayAdapter = ArrayAdapter.createFromResource(this, R.array.encryption_type, R.layout.spinner_item)

        // Set the drop-down view resource on the spinner.
        encryptionArrayAdapter.setDropDownViewResource(R.layout.spinner_dropdown_items)

        // Set the array adapter for the spinner.
        encryptionSpinner.adapter = encryptionArrayAdapter

        // Update the UI when the spinner changes.
        encryptionSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    NO_ENCRYPTION -> {
                        // Hide the unneeded layout items.
                        encryptionPasswordTextInputLayout.visibility = View.GONE
                        openKeychainRequiredTextView.visibility = View.GONE
                        openKeychainImportInstructionsTextView.visibility = View.GONE

                        // Show the file location card.
                        settingsFileLocationCardView.visibility = View.VISIBLE

                        // Show the URI linear layout if either import or export is checked.
                        if (settingsImportRadioButton.isChecked || settingsExportRadioButton.isChecked)
                            settingsUriLinearLayout.visibility = View.VISIBLE

                        // Reset the text of the import button, which may have been changed to `Decrypt`.
                        if (settingsImportRadioButton.isChecked)
                            settingsImportExportButton.setText(R.string.import_button)

                        // Clear the texts.
                        settingsUriEditText.text.clear()

                        // Disable the import/export button.
                        settingsImportExportButton.isEnabled = false
                    }

                    PASSWORD_ENCRYPTION -> {
                        // Hide the OpenPGP layout items.
                        openKeychainRequiredTextView.visibility = View.GONE
                        openKeychainImportInstructionsTextView.visibility = View.GONE

                        // Show the password encryption layout items.
                        encryptionPasswordTextInputLayout.visibility = View.VISIBLE

                        // Show the file location card.
                        settingsFileLocationCardView.visibility = View.VISIBLE

                        // Show the URI linear layout if either import or export is checked.
                        if (settingsImportRadioButton.isChecked || settingsExportRadioButton.isChecked)
                            settingsUriLinearLayout.visibility = View.VISIBLE

                        // Reset the text of the import button, which may have been changed to `Decrypt`.
                        if (settingsImportRadioButton.isChecked)
                            settingsImportExportButton.setText(R.string.import_button)

                        // Clear the texts.
                        settingsUriEditText.text.clear()

                        // Disable the import/export button.
                        settingsImportExportButton.isEnabled = false
                    }

                    OPENPGP_ENCRYPTION -> {
                        // Hide the password encryption layout items.
                        encryptionPasswordTextInputLayout.visibility = View.GONE

                        // Updated items based on the installation status of OpenKeychain.
                        if (openKeychainInstalled) {  // OpenKeychain is installed.
                            // Show the file location card.
                            settingsFileLocationCardView.visibility = View.VISIBLE

                            // Update the layout based on the checked radio button.
                            if (settingsImportRadioButton.isChecked) {
                                // Show the URI linear layout and the OpenKeychain import instructions.
                                settingsUriLinearLayout.visibility = View.VISIBLE
                                openKeychainImportInstructionsTextView.visibility = View.VISIBLE

                                // Set the text of the import button to be `Decrypt`.
                                settingsImportExportButton.setText(R.string.decrypt)

                                // Clear the texts.
                                settingsUriEditText.text.clear()

                                // Disable the import/export button.
                                settingsImportExportButton.isEnabled = false
                            } else if (settingsExportRadioButton.isChecked) {
                                // Hide the URI linear layout and the OpenKeychain import instructions.
                                settingsUriLinearLayout.visibility = View.GONE
                                openKeychainImportInstructionsTextView.visibility = View.GONE

                                // Enable the export button.
                                settingsImportExportButton.isEnabled = true
                            }
                        } else {  // OpenKeychain is not installed.
                            // Show the OpenPGP required layout item.
                            openKeychainRequiredTextView.visibility = View.VISIBLE

                            // Hide the file location card.
                            settingsFileLocationCardView.visibility = View.GONE
                        }
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Update the status of the import/export button when the password changes.
        encryptionPasswordEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
                // Do nothing.
            }

            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                // Do nothing.
            }

            override fun afterTextChanged(s: Editable) {
                // Enable the import/export button if both the URI string and the password are populated.
                settingsImportExportButton.isEnabled = settingsUriEditText.text.toString().isNotEmpty() && encryptionPasswordEditText.text.toString().isNotEmpty()
            }
        })

        // Update the UI when the settings URI edit text changes.
        settingsUriEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
                // Do nothing.
            }

            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                // Do nothing.
            }

            override fun afterTextChanged(editable: Editable) {
                // Adjust the UI according to the encryption spinner position.
                if (encryptionSpinner.selectedItemPosition == PASSWORD_ENCRYPTION) {
                    // Enable the settings import/export button if both the URI and the password are populated.
                    settingsImportExportButton.isEnabled = settingsUriEditText.text.toString().isNotEmpty() && encryptionPasswordEditText.text.toString().isNotEmpty()
                } else {
                    // Enable the settings import/export button if the URI is populated.
                    settingsImportExportButton.isEnabled = settingsUriEditText.text.toString().isNotEmpty()
                }

                // Update the file name text view.
                if (editable.isEmpty()) {  // The URI is empty.
                    // Hide the settings file name text view.
                    settingsFileNameTextView.visibility = View.GONE
                } else {  // The URI is not empty.
                    // Create a file name URI.
                    val fileNameUri = editable.toString().toUri()

                    // Create a projection string array (the list of columns to request in the content resolver query).
                    val projectionStringArray = arrayOf(OpenableColumns.DISPLAY_NAME)

                    // Try to get the file name.  This can fail if the URI has been edited in such a way that it doesn't match a recent API request by the browse button.
                    try {
                        // Get the file name cursor.
                        val fileNameCursor = contentResolver.query(fileNameUri, projectionStringArray, null, null)

                        // Initialize a file name string.
                        var fileNameString = ""

                        // Get the file name from the cursor.
                        if ((fileNameCursor != null) && (fileNameCursor.count != 0)) {
                            // Move to the first entry in the cursor.
                            fileNameCursor.moveToFirst()

                            // Populate the file name string.
                            fileNameString = fileNameCursor.getString(0)

                            // Close the cursor.
                            fileNameCursor.close()
                        }

                        // Populate the file name text view if the file name string is not empty.
                        if (fileNameString.isNotEmpty()) {
                            // Populate the settings file name text.
                            settingsFileNameTextView.text = fileNameString

                            // Show the settings file name text view.
                            settingsFileNameTextView.visibility = View.VISIBLE
                        }
                    } catch (_: Exception) {  // The URI could not be converted into a file name.
                        // Hide the settings file name text view.
                        settingsFileNameTextView.visibility = View.GONE
                    }
                }
            }
        })

        // Update the UI when the bookmarks URI edit text changes.
        bookmarksUriEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
                // Do nothing.
            }

            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                // Do nothing.
            }

            override fun afterTextChanged(editable: Editable) {
                // Enable the bookmarks import/export button if the file name is populated.
                bookmarksImportExportButton.isEnabled = bookmarksUriEditText.text.toString().isNotEmpty()

                // Update the bookmarks file name text view.
                if (editable.isEmpty()) {  // The URI is empty.
                    // Hide the bookmarks file name text view.
                    bookmarksFileNameTextView.visibility = View.GONE
                } else {  // The URI is not empty.
                    // Create a file name URI.
                    val fileNameUri = editable.toString().toUri()

                    // Create a projection string array (the list of columns to request in the content resolver query).
                    val projectionStringArray = arrayOf(OpenableColumns.DISPLAY_NAME)

                    // Try to get the file name.  This can fail if the URI has been edited in such a way that it doesn't match a recent API request by the browse button.
                    try {
                        // Get the file name cursor.
                        val fileNameCursor = contentResolver.query(fileNameUri, projectionStringArray, null, null)

                        // Initialize a file name string.
                        var fileNameString = ""

                        // Get the file name from the cursor.
                        if ((fileNameCursor != null) && (fileNameCursor.count != 0)) {
                            // Move to the first entry in the cursor.
                            fileNameCursor.moveToFirst()

                            // Populate the file name string.
                            fileNameString = fileNameCursor.getString(0)

                            // Close the cursor.
                            fileNameCursor.close()
                        }

                        // Populate the file name text view if the file name string is not empty.
                        if (fileNameString.isNotEmpty()) {
                            // Populate the bookmarks file name text.
                            bookmarksFileNameTextView.text = fileNameString

                            // Show the bookmarks file name text view.
                            bookmarksFileNameTextView.visibility = View.VISIBLE
                        }
                    } catch (_: Exception) {  // The URI could not be converted into a file name.
                        // Hide the bookmarks file name text view.
                        bookmarksFileNameTextView.visibility = View.GONE
                    }
                }
            }
        })

        // Check to see if the activity has been restarted.
        if (savedInstanceState == null) {  // The app has not been restarted.
            // Initially hide the unneeded views.
            encryptionPasswordTextInputLayout.visibility = View.GONE
            openKeychainRequiredTextView.visibility = View.GONE
            settingsUriLinearLayout.visibility = View.GONE
            openKeychainImportInstructionsTextView.visibility = View.GONE
            settingsImportExportButton.visibility = View.GONE
            bookmarksUriLinearLayout.visibility = View.GONE
            bookmarksImportExportButton.visibility = View.GONE
        } else {  // The app has been restarted.
            // Restore the visibility of the views.
            encryptionPasswordTextInputLayout.visibility = savedInstanceState.getInt(ENCRYPTION_PASSWORD_TEXTINPUTLAYOUT_VISIBILITY)
            openKeychainRequiredTextView.visibility = savedInstanceState.getInt(OPEN_KEYCHAIN_REQUIRED_TEXTVIEW_VISIBILITY)
            settingsFileLocationCardView.visibility = savedInstanceState.getInt(SETTINGS_FILE_LOCATION_CARDVIEW_VISIBILITY)
            settingsUriLinearLayout.visibility = savedInstanceState.getInt(SETTINGS_URI_LINEARLAYOUT_VISIBILITY)
            openKeychainImportInstructionsTextView.visibility = savedInstanceState.getInt(OPEN_KEYCHAIN_IMPORT_INSTRUCTIONS_TEXTVIEW_VISIBILITY)
            settingsImportExportButton.visibility = savedInstanceState.getInt(SETTINGS_IMPORT_EXPORT_BUTTON_VISIBILITY)
            bookmarksUriLinearLayout.visibility = savedInstanceState.getInt(BOOKMARKS_URI_LINEARLAYOUT_VISIBILITY)
            bookmarksImportExportButton.visibility = savedInstanceState.getInt(BOOKMARKS_IMPORT_EXPORT_BUTTON_VISIBILITY)

            // Restore the text.
            settingsUriEditText.post { settingsUriEditText.setText(savedInstanceState.getString(SETTINGS_URI_STRING)) }
            settingsImportExportButton.text = savedInstanceState.getString(SETTINGS_IMPORT_EXPORT_BUTTON_TEXT)
            bookmarksUriEditText.post { bookmarksUriEditText.setText(savedInstanceState.getString(BOOKMARKS_URI_STRING)) }
            bookmarksImportExportButton.text = savedInstanceState.getString(BOOKMARKS_IMPORT_EXPORT_BUTTON_STRING)
        }
    }

    public override fun onSaveInstanceState(outState: Bundle) {
        // Run the default commands.
        super.onSaveInstanceState(outState)

        // Save the visibility of the views.
        outState.putInt(ENCRYPTION_PASSWORD_TEXTINPUTLAYOUT_VISIBILITY, encryptionPasswordTextInputLayout.visibility)
        outState.putInt(OPEN_KEYCHAIN_REQUIRED_TEXTVIEW_VISIBILITY, openKeychainRequiredTextView.visibility)
        outState.putInt(SETTINGS_FILE_LOCATION_CARDVIEW_VISIBILITY, settingsFileLocationCardView.visibility)
        outState.putInt(SETTINGS_URI_LINEARLAYOUT_VISIBILITY, settingsUriLinearLayout.visibility)
        outState.putInt(OPEN_KEYCHAIN_IMPORT_INSTRUCTIONS_TEXTVIEW_VISIBILITY, openKeychainImportInstructionsTextView.visibility)
        outState.putInt(SETTINGS_IMPORT_EXPORT_BUTTON_VISIBILITY, settingsImportExportButton.visibility)
        outState.putInt(BOOKMARKS_URI_LINEARLAYOUT_VISIBILITY, bookmarksUriLinearLayout.visibility)
        outState.putInt(BOOKMARKS_IMPORT_EXPORT_BUTTON_VISIBILITY, bookmarksImportExportButton.visibility)

        // Save the text.
        outState.putString(SETTINGS_URI_STRING, settingsUriEditText.text.toString())
        outState.putString(SETTINGS_IMPORT_EXPORT_BUTTON_TEXT, settingsImportExportButton.text.toString())
        outState.putString(BOOKMARKS_URI_STRING, bookmarksUriEditText.text.toString())
        outState.putString(BOOKMARKS_IMPORT_EXPORT_BUTTON_STRING, bookmarksImportExportButton.text.toString())
    }

    fun onClickBookmarksRadioButton(view: View) {
        // Check to see if import or export was selected.
        if (view.id == R.id.bookmarks_import_radiobutton) {  // The bookmarks import radio button was selected.
            // Set the text on the bookmarks import/export button to be `Import`.
            bookmarksImportExportButton.setText(R.string.import_button)
        } else {  // The bookmarks export radio button was selected.
            // Set the text on the bookmarks import/export button to be `Export`.
            bookmarksImportExportButton.setText(R.string.export)
        }

        // Display the bookmarks views.
        bookmarksUriLinearLayout.visibility = View.VISIBLE
        bookmarksImportExportButton.visibility = View.VISIBLE

        // Clear the bookmarks URI edit text.
        bookmarksUriEditText.text.clear()

        // Disable the bookmarks import/export button.
        bookmarksImportExportButton.isEnabled = false

        // Scroll to the bottom of the screen.
        scrollView.post {
            scrollView.scrollY = scrollView.height
        }
    }

    fun onClickSettingsRadioButton(view: View) {
        // Check to see if import or export was selected.
        if (view.id == R.id.settings_import_radiobutton) {  // The settings import radio button was selected.
            // Check to see if OpenPGP encryption is selected.
            if (encryptionSpinner.selectedItemPosition == OPENPGP_ENCRYPTION) {  // OpenPGP encryption selected.
                // Show the OpenKeychain import instructions.
                openKeychainImportInstructionsTextView.visibility = View.VISIBLE

                // Set the text on the settings import/export button to be `Decrypt`.
                settingsImportExportButton.setText(R.string.decrypt)
            } else {  // OpenPGP encryption not selected.
                // Hide the OpenKeychain import instructions.
                openKeychainImportInstructionsTextView.visibility = View.GONE

                // Set the text on the settings import/export button to be `Import`.
                settingsImportExportButton.setText(R.string.import_button)
            }

            // Display the views.
            settingsUriLinearLayout.visibility = View.VISIBLE
            settingsImportExportButton.visibility = View.VISIBLE

            // Clear the settings texts.
            settingsUriEditText.text.clear()

            // Disable the settings import/export button.
            settingsImportExportButton.isEnabled = false
        } else {  // The settings export radio button was selected.
            // Hide the OpenKeychain import instructions.
            openKeychainImportInstructionsTextView.visibility = View.GONE

            // Set the text on the settings import/export button to be `Export`.
            settingsImportExportButton.setText(R.string.export)

            // Show the settings import/export button.
            settingsImportExportButton.visibility = View.VISIBLE

            // Check to see if OpenPGP encryption is selected.
            if (encryptionSpinner.selectedItemPosition == OPENPGP_ENCRYPTION) {  // OpenPGP encryption is selected.
                // Hide the settings URI views.
                settingsUriLinearLayout.visibility = View.GONE

                // Enable the settings export button.
                settingsImportExportButton.isEnabled = true
            } else {  // OpenPGP encryption is not selected.
                // Show the settings URI views.
                settingsUriLinearLayout.visibility = View.VISIBLE

                // Clear the settings texts.
                settingsUriEditText.text.clear()

                // Disable the settings import/export button.
                settingsImportExportButton.isEnabled = false
            }
        }
    }

    fun settingsBrowse(@Suppress("UNUSED_PARAMETER") view: View) {
        // Check to see if import or export is selected.
        if (settingsImportRadioButton.isChecked) {  // Import is selected.
            // Open the file picker.
            settingsBrowseForImportActivityResultLauncher.launch("*/*")
        } else {  // Export is selected
            // Open the file picker with the export name according to the encryption type.
            if (encryptionSpinner.selectedItemPosition == NO_ENCRYPTION)  // No encryption is selected.
                settingsBrowseForExportActivityResultLauncher.launch(getString(R.string.privacy_browser_settings_pbs, BuildConfig.VERSION_NAME, IMPORT_EXPORT_SCHEMA_VERSION))
            else  // Password encryption is selected.
                settingsBrowseForExportActivityResultLauncher.launch(getString(R.string.privacy_browser_settings_pbs_aes, BuildConfig.VERSION_NAME, IMPORT_EXPORT_SCHEMA_VERSION))
        }
    }

    fun bookmarksBrowse(@Suppress("UNUSED_PARAMETER") view: View) {
        // Check to see if import or export is selected.
        if (bookmarksImportRadioButton.isChecked) {  // Import is selected.
            // Open the file picker.
            bookmarksBrowseForImportActivityResultLauncher.launch("*/*")
        } else {  // Export is selected.
            // Open the file picker.
            bookmarksBrowseForExportActivityResultLauncher.launch(getString(R.string.privacy_browser_bookmarks_html))
        }
    }

    fun importExportBookmarks(@Suppress("UNUSED_PARAMETER") view: View) {
        // Instantiate the import/export bookmarks helper.
        val importExportBookmarksHelper = ImportExportBookmarksHelper()

        // Get the file URI string.
        val fileUriString = bookmarksUriEditText.text.toString()

        // Check to see if import or export is selected.
        if (bookmarksImportRadioButton.isChecked) {  // Import is selected.
            // Import the bookmarks.
            importExportBookmarksHelper.importBookmarks(fileUriString, context = this, scrollView)

            // Repopulate the bookmarks in the main WebView activity.
            MainWebViewActivity.restartFromBookmarksActivity = true
        } else {  // Export is selected.
            // Export the bookmarks.
            importExportBookmarksHelper.exportBookmarks(fileUriString, context = this, scrollView)
        }
    }

    fun importExportSettings(@Suppress("UNUSED_PARAMETER") view: View) {
        // Instantiate the import/export database helper.
        val importExportDatabaseHelper = ImportExportDatabaseHelper()

        // Check to see if import or export is selected.
        if (settingsImportRadioButton.isChecked) {  // Import is selected.
            // Initialize the import status string
            var importStatus = ""

            // Get the file URI string.
            val fileUriString = settingsUriEditText.text.toString()

            // Import according to the encryption type.
            when (encryptionSpinner.selectedItemPosition) {
                NO_ENCRYPTION -> {
                    try {
                        // Get an input stream for the file name.
                        val inputStream = contentResolver.openInputStream(fileUriString.toUri())!!

                        // Import the unencrypted file.
                        importStatus = importExportDatabaseHelper.importUnencrypted(inputStream, this)

                        // Close the input stream.
                        inputStream.close()
                    } catch (exception: FileNotFoundException) {
                        // Update the import status.
                        importStatus = exception.toString()
                    }

                    // Restart Privacy Browser if successful.
                    if (importStatus == IMPORT_SUCCESSFUL)
                        restartPrivacyBrowser()
                }

                PASSWORD_ENCRYPTION -> {
                    try {
                        // Get the encryption password.
                        val encryptionPasswordString = encryptionPasswordEditText.text.toString()

                        // Get an input stream for the file URI.
                        val inputStream = contentResolver.openInputStream(fileUriString.toUri())!!

                        // Initialize a salt byte array.  Salt protects against rainbow table attacks.
                        val saltByteArray = ByteArray(32)

                        // Get the salt from the beginning of the import file.
                        inputStream.read(saltByteArray)

                        // Create an initialization vector.
                        val initializationVector = ByteArray(12)

                        // Get the initialization vector from the import file.
                        inputStream.read(initializationVector)

                        // Convert the encryption password to a byte array.
                        val encryptionPasswordByteArray = encryptionPasswordString.toByteArray(StandardCharsets.UTF_8)

                        // Create an encryption password with salt byte array.
                        val encryptionPasswordWithSaltByteArray = ByteArray(encryptionPasswordByteArray.size + saltByteArray.size)

                        // Populate the first part of the encryption password with salt byte array with the encryption password.
                        System.arraycopy(encryptionPasswordByteArray, 0, encryptionPasswordWithSaltByteArray, 0, encryptionPasswordByteArray.size)

                        // Populate the second part of the encryption password with salt byte array with the salt.
                        System.arraycopy(saltByteArray, 0, encryptionPasswordWithSaltByteArray, encryptionPasswordByteArray.size, saltByteArray.size)

                        // Get an SHA-512 message digest.
                        val messageDigest = MessageDigest.getInstance("SHA-512")

                        // Hash the salted encryption password.  Otherwise, any characters after the 32nd character in the password are ignored.
                        val hashedEncryptionPasswordWithSaltByteArray = messageDigest.digest(encryptionPasswordWithSaltByteArray)

                        // Truncate the encryption password byte array to 256 bits (32 bytes).
                        val truncatedHashedEncryptionPasswordWithSaltByteArray = hashedEncryptionPasswordWithSaltByteArray.copyOf(32)

                        // Create an AES secret key from the encryption password byte array.
                        val secretKey = SecretKeySpec(truncatedHashedEncryptionPasswordWithSaltByteArray, "AES")

                        // Get an Advanced Encryption Standard, Galois/Counter Mode, No Padding cipher instance. Galois/Counter mode protects against modification of the ciphertext.  It doesn't use padding.
                        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

                        // Set the GCM tag length to be 128 bits (the maximum) and apply the initialization vector.
                        val gcmParameterSpec = GCMParameterSpec(128, initializationVector)

                        // Initialize the cipher.
                        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmParameterSpec)

                        // Create a cipher input stream.
                        val cipherInputStream = CipherInputStream(inputStream, cipher)

                        // Initialize variables to store data as it is moved from the cipher input stream to the unencrypted import file output stream.  Move 128 bits (16 bytes) at a time.
                        var numberOfBytesRead: Int
                        val decryptedBytes = ByteArray(16)

                        // Create a private temporary unencrypted import file.
                        val temporaryUnencryptedImportFile = File.createTempFile("temporary_unencrypted_import_file", null, applicationContext.cacheDir)

                        // Create a temporary unencrypted import file output stream.
                        val temporaryUnencryptedImportFileOutputStream = FileOutputStream(temporaryUnencryptedImportFile)

                        // Read up to 128 bits (16 bytes) of data from the cipher input stream.  `-1` will be returned when the end of the file is reached.
                        while (cipherInputStream.read(decryptedBytes).also { numberOfBytesRead = it } != -1) {
                            // Write the data to the temporary unencrypted import file output stream.
                            temporaryUnencryptedImportFileOutputStream.write(decryptedBytes, 0, numberOfBytesRead)
                        }

                        // Flush the temporary unencrypted import file output stream.
                        temporaryUnencryptedImportFileOutputStream.flush()

                        // Close the streams.
                        temporaryUnencryptedImportFileOutputStream.close()
                        cipherInputStream.close()
                        inputStream.close()

                        // Wipe the encryption data from memory.
                        Arrays.fill(saltByteArray, 0.toByte())
                        Arrays.fill(initializationVector, 0.toByte())
                        Arrays.fill(encryptionPasswordByteArray, 0.toByte())
                        Arrays.fill(encryptionPasswordWithSaltByteArray, 0.toByte())
                        Arrays.fill(hashedEncryptionPasswordWithSaltByteArray, 0.toByte())
                        Arrays.fill(truncatedHashedEncryptionPasswordWithSaltByteArray, 0.toByte())
                        Arrays.fill(decryptedBytes, 0.toByte())

                        // Create a temporary unencrypted import file input stream.
                        val temporaryUnencryptedImportFileInputStream = FileInputStream(temporaryUnencryptedImportFile)

                        // Import the temporary unencrypted import file.
                        importStatus = importExportDatabaseHelper.importUnencrypted(temporaryUnencryptedImportFileInputStream, this)

                        // Close the temporary unencrypted import file input stream.
                        temporaryUnencryptedImportFileInputStream.close()

                        // Delete the temporary unencrypted import file.
                        temporaryUnencryptedImportFile.delete()

                        // Restart Privacy Browser if successful.
                        if (importStatus == IMPORT_SUCCESSFUL)
                            restartPrivacyBrowser()
                    } catch (exception: Exception) {
                        // Update the import status.
                        importStatus = exception.toString()
                    }
                }

                OPENPGP_ENCRYPTION -> {
                    try {
                        // Get a handle for the file provider directory.
                        fileProviderDirectory = File(applicationContext.cacheDir.toString() + "/" + getString(R.string.file_provider_directory))

                        // Create the file provider directory.  Any errors will be handled by the catch statement below.
                        fileProviderDirectory.mkdir()

                        // Set the temporary PGP encrypted import file.
                        temporaryPgpEncryptedImportFile = File.createTempFile("temporary_pgp_encrypted_import_file", null, fileProviderDirectory)

                        // Create a temporary PGP encrypted import file output stream.
                        val temporaryPgpEncryptedImportFileOutputStream = FileOutputStream(temporaryPgpEncryptedImportFile)

                        // Get an input stream for the file URI.
                        val inputStream = contentResolver.openInputStream(fileUriString.toUri())!!

                        // Create a transfer byte array.
                        val transferByteArray = ByteArray(1024)

                        // Create an integer to track the number of bytes read.
                        var bytesRead: Int

                        // Copy the input stream to the temporary PGP encrypted import file.
                        while (inputStream.read(transferByteArray).also { bytesRead = it } > 0)
                            temporaryPgpEncryptedImportFileOutputStream.write(transferByteArray, 0, bytesRead)

                        // Flush the temporary PGP encrypted import file output stream.
                        temporaryPgpEncryptedImportFileOutputStream.flush()

                        // Close the streams.
                        inputStream.close()
                        temporaryPgpEncryptedImportFileOutputStream.close()

                        // Create a decryption intent for OpenKeychain.
                        val openKeychainDecryptIntent = Intent("org.sufficientlysecure.keychain.action.DECRYPT_DATA")

                        // Include the URI to be decrypted.
                        openKeychainDecryptIntent.data = FileProvider.getUriForFile(this, getString(R.string.file_provider), temporaryPgpEncryptedImportFile)

                        // Allow OpenKeychain to read the file URI.
                        openKeychainDecryptIntent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION

                        // Send the intent to the OpenKeychain package.
                        openKeychainDecryptIntent.setPackage("org.sufficientlysecure.keychain")

                        // Make it so.
                        openKeychainDecryptActivityResultLauncher.launch(openKeychainDecryptIntent)

                        // Update the import status.
                        importStatus = IMPORT_SUCCESSFUL
                    } catch (exception: Exception) {
                        // Update the import status.
                        importStatus = exception.toString()
                    }
                }
            }

            // Display a snack bar with the import error if it was unsuccessful.
            if (importStatus != IMPORT_SUCCESSFUL)
                Snackbar.make(settingsUriEditText, getString(R.string.import_failed, importStatus), Snackbar.LENGTH_INDEFINITE).show()
        } else {  // Export is selected.
            // Export according to the encryption type.
            when (encryptionSpinner.selectedItemPosition) {
                NO_ENCRYPTION -> {
                    // Get the file URI string.
                    val noEncryptionFileNameString = settingsUriEditText.text.toString()

                    try {
                        // Get the export file output stream, truncating any existing content.
                        val exportFileOutputStream = contentResolver.openOutputStream(noEncryptionFileNameString.toUri(), "wt")!!

                        // Export the unencrypted file.
                        val noEncryptionExportStatus = importExportDatabaseHelper.exportUnencrypted(exportFileOutputStream, this)

                        // Close the output stream.
                        exportFileOutputStream.close()

                        // Display an export disposition snackbar.
                        if (noEncryptionExportStatus == EXPORT_SUCCESSFUL)
                            Snackbar.make(settingsUriEditText, getString(R.string.export_successful), Snackbar.LENGTH_SHORT).show()
                        else
                            Snackbar.make(settingsUriEditText, getString(R.string.export_failed, noEncryptionExportStatus), Snackbar.LENGTH_INDEFINITE).show()
                    } catch (fileNotFoundException: FileNotFoundException) {
                        // Display a snackbar with the exception.
                        Snackbar.make(settingsUriEditText, getString(R.string.export_failed, fileNotFoundException), Snackbar.LENGTH_INDEFINITE).show()
                    }
                }

                PASSWORD_ENCRYPTION -> {
                    try {
                        // Create a temporary unencrypted export file.
                        val temporaryUnencryptedExportFile = File.createTempFile("temporary_unencrypted_export_file", null, applicationContext.cacheDir)

                        // Create a temporary unencrypted export output stream.
                        val temporaryUnencryptedExportOutputStream = FileOutputStream(temporaryUnencryptedExportFile)

                        // Populate the temporary unencrypted export.
                        val passwordEncryptionExportStatus = importExportDatabaseHelper.exportUnencrypted(temporaryUnencryptedExportOutputStream, this)

                        // Close the temporary unencrypted export output stream.
                        temporaryUnencryptedExportOutputStream.close()

                        // Create an unencrypted export file input stream.
                        val unencryptedExportFileInputStream = FileInputStream(temporaryUnencryptedExportFile)

                        // Get the encryption password.
                        val encryptionPasswordString = encryptionPasswordEditText.text.toString()

                        // Initialize a secure random number generator.
                        val secureRandom = SecureRandom()

                        // Initialize a salt byte array.  Salt protects against rainbow table attacks.
                        val saltByteArray = ByteArray(32)

                        // Get a 256 bit (32 byte) random salt.
                        secureRandom.nextBytes(saltByteArray)

                        // Convert the encryption password to a byte array.
                        val encryptionPasswordByteArray = encryptionPasswordString.toByteArray(StandardCharsets.UTF_8)

                        // Create an encryption password with salt byte array.
                        val encryptionPasswordWithSaltByteArray = ByteArray(encryptionPasswordByteArray.size + saltByteArray.size)

                        // Populate the first part of the encryption password with salt byte array with the encryption password.
                        System.arraycopy(encryptionPasswordByteArray, 0, encryptionPasswordWithSaltByteArray, 0, encryptionPasswordByteArray.size)

                        // Populate the second part of the encryption password with salt byte array with the salt.
                        System.arraycopy(saltByteArray, 0, encryptionPasswordWithSaltByteArray, encryptionPasswordByteArray.size, saltByteArray.size)

                        // Get an SHA-512 message digest.
                        val messageDigest = MessageDigest.getInstance("SHA-512")

                        // Hash the salted encryption password.  Otherwise, any characters after the 32nd character in the password are ignored.
                        val hashedEncryptionPasswordWithSaltByteArray = messageDigest.digest(encryptionPasswordWithSaltByteArray)

                        // Truncate the encryption password byte array to 256 bits (32 bytes).
                        val truncatedHashedEncryptionPasswordWithSaltByteArray = hashedEncryptionPasswordWithSaltByteArray.copyOf(32)

                        // Create an AES secret key from the encryption password byte array.
                        val secretKey = SecretKeySpec(truncatedHashedEncryptionPasswordWithSaltByteArray, "AES")

                        // Create an initialization vector.  According to NIST, a 12 byte initialization vector is more secure than a 16 byte one.
                        val initializationVector = ByteArray(12)

                        // Populate the initialization vector with random data.
                        secureRandom.nextBytes(initializationVector)

                        // Get an Advanced Encryption Standard, Galois/Counter Mode, No Padding cipher instance. Galois/Counter mode protects against modification of the ciphertext.  It doesn't use padding.
                        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

                        // Set the GCM tag length to be 128 bits (the maximum) and apply the initialization vector.
                        val gcmParameterSpec = GCMParameterSpec(128, initializationVector)

                        // Initialize the cipher.
                        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmParameterSpec)

                        // Get the file name string.
                        val passwordEncryptionFileNameString = settingsUriEditText.text.toString()

                        // Get the export file output stream, truncating any existing content.
                        val exportFileOutputStream = contentResolver.openOutputStream(passwordEncryptionFileNameString.toUri(), "wt")!!

                        // Add the salt and the initialization vector to the export file output stream.
                        exportFileOutputStream.write(saltByteArray)
                        exportFileOutputStream.write(initializationVector)

                        // Create a cipher output stream.
                        val cipherOutputStream = CipherOutputStream(exportFileOutputStream, cipher)

                        // Initialize variables to store data as it is moved from the unencrypted export file input stream to the cipher output stream.  Move 128 bits (16 bytes) at a time.
                        var numberOfBytesRead: Int
                        val encryptedBytes = ByteArray(16)

                        // Read up to 128 bits (16 bytes) of data from the unencrypted export file stream.  `-1` will be returned when the end of the file is reached.
                        while (unencryptedExportFileInputStream.read(encryptedBytes).also { numberOfBytesRead = it } != -1)
                        // Write the data to the cipher output stream.
                            cipherOutputStream.write(encryptedBytes, 0, numberOfBytesRead)

                        // Close the streams.
                        cipherOutputStream.flush()
                        cipherOutputStream.close()
                        exportFileOutputStream.close()
                        unencryptedExportFileInputStream.close()

                        // Wipe the encryption data from memory.
                        Arrays.fill(saltByteArray, 0.toByte())
                        Arrays.fill(encryptionPasswordByteArray, 0.toByte())
                        Arrays.fill(encryptionPasswordWithSaltByteArray, 0.toByte())
                        Arrays.fill(hashedEncryptionPasswordWithSaltByteArray, 0.toByte())
                        Arrays.fill(truncatedHashedEncryptionPasswordWithSaltByteArray, 0.toByte())
                        Arrays.fill(initializationVector, 0.toByte())
                        Arrays.fill(encryptedBytes, 0.toByte())

                        // Delete the temporary unencrypted export file.
                        temporaryUnencryptedExportFile.delete()

                        // Display an export disposition snackbar.
                        if (passwordEncryptionExportStatus == EXPORT_SUCCESSFUL)
                            Snackbar.make(settingsUriEditText, getString(R.string.export_successful), Snackbar.LENGTH_SHORT).show()
                        else
                            Snackbar.make(settingsUriEditText, getString(R.string.export_failed, passwordEncryptionExportStatus), Snackbar.LENGTH_INDEFINITE).show()
                    } catch (exception: Exception) {
                        // Display a snackbar with the exception.
                        Snackbar.make(settingsUriEditText, getString(R.string.export_failed, exception), Snackbar.LENGTH_INDEFINITE).show()
                    }
                }

                OPENPGP_ENCRYPTION -> {
                    try {
                        // Get a handle for the file provider directory.
                        fileProviderDirectory = File(applicationContext.cacheDir.toString() + "/" + getString(R.string.file_provider_directory))

                        // Create the file provider directory.  Any errors will be handled by the catch statement below.
                        fileProviderDirectory.mkdir()

                        // Set the temporary pre-encrypted export file.
                        temporaryPreEncryptedExportFile = File(fileProviderDirectory.toString() + "/" +
                                getString(R.string.privacy_browser_settings_pbs, BuildConfig.VERSION_NAME, IMPORT_EXPORT_SCHEMA_VERSION))

                        // Delete the temporary pre-encrypted export file if it already exists.
                        if (temporaryPreEncryptedExportFile.exists())
                            temporaryPreEncryptedExportFile.delete()

                        // Create a temporary pre-encrypted export output stream.
                        val temporaryPreEncryptedExportOutputStream = FileOutputStream(temporaryPreEncryptedExportFile)

                        // Populate the temporary pre-encrypted export file.
                        val openpgpEncryptionExportStatus = importExportDatabaseHelper.exportUnencrypted(temporaryPreEncryptedExportOutputStream, this)

                        // Flush the temporary pre-encryption export output stream.
                        temporaryPreEncryptedExportOutputStream.flush()

                        // Close the temporary pre-encryption export output stream.
                        temporaryPreEncryptedExportOutputStream.close()

                        // Display an export error snackbar if the temporary pre-encrypted export failed.
                        if (openpgpEncryptionExportStatus != EXPORT_SUCCESSFUL)
                            Snackbar.make(settingsUriEditText, getString(R.string.export_failed, openpgpEncryptionExportStatus), Snackbar.LENGTH_INDEFINITE).show()

                        // Create an encryption intent for OpenKeychain.
                        val openKeychainEncryptIntent = Intent("org.sufficientlysecure.keychain.action.ENCRYPT_DATA")

                        // Include the temporary unencrypted export file URI.
                        openKeychainEncryptIntent.data = FileProvider.getUriForFile(this, getString(R.string.file_provider), temporaryPreEncryptedExportFile)

                        // Allow OpenKeychain to read the file URI.
                        openKeychainEncryptIntent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION

                        // Send the intent to the OpenKeychain package.
                        openKeychainEncryptIntent.setPackage("org.sufficientlysecure.keychain")

                        // Make it so.
                        openKeychainEncryptActivityResultLauncher.launch(openKeychainEncryptIntent)
                    } catch (exception: Exception) {
                        // Display a snackbar with the exception.
                        Snackbar.make(settingsUriEditText, getString(R.string.export_failed, exception), Snackbar.LENGTH_INDEFINITE).show()
                    }
                }
            }
        }
    }

    private fun restartPrivacyBrowser() {
        // Create an intent to restart Privacy Browser.
        val restartIntent = parentActivityIntent!!

        // `Intent.FLAG_ACTIVITY_CLEAR_TASK` removes all activities from the stack.  It requires `Intent.FLAG_ACTIVITY_NEW_TASK`.
        restartIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

        // Create a restart handler.
        val restartHandler = Handler(mainLooper)

        // Create a restart runnable.
        val restartRunnable = Runnable {

            // Restart Privacy Browser.
            startActivity(restartIntent)

            // Kill this instance of Privacy Browser.  Otherwise, the app exhibits sporadic behavior after the restart.
            exitProcess(0)
        }

        // Restart Privacy Browser after 150 milliseconds to allow enough time for the preferences to be saved.
        restartHandler.postDelayed(restartRunnable, 150)
    }
}
