<div align="center">

<img src="./app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Иконка QuickNovel" title="QuickNovel" width="80"/>

# QuickNovel

### Скачивание новелл и чтение EPUB без рекламы

[![Загрузки с GitHub](https://img.shields.io/github/downloads/SilentJMA/QuickNovel/total?label=%D0%B7%D0%B0%D0%B3%D1%80%D1%83%D0%B7%D0%BA%D0%B8&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF&style=flat)](https://github.com/SilentJMA/QuickNovel/releases)
[![Последний релиз](https://img.shields.io/github/v/release/SilentJMA/QuickNovel?label=%D1%80%D0%B5%D0%BB%D0%B8%D0%B7&labelColor=27303D&color=06599d)](https://github.com/SilentJMA/QuickNovel/releases/latest)
[![Лицензия: GPL-3.0](https://img.shields.io/github/license/SilentJMA/QuickNovel?label=%D0%BB%D0%B8%D1%86%D0%B5%D0%BD%D0%B7%D0%B8%D1%8F&labelColor=27303D&color=0877d2)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?labelColor=27303D&logo=android&logoColor=FFFFFF)](https://github.com/SilentJMA/QuickNovel/releases/latest)

[English](README.md) | [Español](README_ES.md) | [Français](README_FR.md) | [Deutsch](README_DE.md) | **Русский** | [العربية](README_AR.md)

</div>

Бесплатное приложение с открытым исходным кодом для Android: скачивает новеллы из интернета и читает
их офлайн. Работает и как обычная читалка EPUB.

QuickNovel написал [LagradOst](https://github.com/LagradOst). Этот репозиторий — форк
[его проекта](https://github.com/LagradOst/QuickNovel): все скраперы, движок загрузки и читалка — его
работа и остаются под его лицензией. Форк сохраняет эту основу и переделывает поверх неё библиотеку,
экран поиска и экран загрузок.

Это личный проект. Я подгоняю приложение под свои предпочтения, и этот форк не имеет с исходным
QuickNovel ничего общего, кроме унаследованного кода: ничто здесь не одобрено и не поддерживается
исходным проектом или его автором.

## Скачать

**[Последний релиз](https://github.com/SilentJMA/QuickNovel/releases/latest)** &middot; версия 3.9.2
&middot; Android 6.0 (API 23) и новее &middot; GPL-3.0

Идентификатор приложения остаётся `com.lagradost.quicknovel`, поэтому перед установкой удалите
официальное приложение — две версии не встанут рядом.

## Возможности

- **64 источника.** Поиск и загрузка через независимые скраперы: если сайт перестал работать, теряется
  только он.
- **Каталоги OPDS.** Project Gutenberg и Wolne Lektury без регистрации, любой другой каталог OPDS
  добавляется по ссылке, а EPUB скачивается прямо в библиотеку.
- **Читалка EPUB.** Размер текста, шрифт, цвет и темы, перелистывание, синтез речи с уведомлением о
  воспроизведении и передача книги во внешнюю читалку.
- **Список глав.** Фильтр глав по названию и сразу видно, какие главы уже лежат на диске, а какие ещё
  нужно скачать.
- **Поиск по книге.** Поиск слова по скачанным главам с подсветкой каждого совпадения по мере
  перехода между ними.
- **Экспорт в EPUB.** Скачанные главы собираются в архив, который проверяется до записи и сохраняется
  через системный выбор файла.
- **Фоновые загрузки.** Очередь на WorkManager продолжает работать, пока вы читаете или вышли из
  приложения; пауза, продолжение и остановка — на экране очереди.
- **Библиотека.** В сетке только обложки, а значки глав и прогресса — на самой обложке; в списке
  показаны название, автор и прогресс. Фильтры «Загруженные», «Читаю», «На паузе», «Планирую читать»
  и «Завершено», сортировка всей библиотеки, выбор сохраняется после перезапуска.
- **Обновления.** Один экран для изменений: сначала очередь загрузок, затем новеллы, у которых
  появились главы с прошлого чтения, разбитые на «Сегодня», «Вчера» и «Ранее».
- **Обход Cloudflare.** Локальный FlareSolverr, если он доступен, иначе проверка в WebView внутри
  приложения.
- **Резервные копии.** Экспорт и восстановление библиотеки в файл, выбор языка для каждого источника и
  настраиваемый путь загрузок.

## Скриншоты

<img src="./.github/library.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/history.jpg" height="400"/><img src="./.github/updates.jpg" height="400"/>

## Провайдеры

Источников 64: в `app/src/main/java/com/lagradost/quicknovel/util/Apis.kt` включены 62 скрапера, при
запуске они сортируются по названию, плюс два каталога OPDS.

### Как добавить каталог OPDS

Любой поток OPDS 1.x добавляется по адресу. Project Gutenberg — хороший пример: поток открытый,
стабильный и уже входит в приложение, так что на нём удобно проверить диалог.

1. Откройте вкладку **Поиск** и нажмите **Add OPDS catalog** — кнопку с плюсом в ряду под строкой
   поиска.
2. Введите название и адрес. `Project Gutenberg` не примет: каталог с таким названием уже есть,
   поэтому назовите свой `Gutenberg`, а адрес укажите `https://www.gutenberg.org/ebooks.opds/`.
3. Подтвердите ввод. Каталог появится в списке источников уже включённым.
4. Нажмите на его строку, чтобы просмотреть. Раздел открывает следующий уровень дерева, книга
   предлагает форматы, и выбранный EPUB скачивается в библиотеку.
5. Значок поиска в верхней панели ищет только по этому каталогу. Если каталог не поддерживает
   поиск, появится сообщение.

Требований всего два: название, которого ещё нет ни у одного каталога, и адрес, начинающийся с
`http://` или `https://`. Поля языка в диалоге нет, поэтому каталог числится английским. Чтобы
удалить добавленный каталог, удерживайте его строку.

<details>
<summary>Включённые источники</summary>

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

Сайты появляются и исчезают. Скрапер, который перестал работать, забирает с собой только свой источник.

## Сборка

Нужны JDK 21 и Android SDK с платформой 37 и build-tools 37.0.0. Gradle 9.4.1 идёт в комплекте с
wrapper'ом.

```bash
./gradlew :app:assembleDebug       # debug APK, ставится рядом с официальным приложением
./gradlew :app:assembleRelease     # неподписанный release APK в app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest   # юнит-тесты
```

Локальные release-сборки не подписаны. `.github/workflows/release.yml` подписывает сборку ключом из
секретов репозитория и публикует результат в Releases.

## Участие

Issues и pull requests приветствуются. Если не работает конкретный источник, укажите источник и книгу,
на которой это видно. В форке одна долгоживущая ветка — `master`; релизы ставятся тегами `v*`.

## Благодарности

QuickNovel — приложение [LagradOst](https://github.com/LagradOst), без него этого форка не было бы.
Спасибо ему и всем, кто участвовал в проекте, включая тех, кто поддерживает отдельные скраперы.

## Отказ от ответственности

Любые юридические вопросы, касающиеся контента в этом приложении, следует решать непосредственно с
самими хостами файлов и провайдерами, так как мы не аффилированы с ними. В случае нарушения авторских
прав, пожалуйста, напрямую свяжитесь с ответственными сторонами или с самими сайтами.

Приложение предназначено исключительно для образовательных и личных целей. QuickNovel не размещает
контент и не контролирует, какой медиа-контент загружается или удаляется. Приложение работает как
любой другой поисковый движок, например Google: собирает, агрегирует и отображает ссылки в удобном
интерфейсе. Оно лишь обрабатывает сайты третьих сторон, которые общедоступны через любой обычный
браузер. Пользователь несёт ответственность за то, чтобы не совершать действий, нарушающих законы его
местоположения. Используйте QuickNovel на свой страх и риск.

## Лицензия

GPL-3.0, см. [LICENSE](LICENSE). QuickNovel изначально создан
[LagradOst](https://github.com/LagradOst/QuickNovel); форк сохраняет ту же лицензию.
