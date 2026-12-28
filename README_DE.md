<div align="center">

<img src="./app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="QuickNovel-Symbol" title="QuickNovel-Symbol" width="80"/>

# QuickNovel

### Werbefreier Novel-Downloader und EPUB-Reader

[![GitHub-Downloads](https://img.shields.io/github/downloads/SilentJMA/QuickNovel/total?label=downloads&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF&style=flat)](https://github.com/SilentJMA/QuickNovel/releases)
[![Neueste Version](https://img.shields.io/github/v/release/SilentJMA/QuickNovel?label=version&labelColor=27303D&color=06599d)](https://github.com/SilentJMA/QuickNovel/releases/latest)
[![Lizenz: GPL-3.0](https://img.shields.io/github/license/SilentJMA/QuickNovel?label=lizenz&labelColor=27303D&color=0877d2)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?labelColor=27303D&logo=android&logoColor=FFFFFF)](https://github.com/SilentJMA/QuickNovel/releases/latest)

[English](README.md) | [Español](README_ES.md) | [Français](README_FR.md) | **Deutsch** | [Русский](README_RU.md) | [العربية](README_AR.md)

</div>

Werbefreie Android-App mit offenem Quelltext, die Novels aus dem Netz lädt und offline lesbar macht.
Sie funktioniert auch als reiner EPUB-Reader.

QuickNovel wurde von [LagradOst](https://github.com/LagradOst) geschrieben. Dieses Repository ist ein
Fork von [seinem Projekt](https://github.com/LagradOst/QuickNovel): sämtliche Scraper, die
Download-Engine und der Reader sind seine Arbeit und bleiben hier unter seiner Lizenz. Der Fork
behält dieses Fundament und überarbeitet darauf die Bibliothek, die Suche und den Download-Bildschirm.

Das ist ein persönliches Projekt. Ich passe die App an meine eigenen Vorlieben an, und dieser Fork
hat über den geerbten Code hinaus nichts mit dem ursprünglichen QuickNovel zu tun: Nichts hier wird
vom ursprünglichen Projekt oder seinem Autor befürwortet oder unterstützt.

## Download

**[Neueste Version](https://github.com/SilentJMA/QuickNovel/releases/latest)** &middot; Version 3.9.2
&middot; Android 6.0 (API 23) und neuer &middot; GPL-3.0

Die Anwendungs-ID bleibt `com.lagradost.quicknovel` – deinstalliere also die offizielle App, bevor du
diesen Build installierst: beide zusammen lassen sich nicht installieren.

## Funktionen

- **64 Quellen.** Suche und Download über unabhängige Scraper, eine sterbende Seite kostet dich also
  nur diese eine Quelle.
- **OPDS-Kataloge.** Durchstöbere Project Gutenberg und Wolne Lektury ohne Konto, füge jeden anderen
  OPDS-Katalog per URL hinzu und lade das EPUB direkt in deine Bibliothek.
- **EPUB-Reader.** Textgröße, Schrift, Farben und Designs, Blättern, Text zu Sprache mit
  Wiedergabe-Benachrichtigung und Übergabe eines Buchs an einen externen Reader.
- **Kapitelliste.** Kapitel nach Titel filtern und auf einen Blick sehen, welche schon auf dem Gerät
  liegen und welche noch geladen werden müssen.
- **Suche im Buch.** Ein Wort in den lokal vorhandenen Kapiteln finden; jeder Treffer wird an Ort und
  Stelle hervorgehoben, während du durch sie gehst.
- **EPUB-Export.** Die geladenen Kapitel in ein Archiv packen, das vor dem Schreiben gebaut und
  geprüft wird, und über die Systemdateiauswahl speichern.
- **Downloads im Hintergrund.** Eine WorkManager-Warteschlange, die beim Lesen oder nach dem
  Verlassen der App weiterläuft, mit Pause, Fortsetzen und Stopp im Warteschlangen-Bildschirm.
- **Bibliothek.** Nur Cover im Rastermodus, mit Kapitel- und Fortschritts-Badges auf dem Poster; ein
  Listenmodus mit Titel, Autor und deinem Fortschritt. Filtere nach Downloads, Am Lesen, Pausiert,
  Geplant oder Abgeschlossen, sortiere die ganze Bibliothek, und die Auswahl übersteht einen Neustart.
- **Updates.** Ein Bildschirm für alles Neue: zuerst die Download-Warteschlange, dann Novels, die seit
  dem letzten Lesen Kapitel dazubekommen haben, gruppiert in Heute, Gestern und Älter.
- **Cloudflare-Umgehung.** Eine lokale FlareSolverr-Instanz, wenn eine erreichbar ist, sonst eine
  WebView-Prüfung in der App.
- **Backups.** Bibliothek in eine Datei exportieren und daraus wiederherstellen, dazu
  Sprachenauswahl pro Quelle und konfigurierbare Download-Pfade.

## Screenshots

<img src="./.github/library.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/history.jpg" height="400"/><img src="./.github/updates.jpg" height="400"/>

## Quellen

64 Quellen kommen aus `app/src/main/java/com/lagradost/quicknovel/util/Apis.kt`: 62 Scraper, zur
Laufzeit nach Namen sortiert, und zwei OPDS-Kataloge.

### Einen OPDS-Katalog hinzufügen

Jeder OPDS-1.x-Feed lässt sich über seine Adresse hinzufügen. Project Gutenberg dient als Beispiel:
der Feed ist öffentlich, stabil und schon in der App enthalten, der Dialog ist also ein sicherer
Testfall.

1. Öffne den Tab **Suche** und tippe auf **Add OPDS catalog**, den Plus-Button in der Reihe unter dem
   Suchfeld.
2. Gib einen Namen und die Adresse ein. `Project Gutenberg` wird abgelehnt, weil es diesen Katalog
   bereits gibt – nimm `Gutenberg`; die Adresse ist
   `https://www.gutenberg.org/ebooks.opds/`.
3. Bestätige den Dialog. Der Katalog steht in der Quellenliste, bereits eingeschaltet.
4. Tippe auf seine Zeile, um ihn zu durchstöbern. Eine Sektion öffnet eine Ebene tiefer, ein Buch
   bietet seine Formate an, und die Auswahl lädt das EPUB in deine Bibliothek.
5. Das Suchsymbol in der oberen Leiste sucht nur in diesem Katalog. Ein Katalog ohne Suche antwortet
   mit einem Hinweis.

Voraussetzung sind nur ein Name, den noch kein Katalog nutzt, und eine Adresse, die mit `http://` oder
`https://` beginnt. Der Dialog hat kein Feld für die Sprache, der Katalog wird also als Englisch
geführt. Einen selbst hinzugefügten Katalog entfernst du per langem Druck auf seine Zeile.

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

Seiten kommen und gehen. Ein Scraper, der nicht mehr funktioniert, nimmt nur seine eigene Quelle mit.

## Bauen

Erfordert JDK 21 und ein Android SDK mit Plattform 37 und build-tools 37.0.0. Gradle 9.4.1 kommt mit
dem Wrapper.

```bash
./gradlew :app:assembleDebug       # Debug-APK, installiert sich neben der offiziellen App
./gradlew :app:assembleRelease     # unsignierte Release-APK in app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest   # Unit-Tests
```

Lokale Release-Builds sind unsigniert. `.github/workflows/release.yml` signiert mit einem Keystore aus
den Repository-Secrets und veröffentlicht das Ergebnis in den Releases.

## Mitmachen

Issues und Pull Requests sind willkommen. Bei einem Fehler in einer bestimmten Quelle nenne die
Quelle und das Buch, das du gerade angesehen hast. Dieser Fork pflegt einen einzigen langlebigen
Branch, `master`; Versionen entstehen aus `v*`-Tags.

## Danksagung

QuickNovel ist [LagradOsts](https://github.com/LagradOst) App, und dieser Fork gäbe es ohne sie nicht.
Dank an ihn und an alle, die zum ursprünglichen Projekt beigetragen haben, einschließlich der
Betreuer der einzelnen Scraper.

## Haftungsausschluss

Rechtliche Fragen zu den Inhalten dieser Anwendung sind mit den Dateihostern und den Anbietern selbst
zu klären, da wir mit ihnen nicht verbunden sind. Bei Urheberrechtsverletzungen wende dich bitte
direkt an die verantwortlichen Stellen oder die Seiten.

Die App dient ausschließlich Bildung und privater Nutzung. QuickNovel hostet keine Inhalte und hat
keinen Einfluss darauf, welche Medien eingestellt oder entfernt werden. Sie arbeitet wie jede andere
Suchmaschine, etwa Google: sie durchsucht, bündelt und zeigt Links in einer bequemen Oberfläche. Sie
liest lediglich öffentlich erreichbare Drittseiten aus, die von jedem normalen Browser aufrufbar sind.
Es liegt beim Nutzer, Handlungen zu vermeiden, die die Gesetze seines Aufenthaltsorts verletzen
könnten. Nutze QuickNovel auf eigenes Risiko.

## Lizenz

GPL-3.0, siehe [LICENSE](LICENSE). QuickNovel stammt ursprünglich von
[LagradOst](https://github.com/LagradOst/QuickNovel); dieser Fork behält dieselbe Lizenz.
