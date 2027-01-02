# Hey Shri — Free Hindi Voice Assistant (v7.54)

## v7.54 — smooth premium open animation
- Girl wahi, animation nayi lay me: poster slow cinematic
  settle, particles naram converge, voice-wave orb saans
  jaisa, naam ek-ek akshar bina jhatke. Exact strong
  ease-out/ease-in-out curves, cached drawing, vsync frame.
  ~2.85 second, tap = skip.

## v7.53 — cinematic open animation (robot hata)
- App khulte hi andhere me roshni, girl ki jhalak zoom ke
  saath saaf, voice-wave ka jeevant gola, "HeyShri" bada
  naam akshar-akshar, sunehri lakeer, tagline. ~3 second,
  tap = skip. Robot open animation se hata diya.

## v7.52 — app open animation + har button animation
- App khulte hi premium entry animation (code se): andhera
  gradient, chamakte sitaare, phailti glow ring, pyara robot
  uchhal kar aaye, "HeyShri" akshar ek-ek karke, tagline
  "Dekhe • Sune • Samjhe", shimmer bar. ~2.6 second, tap =
  skip. Wake word se khule to splash nahi, turant sunegi.
- Splash ke baad home ek-ek karke upar aaye (stagger).
- Har button tap par ripple + uchhal + glow — menu, gear,
  bell, chips, cards, mic, send, call, dialog, settings,
  permission, suggestion sab jagah.

## v7.51 — premium + interesting look
- Premium glass: 3-stop gradient, naram kinara, gehra
  shadow, dabne par ripple + uchhal. Chat bubble kata
  kona, input pill/send/call/mic mehenga look.
- Boring nahi: background dheere zoom + udte sitaare,
  greeting badalta rahe, upar suggestion chips (Reel
  lagao / Trending song / Status lagao / Screen dekho),
  sunne-sochne par wave, robot ke aas-paas twinkle.
- Girl ka face saaf, chat top fade waisa hi. Kaam
  (command/wake/call) kuch nahi badla.

## v7.50 — app khule, search nahi; wake/reel/song pakka
- App ka naam bola (DigiLocker/Instagram/WhatsApp/CapCut ya
  phone me installed koi bhi) to wahi app khulegi, YouTube/
  Google search kabhi nahi. Devanagari naam bhi chalega
  (डीजी लॉकर = DigiLocker). App na mile to sach bolegi.
- DigiLocker khulkar screen dekh kar document list batayegi;
  login/OTP/PIN par ruk kar bolegi, khud type nahi karegi.
- Mana karne par wahi galti usi baatcheet me dobara nahi
  ("YouTube par search nahi karna hai" yaad rahega).
- "Koi bhi/trending song play karo" par khud trending Hindi
  song chune gi, play dabakar baj raha hai verify karegi.
  Naam baar-baar nahi poochhegi.
- Wake: "Hey Shri/Hey Siri/हे श्री" par orb jaagega + mic on.
  Setup me wake ka sachha status (sun rahi/model/battery),
  tap par theek hoga. Battery restriction OFF wala button.
- Robot premium: jaagte hi uchhal + dil chamak, bhavein se
  sunna-bolna-sochna-soya saaf dikhega.
- Agent SkyDive jaisa: kadam fail ho to wait/scroll/back/
  dusra raasta 2-3 baar try, status me batayegi kya kar
  rahi hai. Sach me atke tabhi rukegi, wajah ke saath.
- Reel: "reel lagao/play" seedha Reels khulega, chal rahi
  hai verify hoga, na ho to tab/deep-link dobara try.
- Aam baat ("bahut achha hai") par pyaar se jawab, "Phir se
  boliye" nahi.
- InShot bola to InShot hi khulega (इंसर्ट/इंसॉर्ट bhi
  pehchane), CapCut nahi. Project kholo, cut, filter,
  export — poora edit agent khud karega, resolution best
  1080p khud chune ga, confirm baar-baar nahi poochhega.
- Chat ka upar kinara gradient fade — hard line nahi.
  Mic proper icon (emoji nahi), bolna band hote hi khud
  send. Menu me New chat (yaad rakho / sab bhool jao chunav).
- Call = live baat-cheet: badi screen robot, timer/status,
  bolte time tok sakte ho, kaam bhi karwaye, chup 45
  second rahe to call khud band, band button saaf.

## v7.49 — v7.48 hi, naya release
- v7.48 ka APK build pass tha, release publish GitHub ki
  taraf se fail hua. Isliye wahi sab v7.49 me dobara.

## v7.48 — phone-agent, compound pakka, mic button
- "Instagram open karo aur meri profile ki 1 reel story par
  lagao" poora chalega: profile verify, pehli reel, Share,
  Add to story — har kadam screen dekh kar. "Ho gaya" sirf
  asal confirm par, atke to sach kahan atka.
- Phone-agent loop: koi bhi command — screenshot +
  accessibility tree Gemini ko, ek kadam tap/type/scroll,
  phir screen dekh kar verify, agla kadam. Video editing,
  profile, setting sab isi se. Payment/password/OTP par
  ruk kar poochhegi, baaki khud karegi. Kadam gin kar status.
- Orb/home mic: chup hote hi ~1.2s me command khud chalega
  (TinyASR atka rehne wala bug fix), bolte time status dikhega
  "chup hote hi chalega". Orb tap = baat khatm, cancel nahi.
- Chat bada (kandhe tak, face saaf), mic button alag —
  bolkar text type hoga, send khud dabao. Call side me hi.

## v7.47 — pura check, Groq hata, call smart
- Groq poora hataya (key box, dimag route, label sab).
  Dimag sirf Gemini key se; key na ho to offline/memory
  jawab. Key dalne par ek hi saaf jawab — sahi ya galat.
- Call smart: bolna band hote hi command khud chalega,
  send dabana nahi. Jawab ke baad mic khud sunega
  (lagatar baat-cheet ON ho to). Bolte time tap = baat
  khatm, command turant chalega, cancel nahi hoga.
- Settings gear icon upar bahar saaf dikhega.
- Pehli setup me ek-ek tick: Accessibility, voice pack
  download, Gemini key, notification access — tap par
  seedha wahi setting khulegi.
- Jhoothe toggle hate (call-robot, ads — kuch karte hi
  nahi the). Ek-shabd channel naam par subscribe aur
  pakka (galat channel risk kam). Mic atke to wajah
  bolkar dusra raasta chalega, atka nahi rahega.


## v7.46 — TinyASR sach me banega
- v7.45 me TinyASR ka native hissa APK me bana hi nahi tha
  (build ki galti chhup gayi thi), isliye pack download bhi
  nahi hua. Galti pakdi aur theek ki: ab build log me saaf
  dikhega TinyASR bana ya nahi, aur na bane to wajah bhi.
- Mic dabane par pack download ka progress status me dikhega.
  Native hissa na ho to app sach bolegi "TinyASR nahi bana",
  chup nahi rahegi — Google/Vosk tab bhi chalega.

## v7.45 — TinyASR sunna + bada premium UI
- Sunna ab TinyASR se (Telegram ka open-source offline Hindi
  model, ~30 MB pack pehli baar download, progress dikhega).
  Bina net, phone par hi, naam/ID screen se samajhkar sunegi.
  Order: TinyASR -> Google -> Vosk -> Gemini sabse aakhri
  backup (Settings se band bhi ho sakta hai). Settings me
  sunne ka chunav bhi hai. Native hissa na bane to app
  Google/Vosk se chalegi, crash nahi hoga.
- UI thoda bada, shadow/glass set, full-screen premium —
  chat/input/buttons bade, robot girl ke face par nahi,
  girl maximum visible, call button side me hi.
- Gemini model list refresh: 3.5-flash-lite pehle, 2.5
  sabse aakhir me.
- Yaad pakki: naam/pasand/kaam/vaade baaton se khud save,
  kai din baad "yaad hai?" par recall. Settings > Meri yaad
  me har yaad pin/delete kar sakte ho. Dimag ko pin ki hui
  + sawal se milti yaad pehle jati hai (tez jawab).
- Video trim voice se: "video 5 se 20 second kaato" —
  video chuno, kata hissa gallery (Movies/HeyShri) me.
  Photo se video abhi nahi banta, sach bolegi.
- Screen agent: "Liked by ..." ko like ka saboot nahi
  manegi; subscribe/follow/like sirf asal button label se
  confirm hoga, galat channel/profile par action nahi.

## v7.44 — mic + like fix
- "Liked by ..." text ko pehle-se-like nahi samjhegi; like ka
  saboot sirf asal button se. Dabane wala button dikhe to wahi dabega.
- Mic: chuni setting ka samman, kaun sun raha hai status me
  dikhega, fallback par "Phir se boliye" saaf bolegi.
  Hindi+Hinglish dono sunegi, ID/username wala naam bigdega nahi.

## v7.43 — girl maximum visible, robot sirf floating
- Home par robot hata diya — background girl/video poora
  dikhega, face/body par kuch nahi. Robot sirf dusri apps
  ke upar floating orb me, chhota aur premium animation.
- Mausam/Aaj/Mood cards home se hate, chat chhota
  translucent neeche, saare button chhote, call button
  input ke bagal side me — neeche khaali space khatm.
- UI neat-clean, simple — koi bhi use kar le.

## v7.41 — live video wapas + robot polish + status/story
- Background live video phir default ON (v7.36 me band kar
  diya gaya tha, toggle bhi kaam nahi karta tha). Settings
  > Live video background se band ho sakta hai. Video fail
  ho to animated background + robot fallback.
- Robot ke neeche chamakti platform ring + taare, home par
  robot bada. Sunna/bolna/sochna ke rang/animation pehle jaise.
- "Status lagao good morning" / "WhatsApp par status lagao"
  / "Instagram story lagao <text>": editor kholkar text
  likhegi, "laga dun?" poochhkar haan par hi bhejegi.
  Photo status/story me gallery khulegi, photo khud chunna
  hoga — galat photo kabhi nahi lagegi.
- Screen agent ko profile search + status/story ke kadam
  samjhaye gaye. Payment/password/OTP par pehle poochhna /
  khud type karna wala niyam waisa hi hai.

## v7.40 — suraksha + sahi project structure
- Signing key ab public repo me nahi hai. Build GitHub Secret
  `HEYSHRI_KEYSTORE_B64` se sign hota hai; secret na ho to
  build ki key alag hogi aur update install nahi hoga
  (purana app hata kar naya install karna padega).
- UpdateChecker ab source code me hai, build ke time
  workflow se ghusaya nahi jata.
- Android Studio/Gradle project files jud gayi
  (settings.gradle, app/build.gradle) — Studio se khul sakta hai.
- Purani HeyShri-source.zip dobara upload mat karo,
  usse ye fix revert ho jayenge.

## v7.17 — video editor, call robot, SSML, simple settings
- "Video editor kholo", "CapCut kholo aur Glitch effect
  lagao", "1080p export setting chuno", "720p me export
  karo" — editor kholkar screen dekhkar step-by-step:
  Effects tab, effect tap, Export, resolution tap.
  Confirm hue bina "ho gaya" nahi bolegi.
- Call aate/lagte hi robot (orb) khud ON — kuch dabana
  nahi. Call khud nahi uthayegi. Settings > "Call par
  robot ON" se band ho sakta hai.
- SSML awaaz: Settings me toggle ya "SSML on karo" bolo.
  Awaaz me thahraav/andaaz, sawal par awaaz upar.
- Settings simple: Background Listener, Call par robot,
  SSML upar; awaaz ke naam "Cartesia Natural Female" aur
  "Normal Cloud Voice (Free Hindi)"; Recent Chat upar;
  permission wahi 3 bade button.
- APK ~54 MB kyun: Hindi voice model (~44 MB) app ke
  andar hai, download intezaar nahi. Sirf open-source
  free license wali cheezein (Vosk Apache-2.0) — dekho
  THIRD-PARTY-LICENSES.md. Copy/reverse code nahi.

## v7.4 — sabse fast + Accessibility/Subscribe pakka
- Bolte hi kaam shuru: pakka poora command rukne ke 550ms me
  chalega (pehle 1300ms), jumle ke beech app ka naam + kaam
  sunte hi app pehle khul jayega. Adhoora jumla katega nahi.
- Screen wale kaam tez: Follow/Subscribe/search/video ke
  intezaar 400-900ms se 80-300ms, button dikhte hi dabega.
- Accessibility ON ho par service band padi ho to OFF-ON
  kabhi nahi bolegi — kaam ruka rahega, service judte hi
  khud poora hoga. Subscribe/Follow bhi judte hi dabega.
- Subscribe button ke saare label roop ("Subscribe to ...")
  aur search card par naam ke paas wala button bhi dabega;
  click na lage to dobara tap hoga.

## v6.5 — aam niyam: naam, asal link, sachha jawab, update
- Naam kahin se bhi aaye, filler saaf hoga: "Telegram par G18
  gamer ka channel" par naam sirf "g18 gamer", kabhi
  "telegram par g18 gamer" nahi.
- Har app ka asal URL wala raasta pehle: Telegram t.me/g18gamer,
  Instagram instagram.com/narendramodi ("Modi ji ko follow karo"
  par wahi profile khulkar Follow dabega). Screen par jaanch ke
  baad hi "khol diya" bolegi; na khule to app ke andar search.
- "Channel kholo aur subscribe karo" par subscribe bhi hoga;
  "ye channel subscribe kar do" pichli baat ka naam lega.
- Bada model taiyaar ho to download button kabhi nahi dikhega.
- Naye user ki pehli screen: 4 step saaf (permission, orb,
  bada model optional, free Gemini key) — bina key ke bhi basic
  kaam chalega.
- Update system: app khulne par GitHub (SumitYadav06/Hey)
  ke sabse latest release se check hoga. Purana version kitna
  bhi purana ho, seedha sabse latest APK download hoga, beech
  wala nahi. Ek tap me download + install, key/settings/model
  bache rahenge. GitHub par tag (v6.6 jaisa) push hote hi
  workflow APK banakar release kar dega.
- Ad ki jagah taiyaar hai (chat ke neeche, input ke upar) lekin
  band hai — abhi koi ad nahi dikhega. Unity Ads baad me
  lagega, Settings > Aur settings > Ads se chalu hoga.

## v6.4 — poora check, kami fix
- Bada Hindi model download ke baad baar-baar download nahi hoga; download button taiyaar hone par dikhega hi nahi.
- Sahi suna shabd bigdega nahi (baad/gaya/guna/mami/chachi), Devanagari command bhi samjhegi.
- "Phir" wala compound, "bata do" message, YouTube par naam wala gana, profile naam pending — sab fix.
- Garbled/placeholder par garbage search/play nahi, saaf sawal poochhegi.
- Orb mic atakne par watchdog, download ke dauran session band nahi hoga.
- Search naam asal me likha jaye tabhi sachha jawab; Send sirf sahi app par dabega.

## v6.3 — naam sahi, jawab sachha
- "Instagram karo aur usme Modi ki id search karo" par naam sirf
  "Modi" — usme/tumne/abhi/nahi/unki/id/ji naam me kabhi nahi.
- "Modi ji ki id follow karo" par profile khulkar Follow bhi
  dabega (galat profile par kabhi nahi).
- Search na ho paye to sach bolegi kya nahi hua — "search kar
  diya" jhooth kabhi nahi.
- "Papa ko bata do ki main bazar ja raha hu" = WhatsApp message,
  chat me likhkar "bhej dun?" poochhegi.
- Bada Hindi model ek baar download ho jaye to download button
  phir kabhi nahi aayega.
- Ultra fast: bolte waqt "WhatsApp open karo" sunte hi WhatsApp
  turant khul jayega, baaki command orb sunkar aage badhayega.
  Jawab ke intezaar wale timer bhi chhote kar diye.

## v6.2 — sunna aur pakka (final jaanch)
- Halki awaaz bhi pakdegi: pehle dheere bolne par "bola hi
  nahi" ho jata tha. Awaaz thi par pakdi na jaye to usi baar
  Google se dobara sunegi.
- Chhota jawab ("haan"/"nahi") atka nahi rahega, turant chalega.
- Dimag ka jawab der kare to 10 second me Google par switch.
- Sahi suna shabd sudhaar me nahi bigdega ("bank" ab "band"
  nahi banega, "nahi" ab "nani" nahi).

## v6.1 — sirf floating orb + professional saaf setup
- Text box ke bagal wala mic button hata diya. Bolna sirf
  floating orb se hoga — orb dabao, wahi bolo, kaam wahi hoga.
- App kholte hi floating orb hamesha chalu ho jayega (Allow
  diya ho to). Band karna ho to notification ke Hide/Stop se.
- Sabse sahi sunna default: Gemini dimag (net+key) pehle, phir
  Google, phir Vosk offline. Kaun sun raha hai status me dikhega.
- Pehli screen par bada button: bada Hindi model download
  (1.5 GB, ek baar, WiFi par) — offline bhi sabse sahi sunegi.
  Download ho jaye to button chhup jayega.
- Pehli baar ka setup saaf professional: welcome + 3 bade step
  button (permission, orb, bada model), baaki permission ek-ek
  karke saaf shabdon me. Kaam ke beech permission chahiye to
  Allow wahi aayega, milte hi kaam khud poora hoga.
- Notification saaf: "Hey Siri — floating orb ON", Hide/Stop.

## v6.0 — sabse best sunna (Gemini dimag se) + garbled fix
- Mic dabao, bolo: audio tumhari apni Gemini key se dimag ko
  jayega, wahi sahi text + matlab nikaalega — halki/ajeeb awaaz
  me bhi. Bolna khatm hote hi bhejta hai, mic dobara dabane par
  turant bhejta hai. Status me dikhega "Gemini dimag (net)".
- Settings > Aur settings > "🎤 Sunna: Sabse best (Gemini dimag
  se)" default ON (key lagi ho to). Net/key na ho ya fail ho to
  usi baar Google, phir Vosk offline — mic band nahi hoga.
- Garbled suna ("बॉश कुरूप उपनगरों", "का नाम") to Google par
  garbage search kabhi nahi: saaf poochhegi "Boss, sahi suna
  nahi, phir se boliye — kiska message kholun?" aur mic khud
  on hoga. '<naam>' jaisa placeholder kabhi search nahi hoga.
- "Kanha ka message open karo" (कान्हा भी) = WhatsApp me Kanha
  ki chat. WhatsApp khula ho to sirf "Kanha" bolne se bhi wahi
  chat khulegi; ajeeb suna to WhatsApp ke andar ki baat samjhegi.

## v5.9 — mic sahi sunna pakka (kaun sun raha hai, saaf dikhega)
- Net ho to Google Hindi pehle sunega, status me likha aayega
  "Google (net) se sun rahi hoon". Net na ho/Google fail ho to
  usi baar Vosk offline, status me "Vosk (offline) se sun rahi hoon".
  Chupke se kamzor wala nahi chalega.
- Orb wale mic me Google ka offline pack band kiya (woh kamzor
  sunta tha, galat type ki ek wajah thi); Hindi bhasha pehle,
  English dusri rakhi.
- Adhoora suna (partial) command nahi chalega — final result
  zyada sahi hota hai, wahi chalega.
- Settings > Voice test me saaf dikhega: kaun suna (Google/Vosk),
  kya suna, kya samjha.

## v5.8 — voice sabse best (Google pehle)
- Vosk chhota model galat type karta tha. Ab default "Best" sunna:
  net ho to Google Hindi speech recognition pehle sunega (apne orb
  UI ke andar, Google popup nahi) — sabse sahi type hoga.
- Net na ho ya Google fail ho jaye to Vosk offline fallback usi
  baar chalega, mic band nahi hoga, dobara dabana nahi padega.
- "Hey Siri" wake Vosk offline se hi sunega (background me Google
  nahi chalta); wake ke baad command Google se sunega.
- Settings > Aur settings > "🎤 Sunna: Best (Google, net chahiye)"
  ON = Best (default), OFF = Offline (Vosk, bina net).
- Galat type sudhaar (VoiceFix + dimag) pehle jaisa chalta rahega.

## v5.7 — context samajhna + halki awaaz + premium orb
- Jo app khula hai, aage ka command usi ke andar ka samjhegi:
  WhatsApp khula hai to "Bank of India ko tap karo" = wahi chat;
  YouTube khula hai to "search wala kholo" phir "kesariya search
  karo" = YouTube ke andar search. Pichhle command bhi yaad.
- "Pehla wala chalao", "upar/neeche le jao" bhi khuli app me hoga.
- Halki awaaz me bhi sunegi, chillana nahi padega: mic gain khud
  badh jata hai, tez awaaz phatti nahi (wrong type kam hoga).
- Floating orb premium Siri-jaisa: ghumte rang, sheeshe wali
  chamak, sunte waqt awaaz se hilti lehrain, bolte waqt rang
  badalta hai. Idle me battery kam khayega.

## v5.6 — voice samajhna enhance
- Galat type hue shabd khud sudhrenge: "yutub kholo" = YouTube,
  "papa ko mesage karo" = papa ko message. App naam, contact naam
  aur command shabdon ki list se mila kar sudhaar hota hai.
- Mic ab 5 guess deta hai, unme se sabse sahi command chuna jata
  hai — pehla guess galat ho tab bhi sahi wala chalega.
- Text phir bhi ajeeb lage aur Gemini key lagi ho to dimag asal
  matlab guess karke sahi command chalata hai. Saaf command par
  dimag ka intezaar nahi, turant chalega.
- Galat suna to screen par "Suna: ... → samjha: ..." dikhega.
- Settings > Aur settings me "🎤 Behtar sunna (bada download)":
  bada Hindi model (~1.5 GB, WiFi par download karo) zyada sahi
  sunta hai, purane phone par slow pad sakta hai. Default chhota
  model (44 MB) hi hai.

## v5.5 — speed fix (slow/not-working jaanch)
- Mic dabate hi sunna shuru: Hindi voice model app/orb khulte hi
  pehle se load, wake ke baad ke bekaar intezaar hate.
- Dimag jawab tez: jo model pichhli baar chala wahi pehle, atka
  model poora samay nahi khayega, jawab chhota aur jaldi.
- Telegram/Instagram/Facebook search, gana play, subscribe, Send —
  fixed ghadi ki jagah polling: app jaldi khule to kaam jaldi.
  Telegram/Facebook message 12 second ki jagah chat khulte hi likhegi.
- Instagram ka neeche wala Search button bhi chalega, Facebook chat
  par Send bhi dabega, galat app me message kabhi nahi likhegi.
- Contacts cache: dusri baar call/message turant. App khulna tez,
  video prepare dobara-dobara shuru nahi hoga, idle animation
  battery kam khayegi. Mausam wala ek raasta atakta tha, fix.

## v5.2 FINAL — Vosk offline Hindi mic
- Mic asal me badla: Google recognizer turant fail ho raha tha, ab
  Vosk (open-source, Apache-2.0) offline Hindi mic hai — app, floating
  orb aur "Hey Siri" wake, teeno isi se sunenge. Net nahi chahiye.
- Hindi voice model (~44 MB) pehli baar app kholne par download hoga
  (progress dikhega), uske baad hamesha offline. Download fail ho to
  usi baar Google fallback chalega. Settings se Google mic bhi chun
  sakte ho.
- Floating notification me total 2 button: Hide/Unhide (ek hi button;
  Hide = orb sirf dikhna band, sunna chalta rahega, "Hey Siri" command
  legi) aur Stop (poora band).
- Photo: "meri photo khicho" bolne par pehle Camera Allow button,
  phir camera screen par khulega, photo gallery me save. Chupke se
  kabhi nahi.
- SMS: "mere SMS padho" bolne par pehle SMS Allow button, phir aakhri
  SMS padhkar sunayegi. Bina bole kabhi nahi.
- Advance: "notification ka saar batao" dimag se, "screen dekhkar
  jawab likho" reply type karke "bhej dun?" poochhegi, "aaj ka haal"
  me mausam+battery+notification+yaad, multi-step ek saans me.

## v5.0 FINAL — A-Z final jaanch
- Wake: service zinda rehti hai, Hindi+English dono sunti hai,
  lock screen par bhi "Hey Siri" chalega. Settings me Wake test hai.
- Orb: dusri app ke upar wahi command, Google popup nahi.
- Message: "papa ko hi message bhejo" -> "bhej dun?" -> "haan" = bhej degi.
- Gana play, channel subscribe, Telegram channel, app kholna — sab exact.
- Dimag: Gemini key lagi ho to har sawal soch kar, har baar alag jawab.
- Permission: kaam ke beech Allow button, ek tap me kaam poora.
- Payment bilkul nahi. Sab free.

**100% FREE. Payment system bilkul nahi hai — na plan, na premium, na UPI, na credits.**

## v4.8 mein kya fix hua — floating Siri orb, Google popup band
- Floating mic ab Siri jaisa gol neon orb hai. WhatsApp khula ho to
  orb dabao — app nahi khulega, orb neeche bada hokar wahi sunega,
  suna hua text dikhega, aur kaam wahi hoga: "papa ki chat kholo",
  "type karo kal aaunga", "send karo", scroll, screen padhna.
  Lamba dabao = screen padhkar bata degi.
- "Hey Siri" bolne par bhi yahi orb on hoga (screen on ho to),
  poora app khulna zaruri nahi. Kaam khatm to orb chhota.
- Google wala mic popup default band — apna orb UI chalega.
  Chahiye to Settings > Aur settings > "Google wala mic popup" ON karo.
- Accessibility: chat khuli ho par box par tap na hua ho tab bhi
  type hoga, Send Telegram/Instagram par bhi chalega, Settings me
  sachha status dikhega (chal rahi hai / band padi hai).
  Restricted setting aaye to: App Info > ⋮ > Allow restricted
  settings, phir Accessibility ON karo.

## v4.7 mein kya fix hua — play pakka + app ke andar ka kaam
- "YouTube par hindi song play karo": pehle search hota tha, play
  nahi — "hindi songs" query par video click wala saboot-match fail
  ho jata tha. Ab type bola ho to curated list se gaane ka naam chun
  kar wahi chalega; generic video par pehla asal video (ad/shorts
  nahi) click hoga, 4 baar try, fail ho to saaf bataegi.
  Accessibility na ho to pehle video ka seedha link khulega.
- "Telegram open karo aur G18 ka channel open karo": pehle sirf
  Telegram khulta tha. Ab Telegram ke andar search karke channel
  khulega (Accessibility ON ho to), warna t.me link se.
- Naye exact command: "Instagram par <naam> ki profile kholo",
  "WhatsApp par <naam> ki chat kholo",
  "YouTube par <channel> ka latest video chalao".

## v4.6 mein kya fix hua — ek aur gehri jaanch
- Dimag: "kahani sunao", "kya tum gana chala sakti ho" jaise sawal ab
  Gemini dimag tak pahunchenge, tayyar "samajh nahi aaya" nahi aayega.
  Jawab me markdown/emoji ke nishan awaaz me nahi padhe jayenge.
- Message: "papa ko good morning message karo" ab sach me bhejegi,
  "hi papa ko message karo" me "hi" gayab nahi hoga, number par
  WhatsApp sahi number se khulega, do baar "bhej dun?" nahi poochhegi.
- Gana: "purane gane chalao" chalega, "tum hi ho"/"kesariya" wahi
  gana lagega, khaali search par best hindi song.
- Compound: "torch chalao aur papa ko call karo" dono kaam sahi order
  me, dusra kaam pehle ke naam/query me nahi ghusega.
- "video wala app kholo", "neele wala app kholo" samjhegi.
- Wake/mic: listener behra padne wale bug fix, dusri app ke mic se
  takraav band, boot notification tap kaam karega.
- Galat app khulna, galat video/channel click, purani notification
  padhna — sab par rok aur sakhti.
- Cards/dialog saaf, khaali bubble kabhi nahi.

## v4.5 mein kya naya hai — dimag asal me chalega 🧠
- Gemini key lagi ho to har sawal/baatcheet ka jawab dimag soch kar
  dega, har baar alag — ek hi tayyar jumla baar-baar nahi aayega.
  Pichli 15 minute ki baatcheet bhi yaad rakhegi.
- Command wale kaam (app kholna, gana, message, call) turant honge,
  dimag ka intezaar nahi. Dimag fail/limit ho to wajah bata kar
  offline jawab degi, chup nahi rahegi.
- Settings me "🧠 Dimag: ON" sachha status dikhega.
- Poora app A-Z check karke bahut saare bug fix: subscribe akela
  bolna, khud ko call/message, number shabdon me, gaane ke naam
  (Tum Hi Ho, Pal Pal Dil Ke Paas), compound command ka order,
  wake word screen ON par bhi khulna, mic cancel par baar-baar
  na khulna, awaaz overlap band, cards taaza, chips chalu.

## v4.2 mein kya naya hai
- Lambe command ka asal keyword samjhegi: "koi sabhi hindi song jo ekdam
  hit ho" = best hit hindi songs. Faltu shabd search me nahi jayenge.
- "WhatsApp open karo aur papa ko hi message bhejo" = dono kaam,
  message me sirf "hi" likhega.
- Bhejne se pehle poochegi "Boss, bhej dun?" — haan bolo to bhej degi,
  nahi bolo to ruk jayegi. Settings > Aur settings me band bhi kar sakte ho.
- "YouTube par SMS Sumit 06 channel subscribe karo" chalega.
- Wake word ki marammat: app na khule to listener wapas sunne lagega,
  Settings me sachha status + Wake test button hai.
- Cards simple: Mausam = degree + sheher, Aaj = tareekh + din,
  Mood = ek shabd. Kuch kata nahi dikhega.

## v1.4 mein kya naya hai — dono voice options 🔊
1. **Offline Hindi awaaz (sabse best, unlimited):** "🔊 आवाज़" screen par sabse
   upar bada orange button hai — **"📥 Hindi आवाज़ FREE download करो"**.
   Pehli baar app khulne par Hindi awaaz na ho to app khud bhi poochti hai.
   Ek baar download = hamesha natural Hindi awaaz, bina internet.
   (Android auto-download nahi karne deta, ek tap zaroori hai.)
2. **Gemini key (dimag + awaaz, ek hi box):** Settings me ek hi Gemini
   key box hai — wahi key dimag aur awaaz dono ke liye.
   - "🔑 Free API key lo (2 minute)" dabao > steps padho > AI Studio khulega
   - Google login > "Create API key" > key copy karo
   - App me "📋 Paste" dabao — key apne aap save + test ho jayegi.
     Sahi ho to "Ho gaya Boss ✅", galat ho to wajah dikhegi.
   - Key sirf tumhare phone mein rehti hai, kisi ko mat dena.
   - Free: roz ~500 sawal. Key hatani ho to Settings > Aur settings >
     "Gemini key delete karo".
3. **Mic:** message box ke andar 🎤 hai — dabao, bolo, bolna band karte
   hi message seedha send ho jayega, kuch aur dabana nahi.

## v1.3 mein kya naya hai — home button long-press par Hey Shri 🏠
- Ab Hey Shri phone ki **default digital assistant** ban sakti hai.
  Ek baar bana diya to **home button long-press** karne par (ya screen ke
  neeche corner se swipe karne par) Google ki jagah **Hey Shri khulegi
  aur turant sunna shuru kar degi** — bas bolna hai.
- **On kaise karein:** App kholo > neeche **"🏠 Assistant"** button dabao >
  **"Default assistant banao"** dabao > list mein **Hey Shri** chuno.
  Permissions screen mein bhi sabse upar yahi row hai (✅/❌ status ke saath).
- Agar button se na ho (kuch Samsung/Xiaomi phones par), to haath se:
  **Settings > Apps > Default apps > Digital assistant app > Hey Shri**
  (Samsung: Settings > Apps > ⋮ > Default apps > Digital assistant app > Hey Shri).
- **Home-screen widget:** home screen par long-press > Widgets > Hey Shri —
  widget par tap karte hi Shri sunna shuru kar degi, YouTube/Torch ke
  shortcut button bhi widget mein hain.
- **App icon long-press shortcuts:** Hey Shri icon ko dabaye rakho —
  "🎤 Boliye", "▶ YouTube खोलो", "🔦 टॉर्च चालू करो" seedha chalenge.
- Sunte/bolte time orb ke chaaron taraf **sonar ripple animation** bhi aaya hai.

## v1.2 mein kya naya hai — natural awaaz (robot jaisi nahi)
- App phone ki **sabse achhi Hindi awaaz khud chun leti hai** — Google TTS engine
  pehle, phir sabse high-quality, offline, natural (mahila) Hindi voice.
- Awaaz ka **pitch 95% aur speed 98%** rakha hai — yahi natural lagta hai.
  Zyada pitch/speed hi awaaz ko robot jaisa banata hai.
- Shri ab **sentence-by-sentence chhote pause ke saath** bolti hai,
  jaise insaan bolta hai — ek lambi flat line nahi.
- Neeche **"🔊 आवाज़" button** se Voice settings khulti hai:
  - Phone ki saari Hindi/English awaazein list mein (sabse achhi sabse upar)
  - Har awaaz ke saamne **"🎧 सुनो"** (sun kar dekho) aur **"चुनो"** button
  - **Pitch (भारीपन)** aur **Speed (रफ़्तार)** ke slider — badalte hi sample sunata hai
  - **"↩ Natural setting वापस"** — ek tap mein best setting wapas
- **Hindi awaaz phone mein download na ho to** awaaz robot jaisi lagegi.
  Voice settings mein neeche **"📥 Hindi आवाज़ download करो"** button hai —
  wahan se Hindi (भारत) awaaz **bilkul free** download karein, phir
  "🔄 Voice list refresh करो" dabaiye. Ek baar download ho gayi to
  bina internet bhi natural awaaz chalegi.

## v1.1 mein kya fix hua
- "YouTube open karo" / "यूट्यूब खोलो" / "open YouTube" — teeno tarah bolne par
  YouTube **app seedha khulta hai**, Google search nahi hota.
- Saare app commands Hindi + Hinglish + Devanagari, kisi bhi word order mein chalte hain.
- Pehli baar khulte hi **Permissions screen** aati hai — sab permissions ek saath,
  har permission ke saamne ✅/❌, tap karne par wahi settings khulti hai.
- "Restricted setting" hatane ki step-by-step Hindi guide app ke andar hai.
- Naya animated neon orb UI — bolte/sunte time waveform react karta hai.
- Floating mic button (dusre apps ke upar) — Permissions screen se ON karein.

## Install kaise karein
1. `HeyShri-Free.apk` phone mein download karein.
2. File par tap karein. "Unknown app install" puche to **Allow / Install anyway** karein
   (ye debug-signed APK hai, Play Store par nahi hai).
3. App khulte hi Permissions screen aayegi — **"Sab permissions ek saath do"** dabaiye.
4. Accessibility / Notification access wali rows bhi ON kar dijiye (guide neeche hai).
5. "Shuru karo" dabaiye, phir bade gole (orb) ya 🎤 button dabakar Hindi mein boliye.

## Accessibility par "Restricted setting" aaye to
Ye Android ka rule hai — bahar se install kiye app par pehle ye karna padta hai:
1. Phone ki **Settings > Apps > Hey Shri** kholein
2. Upar right corner mein **teen dots (⋮)** dabaiye
3. **"Allow restricted settings"** chunein aur confirm karein
4. Phir **Settings > Accessibility > Installed apps > Hey Shri Accessibility > ON** karein

App ke Permissions screen par dono settings kholne ke button bhi hain.

## Kya-kya bol sakte hain
- "YouTube खोलो" / "YouTube open karo" / "open YouTube" / "यूट्यूब चलाओ"
- "WhatsApp खोलो", "Instagram खोलो", "Chrome खोलो", "Gallery खोलो", "Play Store खोलो"
  (koi bhi app naam se khul jayegi)
- "YouTube पर गाना चलाओ" (search karke chalata hai)
- "टॉर्च चालू करो" / "टॉर्च बंद करो"
- "समय क्या है", "आज क्या दिन है", "बैटरी कितनी है", "स्टोरेज कितना है"
- "volume बढ़ाओ / कम करो / mute करो / full करो / 50 percent करो"
- "brightness बढ़ाओ / full करो"
- "subah 7 baje alarm lagao", "5 minute timer lagao"
- "मम्मी को call करो" (contacts se), ya number bolkar call
- "camera खोलो", "Wi-Fi खोलो", "Bluetooth खोलो", "hotspot खोलो"
- "Google पर मौसम search करो" / koi bhi sawal ("भारत की राजधानी क्या है")
- "एक joke सुनाओ", "शायरी सुनाओ", "coin toss करो"
- "25 guna 4" (calculator), "मेरा नाम … याद रखो", "note करो …", "mere notes batao"
- Accessibility ON ho to: "back karo", "home jao", "scroll karo", "screen padho",
  "screenshot lo", "phone lock karo", "… click karo"
- Notification access ON ho to: "notification padho"
- "क्या-क्या कर सकती हो" — poori list sunayegi

## Permissions kyun chahiye
- Mic: aapki awaaz sunne ke liye (sabse zaruri)
- Contacts + Call: naam bolkar call karne ke liye (sirf jab aap bolen)
- Camera: camera/photo feature ke liye
- Accessibility: back/home/scroll/screen padhna (sirf aapke command par, data bahar nahi jata)
- Notification access: latest notification padhkar sunana
- Floating button: dusre apps ke upar mic button (aap ON karein tabhi)
- Brightness / Silent mode: ye badalne ke liye Settings se ek baar allow karna padta hai

SMS padhna, chupke photo lena, location tracking — ye sab **nahi** hai. Privacy safe hai.

## Note
- Voice ke liye phone mein Google voice recognition / Hindi TTS hona chahiye
  (zyadatar phones mein hota hai). Net band ho to likhkar command chalega.
- Awaaz phir bhi robot jaisi lage to "🔊 आवाज़" settings kholkar dekhein —
  upar "⚠ Hindi आवाज़ download नहीं है" likha ho to wahi se free download karein.
- Chat history sirf phone mein save hoti hai. "Chat saaf" button se mita sakte hain.
- Quick Settings tile: upar se panel kholkar "Hey Shri" tile add kar sakte hain.

## v1.6 — Live UI
- Home: "Good evening, Boss", ⚡ Energy (battery %), Mausam/Aaj/Mood cards, poori screen par live animated neon Shri (code se bani, loop animation), pill input, bottom nav (Home/Chat/Mic/Settings).
- Mausam ke liye location permission do (Open-Meteo, free). Na do to "--" dikhega.
- Settings & Voice Controls (☰ ya ⚙): Background 'Hey Shri' Listener toggle (ON = wake-word sunegi, battery zyada lagegi; OFF = band), Cartesia/Gemini/Offline awaaz — ek hi ON, System Permissions green buttons, Recent Chat.
- Cartesia: apni API key Settings me daalo (cartesia.ai). Bina key ke offline Hindi awaaz chalegi.

## v1.7 — "Hey Siri" Wake Word
- App > 🔐 Permissions > "👂 'Hey Siri' wake word" ON karo, aur "🔋 Battery restriction OFF" bhi ON karo.
- Phir kisi bhi screen par "Hey Siri" / "Hey Shri" bolo — Shri khulegi, "Ji Boss" bolegi, sunegi.
- Ek saath command bhi: "Hey Siri, YouTube kholo".
- Phone restart ke baad bhi khud chalega. Battery zyada lagegi, band karna ho to wahi toggle OFF.

## v2.4 — Baatcheet wala dimag + Lagatar baat-cheet
- Adhura command bolo to Siri sawal poochegi: "gana chalao" → "Hey Boss, kaun sa song sunna hai?" Jawab bolo "koi bhi Hindi old song" → wahi search karke play kar degi.
- Call/message/alarm/timer/search/rasta — sab me yahi pattern: sawal, phir jawab se kaam poora.
- "Dusra wala", "wahi wala", "haan", "nahi ye wala nahi", "chhodo" — sab samjhegi.
- Lagatar baat-cheet (Settings me ON/OFF, default ON): jawab ke baad mic khud on ho jata hai, "Hey Siri" baar-baar nahi bolna padta. Chup raho to mic band. "Bas itna hi" bolne se baat band.

## v3.0 FINAL — A-Z Checklist
- ✅ Permissions: Mic, Contacts, Call, Call uthana, Camera, Notification, Accessibility, Notification padhna, Floating mic, Brightness, Silent/DND, Location (Mausam), Exact alarm, Battery restriction, Default assistant, Wake word — sab Permissions screen par ✅/❌ ke saath.
- ✅ Wake word "Hey Siri/Shri/Max", home long-press (default assistant), widget, shortcuts, QS tile, floating mic.
- ✅ Live video UI (16s loop), greeting, Energy/Mausam/Aaj/Mood cards, Settings & Voice Controls, Recent Chat.
- ✅ Awaaz: Offline Hindi, Gemini (apni free key), Cartesia (apni key) — ek hi ON.
- ✅ Gemini dimag: wahi free key se sawal/baatcheet ka Hindi jawab; key/net na ho to offline brain.
- ✅ Commands: app kholna, YouTube search+play, call, WhatsApp/SMS, alarm/timer, torch, volume, brightness, silent, Wi-Fi/Bluetooth, mausam, time/date/battery/storage, joke/shayari, calculator, maps, search, compound + sawal-jawab, lagatar baat-cheet.
- ✅ Naam badalna (default Siri), memory (naam/notes), screen padhna/click/scroll, screenshot, notification padhna.
- ✅ Silent mic (koi ting/tung nahi), crash guards, har feature ka fallback.
- ❌ Jaan-bujh kar nahi: payment system, chupke photo, SMS padhna, original app ka code/API key.
