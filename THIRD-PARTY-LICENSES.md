# Third-party open-source (license check karke)

Sirf free/open-source license wali cheezein lagi hain.
Kisi app ka reverse/copied code, assets, API key ya
Firebase config nahi liya gaya.

- **TinyASR** (dkaraush/tinyasr, Telegram) — Apache License 2.0.
  Offline Hindi sunna (pehla raasta). Model pack
  (hi-mr-ur, huggingface.co/TelegramMessenger/TinyASR) pehli
  baar app me download hota hai, APK me bandha nahi hai.
- **Silero VAD** — MIT License. TinyASR ke saath bolna
  pehchanna, pack ke saath download hota hai.
- **Vosk Android** (alphacep/vosk-android) — Apache License 2.0.
  Offline Hindi sunna + wake word.
- **Vosk Hindi model** (vosk-model-small-hi-0.22) — Apache
  License 2.0 (Alpha Cephei). App ke andar hai, isliye APK
  ~54 MB hai (model ~44 MB); download ka intezaar nahi.
- **JNA** (java-native-access) — LGPL 2.1 / Apache License 2.0
  dual license; yahan Apache 2.0 ke tahat use hai. Vosk ko
  chalane ke liye chahiye.
- **Android SDK / platform APIs** — Android SDK license ke
  tahat, phone par pehle se hote hain.

Baaki saara code is app ka apna original code hai.
Gemini/Cartesia sirf user ki apni key se chalte hain,
koi key app me bandhi nahi hai.

## Dimag/awaaz APIs (optional, Boss ki apni key)
Sirf Gemini + Groq (dimag) aur Cartesia (awaaz) — sirf unki
public API call hoti hai, koi code copy nahi. Key sirf phone
me rehti hai.

## Screen-agent tareeka (v7.22)
OpenPhoneUse (github.com/joungminsung/OpenPhoneUse) — MIT License.
Uske public README ke tareeke se prerna li hai: screen padho, ek
kadam chuno, chhoone se pehle live screen dobara padho,
payment/delete/send par pehle poochho, password user khud type
kare, natija verify karo. Code copy nahi kiya — saara code is
app ka apna original code hai (ScreenAgentBrain.java).
