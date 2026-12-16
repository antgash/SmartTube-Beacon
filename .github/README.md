<p align="center">
  <img src="/.github/beacon/banner.png" alt="SmartTube beacon" width="640">
</p>

<p align="center">
  <b>SmartTube, restyled for the living room.</b><br>
  An unofficial build of <a href="https://github.com/yuliskov/SmartTube">SmartTube</a> with a cleaner TizenTube-style look,
  a new player, seven colour themes and simple account switching. Made to sit alongside the beacon launcher.
</p>

<p align="center">
  <a href="https://github.com/antgash/SmartTube-Beacon/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/antgash/SmartTube-Beacon?label=latest&color=E52D27"></a>
  <a href="https://github.com/yuliskov/SmartTube"><img alt="Based on SmartTube" src="https://img.shields.io/badge/based%20on-SmartTube-555"></a>
  <img alt="Follows upstream every 6 hours" src="https://img.shields.io/badge/follows%20upstream-every%206h-8FD3FE">
</p>

---

## Before and after

| Official SmartTube | SmartTube beacon |
|:---:|:---:|
| ![Official SmartTube home](/.github/beacon/before-home.jpg) | ![SmartTube beacon home](/.github/beacon/home.jpg) |
| ![Official SmartTube player](/.github/beacon/before-player.jpg) | ![SmartTube beacon player](/.github/beacon/player.jpg) |

Everything SmartTube does still works the same: SponsorBlock, 8K, 60fps, HDR, live chat, no Google services needed.
This fork only changes how it looks, how it feels on a remote, and how it gets updated.

## What's different

### 📺 A new home screen
![Side menu open](/.github/beacon/menu-open.jpg)

- **Slim icon rail** on the left that slides open into a full menu with names, like TizenTube.
- **Search bar and mic at the top**, next to your profile picture, with the clock and the SmartTube beacon mark on the right.
- **Top bar stays put** while you scroll, so search and accounts are always one press away.
- **Bigger, boxless video cards** with rounded corners and tighter rows, so more fits on screen.
- **New outline icon set** for every section, and holding Up stops at Home instead of flying past it.

### 🎨 Seven themes, picked with a live preview
![All seven themes](/.github/beacon/themes.jpg)

Charcoal, Midnight blue, Plum, Deep teal, Wine, Espresso and OLED black. Each one tints the side menu highlight,
search bar, top-bar mark and the player, and the background fades softly to black. OLED black stays pure black.

![Colour scheme picker](/.github/beacon/color-picker.jpg)

Settings › Color scheme opens a panel with a big preview of each theme. Pick one and SmartTube restarts itself
to apply it. No "please restart the app" message, and the same goes for changing the video grid size.

### ▶️ A new player overlay
![Player overlay in the Plum theme](/.github/beacon/player-plum.jpg)

- **Floating panel** at the bottom instead of controls spread across the screen.
- **Title, channel, views, likes, clock and stream quality at the top**, wrapping to three lines for long titles.
- **Every button in one row**, grouped into rounded capsules: channel picture first, then previous / play / next,
  like and playlists, quality / speed / captions / repeat, then chat, search, picture-in-picture and stats.
  When they don't all fit, the row slides sideways as you move.
- **Chapter name** shows between the elapsed and remaining time.
- The panel and buttons **follow your theme colour**. The progress bar stays red.

### 👥 Accounts made simple
![Account menu and phone sign-in](/.github/beacon/accounts.jpg)

- Pressing your **profile picture opens an account menu**: every signed-in account with a tick on the current one,
  Guest, Add an account and Account settings. It no longer cycles through accounts (and drops you to a sign-in page) on each press.
- **Add an account** shows a QR code and a short code for yt.be/activate. Sign in on your phone and the TV switches to the new account by itself.

### ⚙️ Under the hood
- **Playback starts sooner**: when a video tile stays focused for a moment, its streams are looked up in the background.
- **Steadier streams by default**: the OkHttp network engine is on and automatic "network error fixing" is off.
- **Smooth icons everywhere**: a red SmartTube TV in beacon's pulse rings, drawn per screen density so launchers don't make it jagged,
  plus a matching TV banner. The TV's recent apps list shows the right name and icon.
- **Always up to date**: a GitHub workflow merges official SmartTube every 6 hours and builds a new release whenever it changes.
  Our changes ride on top.
- **Its own update channel**: SmartTube's built-in *Check for updates* and the beacon launcher both read this fork's releases.
  Versions look like `32.97.114` (SmartTube version, then our build number).
- **Signed with the beacon key**, the same key as the other beacon apps.

## Install

**From beacon:** Menu › Updates & downloads › *Download SmartTube*.

**By hand:** grab the APK from the [latest release](https://github.com/antgash/SmartTube-Beacon/releases/latest).
`universal` works on every device. `arm64-v8a`, `armeabi-v7a` and `x86` are smaller downloads if you know which one your TV needs.

It shows up as **SmartTube beacon** and has its own app id (`org.smarttube.beacon`), so it installs **next to official SmartTube**
(stable or beta). Nothing needs uninstalling.

> [!IMPORTANT]
> **Coming from an older build of this fork?** Builds before `32.97.133` used official SmartTube's app id (`org.smarttube.stable`).
> The new build is a separate app, so it starts fresh:
> 1. In the old app, back up your settings (Settings › Backup/Restore), or just plan to sign in again.
> 2. Install SmartTube beacon, then restore the backup or sign in.
> 3. If beacon's streaming row showed SmartTube, pick it again in beacon: Features › Streaming row › Contents.
> 4. Uninstall the old one once you're happy.

After that, updates arrive through SmartTube's own update check or beacon.

## Credits

All the real work is **[yuliskov](https://github.com/yuliskov)'s and the SmartTube contributors'**. This is an unofficial fork,
not affiliated with or supported by the SmartTube project, so please don't send bug reports about this build to them.
If you enjoy SmartTube, consider [supporting the original project](https://github.com/yuliskov/SmartTube#donation).

The restyle takes inspiration from [TizenTube](https://github.com/reisxd/TizenTube). Licensed MIT, like SmartTube.
The original README is in [README.md](/README.md).
