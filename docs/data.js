// MuteAid Web & iOS PWA — 12-Language Vocabulary, UI Strings, Bilingual Bridge, Transliteration & Glossary
window.MuteAidData = (() => {
  const LANGUAGES = [
    { code: 'en', name: 'English', native: 'English', bcp47: 'en-US', flag: '🇬🇧', rtl: false, spaces: true, translit: false },
    { code: 'nl-be', name: 'Flemish (Belgium)', native: 'Vlaams', bcp47: 'nl-BE', flag: '🇧🇪', rtl: false, spaces: true, translit: false },
    { code: 'nl', name: 'Dutch (Netherlands)', native: 'Nederlands', bcp47: 'nl-NL', flag: '🇳🇱', rtl: false, spaces: true, translit: false },
    { code: 'fr', name: 'French', native: 'Français', bcp47: 'fr-BE', flag: '🇫🇷', rtl: false, spaces: true, translit: false },
    { code: 'de', name: 'German', native: 'Deutsch', bcp47: 'de-DE', flag: '🇩🇪', rtl: false, spaces: true, translit: false },
    { code: 'pt', name: 'Portuguese', native: 'Português', bcp47: 'pt-BR', flag: '🇧🇷', rtl: false, spaces: true, translit: false },
    { code: 'it', name: 'Italian', native: 'Italiano', bcp47: 'it-IT', flag: '🇮🇹', rtl: false, spaces: true, translit: false },
    { code: 'ru', name: 'Russian', native: 'Русский', bcp47: 'ru-RU', flag: '🇷🇺', rtl: false, spaces: true, translit: true },
    { code: 'hy', name: 'Armenian', native: 'Հայերեն', bcp47: 'hy-AM', flag: '🇦🇲', rtl: false, spaces: true, translit: true },
    { code: 'am', name: 'Amharic', native: 'አማርኛ', bcp47: 'am-ET', flag: '🇪🇹', rtl: false, spaces: true, translit: true },
    { code: 'zh', name: 'Chinese', native: '中文', bcp47: 'zh-CN', flag: '🇨🇳', rtl: false, spaces: false, translit: true },
    { code: 'ja', name: 'Japanese', native: '日本語', bcp47: 'ja-JP', flag: '🇯🇵', rtl: false, spaces: false, translit: true },
    { code: 'tr', name: 'Turkish', native: 'Türkçe', bcp47: 'tr-TR', flag: '🇹🇷', rtl: false, spaces: true, translit: false },
    { code: 'fa', name: 'Persian', native: 'فارسی', bcp47: 'fa-IR', flag: '🇮🇷', rtl: true, spaces: true, translit: true }
  ];

  const CONTEXTS = [
    { id: 'everyday', emoji: '💬' },
    { id: 'faith', emoji: '🙏' },
    { id: 'home', emoji: '🏠' },
    { id: 'medical', emoji: '🩺' },
    { id: 'food', emoji: '☕' },
    { id: 'shopping', emoji: '🛒' },
    { id: 'urgent', emoji: '🚨' },
    { id: 'feelings', emoji: '🙂' },
    { id: 'work', emoji: '💼' }
  ];

  const WORD_ICONS = {
    yes: '✅', no: '❌', thank: '🙏', thanks: '🙏', please: '🙏', sorry: '😔',
    wait: '✋', hold: '✋', hello: '👋', hi: '👋', where: '📍', help: '🆘',
    water: '💧', tea: '🍵', coffee: '☕', check: '🧾', menu: '📋', honey: '🍯',
    praise: '🙌', god: '✨', pray: '🙏', amen: '🙏', bless: '✨', bible: '📖', church: '⛪',
    doctor: '🩺', pain: '🤕', medicine: '💊', throat: '🗣️', home: '🏠', phone: '📱',
    love: '❤️', happy: '😊', tired: '😴', stop: '🛑', emergency: '🚨'
  };

  // Cross-language concept rows for Bilingual Bridge Mode (dual-label tiles)
  const CONCEPT_KEYS = ['en','nl','fr','de','pt','it','ru','hy','am','zh','ja','tr','fa'];
  const CONCEPTS_RAW = [
    ['I','Ik','Je','Ich','Eu','Io','Я','Ես','እኔ','我','私','Ben','من'],
    ['You','Jij','Vous','Sie','Você','Tu','Вы','Դուք','አንተ','你','あなた','Sen','شما'],
    ['We','Wij','Nous','Wir','Nós','Noi','Мы','Մենք','እኛ','我们','私たち','Biz','ما'],
    ['Yes','Ja','Oui','Ja','Sim','Sì','Да','Այո','አዎ','是','はい','Evet','بله'],
    ['No','Nee','Non','Nein','Não','No','Нет','Ոչ','አይ','不是','いいえ','Hayır','نه'],
    ['Please','Alstublieft',"S'il vous plaît",'Bitte','Por favor','Per favore','Пожалуйста','Խնդրում եմ','እባክዎ','请','お願いします','Lütfen','لطفاً'],
    ['Thank','Dank','Merci','Danke','Obrigado','Grazie','Спасибо','Շնորհակալություն','አመሰግናለሁ','谢谢','ありがとう','Teşekkürler','ممنون'],
    ['Hello','Hallo','Bonjour','Hallo','Olá','Ciao','Привет','Բարև','ሰላም','你好','こんにちは','Merhaba','سلام'],
    ['Sorry','Sorry','Pardon','Entschuldigung','Desculpa','Scusa','Извините','Կներեք','ይቅርታ','对不起','すみません','Özür dilerim','ببخشید'],
    ['Help','Help','Aide','Hilfe','Ajuda','Aiuto','Помощь','Օգնություն','እርዳታ','帮助','助けて','Yardım','کمک'],
    ['Wait','Wacht','Attendez','Warten','Espere','Aspetta','Подождите','Սպասեք','ቆዩ','等一下','待って','Bekle','صبر کن'],
    ['Voice','Stem','Voix','Stimme','Voz','Voce','Голос','Ձայն','ድምፅ','声音','声','Ses','صدا'],
    ['Water','Water','Eau','Wasser','Água','Acqua','Вода','Ջուր','ውሃ','水','水','Su','آب'],
    ['Tea','Thee','Thé','Tee','Chá','Tè','Чай','Թեյ','ሻይ','茶','お茶','Çay','چای'],
    ['Coffee','Koffie','Café','Kaffee','Café','Caffè','Кофе','Սուրճ','ቡና','咖啡','コーヒー','Kahve','قهوه'],
    ['Warm','Warm','Chaud','Warm','Morno','Caldo','Тёплый','Տաք','ሙቅ','温热','温かい','Ilık','گرم'],
    ['Honey','Honing','Miel','Honig','Mel','Miele','Мёд','Մեղր','ማር','蜂蜜','はちみつ','Bal','عسل'],
    ['Doctor','Dokter','Médecin','Arzt','Médico','Medico','Врач','Բժիշկ','ዶክተር','医生','医者','Doktor','دکتر'],
    ['Pain','Pijn','Douleur','Schmerzen','Dor','Dolore','Боль','Ցավ','ህመም','痛','痛み','Ağrı','درد'],
    ['Throat','Keel','Gorge','Hals','Garganta','Gola','Горло','Կոկորդ','ጉሮሮ','喉咙','のど','Boğaz','گلو'],
    ['Medicine','Medicijn','Médicament','Medizin','Remédio','Medicina','Лекарство','Դեղ','መድኃኒት','药','薬','İlaç','دارو'],
    ['Home','Thuis','Maison','Zuhause','Casa','Casa','Дом','Տուն','ቤት','家','家','Ev','خانه'],
    ['God','God','Dieu','Gott','Deus','Dio','Бог','Աստված','እግዚአብሔር','上帝','神様','Tanrı','خدا'],
    ['Pray','Bidden','Prier','Beten','Orar','Pregare','Молиться','Աղոթել','ጸሎት','祷告','祈る','Dua','دعا'],
    ['Praise','Prijs','Louez','Lob','Louve','Lode','Слава','Փառք','ምስጋና','赞美','賛美','Övgü','ستایش'],
    ['Bible','Bijbel','Bible','Bibel','Bíblia','Bibbia','Библия','Աստվածաշունչ','መጽሐፍ ቅዱስ','圣经','聖書','İncil','کتاب مقدس'],
    ['Church','Kerk','Église','Kirche','Igreja','Chiesa','Церковь','Եկեղեցի','ቤተክርስቲያን','教会','教会','Kilise','کلیسا'],
    ['Amen','Amen','Amen','Amen','Amém','Amen','Аминь','Ամեն','አሜን','阿门','アーメン','Amin','آمین'],
    ['Bless','Zegene','Bénisse','Segne','Abençoe','Benedica','Благослови','Օրհնի','ይባርክ','祝福','祝福','Kutsasın','برکت'],
    ['Where','Waar','Où','Wo','Onde','Dove','Где','Որտեղ','የት','哪里','どこ','Nerede','کجا'],
    ['Now','Nu','Maintenant','Jetzt','Agora','Adesso','Сейчас','Հիմա','አሁን','现在','今','Şimdi','الان'],
    ['Today','Vandaag',"Aujourd'hui",'Heute','Hoje','Oggi','Сегодня','Այսօր','ዛሬ','今天','今日','Bugün','امروز'],
    ['Check','Rekening','Addition','Rechnung','Conta','Conto','Счёт','Հաշիվ','ሂሳብ','买单','お会計','Hesap','صورتحساب'],
    ['Emergency','Noodgeval','Urgence','Notfall','Emergência','Emergenza','Срочно','Շտապ','አስቸኳይ','紧急','緊急','Acil','اورژانسی'],
    ['Tired','Moe','Fatigué','Müde','Cansado','Stanco','Устал','Հոգնած','ደክሞኛል','累','疲れた','Yorgun','خسته'],
    ['Good','Goed','Bon','Gut','Bom','Buono','Хорошо','Լավ','ጥሩ','好','良い','İyi','خوب'],
    ['Family','Familie','Famille','Familie','Família','Famiglia','Семья','Ընտանիք','ቤተሰብ','家人','家族','Aile','خانواده'],
    ['Friend','Vriend','Ami','Freund','Amigo','Amico','Друг','Ընկեր','ጓደኛ','朋友','友達','Arkadaş','دوست'],
    ['Phone','Telefoon','Téléphone','Telefon','Telefone','Telefono','Телефон','Հեռախոս','ስልክ','手机','電話','Telefon','تلفن'],
    ['Hospital','Ziekenhuis','Hôpital','Krankenhaus','Hospital','Ospedale','Больница','Հիվանդանոց','ሆስፒታል','医院','病院','Hastane','بیمارستان'],
    ['Pharmacy','Apotheek','Pharmacie','Apotheke','Farmácia','Farmacia','Аптека','Դեղատուն','ፋርማሲ','药店','薬局','Eczane','داروخانه'],
    ['Appointment','Afspraak','Rendez-vous','Termin','Consulta','Appuntamento','Приём','Հանդիպում','ቀጠሮ','预约','予約','Randevu','نوبت'],
    ['Rest','Rust','Repos','Ruhe','Descanso','Riposo','Отдых','Հանգիստ','እረፍት','休息','休み','Dinlenmek','استراحت'],
    ['Better','Beter','Mieux','Besser','Melhor','Meglio','Лучше','Ավելի լավ','ይሻላል','更好','良くなった','Daha iyi','بهتر'],
    ['Allergy','Allergie','Allergie','Allergie','Alergia','Allergia','Аллергия','Ալերգիա','አለርጂ','过敏','アレルギー','Alerji','آلرژی'],
    ['Food','Eten','Nourriture','Essen','Comida','Cibo','Еда','Սնունդ','ምግብ','食物','食べ物','Yemek','غذا'],
    ['Bread','Brood','Pain','Brot','Pão','Pane','Хлеб','Հաց','ዳቦ','面包','パン','Ekmek','نان'],
    ['Soup','Soep','Soupe','Suppe','Sopa','Zuppa','Суп','Ապուր','ሾርባ','汤','スープ','Çorba','سوپ'],
    ['Menu','Menukaart','Menu','Speisekarte','Cardápio','Menu','Меню','Ճաշացանկ','ምናሌ','菜单','メニュー','Menü','منو'],
    ['Price','Prijs','Prix','Preis','Preço','Prezzo','Цена','Գին','ዋጋ','价格','値段','Fiyat','قیمت'],
    ['Card','Kaart','Carte','Karte','Cartão','Carta','Карта','Քարտ','ካርድ','卡','カード','Kart','کارت'],
    ['Cash','Contant','Espèces','Bargeld','Dinheiro','Contanti','Наличные','Կանխիկ','ጥሬ ገንዘብ','现金','現金','Nakit','نقد'],
    ['Pay','Betalen','Payer','Bezahlen','Pagar','Pagare','Оплатить','Վճարել','መክፈል','付款','支払う','Ödemek','پرداخت'],
    ['Love','Liefde','Amour','Liebe','Amor','Amore','Любовь','Սեր','ፍቅር','爱','愛','Sevgi','عشق'],
    ['Peace','Vrede','Paix','Frieden','Paz','Pace','Мир','Խաղաղություն','ሰላም','平安','平和','Barış','آرامش'],
    ['Faith','Geloof','Foi','Glaube','Fé','Fede','Вера','Հավատ','እምነት','信仰','信仰','İnanç','ایمان'],
    ['Lord','Heer','Seigneur','Herr','Senhor','Signore','Господь','Տեր','ጌታ','主','主','Rab','خداوند'],
    ['Happy','Blij','Heureux','Glücklich','Feliz','Felice','Счастлив','Ուրախ','ደስተኛ','开心','嬉しい','Mutlu','خوشحال'],
    ['Thankful','Dankbaar','Reconnaissant','Dankbar','Grato','Grato','Благодарен','Շնորհակալ','አመስጋኝ','感恩','感謝','Minnettar','سپاسگزار'],
    ['Calm','Rustig','Calme','Ruhig','Calmo','Calmo','Спокойный','Հանգիստ','ረጋ ያለ','平静','落ち着いた','Sakin','آرام'],
    ['Work','Werk','Travail','Arbeit','Trabalho','Lavoro','Работа','Աշխատանք','ሥራ','工作','仕事','İş','کار'],
    ['Meeting','Vergadering','Réunion','Besprechung','Reunião','Riunione','Встреча','Հանդիպում','ስብሰባ','会议','会議','Toplantı','جلسه'],
    ['Message','Bericht','Message','Nachricht','Mensagem','Messaggio','Сообщение','Հաղորդագրություն','መልእክት','消息','メッセージ','Mesaj','پیام'],
    ['Tomorrow','Morgen','Demain','Morgen','Amanhã','Domani','Завтра','Վաղը','ነገ','明天','明日','Yarın','فردا'],
    ['Time','Tijd','Temps','Zeit','Tempo','Tempo','Время','Ժամանակ','ጊዜ','时间','時間','Zaman','زمان'],
    ['Stop','Stop','Arrêtez','Stopp','Pare','Fermati','Стоп','Կանգ','ቁም','停','止めて','Dur','توقف'],
    ['Call','Bellen','Appeler','Anrufen','Ligar','Chiamare','Позвонить','Զանգել','መደወል','打电话','電話する','Ara','تماس'],
    ['Need','Nodig','Besoin','Brauche','Preciso','Bisogno','Нужно','Պետք է','እፈልጋለሁ','需要','必要','Lazım','نیاز'],
    ['Want','Wil','Veux','Möchte','Quero','Voglio','Хочу','Ուզում եմ','እፈልጋለሁ','想要','欲しい','İstiyorum','می‌خواهم'],
    ['Lost','Kwijt','Perdu','Verloren','Perdi','Perso','Потерял','Կորցրել եմ','ጠፋ','失声','失った','Kaybettim','گرفته'],
    ['Write','Typ','Écris','Schreibe','Digitando','Scrivendo','Пишу','Գրում եմ','እየጻፍኩ','打字','書いています','Yazıyorum','تایپ'],
    ['What','Wat','Quoi','Was','O que','Cosa','Что','Ի՞նչ','ምን','什么','何','Ne','چه'],
    ['Cold','Koud','Froid','Kalt','Frio','Freddo','Холодный','Սառը','ቀዝቃዛ','冷','冷たい','Soğuk','سرد'],
    ['Bathroom','Toilet','Toilettes','Toilette','Banheiro','Bagno','Туалет','Զուգարան','መጸዳጃ ቤት','洗手间','トイレ','Tuvalet','دستشویی']
  ].map(row => {
    const obj = {};
    CONCEPT_KEYS.forEach((k, i) => obj[k] = row[i]);
    const vlsMap = { Hello: 'Goeiedag', Thank: 'Merci', Phone: 'Gsm', Wait: 'Momentje', Receipt: 'Ticketje', Cash: 'Cash' };
    obj['nl-be'] = vlsMap[obj.en] || obj.nl;
    return obj;
  });

  // Aligned starter phrases across all 13 languages for Bilingual Bridge Mode subtitles
  const BRIDGE_PHRASES_RAW = [
    [
      "I have lost my voice, so I'm using this app to speak.",
      'Ik ben mijn stem kwijt, dus ik gebruik deze app om te spreken.',
      "J'ai perdu ma voix, j'utilise cette application pour parler.",
      'Ich habe meine Stimme verloren und nutze diese App zum Sprechen.',
      'Perdi minha voz, estou usando este aplicativo para falar.',
      'Ho perso la voce, uso questa app per parlare.',
      'Я потерял голос и использую это приложение, чтобы говорить.',
      'Ես կորցրել եմ ձայնս և օգտագործում եմ այս հավելվածը խոսելու համար։',
      'ድምፄ ስለጠፋ ለመናገር ይህን መተግበሪያ እየተጠቀምኩ ነው።',
      '我失声了，正在用这个软件说话。',
      '声が出ないので、このアプリで話しています。',
      'Sesimi kaybettim, konuşmak için bu uygulamayı kullanıyorum.',
      'صدایم گرفته است و برای صحبت از این برنامه استفاده می‌کنم.'
    ],
    [
      "Hold on a second, I'm typing my reply.",
      'Momentje, ik typ mijn antwoord.',
      "Un instant, j'écris ma réponse.",
      'Einen Moment bitte, ich tippe meine Antwort.',
      'Um momento, estou digitando.',
      'Un attimo, sto scrivendo.',
      'Подождите секунду, я печатаю ответ.',
      'Մի րոպե, ես գրում եմ պատասխանը։',
      'ትንሽ ይቆዩ፣ መልሴን እየጻፍኩ ነው።',
      '请等一下，我正在打字。',
      '少し待ってください、入力しています。',
      'Bir saniye, cevabımı yazıyorum.',
      'یک لحظه صبر کنید، دارم تایپ می‌کنم.'
    ],
    [
      'Thank you so much!',
      'Heel erg bedankt!',
      'Merci beaucoup !',
      'Vielen Dank!',
      'Muito obrigado!',
      'Grazie mille!',
      'Спасибо большое!',
      'Շատ շնորհակալություն։',
      'በጣም አመሰግናለሁ!',
      '非常感谢！',
      'ありがとうございます！',
      'Çok teşekkür ederim!',
      'خیلی ممنون!'
    ],
    [
      'Warm water, please.',
      'Warm water, alstublieft.',
      "De l'eau chaude, s'il vous plaît.",
      'Warmes Wasser, bitte.',
      'Água morna, por favor.',
      'Acqua calda, per favore.',
      'Тёплой воды, пожалуйста.',
      'Տաք ջուր, խնդրում եմ։',
      'ሙቅ ውሃ እባክዎ።',
      '请给我一杯温水。',
      '温かいお水をください。',
      'Ilık su alabilir miyim, lütfen?',
      'لطفاً آب گرم بدهید.'
    ],
    [
      'God bless you!',
      'God zegene je!',
      'Que Dieu vous bénisse !',
      'Gott segne dich!',
      'Deus te abençoe!',
      'Dio ti benedica!',
      'Благослови вас Бог!',
      'Աստված օրհնի ձեզ։',
      'እግዚአብሔር ይባርክህ!',
      '愿上帝祝福你！',
      '神様の祝福がありますように。',
      'Tanrı sizi kutsasın!',
      'خدا به شما برکت بدهد!'
    ],
    [
      'Yes', 'Ja', 'Oui', 'Ja', 'Sim', 'Sì', 'Да', 'Այո', 'አዎ', '是', 'はい', 'Evet', 'بله'
    ],
    [
      'No', 'Nee', 'Non', 'Nein', 'Não', 'No', 'Нет', 'Ոչ', 'አይ', '不是', 'いいえ', 'Hayır', 'نه'
    ],
    [
      'I would like...', 'Ik wil graag...', 'Je voudrais...', 'Ich möchte gerne...',
      'Eu gostaria de...', 'Vorrei...', 'Мне нужно...', 'Ես կցանկանայի...',
      'እኔ እፈልጋለሁ...', '我想要...', '〜をお願いします...', 'Ben istiyorum...', 'من می‌خواهم...'
    ]
  ].map(row => {
    const obj = {};
    CONCEPT_KEYS.forEach((k, i) => obj[k] = row[i]);
    const vlsPhraseMap = {
      "I have lost my voice, so I'm using this app to speak.": 'Ik ben mijn stem kwijt, dus ik gebruik deze app om te praten.',
      "Hold on a second, I'm typing my reply.": 'Een momentje, ik typ mijn antwoord.',
      'Thank you so much!': 'Heel hard bedankt!',
      'God bless you!': 'God zegene u!',
      'I would like...': 'Ik zou graag...'
    };
    obj['nl-be'] = vlsPhraseMap[obj.en] || obj.nl;
    return obj;
  });

  function translatePhrase(text, from, to) {
    if (!text || from === to) return null;
    const key = text.trim().toLowerCase();
    const hit = BRIDGE_PHRASES_RAW.find(r => (r[from] || '').trim().toLowerCase() === key);
    if (hit && hit[to]) return hit[to];
    return translateWord(text, from, to);
  }

  function translateWord(word, from, to) {
    if (from === to) return null;
    const key = word.trim().toLowerCase();
    const hit = CONCEPTS_RAW.find(r => (r[from] || '').toLowerCase() === key);
    return hit ? hit[to] : null;
  }

  function findBridgeMatches(prefix, spoken, home) {
    if (spoken === home || !prefix) return [];
    const p = prefix.toLowerCase();
    return CONCEPTS_RAW
      .filter(r => (r[home] || '').toLowerCase().startsWith(p))
      .map(r => ({ word: r[spoken], label: r[home] }));
  }

  const UI_STRINGS = {
    en: {
      speak: 'Speak', phrases: 'Phrases', prep: 'Voice Prep', history: 'History', settings: 'Settings',
      stop: 'Stop', punct: 'Punctuation:', placeholder: 'Tap predicted words below or type here...',
      all: 'All', natural: 'Natural', quiet: 'Quiet', warm: 'Warm',
      addStarter: 'Add Starter Phrases', clearAll: 'Clear All', glossary: 'Plain-Language Guide',
      phrasesHint: 'Tap to speak. Tap 🎙️ on any phrase to bank your real voice offline.',
      ctx: { everyday:'Everyday', faith:'Faith', home:'Home', medical:'Medical', food:'Food & Drink', shopping:'Shopping', urgent:'Urgent', feelings:'Feelings', work:'Work' }
    },
    'nl-be': {
      speak: 'Spreek', phrases: 'Zinnen', prep: 'Voorbereiding', history: 'Geschiedenis', settings: 'Instellingen',
      stop: 'Stop', punct: 'Leestekens:', placeholder: 'Tik op woorden hieronder of typ hier...',
      all: 'Alles', natural: 'Natuurlijk', quiet: 'Zacht', warm: 'Warm',
      addStarter: 'Vlaamse startzinnen toevoegen', clearAll: 'Alles wissen', glossary: 'Uitleg & Woordenlijst',
      phrasesHint: 'Tik om te spreken. Tik op 🎙️ om uw eigen echte stem op te nemen.',
      ctx: { everyday:'Dagelijks', faith:'Geloof', home:'Thuis', medical:'Medisch', food:'Eten & Drinken', shopping:'Winkelen', urgent:'Dringend', feelings:'Gevoelens', work:'Werk' }
    },
    nl: {
      speak: 'Spreek', phrases: 'Zinnen', prep: 'Voorbereiding', history: 'Geschiedenis', settings: 'Instellingen',
      stop: 'Stop', punct: 'Leestekens:', placeholder: 'Tik op woorden hieronder of typ hier...',
      all: 'Alles', natural: 'Natuurlijk', quiet: 'Zacht', warm: 'Warm',
      addStarter: 'Startzinnen toevoegen', clearAll: 'Alles wissen', glossary: 'Uitleg & Woordenlijst',
      phrasesHint: 'Tik om te spreken. Tik op 🎙️ om je eigen echte stem op te nemen.',
      ctx: { everyday:'Dagelijks', faith:'Geloof', home:'Thuis', medical:'Medisch', food:'Eten & Drinken', shopping:'Winkelen', urgent:'Dringend', feelings:'Gevoelens', work:'Werk' }
    },
    fr: {
      speak: 'Parler', phrases: 'Phrases', prep: 'Préparation', history: 'Historique', settings: 'Paramètres',
      stop: 'Arrêter', punct: 'Ponctuation :', placeholder: 'Touchez un mot ou écrivez ici...',
      all: 'Tout', natural: 'Naturel', quiet: 'Doux', warm: 'Chaleureux',
      addStarter: 'Ajouter phrases de départ', clearAll: 'Tout effacer', glossary: 'Guide simple',
      phrasesHint: 'Touchez pour parler. Touchez 🎙️ pour enregistrer votre vraie voix.',
      ctx: { everyday:'Quotidien', faith:'Foi', home:'Maison', medical:'Médical', food:'Repas', shopping:'Courses', urgent:'Urgent', feelings:'Émotions', work:'Travail' }
    },
    de: {
      speak: 'Sprechen', phrases: 'Sätze', prep: 'Vorbereitung', history: 'Verlauf', settings: 'Einstellungen',
      stop: 'Stopp', punct: 'Satzzeichen:', placeholder: 'Tippe auf Wörter unten oder schreibe hier...',
      all: 'Alle', natural: 'Natürlich', quiet: 'Leise', warm: 'Warm',
      addStarter: 'Startsätze hinzufügen', clearAll: 'Alles löschen', glossary: 'Einfacher Leitfaden',
      phrasesHint: 'Antippen zum Sprechen. Tippe 🎙️, um deine eigene echte Stimme offline aufzunehmen.',
      ctx: { everyday:'Alltag', faith:'Glaube', home:'Zuhause', medical:'Medizinisch', food:'Essen & Trinken', shopping:'Einkaufen', urgent:'Dringend', feelings:'Gefühle', work:'Arbeit' }
    },
    pt: {
      speak: 'Falar', phrases: 'Frases', prep: 'Preparar', history: 'Histórico', settings: 'Configurações',
      stop: 'Parar', punct: 'Pontuação:', placeholder: 'Toque nas palavras abaixo ou digite aqui...',
      all: 'Tudo', natural: 'Natural', quiet: 'Suave', warm: 'Alegre',
      addStarter: 'Adicionar frases iniciais', clearAll: 'Limpar tudo', glossary: 'Guia simples',
      phrasesHint: 'Toque para falar. Toque em 🎙️ para gravar sua própria voz.',
      ctx: { everyday:'Dia a dia', faith:'Fé', home:'Casa', medical:'Médico', food:'Comida', shopping:'Compras', urgent:'Urgente', feelings:'Sentimentos', work:'Trabalho' }
    },
    it: {
      speak: 'Parla', phrases: 'Frasi', prep: 'Prepara', history: 'Cronologia', settings: 'Impostazioni',
      stop: 'Ferma', punct: 'Punteggiatura:', placeholder: 'Tocca le parole qui sotto o scrivi qui...',
      all: 'Tutto', natural: 'Naturale', quiet: 'Basso', warm: 'Caldo',
      addStarter: 'Aggiungi frasi iniziali', clearAll: 'Cancella tutto', glossary: 'Guida semplice',
      phrasesHint: 'Tocca per parlare. Tocca 🎙️ per registrare la tua vera voce.',
      ctx: { everyday:'Quotidiano', faith:'Fede', home:'Casa', medical:'Medico', food:'Cibo', shopping:'Spesa', urgent:'Urgente', feelings:'Emozioni', work:'Lavoro' }
    },
    ru: {
      speak: 'Сказать', phrases: 'Фразы', prep: 'Подготовка', history: 'История', settings: 'Настройки',
      stop: 'Стоп', punct: 'Знаки:', placeholder: 'Нажмите слово ниже или введите текст...',
      all: 'Все', natural: 'Обычный', quiet: 'Тихо', warm: 'Тепло',
      addStarter: 'Добавить стартовые фразы', clearAll: 'Очистить', glossary: 'Справочник',
      phrasesHint: 'Нажмите, чтобы сказать. Нажмите 🎙️, чтобы записать свой голос.',
      ctx: { everyday:'Каждый день', faith:'Вера', home:'Дом', medical:'Медицина', food:'Еда', shopping:'Покупки', urgent:'Срочно', feelings:'Чувства', work:'Работа' }
    },
    hy: {
      speak: 'Խոսել', phrases: 'Արտահայտ.', prep: 'Պատրաստ.', history: 'Պատմ.', settings: 'Կարգավորում',
      stop: 'Կանգ', punct: 'Կետադրություն՝', placeholder: 'Սեղմեք բառի վրա կամ գրեք այստեղ...',
      all: 'Բոլորը', natural: 'Բնական', quiet: 'Կամաց', warm: 'Ջերմ',
      addStarter: 'Ավելացնել հիմնական արտահայտ.', clearAll: 'Մաքրել', glossary: 'Ուղեցույց',
      phrasesHint: 'Սեղմեք խոսելու համար։ Սեղմեք 🎙️ ձեր իրական ձայնը պահելու համար։',
      ctx: { everyday:'Առօրյա', faith:'Հավատ', home:'Տուն', medical:'Բժշկական', food:'Սնունդ', shopping:'Գնումներ', urgent:'Շտապ', feelings:'Զգացմունք', work:'Աշխատանք' }
    },
    am: {
      speak: 'ተናገር', phrases: 'ሐረጎች', prep: 'ዝግጅት', history: 'ታሪክ', settings: 'ቅንብሮች',
      stop: 'አቁም', punct: 'ሥርዓተ ነጥብ፡', placeholder: 'ከታች ቃላትን ይንኩ ወይም እዚህ ይጻፉ...',
      all: 'ሁሉም', natural: 'ተፈጥሯዊ', quiet: 'ቀስ ብሎ', warm: 'ሞቅ ያለ',
      addStarter: 'መነሻ ሐረጎችን ጨምር', clearAll: 'አጽዳ', glossary: 'መመሪያ',
      phrasesHint: 'ለመናገር ይንኩ። ድምፅዎን ለመቅዳት 🎙️ ይንኩ።',
      ctx: { everyday:'ዕለታዊ', faith:'እምነት', home:'ቤት', medical:'ሕክምና', food:'ምግብ', shopping:'ግዢ', urgent:'አስቸኳይ', feelings:'ስሜት', work:'ሥራ' }
    },
    zh: {
      speak: '朗读', phrases: '常用语', prep: '语音准备', history: '历史', settings: '设置',
      stop: '停止', punct: '标点：', placeholder: '点击下方词语或输入（支持拼音）...',
      all: '全部', natural: '自然', quiet: '轻声', warm: '温暖',
      addStarter: '添加常用语', clearAll: '清空', glossary: '通俗指南',
      phrasesHint: '点击朗读。点击 🎙️ 可离线录制您自己的真实声音。',
      ctx: { everyday:'日常', faith:'信仰', home:'居家', medical:'医疗', food:'餐饮', shopping:'购物', urgent:'紧急', feelings:'心情', work:'工作' }
    },
    ja: {
      speak: '話す', phrases: '定型文', prep: '音声準備', history: '履歴', settings: '設定',
      stop: '停止', punct: '句読点：', placeholder: '下の言葉をタップするか入力してください...',
      all: 'すべて', natural: '自然', quiet: '静か', warm: '明るい',
      addStarter: '基本フレーズを追加', clearAll: '削除', glossary: 'ガイド',
      phrasesHint: 'タップで読み上げ。🎙️ で自分の声を録音できます。',
      ctx: { everyday:'日常', faith:'信仰', home:'自宅', medical:'医療', food:'食事', shopping:'買い物', urgent:'緊急', feelings:'気持ち', work:'仕事' }
    },
    tr: {
      speak: 'Konuş', phrases: 'Cümleler', prep: 'Hazırlık', history: 'Geçmiş', settings: 'Ayarlar',
      stop: 'Durdur', punct: 'Noktalama:', placeholder: 'Aşağıdaki kelimelere dokunun veya yazın...',
      all: 'Tümü', natural: 'Doğal', quiet: 'Alçak', warm: 'Sıcak',
      addStarter: 'Başlangıç cümlelerini ekle', clearAll: 'Temizle', glossary: 'Rehber',
      phrasesHint: 'Konuşmak için dokunun. Gerçek sesinizi kaydetmek için 🎙️ dokunun.',
      ctx: { everyday:'Günlük', faith:'İnanç', home:'Ev', medical:'Sağlık', food:'Yemek', shopping:'Alışveriş', urgent:'Acil', feelings:'Duygular', work:'İş' }
    },
    fa: {
      speak: 'پخش صدا', phrases: 'جملات', prep: 'آماده‌سازی', history: 'تاریخچه', settings: 'تنظیمات',
      stop: 'توقف', punct: 'علائم:', placeholder: 'روی کلمات زیر بزنید یا اینجا تایپ کنید...',
      all: 'همه', natural: 'طبیعی', quiet: 'آرام', warm: 'صمیمی',
      addStarter: 'افزودن جملات پایه', clearAll: 'پاک کردن', glossary: 'راهنمای ساده',
      phrasesHint: 'برای پخش بزنید. برای ضبط صدای واقعی خود روی 🎙️ بزنید.',
      ctx: { everyday:'روزمره', faith:'ایمان', home:'خانه', medical:'پزشکی', food:'غذا و نوشیدنی', shopping:'خرید', urgent:'اورژانسی', feelings:'احساسات', work:'کار' }
    }
  };

  const PACKS = {
    en: {
      starters: ['I','Can','Yes','No','Thank','Please','Sorry','Excuse','Wait','Could','Hello','My','We','Where','What','Hold','Do','This'],
      ctx: {
        everyday: ['I','My','Can','Yes','Thank','No','Please','Sorry','Excuse','Could','Wait','Hello','Where','What','That','Hold','Have','Need'],
        faith: ['Praise','God','Thank','Pray','Amen','Lord','Bless','Bible','Church',"Let's",'Jesus','Faith','Grace','Peace','Love','Trust','Read','Go'],
        home: ['I','Can','Water','Tea','Coffee','Dinner','Help','Please','Thanks','Tired','Phone','Door','Light','Home','Family','Rest','Warm','Bathroom'],
        medical: ['Doctor','Pain','Throat','Voice','Medicine','Prescription','Appointment','Pharmacy','Allergy','Hospital','Rest','Better','Cough','Need','Help','Water'],
        food: ['Water','Warm','Tea','Honey','Coffee','Menu','Check','Please','Thank','No','Yes','Without','Extra','Hot','Soup','Bread','Ice','Bill'],
        shopping: ['Where','How','Price','Card','Cash','Receipt','Bag','Size','Help','Looking','Thank','Need','Excuse','Please','Return','Pay'],
        urgent: ['Help','Emergency','Call','Doctor','Ambulance','Pain','Allergy','Stop','Now','Please','Breathe','Need','Family','Hospital'],
        feelings: ['Happy','Thankful','Tired','Better','Pain','Calm','Worried','Good','Okay','Love','Peace','Frustrated','Grateful','Fine'],
        work: ['Work','Meeting','Email','Message','Ready','Today','Tomorrow','Call','Time','Thank','Please','Help','Check','Done']
      },
      bigrams: {
        i: ['have','need','want','would','can','am','will',"don't",'lost','feel'],
        have: ['lost','a','to','an','some','pain'],
        lost: ['my'],
        my: ['voice','throat','phone','family','appointment','name'],
        would: ['like','you'],
        thank: ['you','God'],
        praise: ['God','the'],
        god: ['bless','is'],
        "let's": ['pray','go','read','have'],
        pray: ['for','about','with'],
        read: ['your','the'],
        go: ['to','home'],
        warm: ['water','tea'],
        hot: ['tea','water','coffee'],
        can: ['you','I'],
        could: ['you','I'],
        please: ['help','repeat','wait','give']
      },
      phrases: [
        { text: "I have lost my voice, so I'm using this app to speak.", category: 'Essentials' },
        { text: "Hold on a second, I'm typing my reply.", category: 'Essentials' },
        { text: 'Yes', category: 'Essentials' },
        { text: 'No', category: 'Essentials' },
        { text: 'Thank you so much!', category: 'Essentials' },
        { text: 'Could you please repeat that?', category: 'Essentials' },
        { text: 'I would like...', category: 'Starters' },
        { text: 'Could I please have...', category: 'Starters' },
        { text: 'Can you help me with...', category: 'Starters' },
        { text: 'I have lost my voice and have a sore throat.', category: 'Medical' },
        { text: 'I am here for an appointment.', category: 'Medical' },
        { text: 'Warm water, please.', category: 'Food & Drink' },
        { text: 'Hot tea with honey, please.', category: 'Food & Drink' },
        { text: 'Could I get the check, please?', category: 'Food & Drink' },
        { text: 'Praise God!', category: 'Faith' },
        { text: 'Thank God!', category: 'Faith' },
        { text: 'Amen!', category: 'Faith' },
        { text: 'God bless you!', category: 'Faith' },
        { text: "Let's pray about that.", category: 'Faith' },
        { text: 'I will pray for you.', category: 'Faith' },
        { text: 'Read your Bible.', category: 'Faith' },
        { text: 'Go to church.', category: 'Faith' }
      ],
      preview: 'Hi, this is how my voice sounds in MuteAid.'
    },
    'nl-be': {
      starters: ['Ik','Goeiedag','Merci','Kan','Mag','Alstublieft','Ja','Nee','Sorry','Waar','Wat','Mijn','Wij','Prijs','Laten'],
      ctx: {
        everyday: ['Ik','Goeiedag','Merci','Alstublieft','Ja','Nee','Sorry','stem','kwijt','momentje','typ','goed','oké','help','nu','vandaag','morgen'],
        faith: ['Prijs','God','Dank','Amen','bidden','gebed','Bijbel','kerk','Heer','Jezus','zegen','zegene','geloof','genade','vrede','liefde','lezen','samen'],
        home: ['thuis','water','koffie','thee','eten','moe','rust','toilet','gsm','deur','licht','warm','familie','bellen','bericht'],
        medical: ['dokter','pijn','keel','stem','medicijn','voorschrift','afspraak','apotheek','ziekenhuis','kliniek','allergie','rust','beter','help'],
        food: ['water','warm','thee','honing','koffie','rekening','menukaart','eten','soep','alstublieft','lekker','betalen'],
        shopping: ['prijs','hoeveel','kaart','cash','ticketje','zakje','zoeken','maat','kassa','betalen','merci'],
        urgent: ['Help','Noodgeval','bel','dokter','ziekenwagen','pijn','allergie','nu','stop'],
        feelings: ['blij','dankbaar','moe','beter','pijn','rustig','goed','oké','liefde'],
        work: ['werk','vergadering','bericht','klaar','vandaag','morgen','bellen','tijd']
      },
      bigrams: {
        ik: ['ben','heb','wil','kan','ga','bid'],
        ben: ['mijn','moe','hier','blij','dankbaar'],
        mijn: ['stem','keel','familie','afspraak','gsm'],
        stem: ['kwijt'],
        prijs: ['God'],
        merci: ['veel','wel'],
        god: ['zegene','is'],
        laten: ['we'],
        we: ['ervoor','samen','bidden'],
        warm: ['water'],
        warme: ['thee','koffie']
      },
      phrases: [
        { text: 'Ik ben mijn stem kwijt, dus ik gebruik deze app om te praten.', category: 'Essentials' },
        { text: 'Een momentje, ik typ mijn antwoord.', category: 'Essentials' },
        { text: 'Ja', category: 'Essentials' },
        { text: 'Nee', category: 'Essentials' },
        { text: 'Heel hard bedankt!', category: 'Essentials' },
        { text: 'Sorry, kunt u dat nog eens herhalen?', category: 'Essentials' },
        { text: 'Ik zou graag...', category: 'Starters' },
        { text: 'Mag ik alstublieft...', category: 'Starters' },
        { text: 'Ik heb keelpijn en ben mijn stem kwijt.', category: 'Medical' },
        { text: 'Warm water, alstublieft.', category: 'Food & Drink' },
        { text: 'Warme thee met honing, alstublieft.', category: 'Food & Drink' },
        { text: 'Mag ik de rekening, alstublieft?', category: 'Food & Drink' },
        { text: 'Prijs God!', category: 'Faith' },
        { text: 'Dank God!', category: 'Faith' },
        { text: 'Amen!', category: 'Faith' },
        { text: 'God zegene u!', category: 'Faith' },
        { text: 'Laten we ervoor bidden.', category: 'Faith' },
        { text: 'Lees uw Bijbel.', category: 'Faith' },
        { text: 'Ga naar de kerk.', category: 'Faith' }
      ],
      preview: 'Goeiedag, zo klinkt mijn Vlaamse stem in MuteAid.'
    },
    nl: {
      starters: ['Ik','Hallo','Dank','Kun','Mag','Alstublieft','Ja','Nee','Pardon','Waar','Wat','Sorry','Mijn','Wij','Prijs','Laten'],
      ctx: {
        everyday: ['Ik','Hallo','Dank','Alstublieft','Ja','Nee','Pardon','Sorry','stem','kwijt','momentje','typ','goed','oké','help','nu','vandaag','morgen'],
        faith: ['Prijs','God','Dank','Amen','bidden','gebed','Bijbel','kerk','Heer','Jezus','zegen','zegene','geloof','genade','vrede','liefde','lezen','samen'],
        home: ['thuis','water','koffie','thee','eten','moe','rust','toilet','telefoon','deur','licht','warm','familie','bellen','bericht'],
        medical: ['dokter','pijn','keel','stem','medicijn','recept','afspraak','apotheek','ziekenhuis','allergie','rust','beter','help'],
        food: ['water','warm','thee','honing','koffie','rekening','menukaart','eten','soep','alstublieft','lekker','betalen'],
        shopping: ['prijs','hoeveel','kaart','contant','bon','tas','zoeken','maat','kassa','betalen','bedankt'],
        urgent: ['Help','Noodgeval','bel','dokter','ambulance','pijn','allergie','nu','stop'],
        feelings: ['blij','dankbaar','moe','beter','pijn','rustig','goed','oké','liefde'],
        work: ['werk','vergadering','bericht','klaar','vandaag','morgen','bellen','tijd']
      },
      bigrams: {
        ik: ['ben','heb','wil','kan','ga','bid'],
        ben: ['mijn','moe','hier','blij','dankbaar'],
        mijn: ['stem','keel','familie','afspraak'],
        stem: ['kwijt'],
        prijs: ['God'],
        dank: ['je','u','God'],
        god: ['zegene','is'],
        laten: ['we'],
        we: ['ervoor','samen','bidden'],
        lees: ['je','de'],
        warm: ['water'],
        hete: ['thee','koffie']
      },
      phrases: [
        { text: 'Ik ben mijn stem kwijt, dus ik gebruik deze app om te spreken.', category: 'Essentials' },
        { text: 'Momentje, ik typ mijn antwoord.', category: 'Essentials' },
        { text: 'Ja', category: 'Essentials' },
        { text: 'Nee', category: 'Essentials' },
        { text: 'Heel erg bedankt!', category: 'Essentials' },
        { text: 'Pardon, kunt u dat herhalen?', category: 'Essentials' },
        { text: 'Ik wil graag...', category: 'Starters' },
        { text: 'Mag ik alstublieft...', category: 'Starters' },
        { text: 'Ik heb keelpijn en ben mijn stem kwijt.', category: 'Medical' },
        { text: 'Warm water, alstublieft.', category: 'Food & Drink' },
        { text: 'Hete thee met honing, alstublieft.', category: 'Food & Drink' },
        { text: 'Mag ik de rekening, alstublieft?', category: 'Food & Drink' },
        { text: 'Prijs God!', category: 'Faith' },
        { text: 'Dank God!', category: 'Faith' },
        { text: 'Amen!', category: 'Faith' },
        { text: 'God zegene je!', category: 'Faith' },
        { text: 'Laten we ervoor bidden.', category: 'Faith' },
        { text: 'Lees je Bijbel.', category: 'Faith' },
        { text: 'Ga naar de kerk.', category: 'Faith' }
      ],
      preview: 'Hallo, zo klinkt mijn stem in MuteAid.'
    },
    fr: {
      starters: ['Je','Bonjour','Merci','Pouvez-vous',"S'il vous plaît",'Oui','Non','Excusez-moi','Où','Pardon','Nous',"J'ai"],
      ctx: {
        everyday: ['Je','Bonjour','Merci','Oui','Non','voix','perdu','instant','écris','aide','eau','bien','maintenant',"aujourd'hui"],
        faith: ['Dieu','Louez','Merci','Amen','prier','Bible','église','Seigneur','bénisse','paix','amour','foi'],
        medical: ['médecin','douleur','gorge','voix','médicament','rendez-vous','pharmacie','hôpital','allergie','repos'],
        food: ['eau','chaude','thé','miel','café','addition','menu',"s'il vous plaît"]
      },
      bigrams: { je: ['suis','veux','voudrais','peux'], "j'ai": ['perdu','besoin','mal'], merci: ['beaucoup'] },
      phrases: [
        { text: "J'ai perdu ma voix, j'utilise cette application pour parler.", category: 'Essentials' },
        { text: "Un instant, j'écris ma réponse.", category: 'Essentials' },
        { text: 'Merci beaucoup !', category: 'Essentials' },
        { text: 'Je voudrais...', category: 'Starters' },
        { text: "De l'eau chaude, s'il vous plaît.", category: 'Food & Drink' },
        { text: 'Que Dieu vous bénisse !', category: 'Faith' },
        { text: 'Prions ensemble.', category: 'Faith' }
      ],
      preview: 'Bonjour, voici ma voix dans MuteAid.'
    },
    de: {
      starters: ['Ich','Hallo','Danke','Bitte','Können','Ja','Nein','Entschuldigung','Wo','Was','Wir','Möchte'],
      ctx: {
        everyday: ['Ich','Hallo','Danke','Bitte','Ja','Nein','Stimme','verloren','Moment','schreibe','Hilfe','Wasser','gut','jetzt','heute'],
        faith: ['Gott','Lob','Danke','Amen','beten','Bibel','Kirche','Herr','segne','Frieden','Liebe','Glaube'],
        home: ['Zuhause','Wasser','Tee','Kaffee','Essen','müde','Ruhe','Telefon','Tür','Licht','warm','Familie'],
        medical: ['Arzt','Schmerzen','Hals','Stimme','Medizin','Rezept','Termin','Apotheke','Krankenhaus','Allergie','Ruhe'],
        food: ['Wasser','warm','Tee','Honig','Kaffee','Rechnung','Speisekarte','bitte','danke']
      },
      bigrams: { ich: ['habe','möchte','brauche','kann','bin'], habe: ['meine','Schmerzen'], meine: ['Stimme'], vielen: ['Dank'] },
      phrases: [
        { text: 'Ich habe meine Stimme verloren und nutze diese App zum Sprechen.', category: 'Essentials' },
        { text: 'Einen Moment bitte, ich tippe meine Antwort.', category: 'Essentials' },
        { text: 'Ja', category: 'Essentials' },
        { text: 'Nein', category: 'Essentials' },
        { text: 'Vielen Dank!', category: 'Essentials' },
        { text: 'Könnten Sie das bitte wiederholen?', category: 'Essentials' },
        { text: 'Ich möchte gerne...', category: 'Starters' },
        { text: 'Warmes Wasser, bitte.', category: 'Food & Drink' },
        { text: 'Heißen Tee mit Honig, bitte.', category: 'Food & Drink' },
        { text: 'Die Rechnung, bitte.', category: 'Food & Drink' },
        { text: 'Gott segne dich!', category: 'Faith' },
        { text: 'Lass uns dafür beten.', category: 'Faith' }
      ],
      preview: 'Hallo, so klingt meine Stimme in MuteAid.'
    },
    pt: {
      starters: ['Eu','Olá','Obrigado','Por favor','Pode','Sim','Não','Desculpa','Onde','Com licença','Nós','Quero'],
      ctx: {
        everyday: ['Eu','Olá','Obrigado','Sim','Não','voz','perdi','momento','digitando','ajuda','água','bem','agora','hoje'],
        faith: ['Deus','Louvado','Amém','orar','Bíblia','igreja','Senhor','abençoe','paz','amor'],
        medical: ['médico','dor','garganta','voz','remédio','consulta','farmácia','hospital','descanso'],
        food: ['água','morna','chá','mel','café','conta','por favor']
      },
      bigrams: { eu: ['perdi','preciso','quero','posso'], por: ['favor'], deus: ['abençoe'] },
      phrases: [
        { text: 'Perdi minha voz, estou usando este aplicativo para falar.', category: 'Essentials' },
        { text: 'Um momento, estou digitando.', category: 'Essentials' },
        { text: 'Muito obrigado!', category: 'Essentials' },
        { text: 'Eu gostaria de...', category: 'Starters' },
        { text: 'Água morna, por favor.', category: 'Food & Drink' },
        { text: 'Deus te abençoe!', category: 'Faith' }
      ],
      preview: 'Olá, esta é a minha voz no MuteAid.'
    },
    it: {
      starters: ['Io','Ciao','Grazie','Per favore','Posso','Sì','No','Scusa','Dove','Mi scusi','Noi','Vorrei'],
      ctx: {
        everyday: ['Io','Ciao','Grazie','Sì','No','voce','perso','attimo','scrivendo','aiuto','acqua','bene','adesso'],
        faith: ['Dio','Lode','Amen','pregare','Bibbia','chiesa','Signore','benedica','pace','amore'],
        medical: ['medico','dolore','gola','voce','medicina','appuntamento','farmacia','ospedale','riposo'],
        food: ['acqua','calda','tè','miele','caffè','conto','per favore']
      },
      bigrams: { ho: ['perso','bisogno','mal'], per: ['favore'] },
      phrases: [
        { text: 'Ho perso la voce, uso questa app per parlare.', category: 'Essentials' },
        { text: 'Un attimo, sto scrivendo.', category: 'Essentials' },
        { text: 'Grazie mille!', category: 'Essentials' },
        { text: 'Vorrei...', category: 'Starters' },
        { text: 'Acqua calda, per favore.', category: 'Food & Drink' },
        { text: 'Dio ti benedica!', category: 'Faith' }
      ],
      preview: 'Ciao, questa è la mia voce in MuteAid.'
    },
    ru: {
      starters: ['Я','Привет','Спасибо','Пожалуйста','Можно','Да','Нет','Извините','Где','Мне','Мы','Хочу'],
      ctx: {
        everyday: ['Я','Привет','Спасибо','Пожалуйста','Да','Нет','голос','потерял','помощь','вода','хорошо','сейчас'],
        faith: ['Бог','Слава','Аминь','молиться','Библия','церковь','благослови','мир','любовь'],
        medical: ['врач','боль','горло','голос','лекарство','приём','аптека','больница'],
        food: ['вода','тёплая','чай','мёд','кофе','счёт','пожалуйста']
      },
      bigrams: { 'я': ['потерял','хочу','могу'], 'мне': ['нужно'], 'спасибо': ['большое'] },
      phrases: [
        { text: 'Я потерял голос и использую это приложение, чтобы говорить.', category: 'Essentials' },
        { text: 'Подождите секунду, я печатаю ответ.', category: 'Essentials' },
        { text: 'Спасибо большое!', category: 'Essentials' },
        { text: 'Мне нужно...', category: 'Starters' },
        { text: 'Тёплой воды, пожалуйста.', category: 'Food & Drink' },
        { text: 'Благослови вас Бог!', category: 'Faith' }
      ],
      preview: 'Здравствуйте, так звучит мой голос в MuteAid.'
    },
    hy: {
      starters: ['Ես','Բարև','Շնորհակալություն','Խնդրում եմ','Այո','Ոչ','Կներեք','Որտե՞ղ','Մենք'],
      ctx: {
        everyday: ['Ես','Բարև','Շնորհակալություն','Այո','Ոչ','ձայն','սպասեք','օգնություն','ջուր','լավ','հիմա'],
        faith: ['Աստված','Փառք','Ամեն','աղոթել','Աստվածաշունչ','եկեղեցի','օրհնի','խաղաղություն'],
        medical: ['բժիշկ','ցավ','կոկորդ','ձայն','դեղ','հանդիպում','հիվանդանոց'],
        food: ['ջուր','տաք','թեյ','մեղր','սուրճ','հաշիվ','խնդրում եմ']
      },
      bigrams: {},
      phrases: [
        { text: 'Ես կորցրել եմ ձայնս և օգտագործում եմ այս հավելվածը խոսելու համար։', category: 'Essentials' },
        { text: 'Մի րոպե, ես գրում եմ պատասխանը։', category: 'Essentials' },
        { text: 'Շատ շնորհակալություն։', category: 'Essentials' },
        { text: 'Տաք ջուր, խնդրում եմ։', category: 'Food & Drink' },
        { text: 'Աստված օրհնի ձեզ։', category: 'Faith' }
      ],
      preview: 'Բարև, այսպես է հնչում իմ ձայնը MuteAid-ում։'
    },
    am: {
      starters: ['እኔ','ሰላም','አመሰግናለሁ','እባክዎ','አዎ','አይ','ይቅርታ','የት','ምን','እፈልጋለሁ'],
      ctx: {
        everyday: ['እኔ','ሰላም','አመሰግናለሁ','እባክዎ','አዎ','አይ','ድምፅ','ቆዩ','እርዳታ','ውሃ','ጥሩ','አሁን'],
        faith: ['እግዚአብሔር','ምስጋና','አሜን','ጸሎት','መጽሐፍ ቅዱስ','ቤተክርስቲያን','ይባርክ'],
        medical: ['ዶክተር','ህመም','ጉሮሮ','ድምፅ','መድኃኒት','ቀጠሮ','ሆስፒታል'],
        food: ['ውሃ','ሙቅ','ሻይ','ማር','ቡና','ሂሳብ','እባክዎ']
      },
      bigrams: {},
      phrases: [
        { text: 'ድምፄ ስለጠፋ ለመናገር ይህን መተግበሪያ እየተጠቀምኩ ነው።', category: 'Essentials' },
        { text: 'ትንሽ ይቆዩ፣ መልሴን እየጻፍኩ ነው።', category: 'Essentials' },
        { text: 'በጣም አመሰግናለሁ!', category: 'Essentials' },
        { text: 'ሙቅ ውሃ እባክዎ።', category: 'Food & Drink' },
        { text: 'እግዚአብሔር ይባርክህ!', category: 'Faith' }
      ],
      preview: 'ሰላም፣ ድምፄ በ MuteAid ውስጥ እንደዚህ ይሰማል።'
    },
    zh: {
      starters: ['我','你好','谢谢','请','可以','是','不是','对不起','哪里','什么','我们','想要'],
      ctx: {
        everyday: ['我','你好','谢谢','请','是','不是','声音','等一下','帮助','水','好','现在','今天'],
        faith: ['上帝','赞美','阿门','祷告','圣经','教会','祝福','平安','爱'],
        medical: ['医生','痛','喉咙','声音','药','预约','医院','休息'],
        food: ['水','温水','茶','蜂蜜','咖啡','买单','请']
      },
      bigrams: { '我': ['想要','需要','失声了'], '请': ['等一下','给我'] },
      phrases: [
        { text: '我失声了，正在用这个软件说话。', category: 'Essentials' },
        { text: '请等一下，我正在打字。', category: 'Essentials' },
        { text: '非常感谢！', category: 'Essentials' },
        { text: '请给我一杯温水。', category: 'Food & Drink' },
        { text: '愿上帝祝福你！', category: 'Faith' }
      ],
      preview: '你好，这是我在 MuteAid 中的语音。'
    },
    ja: {
      starters: ['私','こんにちは','ありがとう','お願いします','はい','いいえ','すみません','どこ','少し','助けて'],
      ctx: {
        everyday: ['私','こんにちは','ありがとう','はい','いいえ','声','待って','助けて','水','大丈夫','今'],
        faith: ['神様','賛美','アーメン','祈る','聖書','教会','祝福','平和'],
        medical: ['医者','痛み','のど','声','薬','予約','病院','休み'],
        food: ['水','温かい','お茶','はちみつ','コーヒー','お会計','お願いします']
      },
      bigrams: { 'ありがとう': ['ございます'] },
      phrases: [
        { text: '声が出ないので、このアプリで話しています。', category: 'Essentials' },
        { text: '少し待ってください、入力しています。', category: 'Essentials' },
        { text: 'ありがとうございます！', category: 'Essentials' },
        { text: '温かいお水をください。', category: 'Food & Drink' },
        { text: '神様の祝福がありますように。', category: 'Faith' }
      ],
      preview: 'こんにちは、MuteAidでの私の声です。'
    },
    tr: {
      starters: ['Ben','Merhaba','Teşekkürler','Lütfen','Evet','Hayır','Affedersiniz','Nerede','Ne','Özür dilerim'],
      ctx: {
        everyday: ['Ben','Merhaba','Teşekkürler','Lütfen','Evet','Hayır','ses','bekle','yardım','su','iyi','şimdi'],
        faith: ['Tanrı','Şükür','Amin','dua','İncil','kilise','kutsasın','barış','sevgi'],
        medical: ['doktor','ağrı','boğaz','ses','ilaç','randevu','hastane','dinlenmek'],
        food: ['su','ılık','çay','bal','kahve','hesap','lütfen']
      },
      bigrams: { ben: ['sesimi','istiyorum'], çok: ['teşekkürler'] },
      phrases: [
        { text: 'Sesimi kaybettim, konuşmak için bu uygulamayı kullanıyorum.', category: 'Essentials' },
        { text: 'Bir saniye, cevabımı yazıyorum.', category: 'Essentials' },
        { text: 'Çok teşekkür ederim!', category: 'Essentials' },
        { text: 'Ilık su alabilir miyim, lütfen?', category: 'Food & Drink' },
        { text: 'Tanrı sizi kutsasın!', category: 'Faith' }
      ],
      preview: 'Merhaba, MuteAid uygulamasında sesim böyle duyuluyor.'
    },
    fa: {
      starters: ['من','سلام','ممنون','لطفاً','بله','نه','ببخشید','کجا','چه','ما','می‌خواهم','کمک'],
      ctx: {
        everyday: ['من','سلام','ممنون','لطفاً','بله','نه','صدا','صبر','کمک','آب','خوب','الان','امروز'],
        faith: ['خدا','شکر','آمین','دعا','کتاب مقدس','کلیسا','برکت','آرامش','عشق'],
        medical: ['دکتر','درد','گلو','صدا','دارو','نوبت','بیمارستان','استراحت'],
        food: ['آب','گرم','چای','عسل','قهوه','صورتحساب','لطفاً']
      },
      bigrams: { 'من': ['صدایم','می‌خواهم','نیاز'], 'خیلی': ['ممنون','خوب'] },
      phrases: [
        { text: 'صدایم گرفته است و برای صحبت از این برنامه استفاده می‌کنم.', category: 'Essentials' },
        { text: 'یک لحظه صبر کنید، دارم تایپ می‌کنم.', category: 'Essentials' },
        { text: 'خیلی ممنون!', category: 'Essentials' },
        { text: 'لطفاً آب گرم بدهید.', category: 'Food & Drink' },
        { text: 'خدا به شما برکت بدهد!', category: 'Faith' }
      ],
      preview: 'سلام، صدای من در برنامه میوت‌اید اینگونه است.'
    }
  };

  const TRANSLIT_DICTS = {
    zh: { wo:'我', ni:'你', nihao:'你好', xiexie:'谢谢', qing:'请', shi:'是', bushi:'不是', duibuqi:'对不起', bangzhu:'帮助', shui:'水', cha:'茶', kafei:'咖啡', yisheng:'医生', yao:'药', tong:'痛', houlong:'喉咙', shengyin:'声音', dengyixia:'等一下', shangdi:'上帝', daogao:'祷告', amen:'阿门' },
    ja: { konnichiwa:'こんにちは', arigatou:'ありがとう', onegaishimasu:'お願いします', hai:'はい', iie:'いいえ', sumimasen:'すみません', watashi:'私', koe:'声', mizu:'水', ocha:'お茶', isha:'医者', itai:'痛い', tasukete:'助けて', matte:'待って', kami:'神様' },
    ru: { privet:'привет', spasibo:'спасибо', pozhaluysta:'пожалуйста', da:'да', net:'нет', izvinite:'извините', ya:'я', golos:'голос', voda:'вода', chay:'чай', vrach:'врач', bol:'боль', pomoshch:'помощь', bog:'Бог', amin:'Аминь' },
    hy: { barev:'բարև', shnorhakalutyun:'շնորհակալություն', ayo:'այո', voch:'ոչ', knereq:'կներեք', khndrum:'խնդրում եմ', yes:'ես', dzayn:'ձայն', jur:'ջուր', tey:'թեյ', bzhishk:'բժիշկ', astvats:'Աստված', amen:'Ամեն' },
    am: { selam:'ሰላም', ameseginalehu:'አመሰግናለሁ', ebakwo:'እባክዎ', awo:'አዎ', ay:'አይ', yikirta:'ይቅርታ', ene:'እኔ', dimts:'ድምፅ', wuha:'ውሃ', shay:'ሻይ', dokter:'ዶክተር', egziabher:'እግዚአብሔር', amen:'አሜን' },
    fa: { salam:'سلام', mamnoon:'ممنون', merci:'مرسی', lotfan:'لطفاً', bale:'بله', na:'نه', bebakhshid:'ببخشید', man:'من', seda:'صدا', ab:'آب', chay:'چای', asal:'عسل', doktor:'دکتر', dard:'درد', komak:'کمک', khoda:'خدا', amin:'آمین', doa:'دعا' }
  };

  function suggestTransliteration(token, langCode) {
    const dict = TRANSLIT_DICTS[langCode];
    if (!dict) return [];
    const k = (token || '').trim().toLowerCase();
    if (!k || !/[a-z]/.test(k)) return [];
    return Object.entries(dict)
      .filter(([lat]) => lat.startsWith(k))
      .sort((a, b) => a[0].length - b[0].length)
      .slice(0, 7)
      .map(([hint, native]) => ({ hint, native }));
  }

  const GLOSSARY = [
    { cat: 'Core App Concepts', term: 'AAC (Augmentative and Alternative Communication)', def: 'Any tool, app, or method that helps a person communicate when they have temporarily or permanently lost their voice or have difficulty speaking.' },
    { cat: 'Core App Concepts', term: 'Offline Speech & Natural Voices', def: 'Turns typed or tapped words into natural, human-sounding speech directly on your iPhone, iPad, or Android device — no subscriptions, no accounts, and works offline.' },
    { cat: 'Core App Concepts', term: 'Smart Word Prediction', def: 'Guesses the next word you are likely to want (adapting privately to your phrasing on-device), saving you from typing every letter.' },
    { cat: 'Core App Concepts', term: 'Full-Screen Flip (Show Large)', def: 'Blows up your message into giant high-contrast letters and flips it 180° so you can show someone across a table or counter.' },
    { cat: 'Core App Concepts', term: 'Write / Draw Pad', def: 'A built-in digital notepad for quick sketches or handwritten notes with your finger or Apple Pencil.' },
    { cat: 'Core App Concepts', term: 'Attention Chime & Visual Alert', def: 'A gentle synthesized bell/chime (with visual flash) to politely get someone’s attention before you speak.' },
    { cat: 'Core App Concepts', term: 'Contextual Tabs', def: 'Organized tabs (Everyday, Faith, Home, Medical, Food & Drink, Shopping, Urgent, Feelings, Work) keeping your most useful words ready by situation.' },
    { cat: 'Learning & Prep Features', term: 'Phrase Harvesting (100% On-Device)', def: 'Import your own exported WhatsApp chats (.txt), emails (.eml/.mbox), or .csv files locally to extract the recurring phrases you naturally use most often.' },
    { cat: 'Learning & Prep Features', term: 'Message Banking (Real Voice Clips)', def: 'Record short clips of your actual voice onto favorite saved phrases (like "I love you" or "God bless you!") while you still have your voice — tapping plays your own real voice offline.' },
    { cat: 'Multilingual & Accessibility', term: 'Bilingual Bridge Mode & Dual-Label Tiles', def: 'Shows your native home-language label right underneath each spoken-language word tile so non-native speakers can tap confidently and speak aloud fluently.' },
    { cat: 'Multilingual & Accessibility', term: 'RTL Support & Phonetic Transliteration', def: 'Full right-to-left layout for Persian (Farsi) plus a live phonetic transliteration bar so you can type non-Latin scripts on a standard Latin keyboard.' }
  ];

  return { LANGUAGES, CONTEXTS, WORD_ICONS, UI_STRINGS, PACKS, GLOSSARY, translateWord, translatePhrase, findBridgeMatches, suggestTransliteration };
})();
