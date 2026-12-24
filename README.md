# QuickNovel

**English** | [Русский](README_RU.md)

Ad-free, open-source Android app for downloading novels and reading EPUBs.

This repository is [SilentJMA/QuickNovel](https://github.com/SilentJMA/QuickNovel), a fork of
[LagradOst/QuickNovel](https://github.com/LagradOst/QuickNovel) that is maintained as a standalone
project from here on. `master` is the branch every release is cut from.

**[Download the latest build](https://github.com/SilentJMA/QuickNovel/releases/latest)** &middot;
version 3.9.2 &middot; Android 6.0 (API 23) and newer &middot; GPL-3.0

## Features

- **Search and download** across 61 enabled source scrapers. Each scraper is an independent parser, so
  one dead site only costs you that one source.
- **EPUB reader** with text size, font and theme controls, plus text-to-speech with a playback
  notification.
- **Chapter sheet** for every book: filter by title, and see at a glance which chapters are already
  stored on disk and which still have to be fetched.
- **Word search inside the reader**, over the chapters that are available locally, with each match
  highlighted in place as you step through them.
- **Export to EPUB** from the chapters you have downloaded. The archive is built and validated before
  anything is written, then saved through the system file picker; a partial export says how many
  chapters it contains.
- **Cloudflare bypass** through a local FlareSolverr instance, falling back to a WebView challenge when
  no solver is reachable.
- **Background downloads** through WorkManager, so a queue keeps running while you read or leave the app.
- **Mihon-shaped library**: a cover grid where each poster carries its own badges, a list mode with the
  title, the author and your progress, and filter / sort / display controls in the header instead of a
  floating button.
- **Updates feed**: one screen for what changed — the download queue with pause and stop, then novels
  that gained chapters since you last read them, grouped into Today, Yesterday and Earlier.

## Project status

The fork is standalone: feature work is merged into `master` directly, and
`.github/workflows/release.yml` builds, signs and publishes the APK when a `v*` tag is pushed. The build
is signed with a fork key but keeps upstream's application ID, so uninstall the official app before
installing this one.

That pass came first: a size and dead-code pass over the existing tree, under one rule: **no behaviour
change**. What came out was either unreachable or already inert — scrapers for sites that are gone,
commented-out code the compiler discards anyway, resources nothing references. Everything the app
actually runs stays.

Ten commits have landed on `master`, in three passes:

| Pass | What it removed |
| --- | --- |
| Dead providers and comments | four provider files that had been commented out in full, then the rest of the commented-out blocks |
| Unreferenced resources | 28 layouts, 56 drawables, a menu, and the strings, colours, styles and attributes that only those referenced |
| Phantom dependencies | two Gradle coordinates and an empty `libs` glob that resolved to nothing |

That is 96 files and 6,584 lines out of the tree, and 631 KB off the release APK. Each pass was checked
against the 270 unit tests and a release build; where it touched compiled code, the affected classes
were disassembled and compared with line tables stripped, so the app behaves the same.

Candidates still open, roughly by payoff:

- **Dead UI.** Several legacy View screens are no longer reachable. Removing them also removes their
  adapters, view models and layouts, which makes this the largest remaining cut.
- **APK payload.** The release build is unminified and ships four native ABIs of `libtranslate_jni.so`,
  which is the bulk of the download.

Nothing in that pass changed what the app does. A change that would alter behaviour did not belong in
it; those went into the UI pass that followed, which is the library, Updates and search rework described
above.

## Library and Updates

The library is built to be scanned. Grid mode shows covers only: the title strip under each poster is
gone and the chapter and progress badges sit on the poster instead. List mode carries the metadata — the
title on one line, the author underneath when the source provides one, then how far you have read and
whether new chapters are waiting.

Filter, sort and display sit in the header rather than behind a floating button. The
filters are *downloaded*, *unread* and *started*, they combine, and the selection survives a restart. The
search field carries a three-dot menu with *Update library* and the two EPUB import actions, so the
library opens straight into its books with no title bar above them. The row of reading-status tabs under
the grid is gone too: the library is one list of everything downloaded or bookmarked, sorted with the
same control, and a novel's reading status is set from its own page.

Updates answers what changed. Anything downloading, paused, stopped or failed is listed first with its
chapter count and a pause-or-resume and stop control. Below that, novels that gained chapters since you
last read them are grouped under Today, Yesterday and Earlier with the number of new chapters. A novel
appears once, even while it is also downloading, and a book whose downloaded chapters are already in its
EPUB is not listed at all.

The Search tab carries the same filter / sort / display row, over the provider list rather than over
books, and the provider default order is left untouched unless you change it.

## Screenshots

<img src="./.github/home.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/downloads.jpg" height="400"/><img src="./.github/result.jpg" height="400"/><img src="./.github/reader.jpg" height="400"/>

## Providers

61 scrapers are enabled in `app/src/main/java/com/lagradost/quicknovel/util/Apis.kt`, sorted by name at
runtime:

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
- https://wuxia.click
- https://www.69shuba.com
- https://www.asianovel.net
- https://www.fanmtl.com
- https://www.gutenberg.org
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

Requires JDK 21 and an Android SDK with platform 37 and build-tools 37.0.0. Gradle 9.4.1 comes from the
wrapper.

```bash
./gradlew :app:assembleRelease    # unsigned APK in app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest  # 270 unit tests
```

Local release builds are unsigned. The GitHub Actions workflow signs with a keystore supplied through
repository secrets and publishes the result to Releases.

## Legal notice

Any legal issues regarding the content in this application should be taken up with the file hosts and
providers themselves, as we are not affiliated with them.

In case of copyright infringement, please contact the responsible parties or the sites directly.

The app is purely for educational and personal use.

QuickNovel hosts no content and has no control over what media is put up or taken down. It works like
any other search engine, such as Google: it crawls, aggregates and displays links in a convenient
interface. It merely scrapes third-party websites that are publicly reachable from any regular browser.
It is the user's responsibility to avoid actions that might violate the laws governing their locality.
Use QuickNovel at your own risk.

## License

GPL-3.0, see [LICENSE](LICENSE). QuickNovel is originally by
[LagradOst](https://github.com/LagradOst/QuickNovel); this fork keeps the same license.
