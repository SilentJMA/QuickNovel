<div align="center">

<img src="./app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Icône de QuickNovel" title="Icône de QuickNovel" width="80"/>

# QuickNovel

### Téléchargeur de romans et lecteur EPUB sans publicité

[![Téléchargements GitHub](https://img.shields.io/github/downloads/SilentJMA/QuickNovel/total?label=t%C3%A9l%C3%A9chargements&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF&style=flat)](https://github.com/SilentJMA/QuickNovel/releases)
[![Dernière version](https://img.shields.io/github/v/release/SilentJMA/QuickNovel?label=version&labelColor=27303D&color=06599d)](https://github.com/SilentJMA/QuickNovel/releases/latest)
[![Licence : GPL-3.0](https://img.shields.io/github/license/SilentJMA/QuickNovel?label=licence&labelColor=27303D&color=0877d2)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?labelColor=27303D&logo=android&logoColor=FFFFFF)](https://github.com/SilentJMA/QuickNovel/releases/latest)

[English](README.md) | [Español](README_ES.md) | **Français** | [Deutsch](README_DE.md) | [Русский](README_RU.md) | [العربية](README_AR.md)

</div>

Application Android libre et sans publicité pour télécharger des romans depuis le web et les lire
hors ligne. Elle fonctionne aussi comme un simple lecteur EPUB.

QuickNovel a été écrit par [LagradOst](https://github.com/LagradOst). Ce dépôt est un fork de
[son projet](https://github.com/LagradOst/QuickNovel) : chaque scraper, le moteur de téléchargement et
le lecteur sont son travail et restent sous sa licence ici. Le fork garde cette base et retravaille
par-dessus la bibliothèque, l'écran de recherche et l'écran des téléchargements.

C'est un projet personnel. J'adapte l'app à mes propres préférences, et ce fork n'a rien à voir avec
le QuickNovel d'origine au-delà du code hérité : rien ici n'est approuvé ni soutenu par le projet
d'origine ou son auteur.

## Télécharger

**[Dernière version](https://github.com/SilentJMA/QuickNovel/releases/latest)** &middot; version 3.9.2
&middot; Android 6.0 (API 23) et plus &middot; GPL-3.0

L'identifiant d'application reste `com.lagradost.quicknovel` : désinstalle l'app officielle avant
d'installer celle-ci, les deux ne peuvent pas coexister.

## Fonctionnalités

- **64 sources.** Cherche et télécharge sur des scrapers indépendants, si bien qu'un site qui meurt ne
  coûte que cette source.
- **Catalogues OPDS.** Parcours Project Gutenberg et Wolne Lektury sans compte, cherche dans le
  catalogue ouvert, ajoute n'importe quel autre catalogue OPDS par son URL et télécharge l'EPUB
  directement dans ta bibliothèque.
- **Lecteur EPUB.** Taille du texte, police, couleurs et thèmes, tourne-pages, synthèse vocale avec
  notification de lecture, et remise du livre à un lecteur externe.
- **Liste des chapitres.** Filtre les chapitres par titre et vois d'un coup d'œil ceux déjà stockés sur
  l'appareil et ceux encore à récupérer.
- **Recherche dans un livre.** Retrouve un mot parmi les chapitres présents en local ; chaque
  occurrence est surlignée sur place au fil du parcours.
- **Export EPUB.** Emballe les chapitres téléchargés dans une archive construite et validée avant
  toute écriture, puis enregistrée via le sélecteur de fichiers du système.
- **Téléchargements en arrière-plan.** Une file WorkManager qui continue pendant la lecture ou quand
  tu quittes l'app, avec pause, reprise et arrêt depuis l'écran de la file.
- **Bibliothèque.** Couvertures seules en mode grille, avec les badges de chapitres et de progression
  sur l'affiche ; un mode liste qui porte le titre, l'auteur et ta progression. Filtre par
  téléchargements, en cours de lecture, en pause, à lire ou terminé, trie toute la bibliothèque, et la
  sélection survit à un redémarrage.
- **Nouveautés.** Un seul écran pour ce qui a changé : la file de téléchargement d'abord, puis les
  romans qui ont gagné des chapitres depuis ta dernière lecture, groupés en Aujourd'hui, Hier et Plus
  tôt.
- **Contournement Cloudflare.** Une instance locale de FlareSolverr quand elle est joignable, sinon un
  défi WebView dans l'app.
- **Sauvegardes.** Exporte et restaure ta bibliothèque dans un fichier, plus la sélection de langue
  par source et des chemins de téléchargement configurables.

## Captures d'écran

<img src="./.github/library.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/history.jpg" height="400"/><img src="./.github/updates.jpg" height="400"/>

## Sources

Les 64 sources viennent de `app/src/main/java/com/lagradost/quicknovel/util/Apis.kt` : 62 scrapers,
triés par nom à l'exécution, et deux catalogues OPDS.

### Ajouter un catalogue OPDS

Tout flux OPDS 1.x s'ajoute par son adresse. Project Gutenberg sert d'exemple : le flux est public,
stable et déjà fourni avec l'app, la boîte de dialogue est donc un bon terrain d'essai.

1. Ouvre l'onglet **Recherche** et touche **Add OPDS catalog**, le bouton plus de la rangée sous le
   champ de recherche.
2. Saisis un nom et l'adresse. `Project Gutenberg` est refusé car un catalogue porte déjà ce nom :
   appelle le tien `Gutenberg`, et l'adresse est `https://www.gutenberg.org/ebooks.opds/`.
3. Valide. Le catalogue rejoint la liste des sources, déjà activé.
4. Touche sa ligne pour le parcourir. Une section ouvre un niveau de plus, un livre propose ses
   formats, et le format choisi télécharge l'EPUB dans ta bibliothèque.
5. L'icône de recherche de la barre supérieure cherche dans ce catalogue seul. Un catalogue qui ne
   publie pas de recherche répond par un message.

Il faut seulement un nom qu'aucun catalogue n'utilise encore et une adresse commençant par `http://` ou
`https://`. La boîte de dialogue n'a pas de champ de langue, le catalogue est donc listé comme anglais.
Pour retirer un catalogue ajouté, maintiens sa ligne enfoncée.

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

Les sites vont et viennent. Un scraper qui cesse de fonctionner n'emporte que sa propre source.

## Compiler

Nécessite JDK 21 et un SDK Android avec la plateforme 37 et les build-tools 37.0.0. Gradle 9.4.1 est
fourni par le wrapper.

```bash
./gradlew :app:assembleDebug       # APK de debug, s'installe à côté de l'app officielle
./gradlew :app:assembleRelease     # APK de release non signé dans app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest   # tests unitaires
```

Les compilations de release locales ne sont pas signées. `.github/workflows/release.yml` signe avec un
keystore fourni par les secrets du dépôt et publie le résultat dans Releases.

## Contribuer

Les issues et les pull requests sont bienvenues. Pour un bug dans une source précise, indique la
source et le livre que tu consultais. Ce fork tient une seule branche de longue durée, `master` ; les
versions partent d'étiquettes `v*`.

## Crédits

QuickNovel est l'app de [LagradOst](https://github.com/LagradOst), et ce fork n'existerait pas sans
elle. Merci à lui et à toutes les personnes qui ont contribué au projet d'origine, y compris les
mainteneurs des différents scrapers.

## Avertissement

Toute question juridique concernant le contenu de cette application doit être portée aux hébergeurs de
fichiers et aux fournisseurs eux-mêmes, car nous ne leur sommes pas affiliés. En cas d'atteinte au
droit d'auteur, contacte les parties responsables ou les sites directement.

L'app est uniquement destinée à un usage éducatif et personnel. QuickNovel n'héberge aucun contenu et
ne contrôle pas ce qui y est mis en ligne ou retiré. Elle fonctionne comme n'importe quel moteur de
recherche, tel que Google : elle explore, agrège et affiche des liens dans une interface pratique.
Elle ne fait qu'extraire des données de sites tiers accessibles publiquement depuis un navigateur
ordinaire. Il revient à l'utilisateur d'éviter les actions qui pourraient enfreindre les lois de sa
juridiction. Utilise QuickNovel à tes propres risques.

## Licence

GPL-3.0, voir [LICENSE](LICENSE). QuickNovel est à l'origine de
[LagradOst](https://github.com/LagradOst/QuickNovel) ; ce fork conserve la même licence.
