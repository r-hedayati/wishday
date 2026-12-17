# Birthday Calendar

A personal Android app that shows the birthdays of the owner's friends and reminds the owner of them.

## Language

### People

**Friend**:
Any person whose Birthday the app tracks, whether family, coworker or actual friend.
_Avoid_: Person, Contact, Entry

**Close Friend**:
A Friend the owner has starred. A Close Friend gets a Week-ahead Reminder, with their Gift Ideas, whether or not their own Reminder is on; starring someone never turns that on. Only the owner sets this; a Facebook Sync never changes it. All Close Friends are listed together on the Close Friends page.
_Avoid_: Favourite, VIP, Starred friend

**Gift Ideas**:
The owner's own free-text notes about what to give a Close Friend. They are never taken from Facebook.
_Avoid_: Notes (too general), Wishlist

**Contact**:
An entry in the phone's own Android Contacts. A Friend may be linked to a Contact, but the two are not the same thing.
_Avoid_: Using "Contact" to mean a Friend

**Facebook ID**:
The permanent number Facebook gives each person. It is what identifies the same Facebook friend from one Facebook Sync to the next.
_Avoid_: FB user, username

**Facebook Profile Link**:
The address used to open a Friend's Facebook profile. It can change whenever the person changes their username, so it never identifies a Friend.
_Avoid_: Using the link as identity

**Left Facebook**:
The status of a Friend who used to come from Facebook but no longer appears there (unfriended, deactivated or birthday hidden). The Friend and their last known Birthday are kept.
_Avoid_: Deleted, Removed, Inactive

**Friend Photo**:
The single picture shown for a Friend. It is the owner's own pick if one exists, otherwise the Facebook profile photo, otherwise the Contact's photo, otherwise the Friend's initials.
_Avoid_: Avatar, Profile pic

### Facebook Sync

**Facebook Sync**:
A visible session, started by the owner, in which the app reads Facebook's birthday information through the owner's own logged-in Facebook session.
_Avoid_: Scrape, Import, Fetch

**Sync Preview**:
The list of changes a Facebook Sync found (new Friends, changed Birthdays, Friends who Left Facebook). It is shown for the owner to apply or discard, and nothing changes until they apply it.
_Avoid_: Diff, Review

**Incomplete Sync**:
A Facebook Sync that found no Friends in a month that had Friends from Facebook before, or noticeably fewer Friends overall. It may still add Friends and update Birthdays, but it never marks anyone as Left Facebook.
_Avoid_: Failed sync, Partial sync

**Owner Edit**:
A change the owner made by hand to a Friend's field. A Facebook Sync never overwrites an Owner Edit.
_Avoid_: Override, Manual change

**Sync Schedule**:
How often a Facebook Sync falls due: Off, Monthly (the default) or Every 3 months. A due sync only prompts the owner; it never runs on its own.

**Contacts Import**:
A one-off action, started by the owner, that turns chosen Contacts into Friends, with their Contact photos. Contacts with a birthday are added as they are, after the owner confirms any possible duplicates. Contacts without one are offered only if not already in the app, and the owner types each one's Birthday before it is added, since every Friend has a Birthday.

### Dates

**Birthday**:
The day and month on which a Friend is celebrated each year. It never requires a year.
_Avoid_: Birth date, DOB

**Birth Year**:
The optional year a Friend was born. When it is known, the app can state the age the Friend is turning.
_Avoid_: Age (age is derived, never stored)

**Shamsi Date**:
A date shown in the Hijri Shamsi (Solar Hijri) calendar, written in Persian script. It is only a way of showing a date; a Birthday is always a Gregorian day and month.
_Avoid_: Jalali birthday, Persian birthday

**Leap-day Birthday**:
A Birthday on Feb 29. In years that are not leap years it is observed on Feb 28.

### Reminders

**Reminder**:
A notification on a Friend's Birthday. Each Friend has a Reminder switch, off by default. A Reminder fires only on the Birthday itself; the one advance notice is the Week-ahead Reminder for Close Friends.
_Avoid_: Alert, Alarm, Notification (for the domain concept)

**Week-ahead Reminder**:
A notification seven days before a Close Friend's Birthday, at the same time of day as their Reminder, carrying their Gift Ideas. It does not depend on the Reminder switch.
_Avoid_: Early reminder, Advance alert

**Default Reminder Time**:
The time of day at which Reminders fire for every Friend who has no time of their own.

**Personal Reminder Time**:
A time of day set for one Friend that replaces the Default Reminder Time for that Friend.
_Avoid_: Custom time, Override

### Safekeeping

**Backup File**:
A single, deliberately unencrypted file holding all Friends, settings and Friend Photos. The owner exports it and keeps it wherever they choose, and importing it restores the app.
_Avoid_: Export, Snapshot, Archive
