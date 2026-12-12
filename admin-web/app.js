// Stanza Web Admin — Firebase v11 Auth + Firestore Live Songbook Publisher
import { initializeApp } from "https://www.gstatic.com/firebasejs/11.4.0/firebase-app.js";
import {
  getAuth,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signOut
} from "https://www.gstatic.com/firebasejs/11.4.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDocFromServer,
  getDoc,
  setDoc,
  onSnapshot,
  serverTimestamp,
  writeBatch
} from "https://www.gstatic.com/firebasejs/11.4.0/firebase-firestore.js";

import { FIREBASE_CONFIG } from "./firebase-config.js";
import {
  SECTION_PRESETS,
  parsePastedLyrics,
  slidesToEditableText
} from "./lyric-parser.js";

// ---------- FIREBASE INIT ----------
const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app);

const COLLECTION_SONGS = "songs";
const COLLECTION_ADMINS = "admins";
const LIBRARY_PAGE_SIZE = 60;

// ---------- NORMALIZATION & DUPLICATE HELPERS ----------
function normalizeText(raw) {
  return String(raw || "").trim().replace(/\s+/g, " ");
}

function buildDuplicateKey(title, mood, language) {
  return `${normalizeText(title).toLowerCase()}|${mood}|${language}`;
}

function buildSearchText(title, author, slides) {
  const parts = [];
  const cleanTitle = normalizeText(title).toLowerCase();
  if (cleanTitle) parts.push(cleanTitle);
  const cleanAuthor = normalizeText(author).toLowerCase();
  if (cleanAuthor) parts.push(cleanAuthor);
  for (const slide of slides) {
    const cleanLines = String(slide?.lines || "").trim().toLowerCase();
    if (cleanLines) parts.push(cleanLines);
  }
  return parts.join("\n");
}

// ---------- APPLICATION STATE ----------
const state = {
  user: null,
  isAdmin: false,
  songs: [], // All non-deleted published songs sorted A-Z
  duplicateKeyIndex: new Map(), // "normalizedTitle|MOOD|LANGUAGE" -> songId
  filteredSongs: [],
  renderedCount: 0,
  unsubscribeSongs: null,

  // Library filters
  searchQuery: "",
  moodFilter: "ALL",
  langFilter: "ALL",

  // Active editor
  editingSongId: null, // null = New Song
  title: "",
  author: "",
  mood: "JOYFUL",
  language: "TAGALOG",
  rawLyrics: "",
  labelOverrides: {},
  parsedSlides: [],
  attemptedSubmit: false,
  isDirty: false,
  isSaving: false,

  // Modal state
  relabelSlideIndex: null
};

// ---------- DOM REFERENCES ----------
const views = {
  loading: document.getElementById("view-loading"),
  login: document.getElementById("view-login"),
  pendingRole: document.getElementById("view-pending-role"),
  workspace: document.getElementById("view-workspace")
};

const els = {
  loginForm: document.getElementById("login-form"),
  loginEmail: document.getElementById("login-email"),
  loginPassword: document.getElementById("login-password"),
  loginError: document.getElementById("login-error"),
  loginSubmitBtn: document.getElementById("login-submit-btn"),
  loginThemeBtn: document.getElementById("login-theme-btn"),

  pendingEmail: document.getElementById("pending-email"),
  pendingUid: document.getElementById("pending-uid"),
  copyUidBtn: document.getElementById("copy-uid-btn"),
  recheckRoleBtn: document.getElementById("recheck-role-btn"),
  pendingSignoutBtn: document.getElementById("pending-signout-btn"),

  workspaceAdminEmail: document.getElementById("workspace-admin-email"),
  workspaceThemeBtn: document.getElementById("workspace-theme-btn"),
  signoutBtn: document.getElementById("signout-btn"),
  newSongBtn: document.getElementById("new-song-btn"),
  bulkImportBtn: document.getElementById("bulk-import-btn"),
  libraryCountLabel: document.getElementById("library-count-label"),
  liveConnectionPill: document.getElementById("live-connection-pill"),

  searchInput: document.getElementById("search-input"),
  libraryMatchMeta: document.getElementById("library-match-meta"),
  songList: document.getElementById("song-list"),

  editorHeading: document.getElementById("editor-heading"),
  editorSubheading: document.getElementById("editor-subheading"),
  dirtyIndicator: document.getElementById("dirty-indicator"),
  deleteSongBtn: document.getElementById("delete-song-btn"),
  titleInput: document.getElementById("song-title-input"),
  authorInput: document.getElementById("song-author-input"),
  duplicateBanner: document.getElementById("duplicate-banner"),
  lyricsInput: document.getElementById("song-lyrics-input"),
  saveHint: document.getElementById("save-hint"),
  resetEditorBtn: document.getElementById("reset-editor-btn"),
  publishBtn: document.getElementById("publish-btn"),

  slideCountPill: document.getElementById("slide-count-pill"),
  previewStrip: document.getElementById("preview-strip"),
  slidesPreviewList: document.getElementById("slides-preview-list"),

  modalRelabel: document.getElementById("modal-relabel"),
  presetGrid: document.getElementById("preset-grid"),
  customLabelInput: document.getElementById("custom-label-input"),
  relabelCancelBtn: document.getElementById("relabel-cancel-btn"),
  relabelApplyBtn: document.getElementById("relabel-apply-btn"),

  modalDelete: document.getElementById("modal-delete"),
  deleteModalDesc: document.getElementById("delete-modal-desc"),
  deleteCancelBtn: document.getElementById("delete-cancel-btn"),
  deleteConfirmBtn: document.getElementById("delete-confirm-btn"),

  modalBulk: document.getElementById("modal-bulk"),
  bulkDefaultMood: document.getElementById("bulk-default-mood"),
  bulkDefaultLang: document.getElementById("bulk-default-lang"),
  bulkTextarea: document.getElementById("bulk-textarea"),
  bulkPreviewCount: document.getElementById("bulk-preview-count"),
  bulkCancelBtn: document.getElementById("bulk-cancel-btn"),
  bulkPublishBtn: document.getElementById("bulk-publish-btn"),

  toast: document.getElementById("toast")
};

// ---------- THEME ----------
function initTheme() {
  const saved = localStorage.getItem("stanza_admin_theme") || "light";
  document.documentElement.setAttribute("data-theme", saved);
}

function toggleTheme() {
  const current = document.documentElement.getAttribute("data-theme") === "dark" ? "dark" : "light";
  const next = current === "dark" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", next);
  localStorage.setItem("stanza_admin_theme", next);
}

initTheme();
els.loginThemeBtn.addEventListener("click", toggleTheme);
els.workspaceThemeBtn.addEventListener("click", toggleTheme);

// ---------- TOAST ----------
let toastTimer = null;
function showToast(message) {
  els.toast.textContent = message;
  els.toast.hidden = false;
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    els.toast.hidden = true;
  }, 3400);
}

// ---------- VIEW SWITCHER ----------
function showView(name) {
  Object.entries(views).forEach(([key, section]) => {
    section.hidden = key !== name;
  });
}

// ---------- UUID ----------
function generateSongId() {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

// ---------- DUPLICATE DETECTION ----------
function findDuplicateSong(title, mood, language, excludeSongId = null) {
  const cleanTitle = normalizeText(title);
  if (!cleanTitle || !mood || !language) return null;
  const key = buildDuplicateKey(cleanTitle, mood, language);
  const existingId = state.duplicateKeyIndex.get(key);
  if (!existingId || (excludeSongId && existingId === excludeSongId)) {
    return null;
  }
  return state.songs.find((s) => s.id === existingId) || { id: existingId, title: cleanTitle };
}

// ---------- ADMIN ROLE CHECK ----------
async function checkIsAdmin(uid) {
  const adminRef = doc(db, COLLECTION_ADMINS, uid);
  try {
    const snap = await getDocFromServer(adminRef);
    return snap.exists();
  } catch {
    const fallback = await getDoc(adminRef);
    return fallback.exists();
  }
}

// ---------- AUTH FLOW ----------
onAuthStateChanged(auth, async (user) => {
  if (state.unsubscribeSongs) {
    state.unsubscribeSongs();
    state.unsubscribeSongs = null;
  }

  state.user = user;
  state.isAdmin = false;

  if (!user) {
    showView("login");
    return;
  }

  showView("loading");
  try {
    const allowed = await checkIsAdmin(user.uid);
    state.isAdmin = allowed;

    if (!allowed) {
      els.pendingEmail.textContent = user.email || user.uid;
      els.pendingUid.textContent = user.uid;
      showView("pendingRole");
      return;
    }

    els.workspaceAdminEmail.textContent = user.email || "Admin";
    showView("workspace");
    startRealtimeSongsListener();
    if (!state.editingSongId && !state.rawLyrics && !state.title) {
      loadNewSongDraft();
    } else {
      syncEditorUi();
    }
  } catch (err) {
    els.pendingEmail.textContent = user.email || user.uid;
    els.pendingUid.textContent = user.uid;
    showView("pendingRole");
    showToast(err?.message || "Could not verify admin role.");
  }
});

els.loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const email = els.loginEmail.value.trim();
  const password = els.loginPassword.value;

  if (!email || !password) {
    els.loginError.textContent = "Enter both your admin email and password.";
    els.loginError.hidden = false;
    return;
  }

  els.loginError.hidden = true;
  els.loginSubmitBtn.disabled = true;
  els.loginSubmitBtn.textContent = "Signing in...";

  try {
    await signInWithEmailAndPassword(auth, email, password);
    els.loginPassword.value = "";
  } catch (err) {
    const code = err?.code || "";
    if (code === "auth/invalid-credential" || code === "auth/wrong-password") {
      els.loginError.textContent = "Email or password is incorrect.";
    } else if (code === "auth/user-not-found") {
      els.loginError.textContent = "No account found for that email.";
    } else if (code === "auth/network-request-failed") {
      els.loginError.textContent = "No internet connection. Check your network and try again.";
    } else {
      els.loginError.textContent = err?.message || "Sign-in failed. Try again.";
    }
    els.loginError.hidden = false;
  } finally {
    els.loginSubmitBtn.disabled = false;
    els.loginSubmitBtn.textContent = "Sign In as Admin";
  }
});

els.copyUidBtn.addEventListener("click", async () => {
  if (!state.user?.uid) return;
  await navigator.clipboard.writeText(state.user.uid);
  els.copyUidBtn.textContent = "Copied";
  setTimeout(() => {
    els.copyUidBtn.textContent = "Copy UID";
  }, 1800);
});

els.recheckRoleBtn.addEventListener("click", async () => {
  if (!state.user) return;
  els.recheckRoleBtn.disabled = true;
  els.recheckRoleBtn.textContent = "Checking...";
  try {
    const allowed = await checkIsAdmin(state.user.uid);
    if (allowed) {
      state.isAdmin = true;
      els.workspaceAdminEmail.textContent = state.user.email || "Admin";
      showView("workspace");
      startRealtimeSongsListener();
      loadNewSongDraft();
      showToast("Admin access verified.");
    } else {
      showToast("Still not found in admins/" + state.user.uid);
    }
  } finally {
    els.recheckRoleBtn.disabled = false;
    els.recheckRoleBtn.textContent = "Re-check Admin Access";
  }
});

async function handleSignOut() {
  if (state.isDirty && !window.confirm("Discard unsaved song edits and sign out?")) {
    return;
  }
  await signOut(auth);
}

els.pendingSignoutBtn.addEventListener("click", handleSignOut);
els.signoutBtn.addEventListener("click", handleSignOut);

// ---------- REALTIME FIRESTORE LISTENER ----------
function startRealtimeSongsListener() {
  if (state.unsubscribeSongs) state.unsubscribeSongs();

  const songsCol = collection(db, COLLECTION_SONGS);
  state.unsubscribeSongs = onSnapshot(
    songsCol,
    (snapshot) => {
      const activeSongs = [];
      const dupIndex = new Map();

      snapshot.forEach((docSnap) => {
        const data = docSnap.data();
        if (!data || data.isDeleted === true || !data.title) return;

        const rawSlides = Array.isArray(data.slides) ? data.slides : [];
        const slides = rawSlides
          .map((s, idx) => ({
            id: typeof s?.id === "string" && s.id ? s.id : `slide_${idx}`,
            label: typeof s?.label === "string" && s.label ? s.label : `Verse ${idx + 1}`,
            lines: typeof s?.lines === "string" ? s.lines : ""
          }))
          .filter((s) => s.lines.trim().length > 0);

        const title = normalizeText(data.title);
        const author = normalizeText(data.author || "");
        const mood = String(data.mood || "JOYFUL").toUpperCase() === "SOLEMN" ? "SOLEMN" : "JOYFUL";
        const rawLang = String(data.language || "ENGLISH").toUpperCase();
        // Legacy Taglish songs are treated as Tagalog (matches the Android app)
        const language = rawLang === "TAGALOG" || rawLang === "TAGLISH" ? "TAGALOG" : "ENGLISH";

        const serverTs = data.serverUpdatedAt?.toMillis?.() || data.updatedAt || 0;
        const firstLine = (slides[0]?.lines || "")
          .split("\n")
          .map((l) => l.trim())
          .find((l) => l.length > 0) || "No lyrics";

        const normalizedTitle = title.toLowerCase();
        const normalizedAuthor = author.toLowerCase();
        const dupKey = buildDuplicateKey(title, mood, language);
        if (!dupIndex.has(dupKey)) {
          dupIndex.set(dupKey, docSnap.id);
        }

        activeSongs.push({
          id: docSnap.id,
          title,
          author,
          normalizedTitle,
          normalizedAuthor,
          searchText: buildSearchText(title, author, slides),
          previewLine: firstLine,
          mood,
          language,
          slides,
          updatedAt: Number(data.updatedAt || serverTs || 0),
          serverUpdatedAt: serverTs
        });
      });

      activeSongs.sort((a, b) => a.title.localeCompare(b.title, undefined, { sensitivity: "base" }));
      state.songs = activeSongs;
      state.duplicateKeyIndex = dupIndex;

      els.liveConnectionPill.textContent = "Live Firestore";
      els.liveConnectionPill.className = "pill pill-ready";
      els.libraryCountLabel.textContent = `${activeSongs.length} published ${activeSongs.length === 1 ? "song" : "songs"}`;

      renderLibraryList(true);
      updateFooterHintAndPreview();
      if (!els.modalBulk.hidden) {
        refreshBulkPreview();
      }
    },
    (err) => {
      els.liveConnectionPill.textContent = "Sync Error";
      els.liveConnectionPill.className = "pill pill-danger";
      showToast(err?.message || "Could not read songs collection.");
    }
  );
}

// ---------- LIBRARY LIST, 1-LETTER INSTANT SEARCH & INCREMENTAL PAGINATION ----------
function languageMatchesFilter(songLang, filter) {
  return filter === "ALL" || songLang === filter;
}

function formatLanguageDisplay(lang) {
  return lang === "TAGALOG" ? "Tagalog" : "English";
}

function formatMoodDisplay(mood) {
  return mood === "SOLEMN" ? "Solemn" : "Joyful";
}

function createSongRowElement(song) {
  const btn = document.createElement("button");
  btn.type = "button";
  btn.className = "song-row" + (song.id === state.editingSongId ? " selected" : "");
  btn.dataset.songId = song.id;
  btn.setAttribute("role", "listitem");

  const top = document.createElement("div");
  top.className = "song-row-top";

  const titleEl = document.createElement("span");
  titleEl.className = "song-row-title";
  titleEl.textContent = song.title;
  top.appendChild(titleEl);

  const slideCountEl = document.createElement("span");
  slideCountEl.style.fontFamily = "var(--font-mono)";
  slideCountEl.style.fontSize = "11px";
  slideCountEl.style.color = "var(--ink-muted)";
  slideCountEl.textContent = `${song.slides.length}s`;
  top.appendChild(slideCountEl);

  const previewEl = document.createElement("div");
  previewEl.className = "song-row-preview";
  previewEl.textContent = song.author ? `${song.author} · ${song.previewLine}` : song.previewLine;

  const meta = document.createElement("div");
  meta.className = "song-row-meta";

  const tags = document.createElement("div");
  tags.className = "song-row-tags";

  const moodPill = document.createElement("span");
  moodPill.className = `pill ${song.mood === "JOYFUL" ? "pill-joyful" : "pill-solemn"}`;
  moodPill.textContent = formatMoodDisplay(song.mood);

  const langPill = document.createElement("span");
  langPill.className = "pill pill-neutral";
  langPill.textContent = formatLanguageDisplay(song.language);

  tags.appendChild(moodPill);
  tags.appendChild(langPill);
  meta.appendChild(tags);

  btn.appendChild(top);
  btn.appendChild(previewEl);
  btn.appendChild(meta);

  btn.addEventListener("click", () => selectSongForEditing(song));
  return btn;
}

function appendNextLibraryPage() {
  const existingMoreBtn = els.songList.querySelector(".load-more-btn");
  if (existingMoreBtn) existingMoreBtn.remove();

  const total = state.filteredSongs.length;
  if (state.renderedCount >= total) return;

  const nextEnd = Math.min(state.renderedCount + LIBRARY_PAGE_SIZE, total);
  const fragment = document.createDocumentFragment();
  for (let i = state.renderedCount; i < nextEnd; i++) {
    fragment.appendChild(createSongRowElement(state.filteredSongs[i]));
  }
  state.renderedCount = nextEnd;

  if (state.renderedCount < total) {
    const moreBtn = document.createElement("button");
    moreBtn.type = "button";
    moreBtn.className = "btn btn-ghost load-more-btn";
    moreBtn.textContent = `Showing ${state.renderedCount} of ${total} · Load more`;
    moreBtn.addEventListener("click", appendNextLibraryPage);
    fragment.appendChild(moreBtn);
  }

  els.songList.appendChild(fragment);
}

function renderLibraryList(preserveScroll = false) {
  const query = normalizeText(state.searchQuery).toLowerCase();
  const isFiltered =
    query.length > 0 ||
    state.moodFilter !== "ALL" ||
    state.langFilter !== "ALL";

  // Instant 1-letter & multi-word search using precomputed lowercase fields
  const matched = state.songs.filter((song) => {
    if (state.moodFilter !== "ALL" && song.mood !== state.moodFilter) return false;
    if (!languageMatchesFilter(song.language, state.langFilter)) return false;
    if (!query) return true;
    return song.searchText.includes(query);
  });

  if (query) {
    matched.sort((a, b) => {
      const rank = (s) => {
        if (s.normalizedTitle.startsWith(query)) return 0;
        if (s.normalizedTitle.includes(query)) return 1;
        if (s.normalizedAuthor.includes(query)) return 2;
        return 3;
      };
      const rDiff = rank(a) - rank(b);
      return rDiff !== 0 ? rDiff : a.title.localeCompare(b.title, undefined, { sensitivity: "base" });
    });
  }

  state.filteredSongs = matched;
  state.renderedCount = 0;

  if (isFiltered && state.songs.length > 0) {
    els.libraryMatchMeta.textContent = `${matched.length} of ${state.songs.length} songs match`;
    els.libraryMatchMeta.hidden = false;
  } else {
    els.libraryMatchMeta.hidden = true;
  }

  const prevScrollTop = preserveScroll ? els.songList.scrollTop : 0;
  els.songList.innerHTML = "";

  if (matched.length === 0) {
    const empty = document.createElement("div");
    empty.className = "empty-list-state";
    empty.textContent = state.songs.length === 0
      ? "No published songs in Firestore yet. Create and publish your first song in the editor."
      : "No published songs match your current search or filters.";
    els.songList.appendChild(empty);
    return;
  }

  appendNextLibraryPage();
  if (preserveScroll) {
    els.songList.scrollTop = prevScrollTop;
  } else {
    els.songList.scrollTop = 0;
  }
}

// Auto-paginate when scrolling near the bottom of #song-list
els.songList.addEventListener("scroll", () => {
  if (state.renderedCount >= state.filteredSongs.length) return;
  const remainingPx = els.songList.scrollHeight - els.songList.scrollTop - els.songList.clientHeight;
  if (remainingPx < 220) {
    appendNextLibraryPage();
  }
});

// Zero-debounce 1-letter live search
els.searchInput.addEventListener("input", () => {
  state.searchQuery = els.searchInput.value;
  renderLibraryList(false);
});

document.querySelectorAll("[data-mood-filter]").forEach((chip) => {
  chip.addEventListener("click", () => {
    state.moodFilter = chip.getAttribute("data-mood-filter");
    document.querySelectorAll("[data-mood-filter]").forEach((c) => {
      c.classList.toggle("active", c === chip);
    });
    renderLibraryList(false);
  });
});

document.querySelectorAll("[data-lang-filter]").forEach((chip) => {
  chip.addEventListener("click", () => {
    state.langFilter = chip.getAttribute("data-lang-filter");
    document.querySelectorAll("[data-lang-filter]").forEach((c) => {
      c.classList.toggle("active", c === chip);
    });
    renderLibraryList(false);
  });
});

// ---------- EDITOR STATE & LIVE PREVIEW ----------
function updateSelectedRowHighlight() {
  els.songList.querySelectorAll(".song-row").forEach((row) => {
    row.classList.toggle("selected", row.dataset.songId === state.editingSongId);
  });
}

function loadNewSongDraft() {
  state.editingSongId = null;
  state.title = "";
  state.author = "";
  state.mood = "JOYFUL";
  state.language = "TAGALOG";
  state.rawLyrics = "";
  state.labelOverrides = {};
  state.attemptedSubmit = false;
  state.isDirty = false;
  recomputeSlides();
  syncEditorUi();
  updateSelectedRowHighlight();
  els.titleInput.focus();
}

function selectSongForEditing(song) {
  if (state.isDirty && song.id !== state.editingSongId) {
    if (!window.confirm("Discard your unsaved changes to the current song?")) {
      return;
    }
  }
  state.editingSongId = song.id;
  state.title = song.title;
  state.author = song.author || "";
  state.mood = song.mood;
  state.language = song.language;
  state.rawLyrics = slidesToEditableText(song.slides);
  state.labelOverrides = {};
  state.attemptedSubmit = false;
  state.isDirty = false;
  recomputeSlides();
  syncEditorUi();
  updateSelectedRowHighlight();
}

function recomputeSlides() {
  state.parsedSlides = parsePastedLyrics(state.rawLyrics, state.labelOverrides);
}

function syncEditorUi() {
  const isEditing = Boolean(state.editingSongId);
  els.editorHeading.textContent = isEditing ? "Edit Published Song" : "New Published Song";
  els.editorSubheading.textContent = isEditing
    ? `Document ID: ${state.editingSongId}`
    : "Pushes straight to the shared Firestore songbook";

  els.deleteSongBtn.hidden = !isEditing;
  els.dirtyIndicator.hidden = !state.isDirty;

  if (els.titleInput.value !== state.title) {
    els.titleInput.value = state.title;
  }
  if (els.authorInput.value !== state.author) {
    els.authorInput.value = state.author;
  }
  if (els.lyricsInput.value !== state.rawLyrics) {
    els.lyricsInput.value = state.rawLyrics;
  }

  document.querySelectorAll("[data-mood-select]").forEach((btn) => {
    const val = btn.getAttribute("data-mood-select");
    btn.classList.remove("active-joyful", "active-solemn");
    if (val === state.mood) {
      btn.classList.add(val === "JOYFUL" ? "active-joyful" : "active-solemn");
    }
  });

  document.querySelectorAll("[data-lang-select]").forEach((btn) => {
    const val = btn.getAttribute("data-lang-select");
    btn.classList.toggle("active", val === state.language);
  });

  els.resetEditorBtn.textContent = isEditing ? "Revert" : "Clear";
  els.publishBtn.textContent = state.isSaving
    ? "Publishing..."
    : isEditing
      ? "Publish Changes"
      : "Publish Song";
  els.publishBtn.disabled = state.isSaving;

  updateFooterHintAndPreview();
}

function updateFooterHintAndPreview() {
  const cleanTitle = normalizeText(state.title);
  const titleMissing = cleanTitle.length === 0;
  const lyricsMissing = state.parsedSlides.length === 0;
  const duplicateMatch = findDuplicateSong(
    cleanTitle,
    state.mood,
    state.language,
    state.editingSongId
  );
  const isDuplicate = Boolean(duplicateMatch);
  const canSave = !titleMissing && !lyricsMissing && !isDuplicate && Boolean(state.mood) && Boolean(state.language);

  if (isDuplicate) {
    els.duplicateBanner.textContent =
      `"${cleanTitle}" already exists as ${formatMoodDisplay(state.mood)} · ${formatLanguageDisplay(state.language)}. Change mood or language if this is a different version.`;
    els.duplicateBanner.hidden = false;
  } else {
    els.duplicateBanner.hidden = true;
  }

  const slideWord = state.parsedSlides.length === 1 ? "slide" : "slides";
  let hintText;
  if (titleMissing) {
    hintText = "Enter a song title";
  } else if (isDuplicate) {
    hintText = `Duplicate in ${formatMoodDisplay(state.mood)} · ${formatLanguageDisplay(state.language)}`;
  } else if (lyricsMissing) {
    hintText = "Paste or type the song lyrics";
  } else {
    hintText = `${state.parsedSlides.length} ${slideWord}`;
  }

  els.saveHint.textContent = hintText;
  els.saveHint.classList.toggle("is-error", isDuplicate || (state.attemptedSubmit && !canSave));
  els.dirtyIndicator.hidden = !state.isDirty;

  // Slide Deck Preview
  els.slideCountPill.textContent = `${state.parsedSlides.length} ${slideWord}`;
  els.previewStrip.innerHTML = "";
  els.slidesPreviewList.innerHTML = "";

  if (state.parsedSlides.length === 0) {
    els.previewStrip.hidden = true;
    const empty = document.createElement("div");
    empty.className = "preview-empty";
    empty.textContent =
      "Slides preview appears here automatically as you type or paste lyrics. Separate slides with a blank line, and use tags like [Verse 1], [Chorus], or Koro: to label sections.";
    els.slidesPreviewList.appendChild(empty);
    return;
  }

  els.previewStrip.hidden = false;

  state.parsedSlides.forEach((slide, idx) => {
    const chip = document.createElement("button");
    chip.type = "button";
    chip.className = "strip-chip";
    chip.textContent = `${idx + 1}. ${slide.label}`;
    chip.addEventListener("click", () => {
      const cardEl = document.getElementById(`preview-slide-card-${idx}`);
      cardEl?.scrollIntoView({ behavior: "smooth", block: "nearest" });
    });
    els.previewStrip.appendChild(chip);

    const card = document.createElement("article");
    card.className = "slide-card";
    card.id = `preview-slide-card-${idx}`;
    card.style.animationDelay = `${Math.min(idx * 35, 210)}ms`;

    const header = document.createElement("div");
    header.className = "slide-card-header";

    const labelBtn = document.createElement("button");
    labelBtn.type = "button";
    labelBtn.className = "slide-label-btn";
    labelBtn.title = "Click to change section label";
    labelBtn.textContent = slide.label;
    labelBtn.addEventListener("click", () => openRelabelModal(idx));

    const num = document.createElement("span");
    num.className = "slide-index-num";
    num.textContent = `Slide ${idx + 1} of ${state.parsedSlides.length}`;

    header.appendChild(labelBtn);
    header.appendChild(num);

    const lines = document.createElement("p");
    lines.className = "slide-lines";
    lines.textContent = slide.lines;

    card.appendChild(header);
    card.appendChild(lines);
    els.slidesPreviewList.appendChild(card);
  });
}

// Editor input events
els.titleInput.addEventListener("input", () => {
  state.title = els.titleInput.value;
  state.isDirty = true;
  updateFooterHintAndPreview();
});

els.authorInput.addEventListener("input", () => {
  state.author = els.authorInput.value;
  state.isDirty = true;
  updateFooterHintAndPreview();
});

els.lyricsInput.addEventListener("input", () => {
  state.rawLyrics = els.lyricsInput.value;
  state.isDirty = true;
  recomputeSlides();
  updateFooterHintAndPreview();
});

document.querySelectorAll("[data-mood-select]").forEach((btn) => {
  btn.addEventListener("click", () => {
    state.mood = btn.getAttribute("data-mood-select");
    state.isDirty = true;
    syncEditorUi();
  });
});

document.querySelectorAll("[data-lang-select]").forEach((btn) => {
  btn.addEventListener("click", () => {
    state.language = btn.getAttribute("data-lang-select");
    state.isDirty = true;
    syncEditorUi();
  });
});

// Insert section tag at cursor in lyrics textarea
document.querySelectorAll("[data-insert-tag]").forEach((btn) => {
  btn.addEventListener("click", () => {
    const tag = btn.getAttribute("data-insert-tag");
    const ta = els.lyricsInput;
    const start = ta.selectionStart ?? ta.value.length;
    const end = ta.selectionEnd ?? ta.value.length;
    const before = ta.value.slice(0, start);
    const after = ta.value.slice(end);
    const prefix = before.length > 0 && !before.endsWith("\n\n")
      ? (before.endsWith("\n") ? "\n" : "\n\n")
      : "";
    const insertion = `${prefix}${tag}\n`;
    ta.value = before + insertion + after;
    const caret = (before + insertion).length;
    ta.focus();
    ta.setSelectionRange(caret, caret);

    state.rawLyrics = ta.value;
    state.isDirty = true;
    recomputeSlides();
    updateFooterHintAndPreview();
  });
});

els.newSongBtn.addEventListener("click", () => {
  if (state.isDirty && !window.confirm("Discard unsaved song changes and start a new song?")) {
    return;
  }
  loadNewSongDraft();
});

els.resetEditorBtn.addEventListener("click", () => {
  if (state.editingSongId) {
    const existing = state.songs.find((s) => s.id === state.editingSongId);
    if (existing) {
      state.isDirty = false;
      selectSongForEditing(existing);
      return;
    }
  }
  loadNewSongDraft();
});

// ---------- PUBLISH & SOFT DELETE (STRICTLY MATCHES firestore.rules) ----------
function buildFirestoreSongPayload({ title, author, language, mood, slides, isDeleted }) {
  const cleanAuthor = normalizeText(author).slice(0, 160);
  const payload = {
    title: normalizeText(title).slice(0, 200),
    language,
    mood,
    creatorUid: state.user.uid,
    updatedAt: Math.trunc(Date.now()),
    serverUpdatedAt: serverTimestamp(),
    isDeleted: Boolean(isDeleted),
    slides: slides.map((slide, idx) => ({
      id: slide.id || `slide_${idx}`,
      label: slide.label,
      lines: slide.lines
    }))
  };
  if (cleanAuthor.length > 0) {
    payload.author = cleanAuthor;
  }
  return payload;
}

async function publishCurrentSong() {
  if (!state.user || !state.isAdmin || state.isSaving) return;

  const trimmedTitle = normalizeText(state.title);
  const duplicateMatch = findDuplicateSong(
    trimmedTitle,
    state.mood,
    state.language,
    state.editingSongId
  );

  if (!trimmedTitle || state.parsedSlides.length === 0 || duplicateMatch) {
    state.attemptedSubmit = true;
    updateFooterHintAndPreview();
    if (duplicateMatch) {
      showToast(`"${trimmedTitle}" already exists in ${formatMoodDisplay(state.mood)} · ${formatLanguageDisplay(state.language)}.`);
    }
    return;
  }
  if (state.parsedSlides.length > 200) {
    showToast("Songs can have at most 200 slides.");
    return;
  }

  state.isSaving = true;
  syncEditorUi();

  const wasNew = !state.editingSongId;
  const songId = state.editingSongId || generateSongId();
  const payload = buildFirestoreSongPayload({
    title: trimmedTitle,
    author: state.author,
    language: state.language,
    mood: state.mood,
    slides: state.parsedSlides,
    isDeleted: false
  });

  try {
    await setDoc(doc(db, COLLECTION_SONGS, songId), payload);
    state.editingSongId = songId;
    state.isDirty = false;
    state.attemptedSubmit = false;
    showToast(
      wasNew
        ? `"${trimmedTitle}" published to all Stanza devices.`
        : `"${trimmedTitle}" updated across all Stanza devices.`
    );
  } catch (err) {
    showToast(err?.message || "Failed to publish song. Ensure updated firestore.rules are deployed.");
  } finally {
    state.isSaving = false;
    syncEditorUi();
  }
}

els.publishBtn.addEventListener("click", publishCurrentSong);

// Soft delete modal (`isDeleted: true` so every phone removes it on delta sync)
els.deleteSongBtn.addEventListener("click", () => {
  if (!state.editingSongId) return;
  const currentTitle = normalizeText(state.title) || "this song";
  els.deleteModalDesc.textContent =
    `"${currentTitle}" will be marked removed in Firestore and automatically hidden on every Stanza phone on its next sync.`;
  els.modalDelete.hidden = false;
});

els.deleteCancelBtn.addEventListener("click", () => {
  els.modalDelete.hidden = true;
});

els.deleteConfirmBtn.addEventListener("click", async () => {
  if (!state.editingSongId || !state.user || !state.isAdmin) return;
  const existing = state.songs.find((s) => s.id === state.editingSongId);
  const titleToKeep = normalizeText(existing?.title || state.title || "Removed Song").slice(0, 200);
  const slidesToKeep = existing?.slides || state.parsedSlides;

  els.deleteConfirmBtn.disabled = true;
  els.deleteConfirmBtn.textContent = "Removing...";

  try {
    const payload = buildFirestoreSongPayload({
      title: titleToKeep,
      author: existing?.author || state.author,
      language: existing?.language || state.language,
      mood: existing?.mood || state.mood,
      slides: slidesToKeep,
      isDeleted: true
    });
    await setDoc(doc(db, COLLECTION_SONGS, state.editingSongId), payload);
    els.modalDelete.hidden = true;
    showToast(`"${titleToKeep}" removed from the published songbook.`);
    loadNewSongDraft();
  } catch (err) {
    showToast(err?.message || "Could not remove song.");
  } finally {
    els.deleteConfirmBtn.disabled = false;
    els.deleteConfirmBtn.textContent = "Remove for Everyone";
  }
});

// ---------- SLIDE RELABEL MODAL ----------
function openRelabelModal(slideIndex) {
  const slide = state.parsedSlides[slideIndex];
  if (!slide) return;
  state.relabelSlideIndex = slideIndex;
  els.customLabelInput.value = slide.label;

  els.presetGrid.innerHTML = "";
  SECTION_PRESETS.forEach((preset) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "preset-btn" + (preset.toLowerCase() === slide.label.toLowerCase() ? " active" : "");
    btn.textContent = preset;
    btn.addEventListener("click", () => {
      applySlideLabel(preset);
    });
    els.presetGrid.appendChild(btn);
  });

  els.modalRelabel.hidden = false;
  els.customLabelInput.focus();
  els.customLabelInput.select();
}

function applySlideLabel(newLabel) {
  const cleaned = String(newLabel || "").trim();
  if (!cleaned || state.relabelSlideIndex === null) return;
  state.labelOverrides = {
    ...state.labelOverrides,
    [state.relabelSlideIndex]: cleaned
  };
  state.isDirty = true;
  els.modalRelabel.hidden = true;
  state.relabelSlideIndex = null;
  recomputeSlides();
  updateFooterHintAndPreview();
}

els.relabelCancelBtn.addEventListener("click", () => {
  els.modalRelabel.hidden = true;
  state.relabelSlideIndex = null;
});

els.relabelApplyBtn.addEventListener("click", () => {
  applySlideLabel(els.customLabelInput.value);
});

els.customLabelInput.addEventListener("keydown", (e) => {
  if (e.key === "Enter") {
    e.preventDefault();
    applySlideLabel(els.customLabelInput.value);
  }
});

// ---------- BULK PASTE SONGS MODAL (WITH DUPLICATE & AUTHOR SUPPORT) ----------
function parseBulkSongsInput(rawBatch, defaultMood, defaultLang) {
  const chunks = String(rawBatch || "")
    .replace(/\r\n/g, "\n")
    .split(/^\s*===+\s*$/m)
    .map((c) => c.trim())
    .filter((c) => c.length > 0);

  const validSongs = [];
  const seenBatchKeys = new Set();
  let skippedDuplicates = 0;

  for (const chunk of chunks) {
    const lines = chunk.split("\n");
    const headerLine = (lines[0] || "").trim();
    const bodyText = lines.slice(1).join("\n").trim();
    if (!headerLine || !bodyText) continue;

    const parts = headerLine.split("|").map((p) => normalizeText(p)).filter(Boolean);
    const title = (parts[0] || "").slice(0, 200);
    if (!title) continue;

    let mood = defaultMood;
    let language = defaultLang;
    let author = "";

    for (const token of parts.slice(1)) {
      const upper = token.toUpperCase();
      if (upper === "JOYFUL" || upper === "SOLEMN") {
        mood = upper;
      } else if (upper === "TAGALOG" || upper === "ENGLISH" || upper === "TAGLISH") {
        language = upper === "ENGLISH" ? "ENGLISH" : "TAGALOG";
      } else if (!author) {
        author = token.slice(0, 160);
      }
    }

    const slides = parsePastedLyrics(bodyText);
    if (slides.length === 0 || slides.length > 200) continue;

    const dupKey = buildDuplicateKey(title, mood, language);
    if (state.duplicateKeyIndex.has(dupKey) || seenBatchKeys.has(dupKey)) {
      skippedDuplicates += 1;
      continue;
    }

    seenBatchKeys.add(dupKey);
    validSongs.push({ title, author, mood, language, slides });
  }

  return { validSongs, skippedDuplicates };
}

function refreshBulkPreview() {
  const { validSongs, skippedDuplicates } = parseBulkSongsInput(
    els.bulkTextarea.value,
    els.bulkDefaultMood.value,
    els.bulkDefaultLang.value
  );
  const dupSuffix = skippedDuplicates > 0
    ? ` · ${skippedDuplicates} ${skippedDuplicates === 1 ? "duplicate" : "duplicates"} skipped`
    : "";
  els.bulkPreviewCount.textContent =
    `${validSongs.length} valid ${validSongs.length === 1 ? "song" : "songs"} ready to publish${dupSuffix}`;
  els.bulkPublishBtn.disabled = validSongs.length === 0;
  return validSongs;
}

els.bulkImportBtn.addEventListener("click", () => {
  refreshBulkPreview();
  els.modalBulk.hidden = false;
  els.bulkTextarea.focus();
});

els.bulkCancelBtn.addEventListener("click", () => {
  els.modalBulk.hidden = true;
});

els.bulkTextarea.addEventListener("input", refreshBulkPreview);
els.bulkDefaultMood.addEventListener("change", refreshBulkPreview);
els.bulkDefaultLang.addEventListener("change", refreshBulkPreview);

els.bulkPublishBtn.addEventListener("click", async () => {
  if (!state.user || !state.isAdmin) return;
  const songsToPublish = refreshBulkPreview();
  if (songsToPublish.length === 0) return;

  els.bulkPublishBtn.disabled = true;
  els.bulkPublishBtn.textContent = "Publishing...";

  try {
    // Firestore writeBatch supports up to 500 writes per batch; chunk safely for large imports
    const CHUNK_SIZE = 450;
    for (let offset = 0; offset < songsToPublish.length; offset += CHUNK_SIZE) {
      const batch = writeBatch(db);
      const slice = songsToPublish.slice(offset, offset + CHUNK_SIZE);
      slice.forEach((song) => {
        const ref = doc(db, COLLECTION_SONGS, generateSongId());
        batch.set(
          ref,
          buildFirestoreSongPayload({
            title: song.title,
            author: song.author,
            language: song.language,
            mood: song.mood,
            slides: song.slides,
            isDeleted: false
          })
        );
      });
      await batch.commit();
    }
    els.bulkTextarea.value = "";
    els.modalBulk.hidden = true;
    showToast(`Published ${songsToPublish.length} ${songsToPublish.length === 1 ? "song" : "songs"} to Firestore.`);
  } catch (err) {
    showToast(err?.message || "Bulk publish failed. Ensure updated firestore.rules are deployed.");
  } finally {
    els.bulkPublishBtn.textContent = "Publish All";
    refreshBulkPreview();
  }
});

// ---------- KEYBOARD SHORTCUTS ----------
window.addEventListener("keydown", (event) => {
  if (views.workspace.hidden) return;

  // Escape closes any open modal
  if (event.key === "Escape") {
    els.modalRelabel.hidden = true;
    els.modalDelete.hidden = true;
    els.modalBulk.hidden = true;
    return;
  }

  // Ctrl+Enter / Cmd+Enter publishes current song
  if ((event.ctrlKey || event.metaKey) && event.key === "Enter") {
    if (!els.modalBulk.hidden || !els.modalDelete.hidden || !els.modalRelabel.hidden) return;
    event.preventDefault();
    publishCurrentSong();
    return;
  }

  // Alt+N starts a new song
  if (event.altKey && (event.key === "n" || event.key === "N")) {
    event.preventDefault();
    els.newSongBtn.click();
    return;
  }

  // "/" focuses library search when not typing in an input/textarea
  const activeTag = document.activeElement?.tagName;
  if (event.key === "/" && activeTag !== "INPUT" && activeTag !== "TEXTAREA" && activeTag !== "SELECT") {
    event.preventDefault();
    els.searchInput.focus();
  }
});
