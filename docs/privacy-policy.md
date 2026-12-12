# Umbreon privacy policy

_Last updated: 11 December 2026_

Umbreon is a home screen (launcher) for Android. It does not collect, store remotely, share or sell
any personal or device data. It has **no internet permission**, so it cannot send anything off your
phone; every build checks this and fails if a network permission ever appears.

There are no accounts, ads, analytics, crash reporters, trackers or cloud backups.

## What stays on your phone

Everything Umbreon knows is kept in its own private storage on your phone and removed when you
uninstall it: your layout, dock, folders, hidden apps, gestures, theme and other settings, and how
often you open apps (used to rank search results).

## Optional features and the permissions they use

Each of these is off until you turn it on, and Android asks you first.

- **Contacts (`READ_CONTACTS`).** If you turn on contact search, names and numbers are read on the
  phone only to show matches while you type. They are never saved by Umbreon, exported or sent.
- **Phone calls (`CALL_PHONE`).** Lets you call a contact from search with one tap.
- **Notification access.** For unread badges and notification previews in the long-press menu.
  Counts and previews are held in memory only and never written to storage.
- **Accessibility service ("Umbreon gestures").** Only performs system actions you assign to
  gestures: lock the screen, open notifications or quick settings, and show recent apps. It asks for
  no accessibility events and cannot read what is on your screen.
- **Biometrics (`USE_BIOMETRIC`).** Uses the system fingerprint or face prompt to unlock hidden
  apps. Umbreon never sees your biometric data; Android only tells it whether you passed.
- **Widgets and Private Space (`BIND_APPWIDGET`, `ACCESS_HIDDEN_PROFILES`).** Needed to host
  widgets and to list Private Space apps while you have it unlocked.
- **Uninstall requests (`REQUEST_DELETE_PACKAGES`).** Lets "Uninstall" in an app's menu open
  Android's own uninstall confirmation. Umbreon cannot remove anything without you confirming there.
- **Setting the wallpaper (`SET_WALLPAPER`).** Used only when you choose "Wallpaper from your
  photos". You pick the picture in Android's photo picker, which gives Umbreon that one picture and
  nothing else; Umbreon keeps a private copy so it can be included in an icons and wallpaper zip.

## Backups

Backup writes a settings file only to a folder you pick, and restore reads only a file you pick.
Icons you made from your pictures, and a wallpaper set from your photos, can be exported on request
as a zip to a place you pick, and imported from one.
Android's own cloud backup is turned off for Umbreon.

## Children

Umbreon is not directed at children and collects no data from anyone.

## Changes and contact

Changes to this policy are published in this file in the
[Umbreon repository](https://github.com/sagniKdas53/umbreon-launcher). For questions, open an issue
there.
