# 📋 Changelog

## [7.0.0-c] - Unreleased

### 🔄 Changed

* 🦀 Rewrite the whole app: Kotlin and Jetpack Compose for the interface, Rust for the blocking engine, the VPN DNS filter and the root processes. No C code is left
* Keep the look of every screen, on mobile and Android TV alike, as well as the screen transitions
* Replace the root web server (Mongoose) and the root DNS capture (tcpdump) with small Rust programs
* Generate the web server certificate on each device instead of shipping a shared one
* Keep your settings, lists and hosts sources when updating from 6.x, and keep reading 6.x backup files
* Retranslate the whole app and its help from scratch into 61 languages, with a consistent and natural tone
* Write the hosts file without holding every entry in memory
* Accept hosts sources of up to 128 MB and 4 million entries, and keep the VPN list in about a third of the memory
* Show the pre-release stage in the app name, such as "AdAway Alpha"
* Show the logo and the app name on the Android TV banner
* Round the corners of the dialogs
* List the excluded apps first when opening the list of apps to exclude from the VPN
* Point to well-known hosts lists in the help, which no longer warns against large lists
* Hold back the startup check of the sources too on metered networks, when updates are limited to unmetered ones

### ➕ Added

* 🛡️ Offer the custom DNS servers, or else the DNS of the network, when a network blocks the chosen DNS over HTTPS server, which leaves the device without Internet: the user accepts it with one button, knowing the network then sees the sites visited, and the DNS servers preference tells what is used. A server that stops answering is noticed from its unanswered queries, it comes back by itself as soon as it answers, and the question is asked again on another network
* 🔐 Add DNS over HTTPS to the VPN, with Cloudflare, Google, Quad9 or a custom server, over HTTP/2 or HTTP/1.1 for the servers that only speak it. The three well-known servers are reached at their fixed addresses, and the app tells when a network blocks the chosen one
* 🧭 Add custom DNS servers to the VPN
* 📄 Read hosts lists with several names per line, plain domain lists and Adblock lists, whose `||domain^` rules also block the subdomains in VPN mode
* ⚠️ Show why a hosts source failed to sync, from a missing network or a server too slow to answer to an HTTP error or a list too large, and list each failed source when none could be synced
* 🔁 Retry a hosts source download by itself after a passing network failure
* 🗣️ Pick the app language in the preferences, on every Android version
* 📜 Show the licenses of the components the app is built with in the help
* ↩️ Add an undo after deleting a hosts source or a list entry on mobile
* ⚡ Offer to turn ad blocking on when applying changes while it is off
* 🗑️ Delete a hosts source from its menu on Android TV
* 💾 Back up and restore on devices without a file picker, as some TVs
* 📺 Tell how to check the always-on VPN with ADB, and how to let AdAway start by itself on TCL TVs, each command in a gray block, also in the help where a button copies it on phones
* 🔗 Open the help links with the TV remote, and tell when the device has no browser
* 📝 Open the release notes from the version number on Android TV, as on phones
* ☑️ Enable or disable all the hosts sources at once
* 📋 Tell in the DNS log that it only records while ad blocking is on
* 🔍 Search the apps to exclude from the VPN, and select or deselect all the apps found at once
* 📱 Gather the apps to exclude from the VPN in one screen, the user and system ones in a tab each, both excluded in the same ways: none, all but the browsers, all, or chosen one by one
* 🔎 Search the DNS log, hide the names already blocked, and sort it by time, now its order by default
* 🕒 Date the names of the backup files
* 🗂️ Back up the settings too, and ask on restore whether the backup replaces the hosts sources, lists and settings, or adds its sources and lists
* 📄 Refresh, copy and save the DNS log as shown from its menu, which now tells the sort in use, and save the diagnostic log to a file
* ❓ Tell in the help why an allowed hostname can still be blocked by another filter, and what to do when the sign-in page of a public Wi-Fi stays blank

### 🐛 Fixed

* Read the hosts lists that block with an address of the 0.0.0.0/8 range, such as 0.0.0.1
* Smooth the TV remote: back on the preference left when coming back to the list, on the current choice of a choice dialog, on a button of any other dialog, on the chosen option of the source form, without leaving it sideways, and through long dialog messages and release notes
* Keep the TV remote on "Check now" while it checks, and show the focus on the welcome buttons, the disabled sources and rules, and the help links
* Answer the search, rule and address dialogs with the confirming key of the keyboard
* Block a site at once when applying, even in a browser that had it open, by reconnecting the VPN
* Open the release notes at their top on Android TV
* Show the release notes without the marks of their GitHub formatting: alerts, quotes, separators and code
* Tell which hosts sources could not be updated when the others were applied, instead of announcing a success
* Start and stop a DNS log recording even when ad blocking is off, on phones and on Android TV, and keep telling above the log why nothing is recorded: ad blocking off, or no network
* Keep the navigation buttons of Android readable on the screens that scroll under them
* Keep the notifications line of the updates screen, which tells whether they are enabled, right from its first frame
* Keep the words of the counters and tiles of the home screen whole, shrinking them instead, when the font or the display size is large
* Install an app update with one tap, the install permission being asked before the download
* Wrap the buttons of the Android TV headers to a second line when they do not fit
* Tell when AdAway itself has no network access, turned off in its Android settings, instead of blaming the DNS over HTTPS server or the connection, and offer to open the app settings
* Keep the downloaded lists of the hosts sources when a restore replaces them, so that a failed update no longer empties the block list
* Stop a hosts sources update from its button, and at once when the Internet cannot be reached, and let every error dialog be closed
* Notice a DNS over HTTPS address that takes the connection but answers no query
* Open the Android TV update page at its top, on the update button
* Apply a restored backup at once
* Keep the Wi-Fi sign-in page of public networks out of the VPN
* Back up on Google TV devices without a file picker, instead of doing nothing

## [6.6.1-c] - 2026-09-11

### 🐛 Fixed

* 🔐 Fix web server certificate installation failing with "you need a private key" error
* 🔀 Fix the web server switch not staying checked when toggled
* 🗂️ Fix the web server serving stale bundled resources (certificate included) after an app update
* 🔌 Fix the web server not starting on first activation after being freshly toggled on
* ✅ Fix the welcome screen reporting sync as done before it actually finished
* ⏳ Ask before leaving the welcome sync step early instead of hard-blocking "Next"

### 🔄 Changed

* Disable the web server by default
* Complete translations for this release's new strings

## [6.6.0-c] - 2026-08-19

### ➕ Added

* 🛠️ Add a "Reset VPN" option in Preferences to rebuild a stuck tunnel on demand
* 🩺 Add an opt-in, exportable diagnostic log for troubleshooting VPN issues
* 📡 Rebuild the VPN tunnel automatically when the network's DNS servers change
* 🌐 Add support for Android 13+ per-app language preferences
* 🔋 Add battery-optimization steps to first-run setup, with guidance for OEM battery managers (Samsung, Xiaomi, ColorOS, Huawei, vivo)
* 🔍 Add search to the Android TV "Blocked/Allowed/Redirected" screen, matching the mobile app
* 📺 Add a dedicated first-run wizard for Android TV, remote-friendly and offering the same root or VPN choice as the phone, where the phone's own welcome screens were never reachable
* 🛡️ Add a "VPN persistence" entry to the mobile home screen: the Always-on VPN shortcut existed only on Android TV, while it is the one thing that brings ad blocking back after Android force-stops the app

### 🔄 Changed

* Replace the faded light-theme rose with a vivid red, matching the dark theme
* Make text on red headers white for legibility in light mode
* Hide the Debug preferences category on release builds
* Redesign the home screen: pastel stat cards, wave-shaped bottom bar, Material 3 switches and dialogs
* Redesign the Blocked/Allowed/Redirected bottom bar with a red footer and a sliding white indicator
* Overhaul the Help section: rewritten FAQ/Problems tabs, dropped outdated content, added VPN and battery troubleshooting
* Merge the Sources card's check and download buttons into one sync action
* Rebuild the Android TV home screen for parity with mobile
* Rebuild the Android TV "Blocked/Allowed/Redirected", "Hosts sources" and source add/edit screens from scratch, replacing patched-over mobile layouts with D-pad-first ones (a single click opens an action dialog instead of checkbox + long-press, and Save/Delete are header buttons instead of an ActionBar menu)
* Show each Hosts source in its own card on Android TV, instead of a plain row, so sources are easier to tell apart
* Auto-name release APKs to match the GitHub release convention
* Round the app mark's white shape into a true circle instead of an octagon, on mobile and Android TV alike
* Stop the Android TV "VPN persistence" dialog opening on its own after the first activation; it stays one click away on the home screen
* Complete translations for this release's new strings

### 🐛 Fixed

* Fix an ANR loop on the welcome screen when a mouse is connected via scrcpy or Bluetooth
* Fix a file-descriptor leak and an oversized-reply bug in the VPN DNS forwarder
* Fix allow-list entries being dropped when a hosts source line has an inline comment
* Fix the quick-settings tile leaking an observer every time it's opened
* Fix crashes on malformed Gist source URLs and unreadable local file hosts sources
* Fix a rare double-initialisation race in the app's executor pool
* Fix pausing the VPN sometimes needing two taps to actually stop
* Fix the VPN restarting itself or losing its status icon on some devices (ColorOS) and during rapid network switching
* Fix DNS briefly failing when Wi-Fi comes back while on cellular data
* Fix the "Monitor connection" option reconnecting the VPN even on a stable network
* Fix the VPN not recovering after being force-killed by an OEM battery manager
* Fix a crash toggling light/dark theme on the Blocked/Allowed/Redirected screens
* Fix the redesigned Android TV home screen crashing on launch
* Fix unpredictable D-pad focus on the Android TV home and Help screens
* Various small UI fixes: clipped welcome cards, mismatched status/navigation bar colors, hard-to-read app bar titles, cramped spacing, onboarding screen contrast, a mispositioned TV tab indicator, and the TV launcher banner's off-brand red
* Fix DNS answers larger than 1KB being truncated into a broken reply
* Fix a paused VPN reconnecting itself if the network changed right after pausing
* Fix a malformed DNS packet from any app crashing the whole VPN tunnel
* Fix the DNS fallback occasionally picking a resolver the device couldn't actually reach (e.g. IPv6-only cellular), causing a burst of failed lookups right after a network switch
* Fix a race between VPN workers on a network change that could corrupt internal state and, in the worst case, leave the VPN unable to reconnect at all
* Fix a brand-new install syncing nothing at all: the default hosts sources could still be on their way in when the first sync read the list, so it found none, reported success and enabled ad blocking against an empty rule set
* Fix a hosts source whose import was cut short being stamped as up to date anyway, freezing it at a partial (sometimes empty) size until something else forced a refresh
* Fix a failed sync explaining the wrong problem, and let the error dialog retry the sync itself instead of leaving it to be found again
* Fix the Android TV home screen silently swallowing sync and toggle errors, showing nothing but a progress bar appearing and disappearing
* Fix a first activation on Android TV starting the VPN before any source had been downloaded, leaving it enabled but blocking nothing
* Fix the "Apply configuration" prompt on Android TV being unreachable with a remote, and appearing after background syncs rather than actual edits
* Fix the Android TV source address field eating D-pad presses and stranding the cursor in the middle of the text
* Fix the Android TV "Blocked/Allowed/Redirected", "Hosts sources" and source add/edit screens being barely reachable, or unusable, by D-pad
* Fix D-pad focus stopping on every disabled Preferences row instead of skipping to the next usable one (e.g. after "Clear diagnostic log")

## [6.5.1-c] - 2026-05-16

### ➕ Added

* ⚡ Add an "Update now" entry in Settings → Updates that appears as soon as a new version is detected, mirroring the home-screen banner
* 🔔 Add a dedicated "App updates" notification channel so users can mute the new-version alert from system settings without affecting other notifications
* 🏠 Add an in-app banner on the home screen that surfaces a new version when one is found
* 📺 Extend the app-update banner to the Android TV home screen and trigger the manifest fetch on launch so it appears the same way as on mobile
* 🏷️ Show the running app version on the right of the Android TV home header so users can confirm at a glance which build they are on
* ⚙️ Add a Settings entry on the Android TV home screen that opens the existing preferences screen via D-pad

### 🔄 Changed

* 🧹 Remove leftover donation page from onboarding wizard
* 🎨 Polish all settings screens: titles no longer truncated with "…" and items align flush left when no icon is present
* 🔄 Restore in-app auto-update: the app now checks the Community fork's GitHub releases and downloads the latest APK directly, without opening the browser (Android still asks the user to confirm the install)
* 📥 Download the update APK silently in the background, without the system DownloadManager notification cluttering the status bar
* 🗑️ Automatically purge the downloaded APK from the cache after the update is installed, on the next app launch
* 🧩 Polish the update screen: restyled outlined update button, cleaner constraint layout so the progress bar and changelog flow naturally during install
* 📺 Show a post-install toast + notification ("AdAway updated: Relaunch the app") on devices where the system installer's "Open" button silently fails (typically Android TV / Shield); skipped automatically when the app actually opens within 5 seconds of the install

### 🐛 Fixed

* 🛡️ Fix the Android TV launch flow showing the VpnService consent dialog twice: only run the VPN prep check on a fresh start, not on a configuration-change recreation triggered by the first theme application
* 📐 Fix welcome screen text overflow: right-side word clipping and bottom cutoff on smaller displays, with a scrollable container when content does not fit


## [6.5.0-c] - 2026-05-12

* 🌗 Add light/dark theme toggle on Android TV home screen (dark by default on TV)
* 🛡️ Add Always-on VPN detection and persistent status indicator on Android TV
* 🧰 Add VPN troubleshooting dialog with ADB command fallback on Android TV
* 📺 Improve Android TV home UI with brand header, hero status badge and icons
* 📐 Fix Android TV layout so all controls fit on screen without clipping
* 🔒 Fix persistence dialog staying open when VPN settings are hidden on Android TV
* ⚙️ Inline Preferences card on home screen, remove hamburger drawer
* 🏷️ Add community branding and "Why this fork exists" FAQ section on home screen
* 🎨 Set default theme to follow system on mobile
* ℹ️ Add dedicated About tab, remove built-in APK updater UI
* 🧹 Remove all donation and sponsorship prompts (onboarding page, home card, links)
* 🧱 Align native libraries to 16 KB page size for modern Android compatibility
* 🔔 Fix notification preference crash in settings
* ℹ️ Fix app version detection in About screen

## [6.1.5] - Unreleased

* 🛡️ Add always-on VPN detection during setup
* 🌐 Improve web signal handling and OOM killer
* 🕸️ Update mongoose web server
* 🧰 Update Android gradle plugin
* 🧱 Update NDK

Special thanks to El-Virus, Fry-kun for its contribution.

## [6.1.4] - 2024-10-27

- Renew web server TLS certificate
- Update Android gradle plugin

Special thanks to masudscloud for its bug report.

## [6.1.3] - 2024-07-06

- Fix mongoose web server
- Update translations

Special thanks to mbangi for its bug report.

## [6.1.2] - 2024-06-17

- Fix VPN restart on network interface change
- Fix crash when update is instantly download
- Update mongoose web server
- Update third party libraries
- Update Android gradle plugin
- Update translations

Special thanks to @Fs00 and @gallegonovato for their bug reports.

## [6.1.1] - 2023-06-20

- Improve adaptive launcher icon
- Update AndroidX libraries
- Update third party libraries
- Update libsu
- Update mongoose web server
- Update Android gradle plugin
- Update build tools
- Update translations

Special thanks to AzusaHana for its contribution.

## [6.1.0] - 2023-03-26

- Add adaptive launcher icon
- Add POST_NOTIFCATIONS runtime permission support
- Improve settings UI
- Update target SDK to Android 13
- Update libsu
- Update mongoose web server
- Update AndroidX libraries
- Update third party libraries
- Update Android gradle plugin
- Update NDK

## [6.0.3] - 2022-07-25

- Improve hosts source cache to reduce bandwidth usage
- Improve GitHub API usage to reduce bandwidth usage
- Update AndroidX libraries
- Update translations

Special thanks to yoshimo for its bug report.

## [6.0.2] - 2022-06-16

*This version is a pre-release*

- Fix wizard ad-block method check
- Update translations

Special thanks to Dandu32, ipdev and zhmstar0310 for their bug reports.

## [6.0.1] - 2022-06-03

*This version is a pre-release*

- Improve screen rotation handling on home screen
- Update libsu
- Update mongoose web server
- Update Android gradle plugin
- Update third party libraries
- Update translations

Special thanks to kubalav and zgfg for their bug reports.

## [6.0.0] - 2022-05-18

*This version is a pre-release*

- Add a new VPN ad-blocker implementation
- Add initial DOH (DNS Over HTTPS) support
- Add VPN connection monitor, heartbeat and throttler to improve reliability
- Add long press action to copy hostname from user lists and DNS log to clipboard
- Fix VPN state on network connectivity change and lost
- Fix VPN restart when system kills it
- Fix wrong DNS read on VPN restart
- Fix VPN unwanted restart while paused
- Fix crash on application update unknown size
- Improve VPN user control reliability
- Update logging system
- Update libsu
- Update Android gradle plugin
- Update AndroidX libraries
- Update NDK
- Update third party libraries

## [5.12.1] - 2022-05-14

- Fix hosts file install on Android 13

Special thanks to AAGaming00 and KieronQuinn for their bug reports.

## [5.12.0] - 2022-02-28

- Implement key-value pairs backup service support
- Improve VPN application exclusion UI
- Update AndroidX libraries
- Update mongoose web server
- Update translations
- Update gradle
- Update build tools

## [5.11.0] - 2021-12-20

- Improve home screen with icon color and decoration
- Improve settings UI elements
- Improve search filter performance in hosts list
- Improve resource clean up after parsing hosts source
- Improve logs with Timber
- Improve button descriptions
- Update Android gradle plugin
- Update AndroidX libraries 
- Update third party libraries
- Update mongoose web server
- Update translations

Special thanks to brijrajparmar27 for its contribution.

## [5.10.0] - 2021-12-01

- Fix connectivity change detection in VPN mode
- Update mongoose web server
- Update target SDK to Android 12
- Update dependencies
- Update translations

Special thanks to 8asuj6m2 for its contribution.

## [5.9.0] - 2021-11-05

- Improve update activity to add support links and open from notification
- Update web server certificate to comply with maximum validity time
- Update dependencies
- Update Android gradle plugin
- Update NDK

Special thanks to rany2 for its bug report.

## [5.8.0] - 2021-08-08

- Improve command receiver for task automation
- Update mongoose web server
- Update dependencies
- Update Android gradle plugin
- Update translations

Special thanks to Faedelity for its bug report.

## [5.7.0] - 2021-06-27

- Add quick settings tile to toggle ad-blocking
- Fix crash on TLS and timeout issue during source update
- Fix backup not listed for restoration on older devices
- Update dependencies
- Update translations

Special thanks to gwolf2u, opusforlife2, Vstory for their bug reports.

## [5.6.0] - 2021-04-30

- Improve navigation by moving DNS logs to home screen
- Improve DNS logs usage by explaining usage and limitation
- Update dependencies
- Update translations

## [5.5.1] - 2021-04-02

- Add redirection validation
- Improve application update screen
- Update Android gradle plugin
- Update NDK
- Update dependencies
- Fix VPN crash when the only system DNS server available uses IPv6 and IPv6 is disabled from settings 
- Remove html-textview dependency and jcenter repository

Special thanks to FrostbiterTy, SapphireExile, zgfg for their bug reports.

## [5.5.0] - 2021-03-17

- Add allow list support
- Improve source edition UI
- Improve source update check
- Improve animations
- Update mongoose web server
- Update dependencies
- Fix web server TLS issue

Special thanks to gallegonovato, jawz101 and zgfg for their bug reports.

## [5.4.0] - 2021-02-28

- Add VPN monitor option to prevent disconnection
- Update source update status indicator
- Update Android gradle plugin
- Update Sentry DSN to support older TLS versions
- Update mongoose web server
- Update dependencies
- Fix welcome screen telemetry preference
- Fix VPN authorization check at startup

Special thanks to BearTM, elvissteinjr, ipdev99, patkarmandar, RobBeyer for their bug reports.

## [5.3.0] - 2021-01-17

- Add new unique source parser with parallel processing
- Add an option to disable app update check at startup
- Fix crash with source file when SAF permission is removed
- Fix metered status vpn on Android 11 

Special thanks to andy356, fusionneur and sr1canskhsia for their bug reports.

## [5.2.1] - 2021-01-06

- Fix F-Droid store detection

Special thanks to TheLonelyGhost, bdtipsntricks, faraz-b bege10, Nathan-Nesbitt and gallegonovato for their bug reports.

## [5.2.0] - 2021-01-03

- Add beta channel opt-in preferences
- Update mongoose to latest stable version and rewrite web server
- Update source parser to prevent stack overflow 
- Update dependencies
- Update build tools
- Update NDK
- Update translations

## [5.1.0] - 2020-11-12

- Add application update UI
- Add F-Droid apk support to built-in updater
- Add custom hosts file parser for big hosts file (1M+ entries, way slower but memory friendly)
- Fix VPN app exclusion on Android 11
- Update AndroidX and Sentry dependencies
- Update translations

Special thanks to spiou, drothenberger and gallegonovato for their bug reports.

## [5.0.10] - 2020-10-10

*This version is a pre-release*

- Fix online modification date for unavailable source
- Prevent missing url at source creation 
- Prevent invalid source url to be restored
- Fix web server certificate install on Android 11

Special thanks to zgfg, ipdev99 and ingenium13 for their bug reports.

## [5.0.9] - 2020-09-13

*This version is a pre-release*

- Fix no hosts to block from 4.x to 5.x migration
- Fix wrong source type in source edition UI
- Update AndroidX dependencies
- Update mongoose web server

Special thanks to auanasgheps, lukjod, ridobe, sacrificialpawn for their bug reports.

## [5.0.8] - 2020-08-30

*This version is a pre-release*

- Fix source not updated on automatic update
- Fix user list not sync until source update
- Update hosts source creation to disable allowed hosts by default
- Update AndroidX dependencies

Special thanks to jeanrivera for its bug report.

## [5.0.7] - 2020-08-16

*This version is a pre-release*

- Add hosts sources Storage Access Framework support
- Add hosts sources label and host counter
- Improve host sources list and edition UI
- Improve allowed and redirected hosts settings by applying them per source
- Fix file based hosts sources not installed due to missing permission
- Update AndroidX dependencies

Special thanks to zgfg for its bug report.

## [5.0.6] - 2020-08-02

*This version is a pre-release*

- Fix crash on domain enable/disable action
- Fix source not applied if disabled and enabled back
- Update target SDK to Android 11

Special thanks to ipdev99 and zgfg for their bug reports.

## [5.0.5] - 2020-06-28

*This version is a pre-release*

- Improve hosts source server handling with future time
- Improve hosts update by skipping already up-to-date sources
- Fix hosts source disable action
- Fix hosts list apply notification from non-user changes 
- Fix user excluded application settings
- Remove navigation bar color customization
- Update AndroidX dependencies and NDK version

Special thanks to CobalTitan, ipdev99, zgfg and sunmybun for their bug reports.

## [4.3.5] - 2020-06-27

- Fix project Fastlane description for F-Droid store

Special thanks to linsui and IzzySoft for their bug reports and Vankog for translations.

## [5.0.4] - 2020-05-24

*This version is a pre-release*

- Improve overall host list computation
- Add host redirected feature in VPN ad blocking
- Remove WRITE_EXTERNAL_STORAGE permission (use Storage Access Framework instead)
- Fix duplicate entries in generated hosts file
- Fix allowed hosts settings in VPN ad blocking
- Fix backup not exported as sdcard not writable
- Fix source update period task preference
- Fix host list paging

Special thanks to holysnipz, ipdev99, QingKongBaiYu, and zgfg for their bug reports.

## [5.0.3] - 2020-05-10

*This version is a pre-release*

- Add TLS support for web server
- Add web server status in preferences
- Add option to install self signed certificate
- Add option to display app icon instead of blank page
- Add full timezone support for source date
- Add workaround for negative source update time when server time is not accurate
- Add follow system dark theme mode
- Fix user host list lost on source update
- Fix import failed toast
- Fix web server not start on install
- Fix duplicate host entry on backup import
- Update mongoose server
- Update translations

Special thanks to saltylemondrops, zgfg, ipdev99 and mickrussom for their bug reports.

## [5.0.2] - 2020-04-25

*This version is a pre-release*

- Fix timezone issues with source modification date
- Fix domain not removed when sources are disabled
- Fix inverted host and ip while generating hosts file
- Fix periodical hosts update check initialization 
- Improve overall search feature in list UI
- Improve last online modification date after retrieval
- Fix install snackbar not hiding
- Fix potential deadlock in VPN
- Add missing text on successful VPN update
- Update translations

Special thanks to damoasda for its contribution, Vankog for all translations he merged and Ps24u and dhacke for theirs bug reports.

## [4.3.4] - 2020-04-25

- Fix crash in tcpdump log view on Lollipop
- Fix timezone issues with source modification date
- Fix NDK version

Special thanks to Ps24u and Indranil012 for their bug reports.

## [5.0.1] - 2020-04-15

*This version is a pre-release*

- Fix redirect label from home screen
- Fix preference screen duplication on screen orientation change
- Improve hosts list readability
- Update dependencies
- Fix ndk configuration

Special thanks to TacoTheDank for its contribution and rmw98 and Luniz2k1 for its bug reports.

## [4.3.3] - 2020-04-10

hpHosts service is down.
If you are looking for a replacement, give a try at [StevenBlack's one](https://github.com/StevenBlack/hosts).

- Replace hpHosts default hosts file by StevenBlack hosts file
- Improve tcpdump icons
- Update translations

Special thanks to damoasda its contribution and gallegonovato for its bug report.

## [5.0.0] - 2020-04-07

*This version is a pre-release*

- Add new home screen
  - Provides all main controls from one screen
  - Displays currently blocked, allowed and redirected domains
  - Displays current hosts sources status and control to force apply
- Add non root ad-blocking feature
  - Uses a builtin local VPN to filter DNS request to blocked domains
  - Based on the work of [dns66 by julian-klode](https://github.com/julian-klode/dns66/issues/39)
  - Allows to excluded system applications and per user applications
- Add builtin updater with changelog display
- Add feature to quickly pause and resume ad-blocking
- Add wizard screen for first run setup
- Add feature to display and filter all blocked, allowed, redirect domains
- Improve preferences screen
- Add broadcast receiver to control ad-blocking from third party applications
- Update Android target to Android 10
- Improve root and shell support
- Split translation files to easier understand their context
- Add GitHub action test and build tasks

## [4.3.2] - 2019-12-29

- Fix GitLab source hosting
- Update translations

## [4.3.1] - 2019-12-21

- Update help to include Magisk systemless module for read-only system partition
- Update translations

## [4.3.0] - 2019-11-01

- Fix root not requested
- Improve support for systemless hosts Magisk module
- Update translations

## [4.2.9] - 2019-08-31

- Improve hosts file parsing
- Improve hosts file install error message (add more details than _not enough space_)
- Fix menu drawer translation issue
- Update translations
- Remove the start (opt-in only) telemetry messages

## [4.2.8] - 2019-07-28

- Fix TravisCI build issues
- Update translations

## [4.2.7] - 2019-07-04

- Revert Android gradle plugin to fix F-Droid build issue

## [4.2.6] - 2019-06-23

- Improve backup feature (user lists and hosts source using JSON format)
- Fix F-Droid build issue
- Update translations

Special thanks to RichyHBM its contribution and andy356 for its bug report.

## [4.2.5] - 2019-06-06

- Add Gist and GitLab hosting support for hosts file
- Add option to set default IPv6 redirection
- Improve reboot command
- Improve UI for overlays
- Update translations

Special thanks to MSF-Jarvis and Ralayax for their contributions

## [4.2.4] - 2019-03-23

- Add dedicated no root error message 
- Fix connection requirement for automatic update
- Fix crash on TCP dump views when root access is denied
- Fix icon resources and colors
- Improve exception reporting
- Update translations
- Update Android X dependencies
- Update Android Gradle plugin and NDK versions 

## [4.2.3] - 2019-03-02

- Fix update check on disabled sources
- Fix cropped label on home screen
- Prevent app installation on external storage (can't launch tcpdump or web server binary)
- Update work manager and material dependencies

## [4.2.2] - 2019-02-16

- Improve Material Theming
- Update build tools

## [4.2.1] - 2019-02-03

- Fix two buttons line when text too long

## [4.2.0] - 2019-02-02

- Add hosts source download cache
- Add snackbar notification to update host from DNS request listing
- Update UI from Material Design to Material Theming
- Update gradle, plugins and dependencies
- Fix crash parsing not defined host source last modified date
- Fix native modules build script (required for F-Droid build server)
- Fix Transifex issues

## [4.1.0] - 2018-12-13

- Add [telemetry feature](https://github.com/AdAway/AdAway/wiki/Telemetry)
- Add snackbar notification to update host when editing hosts sources or lists
- Update translations and fix english locale issues

## [4.0.12] - 2018-11-21

- Fix issue when getting last modified date on file:// hosts source
- Fix excluded hostnames from source due to parser failure

Special thanks to DiamondJohn and Vankog for theirs helpful bug reports.

## [4.0.11] - 2018.11.06

- Update translations from Transifex
- Fix crash using file:// protocol for hosts source
- Fix redirect list import

Special thanks to ipdev, ktmom and shaqman89 for theirs helpful bug reports and Vankog for the locales update.

## [4.0.10] - 2018.10.14

- Last update time now works with GitHub hosted files (on https://raw.githubusercontent.com/ domain)
- Fix infinite "update available" status when at least one host source failed to download
- Fix hosts not installed by the background update service
- Fix hosts source update time when reverting to default hosts file
- Fix "download failed" status when no host source enabled
- Fix a bunch of translation issues

Special thanks to Alain-Olivier and Vankog for theirs contributions and MarcAnt01 for its helpful bug report.

## [4.0.9] - 2018.09.26

- Fix missing reboot and error dialog when installing and checking for hosts update
- Block http hosts source for security
- Add project and support links to the menu
- Fix missing notification channel for Oreo and later
- Fix host name validation to add more complex domain name in black/white lists
- Improve HTTP client connection pool
- Add new internal architecture for hosts installation
- Fix Indonesian locale code
- Clean up a lot a unused resource (texts and graphics)
- Clean up help from unrelated help elements
- Update gradle itself, plugin, ndk and dependencies versions

Special thanks to adem4ik TacoTheDank and @Vankog for theirs contributions and towlie, ipdev for theirs helpful bug reports.

## [4.0.8] - 2018.08.22

- Add option to dismiss welcome card
- Improve hosts update status
- Change background job dependency from Evernote Android Job to Jetpack Work manager
- Update translations

## [4.0.7] - 2018.08.08

- Fix host lists import
- Fix default DNS requests when no log entry
- Update translations from Transifex

Special thanks to Vankog for the translation update and GuardianUSMC and DiamondJohn for the bug reports.

## [4.0.6] - 2018.08.05

- Add web server status (icon and text) in the home card UI
- Fix black and while list inversion bug

## [4.0.5] - 2018.07.02

- Change database to room:
  - Add migration from previous database
- Update hosts source UI:
    - New animations
    - Dialogs validate user data so you do no more loose your input if format is wrong
- New DNS logging UI:
    - Add new sort feature:
      - by name (old behavior)
      - by top level domain name (group entries by DNS so google.com, ads.google.com and www.google.com appears next to each other)
    - New controls and animations:
      - Block, allow or redirect from the directly from DNS logs
      - Currently set up domains (in your lists UI) will be displayed accordingly
      - Swipe to refresh!
- Update build tools, target SDK (28) and dependencies

## [4.0.4] - 2018.06.03

- A new light (white) theme
- A new adware UI (using LiveData and ViewModel for the 1st time!)
- A fix for the overlapping status texts in the home screen

## [4.0.3] - 2018.05.20

- Fix tcpdump failed to start after being stopped

## [4.0.2] - 2018.05.09

- Add adaptive launcher icons (8+)
- Add adaptive app shortcut (7.1+)
- Add new hosts content screen
- Fix application title not restored on configuration change
- Fix screen change when opening hosts file

## [4.0.1] - 2018.05.07

- Fix redirection IP and custom target dialogs in preferences
- Fix multiple lines in home card hedear.

## [4.0.0] - 2018.05.06

This version is a major update.
First, There is a new design:

- The home is now card based (webserver card is added if enabled)
- The navigation menu is now an humbugger menu
- The hosts source UI is updated (floating add button, actionbar edition)
- Your lists UI is updated (bottom navigation bar, same controls add, edit, remove like hosts sources)
- Permission request at runtime to access storage to import or export your list
- All other views are updated to use the latest support libraries

And a lot of changes under the hood including:

- Oreo support
- Battery improvement and host update fix
- Better support of root and systemless mode

## [3.3] - 2018.03.05
- Add support for ChainFire's SuperSU "bind sbin" systemless mode - by PerfectSlayer
- Improve systemless activation error handling - by PerfectSlayer
- Improve su location detection - by tstaylor7
- Update Mongoose webserver - by MrRobinson
- Replace CyanogenMod references by LineageOS - by experience7
- Update translations - by Mattter, mission712, ThomasSmallert and muzena
- Fix translation attributes - by Vankog
- Fix Magisk 15.x support - by pec0ra

## [3.2]
- Systemless root support - extensive work by PerfectSlayer
- Improvements to root mounter - by sanjay900
- Translations updates
- Various updates for support on Android 7.x

## [3.1.2]
- Update hosts-file.net source to use https
- Translations updates

## [3.1.1]
- Minor bugfixes
- Update mongoose internal webserver to 6.4 release
- Translations updates
- Update pgl.yoyo.org default source to use https
- Add generated timestamp into header of hosts file

## [3.1]
- Add 64bit arch which allows tcpdump to run on those devices
- Adjust scan adware list and stop it from crashing
- Update libpcap to 1.7.4 release
- Update tcpdump to 4.7.4 release
- Update mongoose internal webserver to 6.0 release and add IPv6 support
- Add enable IPv6 option which adds ::1 to all hosts entries
- Improve building hosts file speed by up to 2.5x
- RevertService uses Target hosts file preference
- Updates to support Android 6.0 SDK (23)

## [3.0.2]
- Disable autocorrect/autocomplete for hosts input on whilelist and redirection inputs
- Allow two pane layout as long as min of 600dp width available regardless of orientation
- Add material colored status icons
- Adjust asset layout per latest development guidelines
- Minor other adjustments

## [3.0.1]
- Make some text fields single line - by Phoenix09
- Make daily update time randomized within a range
- Minor fixes 
- Adjust hosts-file.net default source URL

## [3.0]
This release has mainly been done by 0-kaladin.

- Min Android version increased to Android 4.1 to support Position Independent Executables (PIE)
- Material design

## [2.9.2]
This release has mainly been done by Dāvis Mošenkovs.

- Added Trove library for high performance collections
- Adware scan improvements
- Separate whitelisting and redirections options - "Allow whitelisting" defaults to checked; "Allow redirections" defaults to state of "Allow redirections and whitelisting" (or unchecked on new installations)
- Fix tcpdump logging upon file deletion
- Fix possible crash on DB update
- Fix AdAway's default hosts source

## [2.9.1]
- Fixing regression bugs

## [2.9]
This release has mainly been done by Dāvis Mošenkovs, thanks!

- Workaround for Android 4.4 (see Help)
- Fixed Hide reboot dialog setting being ignored after symlink creation
- Fix crashes
- Change AdAway's default hosts source to https

## [2.8.1]
- Fix mobile hosts source

## [2.8]
- Higher timeout for root commands
- New version of RootCommands library (If you experience problems install busybox, AdAway will then use it!)
- Remove unused billing permission

## [2.7]
- Reduce apk size by switching from HtmlSpanner to HtmlTextView library

## [2.6]
- Improve build for F-Droid

## [2.5]
- Fix URLs in-app

## [2.4]
- Fix Remounter for Android 4.3
- Fix auto update on ethernet connection

## [2.3]
- AdAway was removed from Google Play!
- Because http://www.ismeh.com/HOSTS is down, a alternative source has been added

## [2.2]
- Introduce SUPERUSER permission for new Superuser app
- Allow backups of AdAway (for Carbon)
- Logo reworked thanks to Alin Ţoţea-Radu

## [2.1]
- Allow whitelist entries from hosts sources if enabled in preferences
- Fixed missing menu entry for hosts sources on tablets
- Webserver on boot should work more reliable
- Webserver should not be killed on low memory

## [2.0]
IF YOU HAVE PROBLEMS WITH 2.0: Please uninstall and then reinstall AdAway!
- New library for root access: RootCommands
- Tcpdump and Webserver now included for ARM, x86, MIPS (Please test and report problems!)
- Google forced me to remove the possibility to donate via Flattr and PayPal
- Hopefully fixes DNS logging for Android 4.1

## [1.37]
- Skip unreachable hosts sources and show number of successful sources
- Fix for crash on donations screen (Android 4.1)
- Fix crash on help screen (Android 4.1)
- Bind local webserver https only to localhost (thanks to Stebalien for finding that bug)

## [1.36]
- Help and About screens reworked
- Simple scanner for bad Adware apps like Airpush Notifications (derived from open source Airpush-Detector, thanks!)

## [1.35]
- New method for background update checking
- AdAway will now reschedule the update check to execute it when the Internet connection is established
- New preference to update only when on Wifi
- AdAway now allows empty hosts sources for people who only want to maintain their own lists

## [1.34]
- In-app PayPal donations are now possible
- Disabled hardware acceleration on ICS, caused black screens and glitches on some custom roms

## [1.33]
- Fixed rare problems on some devices regarding remounting /system as read/write

## [1.32]
- Fixes crashes with 1.31

## [1.31]
- Check for APN proxy

## [1.30]
- Design improvements for Android 4
- Layout fixes for "Your Lists"

## [1.29]
- Languages updated
- Fixed copying when no cp command is available

## [1.28]
- Now works on devices without cp command
- New debug setting

## [1.27]
- No longer needs busybox
- Fixed problems with reverting
- Method to restart Android changed

## [1.26]
- Usability improvements: Buttons will now be disabled while applying, reverting is improved
- Faster due to improved hosts parsing
- Now including tcpdump

## [1.25]
- Better tcpdump integration
- Wildcard characters * and ? can be used in your whitelist
- Updated translations
- Fixes stuck on applying hopefully

## [1.24]
- Tcpdump DNS request logging
- Preference to allow redirection rules from Hosts Sources
- New hosts source for mobile ads: http://www.ismeh.com/HOSTS
- Webserver binary now updates correctly from old AdAway versions

## [1.23]
- Fix for import/export

## [1.22]
- More notification and status bug fixes
- Fixed preference bug causing automatic update to be enabled
- Fixed color of notifications
- Fixed a crash under Android 3.2

## [1.21]
- Fixed staying notification when update was failing
- Hopefully fixes webserver crashes

## [1.20]
- Fixed staying notification

## [1.19]
- Automatic updating in background can be enabled in preferences
- New method for checking for symlink, should fix some problems
- Fixes for exporting entries
- Fixes for donation screen, when no Google Android Market is available

## [1.18]
- Local webserver now answers with blank page instead of 404 error page
- Import and Export of Your Lists
- Bug fix for symlink check
- Last entry in hosts file is now working (missed new line at end of hosts file)
- Fixes for daily update check
- Allow hostnames without TLD ending

## [1.17]
- Fix for translation problems

## [1.16]
- Translations: German, French, Spanish
  Thanks to all contributors!
- Better check for symlink
- Newer version of web server mongoose
- Better handling of AdAway database
- Fixed "Not enough space available" bug
- Fixed problem with applying

## [1.15]
- Added permission for Google Android Market donations

## [1.14]
- Force close on open hosts file fixed
- Donations with Google Android Market added

## [1.13]
- Webserver now hears on all local IP address (0.0.0.0)
- Custom target can be set in preferences, for example to /data/etc/hosts
- Hosts file can be opened from menu

## [1.12]
- Delayed starting of webserver on boot
- Disabled debug logging

## [1.11]
- Fixed bugs in layout

## [1.10]
- Webserver is now a preference, disabled by default
- Fixed daily update again. Should schedule now correctly
- Fixed crash on Android 3.0 and 3.1 in Your Lists
- Fixed preferences on Android 3.x
- Fixed rotation bug on Android 3.x

## [1.09]
- New design for tablet sizes
- New hosts source: http://pgl.yoyo.org/adservers
- fixed crash on Android 3 Honeycomb
- Fix for daily update check
- Removed hosts source sysctl.org because of false positives

## [1.08]
- AdAway got a redesign
- AdAway ships with a webserver, that listens on localhost
- Dates of all hosts sources are saved and can be seen in Hosts sources
- Preference to hide reboot question dialog
- Help page with information about AdAway
- Added new hosts source sysctl.org
- Daily update check can be enabled in preferences
- Should now work on roms which doesn't symlink busybox commands

## [1.07]
- AdAway can now create a symlink
- better error handling
- No update check on orientation change

## [1.06]
- hosts file target can be choosen
- Donation button
- Fixed SQLite bug occuring on Android 2.1

## [1.05]
- Update Check implemented
- Fixed bug when changing orientation of device while downloading
- better error handling when downloading
- Fixed localhost entry again

## [1.04]
- Implemented Redirection List
- Fixed Layout bugs

## [1.03]
- Implemented Blacklist and Whitelist

## [1.02]
- Fixed localhost entry

## [1.01]
- Fixed permissions on /system/etc/hosts
