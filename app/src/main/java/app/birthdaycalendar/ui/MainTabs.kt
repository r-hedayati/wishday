package app.birthdaycalendar.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import app.birthdaycalendar.R

enum class Tab { UPCOMING, CLOSE_FRIENDS, CALENDAR }

/** Bottom bar switching between the Upcoming list, the Close Friends and the Calendar. */
@Composable
fun MainTabs(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == Tab.UPCOMING,
            onClick = { onSelect(Tab.UPCOMING) },
            icon = { Icon(painterResource(R.drawable.ic_cake), contentDescription = null) },
            label = { Text("Upcoming") },
        )
        NavigationBarItem(
            selected = selected == Tab.CLOSE_FRIENDS,
            onClick = { onSelect(Tab.CLOSE_FRIENDS) },
            icon = {
                Icon(if (selected == Tab.CLOSE_FRIENDS) Icons.Filled.Star else Icons.Outlined.Star, contentDescription = null)
            },
            label = { Text("Close Friends") },
        )
        NavigationBarItem(
            selected = selected == Tab.CALENDAR,
            onClick = { onSelect(Tab.CALENDAR) },
            icon = { Icon(Icons.Outlined.DateRange, contentDescription = null) },
            label = { Text("Calendar") },
        )
    }
}
