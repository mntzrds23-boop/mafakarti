# خريطة مشروع «مفكرتي» (PROJECT_MAP.md)

تطبيق ويب تقدمي (PWA) عربي (RTL) لتدوين الملاحظات وقوائم المهام، يعمل محلياً عبر `localStorage` مع دعم الوضع الفاتح/الداكن، لوحات الألوان، التصنيفات، ربط الملاحظات بـ `@`، مراجعة اليوم، سلة المحذوفات، والنسخ الاحتياطي/التصدير.

## الملفات الرئيسية

- **`index.html`**: البنية الأساسية للواجهة:
  - الوسم `<meta name="theme-color" id="themeColorMeta">` لمطابقة لون شريط النظام مع خلفية التطبيق (`--bg-app`).
  - الشريط العلوي (`.app-header`): شعار وعنوان «مفكرتي» مع عداد الملاحظات، أزرار دائرية متناسقة (`#dailyReviewBtn` لمراجعة اليوم، `#layoutToggleBtn` لتبديل العرض، `#themeSettingsBtn` للمظهر والإعدادات)، شريط البحث (`#searchInput`)، وشريط الفلاتر (`.filter-bar`) وتصفية التصنيفات (`#categoryFilterSelect`) وسلة المحذوفات (`#trashFilterChip`).
  - مساحة العمل (`<main class="app-main">`): قسم الملاحظات المثبتة (`#pinnedSection`) والأخرى (`#othersSection`) والحالة الفارغة (`#emptyState`) وزر الإضافة العائم (`#addNoteBtn`).
  - نافذة **وضع القراءة الأول (البطاقة)** (`#readModal`): لعرض الملاحظات الموجودة بشكل مريح ونظيف (العنوان الكبير، الأيقونة، وسوم النوع والتصنيف والتحديث، النص الكامل مع روابط `@` القابلة للنقر، أو قائمة المهام التفاعلية، مع زر التبديل السريع `#switchToBookModeBtn` إلى وضع الكتاب و `#switchToCustomModeBtn` إلى الوضع المخصّص، وأزرار التثبيت والحذف وزر «تعديل» للانتقال إلى المحرر).
  - شاشة **وضع القراءة الثاني (وضع الكتاب / تركيز كامل)** (`#bookReadView`): تعرض الملاحظة على كامل الشاشة مثل صفحة كتاب هادئة وواسعة بدون خلفية مزدحمة، مع شريط علوي خفيف للتحكم بحجم الخط (`A-` / `A+`) واختيار خلفية القراءة (`فاتح` / `ورق دافئ Sepia` / `داكن`) وزر `#switchToCardModeBtn` للعودة إلى وضع البطاقة و `#bookToCustomModeBtn` للانتقال إلى الوضع المخصّص، بالإضافة لأزرار التثبيت والتعديل والإغلاق.
  - شاشة **وضع القراءة الثالث (الوضع المخصّص / Custom Mode)** (`#customReadView`): وضع قراءة ودراسة مريح وقابل للتخصيص الكامل؛ يضم لوحة ألوان قابلة للطي (`#customStylePanel`) لاختيار ألوان سريعة أو منتقي لون حر `<input type="color">` للخلفية والنص وتمييز `«...»` والتظليل `==...==` مع زر «إعادة الضبط»، إضافة إلى شريط ألوان مصغّر (`#customWordColorBar`) يظهر عند الضغط المطوّل أو النقر المزدوج على أي كلمة لتلوينها وحفظها ضمن `wordColors` لكل ملاحظة.
  - نافذة **وضع التعديل والإنشاء** (`#noteModal`): لإنشاء ملاحظة جديدة أو تعديل ملاحظة موجودة بعد الضغط على «تعديل»، تشمل تبويبات النوع، اختيار الأيقونة والتصنيف، حقل العنوان (`#noteTitleInput`)، محرر النص مع الإكمال التلقائي لـ `@` (`#mentionDropdown`)، محرر قائمة المهام (`#checklistEditorWrap`)، واختيار لون البطاقة (`#colorPickerWrap`).
  - نافذة **المظهر والإعدادات** (`#settingsModal`): تبديل الوضع الفاتح/الداكن، اختيار وضع القراءة المفضّل (البطاقة / الكتاب / المخصّص)، اختيار لوحة الألوان، التصدير/الاستيراد بصيغة `JSON`، وتصدير ملفات المشروع `ZIP`.
  - إشعار التراجع (`#toast`).

- **`styles.css`**: التنسيقات ونظام التصميم:
  - متغيرات الألوان واللوحات (`[data-theme="light"]`, `[data-theme="dark"]`, `[data-palette="indigo|emerald|rose|amber"]`) ومتغيرات التركيز الناعم (`--focus-border`, `--focus-ring`) وحدود النوافذ الهادئة (`--modal-border`, `--shadow-modal`).
  - تنسيقات نوافذ الحوار (`.modal-sheet`, `.modal-header`, `.modal-footer`) بدون خطوط فاصلة بارزة، وتنسيقات وضع القراءة الأول (`.read-modal-*`, `.read-switch-pill`, `.read-checklist`, `.read-check-item`).
  - تنسيقات وضع الكتاب كامل الشاشة (`.book-read-overlay`, `.book-topbar`, `.book-page`, `.book-checklist`) مع أنظمة الألوان الثلاثة (`[data-book-theme="light|sepia|dark"]`) وحجم الخط المرن (`--book-font-size`) وتخطيط الموبايل المتجاوب.
  - تنسيقات الوضع المخصّص (`.custom-read-overlay`, `.custom-topbar`, `.custom-style-panel`, `.custom-page`, `.custom-quote-mark`, `.custom-highlight-mark`, `.custom-word-token`, `.custom-word-bar`) مع متغيرات الألوان الحرّة (`--custom-bg`, `--custom-text`, `--custom-quote-bg`, `--custom-highlight-bg`, `--custom-font-size`).
  - تنسيقات حقول المحرر مع تخفيف إطار التركيز (`:focus`) لتجنب الإطارات البنفسجية الحادة.

- **`app.js`**: منطق التطبيق الكامل (IIFE):
  - **التخزين (`Storage`)**: يحفظ البيانات تحت المفتاح `STORAGE_KEY = 'arabic_notes_app_v1'` متضمناً تفضيلات وضع القراءة داخل `settings` (`readMode`, `bookTheme`, `bookFontSize`, `customBgColor`, `customTextColor`, `customQuoteColor`, `customHighlightColor`, `customFontSize`) وتلوين الكلمات داخل `note.wordColors`.
  - **مزامنة الويدجت (`syncWidgetIfNative`)**: تتحقق من `window.Capacitor?.isNativePlatform()` وتمرّر الملاحظات المثبّتة وغير المحذوفة إلى الجسر الأصلي `WidgetBridge.syncPinnedNotes({ notes })` عند بدء التشغيل وبعد أي حفظ أو تعديل أو تثبيت أو حذف أو استعادة أو استيراد دون التأثير على نسخة الويب.
  - **المظهر والتخطيط (`applyThemeAndLayout`, `sanitizeReadingSettings`, `syncThemeColorMeta`)**: يحدّث `data-theme` و `data-palette` وتخطيط الشبكة/القائمة وإعدادات وضع الكتاب (`data-book-theme`, `--book-font-size`) وإعدادات الوضع المخصّص (`--custom-bg`, `--custom-text`, `--custom-quote-bg`, `--custom-highlight-bg`, `--custom-font-size`) ولون `<meta name="theme-color">` ديناميكياً.
  - **العرض وروابط `@` (`renderSafeTextWithMentions`, `buildNoteCard`, `renderNotes`)**: يبني البطاقات ويفعّل روابط `@` للفتح في وضع القراءة المفضّل (`openNoteReadingView`).
  - **أوضاع القراءة الثلاثة (`openNoteReadingView`, `switchReadingMode`, `openReadModal`, `openBookRead`, `openCustomRead`, `renderCustomSafeText`, `openWordColorBar`, `applyWordColorChoice`, `toggleReadChecklistItem`)**: تدير وضع البطاقة (`#readModal`) ووضع الكتاب (`#bookReadView`) والوضع المخصّص (`#customReadView`) مع التبديل السريع بينها وحفظ الاختيار، ودعم العلامات التلقائية (`«...»`, `==...==`) وتلوين الكلمات بالضغط المطوّل/النقر المزدوج بأسلوب آمن ضد XSS مع إبقاء روابط `@` قابلة للنقر.
  - **وضع التعديل (`openNoteModal`, `saveEditorNote`, `renderChecklistEditor`, `renderMentionDropdown`)**: مخصص لإنشاء ملاحظة جديدة أو التعديل بعد القراءة مع الحفاظ على `wordColors`، ومنع التركيز التلقائي على العنوان عند فتح ملاحظة موجودة أو على الأجهزة اللمسية.
  - **الإجراءات والنسخ الاحتياطي**: التثبيت، سلة المحذوفات والاستعادة والحذف النهائي، التراجع عبر Toast، تصدير/استيراد `JSON` (مع الحفاظ على `wordColors` والتوافق مع الملاحظات القديمة)، وتصدير المشروع `ZIP` (`exportProjectZip`).

- **`manifest.json`**: بيانات تطبيق الويب التقدمي (PWA) مع `theme_color: "#f4f6fa"` و `background_color: "#f4f6fa"` متناسقة مع خلفية التطبيق.

- **`sw.js`**: عامل الخدمة (Service Worker) للتخزين المؤقت والعمل دون اتصال (`mafakrati-v11`).

- **`icon-192.png`**, **`icon-512.png`**: أيقونات التطبيق.

## حزمة أندرويد (Capacitor / Android)

- **`package.json`**, **`package-lock.json`**: إعداد حزم `@capacitor/core` و `@capacitor/cli` و `@capacitor/android` مع أوامر `build:www` و `cap:sync`.
- **`capacitor.config.json`**: إعدادات Capacitor (`appId: "com.mafakarti.notes"`, `appName: "مفكرتي"`, `webDir: "www"`).
- **`scripts/copy-www.mjs`**: سكربت ينسخ ملفات الويب الحالية من الجذر (`index.html`, `styles.css`, `app.js`, `manifest.json`, `sw.js`, `icon-192.png`, `icon-512.png`) إلى مجلد `www/` أثناء البناء دون تعديل أو حذف ملفات الجذر الخاصة بـ GitHub Pages.
- **`android/`**: مشروع أندرويد النظيف المولّد عبر Capacitor باسم «مفكرتي» ومعرّف `com.mafakarti.notes`، ويتضمن 3 ويدجات أصلية للشاشة الرئيسية:
  - `WidgetBridgePlugin.java` و `MainActivity.java`: جسر Capacitor محلي يحفظ جميع الملاحظات غير المحذوفة (`isPinned` + التصنيفات) كـ `JSON` في `SharedPreferences` (`mafakarti_widget_prefs`)، ويدعم فتح ملاحظة محددة أو محرر ملاحظة جديدة من الويدجت عبر `consumePendingAction`، واسترجاع تعديلات قوائم المهام المعلّقة (`pendingChecklistToggles`) عبر `getAndClearPendingToggles()` قبل أي إعادة مزامنة، وطلب التثبيت المباشر عبر `requestPinWidget`.
  - `WidgetConfigActivity.java` و `WidgetConfigHelper.java`: شاشة إعدادات مستقلة لكل ويدجت (`appWidgetId`) تدعم `reconfigurable` مع معاينة حية للثيمات (بنفسجي عصري داكن، لافندر فاتح، أسود مطفي، ورقي دافئ، أبيض كلاسيكي، أخضر هادئ، شفاف زجاجي فاتح وداكن، داكن ليلي، أصفر لاصق) والأنماط والخطوط والفلترة (المثبتة / تصنيف محدد / اختيار يدوي).
  - `MafakartiWidgetProvider.java` («ملاحظة مربعة 2×2») و `MafakartiTallWidgetProvider.java` («بطاقة طويلة 2×3») مع `MafakartiWidgetService.java`: عرض قوائم المهام بأسطر تفاعلية مستقلة قابلة للنقر من خارج التطبيق عبر `PendingIntent.getBroadcast` (`ACTION_TOGGLE_CHECKLIST_ITEM`) مع علامة الصح `☑` وتسطير وتعتيم خفيف للنص المنجز، وشارة التصنيف أسفل العنوان بحجم أصغر حتى لا ينقص العنوان، وتعديل الأسطر ديناميكياً حسب الارتفاع (`onAppWidgetOptionsChanged`).
  - `QuickListWidgetProvider.java` و `QuickListWidgetService.java` («قائمة سريعة 4×2»): يدعم جميع الثيمات بما فيها البنفسجي العصري واللافندر الفاتح و3 أشكال (صفوف بطاقات واسعة، مدمج بدون إطارات بفواصل خفيفة، شبكة بطاقات دائرية بعمودين)، وترويسة مخصّصة، وزر `+` عائم لإنشاء ملاحظة جديدة فوراً.
  - ملفات الموارد: `widget_mafakarti.xml`، `widget_note_item.xml`، `widget_checklist_item.xml`، `widget_quick_list.xml`، `widget_quick_list_item.xml`، `widget_quick_list_compact_item.xml`، `widget_quick_list_badge_row.xml`، `activity_widget_config.xml`، `mafakarti_widget_info.xml`، `mafakarti_tall_widget_info.xml`، `mafakarti_quick_list_widget_info.xml`، و `AndroidManifest.xml`.
- **`.github/workflows/build-apk.yml`**: مسار GitHub Actions يبني تلقائياً ملف `app-debug.apk` ويرفعه كـ Artifact باسم `mafakarti-debug-apk` عند `workflow_dispatch` أو `push` على فرع `main`.
- **`.gitignore`**: يستثني `node_modules/` و `www/` ومخرجات بناء Gradle داخل `android/`.

