(() => {
      'use strict';

      /* =========================================
         1. Storage Module
      ========================================= */
      const STORAGE_KEY = 'arabic_notes_app_v1';

      const BOOK_FONT_MIN = 15;
      const BOOK_FONT_MAX = 29;
      const BOOK_FONT_STEP = 2;
      const BOOK_THEME_COLORS = {
        light: '#fcfcfd',
        sepia: '#f4ecd8',
        dark: '#111318'
      };

      const CUSTOM_FONT_MIN = 15;
      const CUSTOM_FONT_MAX = 29;
      const CUSTOM_FONT_STEP = 2;
      const CUSTOM_DEFAULT_BG = '#f7f4eb';
      const CUSTOM_DEFAULT_TEXT = '#26231d';
      const CUSTOM_DEFAULT_QUOTE = '#fde047';
      const CUSTOM_DEFAULT_HIGHLIGHT = '#bbf7d0';
      const CUSTOM_DEFAULT_FONT_SIZE = 19;

      const DEFAULT_SETTINGS = {
        theme: 'light',
        palette: 'indigo',
        layout: 'grid',
        readMode: 'card',
        bookTheme: 'sepia',
        bookFontSize: 19,
        customBgColor: CUSTOM_DEFAULT_BG,
        customTextColor: CUSTOM_DEFAULT_TEXT,
        customQuoteColor: CUSTOM_DEFAULT_QUOTE,
        customHighlightColor: CUSTOM_DEFAULT_HIGHLIGHT,
        customFontSize: CUSTOM_DEFAULT_FONT_SIZE
      };

      const SEED_NOTES = [
        {
          id: 'seed-1',
          format: 'checklist',
          title: 'مهام اليوم السريعة',
          icon: '✅',
          category: 'مهام',
          content: '',
          items: [
            { id: 'i-1', text: 'مراجعة جدول الأعمال الصباحي', done: true },
            { id: 'i-2', text: 'كتابة ملخص الأفكار الجديدة', done: false },
            { id: 'i-3', text: 'الرد على الرسائل المهمة', done: false }
          ],
          color: 'amber',
          pinned: true,
          updatedAt: Date.now() - 1000 * 60 * 30
        },
        {
          id: 'seed-2',
          format: 'color',
          title: 'فكرة مشروع جديد',
          icon: '💡',
          category: 'أفكار',
          content: 'تصميم واجهة عربية بسيطة تركز على سهولة الاستخدام بيد واحدة مع دعم كامل للوضع الليلي.',
          items: [],
          color: 'sky',
          pinned: false,
          updatedAt: Date.now() - 1000 * 60 * 120
        },
        {
          id: 'seed-3',
          format: 'text',
          title: 'ملاحظة نصية سريعة',
          icon: '📝',
          category: 'شخصي',
          content: 'يمكنك ربط هذه الملاحظة مع @فكرة_مشروع_جديد أو كتابة @ داخل المحرر، كما يمكنك تجربة زر «مراجعة اليوم» بالأعلى.',
          items: [],
          color: 'amber',
          pinned: false,
          updatedAt: Date.now() - 1000 * 60 * 240
        }
      ];

      const Storage = {
        load() {
          try {
            const raw = localStorage.getItem(STORAGE_KEY);
            if (!raw) {
              const initial = {
                initialized: true,
                notes: SEED_NOTES,
                settings: { ...DEFAULT_SETTINGS }
              };
              this.save(initial);
              return initial;
            }
            const parsed = JSON.parse(raw);
            return {
              initialized: true,
              notes: Array.isArray(parsed.notes) ? parsed.notes : [],
              settings: { ...DEFAULT_SETTINGS, ...(parsed.settings || {}) }
            };
          } catch {
            return {
              initialized: true,
              notes: [...SEED_NOTES],
              settings: { ...DEFAULT_SETTINGS }
            };
          }
        },
        save(data) {
          try {
            localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
          } catch {
            /* Graceful fallback in restricted environments */
          }
        }
      };

      /* =========================================
         2. Helpers & Arabic Search Normalization
      ========================================= */
      const uid = () => `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 7)}`;

      const isNoteDeleted = (note) => Boolean(note && note.isDeleted === true);

      const normalizeArabic = (str = '') =>
        str
          .toLowerCase()
          .replace(/[أإآ]/g, 'ا')
          .replace(/ى/g, 'ي')
          .replace(/ة/g, 'ه')
          .replace(/[\u064B-\u065F\u0670]/g, '');

      const toMentionKey = (title = '') =>
        normalizeArabic(title.trim().replace(/\s+/g, '_'));

      const formatRelativeDate = (ts) => {
        try {
          return new Intl.DateTimeFormat('ar-EG', {
            month: 'short',
            day: 'numeric',
            hour: '2-digit',
            minute: '2-digit'
          }).format(new Date(ts));
        } catch {
          return '';
        }
      };

      const FORMAT_LABELS = {
        text: 'نص',
        checklist: 'قائمة',
        color: 'ملونة'
      };

      /* =========================================
         3. App State
      ========================================= */
      const persisted = Storage.load();
      const state = {
        notes: persisted.notes,
        settings: persisted.settings,
        searchQuery: '',
        activeFilter: 'all',
        activeCategory: 'all',
        readingNoteId: null,
        editor: {
          id: null,
          format: 'text',
          icon: '',
          category: '',
          pinned: false,
          color: 'amber',
          items: []
        },
        mention: {
          items: [],
          activeIndex: 0
        },
        lastDeletedId: null,
        pendingImport: null,
        toastTimer: null,
        customWordSelection: null,
        longPressTimer: null
      };

      const syncWidgetIfNative = () => {
        try {
          const cap = window.Capacitor;
          if (!cap || typeof cap.isNativePlatform !== 'function' || !cap.isNativePlatform()) {
            return;
          }
          const widgetBridge = cap.Plugins && cap.Plugins.WidgetBridge;
          if (!widgetBridge || typeof widgetBridge.syncPinnedNotes !== 'function') {
            return;
          }

          const pinnedNotes = state.notes
            .filter((n) => n && n.pinned && !isNoteDeleted(n))
            .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
            .map((n) => ({
              id: String(n.id || ''),
              title: String(n.title || ''),
              content: String(n.content || ''),
              isChecklist: n.format === 'checklist',
              checklistItems: Array.isArray(n.items)
                ? n.items.map((item) => ({
                    id: String(item.id || ''),
                    text: String(item.text || ''),
                    done: Boolean(item.done)
                  }))
                : [],
              category: String(n.category || ''),
              icon: String(n.icon || ''),
              updatedAt: Number(n.updatedAt) || 0
            }));

          Promise.resolve(widgetBridge.syncPinnedNotes({ notes: pinnedNotes })).catch(() => {
            /* Ignore native widget sync errors */
          });
        } catch {
          /* Graceful fallback on web or unsupported environments */
        }
      };

      const persistState = () => {
        Storage.save({
          initialized: true,
          notes: state.notes,
          settings: state.settings
        });
        syncWidgetIfNative();
      };

      /* =========================================
         4. DOM References
      ========================================= */
      const els = {
        themeColorMeta: document.getElementById('themeColorMeta') || document.querySelector('meta[name="theme-color"]'),
        notesCountLabel: document.getElementById('notesCountLabel'),
        dailyReviewBtn: document.getElementById('dailyReviewBtn'),
        layoutToggleBtn: document.getElementById('layoutToggleBtn'),
        themeSettingsBtn: document.getElementById('themeSettingsBtn'),
        searchInput: document.getElementById('searchInput'),
        clearSearchBtn: document.getElementById('clearSearchBtn'),
        filterChips: document.querySelectorAll('.filter-chip[data-filter]'),
        categoryFilterSelect: document.getElementById('categoryFilterSelect'),
        trashFilterChip: document.getElementById('trashFilterChip'),
        pinnedSection: document.getElementById('pinnedSection'),
        pinnedGrid: document.getElementById('pinnedGrid'),
        othersSection: document.getElementById('othersSection'),
        othersHeading: document.getElementById('othersHeading'),
        othersGrid: document.getElementById('othersGrid'),
        emptyState: document.getElementById('emptyState'),
        emptyTitle: document.getElementById('emptyTitle'),
        emptyDesc: document.getElementById('emptyDesc'),
        addNoteBtn: document.getElementById('addNoteBtn'),

        // Read Modal
        readModal: document.getElementById('readModal'),
        switchToBookModeBtn: document.getElementById('switchToBookModeBtn'),
        switchToCustomModeBtn: document.getElementById('switchToCustomModeBtn'),
        readPinBtn: document.getElementById('readPinBtn'),
        readDeleteBtn: document.getElementById('readDeleteBtn'),
        closeReadModalBtn: document.getElementById('closeReadModalBtn'),
        readModalBody: document.getElementById('readModalBody'),
        readNoteIcon: document.getElementById('readNoteIcon'),
        readNoteTitle: document.getElementById('readNoteTitle'),
        readMetaRow: document.getElementById('readMetaRow'),
        readNoteContent: document.getElementById('readNoteContent'),
        readFooterCloseBtn: document.getElementById('readFooterCloseBtn'),
        readEditBtn: document.getElementById('readEditBtn'),

        // Book Reading Mode
        bookReadView: document.getElementById('bookReadView'),
        closeBookReadBtn: document.getElementById('closeBookReadBtn'),
        switchToCardModeBtn: document.getElementById('switchToCardModeBtn'),
        bookToCustomModeBtn: document.getElementById('bookToCustomModeBtn'),
        bookFontDecBtn: document.getElementById('bookFontDecBtn'),
        bookFontIncBtn: document.getElementById('bookFontIncBtn'),
        bookThemeBtns: document.querySelectorAll('.book-theme-btn'),
        bookPinBtn: document.getElementById('bookPinBtn'),
        bookEditBtn: document.getElementById('bookEditBtn'),
        bookScrollArea: document.getElementById('bookScrollArea'),
        bookNoteIcon: document.getElementById('bookNoteIcon'),
        bookNoteTitle: document.getElementById('bookNoteTitle'),
        bookMetaRow: document.getElementById('bookMetaRow'),
        bookNoteContent: document.getElementById('bookNoteContent'),

        // Custom Reading Mode
        customReadView: document.getElementById('customReadView'),
        closeCustomReadBtn: document.getElementById('closeCustomReadBtn'),
        customToCardModeBtn: document.getElementById('customToCardModeBtn'),
        customToBookModeBtn: document.getElementById('customToBookModeBtn'),
        customFontDecBtn: document.getElementById('customFontDecBtn'),
        customFontIncBtn: document.getElementById('customFontIncBtn'),
        customCustomizeToggleBtn: document.getElementById('customCustomizeToggleBtn'),
        customStylePanel: document.getElementById('customStylePanel'),
        customPresetBtns: document.querySelectorAll('.custom-preset-btn'),
        customBgColorInput: document.getElementById('customBgColorInput'),
        customTextColorInput: document.getElementById('customTextColorInput'),
        customQuoteColorInput: document.getElementById('customQuoteColorInput'),
        customHighlightColorInput: document.getElementById('customHighlightColorInput'),
        customResetColorsBtn: document.getElementById('customResetColorsBtn'),
        customPinBtn: document.getElementById('customPinBtn'),
        customEditBtn: document.getElementById('customEditBtn'),
        customScrollArea: document.getElementById('customScrollArea'),
        customNoteIcon: document.getElementById('customNoteIcon'),
        customNoteTitle: document.getElementById('customNoteTitle'),
        customMetaRow: document.getElementById('customMetaRow'),
        customNoteContent: document.getElementById('customNoteContent'),
        customWordColorBar: document.getElementById('customWordColorBar'),
        customWordColorBtns: document.querySelectorAll('#customWordColorBar [data-word-color]'),

        // Note Modal
        noteModal: document.getElementById('noteModal'),
        noteModalTitle: document.getElementById('noteModalTitle'),
        modalPinBtn: document.getElementById('modalPinBtn'),
        modalDeleteBtn: document.getElementById('modalDeleteBtn'),
        closeNoteModalBtn: document.getElementById('closeNoteModalBtn'),
        formatTabs: document.querySelectorAll('.format-tab'),
        noteTitleInput: document.getElementById('noteTitleInput'),
        emojiBtns: document.querySelectorAll('#emojiPickerRow .emoji-btn'),
        categoryBtns: document.querySelectorAll('#categoryPickerRow .category-chip'),
        textEditorWrap: document.getElementById('textEditorWrap'),
        noteContentInput: document.getElementById('noteContentInput'),
        mentionDropdown: document.getElementById('mentionDropdown'),
        checklistEditorWrap: document.getElementById('checklistEditorWrap'),
        checklistItemsContainer: document.getElementById('checklistItemsContainer'),
        addChecklistItemBtn: document.getElementById('addChecklistItemBtn'),
        colorPickerWrap: document.getElementById('colorPickerWrap'),
        colorSwatches: document.querySelectorAll('.color-swatch'),
        cancelNoteBtn: document.getElementById('cancelNoteBtn'),
        saveNoteBtn: document.getElementById('saveNoteBtn'),

        // Settings Modal
        settingsModal: document.getElementById('settingsModal'),
        closeSettingsModalBtn: document.getElementById('closeSettingsModalBtn'),
        themeModeBtns: document.querySelectorAll('.theme-mode-btn'),
        readModeBtns: document.querySelectorAll('.read-mode-btn'),
        paletteBtns: document.querySelectorAll('.palette-btn'),
        nativeWidgetSettingsGroup: document.getElementById('nativeWidgetSettingsGroup'),
        pinWidgetBtn: document.getElementById('pinWidgetBtn'),
        exportZipBtn: document.getElementById('exportZipBtn'),
        exportJsonBtn: document.getElementById('exportJsonBtn'),
        importJsonBtn: document.getElementById('importJsonBtn'),
        importJsonInput: document.getElementById('importJsonInput'),
        importChoiceBox: document.getElementById('importChoiceBox'),
        importChoiceText: document.getElementById('importChoiceText'),
        importMergeBtn: document.getElementById('importMergeBtn'),
        importReplaceBtn: document.getElementById('importReplaceBtn'),
        importCancelBtn: document.getElementById('importCancelBtn'),
        backupStatus: document.getElementById('backupStatus'),

        // Toast
        toast: document.getElementById('toast'),
        toastMessage: document.getElementById('toastMessage'),
        toastActionBtn: document.getElementById('toastActionBtn')
      };

      /* =========================================
         5. Theme & Layout Controllers
      ========================================= */
      const isValidHexColor = (val) => typeof val === 'string' && /^#[0-9a-fA-F]{6}$/.test(val.trim());

      const isDarkHexColor = (hex) => {
        if (!isValidHexColor(hex)) return false;
        const clean = hex.trim().slice(1);
        const r = parseInt(clean.slice(0, 2), 16);
        const g = parseInt(clean.slice(2, 4), 16);
        const b = parseInt(clean.slice(4, 6), 16);
        const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
        return lum < 0.5;
      };

      const hexToRgba = (hex, alpha) => {
        if (!isValidHexColor(hex)) return `rgba(247, 244, 235, ${alpha})`;
        const clean = hex.trim().slice(1);
        const r = parseInt(clean.slice(0, 2), 16);
        const g = parseInt(clean.slice(2, 4), 16);
        const b = parseInt(clean.slice(4, 6), 16);
        return `rgba(${r}, ${g}, ${b}, ${alpha})`;
      };

      const sanitizeReadingSettings = () => {
        if (!['card', 'book', 'custom'].includes(state.settings.readMode)) {
          state.settings.readMode = DEFAULT_SETTINGS.readMode;
        }
        if (!['light', 'sepia', 'dark'].includes(state.settings.bookTheme)) {
          state.settings.bookTheme = DEFAULT_SETTINGS.bookTheme;
        }
        const parsedSize = Number(state.settings.bookFontSize);
        if (!Number.isFinite(parsedSize)) {
          state.settings.bookFontSize = DEFAULT_SETTINGS.bookFontSize;
        } else {
          state.settings.bookFontSize = Math.min(BOOK_FONT_MAX, Math.max(BOOK_FONT_MIN, Math.round(parsedSize)));
        }

        if (!isValidHexColor(state.settings.customBgColor)) {
          state.settings.customBgColor = CUSTOM_DEFAULT_BG;
        }
        if (!isValidHexColor(state.settings.customTextColor)) {
          state.settings.customTextColor = CUSTOM_DEFAULT_TEXT;
        }
        if (!isValidHexColor(state.settings.customQuoteColor)) {
          state.settings.customQuoteColor = CUSTOM_DEFAULT_QUOTE;
        }
        if (!isValidHexColor(state.settings.customHighlightColor)) {
          state.settings.customHighlightColor = CUSTOM_DEFAULT_HIGHLIGHT;
        }
        const parsedCustomSize = Number(state.settings.customFontSize);
        if (!Number.isFinite(parsedCustomSize)) {
          state.settings.customFontSize = CUSTOM_DEFAULT_FONT_SIZE;
        } else {
          state.settings.customFontSize = Math.min(CUSTOM_FONT_MAX, Math.max(CUSTOM_FONT_MIN, Math.round(parsedCustomSize)));
        }
      };

      const syncThemeColorMeta = () => {
        if (!els.themeColorMeta) return;
        if (els.customReadView && els.customReadView.classList.contains('open')) {
          els.themeColorMeta.setAttribute('content', state.settings.customBgColor || CUSTOM_DEFAULT_BG);
          return;
        }
        if (els.bookReadView && els.bookReadView.classList.contains('open')) {
          els.themeColorMeta.setAttribute(
            'content',
            BOOK_THEME_COLORS[state.settings.bookTheme] || BOOK_THEME_COLORS.sepia
          );
          return;
        }
        els.themeColorMeta.setAttribute('content', state.settings.theme === 'dark' ? '#0f1117' : '#f4f6fa');
      };

      const applyThemeAndLayout = () => {
        sanitizeReadingSettings();
        const {
          theme,
          palette,
          layout,
          readMode,
          bookTheme,
          bookFontSize,
          customBgColor,
          customTextColor,
          customQuoteColor,
          customHighlightColor,
          customFontSize
        } = state.settings;
        document.documentElement.setAttribute('data-theme', theme);
        document.documentElement.setAttribute('data-palette', palette);

        if (els.bookReadView) {
          els.bookReadView.setAttribute('data-book-theme', bookTheme);
          els.bookReadView.style.setProperty('--book-font-size', `${bookFontSize}px`);
        }

        if (els.customReadView) {
          const darkBg = isDarkHexColor(customBgColor);
          els.customReadView.style.setProperty('--custom-bg', customBgColor);
          els.customReadView.style.setProperty('--custom-text', customTextColor);
          els.customReadView.style.setProperty('--custom-topbar-bg', hexToRgba(customBgColor, 0.92));
          els.customReadView.style.setProperty('--custom-surface', darkBg ? 'rgba(255, 255, 255, 0.08)' : 'rgba(15, 23, 42, 0.06)');
          els.customReadView.style.setProperty('--custom-surface-hover', darkBg ? 'rgba(255, 255, 255, 0.14)' : 'rgba(15, 23, 42, 0.11)');
          els.customReadView.style.setProperty('--custom-border', darkBg ? 'rgba(255, 255, 255, 0.14)' : 'rgba(15, 23, 42, 0.12)');
          els.customReadView.style.setProperty('--custom-quote-bg', customQuoteColor);
          els.customReadView.style.setProperty('--custom-quote-text', isDarkHexColor(customQuoteColor) ? '#f8fafc' : '#181c24');
          els.customReadView.style.setProperty('--custom-highlight-bg', customHighlightColor);
          els.customReadView.style.setProperty('--custom-highlight-text', isDarkHexColor(customHighlightColor) ? '#f8fafc' : '#181c24');
          els.customReadView.style.setProperty('--custom-font-size', `${customFontSize}px`);
        }

        if (els.customBgColorInput) els.customBgColorInput.value = customBgColor;
        if (els.customTextColorInput) els.customTextColorInput.value = customTextColor;
        if (els.customQuoteColorInput) els.customQuoteColorInput.value = customQuoteColor;
        if (els.customHighlightColorInput) els.customHighlightColorInput.value = customHighlightColor;
        if (els.customFontDecBtn) els.customFontDecBtn.disabled = customFontSize <= CUSTOM_FONT_MIN;
        if (els.customFontIncBtn) els.customFontIncBtn.disabled = customFontSize >= CUSTOM_FONT_MAX;
        els.customPresetBtns.forEach((btn) => {
          const isMatch =
            (btn.dataset.bg || '').toLowerCase() === customBgColor.toLowerCase() &&
            (btn.dataset.text || '').toLowerCase() === customTextColor.toLowerCase();
          btn.classList.toggle('active', isMatch);
        });

        if (els.bookFontDecBtn) els.bookFontDecBtn.disabled = bookFontSize <= BOOK_FONT_MIN;
        if (els.bookFontIncBtn) els.bookFontIncBtn.disabled = bookFontSize >= BOOK_FONT_MAX;
        els.bookThemeBtns.forEach((btn) => btn.classList.toggle('active', btn.dataset.bookTheme === bookTheme));
        els.readModeBtns.forEach((btn) => btn.classList.toggle('active', btn.dataset.readMode === readMode));

        syncThemeColorMeta();

        [els.pinnedGrid, els.othersGrid].forEach((grid) => {
          grid.classList.toggle('view-grid', layout === 'grid');
          grid.classList.toggle('view-list', layout === 'list');
        });

        els.layoutToggleBtn.innerHTML = layout === 'grid'
          ? `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><line x1="3" y1="6" x2="3.01" y2="6"/><line x1="3" y1="12" x2="3.01" y2="12"/><line x1="3" y1="18" x2="3.01" y2="18"/></svg>`
          : `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/></svg>`;
        els.layoutToggleBtn.title = layout === 'grid' ? 'التبديل إلى عرض القائمة' : 'التبديل إلى العرض الشبكي';

        els.themeModeBtns.forEach((btn) => btn.classList.toggle('active', btn.dataset.mode === theme));
        els.paletteBtns.forEach((btn) => btn.classList.toggle('active', btn.dataset.palette === palette));
      };

      /* =========================================
         6. Notes Rendering & Safe @Mention Links
      ========================================= */
      const createSvgIcon = (pathMarkup, size = 16) => {
        const span = document.createElement('span');
        span.style.display = 'inline-flex';
        span.innerHTML = `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">${pathMarkup}</svg>`;
        return span.firstElementChild;
      };

      const buildMentionLookup = () => {
        const map = new Map();
        state.notes.forEach((n) => {
          if (isNoteDeleted(n)) return;
          const title = (n.title || '').trim();
          if (!title) return;
          const key = toMentionKey(title);
          if (key && !map.has(key)) {
            map.set(key, n);
          }
        });
        return map;
      };

      const renderSafeTextWithMentions = (targetEl, text, mentionLookup, clickable = true) => {
        const pattern = /(^|\s)(@[^\s@]+)/g;
        let lastIndex = 0;
        let match;

        while ((match = pattern.exec(text)) !== null) {
          if (match.index > lastIndex) {
            targetEl.appendChild(document.createTextNode(text.slice(lastIndex, match.index)));
          }
          if (match[1]) {
            targetEl.appendChild(document.createTextNode(match[1]));
          }

          const fullToken = match[2];
          const rawBody = fullToken.slice(1);
          const trimmedBody = rawBody.replace(/[.,،؛:!?()[\]{}"']+$/g, '');
          const trailingPunct = rawBody.slice(trimmedBody.length);

          const linkedNote =
            mentionLookup.get(normalizeArabic(rawBody)) ||
            (trimmedBody ? mentionLookup.get(normalizeArabic(trimmedBody)) : null);

          if (linkedNote && clickable) {
            const mentionBtn = document.createElement('button');
            mentionBtn.type = 'button';
            mentionBtn.className = 'note-mention-link';
            const displayToken = mentionLookup.has(normalizeArabic(rawBody)) ? fullToken : `@${trimmedBody}`;
            mentionBtn.textContent = displayToken;
            mentionBtn.title = `فتح: ${(linkedNote.title || '').trim()}`;
            mentionBtn.addEventListener('click', (e) => {
              e.stopPropagation();
              openNoteReadingView(linkedNote.id);
            });
            targetEl.appendChild(mentionBtn);
            if (!mentionLookup.has(normalizeArabic(rawBody)) && trailingPunct) {
              targetEl.appendChild(document.createTextNode(trailingPunct));
            }
          } else {
            targetEl.appendChild(document.createTextNode(fullToken));
          }

          lastIndex = pattern.lastIndex;
        }

        if (lastIndex < text.length) {
          targetEl.appendChild(document.createTextNode(text.slice(lastIndex)));
        }
      };

      const buildNoteCard = (note, inTrash = false, mentionLookup = new Map()) => {
        const card = document.createElement('article');
        card.className = `note-card${inTrash ? ' trashed-card' : ''}`;
        card.dataset.id = note.id;
        if (note.format === 'color') {
          card.dataset.color = note.color || 'amber';
        }

        // Header
        const header = document.createElement('div');
        header.className = 'note-card-header';

        const titleWrap = document.createElement('div');
        titleWrap.className = 'note-card-title-wrap';

        const noteIcon = typeof note.icon === 'string' ? note.icon.trim() : '';
        if (noteIcon) {
          const iconEl = document.createElement('span');
          iconEl.className = 'note-card-icon';
          iconEl.setAttribute('aria-hidden', 'true');
          iconEl.textContent = noteIcon;
          titleWrap.appendChild(iconEl);
        }

        const titleEl = document.createElement('h3');
        titleEl.className = 'note-title';
        titleEl.textContent = (note.title || '').trim() || 'بدون عنوان';
        titleWrap.appendChild(titleEl);
        header.appendChild(titleWrap);

        if (!inTrash) {
          const pinBtn = document.createElement('button');
          pinBtn.type = 'button';
          pinBtn.className = `note-pin-btn${note.pinned ? ' pinned' : ''}`;
          pinBtn.title = note.pinned ? 'إلغاء التثبيت' : 'تثبيت الملاحظة';
          pinBtn.setAttribute('aria-label', pinBtn.title);
          pinBtn.innerHTML = `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M16 12V4h1V2H7v2h1v8l-2 2v2h5v6l1 1 1-1v-6h5v-2l-2-2z"/></svg>`;
          pinBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            togglePinNote(note.id);
          });
          header.appendChild(pinBtn);
        }

        card.appendChild(header);

        // Content based on format
        if (note.format === 'checklist') {
          const list = document.createElement('ul');
          list.className = 'card-checklist';
          const items = Array.isArray(note.items) ? note.items : [];
          const visibleItems = items.slice(0, 5);

          visibleItems.forEach((item) => {
            const li = document.createElement('li');
            li.className = `card-check-item${item.done ? ' done' : ''}`;

            const box = document.createElement('button');
            box.type = 'button';
            box.className = 'card-check-box';
            box.disabled = inTrash;
            box.setAttribute('aria-label', item.done ? 'إلغاء الإنجاز' : 'تحديد كمكتمل');
            if (item.done) {
              box.appendChild(createSvgIcon('<polyline points="20 6 9 17 4 12"/>', 12));
            }
            if (!inTrash) {
              box.addEventListener('click', (e) => {
                e.stopPropagation();
                toggleCardChecklistItem(note.id, item.id);
              });
            }

            const textSpan = document.createElement('span');
            textSpan.className = 'card-check-text';
            textSpan.textContent = item.text;

            li.append(box, textSpan);
            list.appendChild(li);
          });

          card.appendChild(list);

          if (items.length > 5) {
            const more = document.createElement('div');
            more.className = 'card-more-items';
            more.textContent = `+ ${items.length - 5} عناصر أخرى`;
            card.appendChild(more);
          }
        } else if (note.content && note.content.trim()) {
          const body = document.createElement('p');
          body.className = 'note-body-preview';
          renderSafeTextWithMentions(body, note.content, mentionLookup, !inTrash);
          card.appendChild(body);
        }

        // Footer
        const footer = document.createElement('div');
        footer.className = 'note-card-footer';

        const meta = document.createElement('div');
        meta.className = 'note-meta-badges';

        const badge = document.createElement('span');
        badge.className = 'format-badge';
        if (note.format === 'checklist') {
          const items = note.items || [];
          const doneCount = items.filter((i) => i.done).length;
          badge.textContent = `قائمة ${doneCount}/${items.length}`;
        } else {
          badge.textContent = FORMAT_LABELS[note.format] || 'نص';
        }
        meta.appendChild(badge);

        const noteCategory = typeof note.category === 'string' ? note.category.trim() : '';
        if (noteCategory) {
          const catBadge = document.createElement('span');
          catBadge.className = 'category-badge';
          catBadge.textContent = noteCategory;
          meta.appendChild(catBadge);
        }

        const dateEl = document.createElement('span');
        dateEl.className = 'note-date';
        dateEl.textContent = inTrash
          ? `حُذفت ${formatRelativeDate(note.deletedAt || note.updatedAt)}`
          : formatRelativeDate(note.updatedAt);

        meta.appendChild(dateEl);
        footer.appendChild(meta);

        if (!inTrash) {
          const delBtn = document.createElement('button');
          delBtn.type = 'button';
          delBtn.className = 'card-delete-btn';
          delBtn.title = 'نقل إلى سلة المحذوفات';
          delBtn.setAttribute('aria-label', 'نقل إلى سلة المحذوفات');
          delBtn.appendChild(createSvgIcon('<polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>', 15));
          delBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            deleteNote(note.id);
          });
          footer.appendChild(delBtn);
          card.addEventListener('click', () => openNoteReadingView(note.id));
        }

        card.appendChild(footer);

        // Trash action buttons
        if (inTrash) {
          const trashActions = document.createElement('div');
          trashActions.className = 'trash-actions';

          const restoreBtn = document.createElement('button');
          restoreBtn.type = 'button';
          restoreBtn.className = 'trash-btn trash-btn-restore';
          restoreBtn.textContent = 'استعادة';
          restoreBtn.addEventListener('click', () => restoreNote(note.id));

          const permDeleteBtn = document.createElement('button');
          permDeleteBtn.type = 'button';
          permDeleteBtn.className = 'trash-btn trash-btn-delete';
          permDeleteBtn.textContent = 'حذف نهائي';
          permDeleteBtn.addEventListener('click', () => permanentDeleteNote(note.id));

          trashActions.append(restoreBtn, permDeleteBtn);
          card.appendChild(trashActions);
        }

        return card;
      };

      const renderNotes = () => {
        const query = normalizeArabic(state.searchQuery.trim());
        const filter = state.activeFilter;
        const categoryFilter = state.activeCategory;
        const isTrashView = filter === 'trash';

        const activeNotes = state.notes.filter((n) => !isNoteDeleted(n));
        const trashedNotes = state.notes.filter((n) => isNoteDeleted(n));
        const mentionLookup = buildMentionLookup();

        // Update counts
        const activeCount = activeNotes.length;
        els.notesCountLabel.textContent = activeCount === 1 ? 'ملاحظة واحدة' : activeCount === 2 ? 'ملاحظتان' : `${activeCount} ملاحظات`;
        els.trashFilterChip.textContent = trashedNotes.length > 0
          ? `سلة المحذوفات (${trashedNotes.length})`
          : 'سلة المحذوفات';
        els.categoryFilterSelect.classList.toggle('active', categoryFilter !== 'all');

        const sourcePool = isTrashView ? trashedNotes : activeNotes;

        const filtered = sourcePool
          .filter((note) => {
            if (!isTrashView && filter !== 'all' && note.format !== filter) return false;
            const noteCat = typeof note.category === 'string' ? note.category.trim() : '';
            if (categoryFilter !== 'all' && noteCat !== categoryFilter) return false;
            if (!query) return true;
            const haystacks = [
              note.title || '',
              note.content || '',
              noteCat,
              ...(note.items || []).map((i) => i.text || '')
            ];
            return haystacks.some((text) => normalizeArabic(text).includes(query));
          })
          .sort((a, b) => isTrashView
            ? (b.deletedAt || b.updatedAt) - (a.deletedAt || a.updatedAt)
            : b.updatedAt - a.updatedAt
          );

        els.pinnedGrid.innerHTML = '';
        els.othersGrid.innerHTML = '';

        if (isTrashView) {
          els.pinnedSection.hidden = true;
          els.othersSection.hidden = filtered.length === 0;
          els.othersHeading.hidden = false;
          els.othersHeading.textContent = 'سلة المحذوفات';
          filtered.forEach((n) => els.othersGrid.appendChild(buildNoteCard(n, true, mentionLookup)));
        } else {
          const pinned = filtered.filter((n) => n.pinned);
          const others = filtered.filter((n) => !n.pinned);

          pinned.forEach((n) => els.pinnedGrid.appendChild(buildNoteCard(n, false, mentionLookup)));
          others.forEach((n) => els.othersGrid.appendChild(buildNoteCard(n, false, mentionLookup)));

          els.pinnedSection.hidden = pinned.length === 0;
          els.othersSection.hidden = others.length === 0;
          els.othersHeading.hidden = pinned.length === 0;
          els.othersHeading.textContent = 'ملاحظات أخرى';
        }

        // Empty state
        const isEmpty = filtered.length === 0;
        els.emptyState.hidden = !isEmpty;
        if (isEmpty) {
          if (isTrashView && trashedNotes.length === 0) {
            els.emptyTitle.textContent = 'سلة المحذوفات فارغة';
            els.emptyDesc.textContent = 'الملاحظات التي تحذفها ستظهر هنا ويمكنك استعادتها أو حذفها نهائياً.';
          } else if (!isTrashView && activeNotes.length === 0) {
            els.emptyTitle.textContent = 'لا توجد ملاحظات بعد';
            els.emptyDesc.textContent = 'اضغط على زر «ملاحظة جديدة» بالأسفل لبدء تدوين أفكارك ومهامك.';
          } else {
            els.emptyTitle.textContent = 'لا توجد نتائج مطابقة';
            els.emptyDesc.textContent = 'جرّب تغيير كلمات البحث أو إزالة الفلتر المحدد.';
          }
        }
      };

      /* =========================================
         7. Note Actions (CRUD, Pin, Trash, Daily Review)
      ========================================= */
      const togglePinNote = (id) => {
        const note = state.notes.find((n) => n.id === id && !isNoteDeleted(n));
        if (!note) return;
        note.pinned = !note.pinned;
        note.updatedAt = Date.now();
        persistState();
        renderNotes();
      };

      const toggleCardChecklistItem = (noteId, itemId) => {
        const note = state.notes.find((n) => n.id === noteId && !isNoteDeleted(n));
        if (!note || !Array.isArray(note.items)) return;
        const item = note.items.find((i) => i.id === itemId);
        if (!item) return;
        item.done = !item.done;
        note.updatedAt = Date.now();
        persistState();
        renderNotes();
      };

      const deleteNote = (id) => {
        const note = state.notes.find((n) => n.id === id);
        if (!note || isNoteDeleted(note)) return;
        note.isDeleted = true;
        note.deletedAt = Date.now();
        state.lastDeletedId = note.id;
        persistState();
        renderNotes();
        showToast('تم نقل الملاحظة إلى سلة المحذوفات', true);
      };

      const restoreNote = (id) => {
        const note = state.notes.find((n) => n.id === id);
        if (!note) return;
        note.isDeleted = false;
        delete note.deletedAt;
        persistState();
        renderNotes();
        showToast('تمت استعادة الملاحظة');
      };

      const permanentDeleteNote = (id) => {
        const idx = state.notes.findIndex((n) => n.id === id);
        if (idx === -1) return;
        const confirmed = window.confirm('هل أنت متأكد من الحذف النهائي لهذه الملاحظة؟ لا يمكن التراجع عن هذا الإجراء.');
        if (!confirmed) return;
        state.notes.splice(idx, 1);
        if (state.lastDeletedId === id) state.lastDeletedId = null;
        persistState();
        renderNotes();
        showToast('تم حذف الملاحظة نهائياً');
      };

      const undoDelete = () => {
        if (!state.lastDeletedId) return;
        const note = state.notes.find((n) => n.id === state.lastDeletedId);
        state.lastDeletedId = null;
        if (!note) {
          hideToast();
          return;
        }
        note.isDeleted = false;
        delete note.deletedAt;
        persistState();
        renderNotes();
        hideToast();
      };

      const openDailyReview = () => {
        const activeNotes = state.notes.filter((n) => !isNoteDeleted(n));
        if (activeNotes.length === 0) {
          showToast('لا توجد ملاحظات للمراجعة حالياً');
          return;
        }
        const randomNote = activeNotes[Math.floor(Math.random() * activeNotes.length)];
        openNoteReadingView(randomNote.id);
      };

      /* =========================================
         7b. Reading Mode Controller (Card & Book)
      ========================================= */
      const COLOR_LABELS = {
        amber: 'كهرماني',
        emerald: 'زمردي',
        sky: 'سماوي',
        rose: 'وردي',
        violet: 'بنفسجي',
        peach: 'خوخي'
      };

      const buildReadMetaTags = (note, targetEl) => {
        targetEl.innerHTML = '';

        const formatTag = document.createElement('span');
        formatTag.className = 'read-tag';
        if (note.format === 'checklist') {
          const items = Array.isArray(note.items) ? note.items : [];
          const doneCount = items.filter((i) => i.done).length;
          formatTag.textContent = `قائمة مهام ${doneCount}/${items.length}`;
        } else if (note.format === 'color') {
          const dot = document.createElement('span');
          dot.className = 'read-color-dot';
          dot.dataset.color = note.color || 'amber';
          formatTag.appendChild(dot);
          formatTag.appendChild(document.createTextNode(`بطاقة ${COLOR_LABELS[note.color] || 'ملونة'}`));
        } else {
          formatTag.textContent = 'نص عادي';
        }
        targetEl.appendChild(formatTag);

        const noteCategory = typeof note.category === 'string' ? note.category.trim() : '';
        if (noteCategory) {
          const catTag = document.createElement('span');
          catTag.className = 'read-tag read-tag-category';
          catTag.textContent = noteCategory;
          targetEl.appendChild(catTag);
        }

        const dateTag = document.createElement('span');
        dateTag.className = 'read-tag read-tag-date';
        dateTag.textContent = `حُدّثت ${formatRelativeDate(note.updatedAt)}`;
        targetEl.appendChild(dateTag);
      };

      const toggleReadChecklistItem = (noteId, itemId) => {
        const note = state.notes.find((n) => n.id === noteId && !isNoteDeleted(n));
        if (!note || !Array.isArray(note.items)) return;
        const item = note.items.find((i) => i.id === itemId);
        if (!item) return;
        item.done = !item.done;
        note.updatedAt = Date.now();
        persistState();
        renderNotes();
        if (state.readingNoteId === note.id) {
          if (els.readModal.classList.contains('open')) {
            renderReadModalContent(note);
          }
          if (els.bookReadView.classList.contains('open')) {
            renderBookReadContent(note);
          }
          if (els.customReadView.classList.contains('open')) {
            renderCustomReadContent(note);
          }
        }
      };

      const renderReadModalContent = (note) => {
        if (!note) return;

        els.readPinBtn.classList.toggle('active', Boolean(note.pinned));
        els.readPinBtn.title = note.pinned ? 'إلغاء التثبيت' : 'تثبيت الملاحظة';
        els.readPinBtn.setAttribute('aria-label', els.readPinBtn.title);

        const noteIcon = typeof note.icon === 'string' ? note.icon.trim() : '';
        if (noteIcon) {
          els.readNoteIcon.textContent = noteIcon;
          els.readNoteIcon.hidden = false;
        } else {
          els.readNoteIcon.textContent = '';
          els.readNoteIcon.hidden = true;
        }

        const trimmedTitle = (note.title || '').trim();
        els.readNoteTitle.textContent = trimmedTitle || 'بدون عنوان';
        els.readNoteTitle.classList.toggle('untitled', !trimmedTitle);

        buildReadMetaTags(note, els.readMetaRow);

        // Full content
        els.readNoteContent.innerHTML = '';
        const mentionLookup = buildMentionLookup();

        if (note.format === 'checklist') {
          const items = Array.isArray(note.items) ? note.items : [];
          if (items.length === 0) {
            const empty = document.createElement('p');
            empty.className = 'read-empty-content';
            empty.textContent = 'لا توجد مهام في هذه القائمة.';
            els.readNoteContent.appendChild(empty);
            return;
          }

          const list = document.createElement('ul');
          list.className = 'read-checklist';

          items.forEach((item) => {
            const li = document.createElement('li');
            li.className = `read-check-item${item.done ? ' done' : ''}`;

            const box = document.createElement('button');
            box.type = 'button';
            box.className = 'read-check-box';
            box.setAttribute('aria-label', item.done ? 'إلغاء الإنجاز' : 'تحديد كمكتمل');
            if (item.done) {
              box.appendChild(createSvgIcon('<polyline points="20 6 9 17 4 12"/>', 14));
            }

            const textSpan = document.createElement('span');
            textSpan.className = 'read-check-text';
            renderSafeTextWithMentions(textSpan, item.text || '', mentionLookup, true);

            li.addEventListener('click', () => {
              toggleReadChecklistItem(note.id, item.id);
            });

            li.append(box, textSpan);
            list.appendChild(li);
          });

          els.readNoteContent.appendChild(list);
        } else if (note.content && note.content.trim()) {
          const bodyEl = document.createElement('div');
          bodyEl.className = 'read-text-body';
          renderSafeTextWithMentions(bodyEl, note.content, mentionLookup, true);
          els.readNoteContent.appendChild(bodyEl);
        } else {
          const empty = document.createElement('p');
          empty.className = 'read-empty-content';
          empty.textContent = 'لا يوجد محتوى نصي في هذه الملاحظة.';
          els.readNoteContent.appendChild(empty);
        }
      };

      const renderBookReadContent = (note) => {
        if (!note) return;

        els.bookPinBtn.classList.toggle('active', Boolean(note.pinned));
        els.bookPinBtn.title = note.pinned ? 'إلغاء التثبيت' : 'تثبيت الملاحظة';
        els.bookPinBtn.setAttribute('aria-label', els.bookPinBtn.title);

        const noteIcon = typeof note.icon === 'string' ? note.icon.trim() : '';
        if (noteIcon) {
          els.bookNoteIcon.textContent = noteIcon;
          els.bookNoteIcon.hidden = false;
        } else {
          els.bookNoteIcon.textContent = '';
          els.bookNoteIcon.hidden = true;
        }

        const trimmedTitle = (note.title || '').trim();
        els.bookNoteTitle.textContent = trimmedTitle || 'بدون عنوان';
        els.bookNoteTitle.classList.toggle('untitled', !trimmedTitle);

        buildReadMetaTags(note, els.bookMetaRow);

        els.bookNoteContent.innerHTML = '';
        const mentionLookup = buildMentionLookup();

        if (note.format === 'checklist') {
          const items = Array.isArray(note.items) ? note.items : [];
          if (items.length === 0) {
            const empty = document.createElement('p');
            empty.className = 'book-empty-content';
            empty.textContent = 'لا توجد مهام في هذه القائمة.';
            els.bookNoteContent.appendChild(empty);
            return;
          }

          const list = document.createElement('ul');
          list.className = 'book-checklist';

          items.forEach((item) => {
            const li = document.createElement('li');
            li.className = `book-check-item${item.done ? ' done' : ''}`;

            const box = document.createElement('button');
            box.type = 'button';
            box.className = 'book-check-box';
            box.setAttribute('aria-label', item.done ? 'إلغاء الإنجاز' : 'تحديد كمكتمل');
            if (item.done) {
              box.appendChild(createSvgIcon('<polyline points="20 6 9 17 4 12"/>', 14));
            }

            const textSpan = document.createElement('span');
            textSpan.className = 'book-check-text';
            renderSafeTextWithMentions(textSpan, item.text || '', mentionLookup, true);

            li.addEventListener('click', () => {
              toggleReadChecklistItem(note.id, item.id);
            });

            li.append(box, textSpan);
            list.appendChild(li);
          });

          els.bookNoteContent.appendChild(list);
        } else if (note.content && note.content.trim()) {
          const bodyEl = document.createElement('div');
          bodyEl.className = 'book-text-body';
          renderSafeTextWithMentions(bodyEl, note.content, mentionLookup, true);
          els.bookNoteContent.appendChild(bodyEl);
        } else {
          const empty = document.createElement('p');
          empty.className = 'book-empty-content';
          empty.textContent = 'لا يوجد محتوى نصي في هذه الملاحظة.';
          els.bookNoteContent.appendChild(empty);
        }
      };

      const closeWordColorBar = () => {
        if (state.customWordSelection && state.customWordSelection.el) {
          state.customWordSelection.el.classList.remove('is-selecting');
        }
        state.customWordSelection = null;
        if (els.customWordColorBar) {
          els.customWordColorBar.hidden = true;
        }
      };

      const openWordColorBar = (wordEl) => {
        if (!wordEl || !els.customWordColorBar) return;
        const wordKey = wordEl.dataset.wordKey;
        if (!wordKey || !state.readingNoteId) return;

        if (state.customWordSelection && state.customWordSelection.el) {
          state.customWordSelection.el.classList.remove('is-selecting');
        }
        wordEl.classList.add('is-selecting');
        state.customWordSelection = {
          noteId: state.readingNoteId,
          key: wordKey,
          el: wordEl
        };

        const bar = els.customWordColorBar;
        bar.hidden = false;
        const rect = wordEl.getBoundingClientRect();
        const barRect = bar.getBoundingClientRect();
        const margin = 12;

        let left = rect.left + rect.width / 2 - barRect.width / 2;
        left = Math.max(margin, Math.min(window.innerWidth - barRect.width - margin, left));

        let top = rect.top - barRect.height - 10;
        if (top < 64) {
          top = rect.bottom + 10;
        }
        if (top + barRect.height > window.innerHeight - margin) {
          top = Math.max(margin, window.innerHeight - barRect.height - margin);
        }

        bar.style.left = `${Math.round(left)}px`;
        bar.style.top = `${Math.round(top)}px`;
      };

      const applyWordColorChoice = (colorValue) => {
        const sel = state.customWordSelection;
        if (!sel) return;
        const note = state.notes.find((n) => n.id === sel.noteId && !isNoteDeleted(n));
        if (!note) {
          closeWordColorBar();
          return;
        }

        if (!note.wordColors || typeof note.wordColors !== 'object' || Array.isArray(note.wordColors)) {
          note.wordColors = {};
        }

        if (colorValue === 'remove') {
          delete note.wordColors[sel.key];
          if (Object.keys(note.wordColors).length === 0) {
            delete note.wordColors;
          }
        } else if (isValidHexColor(colorValue)) {
          note.wordColors[sel.key] = colorValue;
        }

        persistState();
        closeWordColorBar();
        renderCustomReadContent(note);
      };

      const appendCustomWordTokens = (parentEl, rawStr, wordOccMap, noteWordColors, scopePrefix) => {
        const parts = rawStr.split(/(\s+)/);
        parts.forEach((part) => {
          if (!part) return;
          if (/^\s+$/.test(part)) {
            parentEl.appendChild(document.createTextNode(part));
            return;
          }
          const occ = wordOccMap.get(part) || 0;
          wordOccMap.set(part, occ + 1);
          const key = scopePrefix ? `${scopePrefix}:${part}#${occ}` : `${part}#${occ}`;

          const wordSpan = document.createElement('span');
          wordSpan.className = 'custom-word-token';
          wordSpan.dataset.wordKey = key;
          wordSpan.textContent = part;

          const savedColor = noteWordColors && noteWordColors[key];
          if (isValidHexColor(savedColor)) {
            wordSpan.classList.add('is-colored');
            wordSpan.style.backgroundColor = savedColor;
          }

          parentEl.appendChild(wordSpan);
        });
      };

      const appendCustomMarkedSegment = (parentEl, textSegment, wordOccMap, noteWordColors, scopePrefix) => {
        const markerPattern = /(«[^«»\n]+»|==[^=\n]+==)/g;
        let lastIndex = 0;
        let match;

        while ((match = markerPattern.exec(textSegment)) !== null) {
          if (match.index > lastIndex) {
            appendCustomWordTokens(
              parentEl,
              textSegment.slice(lastIndex, match.index),
              wordOccMap,
              noteWordColors,
              scopePrefix
            );
          }

          const token = match[0];
          const span = document.createElement('span');
          if (token.startsWith('«') && token.endsWith('»')) {
            span.className = 'custom-quote-mark';
          } else {
            span.className = 'custom-highlight-mark';
          }
          appendCustomWordTokens(span, token, wordOccMap, noteWordColors, scopePrefix);
          parentEl.appendChild(span);

          lastIndex = markerPattern.lastIndex;
        }

        if (lastIndex < textSegment.length) {
          appendCustomWordTokens(
            parentEl,
            textSegment.slice(lastIndex),
            wordOccMap,
            noteWordColors,
            scopePrefix
          );
        }
      };

      const renderCustomSafeText = (targetEl, text, mentionLookup, noteWordColors, scopePrefix = '') => {
        const pattern = /(^|\s)(@[^\s@]+)/g;
        const wordOccMap = new Map();
        let lastIndex = 0;
        let match;

        while ((match = pattern.exec(text)) !== null) {
          if (match.index > lastIndex) {
            appendCustomMarkedSegment(
              targetEl,
              text.slice(lastIndex, match.index),
              wordOccMap,
              noteWordColors,
              scopePrefix
            );
          }
          if (match[1]) {
            targetEl.appendChild(document.createTextNode(match[1]));
          }

          const fullToken = match[2];
          const rawBody = fullToken.slice(1);
          const trimmedBody = rawBody.replace(/[.,،؛:!?()[\]{}"']+$/g, '');
          const trailingPunct = rawBody.slice(trimmedBody.length);

          const linkedNote =
            mentionLookup.get(normalizeArabic(rawBody)) ||
            (trimmedBody ? mentionLookup.get(normalizeArabic(trimmedBody)) : null);

          if (linkedNote) {
            const mentionBtn = document.createElement('button');
            mentionBtn.type = 'button';
            mentionBtn.className = 'note-mention-link';
            const displayToken = mentionLookup.has(normalizeArabic(rawBody)) ? fullToken : `@${trimmedBody}`;
            mentionBtn.textContent = displayToken;
            mentionBtn.title = `فتح: ${(linkedNote.title || '').trim()}`;
            mentionBtn.addEventListener('click', (e) => {
              e.stopPropagation();
              closeWordColorBar();
              openNoteReadingView(linkedNote.id);
            });
            targetEl.appendChild(mentionBtn);
            if (!mentionLookup.has(normalizeArabic(rawBody)) && trailingPunct) {
              targetEl.appendChild(document.createTextNode(trailingPunct));
            }
          } else {
            appendCustomMarkedSegment(targetEl, fullToken, wordOccMap, noteWordColors, scopePrefix);
          }

          lastIndex = pattern.lastIndex;
        }

        if (lastIndex < text.length) {
          appendCustomMarkedSegment(
            targetEl,
            text.slice(lastIndex),
            wordOccMap,
            noteWordColors,
            scopePrefix
          );
        }
      };

      const renderCustomReadContent = (note) => {
        if (!note) return;
        closeWordColorBar();

        els.customPinBtn.classList.toggle('active', Boolean(note.pinned));
        els.customPinBtn.title = note.pinned ? 'إلغاء التثبيت' : 'تثبيت الملاحظة';
        els.customPinBtn.setAttribute('aria-label', els.customPinBtn.title);

        const noteIcon = typeof note.icon === 'string' ? note.icon.trim() : '';
        if (noteIcon) {
          els.customNoteIcon.textContent = noteIcon;
          els.customNoteIcon.hidden = false;
        } else {
          els.customNoteIcon.textContent = '';
          els.customNoteIcon.hidden = true;
        }

        const trimmedTitle = (note.title || '').trim();
        els.customNoteTitle.textContent = trimmedTitle || 'بدون عنوان';
        els.customNoteTitle.classList.toggle('untitled', !trimmedTitle);

        buildReadMetaTags(note, els.customMetaRow);

        els.customNoteContent.innerHTML = '';
        const mentionLookup = buildMentionLookup();
        const noteWordColors = note.wordColors && typeof note.wordColors === 'object' ? note.wordColors : {};

        if (note.format === 'checklist') {
          const items = Array.isArray(note.items) ? note.items : [];
          if (items.length === 0) {
            const empty = document.createElement('p');
            empty.className = 'custom-empty-content';
            empty.textContent = 'لا توجد مهام في هذه القائمة.';
            els.customNoteContent.appendChild(empty);
            return;
          }

          const list = document.createElement('ul');
          list.className = 'custom-checklist';

          items.forEach((item) => {
            const li = document.createElement('li');
            li.className = `custom-check-item${item.done ? ' done' : ''}`;

            const box = document.createElement('button');
            box.type = 'button';
            box.className = 'custom-check-box';
            box.setAttribute('aria-label', item.done ? 'إلغاء الإنجاز' : 'تحديد كمكتمل');
            if (item.done) {
              box.appendChild(createSvgIcon('<polyline points="20 6 9 17 4 12"/>', 14));
            }

            const textSpan = document.createElement('span');
            textSpan.className = 'custom-check-text';
            renderCustomSafeText(textSpan, item.text || '', mentionLookup, noteWordColors, `item:${item.id}`);

            li.addEventListener('click', (e) => {
              if (e.target.closest('.custom-word-token.is-selecting')) return;
              toggleReadChecklistItem(note.id, item.id);
            });

            li.append(box, textSpan);
            list.appendChild(li);
          });

          els.customNoteContent.appendChild(list);
        } else if (note.content && note.content.trim()) {
          const bodyEl = document.createElement('div');
          bodyEl.className = 'custom-text-body';
          renderCustomSafeText(bodyEl, note.content, mentionLookup, noteWordColors, '');
          els.customNoteContent.appendChild(bodyEl);
        } else {
          const empty = document.createElement('p');
          empty.className = 'custom-empty-content';
          empty.textContent = 'لا يوجد محتوى نصي في هذه الملاحظة.';
          els.customNoteContent.appendChild(empty);
        }
      };

      const openReadModal = (noteId) => {
        const note = state.notes.find((n) => n.id === noteId && !isNoteDeleted(n));
        if (!note) return;
        if (els.bookReadView.classList.contains('open')) {
          els.bookReadView.classList.remove('open');
          els.bookReadView.setAttribute('aria-hidden', 'true');
        }
        if (els.customReadView.classList.contains('open')) {
          closeWordColorBar();
          els.customReadView.classList.remove('open');
          els.customReadView.setAttribute('aria-hidden', 'true');
        }
        state.readingNoteId = note.id;
        renderReadModalContent(note);
        els.readModal.classList.add('open');
        els.readModal.setAttribute('aria-hidden', 'false');
        syncThemeColorMeta();
        if (els.readModalBody) {
          els.readModalBody.scrollTop = 0;
        }
      };

      const closeReadModal = () => {
        els.readModal.classList.remove('open');
        els.readModal.setAttribute('aria-hidden', 'true');
        if (!els.bookReadView.classList.contains('open') && !els.customReadView.classList.contains('open')) {
          state.readingNoteId = null;
        }
        syncThemeColorMeta();
      };

      const openBookRead = (noteId) => {
        const note = state.notes.find((n) => n.id === noteId && !isNoteDeleted(n));
        if (!note) return;
        if (els.readModal.classList.contains('open')) {
          els.readModal.classList.remove('open');
          els.readModal.setAttribute('aria-hidden', 'true');
        }
        if (els.customReadView.classList.contains('open')) {
          closeWordColorBar();
          els.customReadView.classList.remove('open');
          els.customReadView.setAttribute('aria-hidden', 'true');
        }
        state.readingNoteId = note.id;
        renderBookReadContent(note);
        els.bookReadView.classList.add('open');
        els.bookReadView.setAttribute('aria-hidden', 'false');
        syncThemeColorMeta();
        if (els.bookScrollArea) {
          els.bookScrollArea.scrollTop = 0;
        }
      };

      const closeBookRead = () => {
        els.bookReadView.classList.remove('open');
        els.bookReadView.setAttribute('aria-hidden', 'true');
        if (!els.readModal.classList.contains('open') && !els.customReadView.classList.contains('open')) {
          state.readingNoteId = null;
        }
        syncThemeColorMeta();
      };

      const openCustomRead = (noteId) => {
        const note = state.notes.find((n) => n.id === noteId && !isNoteDeleted(n));
        if (!note) return;
        if (els.readModal.classList.contains('open')) {
          els.readModal.classList.remove('open');
          els.readModal.setAttribute('aria-hidden', 'true');
        }
        if (els.bookReadView.classList.contains('open')) {
          els.bookReadView.classList.remove('open');
          els.bookReadView.setAttribute('aria-hidden', 'true');
        }
        state.readingNoteId = note.id;
        renderCustomReadContent(note);
        els.customReadView.classList.add('open');
        els.customReadView.setAttribute('aria-hidden', 'false');
        syncThemeColorMeta();
        if (els.customScrollArea) {
          els.customScrollArea.scrollTop = 0;
        }
      };

      const closeCustomRead = () => {
        closeWordColorBar();
        if (els.customStylePanel) {
          els.customStylePanel.hidden = true;
        }
        if (els.customCustomizeToggleBtn) {
          els.customCustomizeToggleBtn.setAttribute('aria-expanded', 'false');
        }
        els.customReadView.classList.remove('open');
        els.customReadView.setAttribute('aria-hidden', 'true');
        if (!els.readModal.classList.contains('open') && !els.bookReadView.classList.contains('open')) {
          state.readingNoteId = null;
        }
        syncThemeColorMeta();
      };

      const openNoteReadingView = (noteId) => {
        if (state.settings.readMode === 'book') {
          openBookRead(noteId);
        } else if (state.settings.readMode === 'custom') {
          openCustomRead(noteId);
        } else {
          openReadModal(noteId);
        }
      };

      const switchReadingMode = (nextMode) => {
        const normalized = ['card', 'book', 'custom'].includes(nextMode) ? nextMode : 'card';
        state.settings.readMode = normalized;
        persistState();
        applyThemeAndLayout();

        if (state.readingNoteId) {
          const targetId = state.readingNoteId;
          if (normalized === 'book') {
            openBookRead(targetId);
          } else if (normalized === 'custom') {
            openCustomRead(targetId);
          } else {
            openReadModal(targetId);
          }
        }
      };

      /* =========================================
         8. Toast Controller
      ========================================= */
      const showToast = (message, withUndo = false) => {
        clearTimeout(state.toastTimer);
        els.toastMessage.textContent = message;
        els.toastActionBtn.hidden = !withUndo;
        els.toast.classList.add('show');
        state.toastTimer = setTimeout(hideToast, 4200);
      };

      const hideToast = () => {
        clearTimeout(state.toastTimer);
        els.toast.classList.remove('show');
      };

      /* =========================================
         9. @Mention Autocomplete & Note Editor Modal
      ========================================= */
      const getMentionMatch = (textarea) => {
        const pos = textarea.selectionStart;
        if (typeof pos !== 'number') return null;
        const beforeCursor = textarea.value.slice(0, pos);
        const match = beforeCursor.match(/(?:^|\s)@([^\s@\n]*)$/);
        if (!match) return null;
        const query = match[1];
        const atIndex = pos - query.length - 1;
        return { atIndex, cursorPos: pos, query };
      };

      const hideMentionDropdown = () => {
        els.mentionDropdown.hidden = true;
        els.mentionDropdown.innerHTML = '';
        state.mention.items = [];
        state.mention.activeIndex = 0;
      };

      const insertMention = (noteTitle) => {
        const match = getMentionMatch(els.noteContentInput);
        if (!match) {
          hideMentionDropdown();
          return;
        }
        const cleanTitle = (noteTitle || '').trim().replace(/\s+/g, '_') || 'بدون_عنوان';
        const insertion = `@${cleanTitle} `;
        const val = els.noteContentInput.value;
        const nextVal = val.slice(0, match.atIndex) + insertion + val.slice(match.cursorPos);
        const nextCursor = match.atIndex + insertion.length;

        els.noteContentInput.value = nextVal;
        els.noteContentInput.focus();
        els.noteContentInput.setSelectionRange(nextCursor, nextCursor);
        hideMentionDropdown();
      };

      const renderMentionDropdown = () => {
        if (state.editor.format === 'checklist') {
          hideMentionDropdown();
          return;
        }

        const match = getMentionMatch(els.noteContentInput);
        if (!match) {
          hideMentionDropdown();
          return;
        }

        const normQuery = normalizeArabic(match.query.replace(/_/g, ' '));
        const candidates = state.notes.filter((n) => {
          if (isNoteDeleted(n) || n.id === state.editor.id) return false;
          const title = (n.title || '').trim();
          if (!title) return false;
          if (!normQuery) return true;
          return normalizeArabic(title).includes(normQuery);
        });

        state.mention.items = candidates;
        if (state.mention.activeIndex >= candidates.length) {
          state.mention.activeIndex = 0;
        }

        els.mentionDropdown.innerHTML = '';

        if (candidates.length === 0) {
          const emptyEl = document.createElement('div');
          emptyEl.className = 'mention-empty';
          emptyEl.textContent = 'لا توجد ملاحظات أخرى مطابقة لربطها';
          els.mentionDropdown.appendChild(emptyEl);
          els.mentionDropdown.hidden = false;
          return;
        }

        candidates.forEach((note, idx) => {
          const optionBtn = document.createElement('button');
          optionBtn.type = 'button';
          optionBtn.className = `mention-option${idx === state.mention.activeIndex ? ' active' : ''}`;
          optionBtn.setAttribute('role', 'option');

          if (note.icon) {
            const iconSpan = document.createElement('span');
            iconSpan.textContent = note.icon;
            optionBtn.appendChild(iconSpan);
          }

          const titleSpan = document.createElement('span');
          titleSpan.textContent = note.title.trim();
          optionBtn.appendChild(titleSpan);

          optionBtn.addEventListener('mousedown', (e) => {
            e.preventDefault();
            insertMention(note.title);
          });

          els.mentionDropdown.appendChild(optionBtn);
        });

        els.mentionDropdown.hidden = false;
      };

      const renderChecklistEditor = (focusIndex = -1) => {
        els.checklistItemsContainer.innerHTML = '';
        state.editor.items.forEach((item, index) => {
          const row = document.createElement('div');
          row.className = 'checklist-editor-row';

          const toggle = document.createElement('button');
          toggle.type = 'button';
          toggle.className = `check-toggle-btn${item.done ? ' done' : ''}`;
          toggle.setAttribute('aria-label', 'تبديل الحالة');
          if (item.done) {
            toggle.appendChild(createSvgIcon('<polyline points="20 6 9 17 4 12"/>', 14));
          }
          toggle.addEventListener('click', () => {
            item.done = !item.done;
            renderChecklistEditor();
          });

          const input = document.createElement('input');
          input.type = 'text';
          input.className = `checklist-item-input${item.done ? ' done' : ''}`;
          input.placeholder = 'أضف مهمة...';
          input.value = item.text;
          input.addEventListener('input', (e) => {
            item.text = e.target.value;
          });
          input.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') {
              e.preventDefault();
              state.editor.items.splice(index + 1, 0, { id: uid(), text: '', done: false });
              renderChecklistEditor(index + 1);
            } else if (e.key === 'Backspace' && !input.value && state.editor.items.length > 1) {
              e.preventDefault();
              state.editor.items.splice(index, 1);
              renderChecklistEditor(Math.max(0, index - 1));
            }
          });

          const removeBtn = document.createElement('button');
          removeBtn.type = 'button';
          removeBtn.className = 'remove-item-btn';
          removeBtn.setAttribute('aria-label', 'حذف العنصر');
          removeBtn.appendChild(createSvgIcon('<line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>', 16));
          removeBtn.addEventListener('click', () => {
            if (state.editor.items.length === 1) {
              item.text = '';
              item.done = false;
              renderChecklistEditor(0);
              return;
            }
            state.editor.items.splice(index, 1);
            renderChecklistEditor();
          });

          row.append(toggle, input, removeBtn);
          els.checklistItemsContainer.appendChild(row);

          if (index === focusIndex) {
            requestAnimationFrame(() => input.focus());
          }
        });
      };

      const syncEditorUI = () => {
        const { format, icon, category, pinned, color, id } = state.editor;
        els.noteModalTitle.textContent = id ? 'تعديل الملاحظة' : 'ملاحظة جديدة';
        els.modalDeleteBtn.hidden = !id;
        els.modalPinBtn.classList.toggle('active', pinned);

        els.formatTabs.forEach((tab) => {
          tab.classList.toggle('active', tab.dataset.format === format);
        });

        els.emojiBtns.forEach((btn) => {
          btn.classList.toggle('selected', btn.dataset.emoji === icon);
        });

        els.categoryBtns.forEach((btn) => {
          btn.classList.toggle('selected', btn.dataset.category === category);
        });

        const isChecklist = format === 'checklist';
        els.textEditorWrap.hidden = isChecklist;
        els.checklistEditorWrap.hidden = !isChecklist;
        els.colorPickerWrap.hidden = format !== 'color';
        if (isChecklist) hideMentionDropdown();

        els.colorSwatches.forEach((swatch) => {
          swatch.classList.toggle('selected', swatch.dataset.color === color);
        });
      };

      const switchEditorFormat = (nextFormat) => {
        const prevFormat = state.editor.format;
        if (prevFormat === nextFormat) return;

        if (nextFormat === 'checklist' && prevFormat !== 'checklist') {
          const lines = els.noteContentInput.value
            .split('\n')
            .map((l) => l.trim())
            .filter(Boolean);
          state.editor.items = lines.length
            ? lines.map((line) => ({ id: uid(), text: line, done: false }))
            : [{ id: uid(), text: '', done: false }];
          renderChecklistEditor();
        } else if (prevFormat === 'checklist' && nextFormat !== 'checklist') {
          const joined = state.editor.items
            .map((i) => i.text.trim())
            .filter(Boolean)
            .join('\n');
          els.noteContentInput.value = joined;
        }

        state.editor.format = nextFormat;
        syncEditorUI();
      };

      const openNoteModal = (noteId = null) => {
        hideMentionDropdown();
        if (noteId) {
          const note = state.notes.find((n) => n.id === noteId && !isNoteDeleted(n));
          if (!note) return;
          state.editor = {
            id: note.id,
            format: note.format,
            icon: typeof note.icon === 'string' ? note.icon : '',
            category: typeof note.category === 'string' ? note.category : '',
            pinned: Boolean(note.pinned),
            color: note.color || 'amber',
            items: (note.items || []).map((i) => ({ ...i }))
          };
          els.noteTitleInput.value = note.title || '';
          els.noteContentInput.value = note.content || '';
          if (state.editor.format === 'checklist' && state.editor.items.length === 0) {
            state.editor.items = [{ id: uid(), text: '', done: false }];
          }
        } else {
          const defaultFormat = ['text', 'checklist', 'color'].includes(state.activeFilter)
            ? state.activeFilter
            : 'text';
          state.editor = {
            id: null,
            format: defaultFormat,
            icon: '',
            category: state.activeCategory !== 'all' ? state.activeCategory : '',
            pinned: false,
            color: 'amber',
            items: [{ id: uid(), text: '', done: false }]
          };
          els.noteTitleInput.value = '';
          els.noteContentInput.value = '';
        }

        if (state.editor.format === 'checklist') {
          renderChecklistEditor();
        }
        syncEditorUI();
        const editorBody = els.noteModal.querySelector('.modal-body');
        if (editorBody) editorBody.scrollTop = 0;
        els.noteModal.classList.add('open');
        els.noteModal.setAttribute('aria-hidden', 'false');
        if (!noteId && !window.matchMedia('(pointer: coarse)').matches) {
          requestAnimationFrame(() => els.noteTitleInput.focus());
        }
      };

      const closeNoteModal = () => {
        hideMentionDropdown();
        els.noteModal.classList.remove('open');
        els.noteModal.setAttribute('aria-hidden', 'true');
      };

      const saveEditorNote = () => {
        const title = els.noteTitleInput.value.trim();
        const format = state.editor.format;
        const content = els.noteContentInput.value.trim();
        const cleanItems = state.editor.items
          .map((i) => ({ id: i.id || uid(), text: i.text.trim(), done: Boolean(i.done) }))
          .filter((i) => i.text.length > 0);

        const isEmpty = format === 'checklist'
          ? !title && cleanItems.length === 0
          : !title && !content;

        if (isEmpty) {
          if (state.editor.id) {
            deleteNote(state.editor.id);
          }
          closeNoteModal();
          return;
        }

        const existingNote = state.editor.id
          ? state.notes.find((n) => n.id === state.editor.id)
          : null;

        const payload = {
          id: state.editor.id || uid(),
          format,
          title,
          icon: state.editor.icon || '',
          category: state.editor.category || '',
          content: format === 'checklist' ? '' : els.noteContentInput.value,
          items: format === 'checklist' ? cleanItems : [],
          color: state.editor.color || 'amber',
          pinned: state.editor.pinned,
          isDeleted: false,
          updatedAt: Date.now()
        };

        if (existingNote && existingNote.wordColors && typeof existingNote.wordColors === 'object' && !Array.isArray(existingNote.wordColors)) {
          payload.wordColors = { ...existingNote.wordColors };
        }

        if (state.editor.id) {
          const idx = state.notes.findIndex((n) => n.id === state.editor.id);
          if (idx !== -1) state.notes[idx] = payload;
        } else {
          state.notes.unshift(payload);
          if (state.activeFilter === 'trash') {
            state.activeFilter = 'all';
            els.filterChips.forEach((c) => c.classList.toggle('active', c.dataset.filter === 'all'));
          }
        }

        persistState();
        renderNotes();
        closeNoteModal();
      };

      /* =========================================
         10. Project ZIP & Backup / Restore Module
      ========================================= */
      const showBackupStatus = (message, type = 'success') => {
        els.backupStatus.textContent = message;
        els.backupStatus.className = `backup-status ${type}`;
        els.backupStatus.hidden = false;
        showToast(message);
      };

      const hideBackupFeedback = () => {
        els.importChoiceBox.hidden = true;
        els.backupStatus.hidden = true;
        state.pendingImport = null;
      };

      const crcTable = (() => {
        const table = new Uint32Array(256);
        for (let n = 0; n < 256; n++) {
          let c = n;
          for (let k = 0; k < 8; k++) {
            c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
          }
          table[n] = c >>> 0;
        }
        return table;
      })();

      const crc32 = (bytes) => {
        let crc = 0xffffffff;
        for (let i = 0; i < bytes.length; i++) {
          crc = crcTable[(crc ^ bytes[i]) & 0xff] ^ (crc >>> 8);
        }
        return (crc ^ 0xffffffff) >>> 0;
      };

      const buildUncompressedZip = (files) => {
        const encoder = new TextEncoder();
        const localParts = [];
        const centralParts = [];
        let offset = 0;

        files.forEach(({ name, content }) => {
          const nameBytes = encoder.encode(name);
          const dataBytes = encoder.encode(content);
          const crc = crc32(dataBytes);
          const size = dataBytes.length;

          const localHeader = new ArrayBuffer(30 + nameBytes.length);
          const lv = new DataView(localHeader);
          lv.setUint32(0, 0x04034b50, true);
          lv.setUint16(4, 20, true);
          lv.setUint16(6, 0x0800, true);
          lv.setUint16(8, 0, true);
          lv.setUint16(10, 0, true);
          lv.setUint16(12, 0, true);
          lv.setUint32(14, crc, true);
          lv.setUint32(18, size, true);
          lv.setUint32(22, size, true);
          lv.setUint16(26, nameBytes.length, true);
          lv.setUint16(28, 0, true);
          new Uint8Array(localHeader, 30).set(nameBytes);

          localParts.push(new Uint8Array(localHeader), dataBytes);

          const cdHeader = new ArrayBuffer(46 + nameBytes.length);
          const cv = new DataView(cdHeader);
          cv.setUint32(0, 0x02014b50, true);
          cv.setUint16(4, 20, true);
          cv.setUint16(6, 20, true);
          cv.setUint16(8, 0x0800, true);
          cv.setUint16(10, 0, true);
          cv.setUint16(12, 0, true);
          cv.setUint16(14, 0, true);
          cv.setUint32(16, crc, true);
          cv.setUint32(20, size, true);
          cv.setUint32(24, size, true);
          cv.setUint16(28, nameBytes.length, true);
          cv.setUint16(30, 0, true);
          cv.setUint16(32, 0, true);
          cv.setUint16(34, 0, true);
          cv.setUint16(36, 0, true);
          cv.setUint32(38, 0, true);
          cv.setUint32(42, offset, true);
          new Uint8Array(cdHeader, 46).set(nameBytes);

          centralParts.push(new Uint8Array(cdHeader));
          offset += 30 + nameBytes.length + size;
        });

        const cdSize = centralParts.reduce((acc, part) => acc + part.length, 0);
        const eocd = new ArrayBuffer(22);
        const ev = new DataView(eocd);
        ev.setUint32(0, 0x06054b50, true);
        ev.setUint16(4, 0, true);
        ev.setUint16(6, 0, true);
        ev.setUint16(8, files.length, true);
        ev.setUint16(10, files.length, true);
        ev.setUint32(12, cdSize, true);
        ev.setUint32(16, offset, true);
        ev.setUint16(20, 0, true);

        return new Blob([...localParts, ...centralParts, new Uint8Array(eocd)], { type: 'application/zip' });
      };

      const triggerDownload = (blob, filename) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = filename;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      };

      const exportProjectZip = async () => {
        let stylesText = (document.getElementById('app-styles')?.textContent || '').trim();
        let scriptText = (document.getElementById('app-script')?.textContent || '').trim();

        if (!stylesText) {
          try {
            const res = await fetch('styles.css');
            if (res.ok) stylesText = (await res.text()).trim();
          } catch {
            /* Ignore fetch errors in offline/file contexts */
          }
        }
        if (!scriptText) {
          try {
            const res = await fetch('app.js');
            if (res.ok) scriptText = (await res.text()).trim();
          } catch {
            /* Ignore fetch errors in offline/file contexts */
          }
        }
        stylesText += '\n';
        scriptText += '\n';

        const docClone = document.documentElement.cloneNode(true);
        docClone.querySelector('#pinnedGrid').innerHTML = '';
        docClone.querySelector('#othersGrid').innerHTML = '';
        docClone.querySelector('#pinnedSection').hidden = true;
        docClone.querySelector('#othersSection').hidden = true;
        docClone.querySelector('#emptyState').hidden = true;
        docClone.querySelector('#searchInput').setAttribute('value', '');
        const catSelectClone = docClone.querySelector('#categoryFilterSelect');
        if (catSelectClone) catSelectClone.classList.remove('active');
        const mentionClone = docClone.querySelector('#mentionDropdown');
        if (mentionClone) {
          mentionClone.hidden = true;
          mentionClone.innerHTML = '';
        }
        const readModalClone = docClone.querySelector('#readModal');
        if (readModalClone) {
          readModalClone.classList.remove('open');
          readModalClone.setAttribute('aria-hidden', 'true');
        }
        const bookReadClone = docClone.querySelector('#bookReadView');
        if (bookReadClone) {
          bookReadClone.classList.remove('open');
          bookReadClone.setAttribute('aria-hidden', 'true');
          bookReadClone.setAttribute('data-book-theme', 'sepia');
          bookReadClone.style.removeProperty('--book-font-size');
        }
        const customReadClone = docClone.querySelector('#customReadView');
        if (customReadClone) {
          customReadClone.classList.remove('open');
          customReadClone.setAttribute('aria-hidden', 'true');
          customReadClone.removeAttribute('style');
          const stylePanelClone = customReadClone.querySelector('#customStylePanel');
          if (stylePanelClone) stylePanelClone.hidden = true;
          const wordBarClone = customReadClone.querySelector('#customWordColorBar');
          if (wordBarClone) wordBarClone.hidden = true;
        }
        const noteModalClone = docClone.querySelector('#noteModal');
        if (noteModalClone) {
          noteModalClone.classList.remove('open');
          noteModalClone.setAttribute('aria-hidden', 'true');
        }
        const settingsModalClone = docClone.querySelector('#settingsModal');
        if (settingsModalClone) {
          settingsModalClone.classList.remove('open');
          settingsModalClone.setAttribute('aria-hidden', 'true');
        }
        docClone.querySelector('#importChoiceBox').hidden = true;
        docClone.querySelector('#backupStatus').hidden = true;
        docClone.querySelector('#toast').classList.remove('show');

        const styleNode = docClone.querySelector('#app-styles');
        if (styleNode) {
          const link = document.createElement('link');
          link.rel = 'stylesheet';
          link.href = 'styles.css';
          styleNode.replaceWith(link);
        }

        const scriptNode = docClone.querySelector('#app-script');
        if (scriptNode) {
          const script = document.createElement('script');
          script.src = 'app.js';
          script.defer = true;
          scriptNode.replaceWith(script);
        }

        const cleanHtml = '<!DOCTYPE html>\n' + docClone.outerHTML + '\n';
        const zipBlob = buildUncompressedZip([
          { name: 'index.html', content: cleanHtml },
          { name: 'styles.css', content: stylesText },
          { name: 'app.js', content: scriptText }
        ]);
        triggerDownload(zipBlob, 'arabic-notes-project.zip');
        showBackupStatus('تم تصدير ملفات المشروع بنجاح', 'success');
      };

      const exportNotesJson = () => {
        try {
          const now = new Date();
          const dateStr = [
            now.getFullYear(),
            String(now.getMonth() + 1).padStart(2, '0'),
            String(now.getDate()).padStart(2, '0')
          ].join('-');
          const payload = JSON.stringify({
            exportedAt: now.toISOString(),
            notes: state.notes,
            settings: state.settings
          }, null, 2);
          triggerDownload(new Blob([payload], { type: 'application/json' }), `notes-backup-${dateStr}.json`);
          showBackupStatus(`تم تصدير النسخة الاحتياطية (${state.notes.length} ملاحظة) بنجاح`, 'success');
        } catch {
          showBackupStatus('تعذّر تصدير النسخة الاحتياطية', 'error');
        }
      };

      const sanitizeImportedNote = (raw) => {
        if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
        if (raw.id === undefined || raw.id === null || String(raw.id).trim() === '') return null;
        const format = ['text', 'checklist', 'color'].includes(raw.format) ? raw.format : 'text';
        const deleted = Boolean(raw.isDeleted);
        const sanitized = {
          id: String(raw.id),
          format,
          title: typeof raw.title === 'string' ? raw.title : '',
          icon: typeof raw.icon === 'string' ? raw.icon.trim() : '',
          category: typeof raw.category === 'string' ? raw.category.trim() : '',
          content: typeof raw.content === 'string' ? raw.content : '',
          items: Array.isArray(raw.items)
            ? raw.items
                .filter((i) => i && typeof i === 'object')
                .map((i) => ({
                  id: i.id ? String(i.id) : uid(),
                  text: typeof i.text === 'string' ? i.text : '',
                  done: Boolean(i.done)
                }))
            : [],
          color: typeof raw.color === 'string' ? raw.color : 'amber',
          pinned: Boolean(raw.pinned),
          isDeleted: deleted,
          updatedAt: Number(raw.updatedAt) || Date.now()
        };
        if (raw.wordColors && typeof raw.wordColors === 'object' && !Array.isArray(raw.wordColors)) {
          const cleanWordColors = {};
          Object.entries(raw.wordColors).forEach(([k, v]) => {
            if (typeof k === 'string' && k.length > 0 && isValidHexColor(v)) {
              cleanWordColors[k] = v.trim();
            }
          });
          if (Object.keys(cleanWordColors).length > 0) {
            sanitized.wordColors = cleanWordColors;
          }
        }
        if (deleted) {
          sanitized.deletedAt = Number(raw.deletedAt) || sanitized.updatedAt;
        }
        return sanitized;
      };

      const applyImportedData = (mode) => {
        if (!state.pendingImport) return;
        const { notes: incomingNotes, settings: incomingSettings } = state.pendingImport;

        const seenIncoming = new Set();
        const uniqueIncoming = incomingNotes.filter((note) => {
          if (seenIncoming.has(note.id)) return false;
          seenIncoming.add(note.id);
          return true;
        });

        if (mode === 'replace') {
          state.notes = uniqueIncoming;
          if (incomingSettings && typeof incomingSettings === 'object') {
            state.settings = { ...DEFAULT_SETTINGS, ...incomingSettings };
          }
          persistState();
          applyThemeAndLayout();
          renderNotes();
          els.importChoiceBox.hidden = true;
          state.pendingImport = null;
          showBackupStatus(`تم استبدال البيانات واستيراد ${uniqueIncoming.length} ملاحظة بنجاح`, 'success');
        } else {
          const existingIds = new Set(state.notes.map((n) => String(n.id)));
          const newNotes = uniqueIncoming.filter((n) => !existingIds.has(n.id));
          const skippedCount = uniqueIncoming.length - newNotes.length;
          state.notes = [...newNotes, ...state.notes];
          persistState();
          renderNotes();
          els.importChoiceBox.hidden = true;
          state.pendingImport = null;
          const skippedMsg = skippedCount > 0 ? ` (تم تخطي ${skippedCount} مكررة)` : '';
          showBackupStatus(`تم دمج ${newNotes.length} ملاحظة جديدة بنجاح${skippedMsg}`, 'success');
        }
      };

      const importNotesJson = (file) => {
        if (!file) return;
        const reader = new FileReader();
        reader.onerror = () => {
          showBackupStatus('تعذّر قراءة الملف المحدد', 'error');
        };
        reader.onload = () => {
          try {
            const parsed = JSON.parse(String(reader.result));
            const rawList = Array.isArray(parsed) ? parsed : parsed?.notes;
            if (!Array.isArray(rawList)) {
              throw new Error('Invalid notes array');
            }

            const sanitizedNotes = rawList.map(sanitizeImportedNote);
            if (sanitizedNotes.some((n) => n === null)) {
              throw new Error('Invalid note item');
            }

            state.pendingImport = {
              notes: sanitizedNotes,
              settings: !Array.isArray(parsed) ? parsed?.settings : null
            };

            if (state.notes.length === 0) {
              applyImportedData('replace');
            } else {
              els.backupStatus.hidden = true;
              els.importChoiceText.textContent = `تم التحقق من الملف (${sanitizedNotes.length} ملاحظة). هل تريد دمجها أم استبدال الحالية؟`;
              els.importChoiceBox.hidden = false;
            }
          } catch {
            els.importChoiceBox.hidden = true;
            state.pendingImport = null;
            showBackupStatus('ملف النسخة الاحتياطية غير صالح أو لا يحتوي على ملاحظات صالحة', 'error');
          }
        };
        reader.readAsText(file);
      };

      /* =========================================
         11. Event Listeners
      ========================================= */
      const openSettingsModal = () => {
        hideBackupFeedback();
        els.settingsModal.classList.add('open');
        els.settingsModal.setAttribute('aria-hidden', 'false');
      };

      const closeSettingsModal = () => {
        hideBackupFeedback();
        els.settingsModal.classList.remove('open');
        els.settingsModal.setAttribute('aria-hidden', 'true');
      };

      els.dailyReviewBtn.addEventListener('click', openDailyReview);

      els.layoutToggleBtn.addEventListener('click', () => {
        state.settings.layout = state.settings.layout === 'grid' ? 'list' : 'grid';
        persistState();
        applyThemeAndLayout();
      });

      els.themeSettingsBtn.addEventListener('click', openSettingsModal);
      els.closeSettingsModalBtn.addEventListener('click', closeSettingsModal);
      els.settingsModal.addEventListener('click', (e) => {
        if (e.target === els.settingsModal) closeSettingsModal();
      });

      els.themeModeBtns.forEach((btn) => {
        btn.addEventListener('click', () => {
          state.settings.theme = btn.dataset.mode;
          persistState();
          applyThemeAndLayout();
        });
      });

      els.readModeBtns.forEach((btn) => {
        btn.addEventListener('click', () => {
          switchReadingMode(btn.dataset.readMode);
        });
      });

      els.paletteBtns.forEach((btn) => {
        btn.addEventListener('click', () => {
          state.settings.palette = btn.dataset.palette;
          persistState();
          applyThemeAndLayout();
        });
      });

      els.searchInput.addEventListener('input', (e) => {
        state.searchQuery = e.target.value;
        els.clearSearchBtn.hidden = !state.searchQuery;
        renderNotes();
      });

      els.clearSearchBtn.addEventListener('click', () => {
        state.searchQuery = '';
        els.searchInput.value = '';
        els.clearSearchBtn.hidden = true;
        els.searchInput.focus();
        renderNotes();
      });

      els.filterChips.forEach((chip) => {
        chip.addEventListener('click', () => {
          state.activeFilter = chip.dataset.filter;
          els.filterChips.forEach((c) => c.classList.toggle('active', c === chip));
          renderNotes();
        });
      });

      els.categoryFilterSelect.addEventListener('change', (e) => {
        state.activeCategory = e.target.value;
        renderNotes();
      });

      // Reading Mode events (Card, Book & Custom)
      els.switchToBookModeBtn.addEventListener('click', () => switchReadingMode('book'));
      els.switchToCustomModeBtn.addEventListener('click', () => switchReadingMode('custom'));
      els.closeReadModalBtn.addEventListener('click', closeReadModal);
      els.readFooterCloseBtn.addEventListener('click', closeReadModal);
      els.readModal.addEventListener('click', (e) => {
        if (e.target === els.readModal) closeReadModal();
      });
      els.readPinBtn.addEventListener('click', () => {
        if (!state.readingNoteId) return;
        togglePinNote(state.readingNoteId);
        const note = state.notes.find((n) => n.id === state.readingNoteId && !isNoteDeleted(n));
        if (note) renderReadModalContent(note);
      });
      els.readDeleteBtn.addEventListener('click', () => {
        if (!state.readingNoteId) return;
        const targetId = state.readingNoteId;
        closeReadModal();
        deleteNote(targetId);
      });
      els.readEditBtn.addEventListener('click', () => {
        if (!state.readingNoteId) return;
        const targetId = state.readingNoteId;
        closeReadModal();
        openNoteModal(targetId);
      });

      // Book Reading Mode events
      els.closeBookReadBtn.addEventListener('click', closeBookRead);
      els.switchToCardModeBtn.addEventListener('click', () => switchReadingMode('card'));
      els.bookToCustomModeBtn.addEventListener('click', () => switchReadingMode('custom'));
      els.bookFontDecBtn.addEventListener('click', () => {
        const next = Math.max(BOOK_FONT_MIN, state.settings.bookFontSize - BOOK_FONT_STEP);
        if (next === state.settings.bookFontSize) return;
        state.settings.bookFontSize = next;
        persistState();
        applyThemeAndLayout();
      });
      els.bookFontIncBtn.addEventListener('click', () => {
        const next = Math.min(BOOK_FONT_MAX, state.settings.bookFontSize + BOOK_FONT_STEP);
        if (next === state.settings.bookFontSize) return;
        state.settings.bookFontSize = next;
        persistState();
        applyThemeAndLayout();
      });
      els.bookThemeBtns.forEach((btn) => {
        btn.addEventListener('click', () => {
          state.settings.bookTheme = btn.dataset.bookTheme;
          persistState();
          applyThemeAndLayout();
        });
      });
      els.bookPinBtn.addEventListener('click', () => {
        if (!state.readingNoteId) return;
        togglePinNote(state.readingNoteId);
        const note = state.notes.find((n) => n.id === state.readingNoteId && !isNoteDeleted(n));
        if (note) renderBookReadContent(note);
      });
      els.bookEditBtn.addEventListener('click', () => {
        if (!state.readingNoteId) return;
        const targetId = state.readingNoteId;
        closeBookRead();
        openNoteModal(targetId);
      });

      // Custom Reading Mode events
      els.closeCustomReadBtn.addEventListener('click', closeCustomRead);
      els.customToCardModeBtn.addEventListener('click', () => switchReadingMode('card'));
      els.customToBookModeBtn.addEventListener('click', () => switchReadingMode('book'));
      els.customFontDecBtn.addEventListener('click', () => {
        const next = Math.max(CUSTOM_FONT_MIN, state.settings.customFontSize - CUSTOM_FONT_STEP);
        if (next === state.settings.customFontSize) return;
        state.settings.customFontSize = next;
        persistState();
        applyThemeAndLayout();
      });
      els.customFontIncBtn.addEventListener('click', () => {
        const next = Math.min(CUSTOM_FONT_MAX, state.settings.customFontSize + CUSTOM_FONT_STEP);
        if (next === state.settings.customFontSize) return;
        state.settings.customFontSize = next;
        persistState();
        applyThemeAndLayout();
      });
      els.customCustomizeToggleBtn.addEventListener('click', () => {
        const isHidden = els.customStylePanel.hidden;
        els.customStylePanel.hidden = !isHidden;
        els.customCustomizeToggleBtn.setAttribute('aria-expanded', String(isHidden));
      });
      els.customPresetBtns.forEach((btn) => {
        btn.addEventListener('click', () => {
          if (isValidHexColor(btn.dataset.bg) && isValidHexColor(btn.dataset.text)) {
            state.settings.customBgColor = btn.dataset.bg;
            state.settings.customTextColor = btn.dataset.text;
            persistState();
            applyThemeAndLayout();
          }
        });
      });
      els.customBgColorInput.addEventListener('input', (e) => {
        if (!isValidHexColor(e.target.value)) return;
        state.settings.customBgColor = e.target.value;
        persistState();
        applyThemeAndLayout();
      });
      els.customTextColorInput.addEventListener('input', (e) => {
        if (!isValidHexColor(e.target.value)) return;
        state.settings.customTextColor = e.target.value;
        persistState();
        applyThemeAndLayout();
      });
      els.customQuoteColorInput.addEventListener('input', (e) => {
        if (!isValidHexColor(e.target.value)) return;
        state.settings.customQuoteColor = e.target.value;
        persistState();
        applyThemeAndLayout();
      });
      els.customHighlightColorInput.addEventListener('input', (e) => {
        if (!isValidHexColor(e.target.value)) return;
        state.settings.customHighlightColor = e.target.value;
        persistState();
        applyThemeAndLayout();
      });
      els.customResetColorsBtn.addEventListener('click', () => {
        state.settings.customBgColor = CUSTOM_DEFAULT_BG;
        state.settings.customTextColor = CUSTOM_DEFAULT_TEXT;
        state.settings.customQuoteColor = CUSTOM_DEFAULT_QUOTE;
        state.settings.customHighlightColor = CUSTOM_DEFAULT_HIGHLIGHT;
        state.settings.customFontSize = CUSTOM_DEFAULT_FONT_SIZE;
        persistState();
        applyThemeAndLayout();
        showToast('تمت إعادة ضبط ألوان الوضع المخصّص');
      });
      els.customPinBtn.addEventListener('click', () => {
        if (!state.readingNoteId) return;
        togglePinNote(state.readingNoteId);
        const note = state.notes.find((n) => n.id === state.readingNoteId && !isNoteDeleted(n));
        if (note) renderCustomReadContent(note);
      });
      els.customEditBtn.addEventListener('click', () => {
        if (!state.readingNoteId) return;
        const targetId = state.readingNoteId;
        closeCustomRead();
        openNoteModal(targetId);
      });

      // Custom Mode word-coloring gestures (long-press on mobile, dblclick on desktop)
      (() => {
        let pressStartX = 0;
        let pressStartY = 0;
        let suppressContext = false;

        const clearPressTimer = () => {
          if (state.longPressTimer) {
            clearTimeout(state.longPressTimer);
            state.longPressTimer = null;
          }
        };

        els.customNoteContent.addEventListener('pointerdown', (e) => {
          if (e.pointerType === 'mouse' && e.button !== 0) return;
          if (e.target.closest('.note-mention-link')) return;
          const wordEl = e.target.closest('.custom-word-token');
          if (!wordEl) return;

          clearPressTimer();
          suppressContext = false;
          pressStartX = e.clientX;
          pressStartY = e.clientY;

          state.longPressTimer = setTimeout(() => {
            state.longPressTimer = null;
            suppressContext = true;
            openWordColorBar(wordEl);
          }, 440);
        });

        els.customNoteContent.addEventListener('pointermove', (e) => {
          if (!state.longPressTimer) return;
          if (Math.hypot(e.clientX - pressStartX, e.clientY - pressStartY) > 8) {
            clearPressTimer();
          }
        });

        els.customNoteContent.addEventListener('pointerup', clearPressTimer);
        els.customNoteContent.addEventListener('pointercancel', clearPressTimer);

        els.customNoteContent.addEventListener('contextmenu', (e) => {
          if (suppressContext || (e.target.closest('.custom-word-token') && !els.customWordColorBar.hidden)) {
            e.preventDefault();
            suppressContext = false;
          }
        });

        els.customNoteContent.addEventListener('dblclick', (e) => {
          if (e.target.closest('.note-mention-link')) return;
          const wordEl = e.target.closest('.custom-word-token');
          if (!wordEl) return;
          e.preventDefault();
          openWordColorBar(wordEl);
        });
      })();

      els.customWordColorBtns.forEach((btn) => {
        btn.addEventListener('click', (e) => {
          e.stopPropagation();
          applyWordColorChoice(btn.dataset.wordColor);
        });
      });

      els.customScrollArea.addEventListener('scroll', () => {
        if (!els.customWordColorBar.hidden) closeWordColorBar();
      }, { passive: true });

      els.customReadView.addEventListener('click', (e) => {
        if (els.customWordColorBar.hidden) return;
        if (!e.target.closest('#customWordColorBar') && !e.target.closest('.custom-word-token.is-selecting')) {
          closeWordColorBar();
        }
      });

      // Editor events
      els.addNoteBtn.addEventListener('click', () => openNoteModal(null));
      els.closeNoteModalBtn.addEventListener('click', closeNoteModal);
      els.cancelNoteBtn.addEventListener('click', closeNoteModal);
      els.saveNoteBtn.addEventListener('click', saveEditorNote);
      els.noteModal.addEventListener('click', (e) => {
        if (e.target === els.noteModal) closeNoteModal();
      });

      // @Mention autocomplete events
      els.noteContentInput.addEventListener('input', renderMentionDropdown);
      els.noteContentInput.addEventListener('click', renderMentionDropdown);
      els.noteContentInput.addEventListener('blur', () => {
        setTimeout(hideMentionDropdown, 140);
      });
      els.noteContentInput.addEventListener('keydown', (e) => {
        if (els.mentionDropdown.hidden || state.mention.items.length === 0) return;

        if (e.key === 'ArrowDown') {
          e.preventDefault();
          state.mention.activeIndex = (state.mention.activeIndex + 1) % state.mention.items.length;
          renderMentionDropdown();
        } else if (e.key === 'ArrowUp') {
          e.preventDefault();
          state.mention.activeIndex = (state.mention.activeIndex - 1 + state.mention.items.length) % state.mention.items.length;
          renderMentionDropdown();
        } else if (e.key === 'Enter') {
          e.preventDefault();
          const chosen = state.mention.items[state.mention.activeIndex];
          if (chosen) insertMention(chosen.title);
        } else if (e.key === 'Escape') {
          e.preventDefault();
          e.stopPropagation();
          hideMentionDropdown();
        }
      });

      els.modalPinBtn.addEventListener('click', () => {
        state.editor.pinned = !state.editor.pinned;
        syncEditorUI();
      });

      els.modalDeleteBtn.addEventListener('click', () => {
        if (!state.editor.id) return;
        const targetId = state.editor.id;
        closeNoteModal();
        deleteNote(targetId);
      });

      els.formatTabs.forEach((tab) => {
        tab.addEventListener('click', () => switchEditorFormat(tab.dataset.format));
      });

      els.emojiBtns.forEach((btn) => {
        btn.addEventListener('click', () => {
          const picked = btn.dataset.emoji;
          state.editor.icon = state.editor.icon === picked ? '' : picked;
          syncEditorUI();
        });
      });

      els.categoryBtns.forEach((btn) => {
        btn.addEventListener('click', () => {
          state.editor.category = btn.dataset.category;
          syncEditorUI();
        });
      });

      els.addChecklistItemBtn.addEventListener('click', () => {
        const nextIdx = state.editor.items.length;
        state.editor.items.push({ id: uid(), text: '', done: false });
        renderChecklistEditor(nextIdx);
      });

      els.colorSwatches.forEach((swatch) => {
        swatch.addEventListener('click', () => {
          state.editor.color = swatch.dataset.color;
          syncEditorUI();
        });
      });

      els.toastActionBtn.addEventListener('click', undoDelete);

      // Export / Import & Native Widget Pin
      const requestPinWidgetType = async (widgetType) => {
        syncWidgetIfNative();
        try {
          const cap = window.Capacitor;
          const widgetBridge = cap && cap.Plugins && cap.Plugins.WidgetBridge;
          if (!widgetBridge || typeof widgetBridge.requestPinWidget !== 'function') {
            showToast('هذه الميزة متاحة في تطبيق أندرويد فقط');
            return;
          }
          const res = await widgetBridge.requestPinWidget({ type: widgetType || 'square' });
          if (res && res.supported && res.requested) {
            closeSettingsModal();
            showToast('تم إرسال طلب إضافة الويدجت للشاشة الرئيسية');
          } else if (res && res.supported === false) {
            showToast('مشغل الشاشة لا يدعم الإضافة المباشرة، أضف الويدجت من الشاشة الرئيسية');
          } else {
            showToast('تعذر إضافة الويدجت تلقائياً، جرب إضافته من قائمة الأدوات');
          }
        } catch {
          showToast('تعذر طلب إضافة الويدجت حالياً');
        }
      };

      ['pinWidgetBtn', 'pinTallWidgetBtn', 'pinQuickListWidgetBtn'].forEach((btnId) => {
        const btn = document.getElementById(btnId);
        if (btn) {
          btn.addEventListener('click', () => requestPinWidgetType(btn.dataset.widgetType));
        }
      });

      const applyPendingWidgetTogglesIfNative = async () => {
        try {
          const cap = window.Capacitor;
          if (!cap || typeof cap.isNativePlatform !== 'function' || !cap.isNativePlatform()) {
            return false;
          }
          const widgetBridge = cap.Plugins && cap.Plugins.WidgetBridge;
          if (!widgetBridge || typeof widgetBridge.getAndClearPendingToggles !== 'function') {
            return false;
          }
          const res = await widgetBridge.getAndClearPendingToggles();
          const toggles = res && Array.isArray(res.toggles) ? res.toggles : [];
          if (toggles.length === 0) return false;

          let changed = false;
          const touchedNoteIds = new Set();

          toggles.forEach((entry) => {
            if (!entry || !entry.noteId) return;
            const note = state.notes.find((n) => n && n.id === entry.noteId && !isNoteDeleted(n));
            if (!note || note.format !== 'checklist' || !Array.isArray(note.items)) return;

            let target = null;
            if (entry.itemId) {
              target = note.items.find((it) => it && it.id === entry.itemId);
            }
            if (!target && typeof entry.itemIndex === 'number' && entry.itemIndex >= 0 && entry.itemIndex < note.items.length) {
              target = note.items[entry.itemIndex];
            }
            if (!target) return;

            target.done = Boolean(entry.done);
            note.updatedAt = Math.max(Number(note.updatedAt) || 0, Number(entry.updatedAt) || Date.now());
            touchedNoteIds.add(note.id);
            changed = true;
          });

          if (changed) {
            Storage.save({
              initialized: true,
              notes: state.notes,
              settings: state.settings
            });
            renderNotes();
            if (state.readingNoteId && touchedNoteIds.has(state.readingNoteId)) {
              if (els.customReadView.classList.contains('open')) {
                openCustomRead(state.readingNoteId);
              } else if (els.bookReadView.classList.contains('open')) {
                openBookRead(state.readingNoteId);
              } else if (els.readModal.classList.contains('open')) {
                openReadModal(state.readingNoteId);
              }
            }
            syncWidgetIfNative();
          }
          return changed;
        } catch {
          return false;
        }
      };

      const consumeWidgetActionIfNative = async () => {
        try {
          const cap = window.Capacitor;
          if (!cap || typeof cap.isNativePlatform !== 'function' || !cap.isNativePlatform()) {
            return;
          }
          const widgetBridge = cap.Plugins && cap.Plugins.WidgetBridge;
          if (!widgetBridge || typeof widgetBridge.consumePendingAction !== 'function') {
            return;
          }
          const res = await widgetBridge.consumePendingAction();
          if (!res || !res.action) return;

          if (res.action === 'new_note') {
            closeSettingsModal();
            closeCustomRead();
            closeBookRead();
            closeReadModal();
            openNoteModal(null);
          } else if (res.action === 'open_note' && res.noteId) {
            const target = state.notes.find((n) => n && n.id === res.noteId && !isNoteDeleted(n));
            if (target) {
              closeSettingsModal();
              closeNoteModal();
              openNoteReadingView(target.id);
            }
          }
        } catch {
          /* Ignore widget deep-link errors */
        }
      };

      const syncFromNativeResume = async () => {
        await applyPendingWidgetTogglesIfNative();
        await consumeWidgetActionIfNative();
      };

      window.addEventListener('mafakartiWidgetAction', syncFromNativeResume);
      window.addEventListener('focus', () => {
        applyPendingWidgetTogglesIfNative();
      });
      document.addEventListener('visibilitychange', () => {
        if (!document.hidden) syncFromNativeResume();
      });
      if (window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.App && typeof window.Capacitor.Plugins.App.addListener === 'function') {
        window.Capacitor.Plugins.App.addListener('appStateChange', ({ isActive }) => {
          if (isActive) syncFromNativeResume();
        });
      }

      els.exportZipBtn.addEventListener('click', exportProjectZip);
      els.exportJsonBtn.addEventListener('click', exportNotesJson);
      els.importJsonBtn.addEventListener('click', () => els.importJsonInput.click());
      els.importJsonInput.addEventListener('change', (e) => {
        importNotesJson(e.target.files?.[0]);
        e.target.value = '';
      });
      els.importMergeBtn.addEventListener('click', () => applyImportedData('merge'));
      els.importReplaceBtn.addEventListener('click', () => applyImportedData('replace'));
      els.importCancelBtn.addEventListener('click', hideBackupFeedback);

      // Keyboard Escape support
      document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
          if (!els.mentionDropdown.hidden) {
            hideMentionDropdown();
            return;
          }
          if (!els.customWordColorBar.hidden) {
            closeWordColorBar();
            return;
          }
          if (els.customReadView.classList.contains('open')) closeCustomRead();
          if (els.bookReadView.classList.contains('open')) closeBookRead();
          if (els.readModal.classList.contains('open')) closeReadModal();
          if (els.noteModal.classList.contains('open')) closeNoteModal();
          if (els.settingsModal.classList.contains('open')) closeSettingsModal();
        }
      });

      /* =========================================
         12. Initialize App
      ========================================= */
      if (els.nativeWidgetSettingsGroup) {
        const isNative = Boolean(
          window.Capacitor &&
            typeof window.Capacitor.isNativePlatform === 'function' &&
            window.Capacitor.isNativePlatform()
        );
        els.nativeWidgetSettingsGroup.hidden = !isNative;
      }
      applyThemeAndLayout();
      renderNotes();
      (async () => {
        const applied = await applyPendingWidgetTogglesIfNative();
        if (!applied) {
          syncWidgetIfNative();
        }
        await consumeWidgetActionIfNative();
      })();
    })();
