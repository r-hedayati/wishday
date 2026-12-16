# Facebook birthdays come from a Facebook Sync the owner watches, not from the official API

Facebook's Graph API cannot provide friends' birthdays. `/me/friends` returns only friends who have also logged into the same app, and `birthday` additionally needs each friend to grant permission. Facebook's birthday .ics export was removed in 2019, and "Download Your Information" does not include friends' birthdays. So the app loads Facebook's own birthdays page (`facebook.com/events/birthdays/`) in an in-app browser, using the owner's own logged-in session. It scrolls through the page and captures the data the page itself receives. All changes are shown in a Sync Preview, and nothing is applied until the owner confirms.

This is acceptable only because the app is personal and sideloaded, never published. Reading Facebook this way is against Meta's Terms, the risk to the owner's Facebook account is the owner's to accept, and Google Play would reject the app.

## Considered Options

- **Graph API**: rejected. It returns nothing for friends who never use the app.
- **Silent background scraping**: rejected. It is more likely to be flagged as a bot, and it fails invisibly when Facebook asks for login or a security check.
- **Scripted email/password login** (as in fb2cal): rejected. Facebook has forced a two-step check on scripted logins since about mid-2025, which broke that tool. The owner logs in once inside the in-app browser, and the app keeps only the session, never the password.
- **The app calling Facebook's internal data service directly**: rejected in favour of capturing what the page itself loads. To Facebook it looks like ordinary browsing, and when internal names change only the reading step breaks.

## Consequences

- Facebook changes its page without notice, so a sync must be able to fail safely: it reports that it could not read the page and leaves existing Friends, Reminders and the widget untouched.
- Syncs are infrequent (monthly by default) and always started by the owner from a notification or the "Sync now" button.
- Profile photo links expire, so photos are downloaded and stored on the phone.
