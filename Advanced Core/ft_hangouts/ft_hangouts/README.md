# ft_hangouts

Android contact book + SMS app for the 42 `ft_hangouts` subject.
Kotlin + plain Android SDK (no AndroidX/external libraries), own SQLite database.
Subject: `ft_hangout.pdf`.

## Features

- Contacts with 5 fields (name, phone, email, address, birthday) in an own SQLite DB; create/edit/delete.
- Homepage list; tap a contact for a labeled details/edit form, tap **chat** for the conversation.
- Send/receive SMS; history shows sent (right, theme text) and received (left); an open chat and the home list refresh when an SMS arrives.
- **⋮ → Themes** header color menu, persisted; EN (default) + FR following the system language.
- Background timestamp Toast on return; portrait/landscape; 42 icon.
- Bonus: call from the details screen; an unknown SMS sender becomes a contact.

## Code map

| File | Role |
|---|---|
| `MainActivity.kt` | Contact list, row wiring, SMS permissions, live SMS refresh |
| `BaseActivity.kt` | Background-time counter shared by all screens |
| `EditActivity.kt` | Details / create / edit / delete; chat + call |
| `ChatActivity.kt` | Conversation, bubble adapter, send, live refresh |
| `SmsReceiver.kt` | Incoming SMS, phone matching, unknown-number contact, `SmsBus` |
| `Db.kt` | SQLite helper |
| `Theme` (in `MainActivity.kt`) | Five-color palette + shared `⋮` popup |
| `res/`, `AndroidManifest.xml` | Layouts, drawables, EN/FR strings, icon; permissions + receiver |
| `build.gradle.kts`, `app/build.gradle.kts` | AGP 8.5.2, Kotlin 2.0.20, Gradle 8.7, Java 17, API 34/26 |
| `run.sh` | Emulator/build/install/reset helper |

## Data

`hangouts.db` (own tables, no system contacts):

```text
contacts(id, name, phone, email, address, birthday)
messages(id, contact_id, body, sent, at)
```

`sent=1` outgoing, `0` incoming; history ordered by `at, id`; deleting a contact deletes its messages; incoming numbers are normalized (spaces and French `+33`/`0033` prefixes are ignored) before matching; unknown senders are auto-created.

## How it works

- **Background** — `BaseActivity` counts started activities; 1→0 saves the time, 0→1 toasts clock + elapsed; rotation is skipped.
- **Theme** — `Theme.values` + one `PopupWindow` builder, saved in `SharedPreferences("app")`.
- **Chat** — custom adapter, `stackFromBottom`, `SmsBus` reload, contact re-read on resume.
- **SMS** — PDU parse, normalized match, store, ping resumed screens; plain SDK only.

## Run

If the shell predates the setup: `source ~/sgoinfre/$USER/android/env.sh`.

```bash
./run.sh                 # boot emulator, build, install
./run.sh --headless      # same, no emulator window
./run.sh assembleDebug   # build only
./run.sh clean           # clean build only
./run.sh --clean         # clean build + install
./run.sh --fresh         # clean build + install, then wipe app data/permissions
./run.sh --purge         # delete all generated/machine-local files (submission cleanup)
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. Normal runs keep data; `--fresh` resets it. `--purge` exits immediately and removes `app/build/`, `.gradle/`, `.kotlin/`, `.idea/`, `local.properties`, `.DS_Store` — leaving only source, wrapper, docs.

## Test SMS

```bash
adb emu sms send 0612345678 "hello from outside"
```

An unknown number becomes a contact; an open chat or the home list updates immediately.

## Notes

- `minSdk 26`, `compileSdk`/`targetSdk 34`, Java 17.
- SMS permissions are requested on first launch (`SEND_SMS` + `RECEIVE_SMS`; no `READ_SMS`).
- Tested with Android Studio, SDK 34 and the `ft_hangouts` AVD (Pixel 6, API 34)

## Verified

Build/install, CRUD, details/chat, send/receive + live refresh, background Toast, rotation without a false Toast, normalized phone matching, delete confirmation/cascade. No crashes.
