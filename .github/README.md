<p align="center">
  <img src="/.github/beacon/banner-lumitube.jpg" alt="LumiTube" width="640">
</p>

<p align="center">
  <b>LumiTube: SmartTube, restyled for the living room.</b><br>
  An unofficial build of <a href="https://github.com/yuliskov/SmartTube">SmartTube</a> with a cleaner TizenTube-style look,
  a new player, seven colour themes, a settings page you can use from the couch and simple account switching.
  Made to sit alongside the beacon launcher.
</p>

<p align="center">
  <a href="https://github.com/antgash/SmartTube-Beacon/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/antgash/SmartTube-Beacon?label=latest&color=E52D50"></a>
  <a href="https://github.com/yuliskov/SmartTube"><img alt="Based on SmartTube" src="https://img.shields.io/badge/based%20on-SmartTube-555"></a>
  <img alt="Follows upstream every 6 hours" src="https://img.shields.io/badge/follows%20upstream-every%206h-C070E0">
</p>

---

## Before and after

| Official SmartTube | LumiTube |
|:---:|:---:|
| ![Official SmartTube home](/.github/beacon/before-home.jpg) | ![LumiTube home](/.github/beacon/home.jpg) |
| ![Official SmartTube player](/.github/beacon/before-player.jpg) | ![LumiTube player](/.github/beacon/player.jpg) |

Everything SmartTube does still works the same: SponsorBlock, 8K, 60fps, HDR, live chat, and no Google services needed.
This fork only changes how it looks, how it feels on a remote, and how it gets updated.

## What's different

### ✨ A logo that hides the loading
When you open LumiTube, its logo plays for about a second with a short chime, at your TV's media volume, while Home
loads underneath. The play button pops in, the rings ripple out and "Lumi" and "Tube" slide in. When the logo lifts,
your profile picture and the first thumbnails are already there. Any button skips it.

### 📺 A new home screen
![Side menu open](/.github/beacon/menu-open.jpg)

- **Slim icon rail** on the left. It slides open into a full menu with names, like TizenTube, and pushes the rows aside instead of covering them.
- **One search pill with the mic inside** at the top, next to your profile picture, with the clock and the LumiTube mark on the right.
- **Top bar stays put** while you scroll, so search and accounts are always one press away.
- **Boxless video cards** with rounded corners and a soft shaded panel behind the title. Views and time get small icons, and long titles wrap to two lines instead of scrolling.
- **Rows scroll by whole thumbnails**. *Thumbnails shown* (6 down to 2, halves included) and *Video text scale* sit right under Color scheme.
- **Rearrange the side menu in place**, like beacon's dock. Sections you turn on appear where they are on the settings page, and Settings always stays last.
- **Navigation sounds that match beacon's**, with Android's own clicks kept quiet while they're on.

### 🎨 Seven themes, picked with a live preview
![All seven themes](/.github/beacon/themes.jpg)

Charcoal, Midnight blue, Plum, Deep teal, Wine, Espresso and OLED black. Each one tints the side menu highlight,
search bar and player, and the background fades softly to black. OLED black stays pure black. The LumiTube mark looks the same in every theme.

![Colour scheme picker](/.github/beacon/color-picker.jpg)

Settings › Color scheme opens a panel with a big preview of each theme. Pick one and LumiTube restarts itself
to apply it, with no "please restart the app" message.

### ⚙️ Settings you can use from the couch
- **Two-pane settings page**: the sections on the left, and the focused section's settings on the right.
- **Change things right there**: switches flip in place, lists open under their row, and Left or Back returns to the list. No pop-ups stacked on pop-ups.
- **Long-press menus** open as a rounded side sheet with icons, in your theme colour. Other settings panels match it.
- **Updates show up in the side menu**: when a new version is ready, an Update item opens a card with what's new, *Install* and *Later*.

### ▶️ A new player overlay
![Player overlay in the Plum theme](/.github/beacon/player-plum.jpg)

- **Floating panel** at the bottom instead of controls spread across the screen.
- **Title, channel, views, likes, clock and stream quality at the top**. Long titles wrap to three lines.
- **Every button in one row**, grouped into rounded capsules: channel picture first, then previous / play / next,
  like and playlists, quality / speed / captions / repeat, then chat, search, picture-in-picture and stats.
  When they don't all fit, the row slides sideways as you move.
- **Chapter name** shows between the elapsed and remaining time.
- The panel and buttons **follow your theme colour**. The progress bar stays red.

### 📡 Channel and playlist pages
- **Channel page top**: the channel's picture and name, subscriber count, and Subscribe and Block buttons, with Home's search pill and settings at the right.
- **Playlist page**: the playlist's name stays pinned at the top, with its cards centred below.

### 👥 Accounts made simple
![Account menu and phone sign-in](/.github/beacon/accounts.jpg)

- Pressing your **profile picture opens an account menu**: every signed-in account with a tick on the current one,
  Guest, Add an account and Account settings.
- **Add an account** shows a QR code and a short code for yt.be/activate. Sign in on your phone and the TV switches to the new account by itself.
- **Signed out?** Every section that needs an account shows the sign-in steps, code and QR right on the page.
- **With beacon**, each beacon profile can have its own LumiTube account, and settings stay separate by default.

### 🏠 On your TV's home screen
LumiTube publishes your Recommended videos (up to 20, no Shorts, skipping what you've watched or blocked) to the TV's
Continue watching row and beacon's home screen, marked with the account they came from. You can turn this off in Settings › General.

### 🔧 Under the hood
- **Playback starts sooner**: when a video tile stays focused for a moment, its streams are looked up in the background.
- **Steadier streams by default**: the OkHttp network engine is on and automatic "network error fixing" is off.
- **Sharp icons**: the LumiTube mark (a play button with a white star in soft rings) is drawn for each screen density,
  with a matching TV banner. The TV's recent apps list shows the right name and icon.
- **Always up to date**: a GitHub workflow merges official SmartTube every 6 hours and builds a new version whenever it changes.
  Our changes ride on top.
- **Its own update channel**: LumiTube's built-in *Check for updates* and the beacon launcher both read this fork's releases.
  Versions look like `33.07.297` (the SmartTube version, then our build number). New builds are tested first, then released to everyone.
- **Signed with the beacon key**, the same key as the other beacon apps.

## Install

**From beacon:** Menu › Updates & downloads › *LumiTube*.

**By hand:** grab the APK from the [latest release](https://github.com/antgash/SmartTube-Beacon/releases/latest).
`universal` works on every device. `arm64-v8a`, `armeabi-v7a` and `x86` are smaller downloads if you know which one your TV needs.

It shows up as **LumiTube** and has its own app id (`org.smarttube.beacon`), so it installs **next to official SmartTube**
(stable or beta). You don't need to uninstall anything.

> [!IMPORTANT]
> **Coming from a build of this fork older than `32.97.133`?** Those used official SmartTube's app id (`org.smarttube.stable`),
> so LumiTube is a separate app and starts fresh:
> 1. In the old app, back up your settings (Settings › Backup/Restore), or plan to sign in again.
> 2. Install LumiTube, then restore the backup or sign in.
> 3. If beacon's streaming row showed SmartTube, pick LumiTube again in beacon: Features › Streaming row › Contents.
> 4. Uninstall the old app once you're happy.
>
> Builds from `32.97.133` on (called SmartTube beacon, then Lumen Tube) are the same app, and update to LumiTube in place.

After that, updates arrive through LumiTube's own update check or beacon.

## Credits

LumiTube is a fork of SmartTube. All the real work is **[yuliskov](https://github.com/yuliskov)'s and the SmartTube contributors'**.
This is an unofficial fork, not affiliated with or supported by the SmartTube project, so please don't send them bug reports about this build.
If you enjoy SmartTube, consider [supporting the original project](https://github.com/yuliskov/SmartTube#donation).

The restyle takes inspiration from [TizenTube](https://github.com/reisxd/TizenTube). Licensed MIT, like SmartTube.
The original README is in [README.md](/README.md).
