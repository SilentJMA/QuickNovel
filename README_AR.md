<div align="center">

<img src="./app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="أيقونة QuickNovel" title="أيقونة QuickNovel" width="80"/>

# QuickNovel

### تنزيل الروايات وقراءة EPUB بلا إعلانات

[![التنزيلات من GitHub](https://img.shields.io/github/downloads/SilentJMA/QuickNovel/total?label=%D8%A7%D9%84%D8%AA%D9%86%D8%B2%D9%8A%D9%84%D8%A7%D8%AA&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF&style=flat)](https://github.com/SilentJMA/QuickNovel/releases)
[![أحدث إصدار](https://img.shields.io/github/v/release/SilentJMA/QuickNovel?label=%D8%A7%D9%84%D8%A5%D8%B5%D8%AF%D8%A7%D8%B1&labelColor=27303D&color=06599d)](https://github.com/SilentJMA/QuickNovel/releases/latest)
[![الرخصة: GPL-3.0](https://img.shields.io/github/license/SilentJMA/QuickNovel?label=%D8%A7%D9%84%D8%AA%D8%B1%D8%AE%D9%8A%D8%B5&labelColor=27303D&color=0877d2)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?labelColor=27303D&logo=android&logoColor=FFFFFF)](https://github.com/SilentJMA/QuickNovel/releases/latest)

[English](README.md) | [Español](README_ES.md) | [Français](README_FR.md) | [Deutsch](README_DE.md) | [Русский](README_RU.md) | **العربية**

</div>

تطبيق أندرويد مفتوح المصدر وبلا إعلانات لتنزيل الروايات من الويب وقراءتها دون اتصال. يعمل أيضًا
كقارئ EPUB عادي.

كتب QuickNovel الأصل هو [LagradOst](https://github.com/LagradOst). هذا المستودع Git fork
[لمشروعه](https://github.com/LagradOst/QuickNovel): كل أدوات الاستخراج ومحرك التنزيل والقارئ من
عمله وتبقى هنا تحت رخصته. يحتفظ هذا التفريع بذلك الأساس ويعيد بناء المكتبة وشاشة البحث وشاشة
التنزيلات فوقه.

هذا مشروع شخصي. أعدّل التطبيق بما يناسب تفضيلاتي، وهذا التفريع لا علاقة له بـ QuickNovel الأصلي
عدا الشيفرة الموروثة: لا شيء هنا معتمد أو مدعوم من المشروع الأصلي أو مؤلفه.

## التنزيل

**[أحدث إصدار](https://github.com/SilentJMA/QuickNovel/releases/latest)** &middot; الإصدار 3.9.2
&middot; أندرويد 6.0 (API 23) وما بعده &middot; GPL-3.0

يبقى معرّف التطبيق `com.lagradost.quicknovel`، لذا أزل التطبيق الرسمي قبل تثبيت هذا الإصدار: لا يمكن
تثبيتهما معًا.

## المزايا

- **64 مصدرًا.** ابحث ونزّل عبر أدوات استخراج مستقلة، فسقوط موقع لا يكلفك سوى ذلك المصدر.
- **كتالوجات OPDS.** تصفّح Project Gutenberg وWolne Lektury دون حساب، وأضف أي كتالوج OPDS آخر
  بعنوانه، ونزّل ملف EPUB مباشرة إلى مكتبتك.
- **قارئ EPUB.** حجم النص والخط والألوان والسمات وتقليب الصفحات وتحويل النص إلى كلام مع إشعار
  تشغيل، وإمكانية تسليم الكتاب إلى قارئ خارجي.
- **قائمة الفصول.** رشّح الفصول بالعنوان واعرف بنظرة أيها محفوظ على الجهاز وأيها ما زال بحاجة إلى
  تنزيل.
- **البحث داخل الكتاب.** ابحث عن كلمة بين الفصول الموجودة محليًا؛ تُبرز كل مطابقة في مكانها أثناء
  الانتقال بينها.
- **التصدير إلى EPUB.** حزم الفصول المنزّلة في أرشيف يُبنى ويُتحقق منه قبل كتابة أي شيء، ثم يُحفظ
  عبر منتقي ملفات النظام.
- **تنزيلات في الخلفية.** قائمة WorkManager تستمر أثناء القراءة أو بعد مغادرة التطبيق، مع الإيقاف
  المؤقت والاستئناف والإيقاف من شاشة القائمة.
- **المكتبة.** الأغلفة فقط في وضع الشبكة، مع شارات الفصول والتقدم على الغلاف؛ ووضع قائمة يحمل
  العنوان والمؤلف وتقدمك. رشّح حسب المنزّلة أو قيد القراءة أو متوقف مؤقتًا أو للقراءة لاحقًا أو مكتمل،
  ورتّب المكتبة كاملة، ويبقى الاختيار بعد إعادة التشغيل.
- **التحديثات.** شاشة واحدة لما تغيّر: قائمة التنزيل أولًا، ثم الروايات التي زادت فصولها منذ آخر
  قراءة، مجمّعة في اليوم وأمس وسابقًا.
- **تجاوز Cloudflare.** نسخة FlareSolverr محلية عند توفرها، وإلا تحدٍّ عبر WebView داخل التطبيق.
- **النسخ الاحتياطي.** تصدير المكتبة إلى ملف واستعادتها منه، إضافة إلى اختيار لغة كل مصدر ومسارات
  تنزيل قابلة للضبط.

## لقطات الشاشة

<img src="./.github/library.jpg" height="400"/><img src="./.github/search.jpg" height="400"/><img src="./.github/history.jpg" height="400"/><img src="./.github/updates.jpg" height="400"/>

## المصادر

64 مصدرًا تأتي من `app/src/main/java/com/lagradost/quicknovel/util/Apis.kt`: 62 أداة استخراج مفعّلة
تُرتّب بالاسم عند التشغيل، إضافةً إلى كتالوجَي OPDS.

### إضافة كتالوج OPDS

يمكن إضافة أي تغذية OPDS 1.x بعنوانها. Project Gutenberg مثال مناسب: التغذية عامة ومستقرة وموجودة
أصلًا في التطبيق، فالنافذة مكان آمن لتجربتها.

1. افتح تبويب **بحث** واضغط **Add OPDS catalog**، زرّ الإضافة في الصف تحت حقل البحث.
2. اكتب اسمًا والعنوان. يُرفض `Project Gutenberg` لأن كتالوجًا بهذا الاسم موجود، فسمّه `Gutenberg`،
   والعنوان هو `https://www.gutenberg.org/ebooks.opds/`.
3. أكّد النافذة. ينضم الكتالوج إلى قائمة المصادر وهو مفعّل.
4. اضغط سطره للتصفح. يفتح القسم مستوى أعمق، ويعرض الكتاب صيغه، واختيار صيغة ينزّل ملف EPUB إلى
   مكتبتك.
5. أيقونة البحث في الشريط العلوي تبحث في هذا الكتالوج وحده. وإذا كان الكتالوج لا يوفّر البحث ظهرت
   رسالة تنبيه.

الشرطان الوحيدان اسم لا يستخدمه كتالوج آخر وعنوان يبدأ بـ `http://` أو `https://`. لا تحتوي النافذة
على حقل للغة، لذا يُدرج الكتالوج باسم الإنجليزية. ولحذف كتالوج أضفته، اضغط سطره مطولًا.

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

المواقع تأتي وتذهب. أداة استخراج تتوقف عن العمل تأخذ مصدرها وحده ولا شيء غيره.

## البناء

يتطلب JDK 21 وAndroid SDK يتضمن المنصة 37 وbuild-tools 37.0.0. يأتي Gradle 9.4.1 مع الغلاف
(wrapper).

```bash
./gradlew :app:assembleDebug       # نسخة تصحيح، تُثبَّت بجانب التطبيق الرسمي
./gradlew :app:assembleRelease     # نسخة إصدار غير موقّعة في app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest   # اختبارات الوحدة
```

نسخ الإصدار المحلية غير موقّعة. يوقّع `.github/workflows/release.yml` بمخزن مفاتيح يصل عبر أسرار
المستودع وينشر الناتج في Releases.

## المساهمة

المشكلات وطلبات السحب مرحّب بها. لخطأ في مصدر معيّن، اذكر المصدر والكتاب الذي كنت تنظر إليه. يحتفظ
هذا التفريع بفرع واحد طويل العمر هو `master`؛ وتصدر النسخ من وسوم `v*`.

## الشكر

QuickNovel تطبيق [LagradOst](https://github.com/LagradOst)، وهذا التفريع لن يوجد بدونه. الشكر له
ولكل من ساهم في المشروع الأصلي، بمن فيهم القائمون على أدوات الاستخراج المختلفة.

## إخلاء المسؤولية

أي مسألة قانونية تخص المحتوى في هذا التطبيق يجب أن تُطرح على مستضيفي الملفات والمزوّدين أنفسهم،
لأننا لسنا تابعين لهم. في حال انتهاك حقوق النشر، تواصل مع الجهات المسؤولة أو مع المواقع مباشرة.

التطبيق للاستخدام التعليمي والشخصي فقط. لا يستضيف QuickNovel أي محتوى ولا يتحكم في ما يُنشر أو
يُزال. يعمل كأي محرك بحث آخر مثل Google: يزحف ويجمع ويعرض الروابط في واجهة مريحة. إنه يستخرج فقط
بيانات مواقع خارجية متاحة للعامة من أي متصفح عادي. ومسؤولية المستخدم تجنّب أي تصرف قد يخالف قوانين
مكان إقامته. استخدم QuickNovel على مسؤوليتك.

## الرخصة

GPL-3.0، انظر [LICENSE](LICENSE). QuickNovel في الأصل من
[LagradOst](https://github.com/LagradOst/QuickNovel)؛ وهذا التفريع يحتفظ بالرخصة نفسها.
