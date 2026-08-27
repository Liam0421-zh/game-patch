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

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView

import androidx.appcompat.app.ActionBar
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cursoradapter.widget.ResourceCursorAdapter
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceManager

import com.stoutner.privacybrowser.R
import com.stoutner.privacybrowser.adapters.RequestsArrayAdapter
import com.stoutner.privacybrowser.dataclasses.RequestDataClass
import com.stoutner.privacybrowser.dataclasses.RequestDisposition
import com.stoutner.privacybrowser.dialogs.ViewRequestDialog

// Define the public constants.
const val BLOCK_ALL_THIRD_PARTY_REQUESTS = "block_all_third_party_requests"
const val REQUEST_DATA_CLASS_ARRAY_LIST = "request_data_class_array_list"

// Define the private class constants.
private const val LISTVIEW_POSITION = "listview_position"

// Define the spinner entry class constants.
private const val ALL_REQUESTS = 0
private const val DEFAULT_REQUESTS = 1
private const val ALLOWED_REQUESTS = 2
private const val BLOCKED_REQUESTS = 3
private const val THIRD_PARTY_REQUESTS = 4

class RequestsActivity : AppCompatActivity() {
    // Define the class views.
    private lateinit var requestsListView: ListView

    // Declare the class variables.
    private lateinit var currentRequestsDataClassArrayAdapter: RequestsArrayAdapter

    public override fun onCreate(savedInstanceState: Bundle?) {
        // Get a handle for the shared preferences.
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(applicationContext)

        // Get the preferences.
        val allowScreenshots = sharedPreferences.getBoolean(getString(R.string.allow_screenshots_key), false)
        val bottomAppBar = sharedPreferences.getBoolean(getString(R.string.bottom_app_bar_key), false)

        // Disable screenshots if not allowed.
        if (!allowScreenshots)
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        // Run the default commands.
        super.onCreate(savedInstanceState)

        // Get the launching intent
        val intent = intent

        // Get the status of the third-party filter list.
        val blockAllThirdPartyRequests = intent.getBooleanExtra(BLOCK_ALL_THIRD_PARTY_REQUESTS, false)

        // Get the requests data class list.  This can be simplified once the minimum API >= 33.
        @Suppress("DEPRECATION") val requestsDataClassList = if (Build.VERSION.SDK_INT >= 33)
            intent.getParcelableArrayListExtra(REQUEST_DATA_CLASS_ARRAY_LIST, RequestDataClass::class.java)!!
        else
            intent.getParcelableArrayListExtra(REQUEST_DATA_CLASS_ARRAY_LIST)!!

        // Set the content view.
        if (bottomAppBar)
            setContentView(R.layout.requests_bottom_appbar)
        else
            setContentView(R.layout.requests_top_appbar)

        // Get a handle for the toolbar.
        val toolbar = findViewById<Toolbar>(R.id.requests_toolbar)

        // Set the support action bar.
        setSupportActionBar(toolbar)

        // Get a handle for the app bar.
        val appBar = supportActionBar!!

        // Set the app bar custom view.
        appBar.setCustomView(R.layout.spinner_app_bar)

        // Display the back arrow in the app bar.
        appBar.displayOptions = ActionBar.DISPLAY_SHOW_CUSTOM or ActionBar.DISPLAY_HOME_AS_UP

        // Get handles for the views.
        val appBarSpinner = findViewById<Spinner>(R.id.spinner)
        val searchEditText = findViewById<EditText>(R.id.search_edittext)
        requestsListView = findViewById(R.id.requests_listview)

        // Initialize the requests data class lists.  A list is needed for all the requests, or the activity can crash if `MainWebViewActivity.resourceRequests` is modified after the activity loads.
        val allRequestsDataClassList: MutableList<RequestDataClass> = mutableListOf()
        val defaultRequestsDataClassList: MutableList<RequestDataClass> = mutableListOf()
        val allowedRequestsDataClassList: MutableList<RequestDataClass> = mutableListOf()
        val blockedRequestsDataClassList: MutableList<RequestDataClass> = mutableListOf()
        val thirdPartyRequestsDataClassList: MutableList<RequestDataClass> = mutableListOf()

        // Populate the requests array lists.
        for (requestDataClass in requestsDataClassList) {
            // Add the request data class to the list of all requests.
            allRequestsDataClassList.add(requestDataClass)

            // Add the request data class to the other, specific, list of requests.
            when (requestDataClass.disposition) {
                RequestDisposition.Default -> defaultRequestsDataClassList.add(requestDataClass)
                RequestDisposition.Allowed -> allowedRequestsDataClassList.add(requestDataClass)
                RequestDisposition.Blocked -> blockedRequestsDataClassList.add(requestDataClass)
                RequestDisposition.ThirdParty -> thirdPartyRequestsDataClassList.add(requestDataClass)
            }
        }

        // Set up a matrix cursor for the requests lists.
        val spinnerCursor = MatrixCursor(arrayOf("_id", "Requests"))
        spinnerCursor.addRow(arrayOf<Any>(ALL_REQUESTS, getString(R.string.all) + " - " + allRequestsDataClassList.size))
        spinnerCursor.addRow(arrayOf<Any>(DEFAULT_REQUESTS, getString(R.string.default_label) + " - " + defaultRequestsDataClassList.size))
        spinnerCursor.addRow(arrayOf<Any>(ALLOWED_REQUESTS, getString(R.string.allowed_plural) + " - " + allowedRequestsDataClassList.size))
        spinnerCursor.addRow(arrayOf<Any>(BLOCKED_REQUESTS, getString(R.string.blocked_plural) + " - " + blockedRequestsDataClassList.size))
        if (blockAllThirdPartyRequests)
            spinnerCursor.addRow(arrayOf<Any>(THIRD_PARTY_REQUESTS, getString(R.string.third_party_plural) + " - " + thirdPartyRequestsDataClassList.size))

        // Create a requests cursor adapter for the spinner.
        val spinnerCursorAdapter: ResourceCursorAdapter = object : ResourceCursorAdapter(this, R.layout.appbar_spinner_item, spinnerCursor, 0) {
            override fun bindView(view: View, context: Context, cursor: Cursor) {
                // Get a handle for the spinner item text view.
                val spinnerItemTextView = view.findViewById<TextView>(R.id.spinner_item_textview)

                // Set the text view to display the request list.
                spinnerItemTextView.text = cursor.getString(1)
            }
        }

        // Set the request cursor adapter drop down view resource.
        spinnerCursorAdapter.setDropDownViewResource(R.layout.appbar_spinner_dropdown_item)

        // Set the app bar spinner adapter.
        appBarSpinner.adapter = spinnerCursorAdapter

        // Get a handle for the context.
        val context: Context = this

        // Handle taps on the spinner dropdown.
        appBarSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // Get the current requests data class list.
                val currentRequestsDataClassList = when (id.toInt()) {
                    ALL_REQUESTS -> allRequestsDataClassList
                    DEFAULT_REQUESTS -> defaultRequestsDataClassList
                    ALLOWED_REQUESTS -> allowedRequestsDataClassList
                    BLOCKED_REQUESTS -> blockedRequestsDataClassList
                    THIRD_PARTY_REQUESTS -> thirdPartyRequestsDataClassList
                    else -> allRequestsDataClassList
                }

                // Get an adapter for the current requests data class.
                currentRequestsDataClassArrayAdapter = RequestsArrayAdapter(context, currentRequestsDataClassList)

                // Populate the list view with the current requests data class adapter.
                requestsListView.adapter = currentRequestsDataClassArrayAdapter

                // Reapply the search if the search edit text is not empty.
                if (searchEditText.text.isNotEmpty())
                    currentRequestsDataClassArrayAdapter.filter.filter(searchEditText.text)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                // Do nothing.
            }
        }

        // Search for the string in the list view whenever a character changes in the search edit text.
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence, start: Int, count: Int, after: Int) {
                // Do nothing.
            }

            override fun onTextChanged(charSequence: CharSequence, start: Int, before: Int, count: Int) {
                // Do nothing.
            }

            override fun afterTextChanged(editable: Editable) {
                // Search for the text in the list view.
                currentRequestsDataClassArrayAdapter.filter.filter(editable.toString())
            }
        })

        // Listen for taps on entries in the list view.
        requestsListView.onItemClickListener = AdapterView.OnItemClickListener { _: AdapterView<*>?, _: View?, position: Int, _: Long ->
            // Display the view request dialog.  The list view is 0 based, so the position must be incremented by 1.
            launchViewRequestDialog(position + 1)
        }

        // Check to see if the activity has been restarted.
        if (savedInstanceState != null) {
            // Scroll to the saved position.
            requestsListView.post { requestsListView.setSelection(savedInstanceState.getInt(LISTVIEW_POSITION)) }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu.
        menuInflater.inflate(R.menu.requests_options_menu, menu)

        // Success.
        return true
    }

    override fun onOptionsItemSelected(menuItem: MenuItem): Boolean {
        // Run the commands that correlate to the selected menu item
        return when (menuItem.itemId) {
            R.id.filter_lists -> {  // Filter lists.
                // Create an intent to launch the filter lists activity.
                val filterListsIntent = Intent(this, FilterListsActivity::class.java)

                // Make it so.
                startActivity(filterListsIntent)

                // Consume the event.
                true
            }

            else -> {  // There is no match with the options menu.  Pass the event up to the parent method.
                // Don't consume the event.
                super.onOptionsItemSelected(menuItem)
            }
        }
    }

    public override fun onSaveInstanceState(outState: Bundle) {
        // Run the default commands.
        super.onSaveInstanceState(outState)

        // Get the listview position.
        val listViewPosition = requestsListView.firstVisiblePosition

        // Store the listview position in the bundle.
        outState.putInt(LISTVIEW_POSITION, listViewPosition)
    }

    private fun launchViewRequestDialog(id: Int) {
        // Create a request data class array list.
        val requestDataClassArrayList = arrayListOf<RequestDataClass>()

        // Get the number of requests.
        val numberOfRequests = requestsListView.count

        // Populate the request data class array list.  The requests list view is 0 based.
        for (i in 0..<numberOfRequests) {
            requestDataClassArrayList.add(requestsListView.getItemAtPosition(i) as RequestDataClass)
        }

        // Create a view request dialog.
        val viewRequestDialogFragment: DialogFragment = ViewRequestDialog.request(id, requestDataClassArrayList)

        // Make it so.
        viewRequestDialogFragment.show(supportFragmentManager, getString(R.string.request_details))
    }
}
