/* SPDX-License-Identifier: GPL-3.0-or-later
 * SPDX-FileCopyrightText: 2026 (mCKM integration)
 *
 * Part of Privacy Browser Android <https://www.stoutner.com/privacy-browser-android/>.
 * Array adapter that displays the installed userscripts in a list with an enable switch.
 */

package com.stoutner.privacybrowser.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Switch
import android.widget.TextView

import com.stoutner.privacybrowser.R
import com.stoutner.privacybrowser.userscripts.Userscript
import com.stoutner.privacybrowser.userscripts.UserscriptManager

// `0` is the `textViewResourceId`, which is unused in this implementation.
class UserScriptsArrayAdapter(context: Context, private val userscriptsList: List<Userscript>, private val userscriptManager: UserscriptManager) :
                             ArrayAdapter<Userscript>(context, 0, userscriptsList) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        // Copy the input view to a new view.
        var newView = convertView

        // Inflate the new view if it is null.
        if (newView == null) {
            newView = LayoutInflater.from(context).inflate(R.layout.user_scripts_item_linearlayout, parent, false)
        }

        // Get handles for the views.
        val nameTextView = newView!!.findViewById<TextView>(R.id.userscript_name_textview)
        val descriptionTextView = newView.findViewById<TextView>(R.id.userscript_description_textview)
        val enabledSwitch = newView.findViewById<Switch>(R.id.userscript_enabled_switch)

        // Get the userscript.
        val userscript = userscriptsList[position]

        // Set the script name.
        nameTextView.text = userscript.name

        // Set the description with the version.
        val versionString = context.getString(R.string.userscripts_version, userscript.version)
        descriptionTextView.text = if (userscript.description.isEmpty()) versionString else "${userscript.description}  ·  $versionString"

        // Clear the switch listener to prevent recycled views from triggering it.
        enabledSwitch.setOnCheckedChangeListener(null)

        // Set the switch status.
        enabledSwitch.isChecked = userscript.enabled

        // Update the enabled status when the switch is toggled.
        enabledSwitch.setOnCheckedChangeListener { _, isChecked ->
            userscriptManager.setEnabled(userscript.fileName, isChecked)
        }

        // Return the modified view.
        return newView
    }
}
