/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * Activity that manages the installed userscripts, in the style of the Via browser.
 */

package com.stoutner.privacybrowser.activities

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.preference.PreferenceManager

import com.google.android.material.snackbar.Snackbar

import com.stoutner.privacybrowser.R
import com.stoutner.privacybrowser.adapters.UserScriptsArrayAdapter
import com.stoutner.privacybrowser.userscripts.Userscript
import com.stoutner.privacybrowser.userscripts.UserscriptManager

class UserScriptsActivity : AppCompatActivity() {
    // Declare the class variables.
    private lateinit var userscriptManager: UserscriptManager
    private lateinit var userscriptsList: MutableList<Userscript>
    private lateinit var userscriptsArrayAdapter: UserScriptsArrayAdapter
    private lateinit var userscriptsListView: ListView

    // Define the import userscript activity result launcher.  It must be defined before `onCreate()` is run or the app will crash.
    private val importUserscriptActivityResultLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        // Only import the file if the URI is not null, which happens if the user exited the file picker by pressing back.
        if (uri != null) {
            importUserscript(uri)
        }
    }

    public override fun onCreate(savedInstanceState: Bundle?) {
        // Run the default commands.
        super.onCreate(savedInstanceState)

        // Get a handle for the shared preferences.
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)

        // Get the preferences.
        val allowScreenshots = sharedPreferences.getBoolean(getString(R.string.allow_screenshots_key), false)
        val bottomAppBar = sharedPreferences.getBoolean(getString(R.string.bottom_app_bar_key), false)

        // Disable screenshots if not allowed.
        if (!allowScreenshots)
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        // Set the content view.
        if (bottomAppBar)
            setContentView(R.layout.user_scripts_bottom_appbar)
        else
            setContentView(R.layout.user_scripts_top_appbar)

        // Get a handle for the toolbar.
        val toolbar = findViewById<Toolbar>(R.id.toolbar)

        // Set the toolbar as the action bar.
        setSupportActionBar(toolbar)

        // Get a handle for the action bar.
        val actionBar = supportActionBar!!

        // Display the back arrow in the action bar.
        actionBar.setDisplayHomeAsUpEnabled(true)

        // Set the activity title.
        supportActionBar?.title = getString(R.string.userscripts)

        // Get a handle for the userscript manager.
        userscriptManager = UserscriptManager(this)

        // Copy the bundled default scripts on first run.
        userscriptManager.ensureDefaultScripts()

        // Initialize the userscript list.
        userscriptsList = mutableListOf()

        // Create the userscript array adapter.
        userscriptsArrayAdapter = UserScriptsArrayAdapter(this, userscriptsList, userscriptManager)

        // Get a handle for the list view.
        userscriptsListView = findViewById(R.id.user_scripts_listview)

        // Set the list view adapter.
        userscriptsListView.adapter = userscriptsArrayAdapter

        // Get a handle for the empty text view.
        val emptyTextView = findViewById<TextView>(R.id.user_scripts_empty_textview)

        // Set the empty text view text.
        emptyTextView.text = getString(R.string.userscripts_empty)

        // Set the empty text view as the list view empty view.
        userscriptsListView.emptyView = emptyTextView

        // Display the userscript details when an item is clicked.
        userscriptsListView.setOnItemClickListener { _, _, position, _ ->
            showUserscriptDetails(userscriptsList[position])
        }

        // Populate the userscript list.
        refreshUserscriptList()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu.  This adds items to the action bar.
        menuInflater.inflate(R.menu.user_scripts_menu, menu)

        // Display the menu.
        return true
    }

    override fun onOptionsItemSelected(menuItem: MenuItem): Boolean {
        // Run the commands that correlate to the selected menu item.
        when (menuItem.itemId) {
            R.id.userscripts_import -> {  // Import was selected.
                // Open the file picker for userscript files.
                importUserscriptActivityResultLauncher.launch(arrayOf("application/javascript", "text/javascript", "application/x-javascript", "text/plain", "*/*"))

                // Consume the event.
                return true
            }

            else -> {  // The home button was selected.
                // Do not consume the event.  The system will process the home command.
                return super.onOptionsItemSelected(menuItem)
            }
        }
    }

    public override fun onResume() {
        // Run the default commands.
        super.onResume()

        // Refresh the userscript list.
        refreshUserscriptList()
    }

    // Reload the list of installed userscripts.
    private fun refreshUserscriptList() {
        // Clear the current list.
        userscriptsList.clear()

        // Load the installed userscripts.
        userscriptsList.addAll(userscriptManager.listUserscripts())

        // Update the GUI.
        userscriptsArrayAdapter.notifyDataSetChanged()
    }

    // Import a userscript from the given URI.
    private fun importUserscript(uri: android.net.Uri) {
        try {
            // Read the file content.
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val content = inputStream.bufferedReader().readText()

                // Import the userscript.
                val importedUserscript = userscriptManager.importUserscript(content)

                // Refresh the script list.
                refreshUserscriptList()

                // Display a snackbar with the imported script name.
                Snackbar.make(userscriptsListView, getString(R.string.userscripts_imported, importedUserscript.name), Snackbar.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            // Display an error toast.
            Toast.makeText(this, getString(R.string.userscripts_import_failed), Toast.LENGTH_SHORT).show()
        }
    }

    // Display the details of a userscript with the option to delete it.
    private fun showUserscriptDetails(userscript: Userscript) {
        // Build the details string.
        val detailsBuilder = StringBuilder()
        detailsBuilder.append(getString(R.string.userscripts_version, userscript.version)).append("\n\n")

        if (userscript.description.isNotEmpty())
            detailsBuilder.append(userscript.description).append("\n\n")

        detailsBuilder.append(getString(R.string.userscripts_run_at, userscript.runAt.value)).append("\n\n")
        detailsBuilder.append(getString(R.string.userscripts_match, userscript.matchPatterns.joinToString("\n"))).append("\n\n")
        detailsBuilder.append(getString(R.string.userscripts_grant, userscript.grantedApis.joinToString(", ")))

        // Create the dialog.
        val detailsDialog = AlertDialog.Builder(this)
        detailsDialog.setTitle(userscript.name)
        detailsDialog.setMessage(detailsBuilder.toString())
        detailsDialog.setNegativeButton(android.R.string.cancel, null)
        detailsDialog.setNeutralButton(getString(R.string.userscripts_delete)) { _, _ ->
            // Confirm the deletion.
            val confirmDialog = AlertDialog.Builder(this)
            confirmDialog.setMessage(getString(R.string.userscript_delete_message, userscript.name))
            confirmDialog.setNegativeButton(android.R.string.cancel, null)
            confirmDialog.setPositiveButton(android.R.string.ok) { _, _ ->
                // Delete the userscript and refresh the list.
                userscriptManager.deleteUserscript(userscript.fileName)
                refreshUserscriptList()
            }

            // Display the confirmation dialog.
            confirmDialog.show()
        }

        // Display the details dialog.
        detailsDialog.show()
    }
}
