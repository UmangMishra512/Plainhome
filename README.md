# PlainHome

Minimalist, calm plain-text Android launcher built with Kotlin, Android Views, and `RecyclerView`.

## Features
- Alphabetical plain-text list of launchable apps (no icons, badges, widgets, wallpaper, or animations)
- Simple search field (never auto-launches apps)
- Light, Dark (`#000000`), and Follow System themes
- Neutral 2-second confirmation pause before opening Instagram (`com.instagram.android`)
- In-app GitHub Releases updater in **Settings → App updates**

## Publishing Updates via GitHub
1. Make sure this repository is **Public** so phones can query GitHub Releases without tokens.
2. Push your code changes to `main`, then push a version tag (e.g. `git tag v1.3 && git push origin v1.3`), or run the **Build and Release PlainHome APK** workflow manually in GitHub Actions.
3. GitHub Actions runs unit tests, builds the signed R8 APK with the consistent release key, and publishes `PlainHome-v1.3.apk` to Releases.
4. Any user on `v1.2+` can open **Settings → Check for updates** on their phone to download and install the update.
