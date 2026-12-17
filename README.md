# Blap Android

The Android app for **[Blap](https://github.com/Enkimin/blap)**, a cozy, Discord-style social
client for [Matrix](https://matrix.org).

Blap Android is a fork of [Element X Android](https://github.com/element-hq/element-x-android)
(Jetpack Compose UI on the [Matrix Rust SDK](https://github.com/matrix-org/matrix-rust-sdk)).
The protocol, encryption, and sync engine are untouched upstream code. The app on top is
rebuilt to match Blap's desktop experience. It works with any Matrix homeserver, and no
homeserver is hardcoded.

## What's different from Element X

- **Discord-style home**: a server rail showing your top-level spaces, and a chat list grouped
  into collapsible **Text / Voice / Direct Messages** sections. Rooms that live in a server
  stay out of Home.
- **Arrange it your way**: choose "Arrange channels" from a chat's long-press menu or a section
  header, then drag chats by their handle; the Done button stays at the top while you scroll.
  Create your own sections, move chats into them, rename or delete them from the section
  header, and move sections up or down.
- **In-chat search**: a search icon in every room with **Text / Images / Links** tabs, and
  results that jump straight to the message. The chat-list search also finds messages across
  rooms, using an index kept on your phone.
- **Google-free push**: notifications arrive over a built-in [ntfy](https://ntfy.sh)
  connection, to Blap's server or one you choose, or through any UnifiedPush distributor app
  you install. No Firebase and no
  Google Play Services.
- **Spoilers**: Discord's `||spoiler||` syntax, plus a spoiler toggle on image and video
  uploads that Blap desktop understands too.
- **Bridge-aware DMs**: chats bridged from Discord, Telegram, WhatsApp, Signal, Slack, IRC and
  XMPP (through mautrix and friends) get a network badge in the DM list, and their
  notifications are labelled and colored by network.
- **Starred DMs**: star the conversations you care about and flip the DM section to starred
  only.
- **Pending invites pinned**: new chat requests sit at the top of the list so they can't be
  missed.
- **Voice channels**: rows show who is in the call before you join.
- **Themes**: the same 12 skins as Blap desktop, six dark and six light.
- **Threads**: on by default, with the reply summary, thread screen and thread list drawn in
  your Blap theme.
- **Small things**: "Mark as read" and "Mark all as read" in the
  long-press menus, proper code blocks you can scroll and copy, and "call started" pings kept
  out of the timeline.
- **No telemetry**: analytics and crash reporting are not part of the build.
- **Self-updating**: the app checks GitHub for new releases and offers them itself, or let
  [Obtainium](https://obtainium.imranr.dev) handle it (see below).

## What to expect

Blap is a small independent project. Before you install it, it helps to know:

- **Android 7.0 or newer.** The universal APK is about 345 MB.
- **It installs next to Element X**, as a separate app with its own login.
- **Built-in push goes through the maintainer's ntfy server** (`blappush.utn.lol`) unless you
  change it. That server sees room and event IDs and timing, never message content. To use
  your own ntfy server, set it under Settings → Notifications → Advanced → Push server. You
  can also install a UnifiedPush distributor app and pick it on the same screen.
- **Built-in push keeps a permanent notification** and needs the battery-optimization
  exemption to stay connected.
- **Your layout stays on the device.** Chat order, custom sections and collapsed sections
  don't sync to your other devices or to desktop.
- **The Direct Messages section only appears on Home**, not inside a server.
- **Message search fills in over time.** New messages are indexed as they arrive. Older
  history is added in the background while the phone is charging on Wi-Fi.
- **Media spoilers only blur in Blap.** Other Matrix clients show the image or video normally.
- **Bridge badges are a best guess** from the other person's user ID.
- **Some Element X features are gone**: "Report a problem", the follow-system light/dark
  setting (you pick a skin instead), native calls (calls use the bundled Element Call), and
  Android Auto (notifications no longer show on a car screen; its manifest entry carries a
  Google Play services name, and Blap ships nothing Google-labelled).

## Download

### Obtainium (recommended)

[Obtainium](https://obtainium.imranr.dev) installs Blap straight from the GitHub releases and
keeps it up to date. Tap the badge on your phone:

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22lol.utn.blap%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FEnkimin%2Fblap-android%22%2C%22author%22%3A%22Enkimin%22%2C%22name%22%3A%22Blap%22%7D"><img src="docs/images/badge_obtainium.png" alt="Get it on Obtainium" height="64"></a>

To add it by hand instead, paste `https://github.com/Enkimin/blap-android` into Obtainium's
**Add App** screen.

### Zapstore

Blap is listed on [Zapstore](https://zapstore.dev), the Nostr-based app store: search for
**Blap** in the Zapstore app. The listing is published from the same GitHub releases and
carries a proof that ties the APK's signing key to the developer's Nostr key. The listing is
described by [`zapstore.yaml`](zapstore.yaml).

### Direct APK

Grab the latest `blap-android-X.Y.Z-universal-release.apk` from the
**[Releases page](https://github.com/Enkimin/blap-android/releases)** and sideload it. The app
checks GitHub for new releases itself and offers them when they are out.

### First run

Allow "install unknown apps" for Obtainium, your browser, or your file manager when Android
asks. Blap asks for the same permission the first time it installs an update for you. Then tap
the battery-optimization banner in the app so notifications keep arriving in the background.

### Help test Blap

Want changes as they land, and to help catch bugs before a release? Turn on
**Settings → Get dev builds**. Blap then offers the test builds made between releases (versions
like `1.2.5-dev.2`) through its own update prompt, and you can turn it off again at any time.

- Dev builds can have rough edges. If something breaks, please
  [open an issue](https://github.com/Enkimin/blap-android/issues) and say which build you are on.
- If Obtainium updates Blap for you, tick **Include prereleases** for Blap there instead.
- Zapstore only carries full releases.
- The desktop app has the same choice under Settings → Help & About.

## How Blap is built

Blap's code is written with [Claude](https://claude.com/claude-code), Anthropic's AI coding
assistant, directed by a human maintainer who decides what gets built and how it should work.

- **Tested by a human.** Every release is used and checked by the maintainer on a real phone
  before it ships.
- **Quality-checked by Claude.** Claude also reviews changes, runs builds, and runs the unit
  tests.
- **Automated tests.** The unit tests inherited from Element X have been revised to match
  Blap's behaviour, and Blap's own features (the updater, built-in push, room list sections,
  in-room search, spoilers) have tests of their own. Run them with
  `./gradlew testDebugUnitTest`. The media upload tests need their sample files from Git LFS.

If something is broken, please [open an issue](https://github.com/Enkimin/blap-android/issues).

## Building

Requires JDK 21 and the Android SDK (compileSdk 37):

```bash
./gradlew assembleFdroidRelease
```

APKs land in `app/build/outputs/apk/fdroid/release/` as `app-fdroid-universal-release.apk`
(release files are renamed by hand). The `fdroid` flavor is the Blap build, with no Google
bits.

## Source and mirrors

Downloads and issues live on GitHub at
[Enkimin/blap-android](https://github.com/Enkimin/blap-android). The project's home page is
[blap.utn.lol](https://blap.utn.lol).

## Related repos

- **[blap](https://github.com/Enkimin/blap)** — the desktop app (fork of Element Web/Desktop)
- **[blap-element-call](https://github.com/Enkimin/blap-element-call)** — the in-call UI (fork of Element Call)

## License & credits

Blap Android is a fork of **element-x-android** (© New Vector Ltd and contributors) and keeps
its **AGPL-3.0-only** licensing. This is an independent fork, not affiliated with or endorsed
by Element.
