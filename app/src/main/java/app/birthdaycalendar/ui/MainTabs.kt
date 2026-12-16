package app.birthdaycalendar.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import app.birthdaycalendar.R

/** Bottom bar switching between the Upcoming list and the Calendar. */
@Composable
fun MainTabs(calendarSelected: Boolean, onUpcoming: () -> Unit, onCalendar: () -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = !calendarSelected,
            onClick = onUpcoming,
            icon = { Icon(painterResource(R.drawable.ic_cake), contentDescription = null) },
            label = { Text("Upcoming") },
        )
        NavigationBarItem(
            selected = calendarSelected,
            onClick = onCalendar,
            icon = { Icon(Icons.Outlined.DateRange, contentDescription = null) },
            label = { Text("Calendar") },
        )
    }
}
