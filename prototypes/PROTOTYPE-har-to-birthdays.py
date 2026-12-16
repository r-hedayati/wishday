"""PROTOTYPE: throwaway. Not app code.

Reads a HAR saved from DevTools (Network tab) on facebook.com/events/birthdays/,
pulls every friend with a birthdate out of the page's /api/graphql/ responses,
merges them into an existing capture JSON, and prints how many friends there
are per month. It exists to recover birthdays the console script missed
because the page fetched them before the script was pasted.

    python3 -I prototypes/PROTOTYPE-har-to-birthdays.py data/<file>.har data/fb-birthdays-2026-12-11.json
"""
import json
import re
import sys


def parse_birthdate(bd):
    if isinstance(bd, dict) and bd.get("day") and bd.get("month"):
        return {"day": int(bd["day"]), "month": int(bd["month"]), "year": int(bd["year"]) if bd.get("year") else None}
    if isinstance(bd, str):
        m = re.fullmatch(r"(\d{1,2})/(\d{1,2})(?:/(\d{4}))?", bd)
        if m:
            return {"month": int(m[1]), "day": int(m[2]), "year": int(m[3]) if m[3] else None}
    return None


def walk(root, found):
    stack = [root]
    while stack:
        o = stack.pop()
        if isinstance(o, list):
            stack.extend(o)
        elif isinstance(o, dict):
            if "birthdate" in o or "birthday" in o:
                bd = parse_birthdate(o.get("birthdate", o.get("birthday")))
                if bd and isinstance(o.get("name"), str):
                    pic = o.get("profile_picture") or o.get("profilePicture") or {}
                    rec = {
                        "id": o.get("id"),
                        "name": o["name"],
                        "profileUrl": o.get("profile_url") or o.get("url"),
                        "photoUrl": pic.get("uri") if isinstance(pic, dict) else None,
                        **bd,
                    }
                    found[rec["id"] or rec["profileUrl"] or rec["name"]] = rec
            stack.extend(o.values())


def ingest_text(text, found):
    text = re.sub(r"^for \(;;\);", "", text or "")
    for line in text.split("\n"):
        line = line.strip()
        if line[:1] in "{[":
            try:
                walk(json.loads(line), found)
            except json.JSONDecodeError:
                pass


def main(har_path, capture_path):
    har = json.load(open(har_path, encoding="utf-8"))
    from_har = {}
    graphql = 0
    for entry in har["log"]["entries"]:
        content = entry.get("response", {}).get("content", {})
        text = content.get("text")
        if text and content.get("encoding") == "base64":
            import base64
            text = base64.b64decode(text).decode("utf-8", "replace")
        if "/api/graphql" in entry["request"]["url"]:
            graphql += 1
        if text and "birthdate" in text:
            ingest_text(text, from_har)  # graphql responses and the page HTML's embedded JSON

    capture = json.load(open(capture_path, encoding="utf-8"))
    merged = {f["id"]: f for f in capture["friends"]}
    new = [f for k, f in from_har.items() if k not in merged]
    merged.update({k: f for k, f in from_har.items() if k not in merged})
    friends = sorted(merged.values(), key=lambda f: (f["month"], f["day"]))
    per_month = {m: sum(1 for f in friends if f["month"] == m) for m in range(1, 13)}

    print(f"HAR: {len(har['log']['entries'])} requests, {graphql} graphql, {len(from_har)} friends found")
    print(f"new vs capture: {len(new)}; merged total: {len(friends)}")
    print("per month:", per_month)

    capture["friends"] = friends
    capture["summary"]["total"] = len(friends)
    capture["perMonth"] = per_month
    capture["mergedFromHar"] = {"newFriends": len(new)}
    json.dump(capture, open(capture_path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    print(f"updated {capture_path}")


if __name__ == "__main__":
    main(*sys.argv[1:3])
