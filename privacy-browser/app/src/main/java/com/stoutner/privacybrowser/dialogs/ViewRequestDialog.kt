/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2018-2023, 2025-2026 Soren Stoutner <soren@stoutner.com>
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

package com.stoutner.privacybrowser.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat.getColor
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceManager

import com.stoutner.privacybrowser.R
import com.stoutner.privacybrowser.dataclasses.FilterList
import com.stoutner.privacybrowser.dataclasses.FilterOptionDisposition
import com.stoutner.privacybrowser.dataclasses.MatchedUrlType
import com.stoutner.privacybrowser.dataclasses.RequestDataClass
import com.stoutner.privacybrowser.dataclasses.RequestDisposition
import com.stoutner.privacybrowser.dataclasses.Sublist

// Define the class constants.
private const val ID = "id"
private const val REQUEST_DATA_CLASS_ARRAY_LIST = "request_data_class_array_list"

class ViewRequestDialog : DialogFragment() {
    companion object {
        fun request(id: Int, requestDataClassArrayList: ArrayList<RequestDataClass>): ViewRequestDialog {
            // Create a bundle.
            val bundle = Bundle()

            // Store the request details.
            bundle.putInt(ID, id)
            bundle.putParcelableArrayList(REQUEST_DATA_CLASS_ARRAY_LIST, requestDataClassArrayList)

            // Create a new instance of the view request dialog.
            val viewRequestDialog = ViewRequestDialog()

            // Add the arguments to the new dialog.
            viewRequestDialog.arguments = bundle

            // Return the new dialog.
            return viewRequestDialog
        }
    }

    // Define the private variables.
    private var blueColor = 0
    private var currentId = 0
    private var redColor = 0
    private var transparentColor = 0
    private var yellowColor = 0

    // Declare the class variables.
    private lateinit var requestDataClassArrayList: ArrayList<RequestDataClass>

    // Declare the class views.
    private lateinit var alertDialog: AlertDialog
    private lateinit var requestDispositionTextView: TextView
    private lateinit var webpageUrlTextView: TextView
    private lateinit var requestUrlTextView: TextView
    private lateinit var requestUrlWithSeparatorsTextView: TextView
    private lateinit var truncatedRequestUrlTextView: TextView
    private lateinit var truncatedRequestUrlWithSeparatorsTextView: TextView
    private lateinit var thirdPartyRequestTextView: TextView
    private lateinit var filterListEntryTextView: TextView
    private lateinit var filterListLabelTextView: TextView
    private lateinit var filterListTextView: TextView
    private lateinit var sublistLabelTextView: TextView
    private lateinit var sublistTextView: TextView
    private lateinit var appliedEntryListLabelTextView: TextView
    private lateinit var appliedEntryListTextView: TextView
    private lateinit var domainLabelTextView: TextView
    private lateinit var domainTextView: TextView
    private lateinit var domainListLabelTextView: TextView
    private lateinit var domainListTextView: TextView
    private lateinit var thirdPartyFilterListEntryLabelTextView: TextView
    private lateinit var thirdPartyFilterListEntryTextView: TextView
    private lateinit var initialMatchLabelTextView: TextView
    private lateinit var initialMatchTextView: TextView
    private lateinit var finalMatchLabelTextView: TextView
    private lateinit var finalMatchTextView: TextView
    private lateinit var appliedFilterOptionsLabelTextView: TextView
    private lateinit var appliedFilterOptionsTextView: TextView
    private lateinit var originalFilterOptionsLabelTextView: TextView
    private lateinit var originalFilterOptionsTextView: TextView
    private lateinit var originalEntryLabelTextView: TextView
    private lateinit var originalEntryTextView: TextView
    private lateinit var previousButton: Button
    private lateinit var nextButton: Button

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        // Get the arguments from the bundle.
        currentId = requireArguments().getInt(ID)
        @Suppress("DEPRECATION")  // The deprecated `getParcelable()` method can be updated once the minimum API >= 33.
        requestDataClassArrayList = requireArguments().getParcelableArrayList(REQUEST_DATA_CLASS_ARRAY_LIST)!!

        // Use an alert dialog builder to create the alert dialog.
        val dialogBuilder = AlertDialog.Builder(requireContext(), R.style.PrivacyBrowserAlertDialog)

        // Set the icon.
        dialogBuilder.setIcon(R.drawable.block_ads_enabled)

        // Set the title.  This must be set here or it can't be updated later.
        dialogBuilder.setTitle(resources.getString(R.string.request_details) + " - " + id)

        // Set the view.
        dialogBuilder.setView(R.layout.view_request_dialog)

        // Set the close button.  Using `null` as the listener closes the dialog without doing anything else.
        dialogBuilder.setNeutralButton(R.string.close, null)

        // Set the previous button.  The button actions are set later so they can run without closing the dialog.
        dialogBuilder.setNegativeButton(R.string.previous, null)

        // Set the next button.  The button actions are set later so they can run without closing the dialog.
        dialogBuilder.setPositiveButton(R.string.next, null)

        // Create an alert dialog from the alert dialog builder.
        alertDialog = dialogBuilder.create()

        // Get a handle for the shared preferences.
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(requireContext())

        // Get the screenshot preference.
        val allowScreenshots = sharedPreferences.getBoolean(getString(R.string.allow_screenshots_key), false)

        // Disable screenshots if not allowed.
        if (!allowScreenshots)
            alertDialog.window!!.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        // The alert dialog must be shown before the contents can be modified.
        alertDialog.show()

        // Get handles for the dialog views.
        requestDispositionTextView = alertDialog.findViewById(R.id.request_disposition_textview)!!
        webpageUrlTextView = alertDialog.findViewById(R.id.webpage_url_textview)!!
        requestUrlTextView = alertDialog.findViewById(R.id.request_url_textview)!!
        requestUrlWithSeparatorsTextView = alertDialog.findViewById(R.id.request_url_with_separators_textview)!!
        truncatedRequestUrlTextView = alertDialog.findViewById(R.id.truncated_request_url_textview)!!
        truncatedRequestUrlWithSeparatorsTextView = alertDialog.findViewById(R.id.truncated_request_url_with_separators_textview)!!
        thirdPartyRequestTextView = alertDialog.findViewById(R.id.third_party_request_textview)!!
        filterListEntryTextView = alertDialog.findViewById(R.id.filterlist_entry_textview)!!
        filterListLabelTextView = alertDialog.findViewById(R.id.filterlist_label_textview)!!
        filterListTextView = alertDialog.findViewById(R.id.filterlist_textview)!!
        sublistLabelTextView = alertDialog.findViewById(R.id.sublist_label_textview)!!
        sublistTextView = alertDialog.findViewById(R.id.sublist_textview)!!
        appliedEntryListLabelTextView = alertDialog.findViewById(R.id.applied_entry_list_label_textview)!!
        appliedEntryListTextView = alertDialog.findViewById(R.id.applied_entry_list_textview)!!
        domainLabelTextView = alertDialog.findViewById(R.id.domain_label_textview)!!
        domainTextView = alertDialog.findViewById(R.id.domain_textview)!!
        domainListLabelTextView = alertDialog.findViewById(R.id.domain_list_label_textview)!!
        domainListTextView = alertDialog.findViewById(R.id.domain_list_textview)!!
        thirdPartyFilterListEntryLabelTextView = alertDialog.findViewById(R.id.third_party_filter_list_entry_label_textview)!!
        thirdPartyFilterListEntryTextView = alertDialog.findViewById(R.id.third_party_filter_list_entry_textview)!!
        initialMatchLabelTextView = alertDialog.findViewById(R.id.initial_match_label_textview)!!
        initialMatchTextView = alertDialog.findViewById(R.id.initial_match_textview)!!
        finalMatchLabelTextView = alertDialog.findViewById(R.id.final_match_label_textview)!!
        finalMatchTextView = alertDialog.findViewById(R.id.final_match_textview)!!
        appliedFilterOptionsLabelTextView = alertDialog.findViewById(R.id.applied_filter_options_label_textview)!!
        appliedFilterOptionsTextView = alertDialog.findViewById(R.id.applied_filter_options_textview)!!
        originalFilterOptionsLabelTextView = alertDialog.findViewById(R.id.original_filter_options_label_textview)!!
        originalFilterOptionsTextView = alertDialog.findViewById(R.id.original_filter_options_textview)!!
        originalEntryLabelTextView = alertDialog.findViewById(R.id.original_entry_label_textview)!!
        originalEntryTextView = alertDialog.findViewById(R.id.original_entry_textview)!!
        previousButton = alertDialog.getButton(DialogInterface.BUTTON_NEGATIVE)
        nextButton = alertDialog.getButton(DialogInterface.BUTTON_POSITIVE)

        // Set the previous button on click listener.  This must be done here instead of in the builder to prevent the dialog from closing when the button is pressed.
        previousButton.setOnClickListener {
            // Decrement the current ID.
            --currentId

            // Repopulate the dialog.
            populateDialog()
        }

        // Set the next button on click listener.  This must be done here instead of in the builder to prevent the dialog from closing when the button is pressed.
        nextButton.setOnClickListener {
            // Increment the current ID.
            ++currentId

            // Repopulate the dialog.
            populateDialog()
        }

        // Get a handle for the context.
        val context = requireContext()

        // Get handles for the colors.
        blueColor = getColor(context, R.color.requests_blue_background)
        redColor = getColor(context, R.color.red_background)
        transparentColor = getColor(context, R.color.transparent)
        yellowColor = getColor(context, R.color.yellow_background)

        // Populate the dialog.
        populateDialog()

        // Return the alert dialog.
        return alertDialog
    }

    private fun convertListToString(stringList: List<String>, separatorString: String): String {
        // Create a string builder.
        val stringBuilder = StringBuilder()

        // Add each of the strings from the list.
        for (string in stringList) {
            // Append four space if the string builder is already populated.
            if (stringBuilder.isNotEmpty())
                stringBuilder.append(separatorString)

            // Append the string.
            stringBuilder.append(string)
        }

        // Return the string.
        return stringBuilder.toString()
    }

    private fun populateDialog() {
        // Get the request data class.  The array list is 0 based.
        val requestDataClass = requestDataClassArrayList[currentId - 1]

        // Update the dialog title.
        alertDialog.setTitle(resources.getString(R.string.request_details) + " - " + currentId)

        // Disable the previous button if the first resource request is displayed.
        previousButton.isEnabled = (currentId != 1)

        // Disable the next button if the last resource request is displayed.
        nextButton.isEnabled = (currentId != requestDataClassArrayList.size)

        // Reset the matched URL background colors.
        requestUrlTextView.setBackgroundColor(transparentColor)
        truncatedRequestUrlTextView.setBackgroundColor(transparentColor)
        requestUrlWithSeparatorsTextView.setBackgroundColor(transparentColor)
        truncatedRequestUrlWithSeparatorsTextView.setBackgroundColor(transparentColor)

        // Set the request disposition text and associated backgrounds.
        when (requestDataClass.disposition) {
            RequestDisposition.Default -> {
                // Set the request disposition text.
                requestDispositionTextView.setText(R.string.default_allowed)

                // Set the request disposition background color to be transparent.
                requestDispositionTextView.setBackgroundColor(getColor(requireContext(), R.color.transparent))

                // Reset the third-party request background color.
                thirdPartyRequestTextView.setBackgroundColor(transparentColor)
            }

            RequestDisposition.Allowed -> {
                // Set the request disposition text.
                requestDispositionTextView.setText(R.string.allowed)

                // Set the request disposition background color to be blue.
                requestDispositionTextView.setBackgroundColor(blueColor)

                // Set the matched URL background color.
                when (requestDataClass.matchedUrlType) {
                    MatchedUrlType.Url -> requestUrlTextView.setBackgroundColor(blueColor)
                    MatchedUrlType.TruncatedUrl -> truncatedRequestUrlTextView.setBackgroundColor(blueColor)
                    MatchedUrlType.UrlWithSeparators -> requestUrlWithSeparatorsTextView.setBackgroundColor(blueColor)
                    MatchedUrlType.TruncatedUrlWithSeparators -> truncatedRequestUrlWithSeparatorsTextView.setBackgroundColor(blueColor)
                }

                // Set the third party request background color.
                if (requestDataClass.isThirdPartyRequest)
                    thirdPartyRequestTextView.setBackgroundColor(blueColor)

                // Set the sublist and applied entry list background color.
                sublistTextView.setBackgroundColor(blueColor)
                appliedEntryListTextView.setBackgroundColor(blueColor)

                // Set the filter options background color.
                setFilterListBackgroundColor(requestDataClass.filterListDomain, domainTextView, true)
                setFilterListBackgroundColor(requestDataClass.filterListThirdParty, thirdPartyFilterListEntryTextView, true)

                // Set the domain list text view background color to be the same as the domain text view background color.
                setFilterListBackgroundColor(requestDataClass.filterListDomain, domainListTextView, true)

                // Set the initial match text view background color to blue if it is populated.
                if (requestDataClass.filterListInitialMatch)
                    initialMatchTextView.setBackgroundColor(blueColor)
                else
                    initialMatchTextView.setBackgroundColor(transparentColor)

                // Set the final match text view background color to blue if it is populated.
                if (requestDataClass.filterListFinalMatch)
                    finalMatchTextView.setBackgroundColor(blueColor)
                else
                    finalMatchTextView.setBackgroundColor(transparentColor)
            }

            RequestDisposition.Blocked -> {
                // Set the request disposition text.
                requestDispositionTextView.setText(R.string.blocked)

                // Set the request disposition background color to be red.
                requestDispositionTextView.setBackgroundColor(redColor)

                // Set the matched URL background color.
                when (requestDataClass.matchedUrlType) {
                    MatchedUrlType.Url -> requestUrlTextView.setBackgroundColor(redColor)
                    MatchedUrlType.TruncatedUrl -> truncatedRequestUrlTextView.setBackgroundColor(redColor)
                    MatchedUrlType.UrlWithSeparators -> requestUrlWithSeparatorsTextView.setBackgroundColor(redColor)
                    MatchedUrlType.TruncatedUrlWithSeparators -> truncatedRequestUrlWithSeparatorsTextView.setBackgroundColor(redColor)
                }

                // Set the third party request background color.
                if (requestDataClass.isThirdPartyRequest)
                    thirdPartyRequestTextView.setBackgroundColor(redColor)

                // Set the sublist and applied entry list background color.
                sublistTextView.setBackgroundColor(redColor)
                appliedEntryListTextView.setBackgroundColor(redColor)

                // Set the filter options background color.
                setFilterListBackgroundColor(requestDataClass.filterListDomain, domainTextView, false)
                setFilterListBackgroundColor(requestDataClass.filterListThirdParty, thirdPartyFilterListEntryTextView, false)

                // Set the domain list text view background color to be the same as the domain text view background color.
                setFilterListBackgroundColor(requestDataClass.filterListDomain, domainListTextView, false)

                // Set the initial match text view background color to red if it is populated.
                if (requestDataClass.filterListInitialMatch)
                    initialMatchTextView.setBackgroundColor(redColor)
                else
                    initialMatchTextView.setBackgroundColor(transparentColor)

                // Set the final match text view background color to red if it is populated.
                if (requestDataClass.filterListFinalMatch)
                    finalMatchTextView.setBackgroundColor(redColor)
                else
                    finalMatchTextView.setBackgroundColor(transparentColor)
            }

            RequestDisposition.ThirdParty -> {
                // Set the text.
                requestDispositionTextView.setText(R.string.third_party_blocked)

                // Set the background color to be yellow.
                requestDispositionTextView.setBackgroundColor(yellowColor)

                // Set the matched URL background color.
                requestUrlTextView.setBackgroundColor(yellowColor)

                // Set the third party request background color.
                thirdPartyRequestTextView.setBackgroundColor(yellowColor)
            }
        }

        // Display the webpage URL.
        webpageUrlTextView.text = requestDataClass.webPageUrlString

        // Display the request URLs.
        requestUrlTextView.text = requestDataClass.requestUrlString
        requestUrlWithSeparatorsTextView.text = requestDataClass.requestUrlWithSeparatorsString
        truncatedRequestUrlTextView.text = requestDataClass.truncatedRequestUrlString
        truncatedRequestUrlWithSeparatorsTextView.text = requestDataClass.truncatedRequestUrlWithSeparatorsString

        // Display the third party request text.
        thirdPartyRequestTextView.text = if (requestDataClass.isThirdPartyRequest) getString(R.string.yes) else ""

        // Modify the dialog based on the request action.
        if ((requestDataClass.disposition == RequestDisposition.Default) || (requestDataClass.disposition == RequestDisposition.ThirdParty)) {  // A default or third-party request.
            // Hide the unused views.
            filterListEntryTextView.visibility = View.GONE
            filterListLabelTextView.visibility = View.GONE
            filterListTextView.visibility = View.GONE
            sublistLabelTextView.visibility = View.GONE
            sublistTextView.visibility = View.GONE
            appliedEntryListLabelTextView.visibility = View.GONE
            appliedEntryListTextView.visibility = View.GONE
            domainLabelTextView.visibility = View.GONE
            domainTextView.visibility = View.GONE
            domainListLabelTextView.visibility = View.GONE
            domainListTextView.visibility = View.GONE
            thirdPartyFilterListEntryLabelTextView.visibility = View.GONE
            thirdPartyFilterListEntryTextView.visibility = View.GONE
            initialMatchLabelTextView.visibility = View.GONE
            initialMatchTextView.visibility = View.GONE
            finalMatchLabelTextView.visibility = View.GONE
            finalMatchTextView.visibility = View.GONE
            appliedFilterOptionsLabelTextView.visibility = View.GONE
            appliedFilterOptionsTextView.visibility = View.GONE
            originalFilterOptionsLabelTextView.visibility = View.GONE
            originalFilterOptionsTextView.visibility = View.GONE
            originalEntryLabelTextView.visibility = View.GONE
            originalEntryTextView.visibility = View.GONE
        } else {  // A blocked or allowed request.
            // Show the extra views.
            filterListEntryTextView.visibility = View.VISIBLE
            filterListLabelTextView.visibility = View.VISIBLE
            filterListTextView.visibility = View.VISIBLE
            sublistLabelTextView.visibility = View.VISIBLE
            sublistTextView.visibility = View.VISIBLE
            appliedEntryListLabelTextView.visibility = View.VISIBLE
            appliedEntryListTextView.visibility = View.VISIBLE
            domainLabelTextView.visibility = View.VISIBLE
            domainTextView.visibility = View.VISIBLE
            domainListLabelTextView.visibility = View.VISIBLE
            domainListTextView.visibility = View.VISIBLE
            thirdPartyFilterListEntryLabelTextView.visibility = View.VISIBLE
            thirdPartyFilterListEntryTextView.visibility = View.VISIBLE
            initialMatchLabelTextView.visibility = View.VISIBLE
            initialMatchTextView.visibility = View.VISIBLE
            finalMatchLabelTextView.visibility = View.VISIBLE
            finalMatchTextView.visibility = View.VISIBLE
            appliedFilterOptionsLabelTextView.visibility = View.VISIBLE
            appliedFilterOptionsTextView.visibility = View.VISIBLE
            originalFilterOptionsLabelTextView.visibility = View.VISIBLE
            originalFilterOptionsTextView.visibility = View.VISIBLE
            originalEntryLabelTextView.visibility = View.VISIBLE
            originalEntryTextView.visibility = View.VISIBLE

            // Populate the filter list.
            when (requestDataClass.filterList) {
                FilterList.UltraPrivacy -> filterListTextView.text = getString(R.string.ultraprivacy)
                FilterList.UltraList -> filterListTextView.text = getString(R.string.ultralist)
                FilterList.EasyPrivacy -> filterListTextView.text = getString(R.string.easyprivacy)
                FilterList.EasyList -> filterListTextView.text = getString(R.string.easylist)
                FilterList.FanboysAnnoyanceList -> filterListTextView.text = getString(R.string.fanboys_annoyance_list)
                FilterList.ThirdPartyRequests -> filterListTextView.text = getString(R.string.third_party)
            }

            // Populate the sublist.
            when (requestDataClass.sublist) {
                Sublist.MainAllowList -> sublistTextView.text = getString(R.string.main_allowlist)
                Sublist.InitialDomainAllowList -> sublistTextView.text = getString(R.string.initial_domain_allowlist)
                Sublist.RegularExpressionAllowList -> sublistTextView.text = getString(R.string.regular_expression_allowlist)
                Sublist.MainBlockList -> sublistTextView.text = getString(R.string.main_blocklist)
                Sublist.InitialDomainBlockList -> sublistTextView.text = getString(R.string.initial_domain_blocklist)
                Sublist.RegularExpressionBlockList -> sublistTextView.text = getString(R.string.regular_expression_blocklist)
            }

            // Populate the lists.
            appliedEntryListTextView.text = convertListToString(requestDataClass.filterListAppliedEntryList, "    ")
            domainListTextView.text = convertListToString(requestDataClass.filterListDomainList, " | ")
            appliedFilterOptionsTextView.text = convertListToString(requestDataClass.filterListAppliedFilterOptionsList, " , ")

            // Populate the filter options.
            domainTextView.text = populateFilterOption(requestDataClass.filterListDomain)
            thirdPartyFilterListEntryTextView.text = populateFilterOption(requestDataClass.filterListThirdParty)

            // Populate the initial and final matches.
            initialMatchTextView.text = if (requestDataClass.filterListInitialMatch) getString(R.string.yes) else ""
            finalMatchTextView.text = if (requestDataClass.filterListFinalMatch) getString(R.string.yes) else ""

            // Populate the strings.
            originalFilterOptionsTextView.text = requestDataClass.filterListOriginalFilterOptionsString
            originalEntryTextView.text = requestDataClass.filterListOriginalEntryString
        }
    }

    private fun populateFilterOption(filterOptionDisposition: FilterOptionDisposition) : String {
        // Return the filter option text.
        return when (filterOptionDisposition) {
            FilterOptionDisposition.Null -> ""
            FilterOptionDisposition.Apply -> getString(R.string.apply)
            FilterOptionDisposition.Override -> getString(R.string.override)
        }
    }

    private fun setFilterListBackgroundColor(filterOptionDisposition: FilterOptionDisposition, textView: TextView, isAllowList: Boolean) {
        // Set the text view background.
        if (isAllowList) {  // This is an allow list.
            when (filterOptionDisposition) {  // For allow lists, set applied entries to blue and overridden entries to red.
                FilterOptionDisposition.Null -> textView.setBackgroundColor(transparentColor)
                FilterOptionDisposition.Apply -> textView.setBackgroundColor(blueColor)
                FilterOptionDisposition.Override -> textView.setBackgroundColor(redColor)
            }
        } else {  // This is a block list.
            when (filterOptionDisposition) {  // For block lists, set applied entries to red and overridden entries to blue.
                FilterOptionDisposition.Null -> textView.setBackgroundColor(transparentColor)
                FilterOptionDisposition.Apply -> textView.setBackgroundColor(redColor)
                FilterOptionDisposition.Override -> textView.setBackgroundColor(blueColor)
            }
        }
    }
}
