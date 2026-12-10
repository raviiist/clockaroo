# Generates res/values*/strings.xml for all five languages from one table.
import os
L = ["en","hi","kn","es","zh"]
S = {
"app_name":["Clockaroo"]*5,
"age_title":["How old is your child?","आपका बच्चा कितने साल का है?","ನಿಮ್ಮ ಮಗುವಿಗೆ ಎಷ್ಟು ವರ್ಷ?","¿Cuántos años tiene tu niño?","孩子几岁了？"],
"age_little":["4–5 years","4–5 साल","4–5 ವರ್ಷ","4–5 años","4–5岁"],
"age_little_desc":["O'clock and half past","पूरे घंटे और साढ़े","ಪೂರ್ಣ ಗಂಟೆ ಮತ್ತು ಅರ್ಧ ಗಂಟೆ","En punto y y media","整点和半点"],
"age_middle":["6 years","6 साल","6 ವರ್ಷ","6 años","6岁"],
"age_middle_desc":["Every 5 minutes","हर 5 मिनट","ಪ್ರತಿ 5 ನಿಮಿಷ","Cada 5 minutos","每5分钟"],
"age_big":["7–8 years","7–8 साल","7–8 ವರ್ಷ","7–8 años","7–8岁"],
"age_big_desc":["Every minute, morning & night","हर मिनट, सुबह और रात","ಪ್ರತಿ ನಿಮಿಷ, ಬೆಳಿಗ್ಗೆ ಮತ್ತು ರಾತ್ರಿ","Cada minuto, mañana y noche","每一分钟，上午和晚上"],
"age_note":["You can change this later in Parents' corner.","इसे बाद में अभिभावक कोने में बदल सकते हैं।","ಇದನ್ನು ನಂತರ ಪೋಷಕರ ವಿಭಾಗದಲ್ಲಿ ಬದಲಾಯಿಸಬಹುದು.","Puedes cambiarlo luego en el rincón de padres.","以后可以在家长专区更改。"],
"am":["AM","AM","AM","a. m.","上午"],
"pm":["PM","PM","PM","p. m.","下午"],
"now_is":["Now it is","अभी समय है","ಈಗ ಸಮಯ","Ahora:","现在是"],
"home_play":["Play with the clock","घड़ी से खेलो","ಗಡಿಯಾರದೊಂದಿಗೆ ಆಡು","Juega con el reloj","玩时钟"],
"home_play_desc":["Move the hands and learn the time","सुइयाँ घुमाओ, समय सीखो","ಮುಳ್ಳುಗಳನ್ನು ತಿರುಗಿಸಿ ಸಮಯ ಕಲಿ","Mueve las agujas y aprende la hora","拨动指针，学习看时间"],
"home_challenges":["Challenges","चुनौतियाँ","ಸವಾಲುಗಳು","Retos","挑战"],
"home_daily":["Today's challenge","आज की चुनौती","ಇಂದಿನ ಸವಾಲು","Reto de hoy","今日挑战"],
"home_daily_done":["Done for today!","आज का पूरा हुआ!","ಇಂದಿನದು ಮುಗಿಯಿತು!","¡Hecho por hoy!","今天完成啦！"],
"home_real":["Real clock","असली घड़ी","ನಿಜವಾದ ಗಡಿಯಾರ","Reloj real","真实时钟"],
"home_themes":["Clock styles","घड़ी के डिज़ाइन","ಗಡಿಯಾರದ ವಿನ್ಯಾಸಗಳು","Estilos de reloj","时钟样式"],
"home_stickers":["Sticker book","स्टिकर बुक","ಸ್ಟಿಕ್ಕರ್ ಪುಸ್ತಕ","Álbum de pegatinas","贴纸册"],
"home_parents":["Parents","अभिभावक","ಪೋಷಕರು","Padres","家长"],
"trial_days_left":["Free trial · %1$d days left","मुफ़्त ट्रायल · %1$d दिन बाकी","ಉಚಿತ ಪ್ರಯೋಗ · %1$d ದಿನ ಬಾಕಿ","Prueba gratis · quedan %1$d días","免费试用 · 剩余%1$d天"],
"trial_ended":["Free trial ended · a parent can unlock","मुफ़्त ट्रायल ख़त्म · अभिभावक अनलॉक करें","ಉಚಿತ ಪ್ರಯೋಗ ಮುಗಿದಿದೆ · ಪೋಷಕರು ಅನ್‌ಲಾಕ್ ಮಾಡಬಹುದು","Prueba terminada · un adulto puede desbloquear","免费试用已结束 · 请家长解锁"],
"period_morning":["morning","सुबह","ಬೆಳಿಗ್ಗೆ","mañana","上午"],
"period_afternoon":["afternoon","दोपहर","ಮಧ್ಯಾಹ್ನ","tarde","下午"],
"period_evening":["evening","शाम","ಸಂಜೆ","atardecer","傍晚"],
"period_night":["night","रात","ರಾತ್ರಿ","noche","晚上"],
"roman":["Roman","रोमन","ರೋಮನ್","Romanos","罗马数字"],
"zones":["Past / To","बजकर / बजने में","ನಂತರ / ಮೊದಲು","y / menos","过 / 差"],
"minute_numbers":["Minutes","मिनट","ನಿಮಿಷಗಳು","Minutos","分钟"],
"past":["past","बजकर","ನಂತರ","y","过"],
"to":["to","बजने में","ಮೊದಲು","menos","差"],
"hands_hint":["Short hand = hours · Long hand = minutes. Tap a number to see it in Roman!","छोटी सुई = घंटे · बड़ी सुई = मिनट। रोमन देखने के लिए किसी अंक को छुओ!","ಚಿಕ್ಕ ಮುಳ್ಳು = ಗಂಟೆ · ದೊಡ್ಡ ಮುಳ್ಳು = ನಿಮಿಷ. ರೋಮನ್ ಸಂಖ್ಯೆ ನೋಡಲು ಅಂಕೆಯನ್ನು ಮುಟ್ಟು!","Aguja corta = horas · Aguja larga = minutos. ¡Toca un número para verlo en romano!","短针表示小时 · 长针表示分钟。点一下数字，看看罗马数字！"],
"real_hint":["This is the real time right now. The thin hand counts the seconds.","यह अभी का असली समय है। पतली सुई सेकंड गिनती है।","ಇದು ಈಗಿನ ನಿಜವಾದ ಸಮಯ. ತೆಳ್ಳಗಿನ ಮುಳ್ಳು ಸೆಕೆಂಡುಗಳನ್ನು ಎಣಿಸುತ್ತದೆ.","Esta es la hora real ahora. La aguja fina cuenta los segundos.","这是现在的真实时间。细细的秒针在数秒。"],
"ch_set":["Set the clock","घड़ी सेट करो","ಗಡಿಯಾರ ಹೊಂದಿಸು","Pon la hora","拨时钟"],
"ch_set_desc":["Move the hands to show the time","सुइयाँ घुमाकर समय दिखाओ","ಮುಳ್ಳುಗಳನ್ನು ತಿರುಗಿಸಿ ಸಮಯ ತೋರಿಸು","Mueve las agujas para mostrar la hora","拨动指针，拨到正确时间"],
"ch_read":["Read the clock","घड़ी पढ़ो","ಗಡಿಯಾರ ಓದು","Lee el reloj","认时钟"],
"ch_read_desc":["What time does the clock show?","घड़ी में कितने बजे हैं?","ಗಡಿಯಾರ ಎಷ್ಟು ಗಂಟೆ ತೋರಿಸುತ್ತಿದೆ?","¿Qué hora marca el reloj?","时钟显示几点？"],
"ch_match":["Find the clock","घड़ी ढूँढो","ಗಡಿಯಾರ ಹುಡುಕು","Encuentra el reloj","找时钟"],
"ch_match_desc":["Which clock shows this time?","कौन-सी घड़ी यह समय दिखा रही है?","ಯಾವ ಗಡಿಯಾರ ಈ ಸಮಯ ತೋರಿಸುತ್ತದೆ?","¿Qué reloj marca esta hora?","哪个时钟显示这个时间？"],
"ch_myday":["My day","मेरा दिन","ನನ್ನ ದಿನ","Mi día","我的一天"],
"ch_myday_desc":["Set the clock for daily routines","रोज़ के कामों का समय सेट करो","ದಿನಚರಿಯ ಸಮಯ ಹೊಂದಿಸು","Pon la hora de tus rutinas","为日常活动拨时间"],
"ch_fix":["Fix the broken clock","बिगड़ी घड़ी ठीक करो","ಕೆಟ್ಟ ಗಡಿಯಾರ ಸರಿಪಡಿಸು","Arregla el reloj","修好时钟"],
"ch_fix_desc":["This clock is wrong. Fix it!","यह घड़ी गलत है। इसे ठीक करो!","ಈ ಗಡಿಯಾರ ತಪ್ಪಾಗಿದೆ. ಸರಿಪಡಿಸು!","Este reloj está mal. ¡Arréglalo!","这个时钟错了，把它修好！"],
"ch_howlong":["How long?","कितनी देर बाद?","ಎಷ್ಟು ಹೊತ್ತಿನ ನಂತರ?","¿Cuánto tiempo?","过多久？"],
"ch_howlong_desc":["What time will it be later?","बाद में कितने बजेंगे?","ನಂತರ ಎಷ್ಟು ಗಂಟೆ ಆಗುತ್ತದೆ?","¿Qué hora será después?","过一会儿是几点？"],
"ch_speed":["Speed round","तेज़ राउंड","ವೇಗದ ಸುತ್ತು","Ronda rápida","快速挑战"],
"ch_speed_desc":["Read as many clocks as you can in 60 seconds","60 सेकंड में जितनी घड़ियाँ पढ़ सको","60 ಸೆಕೆಂಡುಗಳಲ್ಲಿ ಎಷ್ಟು ಸಾಧ್ಯವೋ ಅಷ್ಟು ಗಡಿಯಾರ ಓದು","Lee todos los relojes que puedas en 60 segundos","60秒内尽量多认时钟"],
"q_set":["Show %1$s","%1$s दिखाओ","%1$s ತೋರಿಸು","Muestra: %1$s","请拨到%1$s"],
"q_fix":["Oops! Fix the clock to show %1$s","अरे! घड़ी ठीक करके %1$s दिखाओ","ಅಯ್ಯೋ! ಗಡಿಯಾರ ಸರಿಪಡಿಸಿ %1$s ತೋರಿಸು","¡Ups! Arregla el reloj: %1$s","哎呀！把时钟修到%1$s"],
"q_myday":["%1$s is at %2$s. Set the clock!","%1$s का समय %2$s है। घड़ी सेट करो!","%1$s ಸಮಯ %2$s. ಗಡಿಯಾರ ಹೊಂದಿಸು!","%1$s: %2$s. ¡Pon la hora!","%1$s是%2$s，拨好时钟！"],
"q_read":["What time is it?","कितने बजे हैं?","ಎಷ್ಟು ಗಂಟೆ?","¿Qué hora es?","现在几点？"],
"q_match":["Which clock shows %1$s?","कौन-सी घड़ी %1$s दिखा रही है?","ಯಾವ ಗಡಿಯಾರ %1$s ತೋರಿಸುತ್ತದೆ?","¿Qué reloj marca esto? %1$s","哪个时钟是%1$s？"],
"q_howlong":["It is %1$s now. What time will it be in %2$d minutes?","अभी %1$s है। %2$d मिनट बाद कितने बजेंगे?","ಈಗ %1$s. %2$d ನಿಮಿಷದ ನಂತರ ಎಷ್ಟು ಗಂಟೆ?","Ahora: %1$s. ¿Qué hora será en %2$d minutos?","现在是%1$s，%2$d分钟后是几点？"],
"check":["Check","जाँचो","ಪರಿಶೀಲಿಸು","Comprobar","检查"],
"wrong":["Almost! Try again","लगभग! फिर कोशिश करो","ಸ್ವಲ್ಪದರಲ್ಲಿ ತಪ್ಪಿತು! ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು","¡Casi! Inténtalo otra vez","差一点！再试一次"],
"hint":["Follow the light hands to help you","हल्की सुइयों को देखकर मदद लो","ಮಸುಕಾದ ಮುಳ್ಳುಗಳನ್ನು ನೋಡಿ ಸಹಾಯ ಪಡೆ","Sigue las agujas claritas para ayudarte","看看浅色的指针提示"],
"time_left":["%1$d s","%1$d से.","%1$d ಸೆ.","%1$d s","%1$d秒"],
"result_title":["Round complete!","राउंड पूरा!","ಸುತ್ತು ಮುಗಿಯಿತು!","¡Ronda completa!","本轮完成！"],
"result_stars":["+%1$d stars","+%1$d सितारे","+%1$d ನಕ್ಷತ್ರಗಳು","+%1$d estrellas","+%1$d颗星"],
"result_sticker":["New sticker!","नया स्टिकर!","ಹೊಸ ಸ್ಟಿಕ್ಕರ್!","¡Pegatina nueva!","新贴纸！"],
"result_theme":["New clock unlocked: %1$s","नई घड़ी खुली: %1$s","ಹೊಸ ಗಡಿಯಾರ ತೆರೆಯಿತು: %1$s","Nuevo reloj desbloqueado: %1$s","解锁新时钟：%1$s"],
"play_again":["Play again","फिर खेलो","ಮತ್ತೆ ಆಡು","Otra vez","再玩一次"],
"themes_title":["Clock styles","घड़ी के डिज़ाइन","ಗಡಿಯಾರದ ವಿನ್ಯಾಸಗಳು","Estilos de reloj","时钟样式"],
"themes_auto":["New style every visit","हर बार नया डिज़ाइन","ಪ್ರತಿ ಬಾರಿ ಹೊಸ ವಿನ್ಯಾಸ","Estilo nuevo cada vez","每次换新样式"],
"themes_need":["%1$d ⭐ needed","%1$d ⭐ चाहिए","%1$d ⭐ ಬೇಕು","Necesitas %1$d ⭐","需要%1$d ⭐"],
"themes_seconds":["Seconds hand","सेकंड की सुई","ಸೆಕೆಂಡು ಮುಳ್ಳು","Segundero","秒针"],
"locked":["Ask a parent to unlock","अनलॉक के लिए अभिभावक से पूछो","ಅನ್‌ಲಾಕ್‌ಗಾಗಿ ಪೋಷಕರನ್ನು ಕೇಳು","Pide a un adulto que lo desbloquee","请家长解锁"],
"stickers_title":["Sticker book","स्टिकर बुक","ಸ್ಟಿಕ್ಕರ್ ಪುಸ್ತಕ","Álbum de pegatinas","贴纸册"],
"stickers_count":["%1$d of %2$d stickers","%2$d में से %1$d स्टिकर","%2$d ರಲ್ಲಿ %1$d ಸ್ಟಿಕ್ಕರ್‌ಗಳು","%1$d de %2$d pegatinas","已收集%1$d/%2$d张"],
"gate_title":["For grown-ups","बड़ों के लिए","ದೊಡ್ಡವರಿಗೆ","Para adultos","家长专用"],
"gate_desc":["Please ask a grown-up to answer","कृपया किसी बड़े से जवाब दिलवाएँ","ದಯವಿಟ್ಟು ದೊಡ್ಡವರಿಂದ ಉತ್ತರಿಸಿ","Pide a un adulto que responda","请让大人来回答"],
"gate_q":["%1$d × %2$d = ?"]*5,
"parent_title":["Parents' corner","अभिभावक कोना","ಪೋಷಕರ ವಿಭಾಗ","Rincón de padres","家长专区"],
"unlock_title":["Unlock everything","सब कुछ अनलॉक करें","ಎಲ್ಲವನ್ನೂ ಅನ್‌ಲಾಕ್ ಮಾಡಿ","Desbloquear todo","解锁全部"],
"unlock_desc":["All challenges, all 10 clock styles, the real clock and the sticker book. One-time purchase, no subscription, no ads.","सभी चुनौतियाँ, सभी 10 घड़ी डिज़ाइन, असली घड़ी और स्टिकर बुक। एक बार की ख़रीद, कोई सदस्यता नहीं, कोई विज्ञापन नहीं।","ಎಲ್ಲಾ ಸವಾಲುಗಳು, ಎಲ್ಲಾ 10 ಗಡಿಯಾರ ವಿನ್ಯಾಸಗಳು, ನಿಜವಾದ ಗಡಿಯಾರ ಮತ್ತು ಸ್ಟಿಕ್ಕರ್ ಪುಸ್ತಕ. ಒಂದೇ ಬಾರಿ ಖರೀದಿ, ಚಂದಾದಾರಿಕೆ ಇಲ್ಲ, ಜಾಹೀರಾತು ಇಲ್ಲ.","Todos los retos, los 10 estilos de reloj, el reloj real y el álbum. Pago único, sin suscripción ni anuncios.","全部挑战、全部10种时钟样式、真实时钟和贴纸册。一次购买，无订阅，无广告。"],
"unlock_btn":["Unlock for %1$s","%1$s में अनलॉक करें","%1$s ಗೆ ಅನ್‌ಲಾಕ್ ಮಾಡಿ","Desbloquear por %1$s","%1$s 解锁"],
"unlock_btn_noprice":["Unlock","अनलॉक करें","ಅನ್‌ಲಾಕ್ ಮಾಡಿ","Desbloquear","解锁"],
"restore":["Restore purchase","ख़रीद वापस लाएँ","ಖರೀದಿಯನ್ನು ಮರುಸ್ಥಾಪಿಸಿ","Restaurar compra","恢复购买"],
"unlocked_thanks":["Full version unlocked. Thank you!","पूरा संस्करण अनलॉक है। धन्यवाद!","ಪೂರ್ಣ ಆವೃತ್ತಿ ಅನ್‌ಲಾಕ್ ಆಗಿದೆ. ಧನ್ಯವಾದಗಳು!","Versión completa desbloqueada. ¡Gracias!","完整版已解锁，谢谢！"],
"billing_unavailable":["Google Play is not available right now. Please try again later.","Google Play अभी उपलब्ध नहीं है। बाद में फिर कोशिश करें।","Google Play ಈಗ ಲಭ್ಯವಿಲ್ಲ. ನಂತರ ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.","Google Play no está disponible ahora. Inténtalo más tarde.","Google Play 暂时不可用，请稍后再试。"],
"progress_title":["Progress","प्रगति","ಪ್ರಗತಿ","Progreso","学习进度"],
"rounds_played":["Rounds: %1$d","राउंड: %1$d","ಸುತ್ತುಗಳು: %1$d","Rondas: %1$d","轮数：%1$d"],
"total_stars":["Stars: %1$d","सितारे: %1$d","ನಕ್ಷತ್ರಗಳು: %1$d","Estrellas: %1$d","星星：%1$d"],
"accuracy":["%1$d%% right","%1$d%% सही","%1$d%% ಸರಿ","%1$d%% bien","正确%1$d%%"],
"tricky_title":["Tricky times","मुश्किल समय","ಕಷ್ಟದ ಸಮಯಗಳು","Horas difíciles","容易错的时间"],
"tricky_none":["None yet. Great!","अभी कोई नहीं। बढ़िया!","ಇನ್ನೂ ಯಾವುದೂ ಇಲ್ಲ. ಚೆನ್ನಾಗಿದೆ!","Ninguna todavía. ¡Genial!","还没有，真棒！"],
"settings_title":["Settings","सेटिंग्स","ಸೆಟ್ಟಿಂಗ್‌ಗಳು","Ajustes","设置"],
"set_language":["Language","भाषा","ಭಾಷೆ","Idioma","语言"],
"set_age":["Child's level","बच्चे का स्तर","ಮಗುವಿನ ಮಟ್ಟ","Nivel del niño","孩子的级别"],
"set_roman":["Show Roman numerals","रोमन अंक दिखाएँ","ರೋಮನ್ ಅಂಕಿಗಳನ್ನು ತೋರಿಸು","Mostrar números romanos","显示罗马数字"],
"set_zones":["Show past / to colours","बजकर / बजने में रंग दिखाएँ","ನಂತರ / ಮೊದಲು ಬಣ್ಣಗಳನ್ನು ತೋರಿಸು","Mostrar colores y / menos","显示过/差颜色"],
"set_minutes":["Show minute numbers","मिनट के अंक दिखाएँ","ನಿಮಿಷದ ಅಂಕಿಗಳನ್ನು ತೋರಿಸು","Mostrar los minutos","显示分钟数字"],
"set_sound":["Sounds","आवाज़ें","ಶಬ್ದಗಳು","Sonidos","音效"],
"set_voice":["Speak the time","समय बोलकर बताएँ","ಸಮಯವನ್ನು ಹೇಳು","Decir la hora en voz alta","朗读时间"],
"test_voice":["Test voice","आवाज़ जाँचें","ಧ್ವನಿ ಪರೀಕ್ಷಿಸಿ","Probar voz","试听"],
"install_voice":["Install voice for this language","इस भाषा की आवाज़ इंस्टॉल करें","ಈ ಭಾಷೆಯ ಧ್ವನಿ ಇನ್‌ಸ್ಟಾಲ್ ಮಾಡಿ","Instalar voz para este idioma","安装该语言的语音"],
"voice_missing":["This phone has no voice for this language yet.","इस फ़ोन में अभी इस भाषा की आवाज़ नहीं है।","ಈ ಫೋನ್‌ನಲ್ಲಿ ಈ ಭಾಷೆಯ ಧ್ವನಿ ಇನ್ನೂ ಇಲ್ಲ.","Este teléfono aún no tiene voz para este idioma.","这部手机还没有该语言的语音。"],
"routines_title":["Daily routine times","रोज़ के कामों का समय","ದಿನಚರಿಯ ಸಮಯಗಳು","Horarios de rutina","日常作息时间"],
"routines_desc":["Used in the “My day” challenge. Set them to your child's real day.","“मेरा दिन” चुनौती में इस्तेमाल होते हैं। अपने बच्चे की असली दिनचर्या के अनुसार रखें।","“ನನ್ನ ದಿನ” ಸವಾಲಿನಲ್ಲಿ ಬಳಸಲಾಗುತ್ತದೆ. ನಿಮ್ಮ ಮಗುವಿನ ನಿಜವಾದ ದಿನಚರಿಗೆ ಹೊಂದಿಸಿ.","Se usan en el reto «Mi día». Ajústalos al día real de tu niño.","用于「我的一天」挑战，请按孩子的实际作息设置。"],
"r_wake":["Wake up","उठना","ಏಳುವುದು","Despertar","起床"],
"r_breakfast":["Breakfast","नाश्ता","ತಿಂಡಿ","Desayuno","早饭"],
"r_school":["School","स्कूल","ಶಾಲೆ","Escuela","上学"],
"r_lunch":["Lunch","दोपहर का खाना","ಮಧ್ಯಾಹ್ನದ ಊಟ","Almuerzo","午饭"],
"r_play":["Play time","खेल का समय","ಆಟದ ಸಮಯ","Hora de jugar","玩耍"],
"r_homework":["Homework","गृहकार्य","ಮನೆಪಾಠ","Tarea","写作业"],
"r_bath":["Bath time","नहाने का समय","ಸ್ನಾನದ ಸಮಯ","Hora del baño","洗澡"],
"r_dinner":["Dinner","रात का खाना","ರಾತ್ರಿಯ ಊಟ","Cena","晚饭"],
"r_sleep":["Bed time","सोने का समय","ಮಲಗುವ ಸಮಯ","Hora de dormir","睡觉"],
"about":["No ads. No data collected. Works offline.","कोई विज्ञापन नहीं। कोई डेटा नहीं लिया जाता। बिना इंटरनेट चलता है।","ಜಾಹೀರಾತು ಇಲ್ಲ. ಯಾವುದೇ ಡೇಟಾ ಸಂಗ್ರಹಿಸುವುದಿಲ್ಲ. ಇಂಟರ್ನೆಟ್ ಇಲ್ಲದೆ ಕೆಲಸ ಮಾಡುತ್ತದೆ.","Sin anuncios. No recopila datos. Funciona sin internet.","无广告，不收集任何数据，可离线使用。"],
"th_sunny":["Sunny","सनी","ಬಿಸಿಲು","Soleado","阳光"],
"th_ocean":["Ocean","समुद्र","ಸಮುದ್ರ","Océano","海洋"],
"th_space":["Space Rocket","अंतरिक्ष रॉकेट","ಬಾಹ್ಯಾಕಾಶ ರಾಕೆಟ್","Cohete espacial","太空火箭"],
"th_jungle":["Jungle","जंगल","ಕಾಡು","Selva","丛林"],
"th_candy":["Candy","कैंडी","ಕ್ಯಾಂಡಿ","Caramelo","糖果"],
"th_cuckoo":["Cuckoo Wood","कोयल घड़ी","ಕೋಗಿಲೆ ಗಡಿಯಾರ","Cucú de madera","布谷鸟木钟"],
"th_rainbow":["Rainbow","इंद्रधनुष","ಕಾಮನಬಿಲ್ಲು","Arcoíris","彩虹"],
"th_snow":["Snowy","बर्फ़ीला","ಹಿಮ","Nevado","冰雪"],
"th_dino":["Dino Land","डायनो लैंड","ಡೈನೋ ಲೋಕ","Tierra dino","恐龙乐园"],
"th_royal":["Royal Roman","शाही रोमन","ರಾಜ ರೋಮನ್","Romano real","皇家罗马"],
}

for k in ["th_sunny","th_ocean","th_space","th_jungle","th_candy","th_cuckoo","th_rainbow","th_snow","th_dino","th_royal"]: S.pop(k, None)
S["app_name"]=["Clockaroo"]*5
S["unlock_desc"]=["All challenges, all 12 clock designs, the real clock, kids' alarms and the sticker book. One-time purchase, no subscription, no ads.","सभी चुनौतियाँ, सभी 12 घड़ी डिज़ाइन, असली घड़ी, बच्चों का अलार्म और स्टिकर बुक। एक बार की ख़रीद, कोई सदस्यता नहीं, कोई विज्ञापन नहीं।","ಎಲ್ಲಾ ಸವಾಲುಗಳು, ಎಲ್ಲಾ 12 ಗಡಿಯಾರ ವಿನ್ಯಾಸಗಳು, ನಿಜವಾದ ಗಡಿಯಾರ, ಮಕ್ಕಳ ಅಲಾರ್ಮ್ ಮತ್ತು ಸ್ಟಿಕ್ಕರ್ ಪುಸ್ತಕ. ಒಂದೇ ಬಾರಿ ಖರೀದಿ, ಚಂದಾದಾರಿಕೆ ಇಲ್ಲ, ಜಾಹೀರಾತು ಇಲ್ಲ.","Todos los retos, los 12 relojes, el reloj real, las alarmas y el álbum. Pago único, sin suscripción ni anuncios.","全部挑战、全部12款时钟、真实时钟、儿童闹钟和贴纸册。一次购买，无订阅，无广告。"]
S.update({
"th_classic":["Sunny Classic","सनी क्लासिक","ಬಿಸಿಲು ಕ್ಲಾಸಿಕ್","Clásico soleado","阳光经典"],
"th_owl":["Wise Owl","समझदार उल्लू","ಜಾಣ ಗೂಬೆ","Búho sabio","聪明猫头鹰"],
"th_cuckoo":["Cuckoo House","कोयल घर","ಕೋಗಿಲೆ ಮನೆ","Casita cucú","布谷鸟小屋"],
"th_cat":["Kitty Clock","बिल्ली घड़ी","ಬೆಕ್ಕಿನ ಗಡಿಯಾರ","Reloj gatito","小猫钟"],
"th_alarm":["Ring-Ring Alarm","ट्रिंग-ट्रिंग अलार्म","ಟ್ರಿಂಗ್ ಟ್ರಿಂಗ್ ಅಲಾರ್ಮ್","Despertador ring-ring","叮铃闹钟"],
"th_modern":["Cool Square","कूल चौकोर","ಕೂಲ್ ಚೌಕ","Cuadrado moderno","酷炫方钟"],
"th_rocket":["Space Rocket","अंतरिक्ष रॉकेट","ಬಾಹ್ಯಾಕಾಶ ರಾಕೆಟ್","Cohete espacial","太空火箭"],
"th_flower":["Flower Petals","फूल की पंखुड़ियाँ","ಹೂವಿನ ದಳಗಳು","Pétalos de flor","花瓣钟"],
"th_grandfather":["Grandpa Pendulum","दादाजी की घड़ी","ಅಜ್ಜನ ಲೋಲಕ ಗಡಿಯಾರ","Reloj del abuelo","爷爷的摆钟"],
"th_aquarium":["Fish Tank","मछलीघर","ಮೀನಿನ ತೊಟ್ಟಿ","Pecera","鱼缸钟"],
"th_teddy":["Teddy Bear","टेडी भालू","ಟೆಡ್ಡಿ ಕರಡಿ","Osito de peluche","泰迪熊"],
"th_planet":["Planet (no numbers!)","ग्रह (बिना अंक!)","ಗ್ರಹ (ಅಂಕಿ ಇಲ್ಲ!)","Planeta (¡sin números!)","星球（没有数字！）"],
"home_play_go":["Let's play!","चलो खेलें!","ಆಡೋಣ!","¡A jugar!","开始玩！"],
"home_alarm":["Alarm","अलार्म","ಅಲಾರ್ಮ್","Alarma","闹钟"],
"alarm_title":["My alarms","मेरे अलार्म","ನನ್ನ ಅಲಾರ್ಮ್‌ಗಳು","Mis alarmas","我的闹钟"],
"alarm_new":["New alarm","नया अलार्म","ಹೊಸ ಅಲಾರ್ಮ್","Nueva alarma","新闹钟"],
"alarm_none":["No alarms yet. Make your first one!","अभी कोई अलार्म नहीं। पहला बनाओ!","ಇನ್ನೂ ಅಲಾರ್ಮ್ ಇಲ್ಲ. ಮೊದಲನೆಯದನ್ನು ಮಾಡು!","Aún no hay alarmas. ¡Crea la primera!","还没有闹钟，来设第一个吧！"],
"alarm_set_hint":["Move the hands to choose the alarm time","अलार्म का समय चुनने के लिए सुइयाँ घुमाओ","ಅಲಾರ್ಮ್ ಸಮಯ ಆರಿಸಲು ಮುಳ್ಳುಗಳನ್ನು ತಿರುಗಿಸು","Mueve las agujas para elegir la hora","拨动指针选择闹钟时间"],
"alarm_what":["What is it for?","यह किसलिए है?","ಇದು ಯಾವುದಕ್ಕೆ?","¿Para qué es?","闹钟提醒什么？"],
"alarm_sound":["Sound","आवाज़","ಶಬ್ದ","Sonido","铃声"],
"alarm_every_day":["Every day","हर दिन","ಪ್ರತಿದಿನ","Todos los días","每天"],
"alarm_once":["Only once","सिर्फ़ एक बार","ಒಮ್ಮೆ ಮಾತ್ರ","Solo una vez","仅一次"],
"alarm_save":["Save alarm","अलार्म सेव करो","ಅಲಾರ್ಮ್ ಉಳಿಸು","Guardar alarma","保存闹钟"],
"alarm_ring":["Ring ring! %1$s time!","ट्रिंग ट्रिंग! %1$s का समय!","ಟ್ರಿಂಗ್ ಟ್ರಿಂಗ್! %1$s ಸಮಯ!","¡Ring ring! ¡Hora de: %1$s!","叮铃铃！%1$s时间到啦！"],
"alarm_stop":["Stop","बंद करो","ನಿಲ್ಲಿಸು","Parar","停止"],
"alarm_snooze":["5 more minutes","5 मिनट और","ಇನ್ನೂ 5 ನಿಮಿಷ","5 minutos más","再等5分钟"],
"alarm_notif_text":["Tap to stop the alarm","अलार्म बंद करने के लिए छुओ","ಅಲಾರ್ಮ್ ನಿಲ್ಲಿಸಲು ಮುಟ್ಟು","Toca para parar la alarma","点击关闭闹钟"],
"alarm_late_hint":["Alarms may ring a few minutes late. A grown-up can allow on-time alarms in Parents' corner.","अलार्म कुछ मिनट देर से बज सकता है। अभिभावक कोने में बड़े समय पर अलार्म की अनुमति दे सकते हैं।","ಅಲಾರ್ಮ್ ಕೆಲವು ನಿಮಿಷ ತಡವಾಗಿ ಬಾರಿಸಬಹುದು. ಪೋಷಕರ ವಿಭಾಗದಲ್ಲಿ ದೊಡ್ಡವರು ಸಮಯಕ್ಕೆ ಸರಿಯಾದ ಅಲಾರ್ಮ್‌ಗೆ ಅನುಮತಿ ನೀಡಬಹುದು.","Las alarmas pueden sonar unos minutos tarde. Un adulto puede permitir alarmas puntuales en el rincón de padres.","闹钟可能会晚几分钟响。家长可以在家长专区开启准时闹钟。"],
"alarm_exact_btn":["Allow on-time alarms","समय पर अलार्म की अनुमति दें","ಸಮಯಕ್ಕೆ ಸರಿಯಾದ ಅಲಾರ್ಮ್‌ಗೆ ಅನುಮತಿ ನೀಡಿ","Permitir alarmas puntuales","允许准时闹钟"],
"alarm_notif_off":["Notifications are off, so alarms can't ring when the app is closed.","सूचनाएँ बंद हैं, इसलिए ऐप बंद होने पर अलार्म नहीं बजेगा।","ಅಧಿಸೂಚನೆಗಳು ಆಫ್ ಆಗಿವೆ, ಹಾಗಾಗಿ ಆ್ಯಪ್ ಮುಚ್ಚಿದಾಗ ಅಲಾರ್ಮ್ ಬಾರಿಸುವುದಿಲ್ಲ.","Las notificaciones están desactivadas: la alarma no sonará con la app cerrada.","通知已关闭，应用关闭时闹钟无法响铃。"],
"alarm_notif_btn":["Turn on notifications","सूचनाएँ चालू करें","ಅಧಿಸೂಚನೆಗಳನ್ನು ಆನ್ ಮಾಡಿ","Activar notificaciones","开启通知"],
"alarm_all_good":["Alarms are ready to ring on time.","अलार्म समय पर बजने के लिए तैयार हैं।","ಅಲಾರ್ಮ್‌ಗಳು ಸಮಯಕ್ಕೆ ಸರಿಯಾಗಿ ಬಾರಿಸಲು ಸಿದ್ಧ.","Las alarmas sonarán a su hora.","闹钟已准备好准时响铃。"],
"alarm_set_for":["Alarm set for %1$s","अलार्म %1$s के लिए लगा","%1$s ಗೆ ಅಲಾರ್ಮ್ ಇಡಲಾಗಿದೆ","Alarma puesta: %1$s","闹钟已设为%1$s"],
"s_cuckoo":["Cuckoo bird","कोयल","ಕೋಗಿಲೆ","Pájaro cucú","布谷鸟"],
"s_bells":["Happy bells","खुश घंटियाँ","ಸಂತಸದ ಗಂಟೆಗಳು","Campanitas","欢乐铃铛"],
"s_magic":["Magic tune","जादुई धुन","ಮಾಯಾ ರಾಗ","Melodía mágica","魔法旋律"],
"s_boing":["Boing boing","बोइंग बोइंग","ಬೋಯಿಂಗ್ ಬೋಯಿಂಗ್","Boing boing","蹦蹦跳"],
"s_robot":["Robot beeps","रोबोट बीप","ರೋಬೋಟ್ ಬೀಪ್","Pitidos de robot","机器人哔哔"],
})

PRAISE = [
 ["Super!","Well done!","You got it!","Amazing!","Brilliant!"],
 ["शाबाश!","बहुत बढ़िया!","सही जवाब!","कमाल है!"],
 ["ಭೇಷ್!","ತುಂಬಾ ಚೆನ್ನಾಗಿದೆ!","ಸರಿಯಾದ ಉತ್ತರ!","ಅದ್ಭುತ!"],
 ["¡Súper!","¡Muy bien!","¡Lo lograste!","¡Genial!"],
 ["太棒了！","做得好！","答对啦！","真厉害！"],
]
def esc(s):
    s = s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
    s = s.replace("\\","\\\\").replace("'","\\'").replace('"','\\"')
    if s.startswith("@") or s.startswith("?"): s = "\\" + s
    return s
base = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app/src/main/res")
HERE = os.path.dirname(os.path.abspath(__file__))
import importlib.util
def load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, "lang", name + ".py"))
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m
NEWKEYS = load("new_keys").N
EXTRA = ["ta","te","bn","ar","fr","pt","ru","ja","de"]
ALL = L + EXTRA
def table(lang):
    """key -> text for one language (English fills any gap, with a warning)."""
    out = {}
    if lang in L:
        i = L.index(lang)
        for k, v in S.items(): out[k] = v[i]
        praise = PRAISE[i]
    else:
        T = load(lang).T
        for k, v in S.items():
            if k in T: out[k] = T[k]
            elif k in ("app_name", "gate_q"): out[k] = v[0]
            else:
                print("  missing", lang, k); out[k] = v[0]
        praise = T["praise"]
    for k, per in NEWKEYS.items(): out[k] = per[lang]
    return out, praise
for lang in ALL:
    tab, praise = table(lang)
    d = f"{base}/values" + ("" if lang == "en" else f"-{lang}")
    os.makedirs(d, exist_ok=True)
    out = ['<?xml version="1.0" encoding="utf-8"?>', '<resources>']
    for k, v in tab.items():
        if k == "app_name":
            if lang == "en": out.append(f'    <string name="app_name" translatable="false">{esc(v)}</string>')
            continue
        out.append(f'    <string name="{k}">{esc(v)}</string>')
    out.append('    <string-array name="praise">')
    for p in praise: out.append(f'        <item>{esc(p)}</item>')
    out.append('    </string-array>')
    out.append('</resources>')
    open(f"{d}/strings.xml", "w", encoding="utf-8").write("\n".join(out) + "\n")
print("ok", len(ALL), "languages,", len(table("en")[0]), "strings")
