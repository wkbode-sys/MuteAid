(() => {
  const { LANGUAGES, CONTEXTS, WORD_ICONS, UI_STRINGS, PACKS, GLOSSARY, translateWord, translatePhrase, findBridgeMatches, suggestTransliteration } = window.MuteAidData;
  const InstantTTS = window.MuteAidInstantTTS || null;
  const NeuralTTS = window.MuteAidNeuralTTS || null;

  const STORAGE_KEYS = {
    settings: 'muteaid_pwa_settings_v2',
    phrases: 'muteaid_pwa_phrases_v2',
    history: 'muteaid_pwa_history_v2',
    model: 'muteaid_pwa_model_v2',
    harvest: 'muteaid_pwa_harvest_v2'
  };

  function detectUrlLang() {
    try {
      const p = new URLSearchParams(window.location.search).get('lang');
      if (!p) return null;
      const norm = p.trim().toLowerCase().replace('_', '-');
      return LANGUAGES.some(l => l.code === norm) ? norm : null;
    } catch { return null; }
  }

  function detectDeviceLang() {
    const fromUrl = detectUrlLang();
    if (fromUrl) return fromUrl;
    const full = (navigator.language || 'en').toLowerCase().replace('_', '-');
    if (full === 'nl-be') return 'nl-be';
    const raw = full.slice(0, 2);
    return LANGUAGES.some(l => l.code === raw) ? raw : 'en';
  }

  function loadJson(key, fallback) {
    try {
      const s = localStorage.getItem(key);
      return s ? JSON.parse(s) : fallback;
    } catch { return fallback; }
  }

  function saveJson(key, val) {
    try { localStorage.setItem(key, JSON.stringify(val)); } catch {}
  }

  function uid() {
    return 'id_' + Date.now().toString(36) + '_' + Math.random().toString(36).slice(2, 7);
  }

  // IndexedDB for offline Message Banking (real-voice audio clips)
  const VoiceBankDB = {
    dbPromise: null,
    open() {
      if (!this.dbPromise) {
        this.dbPromise = new Promise((resolve, reject) => {
          const req = indexedDB.open('muteaid_voice_bank', 1);
          req.onupgradeneeded = () => {
            if (!req.result.objectStoreNames.contains('clips')) {
              req.result.createObjectStore('clips');
            }
          };
          req.onsuccess = () => resolve(req.result);
          req.onerror = () => reject(req.error);
        });
      }
      return this.dbPromise;
    },
    async put(id, blob) {
      const db = await this.open();
      return new Promise((res, rej) => {
        const tx = db.transaction('clips', 'readwrite');
        tx.objectStore('clips').put(blob, id);
        tx.oncomplete = () => res();
        tx.onerror = () => rej(tx.error);
      });
    },
    async get(id) {
      const db = await this.open();
      return new Promise((res, rej) => {
        const tx = db.transaction('clips', 'readonly');
        const r = tx.objectStore('clips').get(id);
        r.onsuccess = () => res(r.result || null);
        r.onerror = () => rej(r.error);
      });
    },
    async del(id) {
      const db = await this.open();
      return new Promise((res, rej) => {
        const tx = db.transaction('clips', 'readwrite');
        tx.objectStore('clips').delete(id);
        tx.oncomplete = () => res();
        tx.onerror = () => rej(tx.error);
      });
    }
  };

  const DEFAULT_PRONUNCIATIONS = [
    { id: 'pron_muteaid', written: 'MuteAid', spoken: 'Mute, Aid', slow: true, speedFactor: 0.78 },
    { id: 'pron_mute_aid', written: 'Mute aid', spoken: 'Mute, Aid', slow: true, speedFactor: 0.78 }
  ];

  // App State
  const urlLang = detectUrlLang();
  const initialLang = detectDeviceLang();
  const savedSettings = loadJson(STORAGE_KEYS.settings, {});
  if (urlLang) {
    savedSettings.spokenLang = urlLang;
    if (!savedSettings.bilingualBridge) savedSettings.homeLang = urlLang;
  }
  const state = {
    tab: 'speak',
    inputText: '',
    context: 'everyday',
    phraseLangFilter: 'ALL',
    phraseCatFilter: 'All',
    isSpeaking: false,
    recordingPhraseId: null,
    mediaRecorder: null,
    audioChunks: [],
    activeAudio: null,
    voices: [],
    parsedExport: null,
    importedFileName: '',
    selectedSender: '',
    stripPrivate: true,
    largeFlipped: false,
    largeContrast: 0,
    neuralStatus: null, // { lang, pct, text }
    settings: Object.assign({
      spokenLang: initialLang,
      homeLang: initialLang,
      bilingualBridge: false,
      translitBar: true,
      voiceStyle: 'normal', // normal | quiet | warm
      speechRate: 1.0,
      pitch: 1.0,
      speakMode: 'manual', // manual | word | punct
      autoClear: false,
      theme: 'dark', // dark | light | system
      largePrint: false,
      wordDividers: true,
      showIcons: true,
      tapSpeaks: true,
      attentionSound: 'chime',
      attentionFlash: true,
      voiceByLang: {},
      preferNeuralByLang: {},
      voiceEngineByLang: {}, // 'auto' | 'instant' | 'neural' | 'browser'
      armenianVariant: 'hy', // 'hy' (Eastern) | 'hyw' (Western)
      pronunciations: DEFAULT_PRONUNCIATIONS
    }, savedSettings),
    phrases: loadJson(STORAGE_KEYS.phrases, null),
    history: loadJson(STORAGE_KEYS.history, []),
    model: Object.assign({ freq: {}, bigrams: {}, custom: [] }, loadJson(STORAGE_KEYS.model, {})),
    harvest: loadJson(STORAGE_KEYS.harvest, [])
  };

  if (!state.phrases) {
    const pack = PACKS[initialLang] || PACKS.en;
    state.phrases = pack.phrases.map(p => ({ id: uid(), text: p.text, category: p.category, lang: initialLang, hasClip: false }));
    saveJson(STORAGE_KEYS.phrases, state.phrases);
  }

  function getLang(code) {
    return LANGUAGES.find(l => l.code === code) || LANGUAGES[0];
  }

  function isActiveLang(code) {
    return code === state.settings.spokenLang || (state.settings.bilingualBridge && code === state.settings.homeLang);
  }

  async function cleanLanguageData(langCode, preserveVoiceClips = true, removePhrases = true) {
    let removedVoice = false;
    if (NeuralTTS && NeuralTTS.isCached(langCode)) {
      await NeuralTTS.deleteCached(langCode);
      if (state.settings.voiceEngineByLang && state.settings.voiceEngineByLang[langCode] === 'neural') {
        delete state.settings.voiceEngineByLang[langCode];
        persistSettings();
      }
      removedVoice = true;
    }
    let removedPhrases = 0;
    if (removePhrases) {
      const before = state.phrases.length;
      state.phrases = state.phrases.filter(p => {
        if ((p.lang || 'en') !== langCode) return true;
        if (preserveVoiceClips && p.hasClip) return true;
        return false;
      });
      removedPhrases = before - state.phrases.length;
      if (removedPhrases > 0) persistPhrases();
    }
    return { removedVoice, removedPhrases };
  }

  async function cleanupUnusedLanguages(keepSet) {
    let voicesRemoved = 0;
    let phrasesRemoved = 0;
    for (const l of LANGUAGES) {
      if (keepSet.has(l.code)) continue;
      const res = await cleanLanguageData(l.code, true, true);
      if (res.removedVoice) voicesRemoved++;
      phrasesRemoved += res.removedPhrases;
    }
    return { voicesRemoved, phrasesRemoved };
  }

  function getUiLang() {
    return state.settings.bilingualBridge ? state.settings.homeLang : state.settings.spokenLang;
  }

  function ui() {
    return UI_STRINGS[getUiLang()] || UI_STRINGS.en;
  }

  function persistSettings() { saveJson(STORAGE_KEYS.settings, state.settings); }
  function persistPhrases() { saveJson(STORAGE_KEYS.phrases, state.phrases); }
  function persistHistory() { saveJson(STORAGE_KEYS.history, state.history); }
  function persistModel() { saveJson(STORAGE_KEYS.model, state.model); }
  function persistHarvest() { saveJson(STORAGE_KEYS.harvest, state.harvest); }

  let toastTimer = null;
  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 2600);
  }

  function applyThemeAndDirection() {
    const t = state.settings.theme;
    const isLight = t === 'light' || (t === 'system' && window.matchMedia('(prefers-color-scheme: light)').matches);
    document.body.classList.toggle('theme-light', isLight);
    document.body.classList.toggle('large-print', !!state.settings.largePrint);
    document.body.classList.toggle('no-dividers', !state.settings.wordDividers);
    const uiLangObj = getLang(getUiLang());
    document.documentElement.dir = uiLangObj.rtl ? 'rtl' : 'ltr';
    document.documentElement.lang = uiLangObj.code;
  }

  // --- Speech Synthesis (Apple iOS & Web) ---
  function loadVoices() {
    if (!('speechSynthesis' in window)) return;
    state.voices = window.speechSynthesis.getVoices() || [];
  }
  if ('speechSynthesis' in window) {
    loadVoices();
    window.speechSynthesis.onvoiceschanged = loadVoices;
  }

  const LOW_CLARITY_VOICE_RE = /\b(albert|bad news|bahh|bells|boing|bubbles|cellos|eddy|flo|fred|good news|grandma|grandpa|jester|junior|kathy|organ|ralph|reed|rocko|sandy|shelley|superstar|trinoids|whisper|wobble|zarvox)\b/i;
  const CRISP_APPLE_VOICE_RE = /\b(samantha|daniel|karen|moira|tessa|nicky|aaron|ellen|dena|arnaud|claire|xander|colette|fenna|maarten|thomas|am[eé]lie|audrey|aur[eé]lie|anna|petra|markus|helena|viktor|katja|conrad|luciana|alice|federica|milena|yuri|tingting|kyoko|yelda|dariush|dilara|farid)\b/i;

  function voiceMatchesLang(v, langCode) {
    const vl = (v.lang || '').toLowerCase().replace('_', '-');
    const vn = (v.name || '').toLowerCase();
    if (langCode === 'nl-be') {
      return vl === 'nl-be' || /flemish|vlaams|belgi|dena|arnaud|ellen/.test(vn);
    }
    if (langCode === 'nl') {
      if (vl === 'nl-be' || /flemish|vlaams|belgi|dena|arnaud|ellen/.test(vn)) return false;
      return vl === 'nl' || vl.startsWith('nl-');
    }
    if (vl === langCode || vl.startsWith(langCode + '-')) return true;
    if (langCode === 'fa' && (vl.startsWith('pes') || /persian|farsi/.test(vn))) return true;
    if (langCode === 'hy' && (vl.startsWith('arm') || /armenian/.test(vn))) return true;
    if (langCode === 'am' && /amharic/.test(vn)) return true;
    return false;
  }

  function missingVoiceHint(langCode) {
    if (langCode === 'nl-be') {
      return 'For an authentic Flemish (nl-BE) voice: on Windows/Mac open MuteAid in Microsoft Edge for Microsoft Dena & Arnaud (Dutch – Belgium), or on iPhone/iPad/Mac download "Ellen" under Settings → Accessibility → Spoken Content → Voices → Dutch (Belgium).';
    }
    if (langCode === 'hy') {
      return 'No Armenian browser voice is installed. Download the free Built-In Offline Armenian Neural Voice (~109 MB) right here in MuteAid — it runs 100% locally in your browser (Edge, Chrome, Safari) with zero accounts or servers!';
    }
    if (langCode === 'fa') {
      return 'No Persian (Farsi) browser voice is installed. Download the free Built-In Offline Persian Neural Voice (~109 MB) right here in MuteAid, or open MuteAid in Microsoft Edge for natural Persian voices (Dilara & Farid).';
    }
    if (langCode === 'am') {
      return 'No Amharic browser voice is installed. Download the free Built-In Offline Amharic Neural Voice (~109 MB) right here in MuteAid, or open MuteAid in Microsoft Edge for natural Amharic voices (Mekdes & Ameha).';
    }
    const langObj = getLang(langCode);
    return `No ${langObj.name} voice is installed in this browser yet. Check your device Accessibility → Spoken Content → Voices settings, try Microsoft Edge on desktop, or tap 🎙️ on any Saved Phrase to record your real voice.`;
  }

  function activeVoiceEngineFor(langCode) {
    const pref = (state.settings.voiceEngineByLang && state.settings.voiceEngineByLang[langCode]) || 'auto';
    const hasBrowser = !!pickVoiceForLang(langCode);
    const hasNeuralCached = !!(NeuralTTS && NeuralTTS.getModelInfo(langCode) && NeuralTTS.isCached(langCode));
    if (pref === 'neural' && hasNeuralCached) return 'neural';
    if (pref === 'instant' && InstantTTS) return 'instant';
    if (pref === 'browser' && hasBrowser) return 'browser';
    // Smart Auto: use crisp browser voice when available; otherwise use Instant Offline (eSpeak-NG, < 30 ms!)
    if (hasBrowser) return 'browser';
    if (InstantTTS) return 'instant';
    if (hasNeuralCached) return 'neural';
    return 'browser';
  }

  function shouldUseNeural(langCode) {
    return activeVoiceEngineFor(langCode) === 'neural';
  }

  function shouldUseInstant(langCode) {
    return activeVoiceEngineFor(langCode) === 'instant';
  }

  async function startNeuralDownload(langCode, autoSpeakPreview = true) {
    if (!NeuralTTS || !NeuralTTS.getModelInfo(langCode)) return;
    NeuralTTS.unlockAudio();
    try {
      await NeuralTTS.downloadModel(langCode, (st) => {
        state.neuralStatus = st.active ? { lang: langCode, pct: st.pct, text: st.text } : null;
        render();
        const modalProg = document.getElementById('sNeuralProg');
        if (modalProg) modalProg.textContent = st.active ? `${st.text} (${st.pct}%)` : (st.text || '');
      });
      if (!state.settings.voiceEngineByLang) state.settings.voiceEngineByLang = {};
      state.settings.voiceEngineByLang[langCode] = 'neural';
      persistSettings();
      showToast(`${getLang(langCode).name} HD neural voice is ready!`);
      render();
      if (autoSpeakPreview) {
        speakText((PACKS[langCode] || PACKS.en).preview, false);
      }
    } catch (err) {
      state.neuralStatus = null;
      showToast(`Neural download failed: ${err.message || err}`);
      render();
    }
  }

  function scoreVoice(v, bcp47) {
    const name = v.name || '';
    let score = 0;
    if (LOW_CLARITY_VOICE_RE.test(name)) score -= 120;
    if (/\b(premium|enhanced|siri|natural|neural)\b/i.test(name)) score += 50;
    if (CRISP_APPLE_VOICE_RE.test(name)) score += 30;
    if ((v.lang || '').toLowerCase() === bcp47.toLowerCase()) score += 15;
    if (v.localService) score += 5;
    return score;
  }

  function escapeRegex(s) {
    return String(s || '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  }

  function ensureBoundaryPunct(s) {
    const t = (s || '').trim();
    if (!t) return '';
    return /[.?!,;:؟。？！։።]$/.test(t) ? t : t + '.';
  }

  function isWordChar(ch) {
    return !!ch && /[\p{L}\p{N}]/u.test(ch);
  }

  function replaceWholeWord(text, target, replacement) {
    const re = new RegExp(escapeRegex(target), 'gi');
    return text.replace(re, (m, offset, full) => {
      const prev = offset > 0 ? full[offset - 1] : '';
      const next = offset + m.length < full.length ? full[offset + m.length] : '';
      return (!isWordChar(prev) && !isWordChar(next)) ? replacement : m;
    });
  }

  // Splits text into speech segments applying invisible pronunciation & slower-emphasis rules
  // without ever altering the visible spelling on screen.
  function buildSpeechSegments(text) {
    const rules = (state.settings.pronunciations || [])
      .filter(r => r && r.written && r.written.trim())
      .slice()
      .sort((a, b) => b.written.trim().length - a.written.trim().length);

    if (!rules.length) {
      return [{ text: ensureBoundaryPunct(text), rateFactor: 1.0, pauseBeforeMs: 0 }];
    }

    // Apply normal-speed text-only rules first, then split around slow/emphasized rules
    let working = String(text || '').trim();
    const slowRules = [];
    rules.forEach(r => {
      const spoken = (r.spoken && r.spoken.trim()) ? r.spoken.trim() : r.written.trim();
      if (r.slow) {
        slowRules.push({ written: r.written.trim(), spoken, speedFactor: r.speedFactor || 0.78 });
      } else {
        working = replaceWholeWord(working, r.written.trim(), spoken);
      }
    });

    if (!slowRules.length) {
      return [{ text: ensureBoundaryPunct(working), rateFactor: 1.0, pauseBeforeMs: 0 }];
    }

    const pattern = slowRules.map(r => escapeRegex(r.written)).join('|');
    const splitRe = new RegExp(`(${pattern})`, 'gi');
    const segments = [];
    let lastIdx = 0;
    let match;

    while ((match = splitRe.exec(working)) !== null) {
      const prev = match.index > 0 ? working[match.index - 1] : '';
      const next = match.index + match[0].length < working.length ? working[match.index + match[0].length] : '';
      if (isWordChar(prev) || isWordChar(next)) continue;

      const before = working.slice(lastIdx, match.index).trim();
      if (before && /[\p{L}\p{N}]/u.test(before)) {
        segments.push({ text: before, rateFactor: 1.0, pauseBeforeMs: 0 });
      }
      const matchedLower = match[1].toLowerCase();
      const rule = slowRules.find(r => r.written.toLowerCase() === matchedLower) || slowRules[0];
      // Split comma/pipe-separated pieces so each word finishes its final consonant (e.g., "t" in Mute, "d" in Aid)
      const parts = rule.spoken.split(/[,|]+/).map(p => p.trim()).filter(Boolean);
      parts.forEach((part, idx) => {
        segments.push({
          text: ensureBoundaryPunct(part),
          rateFactor: rule.speedFactor,
          pauseBeforeMs: idx === 0 ? (segments.length ? 55 : 0) : 45
        });
      });
      lastIdx = match.index + match[0].length;
    }

    const tail = working.slice(lastIdx).trim();
    if (tail && /[\p{L}\p{N}]/u.test(tail)) {
      segments.push({ text: ensureBoundaryPunct(tail), rateFactor: 1.0, pauseBeforeMs: 45 });
    }

    return segments.length ? segments : [{ text: ensureBoundaryPunct(working), rateFactor: 1.0, pauseBeforeMs: 0 }];
  }

  function pickVoiceForLang(langCode) {
    const langObj = getLang(langCode);
    const savedName = state.settings.voiceByLang[langCode];
    if (savedName) {
      const exact = state.voices.find(v => v.name === savedName);
      if (exact) return exact;
    }
    loadVoices();
    const matching = state.voices.filter(v => voiceMatchesLang(v, langCode));
    if (!matching.length) return null;
    matching.sort((a, b) => scoreVoice(b, langObj.bcp47) - scoreVoice(a, langObj.bcp47));
    return matching[0];
  }

  let speechRunId = 0;
  let speechStepTimer = null;

  function stopSpeaking() {
    speechRunId++;
    if (speechStepTimer) { clearTimeout(speechStepTimer); speechStepTimer = null; }
    if ('speechSynthesis' in window) window.speechSynthesis.cancel();
    if (InstantTTS) InstantTTS.stop();
    if (NeuralTTS) NeuralTTS.stop();
    if (state.activeAudio) {
      try { state.activeAudio.pause(); state.activeAudio.currentTime = 0; } catch {}
      state.activeAudio = null;
    }
    state.isSpeaking = false;
    updateSpeakButton();
  }

  async function speakText(text, record = true, phraseIdWithClip = null) {
    if (phraseIdWithClip) {
      const blob = await VoiceBankDB.get(phraseIdWithClip).catch(() => null);
      if (blob) {
        stopSpeaking();
        const url = URL.createObjectURL(blob);
        const audio = new Audio(url);
        state.activeAudio = audio;
        state.isSpeaking = true;
        updateSpeakButton();
        audio.onended = () => {
          URL.revokeObjectURL(url);
          state.isSpeaking = false;
          state.activeAudio = null;
          updateSpeakButton();
        };
        audio.play().catch(() => { state.isSpeaking = false; updateSpeakButton(); });
        if (record && text.trim()) recordUtterance(text.trim());
        return;
      }
    }

    const cleaned = (text || '').trim();
    if (!cleaned) return;

    stopSpeaking();
    const runId = ++speechRunId;
    const segments = buildSpeechSegments(cleaned);
    const langCode = state.settings.spokenLang;
    const langObj = getLang(langCode);

    let rateMult = 1.0, pitchMult = 1.0, vol = 1.0;
    if (state.settings.voiceStyle === 'quiet') { rateMult = 0.88; pitchMult = 0.9; vol = 0.55; }
    if (state.settings.voiceStyle === 'warm') { rateMult = 1.05; pitchMult = 1.08; vol = 1.0; }

    // 1) Instant Offline Voice (eSpeak-NG WASM • ~3 MB • < 30 ms — default whenever browser has no voice for this language!)
    if (shouldUseInstant(langCode)) {
      InstantTTS.unlockAudio();
      state.isSpeaking = true;
      updateSpeakButton();
      if (record) recordUtterance(cleaned);
      try {
        if (!InstantTTS.isReady()) {
          showToast(`Loading Instant Offline ${langObj.name} voice (~3 MB, once)...`);
        }
        for (const seg of segments) {
          if (runId !== speechRunId) return;
          if (seg.pauseBeforeMs > 0) {
            await new Promise(r => { speechStepTimer = setTimeout(r, seg.pauseBeforeMs); });
          }
          if (runId !== speechRunId) return;
          const effRate = Math.min(1.8, Math.max(0.5, state.settings.speechRate * rateMult * seg.rateFactor));
          const effPitch = Math.min(1.5, Math.max(0.6, state.settings.pitch * pitchMult));
          const out = await InstantTTS.synthesize(seg.text, langCode, effRate, effPitch, state.settings.armenianVariant || 'hy');
          if (runId !== speechRunId) return;
          await InstantTTS.playPcm(out.samples, out.sampleRate, vol);
        }
      } catch (err) {
        if (runId === speechRunId) {
          showToast(`Instant offline voice error: ${err.message || err}`);
        }
      } finally {
        if (runId === speechRunId) {
          state.isSpeaking = false;
          updateSpeakButton();
        }
      }
      return;
    }

    // 2) Optional HD Offline Neural Voice (Meta MMS ONNX) when explicitly chosen in Settings
    if (shouldUseNeural(langCode)) {
      NeuralTTS.unlockAudio();
      state.isSpeaking = true;
      updateSpeakButton();
      if (record) recordUtterance(cleaned);
      try {
        for (const seg of segments) {
          if (runId !== speechRunId) return;
          if (seg.pauseBeforeMs > 0) {
            await new Promise(r => { speechStepTimer = setTimeout(r, seg.pauseBeforeMs); });
          }
          if (runId !== speechRunId) return;
          const effRate = Math.min(1.8, Math.max(0.5, state.settings.speechRate * rateMult * seg.rateFactor));
          const effPitch = Math.min(1.4, Math.max(0.7, state.settings.pitch * pitchMult));
          const out = await NeuralTTS.synthesize(seg.text, langCode, effRate, (st) => {
            state.neuralStatus = st.active ? { lang: langCode, pct: st.pct, text: st.text } : null;
          });
          if (runId !== speechRunId) return;
          await NeuralTTS.playPcm(out.samples, out.sampleRate, effPitch, vol);
        }
      } catch (err) {
        if (runId === speechRunId) {
          showToast(`Offline neural voice error: ${err.message || err}`);
        }
      } finally {
        if (runId === speechRunId) {
          state.neuralStatus = null;
          state.isSpeaking = false;
          updateSpeakButton();
        }
      }
      return;
    }

    if (!('speechSynthesis' in window)) {
      showToast('Speech synthesis unavailable in this browser.');
      return;
    }

    const voice = pickVoiceForLang(langCode);
    if (!voice && state.voices.length > 0) {
      if (NeuralTTS && NeuralTTS.getModelInfo(langCode)) {
        showToast(`Tap "Download Offline ${langObj.name} Neural Voice" below to speak ${langObj.name} right in this browser!`);
      } else {
        showToast(`No ${langObj.name} voice in this browser — open ⚙️ Settings for setup tips or tap 🎙️ to record!`);
      }
    }

    state.isSpeaking = true;
    updateSpeakButton();

    const speakSegment = (idx) => {
      if (runId !== speechRunId) return;
      if (idx >= segments.length) {
        state.isSpeaking = false;
        updateSpeakButton();
        return;
      }
      const seg = segments[idx];
      const fire = () => {
        if (runId !== speechRunId) return;
        const utter = new SpeechSynthesisUtterance(seg.text);
        utter.lang = langObj.bcp47;
        if (voice) utter.voice = voice;
        utter.rate = Math.min(2.0, Math.max(0.45, state.settings.speechRate * rateMult * seg.rateFactor));
        utter.pitch = Math.min(1.8, Math.max(0.5, state.settings.pitch * pitchMult));
        utter.volume = vol;
        utter.onend = () => { if (runId === speechRunId) speakSegment(idx + 1); };
        utter.onerror = () => {
          if (runId === speechRunId) { state.isSpeaking = false; updateSpeakButton(); }
        };
        window.speechSynthesis.speak(utter);
      };
      if (seg.pauseBeforeMs > 0) {
        speechStepTimer = setTimeout(fire, seg.pauseBeforeMs);
      } else {
        fire();
      }
    };

    speakSegment(0);
    if (record) recordUtterance(cleaned);
  }

  // --- Synthesized Attention Chime (Web Audio API — 100% Offline) ---
  let audioCtx = null;
  function triggerAttentionAlert() {
    const btn = document.getElementById('btnAlert');
    btn.classList.add('pulsing');
    setTimeout(() => btn.classList.remove('pulsing'), 700);

    if (state.settings.attentionFlash) {
      const pulse = document.createElement('div');
      pulse.className = 'flash-pulse';
      document.body.appendChild(pulse);
      setTimeout(() => pulse.remove(), 480);
    }

    try {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!audioCtx) audioCtx = new AC();
      if (audioCtx.state === 'suspended') audioCtx.resume();
      const now = audioCtx.currentTime;
      const pattern = state.settings.attentionSound === 'double'
        ? [[880, 0, 0.22], [1174.6, 0.25, 0.28]]
        : state.settings.attentionSound === 'clear'
        ? [[659.25, 0, 0.16], [880, 0.17, 0.16], [1318.5, 0.34, 0.32]]
        : [[587.3, 0, 0.35], [880, 0.14, 0.45]];

      pattern.forEach(([freq, offset, dur]) => {
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(freq, now + offset);
        gain.gain.setValueAtTime(0.001, now + offset);
        gain.gain.exponentialRampToValueAtTime(0.4, now + offset + 0.02);
        gain.gain.exponentialRampToValueAtTime(0.001, now + offset + dur);
        osc.connect(gain);
        gain.connect(audioCtx.destination);
        osc.start(now + offset);
        osc.stop(now + offset + dur + 0.02);
      });
    } catch {}
  }

  // --- Unicode Tokenizer & Adaptive Prediction Engine ---
  const TERMINAL_PUNCT = new Set(['.', '?', '!', '؟', '。', '？', '！', '։', '።']);

  function tokenizeUnicode(text) {
    const norm = (text || '').toLowerCase().replace(/[፡።]/g, ' ');
    const out = [];
    let buf = '';
    const flush = () => { if (buf) { out.push(buf); buf = ''; } };
    for (const ch of norm) {
      const cp = ch.codePointAt(0);
      const isCjk = (cp >= 0x4E00 && cp <= 0x9FFF) || (cp >= 0x3040 && cp <= 0x30FF);
      if (isCjk) { flush(); out.push(ch); }
      else if (/[\p{L}\p{N}'’\u200C]/u.test(ch)) { buf += (ch === '’' ? "'" : ch); }
      else flush();
    }
    flush();
    return out;
  }

  function learnSentence(sentence) {
    const tokens = tokenizeUnicode(sentence);
    tokens.forEach((w, i) => {
      state.model.freq[w] = (state.model.freq[w] || 0) + 1;
      if (i > 0) {
        const prev = tokens[i - 1];
        if (!state.model.bigrams[prev]) state.model.bigrams[prev] = {};
        state.model.bigrams[prev][w] = (state.model.bigrams[prev][w] || 0) + 1;
      }
    });
    persistModel();
  }

  function recordUtterance(text) {
    learnSentence(text);
    state.history = [{ id: uid(), text, ts: Date.now() }, ...state.history.filter(h => h.text.toLowerCase() !== text.toLowerCase())].slice(0, 80);
    persistHistory();
  }

  function computePredictions() {
    const spoken = state.settings.spokenLang;
    const home = state.settings.homeLang;
    const bridge = state.settings.bilingualBridge && spoken !== home;
    const langObj = getLang(spoken);
    const pack = PACKS[spoken] || PACKS.en;
    const text = state.inputText;
    const trimmed = text.trimEnd();
    const lastChar = trimmed.slice(-1);
    const endsPunct = lastChar && TERMINAL_PUNCT.has(lastChar);
    const endsSpace = !text || /\s$/.test(text);
    const scores = new Map();
    const personal = new Set();
    const explicitLabels = new Map();

    const add = (w, sc, isPers = false, label = null) => {
      if (!w) return;
      const k = w.toLowerCase();
      scores.set(k, { display: scores.get(k)?.display || w, score: (scores.get(k)?.score || 0) + sc });
      if (isPers) personal.add(k);
      if (label) explicitLabels.set(k, label);
    };

    const ctxWords = (pack.ctx && pack.ctx[state.context]) || pack.ctx.everyday || pack.starters;

    if (endsSpace || endsPunct || !langObj.spaces) {
      const tokens = (!trimmed || endsPunct) ? [] : tokenizeUnicode(trimmed);
      if (!tokens.length) {
        ctxWords.forEach((w, i) => add(w, 85 - i * 2));
        pack.starters.forEach((w, i) => add(w, 65 - i * 1.5));
        state.model.custom.forEach(cw => add(cw, 45, true));
      } else {
        const last = tokens[tokens.length - 1];
        const userBi = state.model.bigrams[last] || {};
        Object.entries(userBi).forEach(([w, c]) => add(w, 120 + Math.min(c * 14, 80), true));
        const builtBi = (pack.bigrams && pack.bigrams[last]) || [];
        builtBi.forEach((w, i) => add(w, 95 - i * 3));
        ctxWords.forEach((w, i) => { if (w.toLowerCase() !== last) add(w, 42 - i); });
        pack.starters.forEach((w, i) => { if (w.toLowerCase() !== last) add(w, 25 - i * 0.5); });
        state.model.custom.forEach(cw => { if (cw.toLowerCase() !== last) add(cw, 30, true); });
        scores.delete(last);
      }
    } else {
      const prefix = trimmed.split(/\s+/).pop().toLowerCase();
      if (bridge) {
        findBridgeMatches(prefix, spoken, home).forEach((m, i) => add(m.word, 145 - i * 2, false, m.label));
      }
      const pool = [...state.model.custom, ...Object.keys(state.model.freq), ...ctxWords, ...pack.starters];
      pool.forEach((w, i) => {
        if (w.toLowerCase().startsWith(prefix)) {
          const isP = state.model.custom.includes(w) || !!state.model.freq[w.toLowerCase()];
          add(w, (isP ? 90 : 60) - i * 0.3, isP);
        }
      });
    }

    return [...scores.entries()]
      .sort((a, b) => b[1].score - a[1].score)
      .slice(0, 21)
      .map(([k, info]) => {
        let icon = WORD_ICONS[k] || null;
        if (!icon && spoken !== 'en') {
          const en = translateWord(k, spoken, 'en');
          if (en) icon = WORD_ICONS[en.toLowerCase()] || null;
        }
        const sub = bridge ? (explicitLabels.get(k) || translateWord(info.display, spoken, home)) : null;
        return { word: info.display, icon, personal: personal.has(k), sub };
      });
  }

  function insertWord(word) {
    const langObj = getLang(state.settings.spokenLang);
    const spacer = langObj.spaces ? ' ' : '';
    const cur = state.inputText;
    const trimmed = cur.trimEnd();
    if (!cur || /\s$/.test(cur)) {
      state.inputText = cur + word + spacer;
    } else if (TERMINAL_PUNCT.has(trimmed.slice(-1))) {
      state.inputText = trimmed + spacer + word + spacer;
    } else if (!langObj.spaces) {
      state.inputText = cur + word;
    } else {
      const idx = cur.lastIndexOf(' ');
      state.inputText = (idx === -1 ? '' : cur.slice(0, idx + 1)) + word + spacer;
    }
    if (state.settings.speakMode === 'word') speakText(word, false);
    render();
  }

  // --- Local WhatsApp / Email / CSV Phrase Harvester ---
  function inspectFileText(name, content) {
    const waLine = /^\[?\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4},?\s+\d{1,2}:\d{2}(?::\d{2})?(?:\s?[APap][Mm])?\]?\s*(?:-\s*)?([^:]{1,45}):\s+(.+)$/;
    const messages = [];
    const senderCounts = {};
    let lastSender = '';

    content.split(/\r?\n/).forEach(line => {
      const t = line.trim();
      if (!t) return;
      const m = t.match(waLine);
      if (m) {
        lastSender = m[1].trim();
        senderCounts[lastSender] = (senderCounts[lastSender] || 0) + 1;
        messages.push({ sender: lastSender, text: m[2].trim() });
      } else if (!t.startsWith('>') && !t.startsWith('Content-') && t.length <= 200) {
        messages.push({ sender: lastSender, text: t });
      }
    });

    const senders = Object.entries(senderCounts).sort((a, b) => b[1] - a[1]).slice(0, 10).map(e => e[0]);
    state.importedFileName = name;
    state.parsedExport = { senders, messages };
    state.selectedSender = senders[0] || '';
    showToast(`Parsed ${messages.length} lines locally`);
    render();
  }

  function runExtraction() {
    if (!state.parsedExport) return;
    const filtered = state.parsedExport.messages
      .filter(m => !state.selectedSender || m.sender.toLowerCase() === state.selectedSender.toLowerCase())
      .map(m => m.text);

    const counts = new Map();
    const display = new Map();
    const mediaRe = /(<Media omitted>|image omitted|video omitted|audio omitted|sticker omitted|Media weggelaten)/gi;

    for (const raw of filtered) {
      let s = raw.replace(mediaRe, '').replace(/https?:\/\/\S+/gi, '').replace(/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/g, '');
      if (state.stripPrivate) s = s.replace(/(?:\+?\d[\d\s().-]{6,}\d)/g, '').replace(/@\S+/g, '');
      s = s.replace(/\s+/g, ' ').trim();
      if (s.length < 3) continue;
      s.split(/[.!?\n;؟。？！]+/).forEach(seg => {
        const clean = seg.trim();
        const words = clean.split(/\s+/).filter(Boolean);
        if (words.length >= 2 && words.length <= 7) {
          const k = tokenizeUnicode(clean).join(' ');
          if (k.length >= 3) {
            counts.set(k, (counts.get(k) || 0) + 1);
            if (!display.has(k)) display.set(k, clean.charAt(0).toUpperCase() + clean.slice(1));
          }
        }
      });
    }

    const existing = new Set(state.harvest.map(h => h.text.toLowerCase()));
    const extracted = [...counts.entries()]
      .sort((a, b) => b[1] - a[1])
      .slice(0, 35)
      .map(([k, count]) => ({
        id: uid(),
        text: display.get(k),
        count,
        category: inferCategory(display.get(k)),
        selected: true
      }))
      .filter(h => !existing.has(h.text.toLowerCase()));

    state.harvest = [...extracted, ...state.harvest].slice(0, 80);
    persistHarvest();
    showToast(`Found ${extracted.length} recurring phrases — review below!`);
    render();
  }

  function inferCategory(text) {
    const l = text.toLowerCase();
    if (/(god|pray|amen|bible|church|bless|bid|bijbel|kerk|خدا|دعا)/.test(l)) return 'Faith';
    if (/(doctor|pain|throat|medicine|pharmacy|dokter|pijn|keel|دکتر)/.test(l)) return 'Medical';
    if (/(water|tea|coffee|honey|food|thee|koffie|eten|آب|چای)/.test(l)) return 'Food & Drink';
    if (/(home|family|thuis|familie)/.test(l)) return 'Home';
    return 'Everyday';
  }

  // --- Message Banking (Real Voice Recording via MediaRecorder + IndexedDB) ---
  async function toggleRecordVoiceBank(phraseId) {
    if (state.recordingPhraseId === phraseId && state.mediaRecorder) {
      state.mediaRecorder.stop();
      return;
    }
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || typeof MediaRecorder === 'undefined') {
      showToast('Voice recording is not supported in this browser.');
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      state.audioChunks = [];
      const mr = new MediaRecorder(stream);
      state.mediaRecorder = mr;
      state.recordingPhraseId = phraseId;
      mr.ondataavailable = (e) => { if (e.data && e.data.size > 0) state.audioChunks.push(e.data); };
      mr.onstop = async () => {
        stream.getTracks().forEach(t => t.stop());
        const blob = new Blob(state.audioChunks, { type: mr.mimeType || 'audio/mp4' });
        state.mediaRecorder = null;
        state.recordingPhraseId = null;
        if (blob.size > 500) {
          await VoiceBankDB.put(phraseId, blob);
          const p = state.phrases.find(x => x.id === phraseId);
          if (p) p.hasClip = true;
          persistPhrases();
          showToast('Real voice clip saved offline! Tap phrase to play.');
        }
        render();
      };
      mr.start();
      showToast('Recording your real voice... Tap ⏹️ to save.');
      render();
    } catch {
      state.recordingPhraseId = null;
      showToast('Microphone permission denied.');
    }
  }

  function updateSpeakButton() {
    const btn = document.getElementById('btnSpeakMain');
    if (!btn) return;
    const s = ui();
    btn.classList.toggle('speaking', state.isSpeaking);
    btn.disabled = !state.isSpeaking && !state.inputText.trim();
    btn.textContent = state.isSpeaking ? `⏹️ ${s.stop}` : `🔊 ${s.speak}`;
  }

  // --- Rendering ---
  function render() {
    applyThemeAndDirection();
    const s = ui();
    document.getElementById('navLabelSpeak').textContent = s.speak;
    document.getElementById('navLabelPhrases').textContent = s.phrases;
    document.getElementById('navLabelPrep').textContent = s.prep;
    document.getElementById('navLabelHistory').textContent = s.history;

    const titleEl = document.getElementById('topTitle');
    titleEl.textContent = state.tab === 'speak' ? 'MuteAid' :
      state.tab === 'phrases' ? s.phrases :
      state.tab === 'prep' ? s.prep : s.history;

    document.querySelectorAll('.nav-item').forEach(b => b.classList.toggle('active', b.dataset.tab === state.tab));

    const main = document.getElementById('mainContent');
    if (state.tab === 'speak') renderSpeak(main);
    else if (state.tab === 'phrases') renderPhrases(main);
    else if (state.tab === 'prep') renderPrep(main);
    else renderHistory(main);
  }

  function renderSpeak(container) {
    const s = ui();
    const spokenObj = getLang(state.settings.spokenLang);
    const homeObj = getLang(state.settings.homeLang);
    const preds = computePredictions();
    const translit = (state.settings.translitBar && spokenObj.translit && state.inputText && !/\s$/.test(state.inputText))
      ? suggestTransliteration(state.inputText.split(/\s+/).pop(), spokenObj.code)
      : [];
    const puncts = spokenObj.code === 'fa' ? ['.', '؟', '!', '،'] :
      (spokenObj.code === 'zh' || spokenObj.code === 'ja') ? ['。', '？', '！', '、'] : ['.', '?', '!', ','];

    const isBridgeActive = state.settings.bilingualBridge && spokenObj.code !== homeObj.code;
    const langBadge = isBridgeActive
      ? `🌐 ${homeObj.flag} → ${spokenObj.flag} ${spokenObj.native}`
      : `🌐 ${spokenObj.flag} ${spokenObj.native}`;
    const activeEngine = activeVoiceEngineFor(spokenObj.code);

    container.innerHTML = `
      <div class="card">
        <div class="h-strip">
          <button id="btnQuickLang" class="chip lang-pill">${langBadge}</button>
          ${isBridgeActive ? `<button id="btnSwapBridge" class="chip" title="Swap Reading & Speaking languages">⇄</button>` : ''}
          ${activeEngine === 'instant' ? `<button id="btnNeuralBadge" class="chip active" title="Instant Offline Voice (eSpeak-NG)">⚡ Instant Offline</button>` : ''}
          ${activeEngine === 'neural' ? `<button id="btnNeuralBadge" class="chip active" title="HD Neural Offline Voice">🧠 Neural Offline</button>` : ''}
          <button class="chip ${state.settings.voiceStyle === 'normal' ? 'style-active' : ''}" data-style="normal">${s.natural}</button>
          <button class="chip ${state.settings.voiceStyle === 'quiet' ? 'style-active' : ''}" data-style="quiet">${s.quiet}</button>
          <button class="chip ${state.settings.voiceStyle === 'warm' ? 'style-active' : ''}" data-style="warm">${s.warm}</button>
        </div>

        <textarea id="composerInput" class="composer-input" dir="${spokenObj.rtl ? 'rtl' : 'ltr'}" placeholder="${s.placeholder}">${escapeHtml(state.inputText)}</textarea>

        <div id="translitStrip" class="h-strip ${translit.length ? '' : 'hidden'}">
          ${translit.map(t => `<button class="chip lang-pill" data-translit="${escapeAttr(t.native)}">${escapeHtml(t.native)} (${t.hint})</button>`).join('')}
        </div>

        <div class="composer-actions">
          <button id="btnSpeakMain" class="btn-primary ${state.isSpeaking ? 'speaking' : ''}" ${!state.isSpeaking && !state.inputText.trim() ? 'disabled' : ''}>
            ${state.isSpeaking ? `⏹️ ${s.stop}` : `🔊 ${s.speak}`}
          </button>
          <button id="btnUndoWord" class="btn-tonal" title="Undo word" ${!state.inputText ? 'disabled' : ''}>⌫</button>
          <button id="btnSaveCurrent" class="btn-tonal" title="Save phrase" ${!state.inputText.trim() ? 'disabled' : ''}>🔖</button>
          <button id="btnClearInput" class="btn-tonal" title="Clear" ${!state.inputText ? 'disabled' : ''}>✕</button>
        </div>

        <div class="punct-row">
          <span>${s.punct}</span>
          ${puncts.map(p => `<button class="punct-btn" data-punct="${escapeAttr(p)}">${p}</button>`).join('')}
        </div>
      </div>

      <div class="h-strip">
        ${CONTEXTS.map(c => `<button class="chip ${state.context === c.id ? 'active' : ''}" data-ctx="${c.id}">${c.emoji} ${s.ctx[c.id]}</button>`).join('')}
      </div>

      <div class="pred-grid">
        ${preds.map(p => `
          <button class="pred-tile ${p.personal ? 'personal' : ''}" data-word="${escapeAttr(p.word)}">
            ${p.personal ? '<span class="pred-dot"></span>' : ''}
            <span class="pred-word">${state.settings.showIcons && p.icon ? p.icon + ' ' : ''}${escapeHtml(p.word)}</span>
            ${p.sub ? `<span class="pred-sub">${escapeHtml(p.sub)}</span>` : ''}
          </button>
        `).join('')}
      </div>
    `;

    const inputEl = document.getElementById('composerInput');
    inputEl.addEventListener('input', (e) => {
      const prev = state.inputText;
      state.inputText = e.target.value;
      if (state.inputText.length > prev.length) {
        const ch = state.inputText.slice(-1);
        if (state.settings.speakMode === 'word' && (ch === ' ' || ch === '\n')) {
          const w = state.inputText.trimEnd().split(/\s+/).pop();
          if (w) speakText(w, false);
        } else if (state.settings.speakMode === 'punct' && TERMINAL_PUNCT.has(ch)) {
          speakText(state.inputText, true);
        }
      }
      // Update predictions, transliteration bar & button state without losing keyboard focus!
      updateSpeakButton();
      const tStrip = document.getElementById('translitStrip');
      if (tStrip) {
        const nextTranslit = (state.settings.translitBar && spokenObj.translit && state.inputText && !/\s$/.test(state.inputText))
          ? suggestTransliteration(state.inputText.split(/\s+/).pop(), spokenObj.code)
          : [];
        tStrip.classList.toggle('hidden', !nextTranslit.length);
        tStrip.innerHTML = nextTranslit.map(t => `<button class="chip lang-pill" data-translit="${escapeAttr(t.native)}">${escapeHtml(t.native)} (${t.hint})</button>`).join('');
        tStrip.querySelectorAll('[data-translit]').forEach(b => b.onclick = () => insertWord(b.dataset.translit));
      }
      const grid = container.querySelector('.pred-grid');
      if (grid) {
        const nextPreds = computePredictions();
        grid.innerHTML = nextPreds.map(p => `
          <button class="pred-tile ${p.personal ? 'personal' : ''}" data-word="${escapeAttr(p.word)}">
            ${p.personal ? '<span class="pred-dot"></span>' : ''}
            <span class="pred-word">${state.settings.showIcons && p.icon ? p.icon + ' ' : ''}${escapeHtml(p.word)}</span>
            ${p.sub ? `<span class="pred-sub">${escapeHtml(p.sub)}</span>` : ''}
          </button>
        `).join('');
        bindPredictionClicks(grid);
      }
      document.getElementById('btnUndoWord').disabled = !state.inputText;
      document.getElementById('btnSaveCurrent').disabled = !state.inputText.trim();
      document.getElementById('btnClearInput').disabled = !state.inputText;
    });

    document.getElementById('btnQuickLang').onclick = openLanguageModal;
    const swapBtn = document.getElementById('btnSwapBridge');
    if (swapBtn) swapBtn.onclick = () => {
      const oldSpoken = state.settings.spokenLang;
      state.settings.spokenLang = state.settings.homeLang;
      state.settings.homeLang = oldSpoken;
      persistSettings();
      showToast(`Swapped: Read ${getLang(state.settings.homeLang).flag} → Speak ${getLang(state.settings.spokenLang).flag}`);
      render();
    };
    const neuralBadgeBtn = document.getElementById('btnNeuralBadge');
    if (neuralBadgeBtn) neuralBadgeBtn.onclick = openSettingsModal;
    const quickDlBtn = document.getElementById('btnQuickNeuralDownload');
    if (quickDlBtn) quickDlBtn.onclick = () => startNeuralDownload(spokenObj.code, true);
    container.querySelectorAll('[data-style]').forEach(b => b.onclick = () => {
      state.settings.voiceStyle = b.dataset.style;
      persistSettings();
      render();
    });
    container.querySelectorAll('[data-translit]').forEach(b => b.onclick = () => insertWord(b.dataset.translit));
    document.getElementById('btnSpeakMain').onclick = () => {
      if (state.isSpeaking) { stopSpeaking(); return; }
      speakText(state.inputText, true);
      if (state.settings.autoClear) { state.inputText = ''; render(); }
    };
    document.getElementById('btnUndoWord').onclick = () => {
      const t = state.inputText.trimEnd();
      const idx = t.lastIndexOf(' ');
      state.inputText = idx === -1 ? '' : t.slice(0, idx + 1);
      render();
    };
    document.getElementById('btnSaveCurrent').onclick = () => {
      const cleaned = state.inputText.trim();
      if (!cleaned) return;
      if (state.phrases.some(p => p.text.toLowerCase() === cleaned.toLowerCase())) {
        showToast('Already saved in Quick Phrases');
        return;
      }
      state.phrases.unshift({ id: uid(), text: cleaned, category: 'Essentials', lang: state.settings.spokenLang, hasClip: false });
      persistPhrases();
      showToast('Saved to Quick Phrases');
    };
    document.getElementById('btnClearInput').onclick = () => { state.inputText = ''; render(); };
    container.querySelectorAll('[data-punct]').forEach(b => b.onclick = () => {
      const t = state.inputText.trimEnd();
      if (!t) return;
      const sp = spokenObj.spaces ? ' ' : '';
      state.inputText = t + b.dataset.punct + sp;
      if (state.settings.speakMode === 'punct' && TERMINAL_PUNCT.has(b.dataset.punct)) speakText(state.inputText, true);
      render();
    });
    container.querySelectorAll('[data-ctx]').forEach(b => b.onclick = () => { state.context = b.dataset.ctx; render(); });
    bindPredictionClicks(container.querySelector('.pred-grid'));
  }

  function bindPredictionClicks(grid) {
    if (!grid) return;
    grid.querySelectorAll('[data-word]').forEach(b => b.onclick = () => insertWord(b.dataset.word));
  }

  function renderPhrases(container) {
    const s = ui();
    const activeCode = state.settings.spokenLang;
    const activeLang = getLang(activeCode);

    // Order languages: active spoken language FIRST, then next-most-populated languages!
    const counts = {};
    state.phrases.forEach(p => { const c = p.lang || 'en'; counts[c] = (counts[c] || 0) + 1; });
    const availLangs = Object.keys(counts).sort((a, b) => {
      if (a === activeCode) return -1;
      if (b === activeCode) return 1;
      return (counts[b] - counts[a]) || a.localeCompare(b);
    });

    if (state.phraseLangFilter !== 'ALL' && !availLangs.includes(state.phraseLangFilter)) state.phraseLangFilter = 'ALL';
    const rank = Object.fromEntries(availLangs.map((c, i) => [c, i]));
    const ordered = state.phraseLangFilter === 'ALL'
      ? state.phrases.map((p, i) => ({ p, i })).sort((a, b) => (rank[a.p.lang || 'en'] - rank[b.p.lang || 'en']) || (a.i - b.i)).map(x => x.p)
      : state.phrases.filter(p => (p.lang || 'en') === state.phraseLangFilter);

    const cats = ['All', ...new Set(ordered.map(p => p.category))];
    if (!cats.includes(state.phraseCatFilter)) state.phraseCatFilter = 'All';
    const filtered = state.phraseCatFilter === 'All' ? ordered : ordered.filter(p => p.category === state.phraseCatFilter);

    const hasActivePack = state.phrases.some(p => (p.lang || 'en') === activeCode);

    container.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
        <span class="setting-sub">${s.phrasesHint}</span>
        <button id="btnAddPhrase" class="btn-tonal" style="height:38px;padding:0 12px;font-size:0.9rem;">＋ Add</button>
      </div>

      ${!hasActivePack || activeCode !== 'en' ? `
        <button id="btnLoadStarterPack" class="btn-outline" style="width:100%;">
          🌐 ${s.addStarter} (${activeLang.flag} ${activeLang.native})
        </button>
      ` : ''}

      ${availLangs.length > 1 ? `
        <div class="h-strip">
          <button class="chip ${state.phraseLangFilter === 'ALL' ? 'active' : ''}" data-plang="ALL">🌐 ${s.all} (${activeLang.flag}↑)</button>
          ${availLangs.map(c => {
            const lo = getLang(c);
            return `<button class="chip ${state.phraseLangFilter === c ? 'active' : ''}" data-plang="${c}">${lo.flag} ${lo.native}${c === activeCode ? ' ★' : ''}</button>`;
          }).join('')}
        </div>
      ` : ''}

      <div class="h-strip">
        ${cats.map(cat => `<button class="chip ${state.phraseCatFilter === cat ? 'active' : ''}" data-pcat="${escapeAttr(cat)}">${cat === 'All' ? s.all : escapeHtml(cat)}</button>`).join('')}
      </div>

      <div class="list-stack">
        ${filtered.map(p => {
          const isStarter = p.text.trim().endsWith('...');
          const isRec = state.recordingPhraseId === p.id;
          const lo = getLang(p.lang || 'en');
          const bridgeSub = (state.settings.bilingualBridge && state.settings.homeLang !== (p.lang || 'en'))
            ? translatePhrase(p.text, p.lang || 'en', state.settings.homeLang)
            : null;
          return `
            <div class="phrase-card" data-pid="${p.id}">
              <span style="font-size:1.25rem;">${p.hasClip ? '🎙️' : isStarter ? '✏️' : '🔊'}</span>
              <div class="phrase-body">
                <div class="phrase-text">${escapeHtml(p.text)}</div>
                ${bridgeSub ? `<div class="setting-sub" style="margin-top:2px;color:var(--primary);">${getLang(state.settings.homeLang).flag} ${escapeHtml(bridgeSub)}</div>` : ''}
                <div class="badge-row">
                  ${availLangs.length > 1 && state.phraseLangFilter === 'ALL' ? `<span class="badge lang">${lo.flag} ${lo.code.toUpperCase()}</span>` : ''}
                  <span class="badge">${escapeHtml(p.category)}</span>
                  ${p.hasClip ? '<span class="badge bank">Real Voice Banked</span>' : ''}
                  ${isStarter ? '<span class="badge starter">Starter • tap to finish</span>' : ''}
                </div>
              </div>
              ${!isStarter ? `<button class="icon-btn" data-rec="${p.id}" title="Record real voice">${isRec ? '⏹️' : '🎙️'}</button>` : ''}
              <button class="icon-btn" data-del="${p.id}" title="Delete">🗑️</button>
            </div>
          `;
        }).join('')}
      </div>
    `;

    document.getElementById('btnAddPhrase').onclick = openAddPhraseModal;
    const packBtn = document.getElementById('btnLoadStarterPack');
    if (packBtn) packBtn.onclick = () => {
      const pack = PACKS[activeCode] || PACKS.en;
      const existing = new Set(state.phrases.map(x => x.text.toLowerCase()));
      const toAdd = pack.phrases
        .filter(x => !existing.has(x.text.toLowerCase()))
        .map(x => ({ id: uid(), text: x.text, category: x.category, lang: activeCode, hasClip: false }));
      if (!toAdd.length) { showToast('Starter phrases already added'); return; }
      state.phrases = [...toAdd, ...state.phrases];
      persistPhrases();
      showToast(`Added ${toAdd.length} ${activeLang.name} phrases`);
      render();
    };

    container.querySelectorAll('[data-plang]').forEach(b => b.onclick = () => { state.phraseLangFilter = b.dataset.plang; render(); });
    container.querySelectorAll('[data-pcat]').forEach(b => b.onclick = () => { state.phraseCatFilter = b.dataset.pcat; render(); });

    container.querySelectorAll('.phrase-card').forEach(card => {
      card.onclick = (e) => {
        if (e.target.closest('button')) return;
        const p = state.phrases.find(x => x.id === card.dataset.pid);
        if (!p) return;
        if (p.text.trim().endsWith('...')) {
          const base = p.text.trim().slice(0, -3).trim();
          state.inputText = (state.inputText.trim() ? state.inputText.trim() + ' ' : '') + base + ' ';
          state.tab = 'speak';
          render();
        } else if (state.settings.tapSpeaks) {
          speakText(p.text, true, p.hasClip ? p.id : null);
        } else {
          state.inputText = (state.inputText.trim() ? state.inputText.trim() + ' ' : '') + p.text + ' ';
          state.tab = 'speak';
          render();
        }
      };
    });

    container.querySelectorAll('[data-rec]').forEach(b => b.onclick = (e) => {
      e.stopPropagation();
      toggleRecordVoiceBank(b.dataset.rec);
    });
    container.querySelectorAll('[data-del]').forEach(b => b.onclick = async (e) => {
      e.stopPropagation();
      const id = b.dataset.del;
      await VoiceBankDB.del(id).catch(() => {});
      state.phrases = state.phrases.filter(x => x.id !== id);
      persistPhrases();
      render();
    });
  }

  function renderPrep(container) {
    const selectedCount = state.harvest.filter(h => h.selected).length;
    container.innerHTML = `
      <div class="card" style="background:color-mix(in srgb, var(--primary-container) 55%, var(--surface));">
        <div class="setting-title">🛡️ 100% On-Device & Private</div>
        <div class="setting-sub" style="color:var(--on-primary-container);">All chat parsing, learning, and Message Banking clips run strictly inside your browser on your iPhone/iPad. Zero cloud uploads.</div>
      </div>

      <div class="card">
        <div class="section-heading">📂 Learn from My Messages</div>
        <div class="setting-sub">In WhatsApp, open any chat → Contact Info → Export Chat → Without Media (.txt). Pick that .txt, .eml, .mbox, or .csv file below:</div>
        <input id="fileImportInput" type="file" accept=".txt,.csv,.eml,.mbox,text/plain" style="display:none;" />
        <button id="btnPickImport" class="btn-outline" style="width:100%;">📁 ${state.importedFileName || 'Pick Local Chat or Email Export'}</button>

        ${state.parsedExport ? `
          ${state.parsedExport.senders.length ? `
            <div class="setting-sub">Filter to your own sender name:</div>
            <div class="h-strip">
              <button class="chip ${!state.selectedSender ? 'active' : ''}" data-sender="">All lines</button>
              ${state.parsedExport.senders.map(sn => `<button class="chip ${state.selectedSender === sn ? 'active' : ''}" data-sender="${escapeAttr(sn)}">${escapeHtml(sn)}</button>`).join('')}
            </div>
          ` : ''}
          <label class="setting-row">
            <span class="setting-sub">Strip URLs, phone numbers & emails</span>
            <input id="chkStrip" type="checkbox" ${state.stripPrivate ? 'checked' : ''} />
          </label>
          <button id="btnRunExtract" class="btn-primary">Extract Recurring Phrases (${state.parsedExport.messages.length} lines)</button>
        ` : ''}
      </div>

      <div style="display:flex;justify-content:space-between;align-items:center;">
        <h3 class="section-heading">Review & Approve (${state.harvest.length})</h3>
        ${state.harvest.length ? '<button id="btnClearHarvest" class="btn-outline" style="padding:5px 10px;font-size:0.8rem;">Clear</button>' : ''}
      </div>

      ${state.harvest.length ? `
        <div style="display:flex;gap:8px;">
          <button id="btnApproveAll" class="btn-primary" ${!selectedCount ? 'disabled' : ''}>✅ Keep ${selectedCount} Phrases</button>
          <button id="btnLearnOnly" class="btn-outline" ${!selectedCount ? 'disabled' : ''}>Learn Only</button>
        </div>
        <div class="list-stack">
          ${state.harvest.map(h => `
            <div class="card" style="padding:10px;gap:6px;">
              <div style="display:flex;align-items:center;gap:8px;">
                <input type="checkbox" data-htoggle="${h.id}" ${h.selected ? 'checked' : ''} />
                <div style="flex:1;">
                  <div class="phrase-text">${escapeHtml(h.text)}</div>
                  <div class="setting-sub">Used ×${h.count} • ${escapeHtml(h.category)}</div>
                </div>
                <button class="icon-btn" data-hplay="${h.id}">🔊</button>
                <button class="icon-btn" data-hdel="${h.id}">✕</button>
              </div>
            </div>
          `).join('')}
        </div>
      ` : '<div class="card"><span class="setting-sub">No phrases waiting for review yet. Import a WhatsApp chat export above, or tap 🎙️ on any Saved Phrase to bank your real voice!</span></div>'}
    `;

    const fileIn = document.getElementById('fileImportInput');
    document.getElementById('btnPickImport').onclick = () => fileIn.click();
    fileIn.onchange = (e) => {
      const f = e.target.files[0];
      if (!f) return;
      const reader = new FileReader();
      reader.onload = () => inspectFileText(f.name, String(reader.result || ''));
      reader.readAsText(f);
    };
    container.querySelectorAll('[data-sender]').forEach(b => b.onclick = () => { state.selectedSender = b.dataset.sender; render(); });
    const chk = document.getElementById('chkStrip');
    if (chk) chk.onchange = () => { state.stripPrivate = chk.checked; };
    const extBtn = document.getElementById('btnRunExtract');
    if (extBtn) extBtn.onclick = runExtraction;
    const clrBtn = document.getElementById('btnClearHarvest');
    if (clrBtn) clrBtn.onclick = () => { state.harvest = []; persistHarvest(); render(); };

    const approve = (savePhrases) => {
      const chosen = state.harvest.filter(h => h.selected);
      chosen.forEach(h => learnSentence(h.text));
      if (savePhrases) {
        const existing = new Set(state.phrases.map(p => p.text.toLowerCase()));
        const added = chosen.filter(h => !existing.has(h.text.toLowerCase()))
          .map(h => ({ id: uid(), text: h.text, category: h.category, lang: state.settings.spokenLang, hasClip: false }));
        state.phrases = [...added, ...state.phrases];
        persistPhrases();
      }
      state.harvest = state.harvest.filter(h => !h.selected);
      persistHarvest();
      showToast(savePhrases ? `Saved ${chosen.length} phrases!` : `Learned ${chosen.length} phrases!`);
      render();
    };
    const appBtn = document.getElementById('btnApproveAll');
    if (appBtn) appBtn.onclick = () => approve(true);
    const lrnBtn = document.getElementById('btnLearnOnly');
    if (lrnBtn) lrnBtn.onclick = () => approve(false);

    container.querySelectorAll('[data-htoggle]').forEach(c => c.onchange = () => {
      const item = state.harvest.find(x => x.id === c.dataset.htoggle);
      if (item) item.selected = c.checked;
      persistHarvest();
      render();
    });
    container.querySelectorAll('[data-hplay]').forEach(b => b.onclick = () => {
      const item = state.harvest.find(x => x.id === b.dataset.hplay);
      if (item) speakText(item.text, false);
    });
    container.querySelectorAll('[data-hdel]').forEach(b => b.onclick = () => {
      state.harvest = state.harvest.filter(x => x.id !== b.dataset.hdel);
      persistHarvest();
      render();
    });
  }

  function renderHistory(container) {
    const s = ui();
    container.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span class="setting-sub">Tap any recent message to repeat it immediately.</span>
        ${state.history.length ? `<button id="btnClearHist" class="btn-outline" style="padding:5px 10px;font-size:0.8rem;">${s.clearAll}</button>` : ''}
      </div>
      ${state.history.length ? `
        <div class="list-stack">
          ${state.history.map(h => `
            <div class="phrase-card" data-hid="${h.id}">
              <span>🔊</span>
              <div class="phrase-body">
                <div class="phrase-text">${escapeHtml(h.text)}</div>
                <div class="setting-sub">${new Date(h.ts).toLocaleString()}</div>
              </div>
              <button class="icon-btn" data-hedit="${h.id}" title="Edit">✏️</button>
              <button class="icon-btn" data-hsave="${h.id}" title="Save">🔖</button>
              <button class="icon-btn" data-hrem="${h.id}" title="Delete">🗑️</button>
            </div>
          `).join('')}
        </div>
      ` : '<div class="card"><span class="setting-sub">No spoken history yet.</span></div>'}
    `;

    const clr = document.getElementById('btnClearHist');
    if (clr) clr.onclick = () => { state.history = []; persistHistory(); render(); };
    container.querySelectorAll('.phrase-card').forEach(card => {
      card.onclick = (e) => {
        if (e.target.closest('button')) return;
        const h = state.history.find(x => x.id === card.dataset.hid);
        if (h) speakText(h.text, false);
      };
    });
    container.querySelectorAll('[data-hedit]').forEach(b => b.onclick = () => {
      const h = state.history.find(x => x.id === b.dataset.hedit);
      if (h) { state.inputText = h.text + ' '; state.tab = 'speak'; render(); }
    });
    container.querySelectorAll('[data-hsave]').forEach(b => b.onclick = () => {
      const h = state.history.find(x => x.id === b.dataset.hsave);
      if (h) {
        state.phrases.unshift({ id: uid(), text: h.text, category: 'Essentials', lang: state.settings.spokenLang, hasClip: false });
        persistPhrases();
        showToast('Saved to Quick Phrases');
      }
    });
    container.querySelectorAll('[data-hrem]').forEach(b => b.onclick = () => {
      state.history = state.history.filter(x => x.id !== b.dataset.hrem);
      persistHistory();
      render();
    });
  }

  // --- Modals: Language/Bridge, Add Phrase, Settings, Glossary ---
  function openModal(html, bindFn) {
    const backdrop = document.getElementById('modalBackdrop');
    const sheet = document.getElementById('modalSheet');
    sheet.innerHTML = html;
    backdrop.classList.remove('hidden');
    if (bindFn) bindFn(sheet);
  }
  function closeModal() { document.getElementById('modalBackdrop').classList.add('hidden'); }
  document.getElementById('modalBackdrop').onclick = (e) => { if (e.target.id === 'modalBackdrop') closeModal(); };

  function openLanguageModal() {
    const homeObj = getLang(state.settings.homeLang);
    const spokenObj = getLang(state.settings.spokenLang);
    const cachedCount = LANGUAGES.filter(l => NeuralTTS && NeuralTTS.isCached(l.code)).length;
    openModal(`
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <strong>🌐 Language & Bilingual Bridge</strong>
        <button id="mClose" class="icon-btn">✕</button>
      </div>
      <label class="setting-row">
        <div>
          <div class="setting-title">Bilingual Bridge Mode (Different Reading & Speaking Languages)</div>
          <div class="setting-sub">Read menus & word subtitles in one language while speaking aloud in another</div>
        </div>
        <input id="mBridge" type="checkbox" ${state.settings.bilingualBridge ? 'checked' : ''} />
      </label>
      <div id="mHomeWrap" class="${state.settings.bilingualBridge ? '' : 'hidden'}" style="display:flex;flex-direction:column;gap:8px;padding:10px;border-radius:12px;background:color-mix(in srgb, var(--primary-container) 45%, var(--surface));">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
          <div class="setting-title" style="font-size:0.88rem;">1. Reading Language (Menus & Subtitles): ${homeObj.flag} ${homeObj.native}</div>
          <button id="mSwapLangs" class="btn-outline" style="padding:4px 10px;font-size:0.8rem;">⇄ Swap</button>
        </div>
        <div class="h-strip">
          ${LANGUAGES.map(l => `<button class="chip ${state.settings.homeLang === l.code ? 'active' : ''}" data-homelang="${l.code}">${l.flag} ${l.native}</button>`).join('')}
        </div>
      </div>
      <div class="section-heading">${state.settings.bilingualBridge ? `2. Speaking Language (All ${LANGUAGES.length} Languages): ${spokenObj.flag} ${spokenObj.native}` : `Spoken Language (All ${LANGUAGES.length} Languages)`}</div>
      <div class="list-stack">
        ${LANGUAGES.map(l => {
          const hasBrowser = !!pickVoiceForLang(l.code);
          const neuralCached = !!(NeuralTTS && NeuralTTS.isCached(l.code));
          const tag = neuralCached ? ' • 🧠 Cached' : (!hasBrowser ? ' • ⚡ Instant Offline' : '');
          return `
            <button class="chip ${state.settings.spokenLang === l.code ? 'active' : ''}" style="text-align:left;padding:10px 12px;" data-spokelang="${l.code}">
              ${l.flag} ${l.name}${l.name !== l.native ? ` (${l.native})` : ''}${tag}
            </button>
          `;
        }).join('')}
      </div>
      <button id="mOpenCleanup" class="btn-outline" style="width:100%;">🧹 Clean Up Offline Storage${cachedCount > 0 ? ` (${cachedCount} heavy voice cached)` : ''}</button>
    `, (sheet) => {
      sheet.querySelector('#mClose').onclick = closeModal;
      sheet.querySelector('#mOpenCleanup').onclick = openLanguageCleanupModal;
      sheet.querySelector('#mBridge').onchange = (e) => {
        state.settings.bilingualBridge = e.target.checked;
        persistSettings();
        render();
        openLanguageModal();
      };
      const swapBtn = sheet.querySelector('#mSwapLangs');
      if (swapBtn) swapBtn.onclick = () => {
        const tmp = state.settings.spokenLang;
        state.settings.spokenLang = state.settings.homeLang;
        state.settings.homeLang = tmp;
        persistSettings();
        render();
        openLanguageModal();
      };
      sheet.querySelectorAll('[data-homelang]').forEach(b => b.onclick = () => {
        state.settings.homeLang = b.dataset.homelang;
        persistSettings();
        render();
        openLanguageModal();
      });
      sheet.querySelectorAll('[data-spokelang]').forEach(b => b.onclick = () => {
        state.settings.spokenLang = b.dataset.spokelang;
        if (!state.settings.bilingualBridge) state.settings.homeLang = b.dataset.spokelang;
        persistSettings();
        closeModal();
        render();
        showToast(state.settings.bilingualBridge && state.settings.homeLang !== b.dataset.spokelang
          ? `Bridge: Read ${getLang(state.settings.homeLang).flag} → Speak ${getLang(b.dataset.spokelang).flag}`
          : `Language: ${getLang(b.dataset.spokelang).native}`);
      });
    });
  }

  function openLanguageCleanupModal() {
    const cachedLangs = LANGUAGES.filter(l => NeuralTTS && NeuralTTS.isCached(l.code));
    const totalCachedMb = cachedLangs.length * 109;
    const otherPhrases = state.phrases.filter(p => !isActiveLang(p.lang || 'en') && !p.hasClip).length;

    openModal(`
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <strong>🧹 Clean Up Offline Storage</strong>
        <button id="mClose" class="icon-btn">✕</button>
      </div>
      <div class="setting-sub">All ${LANGUAGES.length} languages always stay freely selectable anytime. Use this tool to remove heavy cached neural voices (109 MB each) or extra starter phrases you don't need — 🎙️ recorded real-voice clips are always protected.</div>

      <div class="card" style="padding:10px;gap:8px;background:color-mix(in srgb, var(--primary-container) 45%, var(--surface));">
        <div class="setting-title">${cachedLangs.length} heavy neural voice${cachedLangs.length === 1 ? '' : 's'} cached (~${totalCachedMb} MB) • ${state.phrases.length} saved phrases total</div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          ${cachedLangs.length > 0 ? `<button id="cClearAllNeural" class="btn-primary" style="flex:1;min-width:160px;height:40px;font-size:0.86rem;">🗑️ Remove All Heavy 109 MB Voices (Switch to ⚡ Instant)</button>` : ''}
          <button id="cCleanOther" class="btn-outline" style="flex:1;min-width:160px;font-size:0.84rem;padding:8px 10px;">🧹 Clean Unused Phrases (${otherPhrases})</button>
        </div>
      </div>

      <div class="section-heading">Per-Language Storage (All ${LANGUAGES.length} Languages Stay Selectable)</div>
      <div class="list-stack">
        ${LANGUAGES.map(l => {
          const active = isActiveLang(l.code);
          const phraseCount = state.phrases.filter(p => (p.lang || 'en') === l.code).length;
          const clipCount = state.phrases.filter(p => (p.lang || 'en') === l.code && p.hasClip).length;
          const hasCachedVoice = !!(NeuralTTS && NeuralTTS.isCached(l.code));
          const hasRemovablePhrases = (phraseCount - clipCount) > 0;
          if (!active && !phraseCount && !hasCachedVoice) return '';
          return `
            <div class="phrase-card" style="padding:8px 10px;">
              <div class="phrase-body">
                <div class="phrase-text">${l.flag} ${l.name}${l.name !== l.native ? ` (${l.native})` : ''}</div>
                <div class="badge-row">
                  ${active ? '<span class="badge bank">Currently Active</span>' : ''}
                  ${phraseCount > 0 ? `<span class="badge">📑 ${phraseCount} phrase${phraseCount === 1 ? '' : 's'}</span>` : ''}
                  ${clipCount > 0 ? `<span class="badge bank">🎙️ ${clipCount} clip${clipCount === 1 ? '' : 's'}</span>` : ''}
                  ${hasCachedVoice ? '<span class="badge lang">🧠 109 MB Neural Cached</span>' : ''}
                </div>
              </div>
              ${hasCachedVoice ? `<button class="btn-outline" style="padding:5px 8px;font-size:0.78rem;" data-lcleanvoice="${l.code}">🗑️ Voice</button>` : ''}
              ${hasRemovablePhrases ? `<button class="icon-btn" data-lclean="${l.code}" title="Remove phrases for ${l.name}">🗑️</button>` : ''}
            </div>
          `;
        }).join('') || '<div class="card"><span class="setting-sub">Storage is completely clean!</span></div>'}
      </div>
    `, (sheet) => {
      sheet.querySelector('#mClose').onclick = closeModal;
      const clearNeuralBtn = sheet.querySelector('#cClearAllNeural');
      if (clearNeuralBtn) clearNeuralBtn.onclick = async () => {
        let removed = 0;
        for (const l of cachedLangs) {
          const r = await cleanLanguageData(l.code, true, false);
          if (r.removedVoice) removed++;
        }
        showToast(`Removed ${removed} heavy neural voice(s) — now using ⚡ Instant Offline Voice!`);
        render();
        openLanguageCleanupModal();
      };
      sheet.querySelector('#cCleanOther').onclick = async () => {
        const keep = new Set([state.settings.spokenLang]);
        if (state.settings.bilingualBridge) keep.add(state.settings.homeLang);
        const res = await cleanupUnusedLanguages(keep);
        if (!res.voicesRemoved && !res.phrasesRemoved) {
          showToast('Already clean — no unused voices or starter phrases found!');
        } else {
          showToast(`Cleaned ${res.voicesRemoved} voice(s) and ${res.phrasesRemoved} unused phrase(s)!`);
        }
        render();
        openLanguageCleanupModal();
      };
      sheet.querySelectorAll('[data-lcleanvoice]').forEach(btn => btn.onclick = async () => {
        const code = btn.dataset.lcleanvoice;
        await cleanLanguageData(code, true, false);
        showToast(`Removed 109 MB ${getLang(code).name} voice — switched to ⚡ Instant Offline!`);
        render();
        openLanguageCleanupModal();
      });
      sheet.querySelectorAll('[data-lclean]').forEach(btn => btn.onclick = async () => {
        const code = btn.dataset.lclean;
        const res = await cleanLanguageData(code, true, true);
        showToast(`Cleaned ${getLang(code).name}: ${res.removedVoice ? '1 voice, ' : ''}${res.removedPhrases} phrase(s)`);
        render();
        openLanguageCleanupModal();
      });
    });
  }

  function openAddPhraseModal() {
    openModal(`
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <strong>Add Saved Phrase</strong>
        <button id="mClose" class="icon-btn">✕</button>
      </div>
      <input id="pText" type="text" placeholder="Phrase (end with ... for a starter)" />
      <input id="pCat" type="text" value="Essentials" placeholder="Category (Essentials, Faith, Medical...)" />
      <button id="pSave" class="btn-primary">Save Phrase</button>
    `, (sheet) => {
      sheet.querySelector('#mClose').onclick = closeModal;
      sheet.querySelector('#pSave').onclick = () => {
        const t = sheet.querySelector('#pText').value.trim();
        const c = sheet.querySelector('#pCat').value.trim() || 'Essentials';
        if (!t) return;
        state.phrases.unshift({ id: uid(), text: t, category: c, lang: state.settings.spokenLang, hasClip: false });
        persistPhrases();
        closeModal();
        render();
      };
    });
  }

  function openSettingsModal() {
    loadVoices();
    const langCode = state.settings.spokenLang;
    const langObj = getLang(langCode);
    const langVoices = state.voices.filter(v => voiceMatchesLang(v, langCode));
    const voiceOptions = [...(langVoices.length ? langVoices : state.voices)]
      .sort((a, b) => scoreVoice(b, langObj.bcp47) - scoreVoice(a, langObj.bcp47));
    const activeVoiceName = state.settings.voiceByLang[langCode] || '';
    const autoVoice = pickVoiceForLang(langCode);
    const activeEngine = activeVoiceEngineFor(langCode);
    const enginePref = (state.settings.voiceEngineByLang && state.settings.voiceEngineByLang[langCode]) || 'auto';
    const neuralModel = NeuralTTS ? NeuralTTS.getModelInfo(langCode) : null;
    const neuralCached = neuralModel && NeuralTTS.isCached(langCode);
    const neuralDl = state.neuralStatus && state.neuralStatus.lang === langCode ? state.neuralStatus : null;

    openModal(`
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <strong>⚙️ ${ui().settings}</strong>
        <button id="mClose" class="icon-btn">✕</button>
      </div>

      <div class="section-heading">Voice & Speech (${langObj.flag} ${langObj.name})</div>
      <div class="card" style="padding:10px;gap:8px;background:color-mix(in srgb, var(--primary-container) 50%, var(--surface));">
        <div class="setting-title">⚡ Voice Engine: ${activeEngine === 'instant' ? 'Instant Offline (eSpeak-NG • < 30 ms)' : activeEngine === 'neural' ? 'HD Offline Neural (Meta MMS)' : 'Browser / Device Voice'}</div>
        <div class="h-strip">
          <button class="chip ${enginePref === 'auto' ? 'active' : ''}" data-vengine="auto">Smart Auto</button>
          <button class="chip ${enginePref === 'instant' ? 'active' : ''}" data-vengine="instant">⚡ Instant Offline (~3 MB)</button>
          ${neuralCached ? `<button class="chip ${enginePref === 'neural' ? 'active' : ''}" data-vengine="neural">🧠 HD Neural (Slow)</button>` : ''}
        </div>
        ${langCode === 'hy' ? `
          <div class="setting-sub">Armenian Dialect (Instant Offline):</div>
          <div class="h-strip">
            <button class="chip ${(state.settings.armenianVariant || 'hy') === 'hy' ? 'active' : ''}" data-hyvar="hy">🇦🇲 Eastern Armenian (hy)</button>
            <button class="chip ${state.settings.armenianVariant === 'hyw' ? 'active' : ''}" data-hyvar="hyw">🇦🇲 Western Armenian (hyw)</button>
          </div>
        ` : ''}
        ${neuralModel ? `
          <div id="sNeuralProg" class="setting-sub" style="color:var(--primary);font-weight:600;">${neuralDl ? `${escapeHtml(neuralDl.text)} (${neuralDl.pct}%)` : (neuralCached ? '🧠 Heavy 109 MB neural pack is cached (optional — Instant Offline is much faster in browsers!)' : '')}</div>
          ${neuralCached ? `
            <button id="sDelNeural" class="btn-outline" style="height:36px;font-size:0.82rem;">🗑️ Delete 109 MB Neural Cache (Free Space)</button>
          ` : `
            <button id="sDlNeural" class="btn-outline" style="height:36px;font-size:0.82rem;" ${neuralDl ? 'disabled' : ''}>${neuralDl ? 'Downloading...' : `Optional: Download HD Neural (${neuralModel.sizeLabel}, slower in browser)`}</button>
          `}
        ` : ''}
      </div>
      <select id="sVoice">
        <option value="">Auto Best Voice${autoVoice ? ` (${escapeHtml(autoVoice.name)})` : ' (None installed for ' + escapeHtml(langObj.name) + ')'}</option>
        ${voiceOptions.map(v => `<option value="${escapeAttr(v.name)}" ${v.name === activeVoiceName ? 'selected' : ''}>${escapeHtml(v.name)} (${v.lang})</option>`).join('')}
      </select>
      <button id="sTestVoice" class="btn-outline">🔊 Test Voice</button>

      <div>
        <div class="setting-sub">Speaking Speed: <strong id="sRateVal">${state.settings.speechRate.toFixed(2)}x</strong></div>
        <input id="sRate" type="range" min="0.5" max="1.8" step="0.05" value="${state.settings.speechRate}" />
      </div>
      <div>
        <div class="setting-sub">Voice Pitch: <strong id="sPitchVal">${state.settings.pitch.toFixed(2)}x</strong></div>
        <input id="sPitch" type="range" min="0.6" max="1.5" step="0.05" value="${state.settings.pitch}" />
      </div>

      <div class="setting-sub">Speaking Mode:</div>
      <div class="h-strip">
        <button class="chip ${state.settings.speakMode === 'manual' ? 'active' : ''}" data-smode="manual">Tap Speak</button>
        <button class="chip ${state.settings.speakMode === 'word' ? 'active' : ''}" data-smode="word">Each Word</button>
        <button class="chip ${state.settings.speakMode === 'punct' ? 'active' : ''}" data-smode="punct">On . ? !</button>
      </div>

      <div class="section-heading">Pronunciation & Emphasis (Invisible on Screen)</div>
      <div class="setting-sub">Teach MuteAid to enunciate specific words or names slower and more clearly without changing how they are spelled on screen. Use a comma (e.g. "Mute, Aid") to separate blended words cleanly.</div>
      <div class="list-stack">
        ${(state.settings.pronunciations || []).map(p => `
          <div class="phrase-card" style="padding:8px 10px;">
            <div class="phrase-body">
              <div class="phrase-text">${escapeHtml(p.written)} <span class="setting-sub">→ ${escapeHtml(p.spoken || p.written)}</span></div>
              <div class="badge-row">
                ${p.slow ? `<span class="badge bank">Slower & Emphasized (${Math.round((p.speedFactor || 0.78) * 100)}%)</span>` : '<span class="badge">Normal Speed</span>'}
              </div>
            </div>
            <button class="icon-btn" data-ptest="${p.id}" title="Test pronunciation">🔊</button>
            <button class="icon-btn" data-pdel="${p.id}" title="Remove rule">🗑️</button>
          </div>
        `).join('')}
      </div>
      <div class="card" style="padding:10px;gap:8px;">
        <input id="pRuleWritten" type="text" placeholder="Word as shown on screen (e.g. MuteAid)" />
        <input id="pRuleSpoken" type="text" placeholder="How to say it (optional, e.g. Mute, Aid)" />
        <label class="setting-row">
          <span class="setting-sub">Speak slower & clearly (emphasize)</span>
          <input id="pRuleSlow" type="checkbox" checked />
        </label>
        <div>
          <div class="setting-sub">Emphasis speed: <strong id="pRuleSpeedVal">78%</strong></div>
          <input id="pRuleSpeed" type="range" min="0.55" max="0.95" step="0.05" value="0.78" />
        </div>
        <button id="pRuleAdd" class="btn-outline">＋ Save Pronunciation Rule</button>
      </div>

      <div class="section-heading">Display & Accessibility</div>
      <div class="h-strip">
        <button class="chip ${state.settings.theme === 'dark' ? 'active' : ''}" data-theme="dark">Dark</button>
        <button class="chip ${state.settings.theme === 'light' ? 'active' : ''}" data-theme="light">Light</button>
        <button class="chip ${state.settings.theme === 'system' ? 'active' : ''}" data-theme="system">System</button>
      </div>
      <label class="setting-row"><span class="setting-title">Large Print</span><input id="sLarge" type="checkbox" ${state.settings.largePrint ? 'checked' : ''} /></label>
      <label class="setting-row"><span class="setting-title">Word Dividers</span><input id="sDiv" type="checkbox" ${state.settings.wordDividers ? 'checked' : ''} /></label>
      <label class="setting-row"><span class="setting-title">Auto-Clear After Speaking</span><input id="sClear" type="checkbox" ${state.settings.autoClear ? 'checked' : ''} /></label>
      <label class="setting-row"><span class="setting-title">Saved Phrases: Speak on Tap</span><input id="sTapSpeak" type="checkbox" ${state.settings.tapSpeaks ? 'checked' : ''} /></label>

      <div class="section-heading">Attention Alert</div>
      <div class="h-strip">
        <button class="chip ${state.settings.attentionSound === 'chime' ? 'active' : ''}" data-asnd="chime">Gentle Chime</button>
        <button class="chip ${state.settings.attentionSound === 'double' ? 'active' : ''}" data-asnd="double">Double Bell</button>
        <button class="chip ${state.settings.attentionSound === 'clear' ? 'active' : ''}" data-asnd="clear">Clear Alert</button>
      </div>
      <label class="setting-row"><span class="setting-title">Visual Screen Flash on Alert</span><input id="sFlash" type="checkbox" ${state.settings.attentionFlash ? 'checked' : ''} /></label>

      <div class="section-heading">Offline Storage Cleanup &amp; Sharing</div>
      <button id="sOpenShareQr" class="btn-primary" style="width:100%;height:42px;font-size:0.92rem;">📱 Share MuteAid (QR Code for ${escapeHtml(langObj.native)})</button>
      <button id="sOpenCleanup" class="btn-outline" style="width:100%;">🧹 Clean Up Downloaded Voices & Phrases</button>

      <div class="section-heading">Personal Vocabulary & Guide</div>
      <div style="display:flex;gap:8px;">
        <input id="sCustomWord" type="text" placeholder="Add custom name or word" style="flex:1;" />
        <button id="sAddWord" class="btn-tonal">＋</button>
      </div>
      <button id="sOpenGlossary" class="btn-outline">📖 ${ui().glossary}</button>
      <a href="privacy-policy.html" target="_blank" class="btn-outline" style="text-decoration:none;">🛡️ Privacy Policy (Zero Data Collected)</a>
    `, (sheet) => {
      sheet.querySelector('#mClose').onclick = closeModal;
      sheet.querySelectorAll('[data-vengine]').forEach(b => b.onclick = () => {
        if (!state.settings.voiceEngineByLang) state.settings.voiceEngineByLang = {};
        state.settings.voiceEngineByLang[langCode] = b.dataset.vengine;
        persistSettings();
        render();
        openSettingsModal();
        speakText((PACKS[langCode] || PACKS.en).preview, false);
      });
      sheet.querySelectorAll('[data-hyvar]').forEach(b => b.onclick = () => {
        state.settings.armenianVariant = b.dataset.hyvar;
        persistSettings();
        openSettingsModal();
        speakText((PACKS.hy || PACKS.en).preview, false);
      });
      const dlNeuralBtn = sheet.querySelector('#sDlNeural');
      if (dlNeuralBtn) dlNeuralBtn.onclick = async () => {
        dlNeuralBtn.disabled = true;
        dlNeuralBtn.textContent = 'Downloading...';
        await startNeuralDownload(langCode, true);
        openSettingsModal();
      };
      const delNeuralBtn = sheet.querySelector('#sDelNeural');
      if (delNeuralBtn) delNeuralBtn.onclick = async () => {
        await NeuralTTS.deleteCached(langCode);
        if (state.settings.voiceEngineByLang && state.settings.voiceEngineByLang[langCode] === 'neural') {
          delete state.settings.voiceEngineByLang[langCode];
          persistSettings();
        }
        showToast(`Deleted 109 MB ${langObj.name} cache — switched to ⚡ Instant Offline!`);
        render();
        openSettingsModal();
      };
      sheet.querySelector('#sVoice').onchange = (e) => {
        if (e.target.value) state.settings.voiceByLang[langCode] = e.target.value;
        else delete state.settings.voiceByLang[langCode];
        persistSettings();
        speakText((PACKS[langCode] || PACKS.en).preview, false);
      };
      sheet.querySelector('#sTestVoice').onclick = () => speakText((PACKS[langCode] || PACKS.en).preview, false);
      sheet.querySelector('#sRate').oninput = (e) => {
        state.settings.speechRate = parseFloat(e.target.value);
        sheet.querySelector('#sRateVal').textContent = state.settings.speechRate.toFixed(2) + 'x';
        persistSettings();
      };
      sheet.querySelector('#sPitch').oninput = (e) => {
        state.settings.pitch = parseFloat(e.target.value);
        sheet.querySelector('#sPitchVal').textContent = state.settings.pitch.toFixed(2) + 'x';
        persistSettings();
      };
      sheet.querySelectorAll('[data-smode]').forEach(b => b.onclick = () => { state.settings.speakMode = b.dataset.smode; persistSettings(); openSettingsModal(); });
      sheet.querySelectorAll('[data-ptest]').forEach(b => b.onclick = () => {
        const r = (state.settings.pronunciations || []).find(x => x.id === b.dataset.ptest);
        if (r) speakText(r.written, false);
      });
      sheet.querySelectorAll('[data-pdel]').forEach(b => b.onclick = () => {
        state.settings.pronunciations = (state.settings.pronunciations || []).filter(x => x.id !== b.dataset.pdel);
        persistSettings();
        openSettingsModal();
      });
      const speedSlider = sheet.querySelector('#pRuleSpeed');
      if (speedSlider) speedSlider.oninput = (e) => {
        sheet.querySelector('#pRuleSpeedVal').textContent = Math.round(parseFloat(e.target.value) * 100) + '%';
      };
      const addRuleBtn = sheet.querySelector('#pRuleAdd');
      if (addRuleBtn) addRuleBtn.onclick = () => {
        const written = sheet.querySelector('#pRuleWritten').value.trim();
        const spoken = sheet.querySelector('#pRuleSpoken').value.trim() || written;
        const slow = sheet.querySelector('#pRuleSlow').checked;
        const speedFactor = parseFloat(sheet.querySelector('#pRuleSpeed').value) || 0.78;
        if (!written) { showToast('Enter the word as written first.'); return; }
        const list = (state.settings.pronunciations || []).filter(x => x.written.toLowerCase() !== written.toLowerCase());
        list.push({ id: uid(), written, spoken, slow, speedFactor });
        state.settings.pronunciations = list;
        persistSettings();
        showToast(`Saved pronunciation for "${written}"`);
        speakText(written, false);
        openSettingsModal();
      };
      sheet.querySelectorAll('[data-theme]').forEach(b => b.onclick = () => { state.settings.theme = b.dataset.theme; persistSettings(); applyThemeAndDirection(); openSettingsModal(); });
      sheet.querySelector('#sLarge').onchange = (e) => { state.settings.largePrint = e.target.checked; persistSettings(); render(); };
      sheet.querySelector('#sDiv').onchange = (e) => { state.settings.wordDividers = e.target.checked; persistSettings(); render(); };
      sheet.querySelector('#sClear').onchange = (e) => { state.settings.autoClear = e.target.checked; persistSettings(); };
      sheet.querySelector('#sTapSpeak').onchange = (e) => { state.settings.tapSpeaks = e.target.checked; persistSettings(); };
      sheet.querySelectorAll('[data-asnd]').forEach(b => b.onclick = () => { state.settings.attentionSound = b.dataset.asnd; persistSettings(); triggerAttentionAlert(); openSettingsModal(); });
      sheet.querySelector('#sFlash').onchange = (e) => { state.settings.attentionFlash = e.target.checked; persistSettings(); };
      sheet.querySelector('#sAddWord').onclick = () => {
        const w = sheet.querySelector('#sCustomWord').value.trim();
        if (!w) return;
        if (!state.model.custom.includes(w)) state.model.custom.push(w);
        persistModel();
        sheet.querySelector('#sCustomWord').value = '';
        showToast(`Added "${w}"`);
        render();
      };
      sheet.querySelector('#sOpenShareQr').onclick = () => openShareQrModal(langCode);
      sheet.querySelector('#sOpenCleanup').onclick = openLanguageCleanupModal;
      sheet.querySelector('#sOpenGlossary').onclick = openGlossaryModal;
    });
  }

  function openShareQrModal(selectedKey = state.settings.spokenLang) {
    const isAndroid = selectedKey === 'android';
    const isAbout = selectedKey === 'about';
    const langObj = (!isAndroid && !isAbout) ? getLang(selectedKey) : null;
    const qrSrc = `promo/qr/qr-${selectedKey}.svg`;
    const shareUrl = isAndroid
      ? 'https://github.com/wkbode-sys/MuteAid/releases/download/v2.0.10/MuteAid-v2.0.10.apk'
      : isAbout
      ? 'https://wkbode-sys.github.io/MuteAid/about.html'
      : `https://wkbode-sys.github.io/MuteAid/?lang=${selectedKey}`;
    const title = isAndroid
      ? '🤖 Android App (v2.0.10 APK)'
      : isAbout
      ? '📖 Project Overview & Guide'
      : `${langObj.flag} ${langObj.name}${langObj.name !== langObj.native ? ` (${langObj.native})` : ''}`;

    openModal(`
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <strong>📱 Share MuteAid (QR Code)</strong>
        <button id="mClose" class="icon-btn">✕</button>
      </div>
      <div class="setting-sub">Let a friend scan this QR code with their phone camera to open MuteAid directly in the chosen language:</div>
      <div class="h-strip">
        ${LANGUAGES.map(l => `<button class="chip ${selectedKey === l.code ? 'active' : ''}" data-qrkey="${l.code}">${l.flag} ${l.native}</button>`).join('')}
        <button class="chip ${isAndroid ? 'active' : ''}" data-qrkey="android">🤖 Android APK</button>
        <button class="chip ${isAbout ? 'active' : ''}" data-qrkey="about">📖 Overview</button>
      </div>
      <div class="card" style="align-items:center;text-align:center;padding:16px;gap:10px;background:#FFFFFF;color:#0B1B2B;">
        <strong style="font-size:1rem;">${escapeHtml(title)}</strong>
        <img src="${qrSrc}" alt="QR Code for ${escapeAttr(title)}" style="width:210px;height:210px;display:block;border-radius:10px;" />
        <div style="font-family:monospace;font-size:0.75rem;word-break:break-all;color:#0E7480;">${escapeHtml(shareUrl)}</div>
      </div>
      <div style="display:flex;gap:8px;">
        <button id="qCopyUrl" class="btn-primary" style="flex:1;height:40px;font-size:0.88rem;">📋 Copy Link</button>
        <a href="qr.html" target="_blank" class="btn-outline" style="text-decoration:none;height:40px;font-size:0.84rem;">🖨️ All 14 QR Codes</a>
      </div>
    `, (sheet) => {
      sheet.querySelector('#mClose').onclick = closeModal;
      sheet.querySelectorAll('[data-qrkey]').forEach(b => b.onclick = () => openShareQrModal(b.dataset.qrkey));
      sheet.querySelector('#qCopyUrl').onclick = () => {
        if (navigator.clipboard) {
          navigator.clipboard.writeText(shareUrl).then(() => showToast('Link copied!'));
        } else {
          showToast(shareUrl);
        }
      };
    });
  }

  function openGlossaryModal() {
    openModal(`
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <div class="brand">
          <img src="icons/icon-192.png" alt="MuteAid" />
          <div>
            <strong>MuteAid Plain-Language Guide</strong>
            <div class="setting-sub">Your voice through your device. Be heard.</div>
          </div>
        </div>
        <button id="mClose" class="icon-btn">✕</button>
      </div>
      ${GLOSSARY.map(g => `
        <div class="card" style="padding:10px;gap:4px;">
          <div class="setting-title">${escapeHtml(g.term)}</div>
          <div class="setting-sub">${escapeHtml(g.def)}</div>
        </div>
      `).join('')}
    `, (sheet) => {
      sheet.querySelector('#mClose').onclick = closeModal;
    });
  }

  // --- Show Large Overlay ---
  function openShowLarge() {
    const ov = document.getElementById('showLargeOverlay');
    const txt = (state.inputText.trim() || (state.history[0] && state.history[0].text) || 'I have lost my voice.');
    const el = document.getElementById('showLargeText');
    el.textContent = txt;
    el.style.fontSize = txt.length <= 20 ? '3.4rem' : txt.length <= 50 ? '2.5rem' : '1.9rem';
    el.dir = getLang(state.settings.spokenLang).rtl ? 'rtl' : 'ltr';
    ov.classList.remove('hidden');
  }

  document.getElementById('btnShowLarge').onclick = openShowLarge;
  document.getElementById('btnCloseLarge').onclick = () => document.getElementById('showLargeOverlay').classList.add('hidden');
  document.getElementById('btnFlipLarge').onclick = () => {
    state.largeFlipped = !state.largeFlipped;
    document.getElementById('showLargeText').classList.toggle('flipped', state.largeFlipped);
  };
  document.getElementById('btnContrastLarge').onclick = () => {
    state.largeContrast = (state.largeContrast + 1) % 3;
    const ov = document.getElementById('showLargeOverlay');
    ov.classList.toggle('contrast-light', state.largeContrast === 1);
    ov.classList.toggle('contrast-yellow', state.largeContrast === 2);
  };
  document.getElementById('btnSpeakLarge').onclick = () => speakText(document.getElementById('showLargeText').textContent, false);

  // --- Write / Draw Pad (Finger & Apple Pencil) ---
  const drawState = { strokes: [], current: null, color: '#0C1F3A', width: 9, flipped: false };
  const canvas = document.getElementById('drawCanvas');
  const ctx2d = canvas.getContext('2d');

  function resizeCanvas() {
    const wrap = document.getElementById('drawCanvasWrap');
    const dpr = window.devicePixelRatio || 1;
    canvas.width = wrap.clientWidth * dpr;
    canvas.height = wrap.clientHeight * dpr;
    ctx2d.setTransform(dpr, 0, 0, dpr, 0, 0);
    redrawCanvas();
  }

  function redrawCanvas() {
    ctx2d.clearRect(0, 0, canvas.width, canvas.height);
    const all = drawState.current ? [...drawState.strokes, drawState.current] : drawState.strokes;
    all.forEach(st => {
      if (!st.pts.length) return;
      ctx2d.strokeStyle = st.color;
      ctx2d.lineWidth = st.width;
      ctx2d.lineCap = 'round';
      ctx2d.lineJoin = 'round';
      ctx2d.beginPath();
      ctx2d.moveTo(st.pts[0].x, st.pts[0].y);
      if (st.pts.length === 1) ctx2d.lineTo(st.pts[0].x + 0.1, st.pts[0].y + 0.1);
      for (let i = 1; i < st.pts.length; i++) ctx2d.lineTo(st.pts[i].x, st.pts[i].y);
      ctx2d.stroke();
    });
  }

  function canvasPt(e) {
    const rect = canvas.getBoundingClientRect();
    let x = e.clientX - rect.left;
    let y = e.clientY - rect.top;
    if (drawState.flipped) { x = rect.width - x; y = rect.height - y; }
    return { x, y };
  }

  canvas.addEventListener('pointerdown', (e) => {
    canvas.setPointerCapture(e.pointerId);
    drawState.current = { color: drawState.color, width: drawState.width, pts: [canvasPt(e)] };
    redrawCanvas();
  });
  canvas.addEventListener('pointermove', (e) => {
    if (!drawState.current) return;
    drawState.current.pts.push(canvasPt(e));
    redrawCanvas();
  });
  const endStroke = () => {
    if (drawState.current) {
      drawState.strokes.push(drawState.current);
      drawState.current = null;
      redrawCanvas();
    }
  };
  canvas.addEventListener('pointerup', endStroke);
  canvas.addEventListener('pointercancel', endStroke);

  document.getElementById('btnDrawPad').onclick = () => {
    document.getElementById('drawPadOverlay').classList.remove('hidden');
    requestAnimationFrame(resizeCanvas);
  };
  document.getElementById('btnCloseDraw').onclick = () => document.getElementById('drawPadOverlay').classList.add('hidden');
  document.getElementById('btnUndoDraw').onclick = () => { drawState.strokes.pop(); redrawCanvas(); };
  document.getElementById('btnClearDraw').onclick = () => { drawState.strokes = []; redrawCanvas(); };
  document.getElementById('btnFlipDraw').onclick = () => {
    drawState.flipped = !drawState.flipped;
    document.getElementById('drawCanvasWrap').classList.toggle('flipped', drawState.flipped);
  };
  document.querySelectorAll('#drawColors .color-dot').forEach(b => b.onclick = () => {
    drawState.color = b.dataset.color;
    document.querySelectorAll('#drawColors .color-dot').forEach(x => x.classList.toggle('selected', x === b));
  });
  document.querySelectorAll('#drawWidths .chip').forEach(b => b.onclick = () => {
    drawState.width = parseFloat(b.dataset.width);
    document.querySelectorAll('#drawWidths .chip').forEach(x => x.classList.toggle('active', x === b));
  });

  // Topbar & Bottom Nav bindings
  document.getElementById('btnAlert').onclick = triggerAttentionAlert;
  document.getElementById('btnSettings').onclick = openSettingsModal;
  document.querySelectorAll('.nav-item').forEach(b => b.onclick = () => { state.tab = b.dataset.tab; render(); });

  // Smart iOS Safari Install Banner
  const isStandalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
  const isIos = /iPad|iPhone|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
  if (isIos && !isStandalone && !localStorage.getItem('muteaid_dismiss_ios_banner')) {
    document.getElementById('iosInstallBanner').classList.remove('hidden');
  }
  document.getElementById('btnDismissInstall').onclick = () => {
    document.getElementById('iosInstallBanner').classList.add('hidden');
    localStorage.setItem('muteaid_dismiss_ios_banner', '1');
  };

  // Register Offline Service Worker
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    });
  }

  function escapeHtml(s) {
    return String(s || '').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
  }
  function escapeAttr(s) {
    return escapeHtml(s).replace(/"/g,'&quot;');
  }

  render();
  if (NeuralTTS) {
    NeuralTTS.refreshCacheStatus().then(() => render());
  }
})();
