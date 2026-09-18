# Blap Android

The Android app for **[Blap](https://git.utn.lol/enki/blap)** — a cozy, Discord-style social
client for [Matrix](https://matrix.org).

Blap Android is a fork of [Element X Android](https://github.com/element-hq/element-x-android)
(Jetpack Compose UI on the [Matrix Rust SDK](https://github.com/matrix-org/matrix-rust-sdk)).
The protocol, encryption, and sync engine are untouched upstream code — the app on top is
rebuilt to match Blap's desktop experience. It works with any Matrix homeserver; nothing is
hardcoded to any particular server.

## What's different from Element X

- **Discord-style home** — a space (server) rail with root spaces only, and the chat list
  grouped into collapsible **Text / Voice / Direct Messages** sections with per-server
  drag-to-arrange ordering. Rooms that live in a server stay out of Home.
- **Your own sections** — create custom groups alongside Text / Voice / DMs, move chats into
  them from the long-press menu, rename or delete them from the section header, and reorder
  sections per server or on Home.
- **In-chat search** — search icon in every room, with Discord-style **Text / Images / Links**
  tabs; results jump straight to the message. Global message search lives in the chat-list
  search too, powered by a local full-text index over your decrypted history.
- **Google-free push** — notifications arrive over an embedded [ntfy](https://ntfy.sh)
  connection to Blap's own push server (or any UnifiedPush distributor you prefer). No
  Firebase, no Google Play Services required.
- **Spoilers & media spoilers** — Discord's `||spoiler||` syntax and a spoiler eye-toggle on
  image/video uploads, interoperating with Blap desktop.
- **Bridge-aware DMs** — Telegram / Discord / WhatsApp / Signal chats bridged via mautrix and
  friends get network badges in the DM list and network-labelled, network-colored
  notifications.
- **Starred DMs** — star the conversations you care about and flip the DM section to a
  starred-only view, per server.
- **Pending invites pinned** — new chat requests pin to the top of the DM section so they
  can't be missed.
- **Threads on by default**, voice-channel rows show who's in the call, and a slimmer,
  quieter UI throughout.
- **No telemetry** — analytics providers are compiled out of the app.
- **Self-updating** — the app checks this Gitea's releases and offers new versions itself;
  [Obtainium](https://github.com/ImranR98/Obtainium) works too, pointed at this repo.

## Download

Grab the latest `blap-android-X.Y.Z-universal-release.apk` from the
**[Releases page](https://git.utn.lol/enki/blap-android/releases)** and sideload it.
On first install, allow "install unknown apps" for your browser/file manager, and tap the
battery-optimization banner in the app so notifications survive the background.

Pre-release (`-devtest`) builds update to the matching full release like any other version.

## Building

Requires JDK 21 and the Android SDK (compileSdk 37):

```bash
./gradlew assembleFdroidRelease
```

APKs land in `app/build/outputs/apk/fdroid/release/`. The `fdroid` flavor is the Blap build —
no Google bits.

## Related repos

- **[blap](https://git.utn.lol/enki/blap)** — the desktop app (fork of Element Web/Desktop)
- **[blap-element-call](https://git.utn.lol/enki/blap-element-call)** — the in-call UI (fork of Element Call)

## License & credits

Blap Android is a fork of **element-x-android** (© New Vector Ltd and contributors) and keeps
its **AGPL-3.0-only** licensing. This is an independent fork, not affiliated with or endorsed
by Element.
