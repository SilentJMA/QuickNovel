<div align="center">

<img src="./app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Icono de QuickNovel" title="Icono de QuickNovel" width="80"/>

# QuickNovel

### Descargador de novelas y lector de EPUB sin anuncios

[![Descargas en GitHub](https://img.shields.io/github/downloads/SilentJMA/QuickNovel/total?label=descargas&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF&style=flat)](https://github.com/SilentJMA/QuickNovel/releases)
[![Última versión](https://img.shields.io/github/v/release/SilentJMA/QuickNovel?label=versi%C3%B3n&labelColor=27303D&color=06599d)](https://github.com/SilentJMA/QuickNovel/releases/latest)
[![Licencia: GPL-3.0](https://img.shields.io/github/license/SilentJMA/QuickNovel?label=licencia&labelColor=27303D&color=0877d2)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?labelColor=27303D&logo=android&logoColor=FFFFFF)](https://github.com/SilentJMA/QuickNovel/releases/latest)

[English](README.md) | **Español** | [Français](README_FR.md) | [Deutsch](README_DE.md) | [Русский](README_RU.md) | [العربية](README_AR.md)

</div>

Aplicación Android de código abierto y sin anuncios para descargar novelas de la web y leerlas sin
conexión. También funciona como un lector de EPUB normal.

QuickNovel lo escribió [LagradOst](https://github.com/LagradOst). Este repositorio es un fork de
[su proyecto](https://github.com/LagradOst/QuickNovel): todos los scrapers, el motor de descargas y el
lector son su trabajo y siguen bajo su licencia aquí. El fork conserva esa base y rehace encima la
biblioteca, la pantalla de búsqueda y la de descargas.

Este es un proyecto personal. Ajusto la app a mis propias preferencias, y este fork no tiene nada
que ver con el QuickNovel original más allá del código heredado: nada de lo que hay aquí está
respaldado por el proyecto original ni por su autor.

## Descargar

**[Última versión](https://github.com/SilentJMA/QuickNovel/releases/latest)** &middot; versión 3.9.2
&middot; Android 6.0 (API 23) y posteriores &middot; GPL-3.0

El ID de la aplicación sigue siendo `com.lagradost.quicknovel`, así que desinstala la app oficial antes
de instalar esta: las dos no pueden estar instaladas a la vez.

## Funciones

- **64 fuentes.** Busca y descarga entre scrapers independientes, así una web que desaparece solo te
  cuesta esa fuente.
- **Catálogos OPDS.** Explora Project Gutenberg y Wolne Lektury sin cuenta, añade cualquier otro
  catálogo OPDS pegando su URL y descarga el EPUB directamente en tu biblioteca.
- **Lector de EPUB.** Tamaño de texto, tipografía, colores y temas, paso de página, síntesis de voz con
  notificación de reproducción y opción de entregar el libro a un lector externo.
- **Lista de capítulos.** Filtra los capítulos por título y ve de un vistazo cuáles están ya guardados
  en el dispositivo y cuáles hay que descargar.
- **Búsqueda dentro del libro.** Localiza una palabra entre los capítulos que tienes en local; cada
  coincidencia se resalta en su sitio mientras avanzas por ellas.
- **Exportar a EPUB.** Empaqueta los capítulos descargados en un archivo que se construye y se valida
  antes de escribir nada, y se guarda con el selector de archivos del sistema.
- **Descargas en segundo plano.** Una cola de WorkManager que sigue funcionando mientras lees o sales
  de la app, con pausa, reanudación y parada desde la pantalla de la cola.
- **Biblioteca.** Solo portadas en modo cuadrícula, con las insignias de capítulos y progreso sobre la
  portada; un modo lista que lleva título, autor y progreso. Filtra por descargas, Leyendo, Postergado,
  Planeo leer o Completado, ordena toda la biblioteca, y la selección sobrevive a un reinicio.
- **Actualizaciones.** Una sola pantalla con lo que cambió: primero la cola de descargas, después las
  novelas que ganaron capítulos desde la última lectura, agrupadas en Hoy, Ayer y Anteriores.
- **Omisión de Cloudflare.** Una instancia local de FlareSolverr cuando hay alguna accesible; si no, un
  desafío WebView dentro de la app.
- **Copias de seguridad.** Exporta y restaura tu biblioteca a un archivo, además de la selección de
  idioma por fuente y rutas de descarga configurables.

## Capturas

<img src="./.github/library.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/history.jpg" height="400"/><img src="./.github/updates.jpg" height="400"/>

## Fuentes

Las 64 fuentes vienen de `app/src/main/java/com/lagradost/quicknovel/util/Apis.kt`: 62 scrapers,
ordenados por nombre en tiempo de ejecución, y dos catálogos OPDS.

### Añadir un catálogo OPDS

Cualquier feed OPDS 1.x se puede añadir por su dirección. Project Gutenberg es el ejemplo: es público,
estable y ya viene incluido en la app, así que el diálogo es un buen sitio para probarlo.

1. Abre la pestaña **Buscar** y toca **Add OPDS catalog**, el botón con el signo más de la fila que hay
   bajo el campo de búsqueda.
2. Escribe un nombre y la dirección. `Project Gutenberg` se rechaza porque ya existe un catálogo con ese
   nombre, así que ponle `Gutenberg`; la dirección es `https://www.gutenberg.org/ebooks.opds/`.
3. Confirma el diálogo. El catálogo se suma a la lista de fuentes, ya activado.
4. Toca su fila para explorarlo. Una sección abre un nivel más del árbol, un libro ofrece sus formatos y,
   al elegir uno, el EPUB se descarga en tu biblioteca.
5. El icono de búsqueda de la barra superior busca solo en ese catálogo. Si el catálogo no publica
   búsqueda, avisa con un mensaje.

Los únicos requisitos son un nombre que ningún catálogo use todavía y una dirección que empiece por
`http://` o `https://`. El diálogo no tiene campo de idioma, así que el catálogo aparece como inglés.
Para quitar un catálogo que hayas añadido, mantén pulsada su fila.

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

Las webs van y vienen. Un scraper que deja de funcionar se lleva su fuente y nada más.

## Compilar

Requiere JDK 21 y un SDK de Android con la plataforma 37 y build-tools 37.0.0. Gradle 9.4.1 viene con
el wrapper.

```bash
./gradlew :app:assembleDebug       # APK de depuración, se instala junto a la app oficial
./gradlew :app:assembleRelease     # APK de publicación sin firmar en app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest   # pruebas unitarias
```

Las compilaciones de publicación locales no están firmadas. `.github/workflows/release.yml` firma con
un keystore que llega por los secretos del repositorio y publica el resultado en Releases.

## Contribuir

Las incidencias y los pull requests son bienvenidos. Para un fallo en una fuente concreta, indica la
fuente y el libro que estabas mirando. Este fork mantiene una sola rama de larga vida, `master`; las
versiones salen de etiquetas `v*`.

## Créditos

QuickNovel es la app de [LagradOst](https://github.com/LagradOst), y este fork no existiría sin ella.
Gracias a él y a todas las personas que contribuyeron al proyecto original, incluidos los
mantenedores de cada scraper.

## Aviso legal

Cualquier problema legal sobre el contenido de esta aplicación debe tratarse con los alojadores de
archivos y los proveedores mismos, ya que no tenemos relación con ellos. En caso de infracción de
derechos de autor, contacta con las partes responsables o con los sitios directamente.

La app es solo para uso educativo y personal. QuickNovel no aloja contenido y no controla qué material
se publica o se retira. Funciona como cualquier otro buscador, por ejemplo Google: rastrea, agrega y
muestra enlaces en una interfaz cómoda. Solo extrae datos de sitios de terceros accesibles
públicamente desde cualquier navegador normal. Es responsabilidad del usuario evitar acciones que
puedan infringir las leyes de su jurisdicción. Usa QuickNovel bajo tu propio riesgo.

## Licencia

GPL-3.0, consulta [LICENSE](LICENSE). QuickNovel es originalmente de
[LagradOst](https://github.com/LagradOst/QuickNovel); este fork mantiene la misma licencia.
