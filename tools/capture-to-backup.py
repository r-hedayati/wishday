"""One-off: turn a prototype capture (data/fb-birthdays-*.json + data/photos/) into a
Backup File (format 1) the app can import. Equivalent to a first Facebook Sync:
every friend is new, Reminders off. Output stays in data/ (git-ignored, private).

Usage: python3 -I tools/capture-to-backup.py data/fb-birthdays-2026-12-11.json data/photos data/seed-backup.zip
"""
import json, os, sys, zipfile

capture, photos_dir, out = sys.argv[1:4]
friends, photos = [], {}
for i, f in enumerate(json.load(open(capture))["friends"], start=1):
    friends.append({
        "id": i, "name": f["name"], "month": f["month"], "day": f["day"],
        "birthYear": f.get("year"), "reminderOn": False, "personalReminderTime": None,
        "facebookId": f["id"], "profileLink": f.get("profileUrl"),
        "facebookPhotoUrl": f.get("photoUrl"), "leftFacebook": False, "ownerEdits": [],
    })
    p = os.path.join(photos_dir, f"{f['id']}.jpg")
    if os.path.isfile(p):
        photos[f"{i}-facebook.jpg"] = open(p, "rb").read()

with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("friends.json", json.dumps({"format": 1, "friends": friends}, indent=2, ensure_ascii=False))
    z.writestr("settings.json", json.dumps({"defaultReminderTime": "09:00", "syncSchedule": "MONTHLY"}, indent=2))
    for name, data in photos.items():
        z.writestr("photos/" + name, data)
print(f"{len(friends)} friends, {len(photos)} photos -> {out}")
