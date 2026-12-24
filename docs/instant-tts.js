// MuteAid Instant Offline Voice Engine (eSpeak-NG WebAssembly via jsDelivr)
// ~3 MB one-time load (cached offline by Service Worker), speaks in < 30 ms across all 13 languages
// including Eastern Armenian (hy), Western Armenian (hyw), Persian/Farsi (fa), and Amharic (am).
window.MuteAidInstantTTS = (() => {
  const CDN_BASE = 'https://cdn.jsdelivr.net/npm/@echogarden/espeak-ng-emscripten@0.3.5/';
  const VOICE_MAP = {
    en: 'en-us',
    'nl-be': 'nl',
    nl: 'nl',
    fr: 'fr',
    de: 'de',
    pt: 'pt-br',
    it: 'it',
    ru: 'ru',
    hy: 'hy',
    hyw: 'hyw',
    am: 'am',
    zh: 'cmn',
    ja: 'ja',
    tr: 'tr',
    fa: 'fa'
  };

  let initPromise = null;
  let worker = null;
  let ready = false;
  let loading = false;
  let audioCtx = null;
  let activeSource = null;

  function isReady() { return ready && !!worker; }
  function isLoading() { return loading; }

  function unlockAudio() {
    try {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return;
      if (!audioCtx) audioCtx = new AC();
      if (audioCtx.state === 'suspended') audioCtx.resume().catch(() => {});
    } catch {}
  }

  async function init(onStatus) {
    if (worker) return worker;
    if (initPromise) return initPromise;
    loading = true;
    if (onStatus) onStatus('Loading Instant Offline Voice (~3 MB)...');
    initPromise = (async () => {
      try {
        const mod = await import(CDN_BASE + 'espeak-ng.js');
        const EspeakInitializer = mod.default || mod;
        const m = await EspeakInitializer({
          locateFile: (path) => CDN_BASE + path
        });
        worker = new m.eSpeakNGWorker();
        ready = true;
        loading = false;
        if (onStatus) onStatus('Instant Offline Voice ready!');
        return worker;
      } catch (err) {
        loading = false;
        initPromise = null;
        throw err;
      }
    })();
    return initPromise;
  }

  function stop() {
    if (activeSource) {
      try { activeSource.stop(); } catch {}
      try { activeSource.disconnect(); } catch {}
      activeSource = null;
    }
  }

  async function synthesize(text, langCode, speed = 1.0, pitch = 1.0, armenianVariant = 'hy') {
    const w = await init();
    const voiceKey = (langCode === 'hy' && armenianVariant === 'hyw') ? 'hyw' : langCode;
    const voiceId = VOICE_MAP[voiceKey] || 'en-us';
    w.set_voice(voiceId);

    // eSpeak-NG C++ units: rate = WPM (normal ~165-175), pitch = 0..99 (normal 50), volume = 100
    const wpm = Math.min(320, Math.max(80, Math.round(160 * (speed || 1.0))));
    const pitchVal = Math.min(95, Math.max(10, Math.round(50 * (pitch || 1.0))));
    w.set_rate(wpm);
    w.set_pitch(pitchVal);
    w.set_range(55);

    const chunks = [];
    let totalLen = 0;
    w.synthesize(String(text || '').trim(), (samples) => {
      if (samples && samples.length > 0) {
        const f32 = new Float32Array(samples.length);
        for (let i = 0; i < samples.length; i++) {
          f32[i] = samples[i] / 32768.0;
        }
        chunks.push(f32);
        totalLen += f32.length;
      }
      return 0;
    });

    if (totalLen === 0) {
      throw new Error('Instant Offline Voice produced no audio for this text.');
    }

    const merged = new Float32Array(totalLen);
    let offset = 0;
    for (const c of chunks) {
      merged.set(c, offset);
      offset += c.length;
    }
    return { samples: merged, sampleRate: 22050 };
  }

  function playPcm(samples, sampleRate = 22050, volume = 1.0) {
    return new Promise((resolve) => {
      stop();
      unlockAudio();
      if (!audioCtx) { resolve(); return; }

      const buffer = audioCtx.createBuffer(1, samples.length, sampleRate);
      buffer.getChannelData(0).set(samples);

      const src = audioCtx.createBufferSource();
      src.buffer = buffer;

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
    init,
    isReady,
    isLoading,
    unlockAudio,
    synthesize,
    playPcm,
    stop
  };
})();
