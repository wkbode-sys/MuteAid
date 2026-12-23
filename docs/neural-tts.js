// MuteAid In-Browser Offline Neural TTS Engine (Meta MMS-TTS VITS via ONNX Runtime Web)
// 100% client-side, zero backend, cached offline in browser Cache API after first download.
window.MuteAidNeuralTTS = (() => {
  const MODEL_CACHE = 'muteaid-neural-models-v1';
  const ORT_CDN = 'https://cdn.jsdelivr.net/npm/onnxruntime-web@1.20.1/dist/';

  const MODELS = {
    hy: {
      id: 'mms-tts-hyw',
      lang: 'hy',
      name: 'Armenian Neural (Meta MMS)',
      sizeLabel: '~109 MB',
      sampleRate: 16000,
      modelUrl: 'https://huggingface.co/willwade/mms-tts-multilingual-models-onnx/resolve/main/hyw/model.onnx',
      tokensUrl: 'https://huggingface.co/willwade/mms-tts-multilingual-models-onnx/resolve/main/hyw/tokens.txt'
    },
    fa: {
      id: 'mms-tts-fas',
      lang: 'fa',
      name: 'Persian / Farsi Neural (Meta MMS)',
      sizeLabel: '~109 MB',
      sampleRate: 16000,
      modelUrl: 'https://huggingface.co/willwade/mms-tts-multilingual-models-onnx/resolve/main/fas/model.onnx',
      tokensUrl: 'https://huggingface.co/willwade/mms-tts-multilingual-models-onnx/resolve/main/fas/tokens.txt'
    },
    am: {
      id: 'mms-tts-amh',
      lang: 'am',
      name: 'Amharic Neural (Meta MMS)',
      sizeLabel: '~109 MB',
      sampleRate: 16000,
      modelUrl: 'https://huggingface.co/hadamard-2/mms-tts-amh-onnx/resolve/main/model.onnx',
      tokensUrl: 'https://huggingface.co/hadamard-2/mms-tts-amh-onnx/resolve/main/tokens.txt'
    }
  };

  // Deterministic Ge'ez / Ethiopic -> Latin (uroman-style) converter for Meta MMS Amharic
  const ETHIOPIC_BASE = {
    0x1200: 'h',  0x1208: 'l',  0x1210: 'h',  0x1218: 'm',  0x1220: 's',
    0x1228: 'r',  0x1230: 's',  0x1238: 'sh', 0x1240: 'q',  0x1248: 'qw',
    0x1250: 'q',  0x1258: 'qw', 0x1260: 'b',  0x1268: 'v',  0x1270: 't',
    0x1278: 'ch', 0x1280: 'h',  0x1288: 'hw', 0x1290: 'n',  0x1298: 'ny',
    0x12A0: '',   0x12A8: 'k',  0x12B0: 'kw', 0x12B8: 'h',  0x12C0: 'hw',
    0x12C8: 'w',  0x12D0: '',   0x12D8: 'z',  0x12E0: 'zh', 0x12E8: 'y',
    0x12F0: 'd',  0x12F8: 'j',  0x1300: 'j',  0x1308: 'g',  0x1310: 'gw',
    0x1318: 'g',  0x1320: 't',  0x1328: 'ch', 0x1330: 'p',  0x1338: 'ts',
    0x1340: 'ts', 0x1348: 'f',  0x1350: 'p'
  };
  const ETHIOPIC_VOWELS = ['e', 'u', 'i', 'a', 'e', '', 'o', 'wa'];
  const ETHIOPIC_VOWEL_ONLY = ['a', 'u', 'i', 'a', 'e', 'e', 'o', 'wa'];

  function ethiopicToLatin(text) {
    let out = '';
    for (const ch of String(text || '')) {
      const cp = ch.codePointAt(0);
      if (cp >= 0x1200 && cp <= 0x1357) {
        const base = cp - (cp % 8);
        const order = cp % 8;
        if (Object.prototype.hasOwnProperty.call(ETHIOPIC_BASE, base)) {
          const cons = ETHIOPIC_BASE[base];
          if (cons === '') {
            out += ETHIOPIC_VOWEL_ONLY[order] || 'a';
          } else if (base === 0x1200 || base === 0x1210 || base === 0x1280) {
            out += cons + (order === 0 ? 'a' : (ETHIOPIC_VOWELS[order] || ''));
          } else {
            out += cons + (ETHIOPIC_VOWELS[order] || '');
          }
          continue;
        }
      }
      if (cp === 0x1361 || cp === 0x1362 || cp === 0x1363) {
        out += ' ';
      } else {
        out += ch;
      }
    }
    return out;
  }

  function normalizeTextForLang(text, langCode) {
    let s = String(text || '').trim();
    if (!s) return '';
    if (langCode === 'hy') {
      // Decompose Eastern Armenian ligature և -> եւ (both are in hyw/tokens.txt)
      s = s.replace(/և/g, 'եւ').replace(/Եւ/g, 'եւ').replace(/[։՝՞՜]/g, ' ');
    } else if (langCode === 'fa') {
      // Replace zero-width joiners with spaces and clean punctuation
      s = s.replace(/[\u200C\u200D]/g, ' ').replace(/[؟،؛]/g, ' ');
    } else if (langCode === 'am') {
      s = ethiopicToLatin(s);
    }
    return s.replace(/\s+/g, ' ').trim();
  }

  function parseTokens(txt) {
    const map = new Map();
    const lines = String(txt || '').split(/\r?\n/);
    for (const raw of lines) {
      if (!raw) continue;
      // Handle space token lines like "  35" or " 35"
      const m = raw.match(/^(.)\s+(\d+)\s*$/u);
      if (m) {
        map.set(m[1], parseInt(m[2], 10));
      } else {
        const mSpace = raw.match(/^\s+(\d+)\s*$/);
        if (mSpace) map.set(' ', parseInt(mSpace[1], 10));
      }
    }
    return map;
  }

  let ortPromise = null;
  function loadOrt() {
    if (window.ort) return Promise.resolve(window.ort);
    if (ortPromise) return ortPromise;
    ortPromise = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      // WebGPU + WASM SIMD bundle: uses GPU on Edge/Chrome/Mac when available (5-15x faster), falls back to WASM
      script.src = ORT_CDN + 'ort.webgpu.min.js';
      script.async = true;
      script.onload = () => {
        if (!window.ort) {
          ortPromise = null;
          reject(new Error('ONNX Runtime failed to initialize.'));
          return;
        }
        window.ort.env.wasm.wasmPaths = ORT_CDN;
        window.ort.env.wasm.numThreads = 1;
        window.ort.env.wasm.simd = true;
        resolve(window.ort);
      };
      script.onerror = () => {
        ortPromise = null;
        reject(new Error('Could not load ONNX Runtime Web (check internet connection on first use).'));
      };
      document.head.appendChild(script);
    });
    return ortPromise;
  }

  async function createFastSession(ort, modelBytes) {
    // Try WebGPU hardware acceleration first (huge speedup on Windows Edge/Chrome & modern Macs), fall back cleanly to WASM
    if (typeof navigator !== 'undefined' && navigator.gpu) {
      try {
        return await ort.InferenceSession.create(modelBytes, {
          executionProviders: ['webgpu', 'wasm']
        });
      } catch {}
    }
    return await ort.InferenceSession.create(modelBytes, {
      executionProviders: ['wasm']
    });
  }

  const cachedState = {}; // langCode -> boolean
  const sessions = {};    // langCode -> { session, tokenMap, sampleRate }
  const loadingState = {}; // langCode -> { active, pct, text }
  const audioClipCache = new Map(); // "lang|speed|text" -> { samples, sampleRate } for instant replay!
  let audioCtx = null;
  let activeSource = null;

  function getModelInfo(langCode) {
    return MODELS[langCode] || null;
  }

  function getLoadingState(langCode) {
    return loadingState[langCode] || null;
  }

  async function refreshCacheStatus() {
    if (!('caches' in window)) return cachedState;
    try {
      const cache = await caches.open(MODEL_CACHE);
      for (const code of Object.keys(MODELS)) {
        const m = MODELS[code];
        const hitModel = await cache.match(m.modelUrl);
        const hitTokens = await cache.match(m.tokensUrl);
        cachedState[code] = !!(hitModel && hitTokens);
      }
    } catch {}
    return cachedState;
  }

  function isCached(langCode) {
    return !!cachedState[langCode];
  }

  function isLoaded(langCode) {
    return !!sessions[langCode];
  }

  async function fetchWithProgress(url, onProgress) {
    const resp = await fetch(url, { mode: 'cors' });
    if (!resp.ok) throw new Error(`Download failed (HTTP ${resp.status})`);
    const total = parseInt(resp.headers.get('content-length') || '0', 10);
    if (!resp.body || !resp.body.getReader) {
      const buf = await resp.arrayBuffer();
      if (onProgress) onProgress(buf.byteLength, total || buf.byteLength);
      return buf;
    }
    const reader = resp.body.getReader();
    const chunks = [];
    let received = 0;
    let lastEmit = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      chunks.push(value);
      received += value.byteLength;
      const now = Date.now();
      if (onProgress && now - lastEmit > 160) {
        lastEmit = now;
        onProgress(received, total);
      }
    }
    if (onProgress) onProgress(received, total || received);
    const merged = new Uint8Array(received);
    let offset = 0;
    for (const c of chunks) {
      merged.set(c, offset);
      offset += c.byteLength;
    }
    return merged.buffer;
  }

  async function downloadModel(langCode, onUpdate) {
    const info = MODELS[langCode];
    if (!info) throw new Error('No built-in neural model for this language.');
    if (loadingState[langCode]?.active) return;

    const emit = (pct, text) => {
      loadingState[langCode] = { active: true, pct, text };
      if (onUpdate) onUpdate(loadingState[langCode]);
    };

    try {
      emit(2, `Downloading ${info.name} dictionary...`);
      const tokensResp = await fetch(info.tokensUrl, { mode: 'cors' });
      if (!tokensResp.ok) throw new Error(`Dictionary download failed (HTTP ${tokensResp.status})`);
      const tokensText = await tokensResp.text();

      emit(5, `Downloading ${info.name} (${info.sizeLabel})...`);
      const modelBuf = await fetchWithProgress(info.modelUrl, (got, tot) => {
        const mb = (got / (1024 * 1024)).toFixed(1);
        const totMb = tot > 0 ? (tot / (1024 * 1024)).toFixed(0) : '109';
        const pct = tot > 0 ? Math.min(92, Math.round(5 + (got / tot) * 87)) : 50;
        emit(pct, `Downloading ${info.name}: ${mb} / ${totMb} MB...`);
      });

      emit(94, 'Saving voice offline in browser cache...');
      if ('caches' in window) {
        const cache = await caches.open(MODEL_CACHE);
        await cache.put(info.tokensUrl, new Response(tokensText, { headers: { 'Content-Type': 'text/plain; charset=utf-8' } }));
        await cache.put(info.modelUrl, new Response(modelBuf.slice(0), { headers: { 'Content-Type': 'application/octet-stream' } }));
        cachedState[langCode] = true;
      }

      emit(97, 'Initializing neural voice engine...');
      const ort = await loadOrt();
      const session = await createFastSession(ort, new Uint8Array(modelBuf));
      sessions[langCode] = {
        session,
        tokenMap: parseTokens(tokensText),
        sampleRate: info.sampleRate
      };
      cachedState[langCode] = true;
      delete loadingState[langCode];
      if (onUpdate) onUpdate({ active: false, pct: 100, text: 'Ready offline!' });
      return true;
    } catch (err) {
      delete loadingState[langCode];
      if (onUpdate) onUpdate({ active: false, pct: 0, error: err.message || String(err) });
      throw err;
    }
  }

  async function ensureSession(langCode, onUpdate) {
    if (sessions[langCode]) return sessions[langCode];
    const info = MODELS[langCode];
    if (!info) throw new Error('No built-in neural model for this language.');

    if ('caches' in window) {
      const cache = await caches.open(MODEL_CACHE);
      const cachedModel = await cache.match(info.modelUrl);
      const cachedTokens = await cache.match(info.tokensUrl);
      if (cachedModel && cachedTokens) {
        loadingState[langCode] = { active: true, pct: 80, text: `Loading cached ${info.name}...` };
        if (onUpdate) onUpdate(loadingState[langCode]);
        try {
          const [ort, modelBuf, tokensText] = await Promise.all([
            loadOrt(),
            cachedModel.arrayBuffer(),
            cachedTokens.text()
          ]);
          const session = await createFastSession(ort, new Uint8Array(modelBuf));
          sessions[langCode] = {
            session,
            tokenMap: parseTokens(tokensText),
            sampleRate: info.sampleRate
          };
          cachedState[langCode] = true;
          delete loadingState[langCode];
          if (onUpdate) onUpdate({ active: false, pct: 100, text: 'Ready offline!' });
          return sessions[langCode];
        } catch (err) {
          delete loadingState[langCode];
          throw err;
        }
      }
    }
    throw new Error('Neural voice pack is not downloaded yet.');
  }

  async function deleteCached(langCode) {
    const info = MODELS[langCode];
    if (!info) return;
    if (sessions[langCode]) {
      try { await sessions[langCode].session.release(); } catch {}
      delete sessions[langCode];
    }
    if ('caches' in window) {
      const cache = await caches.open(MODEL_CACHE);
      await cache.delete(info.modelUrl);
      await cache.delete(info.tokensUrl);
    }
    cachedState[langCode] = false;
  }

  function stop() {
    if (activeSource) {
      try { activeSource.stop(); } catch {}
      try { activeSource.disconnect(); } catch {}
      activeSource = null;
    }
  }

  async function synthesize(text, langCode, speed = 1.0, onUpdate) {
    const clean = normalizeTextForLang(text, langCode);
    const clampedSpeed = Math.min(1.8, Math.max(0.5, speed || 1.0));
    const cacheKey = `${langCode}|${clampedSpeed.toFixed(2)}|${clean}`;
    if (audioClipCache.has(cacheKey)) {
      return audioClipCache.get(cacheKey);
    }

    const engine = await ensureSession(langCode, onUpdate);
    const ort = await loadOrt();
    const ids = [0n]; // add_blank = 1, blank_id = 0 (matches Sherpa-ONNX / Meta MMS VITS)

    for (const ch of clean) {
      let id = engine.tokenMap.get(ch);
      if (id === undefined) id = engine.tokenMap.get(ch.toLowerCase());
      if (id !== undefined) {
        ids.push(BigInt(id));
        ids.push(0n);
      }
    }

    if (ids.length <= 1) {
      throw new Error('No pronounceable characters found for this neural voice.');
    }

    const feeds = {
      x: new ort.Tensor('int64', BigInt64Array.from(ids), [1, ids.length]),
      x_length: new ort.Tensor('int64', BigInt64Array.from([BigInt(ids.length)]), [1]),
      noise_scale: new ort.Tensor('float32', Float32Array.from([0.667]), [1]),
      length_scale: new ort.Tensor('float32', Float32Array.from([1.0 / clampedSpeed]), [1]),
      noise_scale_w: new ort.Tensor('float32', Float32Array.from([0.8]), [1])
    };

    const result = await engine.session.run(feeds);
    const outTensor = result.y || Object.values(result)[0];
    const clip = { samples: new Float32Array(outTensor.data), sampleRate: engine.sampleRate };
    if (audioClipCache.size >= 60) {
      const oldestKey = audioClipCache.keys().next().value;
      if (oldestKey) audioClipCache.delete(oldestKey);
    }
    audioClipCache.set(cacheKey, clip);
    return clip;
  }

  function unlockAudio() {
    try {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return;
      if (!audioCtx) audioCtx = new AC();
      if (audioCtx.state === 'suspended') audioCtx.resume().catch(() => {});
    } catch {}
  }

  function playPcm(samples, sampleRate, pitch = 1.0, volume = 1.0) {
    return new Promise((resolve) => {
      stop();
      unlockAudio();
      if (!audioCtx) { resolve(); return; }

      const buffer = audioCtx.createBuffer(1, samples.length, sampleRate);
      buffer.getChannelData(0).set(samples);

      const src = audioCtx.createBufferSource();
      src.buffer = buffer;
      src.playbackRate.value = Math.min(1.5, Math.max(0.6, pitch || 1.0));

      const gain = audioCtx.createGain();
      gain.gain.value = Math.min(1.2, Math.max(0.1, volume || 1.0));

      src.connect(gain);
      gain.connect(audioCtx.destination);
      activeSource = src;
      src.onended = () => {
        if (activeSource === src) activeSource = null;
        resolve();
      };
      src.start(0);
    });
  }

  return {
    MODELS,
    getModelInfo,
    getLoadingState,
    refreshCacheStatus,
    isCached,
    isLoaded,
    downloadModel,
    ensureSession,
    deleteCached,
    synthesize,
    playPcm,
    unlockAudio,
    stop,
    ethiopicToLatin
  };
})();
