<div align="center">

<img src="./app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="QuickNovel icon" title="QuickNovel icon" width="80"/>

# QuickNovel

### Ad-free novel downloader and EPUB reader

[![GitHub downloads](https://img.shields.io/github/downloads/SilentJMA/QuickNovel/total?label=downloads&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF&style=flat)](https://github.com/SilentJMA/QuickNovel/releases)
[![Latest release](https://img.shields.io/github/v/release/SilentJMA/QuickNovel?label=release&labelColor=27303D&color=06599d)](https://github.com/SilentJMA/QuickNovel/releases/latest)
[![License: GPL-3.0](https://img.shields.io/github/license/SilentJMA/QuickNovel?label=license&labelColor=27303D&color=0877d2)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?labelColor=27303D&logo=android&logoColor=FFFFFF)](https://github.com/SilentJMA/QuickNovel/releases/latest)

**English** | [Español](README_ES.md) | [Français](README_FR.md) | [Deutsch](README_DE.md) | [Русский](README_RU.md) | [العربية](README_AR.md)

</div>

Ad-free, open-source Android app for downloading novels from the web and reading them offline. It also
works as a plain EPUB reader.

QuickNovel was written by [LagradOst](https://github.com/LagradOst). This repository is a fork of
[his project](https://github.com/LagradOst/QuickNovel): every scraper, the download engine and the
reader are his work and stay under his licence here. The fork keeps that foundation and rebuilds the
interface — library, search, history, downloads, updates, settings, OPDS and the reader chrome — in
Jetpack Compose.

This is a personal project. I adjust the app to match my own preferences, and this fork has nothing to
do with the original QuickNovel beyond the code it inherited: nothing here is endorsed by or supported
by the upstream project or its author.

## Download

**[Latest release](https://github.com/SilentJMA/QuickNovel/releases/latest)** &middot; version 3.9.2
&middot; Android 6.0 (API 23) and newer &middot; GPL-3.0

The application ID stays `com.lagradost.quicknovel`, so uninstall the official app before installing
this build — the two cannot be installed side by side.

## Features

- **64 sources.** Search and download across independent scrapers, so a site that dies only costs you
  that one source.
- **OPDS catalogs.** Browse Project Gutenberg and Wolne Lektury without an account, search the
  catalog you are in, add any other OPDS catalog by URL, and download the EPUB straight into your
  library.
- **EPUB reader.** Text size, font, colours and themes, page turns, text-to-speech with a playback
  notification, and support for handing a book to an external reader.
- **Themes.** Fifteen colour palettes with light, dark and system modes, a pure-black AMOLED option,
  and instant switching; your existing theme choice is migrated automatically.
- **Chapter list.** Filter chapters by title and see at a glance which ones are already stored on disk
  and which still have to be fetched.
- **Search inside a book.** Look up a word across the chapters you have locally; every match is
  highlighted in place as you step through them.
- **Export to EPUB.** Pack the downloaded chapters into an archive that is built and validated before
  anything is written, then saved through the system file picker.
- **Background downloads.** A WorkManager queue that keeps running while you read or leave the app,
  with pause, resume and stop from the queue screen.
- **Library.** Covers only in grid mode, with the chapter and progress badges on the poster; a list
  mode that carries the title, the author and your progress. Filter by downloads, reading, on-hold,
  plan to read or completed, sort the whole library, and the selection survives a restart.
- **Updates.** One screen for what changed: the download queue first, then novels that gained chapters
  since you last read them, grouped into Today, Yesterday and Earlier.
- **App updates.** Check the published releases from inside the app, and switch to a different one
  when a build misbehaves. A release with a lower version code is saved for you instead of installed,
  because Android refuses that install from any app.
- **Cloudflare bypass.** A local FlareSolverr instance when one is reachable, otherwise an in-app
  WebView challenge.
- **Backups.** Export and restore your library to a file, plus per-provider language selection and
  configurable download paths.

## Screenshots

<img src="./.github/library.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/history.jpg" height="400"/><img src="./.github/updates.jpg" height="400"/><img src="./.github/releases.jpg" height="400"/><img src="./.github/theme.jpg" height="400"/>

## Providers

64 sources come from `app/src/main/java/com/lagradost/quicknovel/util/Apis.kt`: 62 scrapers, sorted by
name at runtime, and two OPDS catalogs.

### Adding an OPDS catalog

Any OPDS 1.x feed can be added by address. Project Gutenberg is the example below: the feed is public,
stable and already ships with the app, so the dialog is a safe place to try it.

1. Open the **Search** tab and tap **Add OPDS catalog**, the plus button in the row under the search
   field.
2. Type a name and the address. `Project Gutenberg` is refused because a catalog already has that name,
   so call yours `Gutenberg`; the address is `https://www.gutenberg.org/ebooks.opds/`.
3. Tap **OK**. The catalog joins the source list, switched on.
4. Tap its row to browse. A section opens further down the tree, a book offers its formats, and picking
   one downloads the EPUB into your library.
5. The search icon in the top bar searches that catalog alone. A catalog that publishes no search
   answers with a toast instead.

The only requirements are a name no catalog uses yet and an address starting with `http://` or
`https://`. The dialog has no language field, so the catalog is listed as English. To remove a catalog
you added, long-press its row.

<details>
<summary>Enabled sources</summary>

- https://101kks.com
- https://asurascans.com
- https://bdebooks.com
- https://brightnovels.com
- https://centralnovel.com
- https://chikari.moe
- https://devilnovels.com
- https://faqwiki.us/novel
- https://fenrirealm.com
- https://freewebnovel.com
- https://galaxynovels.com
- https://hiraethtranslation.com
- https://indowebnovel.id
- https://jadescrolls.com
- https://kolnovel.com
- https://libread.com
- https://lightnovel.to
- https://lightnovelstranslations.com
- https://lnmtl.com
- https://lnori.com
- https://lunoxscans.com
- https://mtlnovel.me
- https://novelaenespanol.com
- https://novelasligeras.net
- https://novelbuddy.me
- https://novelfire.net
- https://novelfrance.fr
- https://novelfull.com
- https://novelfull.net
- https://novelight.net
- https://novelmania.com.br
- https://novelphoenix.com
- https://novelping.com
- https://pawread.com
- https://ranobehub.org
- https://ranobes.net
- https://readfrom.net
- https://readhive.org
- https://readnovelfull.com
- https://readonlinefreebook.com
- https://rewayat.club
- https://sakuranovel.id
- https://tunovelaligera.com
- https://wtr-lab.com
- https://wolnelektury.pl/opds/
- https://wuxia.click
- https://www.69shuba.com
- https://www.asianovel.net
- https://www.fanmtl.com
- https://www.gutenberg.org/ebooks.opds/
- https://www.hassenoblog.com
- https://www.mvlempyr.io
- https://www.nobadnovel.com
- https://www.quanben.io
- https://www.royalroad.com
- https://www.scribblehub.com
- https://www.scrollerspub.com
- https://www.skynovels.net
- https://www.sonicmtl.com
- https://www.wattpad.com
- https://www.webnovel.com
- https://www.wuxiabox.com
- https://www.wuxiaworld.com
- https://yomou.syosetu.com

</details>

Sites come and go. A scraper that stops working takes out its own source and nothing else.

## Building

Requires JDK 21 and an Android SDK with platform 37 and build-tools 37.0.0. Gradle 9.4.1 comes with
the wrapper.

```bash
./gradlew :app:assembleDebug       # debug APK, installs beside the official app
./gradlew :app:assembleRelease     # unsigned release APK in app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest   # unit tests
```

Local release builds are unsigned. `.github/workflows/release.yml` signs with a keystore supplied
through repository secrets and publishes the result to Releases.

## Contributing

Issues and pull requests are welcome. For a bug in a specific source, name the source and the book you
were looking at. This fork keeps a single long-lived branch, `master`; releases are cut from `v*` tags.

## Credits

QuickNovel is [LagradOst](https://github.com/LagradOst)'s app, and this fork would not exist without
it. Thanks to him and to everyone who contributed to the upstream project, including the maintainers
of the individual scrapers.

## Disclaimer

Any legal issues regarding the content in this application should be taken up with the file hosts and
providers themselves, as we are not affiliated with them. In case of copyright infringement, please
contact the responsible parties or the sites directly.

The app is purely for educational and personal use. QuickNovel hosts no content and has no control
over what media is put up or taken down. It works like any other search engine, such as Google: it
crawls, aggregates and displays links in a convenient interface. It merely scrapes third-party
websites that are publicly reachable from any regular browser. It is the user's responsibility to
avoid actions that might violate the laws governing their locality. Use QuickNovel at your own risk.

## License

GPL-3.0, see [LICENSE](LICENSE). QuickNovel is originally by
[LagradOst](https://github.com/LagradOst/QuickNovel); this fork keeps the same licence.
