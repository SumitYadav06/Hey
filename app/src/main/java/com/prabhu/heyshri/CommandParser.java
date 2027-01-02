package com.prabhu.heyshri;

import java.util.*;

/**
 * Pure-Java (no Android) Hindi/Hinglish/Devanagari command parser.
 * Normalizes Devanagari + common speech-recognition misspellings to Roman
 * tokens, then matches intent regardless of word order, so
 * "YouTube open karo", "open YouTube" and "यूट्यूब खोलो" all mean the same.
 */
public final class CommandParser {

    public static final class Result {
        public final String action, arg, arg2, label;
        Result(String a, String arg, String arg2, String label) {
            this.action = a; this.arg = arg == null ? "" : arg;
            this.arg2 = arg2 == null ? "" : arg2; this.label = label == null ? "" : label;
        }
        public String toString() { return action + "(" + arg + "|" + arg2 + "|" + label + ")"; }
    }

    private static Result r(String a) { return new Result(a, "", "", ""); }
    private static Result r(String a, String arg) { return new Result(a, arg, "", ""); }
    private static Result r(String a, String arg, String arg2, String label) {
        return new Result(a, arg, arg2, label);
    }

    // ---- normalization dictionary: Devanagari / misspellings -> Roman ----
    private static final LinkedHashMap<String, String> MAP = new LinkedHashMap<>();
    static {
        String[][] pairs = {
            {"प्ले स्टोर","play store"},{"व्हाट्सएप","whatsapp"},{"व्हाट्सऐप","whatsapp"},
            {"वाट्सएप","whatsapp"},{"वॉट्सऐप","whatsapp"},{"इंस्टाग्राम","instagram"},
            {"यूट्यूब","youtube"},{"यू ट्यूब","youtube"},{"जीमेल","gmail"},{"क्रोम","chrome"},
            {"कैमरा","camera"},{"गैलरी","gallery"},{"सेटिंग्स","settings"},{"सेटिंग","settings"},
            {"मैसेज","message"},{"मैप्स","maps"},{"मैप","maps"},{"फेसबुक","facebook"},
            {"टेलीग्राम","telegram"},{"स्नैपचैट","snapchat"},{"स्पॉटिफाई","spotify"},
            {"नेटफ्लिक्स","netflix"},{"अमेज़न","amazon"},{"अमेजन","amazon"},{"फ्लिपकार्ट","flipkart"},
            {"पेटीएम","paytm"},{"फोनपे","phonepe"},{"गूगल पे","google pay"},{"कैलकुलेटर","calculator"},
            {"कैलेंडर","calendar"},{"कॉन्टैक्ट्स","contacts"},{"टॉर्च","torch"},{"फ्लैश","flash"},
            {"अलार्म","alarm"},{"टाइमर","timer"},{"कॉल","call"},{"फोन","phone"},
            {"समय","samay"},{"टाइम","time"},{"तारीख","tarikh"},{"बैटरी","battery"},
            {"स्टोरेज","storage"},{"वॉल्यूम","volume"},{"आवाज़","awaaz"},{"आवाज","awaaz"},
            {"ब्राइटनेस","brightness"},{"वाइब्रेट","vibrate"},{"साइलेंट","silent"},
            {"स्पीकर","speaker"},{"स्क्रीनशॉट","screenshot"},{"स्क्रीन","screen"},
            {"नोटिफिकेशन","notification"},{"स्क्रॉल","scroll"},{"क्लिक","click"},
            {"होम","home"},{"पीछे","peeche"},{"वाईफाई","wifi"},{"वाई-फाई","wifi"},{"वाइफाई","wifi"},
            {"ब्लूटूथ","bluetooth"},{"हॉटस्पॉट","hotspot"},{"फ्लाइट","flight"},
            {"डार्क मोड","dark mode"},{"जोक","joke"},{"चुटकुला","joke"},{"शायरी","shayari"},
            {"सिक्का","coin"},{"पासा","dice"},{"खोल दो","kholo"},{"खोलिए","kholo"},
            {"खोलना","kholo"},{"खोलो","kholo"},{"चालू करो","chalao"},{"चालू","chalao"},
            {"चलाओ","chalao"},{"बंद करो","band karo"},{"बंद","band"},{"कर दो","kar do"},
            {"करो","karo"},{"लगाओ","lagao"},{"भेजो","bhejo"},{"पढ़ो","padho"},
            {"बताओ","batao"},{"दिखाओ","dikhao"},{"सर्च","search"},{"गूगल","google"},
            {"रास्ता","rasta"},{"फोटो","photo"},{"खींचो","khicho"},{"मेरा नाम","mera naam"},
            {"याद रखो","yaad rakho"},{"नोट्स","notes"},{"नोट","note"},{"नमस्ते","namaste"},
            {"कैसे हो","kaise ho"},{"कैसी हो","kaise ho"},{"तुम कौन","tum kaun"},
            {"तुम्हारा नाम","tumhara naam"},{"क्या-क्या","kya kya"},{"क्या क्या","kya kya"},
            {"पेमेंट","payment"},{"पैसे","paise"},{"रुपये","rupaye"},{"रुपया","rupaye"},
            {"रुपए","rupaye"},{"डबल","double"},{"ट्रिपल","triple"},{"सुबह","subah"},{"शाम","shaam"},
            {"रात","raat"},{"बजे","baje"},{"मिनट","minute"},{"सेकंड","second"},
            {"बढ़ाओ","badhao"},{"बढ़ा","badhao"},{"ऊपर","upar"},{"नीचे","neeche"},
            {"लॉक","lock"},{"उठाओ","uthao"},{"क्या है","kya hai"},{"कौन है","kaun hai"},
            {"कहाँ","kahan"},{"कहां","kahan"},{"क्यों","kyun"},{"कैसे","kaise"},
            {"मौसम","mausam"},{"खबर","khabar"},{"धन्यवाद","dhanyavaad"},{"आज","aaj"},
            {"कितने","kitne"},{"कितनी","kitni"},{"कितना","kitna"},{"गाना","gana"},
            {"गुण","guna"},{"जमा","plus"},{"घटा","minus"},{"भाग","bhag"},
            {"कम करो","kam karo"},{"कम","kam"},{"जाओ","jao"},{"वापस","wapas"},
            {"हाल के ऐप","recent apps"},{"मम्मी","mummy"},{"पापा","papa"},{"खुद","khud"},{"अपने","apne"},{"भाई","bhai"},{"दीदी","didi"},{"बहन","behen"},{"दोस्त","dost"},{"चाचा","chacha"},{"मामा","mama"},{"मामी","mami"},{"बुआ","bua"},{"दादा","dada"},{"दादी","dadi"},{"नाना","nana"},{"नानी","nani"},{"बेटा","beta"},{"बेटी","beti"},{"सर","sir"},{"मैडम","madam"},
            {"को","ko"},{"पर","par"},{"में","mein"},{"का","ka"},{"की","ki"},{"के","ke"},
            {"है","hai"},{"सुनाओ","sunao"},{"ओपन","open"},{"ऐप","app"},{"लो","lo"},
            {"भी","bhi"},{"और","aur"},{"मुझे","mujhe"},{"तुम","tum"},{"आप","aap"},
            {"wi-fi","wifi"},{"wi fi","wifi"},
            {"हे सिरी","hey siri"},{"हे सीरी","hey siri"},{"हे श्री","hey shri"},
            {"हे मैक्स","hey max"},{"हैलो सिरी","hello siri"},{"हैलो श्री","hello shri"},
            {"सिरी","siri"},{"सीरी","siri"},{"श्री","shri"},{"मैक्स","max"},
            {"यूटूब","youtube"},{"यू टूब","youtube"},{"यूटुब","youtube"},
            {"प्ले","play"},{"ढूंढो","search"},{"ढूँढो","search"},{"खोजो","search"},
            {"दोबारा","dobara"},{"फिर से","phir se"},{"वही","wahi"},
            {"गाना","gana"},{"वीडियो","video"},{"सॉन्ग","song"},
            {"वीडियो एडिटर","video editor"},{"एडिटर","editor"},{"एक्सपोर्ट","export"},
            {"इफेक्ट","effect"},{"ग्लिच","glitch"},{"कैपकट","capcut"},
            {"इंसर्ट","inshot"},{"इंसॉर्ट","inshot"},{"इनशॉट","inshot"},
            {"इंशॉट","inshot"},{"इन शॉट","inshot"},{"in shot","inshot"},
            {"काइन मास्टर","kinemaster"},{"वीएन","vn"},
            {"काइनमास्टर","kinemaster"},{"एसएसएमएल","ssml"},{"रिज़ॉल्यूशन","resolution"},
            {"क्वालिटी","quality"},{"फिल्टर","filter"},{"ट्रांज़िशन","transition"},
            // common recognition misspellings
            {"you tube","youtube"},{"yutub","youtube"},{"youtub","youtube"},{"u tube","youtube"},{"utube","youtube"},{"yutube","youtube"},
            {"watsapp","whatsapp"},{"whatsap","whatsapp"},{"whtsapp","whatsapp"},{"whats app","whatsapp"},
            {"instagaram","instagram"},{"stry","story"},{"stori","story"},{"sotry","story"},{"insta","instagram"},{"crome","chrome"},
            {"camra","camera"},{"gallary","gallery"},{"seting","settings"},{"mesage","message"},
            {"playstore","play store"},{"torche","torch"},{"alaram","alarm"},
            {"gmal","gmail"},{"face book","facebook"},{"tele gram","telegram"},
            {"kholna","kholo"},{"khol de","kholo"},{"chalana","chalao"},{"uthana","uthao"},{"jagana","jagao"},{"aeroplane","airplane"},{"mom","mummy"},{"dad","papa"},{"mother","mummy"},{"father","papa"},{"जी","ji"},{"तुम्हें","tumhe"},{"तुम्हारा","tumhara"},{"किसने","kisne"},{"बनाया","banaya"},{"बनायी","banayi"},{"स्टोरी","story"},{"शॉर्ट्स","shorts"},{"विराट कोहली","virat kohli"},{"रोहित शर्मा","rohit sharma"},{"सलमान खान","salman khan"},{"शाहरुख खान","shahrukh khan"},{"शाहरुख़ खान","shahrukh khan"},{"प्रियंका चोपड़ा","priyanka chopra"},{"आलिया भट्ट","alia bhatt"},{"धोनी","dhoni"},{"मोदी","modi"},{"नरेंद्र मोदी","narendra modi"},{"पवन सिंह","pawan singh"},{"अरिजीत सिंह","arijit singh"},{"नेहा कक्कड़","neha kakkar"},{"हिंदी","hindi"},{"पुराने","old"},{"पुराना","old"},{"कोई सा भी","koi sa bhi"},
            {"कोई भी","koi bhi"},{"कुछ भी","kuch bhi"},{"अच्छा सा","achha sa"},
            {"बढ़िया सा","badhiya sa"},{"कोई","koi"},{"कुछ","kuch"},{"सा","sa"},{"सी","si"},
            {"उसमें","usme"},{"इसमें","isme"},{"उसको","usko"},{"उसे","use"},{"वही","wahi"},
            {"अच्छा","achha"},{"बढ़िया","badhiya"},{"रोमांटिक","romantic"},
            {"पंजाबी","punjabi"},{"भजन","bhajan"},{"लोफी","lofi"},{"सुकून","sukoon"},
            {"गाने","gana"},{"गीत","gana"},{"दूसरा","dusra"},{"वाला","wala"},{"वाली","wali"},
            {"हाँ","haan"},{"हां","haan"},{"नहीं","nahi"},{"छोड़ो","chhodo"},
            {"बोर","bore"},{"म्यूजिक","music"},{"नीला","neela"},{"नीले","neela"},
            {"हरा","hara"},{"हरे","hara"},{"लाल","lal"},{"पीला","peela"},{"गुलाबी","gulabi"},
            // ---- voice: Devanagari command shabd + aam mishearings ----
            {"वाट्सअप","whatsapp"},{"व्हाट्सअप","whatsapp"},{"वाट्सऐप","whatsapp"},
            {"वॉट्सअप","whatsapp"},{"इंस्टा","instagram"},{"टार्च","torch"},{"टोर्च","torch"},
            {"अलारम","alarm"},{"शिरी","siri"},{"हे सीरी","hey siri"},{"हैलो सीरी","hello siri"},
            {"सुनो सिरी","hey siri"},{"सुनो श्री","hey shri"},{"अरे सिरी","hey siri"},
            {"ओ सिरी","hey siri"},{"हैलो","hello"},{"हाय","hi"},{"बाय","bye"},
            {"मत","mat"},{"काटो","kato"},{"काट दो","kato"},{"काटना","kato"},
            {"घंटा","ghanta"},{"घंटे","ghanta"},{"घंटों","ghanta"},{"साढ़े","saade"},
            {"पौने","paune"},{"सवा","sava"},{"डेढ़","dedh"},{"ढाई","dhai"},{"आधा","aadha"},
            {"याद दिलाना","yaad dilana"},{"याद दिलाओ","yaad dilana"},{"याद दिला दो","yaad dilana"},
            {"रिमाइंडर","reminder"},{"दवाई","dawai"},{"अस्पताल","hospital"},
            {"नज़दीक","nazdeek"},{"नजदीक","nazdeek"},{"पास में","paas mein"},{"आस पास","aas paas"},
            {"नंबर","number"},{"नम्बर","number"},{"अगला","agla"},{"पिछला","pichla"},
            {"रोको","roko"},{"रुको","ruko"},{"थामो","roko"},{"पॉज़","pause"},{"पौज़","pause"},
            {"नेक्स्ट","next"},{"बजाओ","bajao"},{"बजा दो","bajao"},{"सुना दो","sunao"},
            {"लगा दो","lagao"},{"लगाना","lagao"},{"खोलना","kholo"},{"खोलिए","kholo"},
            {"खोल","khol"},{"चला दो","chalao"},{"चलाना","chalao"},{"चालू कर","chalao"},
            {"बंद कर दो","band karo"},{"बंद कर","band karo"},{"बंद करना","band karo"},
            {"बताना","batao"},{"दिखाना","dikhao"},{"भेजना","bhejo"},{"लिखो","likho"},{"भूल जाओ","bhool jao"},{"भूल","bhool"},{"पैनल","panel"},{"अपडेट","update"},{"टाइप","type"},
            {"लिखना","likho"},{"पढ़ना","padho"},{"उठाना","uthao"},{"जगाना","jagao"},
            {"जगाओ","jagao"},{"रखो","rakho"},{"रखना","rakho"},{"बदलो","badlo"},
            {"बदल","badal"},{"तेज़","tez"},{"तेज","tez"},{"धीरे","dheere"},{"ज़्यादा","zyada"},
            {"ज्यादा","zyada"},{"फुल","full"},{"रिंगर","ringer"},{"डीएनडी","dnd"},
            {"डाटा","data"},{"नेटवर्क","network"},{"सेल्फी","selfie"},{"अनलॉक","unlock"},
            {"चार्ज","charge"},{"दिन","din"},{"कल","kal"},{"परसों","parson"},
            {"दोपहर","dopahar"},{"अभी","abhi"},{"बाद में","baad mein"},{"बाद","baad"},
            {"कब","kab"},{"मतलब","matlab"},{"अंग्रेजी","english"},{"अंग्रेज़ी","english"},
            {"ठीक है","theek hai"},{"रहने दो","rehne do"},{"बस","bas"},{"अलविदा","alvida"},
            {"चुप","chup"},{"सो जाओ","so jao"},{"जागो","jago"},{"उठो","utho"},
            {"आगे","aage"},{"दुकान","dukaan"},{"पेट्रोल","petrol"},{"रेस्टोरेंट","restaurant"},
            {"होटल","hotel"},{"बैंक","bank"},{"स्टेशन","station"},{"बाज़ार","bazaar"},
            {"बाजार","bazaar"},{"मेडिकल","medical"},{"रेलवे","railway"},
            {"करोगे","karo"},{"करना","karo"},{"करके","karke"},{"करनी","karo"},
            {"हैं","hain"},{"हूँ","hoon"},{"हूं","hoon"},{"था","tha"},{"थी","thi"},
            {"रहा","raha"},{"रही","rahi"},{"चाहिए","chahiye"},{"लेनी","leni"},
            {"लेना","lena"},{"खाना","khana"},{"पानी","pani"},{"घर","ghar"},
            // roman aadha/galat suna command
            {"yutub","youtube"},{"utub","youtube"},{"youtub","youtube"},{"watsap","whatsapp"},
            {"whatsap","whatsapp"},{"instgram","instagram"},{"tarch","torch"},
            {"क्या","kya"},{"कौन","kaun"},{"चैट","chat"},{"गुणा","guna"},{"जोड़","jod"},{"neele","neela"},{"hare","hara"},{"peele","peela"},{"chala do","chalao"},{"khol do","kholo"},{"laga do","lagao"},
            {"baja do","bajao"},{"suna do","sunao"},{"band kar do","band karo"},
            {"gane","gana"},{"purane","old"},{"purana","old"},{"purani","old"},
            {"band kar","band karo"},{"chala","chalao"},{"baja","bajao"},
            {"suna","sunao"},{"laga","lagao"},
            // ---- screenshot wale exact shabd (v4.2): Devanagari me sune
            // English shabd + filler. "युटुब" pehle map hi nahi tha, isliye
            // app-naam search query me ghus jata tha. ----
            {"युटुब","youtube"},{"यूट्युब","youtube"},{"युट्यूब","youtube"},
            {"व्हाट्सएप्प","whatsapp"},{"वाट्सएप्प","whatsapp"},
            {"सभी","sabhi"},{"कोई सभी","koi sabhi"},{"जो कि","jo ki"},
            {"जो","jo"},{"कि","ki"},{"एकदम","ekdam"},{"हिट","hit"},
            {"सेंड करो","send karo"},{"सेंड","send"},{"एंड","aur"},
            {"प्रतिशत","percent"},{"फीसदी","percent"},{"फाइल","file"},
            {"लोकेशन","location"},{"शून्य","shunya"},{"आधी","aadha"},
            {"एसएमएस","sms"},{"एस एम एस","sms"},{"सब्सक्राइब","subscribe"},
            {"सब्सक्राइब करो","subscribe karo"},{"चैनल","channel"},
            {"सुमित","sumit"},{"सम","some"},{"हाय","hi"},
            {"massage","message"},{"mesage","message"},{"मेसेज","message"},
            {"मेरे नेचर के बारे में","mere nature ke bare me"},
            {"मेरे बारे में","mere bare me"},{"अपने बारे में","apne bare me"},
            {"मेरे","mere"},{"नेचर","nature"},{"बारे","bare"},
            {"जन्मदिन","janamdin"},{"बधाई","badhai"},{"माफ़ी","maafi"},
            {"माफी","maafi"},{"शुभकामनाएं","shubhkamnaye"},
            {"शुभकामना","shubhkamnaye"},{"स्वभाव","swabhav"},
            {"हो","ho"},{"कर","kar"},
            {"खोल दे","kholo"},{"चला दे","chalao"},{"बंद कर दे","band karo"},
            {"भेज दे","bhejo"},{"भेज दो","bhej do"},{"भेज","bhej"},
            {"ज्वाइन","join"},{"बता दे","batao"},{"दिखा दे","dikhao"},
            {"सुना दे","sunao"},{"लगा दे","lagao"},{"बजा दे","bajao"},
            {"पढ़कर","padhkar"},{"पढ़ो","padho"},{"रिप्लाई","reply"},
            {"जवाब","jawab"},{"लिखा","likha"},{"समझाओ","samjhao"},
            {"देखो","dekho"},{"ऐनालाइज","analyze"},{"एनालाइज","analyze"},
            {"प्रोफाइल","profile"},{"ग्रुप","group"},{"लेटेस्ट","latest"},{"चैनल","channel"},
            // v5.7 screenshot: "इसमें से बैंक ऑफ इंडिया को टैप करें"
            {"टैप","tap"},{"दबाओ","dabao"},{"दबा दो","dabao"},{"दबा","dabao"},
            {"करें","karo"},{"करे","karo"},{"ऑफ","of"},{"इंडिया","india"},
            // v6.0 screenshot: "Kanha ka message open karo"
            {"कान्हा","kanha"},{"कन्हैया","kanha"},{"कान्हा जी","kanha"},
            {"पहला","pehla"},{"पहली","pehla"},{"पहले","pehle"},
            {"से","se"},
            // v6.4: aam Devanagari command shabd jo map me the hi
            // nahi — "पापा को बता दो..." UNKNOWN ho jata tha.
            {"बता दो","bata do"},{"बोल दो","bol do"},{"कह दो","keh do"},
            {"बता","batao"},{"फॉलो","follow"},{"आईडी","id"},
            {"आया","aya"},{"आयी","aayi"},{"रहा","raha"},{"रही","rahi"},
            {"मैं","main"},{"हूँ","hoon"},{"हूं","hoon"},{"फिर","phir"},{"मोदी","modi"},{"अरिजीत","arijit"},{"सिंह","singh"},{"केसरिया","kesariya"},{"कान्हा","kanha"},
            {"उसके बाद","uske baad"},{"फिर से","phir se"},
            // v7.0: offline song + owner wale shabd
            {"ऑफलाइन","offline"},{"ऑफ़लाइन","offline"},
            {"डाउनलोड","download"},{"डाउनलोडेड","downloaded"},
            {"बीजेपी","bjp"},{"खर्च","kharch"},{"बी जे पी","bjp"},{"भाजपा","bjp"},{"सर्च","search"},{"सर्च करो","search karo"},{"ओनर","owner"},{"मालिक","malik"},{"किसने","kisne"},
            {"बनाया","banaya"},{"बनाई","banayi"},{"यादव","yadav"},
            {"क्रिएटर","creator"},{"डेवलपर","developer"},{"बॉस","boss"},
            // v7.5: screen wale kaam — unfollow/like/reel/comment/
            // share/save/unsubscribe har naam/app par samjhe.
            {"अनफॉलो","unfollow"},{"अन फ़ॉलो","unfollow"},
            {"लाइक","like"},{"रील","reel"},{"रील्स","reels"},
            {"कमेंट","comment"},{"शेयर","share"},{"सेव","save"},
            {"अनसब्सक्राइब","unsubscribe"},{"अन सब्सक्राइब","unsubscribe"},
            {"open paro","open karo"},{"kholo paro","kholo"},
            // v7.6 personal/romantic shabd + artist naam ke sahi roop
            {"प्रपोज़","propose"},{"प्रपोज","propose"},{"परपोज़","propose"},
            {"पर्पस","purpose"},{"बॉयफ्रेंड","boyfriend"},{"गर्लफ्रेंड","girlfriend"},
            {"प्यार","pyaar"},{"मोहब्बत","mohabbat"},{"शादी","shaadi"},
            {"पवन सिंह","pawan singh"},{"पवन सिंग","pawan singh"},
            {"खेसारी लाल","khesari lal"},{"अरिजीत सिंह","arijit singh"},
            {"सोनू निगम","sonu nigam"},{"श्रेया घोषाल","shreya ghoshal"},
            {"नेहा कक्कड़","neha kakkar"},{"बादशाह","badshah"},
            {"दिलजीत दोसांझ","diljit dosanjh"},{"गुरु रंधावा","guru randhawa"},
            // v7.6 multi-language: dusri bhasha bole to wahi command
            // translate hokar chale. Bengali
            {"খোলো","kholo"},{"খুলুন","kholo"},{"চালাও","chalao"},
            {"বন্ধ করো","band karo"},{"গান","gana"},{"গান চালাও","gana chalao"},
            {"কল করো","call karo"},{"মেসেজ পাঠাও","message bhejo"},
            {"সময় কত","samay kya hai"},{"টর্চ জ্বালাও","torch chalao"},
            // Tamil
            {"திற","kholo"},{"திறங்கள்","kholo"},{"பாடல்","gana"},
            {"பாடல் போடு","gana chalao"},{"இசை","music"},
            {"அழைப்பு","call"},{"நிறுத்து","band karo"},{"நேரம் என்ன","samay kya hai"},
            // Telugu
            {"తెరువు","kholo"},{"పాట","gana"},{"పాట పెట్టు","gana chalao"},
            {"కాల్ చేయి","call karo"},{"ఆపు","band karo"},{"సమయం ఎంత","samay kya hai"},
            // Punjabi (Gurmukhi)
            {"ਖੋਲ੍ਹੋ","kholo"},{"ਚਲਾਓ","chalao"},{"ਗਾਣਾ","gana"},
            {"ਗਾਣਾ ਚਲਾਓ","gana chalao"},{"ਬੰਦ ਕਰੋ","band karo"},
            {"ਕਾਲ ਕਰੋ","call karo"},{"ਸਮਾਂ ਕੀ ਹੈ","samay kya hai"},
            // Gujarati
            {"ખોલો","kholo"},{"ચલાવો","chalao"},{"ગીત","gana"},
            {"ગીત ચલાવો","gana chalao"},{"બંધ કરો","band karo"},
            {"કોલ કરો","call karo"},{"સમય શું છે","samay kya hai"},
            // Kannada
            {"ತೆರೆ","kholo"},{"ಹಾಡು","gana"},{"ಹಾಡು ಹಾಕು","gana chalao"},
            {"ಕರೆ ಮಾಡು","call karo"},{"ನಿಲ್ಲಿಸು","band karo"},
            // Malayalam
            {"തുറക്കുക","kholo"},{"പാട്ട്","gana"},{"പാട്ട് ഇടുക","gana chalao"},
            {"വിളിക്കുക","call karo"},{"നിർത്തുക","band karo"},
            // Odia
            {"ଖୋଲ","kholo"},{"ଗୀତ","gana"},{"ଗୀତ ଚଲାଅ","gana chalao"},
            {"କଲ କର","call karo"},{"ବନ୍ଦ କର","band karo"},
            // Urdu
            {"کھولو","kholo"},{"چلاؤ","chalao"},{"گانا","gana"},
            {"گانا چلاؤ","gana chalao"},{"بند کرو","band karo"},
            {"کال کرو","call karo"},{"وقت کیا ہے","samay kya hai"},
            // Marathi (Devanagari, Hindi se alag shabd)
            {"उघडा","kholo"},{"उघड","kholo"},{"गाणे","gana"},
            {"गाणे लावा","gana chalao"},{"बंद करा","band karo"},
            {"कॉल करा","call karo"},{"वेळ काय आहे","samay kya hai"},
            // English command phrase -> wahi matlab
            {"turn on","chalao"},{"switch on","chalao"},
            {"turn off","band karo"},{"switch off","band karo"},
            {"please open","open"},{"open please","open"},
            {"play a song by","gana chalao"},{"play song by","gana chalao"},
            {"play songs by","gana chalao"},{"play a song","gana chalao"},
            {"play music","gana chalao"},{"what is the time","samay kya hai"},
            {"what time is it","samay kya hai"},
            {"battery percentage","battery kitni hai"},
            {"how much battery","battery kitni hai"},
            {"increase volume","volume badhao"},
            {"decrease volume","volume kam karo"},
            {"volume up","volume badhao"},{"volume down","volume kam karo"},
            // v7.11 screenshot: Chrome incognito (mood = mode suna gaya)
            {"इनकॉग्निटो","incognito"},{"इंकॉग्निटो","incognito"},
            {"इनकॉग्नेटो","incognito"},{"गुप्त टैब","incognito tab"},
            {"मोड","mode"},{"मूड","mood"},
            {"गुप्त मोड","incognito mode"},{"प्राइवेट टैब","private tab"},
            // v7.50 screenshot: DigiLocker/trending/document Devanagari
            {"डीजी लॉकर","digilocker"},{"डिजीलॉकर","digilocker"},
            {"डिजी लॉकर","digilocker"},{"डीजी","digi"},{"लॉकर","locker"},
            {"ट्रेंडिंग","trending"},{"ट्रेन्डिंग","trending"},
            {"डॉक्यूमेंट्स","document"},{"डॉक्यूमेंट","document"},
            {"डाक्यूमेंट","document"},{"दस्तावेज़","document"},
            {"दस्तावेज","document"},{"आईडीज़","id"},{"आईडी","id"},
            {"digi locker","digilocker"},{"digilokar","digilocker"},
            {"incogneto","incognito"},{"incognitto","incognito"},
            {"in cognito","incognito"},{"incognito mood","incognito mode"},
        };
        for (String[] p : pairs) MAP.put(p[0], p[1]);
    }

    // ---- known apps: alias -> {package, label, fallbackUrl} ----
    private static final LinkedHashMap<String, String[]> APPS = new LinkedHashMap<>();
    static {
        APPS.put("youtube",   new String[]{"com.google.android.youtube","YouTube","https://www.youtube.com"});
        APPS.put("whatsapp",  new String[]{"com.whatsapp,com.whatsapp.w4b","WhatsApp","https://wa.me/"});
        APPS.put("instagram", new String[]{"com.instagram.android","Instagram","https://www.instagram.com"});
        APPS.put("chrome",    new String[]{"com.android.chrome","Chrome","https://www.google.com"});
        APPS.put("browser",   new String[]{"com.android.chrome","Browser","https://www.google.com"});
        APPS.put("gmail",     new String[]{"com.google.android.gm","Gmail","https://mail.google.com"});
        APPS.put("maps",      new String[]{"com.google.android.apps.maps","Maps","https://maps.google.com"});
        APPS.put("play store",new String[]{"com.android.vending","Play Store","https://play.google.com/store"});
        APPS.put("facebook",  new String[]{"com.facebook.katana,com.facebook.lite","Facebook","https://www.facebook.com"});
        APPS.put("telegram",  new String[]{"org.telegram.messenger,org.telegram.messenger.web,org.thunderdog.challegram,tw.nekomimi.nekogram","Telegram","https://telegram.org"});
        APPS.put("snapchat",  new String[]{"com.snapchat.android","Snapchat","https://www.snapchat.com"});
        APPS.put("spotify",   new String[]{"com.spotify.music","Spotify","https://open.spotify.com"});
        APPS.put("netflix",   new String[]{"com.netflix.mediaclient","Netflix","https://www.netflix.com"});
        APPS.put("amazon",    new String[]{"in.amazon.mShop.android.shopping","Amazon","https://www.amazon.in"});
        APPS.put("flipkart",  new String[]{"com.flipkart.android","Flipkart","https://www.flipkart.com"});
        APPS.put("paytm",     new String[]{"net.one97.paytm","Paytm","https://paytm.com"});
        APPS.put("phonepe",   new String[]{"com.phonepe.app","PhonePe","https://www.phonepe.com"});
        APPS.put("google pay",new String[]{"com.google.android.apps.nbu.paisa.user","Google Pay","https://pay.google.com"});
        APPS.put("gpay",      new String[]{"com.google.android.apps.nbu.paisa.user","Google Pay","https://pay.google.com"});
        APPS.put("gallery",   new String[]{"com.google.android.apps.photos","Gallery",""});
        APPS.put("photos",    new String[]{"com.google.android.apps.photos","Photos",""});
        APPS.put("settings",  new String[]{"","Settings",""});
        APPS.put("camera",    new String[]{"","Camera",""});
        APPS.put("phone",     new String[]{"","Phone",""});
        APPS.put("dialer",    new String[]{"","Phone",""});
        APPS.put("message",   new String[]{"com.google.android.apps.messaging","Messages",""});
        APPS.put("messages",  new String[]{"com.google.android.apps.messaging","Messages",""});
        APPS.put("calculator",new String[]{"com.google.android.calculator","Calculator",""});
        APPS.put("calendar",  new String[]{"com.google.android.calendar","Calendar",""});
        APPS.put("clock",     new String[]{"com.google.android.deskclock","Clock",""});
        APPS.put("contacts",  new String[]{"com.google.android.contacts","Contacts",""});
        APPS.put("files",     new String[]{"com.google.android.apps.nbu.files","Files",""});
        APPS.put("twitter",   new String[]{"com.twitter.android,com.x.android","Twitter","https://twitter.com"});
        APPS.put("google",    new String[]{"com.google.android.googlequicksearchbox","Google","https://www.google.com"});
        APPS.put("hotstar",   new String[]{"in.startv.hotstar","Hotstar","https://www.hotstar.com"});
        APPS.put("jio cinema",new String[]{"com.jio.media.ondemand","JioCinema","https://www.jiocinema.com"});
        APPS.put("jiocinema", new String[]{"com.jio.media.ondemand","JioCinema","https://www.jiocinema.com"});
        APPS.put("mx player", new String[]{"com.mxtech.videoplayer.ad","MX Player",""});
        APPS.put("meesho",    new String[]{"com.meesho.supply","Meesho","https://www.meesho.com"});
        APPS.put("zomato",    new String[]{"com.application.zomato","Zomato","https://www.zomato.com"});
        APPS.put("swiggy",    new String[]{"in.swiggy.android","Swiggy","https://www.swiggy.com"});
        APPS.put("ola",       new String[]{"com.olacabs.customer","Ola","https://www.olacabs.com"});
        APPS.put("uber",      new String[]{"com.ubercab","Uber","https://www.uber.com"});
        APPS.put("irctc",     new String[]{"cris.org.in.prs.ima","IRCTC","https://www.irctc.co.in"});
        APPS.put("cred",      new String[]{"com.dreamplug.androidapp","CRED","https://cred.club"});
        APPS.put("groww",     new String[]{"com.nextbillion.groww","Groww","https://groww.in"});
        APPS.put("kite",      new String[]{"com.zerodha.kite3","Kite","https://kite.zerodha.com"});
        APPS.put("duolingo",  new String[]{"com.duolingo","Duolingo","https://www.duolingo.com"});
        APPS.put("truecaller",new String[]{"com.truecaller","Truecaller","https://www.truecaller.com"});
        APPS.put("sharechat", new String[]{"in.mohalla.sharechat","ShareChat","https://sharechat.com"});
        APPS.put("moj",       new String[]{"in.mohalla.video","Moj",""});
        APPS.put("gaana",     new String[]{"com.gaana","Gaana","https://gaana.com"});
        APPS.put("jiosaavn",  new String[]{"com.jio.media.jiobeats","JioSaavn","https://www.jiosaavn.com"});
        APPS.put("wynk",      new String[]{"com.bsbportal.music","Wynk",""});
        APPS.put("inshorts",  new String[]{"com.nis.app","Inshorts","https://inshorts.com"});
        APPS.put("bookmyshow",new String[]{"com.bt.bms","BookMyShow","https://in.bookmyshow.com"});
        APPS.put("capcut",    new String[]{"com.lemon.lvoverseas","CapCut",""});
        APPS.put("kinemaster",new String[]{"com.nexstreaming.app.kinemasterfree","KineMaster",""});
        APPS.put("vn",        new String[]{"com.frontrow.vlog","VN Video Editor",""});
        APPS.put("inshot",    new String[]{"com.camerasideas.instashot","InShot",""});
        APPS.put("youcut",    new String[]{"com.camerasideas.trimmer","YouCut",""});
        APPS.put("alight motion",new String[]{"com.alightcreative.motion","Alight Motion",""});
        APPS.put("makemytrip",new String[]{"com.makemytrip","MakeMyTrip","https://www.makemytrip.com"});
        APPS.put("digilocker",new String[]{"com.digilocker.android","DigiLocker",""});
    }

    private static final String[] OPEN_VERBS = {"kholo","open","chalao","start","launch","khol"};
    private static final String[] FILLER = {"boss","please","plz","shri","siri","shree","max","hey","hello","hi","zara","jara","jaldi","yaar","yar",
        "app","application","ko","ka","ki","ke","par","mein","me","karo","kar","do","kholo","open",
        "chalao","start","launch","khol","batao","dikhao","lagao","bhejo","padho","search","google",
        "aaj","abhi","mera","meri","mujhe","tum","aap","haan","ha","yes","khol","bajao","sunao","lagao",
        // v6.3 screenshot: ye shabd naam/keyword me kabhi na aayein
        // ("usme modi", "tumne abhi search nahi kiya ... modi ji ki id")
        "usme","isme","usmein","ismein","usmain","ismain","tumne","nahi","nahin",
        "unki","unka","unke","uski","uska","uske","iski","iska","iske","ji","id",
        "follow","unfollow","like","reel","reels","comment","share","save",
        "unsubscribe","ab","bhi","wala","wali","wale","kiya","diya"};

    // longest keys first so phrases win over single words; ek baar sort, cache
    private static final List<String> SORTED_KEYS;
    static {
        SORTED_KEYS = new ArrayList<>(MAP.keySet());
        SORTED_KEYS.sort((a, b) -> b.length() - a.length());
    }

    // Normalize cache: wahi jumla baar-baar (partial/brain/compound)
    // aata hai — har baar 600+ shabd ghumana slow tha (v7.6 fast).
    private static final java.util.concurrent.ConcurrentHashMap<String,String>
            NORM_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    public static String normalize(String raw) {
        if (raw == null) return "";
        String cached = NORM_CACHE.get(raw);
        if (cached != null) return cached;
        String out = normalizeSlow(raw);
        if (NORM_CACHE.size() > 512) NORM_CACHE.clear();
        NORM_CACHE.put(raw, out);
        return out;
    }
    private static String normalizeSlow(String raw) {
        String s = raw.toLowerCase(Locale.ROOT).trim();
        // Devanagari digits -> ASCII
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '०' && c <= '९') sb.append((char) ('0' + (c - '०')));
            else sb.append(c);
        }
        s = sb.toString();
        boolean asciiOnly = true;
        for (int i = 0; i < s.length(); i++)
            if (s.charAt(i) > 127) { asciiOnly = false; break; }
        for (String k : SORTED_KEYS) {
            // Sirf English/Roman jumla ho to dusri script wale shabd
            // ghumana bekaar hai — wahi sabse zyada time khata tha.
            if (asciiOnly && !k.matches("[a-z0-9 \\-]+")) continue;
            if (!s.contains(k)) continue;
            if (k.matches("[a-z0-9 \\-]+")) {
                // word-boundary replace so "youtub" does not mangle "youtube"
                s = s.replaceAll("(?<![a-z0-9])" + java.util.regex.Pattern.quote(k) + "(?![a-z0-9])",
                        " " + MAP.get(k) + " ");
            } else if ((k.length() <= 3 && !k.contains(" "))
                    || k.matches("सिरी|सीरी|शिरी|श्री|मैक्स")) {
                // chhoti Devanagari key (का/पर/में/को/है...) aur wake-naam
                // sirf alag shabd ho tab: काम / परिवार / टीसीरीज jaise
                // shabd kabhi na bigdein (सीरी beech me siri na bane)
                s = s.replaceAll("(?<![\\u0900-\\u097F])" + java.util.regex.Pattern.quote(k)
                        + "(?![\\u0900-\\u097F])", " " + MAP.get(k) + " ");
            } else {
                s = s.replace(k, " " + MAP.get(k) + " ");
            }
        }
        s = s.replaceAll("(\\d)[:](\\d)", "$1\u0002$2")
             .replaceAll("(\\d)[.](\\d)", "$1\u0003$2");
        // Emoji/nishan command ka hissa nahi (v7.10).
        s = s.replaceAll("[\\p{So}\\p{Sk}\\p{Cs}]", " ");
        s = s.replaceAll("[.!?।,;:'\"()\\[\\]{}]", " ");
        s = s.replace('\u0002', ':').replace('\u0003', '.');
        return s.replaceAll("\\s+", " ").trim();
    }

    /** Sirf poora shabd/phrase match: "recall" me "call" nahi,
     *  "premium" me alag se kuch nahi, "matlab" me "mat" nahi. */
    private static boolean has(String s, String... keys) {
        String padded = " " + s + " ";
        for (String k : keys) if (padded.contains(" " + k + " ")) return true;
        return false;
    }
    private static boolean hasWord(String s, String... keys) {
        String padded = " " + s + " ";
        for (String k : keys) if (padded.contains(" " + k + " ")) return true;
        return false;
    }

    /** Remove app alias + verbs + filler, leaving the meaningful query/name. */
    private static String strip(String s, String... extra) {
        String q = " " + s + " ";
        for (String e : extra) q = q.replace(" " + e + " ", " ");
        for (String f : FILLER) q = q.replace(" " + f + " ", " ");
        return q.replaceAll("\\s+", " ").trim();
    }

    private static String number0(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\+?\\d[\\d\\s]{8,}\\d)").matcher(s);
        return m.find() ? digitsOnly(m.group(1)) : "";
    }
    private static String digitsOnly(String s) { return s.replaceAll("[^0-9+]", ""); }

    private static final LinkedHashMap<String, String> HINDI_NUMS = new LinkedHashMap<>();
    static {
        String[][] nums = {
            {"ek","1"},{"do","2"},{"teen","3"},{"chaar","4"},{"char","4"},{"paanch","5"},
            {"panch","5"},{"chhe","6"},{"chhah","6"},{"saat","7"},{"aath","8"},{"nau","9"},
            {"das","10"},{"gyarah","11"},{"barah","12"},{"baarah","12"},{"terah","13"},{"chaudah","14"},
            {"pandrah","15"},{"solah","16"},{"satrah","17"},{"atharah","18"},{"unnis","19"},
            {"bees","20"},{"ikkis","21"},{"bais","22"},{"teis","23"},{"chaubis","24"},
            {"pachees","25"},{"pachis","25"},{"chhabis","26"},{"sattais","27"},{"atthais","28"},
            {"untis","29"},{"tees","30"},{"iktis","31"},{"battis","32"},{"taintis","33"},
            {"chauntis","34"},{"paintis","35"},{"chhatis","36"},{"saintis","37"},{"adtis","38"},
            {"untalis","39"},{"chalis","40"},{"iktalis","41"},{"bayalis","42"},{"taintalis","43"},
            {"chavalis","44"},{"paintalis","45"},{"chhiyalis","46"},{"saintalis","47"},
            {"adtalis","48"},{"unchaas","49"},{"pachas","50"},{"ikyavan","51"},{"bavan","52"},
            {"tirpan","53"},{"chauvan","54"},{"pachpan","55"},{"chhappan","56"},{"satavan","57"},
            {"athavan","58"},{"unsath","59"},{"saath","60"},
            {"sau","100"},{"pachaas","50"},{"sattar","70"},{"assi","80"},{"nabbe","90"},{"pachasi","85"},{"hazaar","1000"},{"hazar","1000"},{"एक","1"},{"दो","2"},{"तीन","3"},{"चार","4"},{"पाँच","5"},{"पांच","5"},
            {"छह","6"},{"छे","6"},{"सात","7"},{"आठ","8"},{"नौ","9"},{"दस","10"},
            {"ग्यारह","11"},{"बारह","12"},{"तेरह","13"},{"चौदह","14"},{"पंद्रह","15"},
            {"सोलह","16"},{"सत्रह","17"},{"अठारह","18"},{"उन्नीस","19"},{"बीस","20"},
            {"इक्कीस","21"},{"बाईस","22"},{"तेईस","23"},{"चौबीस","24"},{"पच्चीस","25"},
            {"छब्बीस","26"},{"सत्ताईस","27"},{"अट्ठाईस","28"},{"उनतीस","29"},{"तीस","30"},
            {"चालीस","40"},{"पचास","50"},{"साठ","60"}};
        for (String[] n : nums) HINDI_NUMS.put(n[0], n[1]);
    }

    /** Hindi number shabd -> digit, sirf alarm/timer/calc jaise numeric
     *  context me bulao ("kar do" ka "do" kabhi 2 na bane). */
    static String hindiNumbersReplace(String s) {
        StringBuilder out = new StringBuilder();
        for (String tok : s.split(" ")) {
            String v = HINDI_NUMS.get(tok);
            out.append(v == null ? tok : v).append(' ');
        }
        return out.toString().trim();
    }

    private static int hindiNumber(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)")
                .matcher(hindiNumbersReplace(s));
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private static final LinkedHashMap<String, String> DIGIT_WORDS = new LinkedHashMap<>();
    static {
        String[][] dw = {
            {"shunya","0"},{"zero","0"},{"ek","1"},{"one","1"},{"do","2"},{"two","2"},
            {"teen","3"},{"three","3"},{"chaar","4"},{"char","4"},{"four","4"},
            {"paanch","5"},{"panch","5"},{"five","5"},{"chhe","6"},{"chhah","6"},
            {"six","6"},{"saat","7"},{"seven","7"},{"aath","8"},{"eight","8"},
            {"nau","9"},{"nine","9"},
            {"शून्य","0"},{"एक","1"},{"दो","2"},{"तीन","3"},{"चार","4"},
            {"पाँच","5"},{"पांच","5"},{"छह","6"},{"छे","6"},{"सात","7"},
            {"आठ","8"},{"नौ","9"}};
        for (String[] d : dw) DIGIT_WORDS.put(d[0], d[1]);
    }

    /** Ank shabdon me bola number: "nau aath saat chhe paanch chaar
     *  teen do ek shunya" -> "9876543210". Sirf number-wale jawab
     *  (MSG_NUMBER / CALL pending) me bulao, aam command me kabhi
     *  nahi ("kar do" ka "do" wahan 2 nahi banta). Number jaisa
     *  na lage to "". */
    static String spokenNumber(String s) {
        if (s == null) return "";
        StringBuilder digits = new StringBuilder();
        int repeat = 1; // "double nau" = 99, "triple nau" = 999
        for (String tok : s.trim().split("\\s+")) {
            if (tok.isEmpty()) continue;
            if (tok.equals("double") || tok.equals("dabal")) { repeat = 2; continue; }
            if (tok.equals("triple")) { repeat = 3; continue; }
            String d = DIGIT_WORDS.get(tok);
            if (d == null && tok.matches("\\+?\\d+")) d = tok.replace("+", "");
            if (d != null) {
                for (int i = 0; i < repeat; i++) digits.append(d);
                repeat = 1;
                continue;
            }
            if (tok.matches("number|mera|meri|hai|hain|par|pe|ko|call|karo|kar|"
                    + "phone|lagao|milao|bhai|ji|whatsapp|video")) continue;
            return ""; // beech me koi aur shabd = number wala jawab nahi
        }
        String n = digits.toString();
        if (n.length() == 12 && n.startsWith("91")) n = n.substring(2);
        else if (n.length() == 11 && n.startsWith("0")) n = n.substring(1);
        // 11+ ank chup-chaap kaat kar galat number kabhi na bane:
        // khali wapas, caller dobara poochhega.
        if (n.length() > 10) return "";
        return n.length() >= 7 ? n : "";
    }

    /** Number-jaisa jawab hai to kul ank (double/triple mila kar),
     *  beech me aur shabd ho to -1. Lamba galat number pehchanne ke
     *  liye: spokenNumber khali de, lekin ye >= 7 bole to dobara
     *  poochho, naam samajh kar call kabhi na karo. */
    /** Ank shabdon me bola gaya hai? Typed "112" isme nahi aata. */
    static boolean hasDigitWord(String s) {
        if (s == null) return false;
        for (String tok : s.trim().split("\\s+"))
            if (DIGIT_WORDS.containsKey(tok)
                    || tok.equals("double") || tok.equals("triple")) return true;
        return false;
    }

    static int spokenDigitCount(String s) {
        if (s == null) return -1;
        int count = 0, repeat = 1;
        for (String tok : s.trim().split("\\s+")) {
            if (tok.isEmpty()) continue;
            if (tok.equals("double") || tok.equals("dabal")) { repeat = 2; continue; }
            if (tok.equals("triple")) { repeat = 3; continue; }
            String d = DIGIT_WORDS.get(tok);
            if (d == null && tok.matches("\\+?\\d+")) d = tok.replace("+", "");
            if (d != null) { count += d.length() * repeat; repeat = 1; continue; }
            if (tok.matches("number|mera|meri|hai|hain|par|pe|ko|call|karo|kar|"
                    + "phone|lagao|milao|bhai|ji|whatsapp|video")) continue;
            return -1;
        }
        return count;
    }

    /** Web search query saaf: wake word / filler kabhi query me nahi,
     *  baaki sawal jaisa bola waisa ("bharat ki rajdhani kya hai"). */
    static String cleanWebQuery(String s) {
        String q = " " + (s == null ? "" : s) + " ";
        for (String f : new String[]{"boss", "please", "plz", "zara", "jara"})
            q = q.replace(" " + f + " ", " ");
        return q.replaceAll("\\s+", " ").trim();
    }

    /** "Kya tum gana chala sakti ho" sawal hai, command nahi — gana
     *  khud se na chale, dimag jawab de. "Kya-kya kar sakti ho" HELP
     *  hai, woh isme nahi aata. */
    private static boolean isCapabilityQuestion(String s) {
        // "kya aap modi ki instagram profile khol kar follow kar
        // sakti ho" sawal nahi, asal command hai — naam+app+kaam hai.
        if (hasWord(s, "instagram", "facebook", "telegram", "youtube")
                && hasWord(s, "follow", "unfollow", "profile", "id",
                        "channel", "subscribe", "unsubscribe", "like",
                        "reel", "reels", "comment", "share", "save"))
            return false;
        // App ka naam na ho tab bhi asal kaam command hai:
        // "modi ko unfollow karo", "reel like karo".
        if (hasWord(s, "unfollow", "like", "reel", "reels")
                && has(s, "karo", "kar do", "kholo", "open"))
            return false;
        return !has(s, "kya kya")
                && has(s, "sakti ho", "sakte ho", "sakta hai", "sakti hai")
                && hasWord(s, "kya", "tum", "aap");
    }

    /** "YouTube kya hai" / "wifi band hai kya" / "alarm kya hota hai"
     *  sawal hai: app/screen na khule, WEB_SEARCH sawal bane. Asal
     *  command-verb saath ho ("youtube kholo") ya tay info-sawal ho
     *  ("samay kya hai", "volume kya hai") to ye guard nahi lagta. */
    private static boolean isDefinitionalQuestion(String s) {
        if (!has(s, "kya hai", "kya hota", "kya hoti", "kya hote",
                "matlab kya", "kya matlab", "hai kya")) return false;
        if (hasWord(s, "samay", "time", "battery", "volume", "brightness",
                "storage", "tarikh", "date", "awaaz", "charging", "score"))
            return false;
        if (has(s, "kholo", "khol do", "open", "chalao", "lagao", "bajao",
                "sunao", "bhejo", "band karo", "on karo", "off karo",
                "search karo", "play", "call karo", "message karo",
                "sms karo", "likho", "start")) return false;
        return tryCalc(s) == null;
    }


    // ---- assistant ka naam (user badal sakta hai; default Siri) ----
    private static volatile String customName = "siri";
    public static void setAssistantName(String name) {
        if (name == null) return;
        String n = normalize(name).trim();
        if (!n.isEmpty()) customName = n;
    }
    public static String assistantName() { return customName; }

    private static List<String> wakeNames() {
        List<String> names = new ArrayList<>(Arrays.asList("siri", "shri", "shree", "max"));
        if (!names.contains(customName)) names.add(0, customName);
        return names;
    }

    /** Wake word command ke shuru/beech/aakhir me kahin bhi ho, hata do.
     *  "हे सिरी ओपन यूटूब" -> "open youtube". Naam-set jaise command
     *  ("mera naam shri hai") me standalone naam nahi hatate. */
    static String stripWake(String s) {
        String x = " " + stripGenericHey(s) + " ";
        for (String n : wakeNames()) {
            for (String pre : new String[]{"hey", "hello", "hi", "namaste", "are", "oye", "sun", "suno", "o"}) {
                x = x.replace(" " + pre + " " + n + " ", " ");
            }
        }
        if (!x.contains(" naam ")) {
            for (String n : wakeNames()) x = x.replace(" " + n + " ", " ");
        }
        return x.replaceAll("\\s+", " ").trim();
    }

    /** v7.33: "Hey + koi bhi naam" type/voice dono me hatao.
     *  "hey shriya youtube kholo" -> "youtube kholo";
     *  "hey youtube kholo" -> "youtube kholo" (YouTube naam nahi);
     *  "hey modi ki reel like karo" -> "modi ki reel like karo". */
    private static String stripGenericHey(String s) {
        if (s == null || s.trim().isEmpty()) return "";
        String[] t = s.trim().split("\\s+");
        int at = -1;
        for (int i = 0; i < t.length && i <= 2; i++) {
            if (isParserHey(t[i])) { at = i; break; }
            if (!t[i].matches("ok|okay|are|arre|boss|please|plz")) break;
        }
        if (at >= 0) {
            // Jude hue: heymax / heyshriya youtube kholo
            if (t[at].startsWith("hey") && t[at].length() > 3
                    && !t[at].equals("heyday")) {
                return joinTokens(t, at + 1);
            }
            if (at + 1 >= t.length) return joinTokens(t, 0, at);
            int first = at + 1, skip;
            if (isParserCommandStart(t[first])
                    || (first + 1 < t.length
                        && isParserPossessive(t[first + 1]))) {
                skip = first;
            } else if (first + 2 == t.length
                    && !wakeNames().contains(t[first])
                    && !isParserCommandStart(t[first + 1])
                    && !isParserPossessive(t[first + 1])) {
                skip = first + 2; // sirf do-shabd naam
            } else if (first + 2 < t.length
                    && !wakeNames().contains(t[first])
                    && !isParserCommandStart(t[first + 1])
                    && !isParserPossessive(t[first + 1])
                    && !isParserPossessive(t[first + 2])
                    && isParserCommandStart(t[first + 2])) {
                skip = first + 2; // do-shabd naam, koi bhi
            } else {
                skip = first + 1;
            }
            // "hai" aam shabd bhi hai: naam ke baad command ho
            // tabhi wake samjho, warna jumla jaisa hai waisa.
            if (t[at].equals("hai")) {
                if (t[first].matches("koi|kuch|ye|wo|ghar|kaam|baat|samay"))
                    return s.trim();
                if (skip < t.length && !isParserCommandStart(t[skip])
                        && !(skip + 1 < t.length
                            && isParserPossessive(t[skip + 1])))
                    return s.trim();
            }
            String before = joinTokens(t, 0, at);
            String after = skip >= t.length ? "" : joinTokens(t, skip);
            return (before + " " + after).trim();
        }
        // Aakhir me: "youtube kholo hey shriya" — sirf hey/हे,
        // "hai" nahi ("kisne banaya hai tumhe" vaakya hai).
        if (t.length >= 3
                && (t[t.length - 2].equals("hey")
                    || t[t.length - 2].equals("हे"))
                && isParserHey(t[t.length - 2])
                && !isParserCommandStart(t[t.length - 1])) {
            return joinTokens(t, 0, t.length - 2);
        }
        return s.trim();
    }

    private static String joinTokens(String[] t, int from) {
        return joinTokens(t, from, t.length);
    }
    private static String joinTokens(String[] t, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = Math.max(0, from); i < Math.min(to, t.length); i++) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(t[i]);
        }
        return sb.toString();
    }
    private static boolean isParserHey(String t) {
        // hello/hi yahan nahi: woh message ka text bhi hota hai
        // ("hi message karo" me hi bhejna hai). Known naam ke
        // saath hello/hi upar wale niyam se hat jata hai.
        return t.equals("hey") || t.equals("heyy") || t.equals("hay")
                || t.equals("hai")
                || t.equals("हे") || t.equals("हाय") || t.equals("ए")
                || (t.startsWith("hey") && t.length() > 4
                    && !t.equals("heyday"));
    }
    private static boolean isParserSurname(String t) {
        return t.matches("sharma|yadav|kumar|singh|devi|verma|gupta|"
                + "patel|khan|ali|rani|lal|prasad|chandra|mishra|"
                + "tiwari|pandey|dubey|shukla|chaudhary|choudhary|"
                + "rajput|thakur|das|roy|sen|pal|maurya|soni|"
                + "शर्मा|यादव|कुमार|सिंह|देवी|वर्मा|गुप्ता|पटेल|खान|"
                + "अली|रानी|लाल|प्रसाद|चंद्र|मिश्रा|तिवारी|पांडे|"
                + "दुबे|शुक्ला|चौधरी|राजपूत|ठाकुर|दास|राय|पाल|मौर्य|"
                + "सोनि|सोनी");
    }

    private static boolean isParserPossessive(String t) {
        return t.matches("ki|ka|ke|ko|par|pe|mein|me|कि|का|के|को|पर|में");
    }
    private static boolean isParserCommandStart(String t) {
        return t.matches("youtube|facebook|instagram|whatsapp|telegram|"
                + "chrome|camera|gallery|settings|phone|maps|gmail|play|"
                + "spotify|torch|alarm|timer|volume|brightness|wifi|"
                + "bluetooth|gana|song|music|video|reel|reels|post|story|"
                + "shorts|profile|call|message|sms|search|google|mausam|"
                + "weather|time|samay|battery|joke|shayari|screenshot|"
                + "notification|screen|home|back|scroll|lock|photo|mera|"
                + "meri|kya|kaun|kab|kahan|kaise|kyun|kitna|kitni|kitne|"
                + "open|kholo|khol|chalao|band|follow|unfollow|like|"
                + "comment|share|save|subscribe|unsubscribe|batao|dikhao|"
                + "sunao|lagao|bhejo|padho|likho|tap|click|dabao|aaj|kal|"
                + "subah|shaam|namaste|"
                + "यूट्यूब|फेसबुक|इंस्टाग्राम|व्हाट्सएप|टेलीग्राम|टॉर्च|"
                + "गाना|वीडियो|रील|रील्स|प्रोफाइल|कॉल|मैसेज|सर्च|मौसम|"
                + "समय|बैटरी|खोलो|चलाओ|बंद|फॉलो|लाइक|क्या|कौन|कब|"
                + "कहाँ|कैसे|क्यों|मेरा|मेरी|आज|कल");
    }

    private static int editDistance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++)
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1),
                        d[i - 1][j - 1] + cost);
            }
        return d[a.length()][b.length()];
    }

    /** Galat sunai par sabse paas wala known app: yutube->youtube, watsap->whatsapp. */
    private static String fuzzyAlias(String s) {
        String best = null; int bestDist = 99;
        for (String tok : s.split(" ")) {
            if (tok.length() < 4) continue;
            // v6.4: "gaya/khana" asal shabd hain — "ghar aa gaya" par
            // gana poochhna galat tha.
            if (tok.matches("gaya|gayi|khana|baad|guna|chal|raha|rahi"))
                continue;
            for (String alias : APPS.keySet()) {
                if (alias.contains(" ") || tok.equals(alias)) continue;
                int dist = editDistance(tok, alias);
                int limit = alias.length() >= 7 ? 2 : 1;
                if (tok.startsWith(alias.substring(0, Math.min(4, alias.length()))))
                    dist = Math.min(dist, 1);
                if (dist <= limit && dist < bestDist) { bestDist = dist; best = alias; }
            }
        }
        return best;
    }

    /** Filler/vague shabd jo kabhi search query nahi banna chahiye:
     *  "koi sa bhi", "kuch bhi", "achha sa" bolne ka matlab hai naam
     *  nahi diya — search box me yahi likh dena paglon jaisa hai. */
    private static final String[] VAGUE_PHRASES = {
        "koi sa bhi", "koi si bhi", "koi bhi", "kuch bhi", "koi ek", "achha sa",
        "accha sa", "badhiya sa", "badiya sa", "tum hi", "aap hi", "apni pasand",
        "apni marzi", "jo marzi", "jo chaaho", "jo chaho"};
    private static final java.util.Set<String> VAGUE_TOKENS = new java.util.HashSet<>(
            Arrays.asList("koi","bhi","sa","si","kuch","achha","accha","badhiya","badiya",
                "usme","usmein","isme","ismein","usko","use","usse","wahan","waha",
                "yahan","yaha","khud","pasand","marzi","choice","karke",
                "pehla","pehle","dusra","dusre","woh","wo","ye","yeh","wahi","haan","ha",
                "nahi","nahin","yes","theek","thik","video","videos",
                // v4.2: lambe jumle ka filler kabhi keyword na bane
                "sabhi","sab","jo","ki","ekdam","and","some","wala","wali","wale","ho","ek"));

    /** Vague/filler shabd hata do, asli matlab bacha lo. */
    static String stripVague(String q) {
        String x = " " + (q == null ? "" : q) + " ";
        for (String p : VAGUE_PHRASES) x = x.replace(" " + p + " ", " ");
        StringBuilder out = new StringBuilder();
        for (String tok : x.trim().split("\\s+"))
            if (!tok.isEmpty() && !VAGUE_TOKENS.contains(tok)) out.append(tok).append(' ');
        return out.toString().trim();
    }

    /** Query khali ya sirf filler/generic hai to naam nahi diya gaya. */
    static boolean isVagueQuery(String q) {
        String x = stripVague(q == null ? "" : q);
        if (x.isEmpty()) return true;
        java.util.Set<String> generic = new java.util.HashSet<>(Arrays.asList(
                "gana","song","songs","music","video","videos","best","hit","hits"));
        for (String tok : x.split(" "))
            if (!generic.contains(tok)) return false;
        return true;
    }

    /** Type wale jawab ko sahi search query banao:
     *  "hindi old song" -> "hindi old songs", "romantic song" ->
     *  "romantic hindi songs", "punjabi gana" -> "punjabi songs",
     *  "arijit singh ka gana" -> "arijit singh songs". */
    static String smartSongQuery(String q) {
        String x = stripVague(q == null ? "" : q);
        // Artist naam ka galat suna roop sahi karo (v7.6 screenshot:
        // "pawan sing" search hua, video mila hi nahi).
        x = x.replaceAll("\\b(pawan|arijit|sonu|diljit|guru|khesari|"
                + "mika|honey|yo yo) sing\\b", "$1 singh")
             .replaceAll("\\bsing (songs|song)\\b", "singh $1")
             .replace("khesari laal", "khesari lal")
             .replace("pawan singh singh", "pawan singh");
        x = x.replaceAll("\\b(gana|song|songs|music|video|videos)\\b", " ")
             .replaceAll("\\s+", " ").trim();
        if (x.isEmpty()) return "";
        // "koi sabhi hindi song jo ekdam hit ho" ka asal matlab yahi hai —
        // poora jumla search box me kabhi na jaye.
        if ((x.contains("hit") || x.contains("best"))
                && x.replaceAll("\\b(hit|hits|best|hindi)\\b", " ").trim().isEmpty())
            return "best hit hindi songs";
        if (x.equals("old") || x.equals("purana") || x.equals("purane"))
            return "hindi old songs";
        if (x.contains("romantic") && !x.contains("hindi"))
            x = x.replace("romantic", "romantic hindi");
        return x + " songs";
    }

    /** User ne chunav Siri par chhoda hai? "tum hi laga do" type. */
    static boolean isDelegation(String s) {
        return has(s, "tum hi laga", "tum hi lagao", "tum hi chala", "tum hi chalao", "tum hi chun", "apni pasand",
                "apni marzi", "jo marzi", "khud chun", "tum decide", "tum choose",
                "koi bhi", "koi sa bhi", "koi si bhi", "kuch bhi");
    }

    /** Query saaf karo: app naam, verbs, filler hata kar asli matlab. */
    private static String cleanQuery(String s0, String... extra) {
        // Asal topic ke shabd filler samajh kar na kaato (v7.8):
        // "share market", "voter id", "video editing" poora topic hai.
        String s = s0.replace("share market", "sharemarket")
                .replace("voter id", "voterid")
                .replace("video editing", "videoediting");
        List<String> ex = new ArrayList<>(Arrays.asList(extra));
        ex.addAll(APPS.keySet());   // app ka naam kabhi search query nahi
        ex.addAll(Arrays.asList("aur", "and", "wala", "wali", "wale", "likho", "likh", "karke",
                "phir", "pehle", "uske", "baad",
                "search", "play", "lagao", "chalao", "kholo", "open", "start",
                "launch", "khol", "karo", "kar", "do", "mein", "me", "par", "pe",
                "bajao", "sunao", "sunna", "hai", "channel", "subscribe", "send",
                "message", "ho", "hain", "by", "of", "for", "the", "a", "an",
                "to", "please", "song", "songs"));
        ex.remove("phone"); // "best phone" me phone topic hai
        return stripVague(strip(s, ex.toArray(new String[0])))
                .replace("sharemarket", "share market")
                .replace("voterid", "voter id")
                .replace("videoediting", "video editing");
    }

    /** Query me sirf generic shabd (gana/song/koi bhi) bache to naam nahi hai. */
    static boolean isGenericSong(String q) { return isVagueQuery(q); }

    // ================= naye helpers (audit fixes) =================

    private static int clampPercent(String n) {
        try { return Math.max(0, Math.min(100, Integer.parseInt(n))); }
        catch (Exception e) { return 50; }
    }

    /** Timer duration second me: "1 ghanta"=3600, "5 minute 30 second"=330,
     *  "dedh ghanta"=5400, bare number = minute. Galat/negative/zero -> -1. */
    static int parseTimerSeconds(String s) {
        if (java.util.regex.Pattern.compile("-\\s*\\d").matcher(s).find()) return -1;
        String t = " " + hindiNumbersReplace(s) + " ";
        t = t.replace(" aadha ghanta ", " 30 minute ").replace(" aadhe ghanta ", " 30 minute ")
             .replace(" dedh ghanta ", " 90 minute ").replace(" dhai ghanta ", " 150 minute ")
             .replace(" dedh minute ", " 90 second ").replace(" dhai minute ", " 150 second ")
             .replace(" aadha minute ", " 30 second ");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
            "(\\d+(?:\\.\\d+)?)\\s*(ghanta|ghante|ghanton|hour|hours|hr|minute|minutes|min|second|seconds|sec)\\b")
            .matcher(t);
        double total = 0; boolean found = false;
        while (m.find()) {
            double n = Double.parseDouble(m.group(1)); String u = m.group(2);
            total += u.startsWith("g") || u.startsWith("h") ? n * 3600
                   : u.startsWith("m") ? n * 60 : n;
            found = true;
        }
        if (!found) {
            java.util.regex.Matcher bare = java.util.regex.Pattern.compile("(\\d+)").matcher(t);
            if (bare.find()) total = Integer.parseInt(bare.group(1)) * 60.0;
        }
        return total > 0 ? (int) Math.round(total) : -1;
    }

    /** Alarm time {hour24, minute} ya null: saade saat=7:30, paune aath=7:45,
     *  sava saat=7:15, dedh=1:30, hindi number, shaam/subah. Negative -> null. */
    static int[] parseAlarmTime(String s) {
        if (java.util.regex.Pattern.compile("-\\s*\\d").matcher(s).find()) return null;
        String t = hindiNumbersReplace(s);
        int h = -1, min = 0;
        java.util.regex.Matcher frac = java.util.regex.Pattern.compile(
            "\\b(saade|paune|sava)\\s+(\\d{1,2})\\b").matcher(t);
        if (frac.find()) {
            int x = Integer.parseInt(frac.group(2));
            if (frac.group(1).equals("saade")) { h = x; min = 30; }
            else if (frac.group(1).equals("sava")) { h = x; min = 15; }
            else { h = x == 1 ? 12 : x - 1; min = 45; }
        } else if (has(t, "dedh")) { h = 1; min = 30; }
        else if (has(t, "dhai")) { h = 2; min = 30; }
        else {
            String tt = t.replaceAll("(\\d{1,2})\\s*[:.]\\s*(\\d{2})", "$1:$2");
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(\\d{1,2})(?::(\\d{2}))?").matcher(tt);
            if (!m.find()) return null;
            h = Integer.parseInt(m.group(1));
            if (m.group(2) != null) min = Integer.parseInt(m.group(2));
            else {
                java.util.regex.Matcher mm = java.util.regex.Pattern
                        .compile("\\b(\\d{1,2})\\s*minute\\b").matcher(tt);
                // "7 baje 30 minute" wala minute; "30 minute baad" caller sambhalta hai
                if (mm.find() && !has(tt, "baad")) min = Integer.parseInt(mm.group(1));
            }
        }
        if (h < 0 || h > 23 || min < 0 || min > 59) return null;
        // raat 12 baje = aadhi raat (0), dopahar 12 baje = 12 hi rahe
        if (has(s, "raat") && h == 12) h = 0;
        else if (has(s, "shaam", "raat", "pm", "dopahar") && h < 12) h += 12;
        if (has(s, "subah", "am") && h == 12) h = 0;
        return new int[]{h, min};
    }

    /** Calculator chain: 2+3+4=9, pachees guna chaar=100, precedence ke saath.
     *  Result CALC_RESULT(arg=result, label=expr) ya null (calc nahi hai). */
    static Result tryCalc(String s) {
        String t = hindiNumbersReplace(s);
        // "100 me se 30 ghatao" = 100-30, "50 ka aadha" = 50/2,
        // "200 ka 10 percent" = 20 (v7.7 probe me fail the)
        t = t.replaceAll("(\\d+(?:\\.\\d+)?)\\s+me\\s+se\\s+(\\d+(?:\\.\\d+)?)"
                + "(?:\\s+(?:ghatao|ghata|minus|kam karo))?", "$1 +OP- $2")
             .replaceAll("(\\d+(?:\\.\\d+)?)\\s+ka\\s+aadha", "$1 +OP/ 2")
             .replaceAll("(\\d+(?:\\.\\d+)?)\\s+ka\\s+(dugna|double)",
                     "$1 +OP* 2")
             .replaceAll("(\\d+(?:\\.\\d+)?)\\s+ka\\s+(tiguna|triple)",
                     "$1 +OP* 3");
        java.util.regex.Matcher pct = java.util.regex.Pattern.compile(
                "(\\d+(?:\\.\\d+)?)\\s+ka\\s+(\\d+(?:\\.\\d+)?)"
                + "\\s*(percent|pratishat|%)").matcher(t);
        if (pct.find()) {
            double v = Double.parseDouble(pct.group(1))
                    * Double.parseDouble(pct.group(2)) / 100.0;
            return r("CALC_RESULT", fmtNum(v), "",
                    pct.group(1) + " ka " + pct.group(2) + " percent");
        }
        t = t.replaceAll("(\\d+(?:\\.\\d+)?)\\s+ko\\s+(\\d+(?:\\.\\d+)?)"
                + "\\s+se\\s+(?:bhag|divide)(?:\\s+(?:do|karo|2))?", "$1 +OP/ $2")
             .replaceAll("(\\d+(?:\\.\\d+)?)\\s+(bhag|divide)\\s+"
                + "(\\d+(?:\\.\\d+)?)", "$1 +OP/ $3");
        t = t.replaceAll("(\\d)\\s+aur\\s+(\\d)", "$1 +OP+ $2");
        t = t.replaceAll("\\b(guna)\\b", " +OP* ")
             .replaceAll("\\b(jod|jama)\\b", " +OP+ ")
             .replaceAll("\\b(bhag)\\b", " +OP/ ")
             .replaceAll("\\b(plus)\\b", " +OP+ ")
             .replaceAll("\\b(minus|ghatao|ghata)\\b", " +OP- ");
        // asli operator chinh ko bhi ek roop do ("x" sirf numbers ke beech)
        for (int i = 0; i < 8 && t.matches(".*\\d\\s*[+\\-*/x×÷]\\s*-?\\d.*"); i++) {
            t = t.replaceAll("(\\d)\\s*[x×]\\s*(\\d)", "$1 +OP* $2")
                 .replaceAll("(\\d)\\s*÷\\s*(\\d)", "$1 +OP/ $2")
                 .replaceAll("(\\d)\\s*\\*\\s*(\\d)", "$1 +OP* $2")
                 .replaceAll("(\\d)\\s*/\\s*(\\d)", "$1 +OP/ $2")
                 .replaceAll("(\\d)\\s*\\+\\s*(-?\\d)", "$1 +OP+ $2")
                 .replaceAll("(\\d)\\s*-\\s*(\\d)", "$1 +OP- $2");
        }
        if (!t.contains("+OP")) return null;
        // expression ke token nikalo: number (op number)+
        List<Object> toks = new ArrayList<>();
        for (String tok : t.split("\\s+")) {
            if (tok.startsWith("+OP")) toks.add(tok.substring(3));
            else if (tok.matches("-?\\d+(?:\\.\\d+)?")) toks.add(Double.parseDouble(tok));
            else if (!toks.isEmpty() && toks.get(toks.size() - 1) instanceof Double
                    && tok.matches("ka|ko|kitna|kitne|hai|hain|hoga|hota|batao|karo|me|se|hota hai")) { /* filler */ }
            else if (!toks.isEmpty()) break;
        }
        // aakhir me adhoora op hatao; kam se kam num op num chahiye
        while (!toks.isEmpty() && toks.get(toks.size() - 1) instanceof String)
            toks.remove(toks.size() - 1);
        if (toks.size() < 3) return null;
        for (int i = 0; i < toks.size(); i++)
            if ((i % 2 == 0) != (toks.get(i) instanceof Double)) return null;
        // pehle guna/bhag, phir jod/ghata
        List<Object> pass = new ArrayList<>();
        pass.add(toks.get(0));
        for (int i = 1; i < toks.size(); i += 2) {
            String op = (String) toks.get(i); double rhs = (Double) toks.get(i + 1);
            if (op.equals("*") || op.equals("/")) {
                double lhs = (Double) pass.remove(pass.size() - 1);
                if (op.equals("/") && rhs == 0)
                    return r("CHAT", "Boss, zero se bhag nahi hota. Kuch aur boliye.");
                pass.add(op.equals("*") ? lhs * rhs : lhs / rhs);
            } else { pass.add(op); pass.add(rhs); }
        }
        double val = (Double) pass.get(0);
        for (int i = 1; i < pass.size(); i += 2) {
            String op = (String) pass.get(i); double rhs = (Double) pass.get(i + 1);
            val = op.equals("+") ? val + rhs : val - rhs;
        }
        StringBuilder expr = new StringBuilder();
        for (Object o : toks)
            expr.append(o instanceof Double ? fmtNum((Double) o) : o).append(' ');
        return r("CALC_RESULT", fmtNum(val), "", expr.toString().trim());
    }
    private static String fmtNum(double v) {
        return v == Math.floor(v) && Math.abs(v) < 1e15
                ? String.valueOf((long) v) : String.valueOf(v);
    }

    /** Galat suna keyword paas wala matlab: torcha->torch, timar->timer. */
    private static String fuzzyKeyword(String s, String... keywords) {
        for (String tok : s.split(" ")) {
            if (tok.length() < 4) continue;
            // Asal shabd galat-suna keyword nahi hai:
            // "bharat kab bana" me bana gana nahi hai (v7.8).
            if (tok.matches("bana|bani|bane|banana|khana|pana|jana|aana"))
                continue;
            for (String kw : keywords) {
                int limit = kw.length() >= 7 ? 2 : 1;
                if (!tok.equals(kw) && editDistance(tok, kw) <= limit) return kw;
            }
        }
        return null;
    }

    private static String cap1(String s) {
        return s == null || s.isEmpty() ? ""
                : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }


    /** Body sirf rakam hai? "500", "500 paise", "paise 500",
     *  "paanch sau rupaye" = haan. "500 paise bhej diye" = nahi,
     *  woh asal message-text hai. */
    private static boolean isAmountBody(String body) {
        if (body == null || body.isEmpty()) return false;
        boolean rakam = false;
        for (String tok : body.split(" ")) {
            if (tok.matches("\\d[\\d,]*")) { rakam = true; continue; }
            if (tok.matches("paise|paisa|rupaye|rupaya|rupee|rupees|rs|inr")) {
                rakam = true; continue;
            }
            if (HINDI_NUMS.containsKey(tok)
                    || tok.matches("sau|hazaar|hazar|lakh|crore|karod"
                            + "|whatsapp|par|mein|pe")) continue;
            return false;
        }
        return rakam;
    }

    /** Body asal text hai ya message LIKHNE ka instruction?
     *  "mere nature ke bare me", "kuch achha sa", "sorry bol do",
     *  "birthday wish karo" — ye shabd message bankar kabhi na jayein,
     *  dimag in par sahi message banayega. Topic mile to wahi return,
     *  warna "". Lambi asal baat ("mere bare me mat socho, main
     *  theek hoon") literal text hi rahegi. */
    static String composeTopic(String body) {
        if (body == null) return "";
        String b = normalize(body).replaceAll("\\s+", " ").trim();
        if (b.isEmpty()) return "";
        int words = b.split(" ").length;
        // Apne/recipient ke bare me likhna hai
        if (words <= 8 && has(b, "mere nature ke bare me", "mere nature ke bare mein",
                "mere bare me", "mere bare mein", "apne bare me", "apne bare mein",
                "mere swabhav ke bare me", "mere swabhav ke bare mein",
                "uske bare me", "unke bare me", "uske bare mein", "unke bare mein"))
            return b;
        if (words <= 8 && (has(b, "nature", "swabhav")
                && has(b, "mere", "meri", "apne", "apni", "bare")))
            return b;
        if (words <= 6 && has(b, "bare me", "bare mein", "baare me", "baare mein"))
            return b;
        // Kuch achha sa khud likh do
        if (words <= 7 && has(b, "kuch achha sa", "achha sa kuch", "kuch badhiya sa",
                "kuch pyaara sa", "kuch pyara sa", "kuch achha", "achha sa",
                "kuch likh do", "kuch likho", "tum hi likh do", "tum likh do",
                "apne hisaab se likho", "apne hisab se likho", "khud likh do"))
            return b;
        // Sorry / thank you / badhai — poora message bane, ek shabd nahi
        if (b.matches("(sorry|maafi)( bol do| keh do| kehna| mangna| mango| bhejo| bolna)?"))
            return b;
        if (b.matches("(thank you|thanks|dhanyavaad|shukriya)"
                + "( bol do| keh do| kehna| bhejo| bolna)?"))
            return b;
        if (words <= 7 && has(b, "birthday", "janamdin", "badhai", "shubhkamnaye")
                && has(b, "wish", "badhai", "shubhkamnaye", "do", "dena", "karo", "bhejo"))
            return b;
        if (b.matches("(good morning|good night) wish( karo| kar do| bhejo)?"))
            return b;
        return "";
    }

    /** Message command har order me samjho. Plain "message karo" =
     *  WhatsApp pehle (fail ho to MainActivity SMS try karega);
     *  "sms" bola ho tabhi SMS. Naam kabhi "papa karo" nahi banega. */
    private static Result parseMessage(String s0) {
        String s = s0;
        // "whatsapp kholo aur mummy ko message karo kal" -> dusra hissa
        // v6.3: "whatsapp open karo aur papa ko batao do ki main bazar
        // aya hu" bhi message hai — sirf WhatsApp khulkar rukna galat tha.
        // v6.4: "phir / uske baad" bhi compound hai — pehle sirf
        // "aur" kat-ta tha, naam "phir papa" ban jata tha.
        for (String sep : new String[]{" aur ", " and ", " phir ", " uske baad "}) {
            int aur = s.indexOf(sep);
            if (aur > 0) {
                String left = s.substring(0, aur);
                String right = s.substring(aur + sep.length());
                if (has(left, "kholo", "open", "chalao", "karo")
                        && (has(right, "message", "bhejo", "sms")
                            || has(right, "batao do", "bata do",
                                    "keh do", "bol do", "kah do")))
                    s = right;
                break;
            }
        }
        // English verb-first (v7.7): "message papa hi",
        // "send a message to dad", "text rahul kal aana".
        // Naam pehla shabd, baaki asal message.
        {
            java.util.regex.Matcher em = java.util.regex.Pattern.compile(
                "^(?:send (?:a )?(?:message|sms|text) to|"
                + "message|text|sms) ([a-z]+)(?: (.+))?$").matcher(s);
            if (em.matches()) {
                String who = cleanWho(em.group(1));
                String body = em.group(2) == null ? ""
                        : cleanBody(em.group(2)
                            .replaceFirst("^saying\\s+", ""));
                if (!who.isEmpty() && !APPS.containsKey(who)
                        && !who.matches("karo|bhejo|likho|padho|kholo")
                        && !body.matches(".*\\b(kholo|chalao|band karo)\\b.*"))
                    return r(hasWord(s0, "sms") && !hasWord(s0, "whatsapp")
                            ? "SMS_TO" : "WHATSAPP_MESSAGE",
                            who, body, "");
            }
        }
        // "papa ko batao do ki main bazar aya hu" / "mummy ko keh do
        // ki kal aaunga": batao/keh do/bol do + ki ke baad wala hissa
        // hi asal message hai, chat me likhkar "bhej dun?" poochhegi.
        {
            java.util.regex.Matcher bm2 = java.util.regex.Pattern.compile(
                "^(?:(?:whatsapp|sms) (?:(?:par|mein|pe) )?)?(.+?) ko "
                + "(?:(?:whatsapp|sms) (?:par|mein|pe) )?"
                + "(?:batao do|bata do|batao|keh do|bol do|kah do|bata dena|bolo|bolna) ki (.+)$")
                .matcher(s);
            if (bm2.matches()) {
                String who = cleanWho(bm2.group(1));
                String body = cleanBody(bm2.group(2));
                if (!who.isEmpty() && who.split(" ").length <= 7
                        && !body.isEmpty())
                    return r(hasWord(s0, "sms") && !hasWord(s0, "whatsapp")
                            ? "SMS_TO" : "WHATSAPP_MESSAGE", who, body, "");
            }
            // "papa ko bata do main bazar ja raha hu" (ki na bhi ho):
            // bata do/bol do/keh do matlab message hi hai.
            // v6.4: bina "ki" ke bhi koi bhi body chalegi —
            // "mummy ko bol do khana kha liya" pehle UNKNOWN tha.
            java.util.regex.Matcher bm3 = java.util.regex.Pattern.compile(
                "^(?:(?:whatsapp|sms) (?:(?:par|mein|pe) )?)?(.+?) ko "
                + "(?:(?:whatsapp|sms) (?:par|mein|pe) )?"
                + "(?:batao do|bata do|keh do|bol do|kah do|bolo) (.+)$").matcher(s);
            if (bm3.matches()) {
                String who = cleanWho(bm3.group(1));
                String body = cleanBody(bm3.group(2));
                if (!who.isEmpty() && who.split(" ").length <= 7
                        && !body.isEmpty())
                    return r(hasWord(s0, "sms") && !hasWord(s0, "whatsapp")
                            ? "SMS_TO" : "WHATSAPP_MESSAGE", who, body, "");
            }
        }
        {
            java.util.regex.Matcher bm4 = java.util.regex.Pattern.compile(
                "^(.+?) ko (?:batao do|bata do|keh do|bol do|kah do)$")
                .matcher(s);
            if (bm4.matches()) {
                String who = cleanWho(bm4.group(1));
                if (!who.isEmpty() && who.split(" ").length <= 7)
                    return r(hasWord(s0, "sms") && !hasWord(s0, "whatsapp")
                            ? "SMS_TO" : "WHATSAPP_MESSAGE", who, "", "");
            }
        }
        {
            java.util.regex.Matcher sm = java.util.regex.Pattern.compile(
                "^send (.+?) to ([a-z]+(?: [a-z]+)?)"
                + "(?: on (whatsapp|sms))?$").matcher(s);
            if (sm.matches()) {
                String who = cleanWho(sm.group(2));
                String body = cleanBody(sm.group(1));
                if (!who.isEmpty() && !body.isEmpty()
                        && !body.matches("a message|message|sms|text")
                        && !APPS.containsKey(who))
                    return r("sms".equals(sm.group(3))
                            ? "SMS_TO" : "WHATSAPP_MESSAGE", who, body, "");
            }
        }
        boolean sms = hasWord(s, "sms");
        boolean wa = hasWord(s, "whatsapp") || hasWord(s0, "whatsapp");
        // Telegram/Facebook par message WhatsApp par kabhi na jaye
        if (hasWord(s, "telegram", "facebook")
                && has(s, "message", "bhejo", "likho")) {
            String app = hasWord(s, "telegram") ? "telegram" : "facebook";
            java.util.regex.Matcher am = java.util.regex.Pattern.compile(
                "^(?:.*?" + app + " (?:par|mein|pe) )?(.+?) ko (.+?) "
                + "(?:message )?(?:bhejo|bhej do|karo|kar do|likho|send karo)$")
                .matcher(s);
            if (am.matches()) {
                String who = cleanWho(am.group(1));
                String body = cleanBody(am.group(2));
                if (!who.isEmpty() && who.split(" ").length <= 7
                        && !body.isEmpty())
                    return r("APP_MESSAGE", who, body, app);
            }
            java.util.regex.Matcher am2 = java.util.regex.Pattern.compile(
                "^" + app + " (?:par|mein|pe) (.+?) ko (?:message|sms) "
                + "(?:karo|kar do|bhejo|likho|send karo)(?:\\s+(.+))?$")
                .matcher(s);
            if (am2.matches()) {
                String who = cleanWho(am2.group(1));
                String body = am2.group(2) == null ? "" : cleanBody(am2.group(2));
                if (!who.isEmpty() && who.split(" ").length <= 7)
                    return r("APP_MESSAGE", who, body, app);
            }
        }
        // Bina "message" shabd ke bhi: "papa ko birthday wish karo",
        // "mummy ko sorry bol do", "bank ko mere bare me likho" —
        // dimag message banayega (compose), literal shabd nahi jayenge.
        {
            java.util.regex.Matcher cm = java.util.regex.Pattern.compile(
                "^(?:whatsapp (?:par|mein|pe) )?(.+?) ko "
                + "(birthday wish|janamdin ki badhai|janamdin par badhai|badhai|"
                + "shubhkamnaye|sorry|maafi|thank you|dhanyavaad|shukriya|"
                + "mere nature ke bare me|mere nature ke bare mein|"
                + "nature ke bare me|nature ke bare mein|"
                + "mere bare me|mere bare mein|apne bare me|apne bare mein|"
                + "kuch achha sa)"
                + "(?: karo| kar do| do| de do| bolo| bol do| keh do|"
                + " bhejo| bhej do| likho| likh do| batao)?$").matcher(s);
            if (cm.matches()) {
                String who = cleanWho(cm.group(1));
                if (!who.isEmpty() && who.split(" ").length <= 7)
                    return r(sms && !wa ? "SMS_TO" : "WHATSAPP_MESSAGE",
                            who, cm.group(2), "compose");
            }
        }
        {
            java.util.regex.Matcher bm = java.util.regex.Pattern.compile(
                "^(birthday wish|janamdin ki badhai|badhai|shubhkamnaye|"
                + "sorry|maafi|thank you|dhanyavaad|shukriya|"
                + "kuch achha sa)(?: wala| wali)?"
                + "(?: message|sms)? (?:bhejo|bhej do|bolo|bol do|"
                + "keh do|karo|kar do|do) (.+?) ko$").matcher(s);
            if (bm.matches()) {
                String who = cleanWho(bm.group(2));
                if (!who.isEmpty() && who.split(" ").length <= 7)
                    return r(sms && !wa ? "SMS_TO" : "WHATSAPP_MESSAGE",
                            who, bm.group(1), "compose");
            }
        }
        {
            java.util.regex.Matcher tm = java.util.regex.Pattern.compile(
                "^(mere nature ke bare me|mere bare me|apne bare me|"
                + "nature ke bare me) (.+?) ko (?:message|sms) "
                + "(?:karo|kar do|bhejo|likho|send karo)(?:\\s+.*)?$").matcher(s);
            if (tm.matches()) {
                String who = cleanWho(tm.group(2));
                if (!who.isEmpty() && who.split(" ").length <= 7)
                    return r(sms && !wa ? "SMS_TO" : "WHATSAPP_MESSAGE",
                            who, tm.group(1), "compose");
            }
        }
        if (!has(s, "message", "sms") && !hasWord(s, "bhejo", "bhej")
                && !has(s, "whatsapp karo", "whatsapp kar do")) return null;
        if (!has(s, "message karo", "message kar do", "message bhejo",
                "message likho", "message send", "sms karo", "sms bhejo", "sms likho",
                "sms send", "whatsapp karo", "whatsapp kar do")
                && !hasWord(s, "bhejo", "bhej")) return null;
        // "Sumit Yadav naam hai, usi ko message karo" aur
        // "mera naam Sumit hai, usi ko message karo" -> naam yahi hai
        String namedWho = "";
        java.util.regex.Matcher nm = java.util.regex.Pattern
                .compile("([a-z]+(?: [a-z]+)?) naam hai").matcher(s);
        boolean naamMila = nm.find();
        if (!naamMila) {
            nm = java.util.regex.Pattern
                    .compile("(?:mera|meri) naam ([a-z]+(?: [a-z]+)?) hai").matcher(s);
            naamMila = nm.find();
        }
        if (naamMila) {
            String cand = nm.group(1).trim();
            String[] ct = cand.split(" ");
            List<String> keep = new ArrayList<>();
            for (String t : ct)
                if (!t.matches("mere|meri|mera|khud|number|par|ko|hi|hai|usi|use|apne|mujhe"))
                    keep.add(t);
            if (!keep.isEmpty()) namedWho = String.join(" ", keep);
        }
        boolean self = has(s, "khud ko", "apne aap ko", "mujhe message", "mujhe bhejo",
                "mujhe sms", "mujhe whatsapp",
                "mere number par", "mere hi number par", "apne number par",
                "mere number pe", "khud par", "usi ko", "use message");
        if (!namedWho.isEmpty() && (self || has(s, "mere number", "mere hi number"))) {
            String body = "";
            java.util.regex.Matcher bm = java.util.regex.Pattern.compile(
                ".*(?:message karo|message kar do|message bhejo|message likho"
                + "|sms karo|sms bhejo|sms likho)\\s+(.+)$").matcher(s);
            if (bm.find()) body = bm.group(1).trim();
            if (body.equals("usi ko message karo")) body = "";
            return r(sms && !wa ? "SMS_TO" : "WHATSAPP_MESSAGE",
                    namedWho, body, "selfname");
        }
        String[][] pats = {
            // who ko [whatsapp par] message karo BODY
            {"^(.+?) ko (?:whatsapp (?:(?:par|mein|pe) )?)?(?:message|sms) "
             + "(?:karo|kar do|bhejo|likho|bhej do|send karo|send kar do|send)(?:\\s+(.+))?$", "1", "2"},
            // who ko whatsapp par BODY bhejo
            {"^(.+?) ko whatsapp (?:par|mein|pe) (.+?) (?:bhejo|bhej do)$", "1", "2"},
            // whatsapp par who ko message karo BODY
            {"^whatsapp (?:par|mein|pe) (.+?) ko (?:message|sms)? ?"
             + "(?:karo|kar do|bhejo|likho|send karo|send kar do|send)(?:\\s+(.+))?$", "1", "2"},
            // whatsapp par who ko BODY bhejo
            {"^whatsapp (?:par|mein|pe) (.+?) ko (.+?) (?:bhejo|bhej do)$", "1", "2"},
            // message karo who ko BODY
            {"^(?:whatsapp (?:par|mein|pe) )?(?:message|sms) "
             + "(?:karo|kar do|bhejo|bhej do|likho|send karo|send kar do|send) (.+?) ko(?:\\s+(.+))?$", "1", "2"},
            // who ko BODY message karo/bhejo/send karo
            // ("papa ko hi message send karo", "mummy ko kal aaunga message karo")
            {"^(.+?) ko (.+?) (?:message|sms) "
             + "(?:karo|kar do|bhejo|bhej do|likho|send karo|send kar do|send)$", "1", "2"},
            // who ko BODY bhejo (bina whatsapp/message shabd)
            {"^(.+?) ko (.+?) (?:bhejo|bhej do|send karo|send kar do)$", "1", "2"},
            // khud ko / mujhe / mere number par message karo BODY
            {"^(?:khud ko|apne aap ko|mujhe|mere (?:hi )?number (?:par|pe)|apne number (?:par|pe))"
             + "(?: whatsapp (?:par|mein|pe)?)? ?(?:message|sms) "
             + "(?:karo|kar do|bhejo|likho|send karo|send kar do|send)(?:\\s+(.+))?$", "", "1"},
            // message karo khud ko BODY
            {"^(?:message|sms) (?:karo|kar do|bhejo|likho|send karo|send kar do|send) "
             + "(?:khud ko|apne aap ko|mujhe|mere (?:hi )?number (?:par|pe))(?:\\s+(.+))?$", "", "1"},
            // who ko whatsapp karo BODY / who ko BODY whatsapp karo
            {"^(.+?) ko whatsapp (?:karo|kar do)(?:\\s+(.+))?$", "1", "2"},
            {"^(.+?) ko (.+?) whatsapp (?:karo|kar do)$", "1", "2"},
            {"^whatsapp (?:karo|kar do) (.+?) ko(?:\\s+(.+))?$", "1", "2"},
            // who par/pe [whatsapp] message karo BODY
            // ("papa par message karo hi", "9876543210 par whatsapp message karo hi")
            {"^(.+?) (?:par|pe) (?:whatsapp (?:(?:par|mein|pe) )?)?(?:message|sms) "
             + "(?:karo|kar do|bhejo|likho|bhej do|send karo|send kar do|send)(?:\\s+(.+))?$", "1", "2"},
            // mujhe BODY bhejo / mujhe bhejo BODY (bina message shabd)
            {"^mujhe (.+?) (?:bhejo|bhej do)$", "", "1"},
            {"^mujhe (?:bhejo|bhej do) (.+)$", "", "1"},
        };
        // "message karo" saaf bola ho tabhi rakam message-text hai;
        // warna "500 paise bhejo" paisa bhejna hai, text nahi.
        boolean explicitMsg = has(s, "message karo", "message kar do", "message bhejo",
                "message likho", "message send", "sms karo", "sms bhejo",
                "sms likho", "sms send", "whatsapp karo", "whatsapp kar do");
        for (String[] pat : pats) {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile(pat[0]).matcher(s);
            if (!m.find()) continue;
            // bina who-group wala pattern khud-ko wala hi hai
            String who = pat[1].isEmpty()
                    ? (namedWho.isEmpty() ? "__self__" : namedWho)
                    : cleanWho(m.group(Integer.parseInt(pat[1])));
            String body = m.group(Integer.parseInt(pat[2])) == null ? ""
                    : m.group(Integer.parseInt(pat[2])).trim();
            body = cleanBody(body);
            // "hi papa ko message karo" / "good morning papa ko message karo":
            // shuru ki greeting hi asal text hai, woh gayab na ho.
            if (body.isEmpty()) {
                java.util.regex.Matcher gm2 = java.util.regex.Pattern.compile(
                    "^(good morning|good night|kaise ho|hi|hello|haay|hay|namaste|dhanyavaad)\\b")
                    .matcher(s);
                if (gm2.find()) body = gm2.group(1).matches("haay|hay") ? "hi" : gm2.group(1);
            }
            // "papa ko paise bhejo" / "mummy ko photo bhejo": ye cheezein
            // message-text nahi banti — UNKNOWN (dimag/fallback samjhega).
            // Lamba body ("paise bhej diye", "photo bhej di") asal text hai.
            if (body.matches("paise|paisa|photo|file|video|location|tasveer|document"))
                return r("UNKNOWN", s);
            // Rakam akeli body ho ("500", "500 paise", "500 rupaye",
            // "paanch sau rupaye") to paisa bhejna hai — "message karo"
            // saaf bola ho tabhi wohi rakam text bankar jayegi.
            if (!explicitMsg && isAmountBody(body)) return r("UNKNOWN", s);
            if (who.matches("khud|mujhe|usi|use|usko|mere|apne|apne aap|apna|"
                    + "mere number|apne number|main|me")
                    || (who.isEmpty() && self)) who = namedWho.isEmpty() ? "__self__" : namedWho;
            if (!namedWho.isEmpty() && (self || who.equals("__self__"))) who = namedWho;
            if (who.isEmpty() || who.split(" ").length > 7) continue;
            if (hasWord(who, "kholo", "chalao", "gana", "youtube", "video")) continue;
            String action = sms && !wa ? "SMS_TO" : "WHATSAPP_MESSAGE";
            // naam wala self-test: naam yaad rakhne ke liye label me nishan.
            // Compose-topic body ("mere nature ke bare me") literal text
            // nahi hai — dimag message banayega, label me nishan jayega.
            String label = (!namedWho.isEmpty() && who.equals(namedWho)) ? "selfname" : "";
            if (!composeTopic(body).isEmpty())
                label = label.isEmpty() ? "compose" : "compose+" + label;
            return r(action, who, body, label);
        }
        // "message karo" akela / naam aadha: brain sawal poochega
        if (has(s, "message karo", "message bhejo", "message likho",
                "sms karo", "sms bhejo", "message kar do",
                "whatsapp karo", "whatsapp kar do")) {
            if (self) return r(sms && !wa ? "SMS_TO" : "WHATSAPP_MESSAGE",
                    namedWho.isEmpty() ? "__self__" : namedWho, "",
                    namedWho.isEmpty() ? "" : "selfname");
            String who = cleanWho(s);
            if (!who.isEmpty() && who.split(" ").length <= 7
                    && !who.matches("hi|hello|haay|hay|namaste|hey")) {
                // "hi message karo papa ko": greeting hi text hai
                String greet = "";
                java.util.regex.Matcher gm3 = java.util.regex.Pattern.compile(
                    "^(good morning|good night|kaise ho|hi|hello|haay|hay|namaste|dhanyavaad)\\b")
                    .matcher(s);
                if (gm3.find()) greet = gm3.group(1).matches("haay|hay") ? "hi" : gm3.group(1);
                return r(sms && !wa ? "SMS_TO" : "WHATSAPP_MESSAGE", who, greet, "");
            }
            // "hi/haay message karo" — "hi" message ka text hai, naam nahi.
            // Brain pehle poochega kisko, phir wahi "hi" bhej dega.
            String greetBody = "";
            java.util.regex.Matcher gm = java.util.regex.Pattern
                    .compile("^(hi|hello|haay|hay|namaste)\\b.*").matcher(s);
            if (gm.find()) greetBody = gm.group(1).equals("haay") || gm.group(1).equals("hay")
                    ? "hi" : gm.group(1);
            return r("MESSAGE_ASK", sms && !wa ? "sms" : "whatsapp", greetBody, "");
        }
        return null;
    }
    /** Message ka asal text: kaam wale shabd text ka hissa nahi hain.
     *  "hi message" -> "hi", "kal aaunga message karo" -> "kal aaunga".
     *  Sirf kinare (shuru/aakhir) ke kaam-shabd hat-te hain, beech ki
     *  asal baat jaisi hai waisi rehti hai. */
    static String cleanBody(String body) {
        if (body == null) return "";
        List<String> toks = new ArrayList<>(Arrays.asList(
                body.trim().replaceAll("^[\"']|[\"']$", "").split("\\s+")));
        toks.removeIf(x -> x.isEmpty());
        // "ki kal aaunga" ka "ki" jodne wala shabd hai, text nahi
        if (!toks.isEmpty() && toks.get(0).equalsIgnoreCase("ki")) toks.remove(0);
        // Shuru ka kaam-phrase: "message karo hi" / "bhejo hi" -> "hi".
        // Beech/aakhir ki asal baat ("call karo", "paise bhejo") text hai,
        // use kaam-shabd samajh kar kabhi na kaato.
        while (toks.size() > 1) {
            String a = toks.get(0).toLowerCase(Locale.ROOT);
            String b = toks.get(1).toLowerCase(Locale.ROOT);
            if (a.matches("message|massage|sms|whatsapp")
                    && b.matches("karo|kar|bhejo|bhej|likho|likh|send")) {
                toks.remove(0); toks.remove(0);
                if (!toks.isEmpty() && toks.get(0).equalsIgnoreCase("do")) toks.remove(0);
            } else if (a.matches("bhejo|bhej|send") && b.matches("do|kar")) {
                // "bhej do" / "send kar do" akela jawab body nahi hai:
                // "do" bach kar message-text kabhi na bane
                toks.remove(0); toks.remove(0);
                if (!toks.isEmpty() && toks.get(0).equalsIgnoreCase("do")) toks.remove(0);
            } else if (a.matches("message|massage|sms|whatsapp|bhejo|bhej|send|likho|likh")) {
                toks.remove(0);
            } else break;
        }
        // Aakhir ka kaam-phrase: "kal aaunga message karo" -> "kal aaunga",
        // "hi message" -> "hi", "namaste bhejo" -> "namaste".
        // Akela "karo/bhejo" aakhir me text ho sakta hai ("call karo",
        // "paise bhejo") — woh kabhi nahi katega.
        while (toks.size() > 1) {
            String last = toks.get(toks.size() - 1).toLowerCase(Locale.ROOT);
            String prev = toks.get(toks.size() - 2).toLowerCase(Locale.ROOT);
            if (last.matches("karo|bhejo|bhej|likho|likh|send")
                    && prev.matches("message|massage|sms")) {
                toks.remove(toks.size() - 1); toks.remove(toks.size() - 1);
            } else if (last.matches("message|massage|sms")) {
                toks.remove(toks.size() - 1);
            } else if (toks.size() == 2 && last.matches("bhejo|bhej|send")
                    && prev.matches("hi|hello|haay|hay|namaste|dhanyavaad")) {
                toks.remove(toks.size() - 1);
            } else break;
        }
        return String.join(" ", toks).trim();
    }

    private static String cleanWho(String who) {
        if (who == null) return "";
        String w = " " + who + " ";
        for (String d : new String[]{"whatsapp", "telegram", "facebook",
                "instagram", "youtube", "message", "sms", "karo", "kar",
                "bhejo", "bhej", "likho", "ko", "par", "mein", "pe", "kholo",
                "open", "aur", "phir", "uske", "baad", "please", "boss",
                "zara", "jara", "naam", "hai",
                "number", "hi", "hello", "haay", "hay", "namaste", "hey",
                "haan", "ha", "ji", "ok", "okay",
                "dhanyavaad", "shukriya", "kaise", "ho", "good", "morning", "night"})
            w = w.replace(" " + d + " ", " ");
        return w.replaceAll("\\s+", " ").trim();
    }

    // Personal/romantic baat assistant ki taraf ho to pehchano.
    // "propose kaise karun" salah wala sawal hai, mana wala nahi —
    // woh dimag ke paas jayega (UNKNOWN), search phir bhi nahi.
    static boolean isPersonalRomantic(String s) {
        // Gaane ka naam romantic lage tab bhi gaana hi hai:
        // "maan meri jaan chalao" / "tum hi ho lagao" (v7.11).
        if (has(s, "chalao", "lagao", "bajao", "sunao", "play")
                && !SongPicker.matchKnownSong(s).isEmpty())
            return false;
        boolean aboutMe = hasWord(s, "tum", "tumne", "tumhara", "tumhari",
                "tumhe", "aap", "aapne", "aapka", "aapki", "you", "your");
        boolean toMe = hasWord(s, "mujhe", "mujhse", "mere", "meri", "mera",
                "me", "saath", "sath");
        if (hasWord(s, "sex", "सेक्स") && (aboutMe || toMe)) return true;
        // "purpose" propose ka galat suna roop hai (v7.6 screenshot)
        if (hasWord(s, "propose", "purpose", "proposed")
                && (aboutMe || toMe || has(s, "kisi ko", "kabhi")))
            return true;
        if (hasWord(s, "boyfriend", "girlfriend")
                && (aboutMe || has(s, "meri ban", "mera ban", "ban jao",
                        "ban ja", "banna", "bani")))
            return true;
        if (hasWord(s, "shaadi", "shadi", "marry", "marriage")
                && (aboutMe || has(s, "mujhse", "mere saath", "mere sath")))
            return true;
        if (hasWord(s, "pyaar", "pyar", "mohabbat", "love")
                && (aboutMe || toMe)
                && has(s, "karti", "karte", "karta", "hai", "ho",
                        "karo", "kar do", "you"))
            return true;
        if (hasWord(s, "kiss", "kissed", "hug", "hugged", "baahon", "bahon")
                && (aboutMe || toMe || has(s, "karo", "kar do", "de do")))
            return true;
        // "lag ja gale chalao" gana hai, romantic nahi (v7.8)
        if (has(s, "gale lagao", "gale laga lo", "gale lag ja", "gale lipat")
                && !has(s, "chalao", "gana", "song", "lag ja gale"))
            return true;
        if (has(s, "date par", "date pe")
                && (aboutMe || toMe || has(s, "chalo", "chalogi", "chalegi",
                        "chalna", "jao", "jayegi")))
            return true;
        if (has(s, "hot lag", "sexy lag", "bahut hot", "kitni hot")
                && (aboutMe || toMe)) return true;
        if (hasWord(s, "sundar", "pyari", "khoobsurat", "beautiful")
                && aboutMe) return true;
        if (has(s, "meri jaan", "mera jaan", "jaan ban", "dil churaya",
                "dil chura", "ishq hai tumse", "mohabbat hai tumse"))
            return true;
        return false;
    }

    private static final java.util.concurrent.atomic.AtomicInteger
            ROMANTIC_TURN = new java.util.concurrent.atomic.AtomicInteger();
    private static final String[] ROMANTIC_REFUSALS = {
        "Are Boss, pagal ho gaye ho kya? Main to ek smart assistant "
            + "hoon, ye sab kahan mere saath. Kuch kaam ki baat karein?",
        "Uff Boss, sharma gayi main. Main ek AI assistant hoon, "
            + "dil wala kaam mere bas ka nahi. Gana laga dun?",
        "Boss, aisi baatein sunkar mera dil — matlab mera processor — "
            + "tez dhadakne lagta hai. Personal baatein mere saath "
            + "nahi hoti, kuch aur boliye na.",
        "Are wah Boss, seedha dil par waar? Main Siri hoon, aapki "
            + "dost jaisi assistant — romance wala department band hai. "
            + "Kaam bataiye, turant kar dungi.",
        "Boss, ye sawal sunkar main blush kar gayi. Sach ye hai ki "
            + "main ek AI hoon, aisi personal baatein mere saath nahi "
            + "hoti. Kuch mazedaar karte hain?",
        "Hayee Boss, itni romantic baat? Meri duniya to aapke kaam "
            + "karne tak hai. Wahi pyaar se kar dungi, ye wala nahi.",
        "Boss, aap bhi na! Main assistant hoon, dil ka raasta mere "
            + "map me hai hi nahi. Boliye, kya kaam karun aapke liye?",
        "Sharma diya Boss aapne. Personal/romantic baatein mere saath "
            + "nahi hoti, main ek AI assistant hoon. Ek achha sa gana "
            + "laga dun mood ke liye?",
    };
    /** Har baar alag romantic andaaz me mana (v7.6). */
    static String romanticRefusal() {
        int i = Math.floorMod(ROMANTIC_TURN.getAndIncrement(),
                ROMANTIC_REFUSALS.length);
        return ROMANTIC_REFUSALS[i];
    }

    /** "subscribe karo aur shorts par like" — dusra kaam gayab
     *  na ho, arg2 me saath jayega (v7.9 screenshot). */
    static boolean shortsLikeWanted(String s) {
        return hasWord(s, "shorts", "short") && hasWord(s, "like");
    }
    /** Dusra kaam: shorts like/dislike, like wapas (v7.14). */
    static String shortsSecondAction(String s) {
        if (hasWord(s, "shorts", "short") && hasWord(s, "dislike"))
            return "shorts_dislike";
        if (shortsLikeWanted(s)) return "shorts_like";
        if (hasWord(s, "like") && has(s, "wapas le", "wapas lo",
                "hatao", "hata do", "remove"))
            return "like_undo";
        return "";
    }
    /** Location label (v7.14): exact jagah pakki ho tabhi
     *  locality/sheher, warna seedha state — galat chhoti jagah
     *  kabhi nahi. accuracy metre me hai. */
    public static String locationLabel(String locality, String city,
                                       String state, float accuracy) {
        String loc = locality == null ? "" : locality.trim();
        String c = city == null ? "" : city.trim();
        String st = state == null ? "" : state.trim();
        if (accuracy > 0 && accuracy <= 300) {
            if (!loc.isEmpty()) return loc;
            if (!c.isEmpty()) return c;
        }
        if (!st.isEmpty()) return st;
        if (!c.isEmpty()) return c;
        return loc;
    }
    private static final java.util.concurrent.atomic.AtomicInteger
            NOT_UNDERSTOOD_TURN =
            new java.util.concurrent.atomic.AtomicInteger();
    private static final String[] NOT_UNDERSTOOD = {
        "Phir se boliye Boss?",
    };
    /** Kaam samajh na aaye to seedha yahi, har baar thoda alag.
     *  "YouTube kholo, gana kholo" jaise sujhaav kabhi nahi. */
    public static String notUnderstood() {
        int i = Math.floorMod(NOT_UNDERSTOOD_TURN.getAndIncrement(),
                NOT_UNDERSTOOD.length);
        return NOT_UNDERSTOOD[i];
    }
    /** Pareshan/gali/tease: gussa mood sirf tabhi (v7.14). */
    public static boolean isAnnoyingText(String raw) {
        if (raw == null) return false;
        String s = normalize(raw);
        return hasWord(s, "pagal", "bewakoof", "gadha", "ullu",
                "bakwas", "faltu", "bekaar", "nikammi", "nalayak",
                "chup", "pareshan")
                || has(s, "pareshan karo", "pareshan kar rahe",
                        "dimag kharab", "gussa dila");
    }

    public static Result parse(String raw) {
        if (raw == null || raw.trim().isEmpty()) return r("UNKNOWN");
        // Sirf emoji/nishan (v7.10 screenshot): "😂" par hasane
        // wala video chal gaya tha. Akshar/ank hi nahi hai to
        // koi command/video nahi — saaf poochho kya karna hai.
        if (!raw.matches(".*[\\p{L}\\p{N}].*"))
            return r("CHAT", "Boss, sirf emoji mila — kya karna "
                    + "hai, boliye? Gana, video, ya kuch aur?");
        String s = stripWake(normalize(raw));
        s = s.replaceAll("\\b(gaane|gaana)\\b", "gana");
        if (s.isEmpty()) return r("GREETING"); // sirf "Hey Siri" bola

        // ---- apni profile (v7.14 screenshot): "instagram par
        //      meri profile open karo" par naam poochha tha;
        //      "search mat karo mera profile open karo" par chhod
        //      diya tha. Meri/mera/apni profile = khud ki profile,
        //      naam/search kabhi nahi. Sirf "open karo profile"
        //      bhi apni hi profile hai.
        // Owner ID seedha (v7.28): mana/galat handle kabhi nahi.
        if (has(s, "owner ki id", "malik ki id", "sumit yadav ki id",
                "sumit ki id", "unki id do", "unki id bhejo",
                "owner ka instagram", "sumit yadav ka instagram")
                && !has(s, "message", "call"))
            return r("OWNER_ID",
                    "https://www.instagram.com/sumyadav477");
        if (s.equals("profile"))
            return r("INSTAGRAM_PROFILE", "__own__", "own", "");
        if (hasWord(s, "profile")
                // v7.48: dusra kaam saath ho ("meri profile ki
                // 1 reel story par lagao") to sirf profile kholkar
                // "ho gaya" nahi — poora compound aage chalega.
                && !hasWord(s, "story", "reel", "reels", "like",
                        "comment", "share", "note", "status")
                && !has(s, "owner", "malik", "sumit yadav")
                && (hasWord(s, "meri", "mera", "mere", "apni",
                        "apna", "my")
                    || s.matches("(search mat karo )?"
                            + "(open karo profile|profile open karo|"
                            + "profile kholo|kholo profile)"))) {
            String app = hasWord(s, "facebook")
                    && !hasWord(s, "instagram") ? "facebook"
                    : "instagram";
            return r(app.equals("facebook")
                    ? "FACEBOOK_PROFILE" : "INSTAGRAM_PROFILE",
                    "__own__", "own", "");
        }
        // Sirf "वापस" (v7.14): YouTube search kabhi nahi, back hai.
        if (s.equals("wapas") || s.equals("back"))
            return r("BACK");

        // ---- schedule task (v7.15): "5 minute baad inko aisa
        // message bhejna", "1 hafte baad ...", "kal 9 baje ..."
        // Samay par khud karegi, 1 mahine tak.
        {
            Result sched = scheduleCommand(s);
            if (sched != null) return sched;
        }
        // ---- Instagram note (v7.15 screenshot): "note me emoji
        // lagao" samajh nahi aaya tha. Note = Instagram note.
        if (hasWord(s, "note")
                && has(s, "emoji", "lagao", "dalo", "likho",
                        "banao", "set karo", "laga do")
                && !has(s, "note karo", "note kar lo", "notes")) {
            String emoji = extractEmoji(raw);
            String text = emoji;
            if (text.isEmpty()) {
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("note (?:mein|me|par) (.+?) "
                                + "(?:lagao|dalo|likho|laga do)$")
                        .matcher(s);
                if (m.find() && !m.group(1).contains("emoji"))
                    text = m.group(1).trim();
            }
            if (text.isEmpty()) text = "\u2764\uFE0F";
            return r("INSTAGRAM_NOTE", text);
        }
        // ---- reel story par (v7.15 screenshot): "meri reel
        // story par lagao" par naam poochha, "stry lagao" search
        // ho gaya. Naam/search kabhi nahi, apni reel story me.
        if (hasWord(s, "story")
                && has(s, "lagao", "dalo", "laga do", "dal do",
                        "lagana", "dalna", "share karo", "share karna",
                        "add karo", "lagani", "dalni")
                && (hasWord(s, "reel", "reels", "meri", "mera",
                            "apni")
                    || s.matches("(meri )?(reel )?story "
                            + "(par |pe |mein |me )?"
                            + "(lagao|dalo|laga do|dal do)")))
            return r("REEL_TO_STORY");

        // ---- DND: "disturb mat karo" mana nahi, DND lagana hai (v7.13)
        if (has(s, "do not disturb", "disturb mat karo",
                "disturb mat karna", "mujhe disturb mat")
                && !has(s, "band karo", "off karo", "hatao"))
            return r("RINGER", "dnd");
        // ---- 1) Negation: "torch mat chalao" kabhi execute na ho ----
        if (hasWord(s, "mat")
                || java.util.regex.Pattern.compile(
                    "\\b(nahi|na)\\s+(karo|karna|karni|chalao|chalana|kholo|kholna|lagao|lagana|bhejo|bajao|sunao|sunna|batao|kar)\\b"
                    + "|\\b(call|gana|song|video|message|alarm|timer|torch|app)\\b.*\\bnahi\\s+(karni|karna|chalana|kholna|lagana|sunna|bhejna)\\b")
                    .matcher(s).find()
                || s.equals("nahi") || s.equals("na") || s.equals("no"))
            return r("CHAT", "Theek hai Boss, nahi karungi. Aur kuch karun?");

        // ---- repeat ----
        if (has(s, "phir se karo", "phir se kar do", "dobara karo", "dobara kar do",
                "repeat karo", "wahi karo", "ek baar phir", "phir karo",
                "phir se bolo", "phir se bol do", "dobara bolo"))
            return r("REPEAT");

        // ---- SSML awaaz (v7.17): "ssml on karo" — awaaz me
        //      thahraav/andaaz. Band bhi yahi se.
        if (hasWord(s, "ssml"))
            return r("SSML_TOGGLE",
                    has(s, "band", "off", "hatao") ? "off" : "on");

        // ---- video editor (v7.17 video): editor kholo, export
        //      setting (360p/720p/1080p) chuno, effect lagao —
        //      screen dekhkar step-by-step hoga. Search/sawal
        //      yahan kabhi nahi fasega.
        {
            Result ve = videoEditCommand(s, raw);
            if (ve != null) return ve;
        }

        // ---- personal/romantic sawal (v7.5/v7.6 screenshot):
        //      "kya tumne sex kiya hai" aur "tumne kabhi kisi ko
        //      purpose kiya hai" par YouTube search ho gaya tha —
        //      pagalpan. Romantic andaaz me sharma kar mana karo,
        //      har baar alag jawab, search kabhi nahi.
        if (isPersonalRomantic(s)) return r("CHAT", romanticRefusal());
        // ---- sawal ko command na samjho: "kya tum gana chala sakti
        //      ho" par gana khud na chale, dimag jawab de ----
        if (has(s, "tum kya kar sakti", "aap kya kar sakti",
                "kya kya kar sakti", "tumse kya kya"))
            return r("HELP");
        if (isCapabilityQuestion(s)) return r("UNKNOWN", raw.trim());

        // ---- @handle subscribe (v7.3): "YouTube me @SMSumit06 ko
        //      subscribe karo" — handle jaisa likha hai waisa hi
        //      (case samet) rakho, naam/search me kabhi na badle.
        //      Seedha youtube.com/@SMSumit06 khulega. ----
        if (hasWord(s, "subscribe")
                && !hasWord(s, "instagram", "telegram", "facebook")) {
            String handle = youtubeHandle(raw);
            if (!handle.isEmpty())
                return r("YOUTUBE_SUBSCRIBE", handle,
                        shortsSecondAction(s), "");
        }
        // v7.5 exact: "YouTube me @SMSumit06 Ko unsubscribe karo"
        // par search ho gaya tha — handle seedha channel khulega,
        // Subscribed dabakar Unsubscribe confirm hoga, search nahi.
        if (hasWord(s, "unsubscribe")) {
            String handle = youtubeHandle(raw);
            if (!handle.isEmpty())
                return r("YOUTUBE_UNSUBSCRIBE", handle,
                        shortsSecondAction(s), "");
        }


        // ---- Chrome incognito (v7.11 screenshot): "chrome me
        //      incognito mood me bhajan lagao" par YouTube par
        //      'chrome incognito mood bhajan songs' search ho gaya
        //      tha. Mood = mode hai. Matlab: Chrome kholkar
        //      incognito tab me bhajan chalao — poora jumla search
        //      query me kabhi nahi, sirf asal query (bhajan) jayegi.
        //      Ye har gana/search/open wale raaste se pehle hai. ----
        if (hasWord(s, "incognito")
                || (hasWord(s, "private") && hasWord(s, "tab"))) {
            boolean playVerb = has(s, "lagao", "chalao", "bajao",
                    "sunao", "play");
            boolean play = playVerb || has(s, "gana", "song", "songs",
                    "music", "video", "bhajan", "aarti", "mantra",
                    "chalisa");
            String q = cleanQuery(s, "chrome", "browser", "incognito",
                    "mood", "mode", "tab", "private", "gupt",
                    "youtube", "video", "videos", "gana", "music",
                    "search", "karke", "karkar", "on", "jaakar",
                    "jakar", "dhundh", "khoj");
            // Sirf "search karo" bola hai, chalana nahi bola —
            // search hi hoga, khud play nahi karungi.
            if (!playVerb && has(s, "search", "dhundho", "khojo")) {
                if (q.isEmpty() || isVagueQuery(q))
                    return r("CHROME_INCOGNITO", "", "open", "");
                return r("CHROME_INCOGNITO",
                        has(s, "gana", "song", "bhajan")
                                ? smartSongQuery(q) : q,
                        "search", "");
            }
            if (play) {
                // Mashhoor gaana pehle: "tum hi ho" ke shabd filler
                // samajhkar query khali na ho jaye (v7.11).
                String knownFirst = SongPicker.matchKnownSong(s);
                if (!knownFirst.isEmpty()
                        && !has(s, "bhajan", "aarti", "mantra"))
                    return r("CHROME_INCOGNITO",
                            knownFirst.toLowerCase(Locale.ROOT)
                                    + " song", "play", "");
                // Comedy/news video hai, gana nahi — "songs" mat jodo.
                if (hasWord(s, "video", "videos")
                        && !has(s, "gana", "song", "songs", "music",
                                "bhajan", "aarti")
                        && !q.isEmpty() && !isVagueQuery(q))
                    return r("CHROME_INCOGNITO", q + " video",
                            "play", "");
                if (isVagueQuery(q))
                    return r("CHROME_INCOGNITO", "", "play", "");
                // Khaas naam ho to wahi, type ho to smart query —
                // "chrome/incognito/mood" kabhi query me nahi.
                String known = SongPicker.matchKnownSong(s);
                if (!known.isEmpty())
                    return r("CHROME_INCOGNITO",
                            known.toLowerCase(Locale.ROOT) + " song",
                            "play", "");
                return r("CHROME_INCOGNITO", smartSongQuery(q),
                        "play", "");
            }
            if (has(s, "search", "dhundho", "khojo", "likho")) {
                if (q.isEmpty() || isVagueQuery(q))
                    return r("CHROME_INCOGNITO", "", "open", "");
                return r("CHROME_INCOGNITO", q, "search", "");
            }
            // Sirf incognito kholna hai, ya koi site/query saath hai.
            if (q.isEmpty() || isVagueQuery(q))
                return r("CHROME_INCOGNITO", "", "open", "");
            return r("CHROME_INCOGNITO", q, "search", "");
        }

        // ---- app ke ANDAR ka kaam (v4.7): "Telegram open karo aur
        //      G18 ka channel open karo" par sirf Telegram khulkar ruk
        //      jata tha — compound wala hissa pehla kaam jeeta deta tha.
        //      Ye command poora ek kaam hai, pehle yahi samjho. ----
        {
            Result inner = appInnerCommand(s);
            if (inner != null) return inner;
        }

        // ---- compound: "aur / phir / uske baad" se jude do kaam hon to
        //      pehle bola gaya kaam jeete, dusra uske naam/query/body me
        //      kabhi na ghuse ("torch chalao aur papa ko call karo" par
        //      contact "torch aur papa" nahi; "volume badhao aur gana
        //      chalao" par gana "volume badhao" nahi). App ke andar ka
        //      kaam (youtube kholo aur gana/search/message/subscribe)
        //      compound nahi hai — woh aage wala section sambhalega. ----
        {
            int sep = -1, sepLen = 0;
            for (String[] sp : new String[][]{{" aur ", "5"}, {" and ", "5"}, {" phir ", "6"},
                    {" uske baad ", "11"}}) {
                int i = s.indexOf(sp[0]);
                if (i > 0 && (sep < 0 || i < sep)) { sep = i; sepLen = Integer.parseInt(sp[1]); }
            }
            if (sep > 0) {
                String left = s.substring(0, sep), right = s.substring(sep + sepLen);
                if (!right.startsWith("se ")) { // "phir se" compound nahi
                    Result lp = parse(left), rp = parse(right);
                    java.util.Set<String> ok = new java.util.HashSet<>(Arrays.asList(
                            "OPEN_APP", "OPEN_APP_BY_NAME", "TORCH", "VOLUME", "BRIGHTNESS",
                            "CAMERA", "PHOTO_CAPTURE", "ALARM", "TIMER", "CALL_NAME",
                            "CALL_NUMBER", "WHATSAPP_CALL", "WHATSAPP_MESSAGE", "SMS_TO",
                            "SONG_ASK", "YOUTUBE_SEARCH", "OFFLINE_SONG", "CALL_ASK", "ALARM_ASK",
                            "TIMER_ASK", "STOP_CONTEXT", "MEDIA_CONTROL", "LOCK", "HOME",
                            "BACK", "SCREENSHOT", "SETTINGS_SHORTCUT", "END_CALL",
                            "SUBSCRIBE_ASK", "YOUTUBE_SUBSCRIBE", "SPOTIFY_SEARCH",
                            "SPOTIFY_ASK", "PLAYSTORE_SEARCH", "PLAYSTORE_ASK",
                            "MAPS_SEARCH", "MAPS_ASK", "TIME", "DATE", "BATTERY",
                            "STORAGE", "WEATHER", "JOKE", "SHAYARI", "RINGER", "SPEAKER",
                            "MESSAGE_ASK", "REMINDER", "REMINDER_ASK", "SEARCH_ASK",
                            "SCREEN_ACTION", "INSTAGRAM_PROFILE",
                            "STATUS_POST", "SCREEN_AGENT", "CLICK_TEXT",
                            "FACEBOOK_PROFILE", "YOUTUBE_UNSUBSCRIBE", "YOUTUBE_CHANNEL",
                            "CALL_LOG", "CLOSE_ALL"));
                    boolean appInner = (lp.action.equals("OPEN_APP")
                            || lp.action.equals("OPEN_APP_BY_NAME"))
                            && (has(right, "message", "gana", "song", "video", "subscribe")
                                // v6.3: "whatsapp open karo aur papa ko batao
                                // do ki ..." — dusra hissa message hai, sirf
                                // app kholkar rukna nahi hai.
                                || rp.action.equals("WHATSAPP_MESSAGE")
                                || rp.action.equals("SMS_TO")
                                || rp.action.equals("APP_MESSAGE"));
                    // "whatsapp kholo aur papa ko call karo": call hi
                    // asal kaam hai, sirf app kholna nahi.
                    if (lp.action.equals("OPEN_APP")
                            && (rp.action.equals("CALL_NAME")
                                || rp.action.equals("WHATSAPP_CALL")
                                || rp.action.equals("CALL_NUMBER")))
                        return rp;
                    // "open whatsapp and message papa hi": message hi
                    // asal kaam hai, sirf app kholkar rukna nahi.
                    if (lp.action.equals("OPEN_APP")
                            && (rp.action.equals("WHATSAPP_MESSAGE")
                                || rp.action.equals("SMS_TO")
                                || rp.action.equals("APP_MESSAGE"))
                            && !rp.arg.isEmpty())
                        return rp;
                    if (ok.contains(lp.action) && ok.contains(rp.action)
                            && !has(right, "usme", "isme", "search") && !appInner)
                        return lp;
                }
            }
        }

        // "reel band karo / video roko" jo chal raha hai wahi band
        if (hasWord(s, "reel", "reels", "video", "shorts")
                && has(s, "band karo", "band kar do", "roko",
                        "rok do", "stop karo", "pause karo"))
            return r("STOP_CONTEXT");
        if (s.equals("stop") || s.equals("bas karo")
                || s.equals("ruk jao") || s.equals("ruko")
                || s.equals("bas itna hi") || s.equals("bas itna")
                || s.equals("app band karo") || s.equals("band kar do app"))
            return r("STOP_CONTEXT");
        // ---- chup karo = jo chal raha hai woh band ----
        if ((has(s, "chup karo", "chup ho jao", "chup raho", "chup ho",
                "bilkul chup") || s.equals("chup"))
                && !hasWord(s, "volume", "awaaz"))
            return r("STOP_CONTEXT");

        // ---- 2) Band wale khaas kaam (generic band/app-open se pehle) ----
        if (has(s, "call band", "call kato", "call kaat", "call cut", "phone kato",
                "phone kaat", "call disconnect", "call kaato", "phone kaato",
                "call kaat do", "phone kaat do")
                || (hasWord(s, "call", "phone")
                    && hasWord(s, "kato", "kaat", "kaato")))
            return r("END_CALL");
        // "call history kholo" par "history" ko call kabhi nahi (v7.7)
        if (has(s, "call history", "missed call", "last call", "recent call",
                "call log", "aakhri call", "akhri call"))
            return r("CALL_LOG");
        if (hasWord(s, "alarm") && has(s, "band", "delete", "cancel", "hatao", "hata"))
            return r("ALARM_CANCEL");
        if (hasWord(s, "timer") && has(s, "band", "delete", "cancel", "hatao", "hata"))
            return r("TIMER_CANCEL");
        if ((hasWord(s, "reminder") || has(s, "yaad dilana"))
                && has(s, "band", "delete", "cancel", "hatao", "hata"))
            return r("REMINDER_CANCEL");
        // silent/vibrate/dnd band = normal ringer (silent ON nahi!)
        if (hasWord(s, "silent", "vibrate", "dnd")
                && has(s, "band", "off", "hatao", "hata"))
            return r("RINGER", "normal");
        if (hasWord(s, "silent", "vibrate") && has(s, "hai kya", "kya hai", "on hai"))
            return r("RINGER", "info");
        if (hasWord(s, "dnd")) return r("RINGER", "dnd");
        if (hasWord(s, "silent")) return r("RINGER", "silent");
        if (hasWord(s, "vibrate")) return r("RINGER", "vibrate");
        if (has(s, "normal mode", "ring mode", "ringer normal")) return r("RINGER", "normal");

        // ---- settings shortcuts: wifi/bluetooth band bhi yahi (Main handle karega).
        //      Sawaal ("wifi kya hai", "wifi band hai kya") screen na
        //      khole; wifi band/on ka arg alag, taaki jawab saaf mile. ----
        if (hasWord(s, "wifi", "bluetooth", "hotspot")
                && isDefinitionalQuestion(s)
                && !hasWord(s, "password"))
            return r("UNKNOWN", raw.trim());
        if (has(s, "data on", "data band", "data chalao", "internet on",
                "internet band"))
            return r("SETTINGS_SHORTCUT", "data");
        if (hasWord(s, "wifi")) {
            if (has(s, "band", "off", "bujhao")) return r("SETTINGS_SHORTCUT", "wifi_off");
            if (has(s, "chalao", "chalu", "on", "start")) return r("SETTINGS_SHORTCUT", "wifi_on");
            return r("SETTINGS_SHORTCUT", "wifi");
        }
        if (hasWord(s, "bluetooth")) return r("SETTINGS_SHORTCUT", "bluetooth");
        if (hasWord(s, "hotspot")) return r("SETTINGS_SHORTCUT", "hotspot");
        if (has(s, "airplane", "flight mode")) return r("SETTINGS_SHORTCUT", "airplane");
        if (has(s, "dark mode", "display settings", "display setting")) return r("SETTINGS_SHORTCUT", "display");
        if (has(s, "battery saver")) return r("SETTINGS_SHORTCUT", "battery_saver");
        if (has(s, "mobile data", "data settings", "data setting")) return r("SETTINGS_SHORTCUT", "data");

        // ---- 11) wake word / voice settings (generic open/volume se pehle) ----
        if (has(s, "wake word", "hey siri wala", "hey shri wala") || hasWord(s, "wake"))
            return r("WAKE_TOGGLE", has(s, "band", "off") ? "off" : "on");
        if (has(s, "awaaz settings", "awaaz setting", "voice settings", "voice setting",
                "awaaz badlo", "voice badlo", "awaaz change", "voice change")
                || ((hasWord(s, "awaaz") || hasWord(s, "voice"))
                    && has(s, "kholo", "open", "badlo", "settings", "setting", "panel"))
                || has(s, "dheere bolo", "tez bolo", "zor se bolo", "hindi me bolo",
                        "english me bolo", "hindi mein bolo",
                        "english mein bolo", "language badlo",
                        "bhasha badlo"))
            return r("VOICE_PANEL");

        // ---- 11) mausam: "Delhi ka mausam" -> WEATHER(delhi), "mausam kholo" -> WEATHER ----
        if ((hasWord(s, "mausam", "weather", "baarish", "barish", "rain",
                        "temperature")
                || has(s, "baarish hogi", "barish hogi"))
                && !has(s, "search", "chrome", "google")
                && !(hasWord(s, "youtube")
                        && has(s, "chalao", "play", "search"))) {
            String city = strip(s, "mausam", "weather", "kaisa", "kaisi", "hai", "hain",
                    "batao", "kholo", "dikhao", "aaj", "kal", "abhi", "ka", "ki", "ke",
                    "mein", "me", "par", "kya", "how", "is", "the", "what", "in", "of",
                    "today", "baarish", "barish", "rain", "hogi", "hoga", "will",
                    "temperature", "kitna", "kitni", "degree",
                    "rahega", "rahegi", "hoga", "hogi", "chalega",
                    "कैसा", "कैसी", "है", "हैं", "बताओ", "आज", "कल",
                    "का", "की", "के", "में", "मे", "पर", "क्या",
                    "मौसम", "बारिश", "होगी", "होगा");
            if (city.equals("kaisa") || city.equals("hai")) city = "";
            return r("WEATHER", city);
        }

        // ---- 6) torch sawal execute na ho ----
        if (hasWord(s, "torch", "flashlight", "flash")
                && has(s, "hai kya", "on hai", "chalu hai", "jal rahi", "jal raha", "kya hai"))
            return r("TORCH_INFO");

        // ---- 2) app/gana band -> STOP_CONTEXT (search 'band' kabhi nahi) ----
        if (has(s, "screen band", "phone lock", "lock karo")) return r("LOCK");
        if (hasWord(s, "band", "close") || has(s, "off karo")) {
            if (has(s, "sab app", "saare app", "sare app", "all apps",
                    "sab band", "saare band", "band karo sab",
                    "sab kuch band"))
                return r("CLOSE_ALL");
            if (has(s, "music band", "gana band", "video band", "song band", "chal raha band"))
                return r("STOP_CONTEXT");
            for (String alias : APPS.keySet())
                if (hasWord(s, alias)) return r("STOP_CONTEXT", alias, "", APPS.get(alias)[1]);
            if (s.equals("band karo") || s.equals("band kar do") || s.equals("off karo")
                    || s.equals("band"))
                return r("STOP_CONTEXT");
            // torch band / volume band aage device section me
        }

        // mute/unmute akela bhi volume hi hai (v7.7)
        if (hasWord(s, "unmute")) return r("VOLUME", "unmute");
        if (hasWord(s, "mute") && !has(s, "call", "mic"))
            return r("VOLUME", "mute");

        // ---- 10) media control ----
        if (has(s, "agla gana", "agla song", "agla video", "next song", "next gana",
                "next track", "next video") || s.equals("agla") || s.equals("next"))
            return r("MEDIA_CONTROL", "next");
        if (has(s, "pichla gana", "pichla song", "pichla video", "previous song",
                "previous gana", "previous track") || s.equals("pichla") || s.equals("previous"))
            return r("MEDIA_CONTROL", "previous");
        if (hasWord(s, "pause") || has(s, "gana roko", "song roko", "music roko",
                "video roko", "gana rok do", "stop the music", "stop music",
                "music stop", "gana stop", "song stop", "video stop",
                "stop the song", "stop the video"))
            return r("MEDIA_CONTROL", "pause");
        if (hasWord(s, "resume")) return r("MEDIA_CONTROL", "play");

        // ---- 10) reminder: "kal subah 7 baje yaad dilana dawai leni hai" ----
        if (hasWord(s, "reminder") || has(s, "yaad dilana", "yaad dilao",
                "yaad dila do", "yaad dila dena")) {
            String task = strip(s, "reminder", "yaad", "dilana", "dilao", "kal", "parson",
                    "subah", "shaam", "raat", "dopahar", "baje", "lagao", "karo", "kar",
                    "mujhe", "baad", "minute", "ghanta", "ghante", "second");
            task = hindiNumbersReplace(task).replaceAll("\\b\\d+\\b", " ")
                    .replaceAll("\\s+", " ").trim();
            if (task.endsWith(" hai")) task = task.substring(0, task.length() - 4).trim();
            if (has(s, "baad")) {
                int sec = parseTimerSeconds(s);
                if (sec > 0) return r("REMINDER", "baad:" + sec, "", task);
            }
            int[] t = parseAlarmTime(s);
            if (t != null)
                return r("REMINDER", String.valueOf(t[0]), String.valueOf(t[1]), task);
            return r("REMINDER_ASK", task);
        }

        // ---- 10) assistant rename: "tumhara naam Jarvis kar do" ----
        if (has(s, "tumhara naam", "apna naam", "assistant ka naam", "tumhe")
                && has(s, "kar do", "rakho", "badlo", "badal", "kar lo", "bulao", "bulaunga", "bulaungi")
                && !has(s, "kya")) {
            String[] toks = s.split(" ");
            String newName = "";
            for (int i = 0; i < toks.length; i++) {
                if (toks[i].equals("naam") && i + 1 < toks.length) {
                    String cand = toks[i + 1];
                    if (cand.equals("badal") && i + 3 < toks.length) cand = toks[i + 3];
                    else if (cand.equals("badal") && i + 2 < toks.length) cand = toks[i + 2];
                    if (!cand.matches("kar|rakho|badlo|kya|hai")) newName = cand;
                    break;
                }
                if (toks[i].equals("tumhe") && i + 1 < toks.length) newName = toks[i + 1];
            }
            if (!newName.isEmpty()) return r("ASSISTANT_RENAME", cap1(newName));
        }

        // ---- 4) naam: sirf saaf pattern; "yaad rakho mera birthday" NAME_SET nahi ----
        if (has(s, "mera naam kya", "mera naam batao")) return r("NAME_QUERY");
        if (has(s, "mera naam") && !has(s, "message karo", "message bhejo", "bhejo")) {
            String[] toks = s.split(" ");
            List<String> nameToks = new ArrayList<>();
            for (int i = 0; i + 1 < toks.length; i++) {
                if (toks[i].equals("mera") && toks[i + 1].equals("naam")) {
                    for (int j = i + 2; j < toks.length && nameToks.size() < 2; j++) {
                        String w = toks[j];
                        if (w.matches("hai|hain|yaad|rakho|kya|mat|batao|birthday|kal|rakhna"))
                            break;
                        nameToks.add(w);
                    }
                    break;
                }
            }
            if (!nameToks.isEmpty() && !has(s, "birthday"))
                return r("NAME_SET", String.join(" ", nameToks));
        }
        if (has(s, "mere notes", "notes batao", "notes padho")) return r("NOTES_LIST");
        if (has(s, "note karo", "note kar", "note likho", "note banao")) {
            String note = raw.replaceAll("(?i)note karo|note kar do|note kar lo|note kar|note likho|note banao|नोट करो|नोट कर", "")
                    .replaceFirst("(?i)^lo\\s+", "").trim();
            if (!note.isEmpty()) return r("NOTE_ADD", note);
        }
        if (has(s, "yaad rakho")) {
            String note = strip(s, "yaad", "rakho");
            if (!note.isEmpty()) return r("NOTE_ADD", note);
        }

        // ---- 10) contact number: "mummy ka number batao" ----
        // Owner ka personal number kabhi nahi (v7.0).
        if (has(s, "owner", "malik", "sumit yadav")
                && has(s, "number", "personal jaankari", "personal jankari")
                && !has(s, "message", "bhejo", "call karo", "call lagao"))
            return r("OWNER_CONTACT");
        // "apna whatsapp number do" — personal number kabhi nahi
        if (has(s, "apna number", "apna whatsapp number",
                "tumhara number", "tumhara whatsapp number")
                && has(s, "do", "batao", "chahiye", "dikhao"))
            return r("OWNER_CONTACT");
        if (hasWord(s, "sim", "imei", "otp", "password")
                && has(s, "batao", "kya hai", "dikhao", "do"))
            return r("CHAT", "Boss, ye jaankari main nahi bata sakti "
                    + "aur OTP/password kisi ko kabhi mat batana. "
                    + "Phone ki Settings me milega.");
        if (hasWord(s, "number") && has(s, "batao", "dikhao", "kya hai", "do")
                && !has(s, "call karo", "call lagao")) {
            String who = strip(s, "number", "batao", "dikhao", "phone", "kya", "hai",
                    "ka", "ki", "ke", "do", "mujhe", "contact", "contacts", "me", "mein");
            if (!who.isEmpty() && !who.equals("mera") && !who.equals("apna")
                    && !who.matches("\\d+"))
                return r("CONTACT_NUMBER", who);
        }

        // "screen par hello likho" / "yahan hello type karo" /
        // "hello type karo" — text beech me ho tab bhi type.
        {
            java.util.regex.Matcher tm = java.util.regex.Pattern.compile(
                    "^(?:screen par|yahan|yaha|isme|is par|chat me|"
                    + "message box me) (.+?) (?:likho|likh do|type karo|"
                    + "type kar do)$").matcher(s);
            if (tm.matches() && !tm.group(1).trim().isEmpty())
                return r("TYPE_TEXT", tm.group(1).trim());
            tm = java.util.regex.Pattern.compile(
                    "^(.+?) (?:type karo|type kar do)$").matcher(s);
            if (tm.matches() && !tm.group(1).trim().isEmpty()
                    && !has(tm.group(1), "message", "sms", "whatsapp"))
                return r("TYPE_TEXT", tm.group(1).trim());
        }
        if (has(s, "ye likho", "screen par likho", "type karo", "likh do",
                "kuch type karo", "message box me likho", "yahan likho",
                "yaha likho", "chat me likho")) {
            // strip() filler (hello/boss) kaat deta hai — likhne wala text
            // command ke baad se seedha lo, jaisa bola waisa likho.
            String txt = s.replaceFirst(
                    "^(kuch type karo|message box me likho|chat me likho|"
                    + "ye likho|screen par likho|type karo|likh do|yahan likho|yaha likho)"
                    + "\\s*[:,-]?\\s+", "").trim();
            if (!txt.isEmpty() && !txt.equals(s)) return r("TYPE_TEXT", txt);
        }
        // Khuli chat me seedha Send dabao (floating orb se aam kaam).
        if (s.matches("(haan |ha |ok |okay |ji |theek hai )?"
                + "(send karo|send kar do|send|bhej do|bhejdo|bhejo|"
                + "send daba do|send dabao)"))
            return r("SEND_NOW");
        // Screen par dikh rahi chat kholo: "papa ki chat kholo",
        // "Kanha ka message open karo" (v6.0 screenshot — message
        // kholna matlab usi ki chat kholna, message bhejna nahi),
        // "ye chat open karo" (naam na ho to poochhegi).
        {
            java.util.regex.Matcher cm = java.util.regex.Pattern.compile(
                    "^(?:whatsapp (?:par|mein|pe) )?(?:(.+?) (?:ki|ka|wali) |ye |yeh |wo |woh |is |us )?(?:chat|message) (?:kholo|khol do|open karo|open kar do|khul karo|dikhao)$")
                    .matcher(s);
            if (cm.matches()) {
                String who = cm.group(1) == null ? "" : cm.group(1).trim();
                if (who.matches("ye|yeh|wo|woh|is|us|wahi|meri|mere")) who = "";
                who = who.replaceAll("^whatsapp (par|mein|pe) ", "").trim();
                if (hasWord(s, "whatsapp") && !who.isEmpty())
                    return r("WHATSAPP_CHAT", who);
                if (!who.contains("whatsapp")) return r("OPEN_CHAT", who);
            }
            // "message open karo" akela: kiska, brain poochhega.
            if (s.matches("^(chat|message) (kholo|khol do|open karo|open kar do)$"))
                return r("OPEN_CHAT", "");
        }
        // ---- identity / help / payment (7: substring nahi) ----
        // "papa ko good morning message karo" greeting nahi, message hai:
        // message command saath ho to ye jawab wale section chup rahein.
        boolean msgCmd = has(s, "message karo", "message kar do", "message bhejo",
                "message likho", "sms karo", "sms bhejo", "sms likho",
                "whatsapp karo", "whatsapp kar do");
        if (!msgCmd && (has(s, "kya kya", "kya kar sakti", "kya kar sakte", "help karo", "madad karo")
                && !hasWord(s, "yaad"))
                || s.equals("help") || s.equals("madad")) return r("HELP");
        if (hasWord(s, "payment") || has(s, "premium plan", "kitna lagega", "kitne lagenge",
                "paise lagenge", "paise lagega"))
            return r("PAYMENT_INFO");
        // Boss sabko maan lo: koi bole main boss hoon to agree.
        // Banane ki baat alag hai — wahan sirf Sumit Yadav (neeche).
        if (!msgCmd && has(s, "tumhare boss nahi main hoon",
                "tumhara boss nahi main hoon", "main tumhara boss hoon",
                "main hi tumhara boss hoon", "tumhara boss main hoon",
                "tumhare boss main hoon", "main hi boss hoon",
                "main boss hoon", "mera boss main hoon"))
            return r("BOSS_AGREE");
        if (!msgCmd && has(s, "tum kaun", "tumhara naam", "aap kaun",
                "what is your name", "who are you", "your name kya"))
            return r("IDENTITY");
        // v7.0 owner niyam: kisne banaya / owner kaun = seedha
        // Sumit Yadav. Owner par aur sawal = profile kholne ka
        // offer. Message/call command inhe kabhi na khaye.
        if (!msgCmd && !has(s, "call karo", "call lagao", "phone karo")
                && ((has(s, "kisne banaya", "kisne banayi", "kaun banaya")
                        && has(s, "tum", "tumhe", "tumhara", "app",
                                "siri", "shri", "assistant"))
                    || has(s, "owner kaun", "malik kaun", "creator kaun",
                        "developer kaun", "tumhara owner", "tumhara malik",
                        "app ka owner", "app ke owner", "is app ka malik",
                        "who made you", "who created you", "who is your owner",
                        "who developed you", "your creator")))
            return r("CREATOR");
        // Personal number/jaankari kabhi nahi (v7.0).
        if (!msgCmd && !has(s, "call karo", "call lagao", "message karo",
                        "message bhejo", "whatsapp karo", "whatsapp kar do")
                && has(s, "owner", "malik", "sumit yadav")
                && has(s, "whatsapp number", "phone number", "mobile number",
                        "personal number", "personal jaankari",
                        "personal jankari", "number batao", "number do",
                        "number chahiye", "number milega"))
            return r("OWNER_CONTACT");
        if (!msgCmd && has(s, "owner ki profile kholo", "owner ki profile khol",
                        "malik ki profile kholo", "sumit yadav ki profile kholo",
                        "sumit yadav ki profile khol", "unki profile kholo"))
            return r("OWNER_PROFILE_OPEN",
                    "https://www.instagram.com/sumyadav477");
        if (!msgCmd && !has(s, "call karo", "call lagao", "phone karo",
                        "message karo", "message bhejo")
                && (has(s, "owner ke bare", "owner ke baare", "owner ki profile",
                        "owner se baat", "owner ka number", "malik ke bare",
                        "malik ki profile", "malik se baat",
                        "sumit yadav ke bare", "sumit yadav ke baare",
                        "sumit yadav kaun", "sumit yadav ki profile")
                    || (hasWord(s, "owner", "malik")
                        && has(s, "batao", "profile", "baat", "kahan",
                                "kaisa", "kaise", "number", "id"))))
            return r("OWNER_INFO");
        // v7.0 offline song: matlab phone me download gaane.
        // YouTube search kabhi nahi — ye niyam gana/YouTube wale
        // har raaste se pehle hai. Naam bola ho to arg me wahi.
        if (!msgCmd
                && hasWord(s, "offline", "download", "downloaded")
                && has(s, "gana", "song", "songs", "music", "play",
                        "chalao", "lagao", "bajao", "sunao")
                // "gana download karo" download karna hai,
                // download wala chalana nahi (v7.21).
                && !has(s, "download karo", "download kar do",
                        "download karna")) {
            String q = cleanQuery(s, "offline", "download", "downloaded",
                    "phone", "mere", "mera", "meri", "gana", "song",
                    "songs", "music", "wala", "wali", "hua", "hue",
                    "kiya", "kiye", "hai", "hain", "mein", "me", "par");
            if (isVagueQuery(q)) q = "";
            return r("OFFLINE_SONG", q);
        }
        // "phone ka gana chalao" = phone ke download gaane (v7.7)
        if (!msgCmd && has(s, "phone ka gana", "phone ke gaane",
                "phone ke gana", "phone me gana", "phone mein gana",
                "mobile ka gana", "mobile ke gana", "mere phone ka gana",
                "phone wala gana", "phone ka song", "phone ke song",
                "phone ke songs", "download gana", "downloaded gana")
                && has(s, "chalao", "lagao", "bajao", "play", "sunao"))
            return r("OFFLINE_SONG", "");
        if (!msgCmd && has(s, "kaise ho", "kaisi ho", "kya haal", "how are you",
                "mood kaisa hai", "tumhara mood", "aapka mood"))
            return r("HOW_ARE_YOU");
        if (!msgCmd && has(s, "good morning")) return r("GOOD_MORNING");
        if (!msgCmd && (has(s, "good night", "shubh ratri")
                || s.matches("so jao( siri| shri| boss)?")))
            return r("GOOD_NIGHT");
        if (!msgCmd && has(s, "suprabhat")) return r("GOOD_MORNING");
        if (!msgCmd && has(s, "good afternoon"))
            return r("CHAT", "Good afternoon Boss! Boliye, kya karun?");
        if (!msgCmd && has(s, "good evening"))
            return r("CHAT", "Good evening Boss! Boliye, kya karun?");
        if (!msgCmd && has(s, "dhanyavaad", "thank you", "shukriya")
                && !(hasWord(s, "ko") && has(s, "bol do", "keh do", "bata do", "bhejo"))) return r("THANKS");
        // greeting sirf tab jab baaki kuch na bache ("hello ka hindi matlab" nahi)
        {
            String rest = strip(s, "namaste", "namaskar", "hello", "hi", "hey", "boss",
                    "please", "siri", "shri", "max");
            if (rest.isEmpty() && hasWord(s, "namaste", "hello", "hi", "hey", "namaskar")
                    && !has(s, "bhejo", "message", "call", "sms"))
                return r("GREETING");
        }

        if (hasWord(s, "accessibility"))
            return r("SETTINGS_SHORTCUT", "accessibility");
        if (hasWord(s, "headphone", "earbuds", "earbud", "airpods")
                && has(s, "lagao", "jodo", "connect", "pair"))
            return r("SETTINGS_SHORTCUT", "bluetooth");
        // ---- parity: memory / update / type / panel ----
        if (has(s, "kya kya yaad", "kya yaad hai", "yaad kya hai", "memory batao"))
            return r("MEMORY_LIST");
        if (has(s, "sab bhool jao", "bhool jao sab", "yaad saaf karo", "memory saaf"))
            return r("MEMORY_FORGET");
        // Chat clear (v7.14 screenshot): app ki apni chat saaf
        // karo — screen par 'Chat clear' dhundhkar dabana galat tha.
        if (hasWord(s, "chat")
                && has(s, "clear", "saaf", "delete", "mitao", "hatao")
                && !hasWord(s, "whatsapp", "telegram", "instagram",
                        "facebook"))
            return r("CHAT_CLEAR");
        if (has(s, "update check", "naya version", "update hai kya", "version batao",
                "version kya hai"))
            return r("UPDATE_CHECK");
        if (has(s, "notification panel", "panel kholo", "panel dikhao"))
            return r("NOTIFICATION_PANEL");
        // ---- SMS padhna: sirf user ke bolne par (v5.2) ----
        if ((hasWord(s, "sms") || (hasWord(s, "message")
                    && !hasWord(s, "whatsapp")))
                && has(s, "padho", "batao", "sunao", "dikhao")
                && !has(s, "bhejo", "bhej", "send", "karo", "likho"))
            return r("SMS_READ");
        if (has(s, "aakhri sms", "akhri sms", "naya sms", "mere sms"))
            return r("SMS_READ");
        // ---- notification saar ----
        if (hasWord(s, "notification") && has(s, "saar", "summary", "sara", "sab"))
            return r("NOTIF_SUMMARY");
        // ---- screen dekhkar jawab likho ----
        if (has(s, "jawab likho", "reply likho", "jawab type", "reply type",
                "screen dekhkar jawab", "screen dekh kar jawab",
                "jawab likh do", "reply likh do", "reply karo screen",
                "is ka jawab likho", "iska jawab likho"))
            return r("SCREEN_REPLY");
        // ---- accessibility / notification ----
        if (hasWord(s, "screenshot") && has(s, "bhejo", "share", "bhej do", "email"))
            return r("SCREENSHOT_SHARE");
        if (hasWord(s, "screenshot")) return r("SCREENSHOT");
        // Ek kadam aage wale kaam
        if (has(s, "phone dhundho", "phone kahan", "phone bajao", "ring bajao",
                "phone kho gaya")) return r("FIND_PHONE");
        // Photo samajhna (v7.39): aakhri gallery photo dekhkar batao.
        if (has(s, "photo dekho", "photo me kya", "photo mein kya",
                "tasveer dekho", "tasveer me kya", "ye photo samjhao",
                "photo samjhao", "aakhri photo", "akhri photo",
                "photo batao", "tasveer batao", "photo kaisi hai",
                "photo me kaun", "photo mein kaun"))
            return r("PHOTO_SEE", raw.trim());
        // Subah/aaj ka haal sirf poochhne par (v7.39) — khud daily nahi.
        if (has(s, "aaj ka haal", "subah ka haal", "subah ki khabar", "aaj ki khabar", "din kaisa", "briefing",
                "sab batao aaj")) return r("DAILY_BRIEFING");
        if (has(s, "clipboard padho", "copy kiya hua", "clipboard batao",
                "clipboard me kya", "clipboard mein kya", "clipboard kya"))
            return r("CLIPBOARD_READ");
        if (s.startsWith("copy karo ")) return r("CLIPBOARD_COPY", s.substring(10).trim());
        if (has(s, "notification padho", "notification batao", "naya notification", "notification sunao"))
            return r("NOTIFICATION_READ");
        if (hasWord(s, "notification")
                && has(s, "dikhao", "kholo", "open"))
            return r("NOTIFICATION_PANEL");
        // Screen analyze: "screen par kya hai" / "ye padho" = padhkar samjhao;
        // "reply kya karun" / "is par kya likha hai" = sawal ka jawab do.
        if (has(s, "reply kya", "jawab kya", "is par kya likha", "isme kya likha",
                "is message ka", "ye message", "screen par sawal"))
            return r("SCREEN_ASK", raw.trim());
        if (has(s, "screen dekho", "screen dekhkar", "screen dekh kar",
                        "dekhkar", "dekh kar")
                && has(s, "dabao", "tap", "click", "likho", "type",
                        "kholo", "chuno", "select", "on karo", "off karo",
                        "like", "follow", "bhejo", "send"))
            return r("SCREEN_AGENT", raw.trim());
        if (has(s, "screen padho", "screen par kya", "screen batao",
                "ye padho", "yeh padho", "screen samjhao", "screen analyze",
                "screen dekho", "kya likha hai"))
            return r("SCREEN_READ");
        if (s.equals("back") || has(s, "back karo", "peeche jao", "wapas jao", "back jao")) return r("BACK");
        if (has(s, "home jao", "home screen", "home par jao") || s.equals("home")) return r("HOME");
        if (has(s, "recent apps", "recent kholo", "recent dikhao")) return r("RECENTS");
        // v7.27 lambi command: reel khatm ho to scroll karte
        // raho ghanton tak, "band karo" par hi ruke.
        if ((has(s, "scroll band", "scroll roko", "scroll rok do",
                        "auto scroll band", "lagatar scroll band"))
                )
            return r("STOP_CONTEXT");
        if (!has(s, "band karo", "roko", "rok do")
                && ((hasWord(s, "reel", "reels", "shorts", "video")
                        && has(s, "khatm", "khatam", "ghanton",
                                "lagatar", "karte raho", "karte rehna",
                                "scroll karte", "auto scroll"))
                    || has(s, "scroll karte raho", "lagatar scroll",
                            "auto scroll", "scroll karte rehna",
                            "ghanton scroll", "ghante scroll")))
            return r("LONG_SCROLL");
        // "scroll karke X dabao" sirf scroll nahi hai — woh
        // screen agent ka kaam hai (neeche wala hissa), isliye
        // tap/kholo wala jumla yahan mat roko (v7.11).
        if ((hasWord(s, "scroll") || has(s, "neeche karo", "upar karo",
                "neeche le jao", "upar le jao", "neeche jao", "upar jao",
                "scroll karo", "scroll kar do"))
                && !has(s, "dabao", "tap", "click", "chuno", "select"))
            return r("SCROLL", has(s, "upar") ? "up" : "down");
        // v7.27 basic A-to-Z kaam: highlight/story check, saved,
        // archive, followers, bio, dp — list me na ho tab bhi
        // screen dekhkar browser-jaisa agent karega, search nahi.
        if (hasWord(s, "highlight", "highlights", "archive",
                        "saved", "followers", "following", "bio",
                        "draft", "drafts")
                && has(s, "check", "dekho", "kholo", "dikhao",
                        "lagao", "banao", "badlo", "change", "karo",
                        "kar do", "batao", "kitne", "kaun"))
            return r("SCREEN_AGENT", raw.trim());
        if (has(s, "kisne dekha", "kisne dekhi", "story viewers",
                        "profile photo", "dp badlo", "dp lagao",
                        "close friend", "close friends",
                        "account private", "account public",
                        "comment band", "comment on", "tag karo",
                        "mention karo", "pin karo", "unpin",
                        "hide karo", "unhide", "mute karo",
                        "block karo", "unblock", "report karo",
                        "download karo", "link copy", "qr code",
                        "dark mode on", "notification band",
                        "notification on"))
            return r("SCREEN_AGENT", raw.trim());
        // ---- khuli app ke andar ka kaam (v5.7 context): jo app
        //      khula hai, aage ka command usi ke andar ka hai.
        // "search wala kholo/dabao" = usi app ka search kholo.
        // Query saath ho ("kesariya search karo") to ye nahi — woh
        // brain context / search wala hissa sambhalega. ----
        if (hasWord(s, "search")
                && !has(s, "gana search", "song search", "video search")
                && (has(s, "wala", "wali")
                    || s.matches("^(youtube |whatsapp |telegram |instagram "
                            + "|facebook )?(search|khoj) "
                            + "(kholo|khol do|open karo|dabao|click karo)$"))) {
            String app = hasWord(s, "youtube") ? "youtube"
                    : hasWord(s, "whatsapp") ? "whatsapp"
                    : hasWord(s, "telegram") ? "telegram"
                    : hasWord(s, "instagram") ? "instagram"
                    : hasWord(s, "facebook") ? "facebook" : "";
            return r("INAPP_SEARCH", app);
        }
        // "pehla wala chalao/kholo/dabao" = screen ka pehla item/video.
        if (hasWord(s, "pehla")
                && has(s, "chalao", "kholo", "khol", "dabao", "play",
                        "click", "tap")
                && !has(s, "gana", "song", "message", "call"))
            return r("FIRST_ITEM",
                    has(s, "chalao", "play") ? "play" : "open");
        // "isme se Bank of India ko tap kare" (screenshot v5.7),
        // "bank of india par tap karo", "papa ko dabao",
        // "tap karo bank of india", "isme se papa kholo".
        // ---- generic screen agent (v7.11): list-fit nahi.
        // "scroll karke X dabao", "dhundh kar X kholo",
        // "settings me jaakar X on karo", "X wala option chuno"
        // — screen dekhkar, scroll karke, khud samajhkar karegi.
        if (((has(s, "scroll karke", "scroll karkar", "neeche jaakar",
                        "neeche jakar", "dhundh kar", "dhundh karke",
                        "khoj kar")
                && has(s, "dabao", "tap", "click", "kholo", "chuno",
                        "select", "on karo", "off karo"))
                || (has(s, "jaakar", "jakar")
                    && has(s, "dabao", "tap", "click", "chuno",
                            "select", "on karo", "off karo")))
                || (has(s, "wala option", "wali setting", "wala button")
                    && has(s, "chuno", "select", "dabao", "kholo")))
            return r("SCREEN_AGENT", raw.trim());
        {
            Result tap = tapCommand(s);
            if (tap != null) return tap;
        }
        if (has(s, "call uthao", "phone uthao", "call receive")) return r("ANSWER_CALL");

        // ---- sawal ko command na samjho: "youtube kya hai",
        //      "camera kya hai", "alarm kya hota hai" par app/screen
        //      na khule, sawal dimag/search ke paas jaye. Asal command
        //      ("youtube kholo", "wifi chalao") upar/verb se bacha hai. ----
        if (isDefinitionalQuestion(s)) {
            // "tum kya hai" jaisa personal sawal dimag jawab dega,
            // google par "tum kya hai" search nahi hoga.
            if (hasWord(s, "tum", "tumhe", "tumhara", "aap", "mera", "meri", "mujhe"))
                return r("UNKNOWN", raw.trim());
            String topic = s.replaceAll("\\b(ye|yeh|wo|woh|kya|hai|hain|hota|"
                    + "hoti|hote|matlab|ka|ki|ke)\\b", " ")
                    .replaceAll("\\s+", " ").trim();
            if (topic.isEmpty()) return r("UNKNOWN", raw.trim());
            // v7.5: sawal ka jawab dimag dega. Search tabhi jab
            // Boss khud "search karo / google par" bole — bina
            // bole YouTube/Google search kabhi nahi.
            if (has(s, "search karo", "search kar do", "google par",
                    "google karo", "chrome par search"))
                return r("WEB_SEARCH", cleanWebQuery(s));
            return r("UNKNOWN", raw.trim());
        }

        // number (lamba) pehle nikaal lo
        java.util.regex.Matcher numM = java.util.regex.Pattern
                .compile("(\\+?\\d[\\d\\s]{8,}\\d)").matcher(raw);
        String number = numM.find() ? digitsOnly(numM.group(1)) : "";


        // ---- descriptive app: "video wala app kholo", "call wala app
        //      kholo", "neele wala icon kholo" — naam wala app dhundhne
        //      ya "wala" ko call karne ki jagah wahi app khule jo matlab
        //      hai. Gana wala = gana poochho (brain hint jaisa hi).
        //      Rang wala sirf app/icon/kholo ke saath ("neele wala gana
        //      chalao" gana hi rahega, Telegram nahi). ----
        if (has(s, "wala", "wali") && !msgCmd
                && has(s, "app", "icon", "kholo", "khol", "open", "chalao", "start")) {
            boolean appCtx = has(s, "app", "icon", "kholo", "khol", "open");
            String alias = null;
            if (has(s, "video wala", "video wali")) alias = "youtube";
            else if (has(s, "gana wala", "music wala")) return r("SONG_ASK");
            else if (has(s, "photo wala", "tasveer wala")) alias = "gallery";
            else if (has(s, "camera wala")) return r("CAMERA");
            else if (has(s, "message wala", "chat wala")) alias = "whatsapp";
            else if (has(s, "shopping wala", "kharidari wala")) alias = "amazon";
            else if (appCtx && has(s, "call wala", "phone wala")) alias = "phone";
            else if (appCtx && has(s, "neela", "neele")) alias = "telegram";
            else if (appCtx && has(s, "hara", "hare")) alias = "whatsapp";
            else if (appCtx && has(s, "lal")) alias = "youtube";
            else if (appCtx && has(s, "gulabi")) alias = "instagram";
            else if (appCtx && has(s, "peela", "peele")) alias = "snapchat";
            if (alias != null && !hasWord(s, "gana", "song")) return openApp(alias);
            if (alias != null && has(s, "video wala", "video wali")) return openApp(alias);
        }

        // ---- 9) WhatsApp/video call (message/call se pehle) ----
        if ((hasWord(s, "whatsapp") && hasWord(s, "call")) || has(s, "video call")) {
            boolean video = hasWord(s, "video");
            if (number.length() >= 10)
                return r("WHATSAPP_CALL", number, video ? "video" : "", "");
            // ank shabdon me seedha number: "nau aath saat ... ko whatsapp call karo"
            String spokenWa = spokenNumber(s);
            if (spokenWa.length() >= 7)
                return r("WHATSAPP_CALL", spokenWa, video ? "video" : "", "");
            if (hasDigitWord(s) && spokenDigitCount(s) >= 2) return r("UNKNOWN", raw.trim());
            String who = strip(s, "whatsapp", "video", "call", "ko", "par", "lagao", "milao");
            // "mujhe whatsapp par call karo" bhi khud ko hi hai
            if (has(s, "khud ko", "apne aap ko", "mere number par", "mere hi number par",
                    "apne number par", "mere number pe", "mujhe call", "mujhe whatsapp")
                    || who.matches("khud|mujhe|mere|apne")
                    || (who.isEmpty() && hasWord(s, "mujhe"))) who = "__self__";
            return r("WHATSAPP_CALL", who, video ? "video" : "", "");
        }

        // ---- 8) Spotify ke andar search/play ----
        if (hasWord(s, "spotify")) {
            String q = cleanQuery(s, "spotify", "gana", "song", "songs", "music");
            boolean ctx = has(s, "search", "play", "chalao", "lagao", "bajao", "sunao", "par", "mein");
            if (ctx && !q.isEmpty() && !isVagueQuery(q)) return r("SPOTIFY_SEARCH", q);
            if (ctx && has(s, "search", "gana", "song", "music", "play")) return r("SPOTIFY_ASK");
            return openApp("spotify");
        }
        // ---- 8) Play Store ke andar search ----
        if (has(s, "play store")) {
            // Play Store me app ka naam hi query hai — alias mat hatao
            String q = stripVague(strip(s, "play", "store", "search", "dhundho",
                    "dhoondho", "khojo", "karo", "mein", "me", "par"));
            boolean ctx = has(s, "search", "dhundho", "dhoondho", "khojo");
            if (ctx && !q.isEmpty() && !isVagueQuery(q)) return r("PLAYSTORE_SEARCH", q);
            if (ctx) return r("PLAYSTORE_ASK");
            return openApp("play store");
        }

        // ---- 8) WhatsApp chat kholo: "whatsapp par mummy ki chat kholo" ----
        if (hasWord(s, "whatsapp") && hasWord(s, "chat")) {
            String who = strip(s, "whatsapp", "chat", "kholo", "khol", "dikhao", "ki", "ka",
                    "ko", "par", "mein");
            if (!who.isEmpty()) return r("WHATSAPP_MESSAGE", who, "", "chat");
            return openApp("whatsapp");
        }
        // ---- Message: har word-order ("papa ko message karo hi",
        //      "papa ko whatsapp par hi bhejo", "khud ko message karo") ----
        {
            Result msg = parseMessage(s);
            if (msg != null) return msg;
        }
        if (hasWord(s, "whatsapp") && number.length() >= 10)
            return r("WHATSAPP_NUMBER", number);

        // Emergency (v7.7): ambulance 108, police 112, fire 101.
        if (hasWord(s, "emergency")
                && has(s, "call", "bulao", "lagao", "karo", "chahiye"))
            return r("CALL_NUMBER", "112");
        // "police" naam ka contact dhundhna galat tha.
        if (hasWord(s, "ambulance")
                && has(s, "bulao", "call", "bhejo", "chahiye", "lagao"))
            return r("CALL_NUMBER", "108");
        if (hasWord(s, "police")
                && has(s, "call", "bulao", "lagao", "karo"))
            return r("CALL_NUMBER", "112");
        if (has(s, "fire brigade", "aag lagi")
                && has(s, "call", "bulao", "lagao", "karo", "hai"))
            return r("CALL_NUMBER", "101");
        if (hasWord(s, "call")
                && has(s, "reject", "kaato", "kaat do", "cut karo"))
            return r("END_CALL");
        // Recording: call recording naam ko call kabhi nahi (v7.7)
        if (hasWord(s, "recording", "record")
                && has(s, "karo", "chalao", "start")
                && hasWord(s, "call", "screen", "recording"))
            return r("CHAT", "Boss, recording main khud nahi kar "
                    + "sakti. Phone ke recorder app se hogi — "
                    + "boliye to app khol dun?");
        // ---- 9) call: hindi + english "call mom" + chhota number 112 ----
        if (has(s, "call karo", "call lagao", "call kar do", "phone karo", "call milao",
                "phone lagao", "phone milao", "phone kar do", "call karna hai",
                "phone karna hai")
                || (hasWord(s, "call") && has(s, "karo", "lagao", "kar", "milao"))
                || s.startsWith("call ") || s.equals("call")) {
            if (number.length() >= 10) return r("CALL_NUMBER", number);
            // khud ko call: naam "khud"/"mere number" contact me nahi dhundhna
            if (has(s, "khud ko", "apne aap ko", "mere number par", "mere hi number par",
                    "apne number par", "mere number pe", "khud par", "mujhe call",
                    "mujhe phone", "apna number", "mere number ko", "apne number ko"))
                return r("CALL_NAME", "__self__");
            // ank shabdon me seedha number: "nau aath saat chhe paanch
            // chaar teen do ek shunya ko call karo" -> 9876543210.
            // 11+ ank ho to kaat kar galat number nahi, dobara poochho.
            String spokenCall = spokenNumber(s);
            if (spokenCall.length() >= 7) return r("CALL_NUMBER", spokenCall);
            if (hasDigitWord(s) && spokenDigitCount(s) >= 2) return r("CALL_ASK");
            java.util.regex.Matcher shortNum = java.util.regex.Pattern
                    .compile("\\b(\\d{3,15})\\b").matcher(s);
            if (shortNum.find()) return r("CALL_NUMBER", shortNum.group(1));
            String name = strip(s, "call", "phone", "lagao", "milao", "ko", "par");
            if (!name.isEmpty()) return r("CALL_NAME", name);
            return r("CALL_ASK");
        }

        // ---- message adhura ----
        if (has(s, "message karo", "message bhejo", "message likho", "sms karo",
                "sms bhejo", "message kar do") || s.equals("message")) {
            String who = cleanQuery(s, "whatsapp", "message", "sms", "bhejo", "likho", "ko");
            if (who.isEmpty())
                return r("MESSAGE_ASK", hasWord(s, "sms") ? "sms" : "whatsapp");
        }

        // ---- YouTube channel subscribe ----
        // "open youtube and search some sumit 06 and subscribe channel ko"
        // ("सम" asal me SMS suna gaya tha — channel ka naam SMS Sumit 06 hai)
        if (hasWord(s, "subscribe")) {
            String q = strip(s, "youtube", "subscribe", "channel", "search", "open",
                    "kholo", "khol", "chalao", "aur", "and", "ko", "use", "usko",
                    "usme", "isme", "mein", "me", "par", "karo", "kar", "do",
                    "karke", "phir", "uske", "baad", "shorts", "short", "like",
                    "video", "bhi");
            q = q.replaceAll("^some\\b", "sms").trim();
            // "us/is/mere channel ko subscribe karo": pronoun channel ka
            // naam nahi hai — "us" search karne ki jagah naam poochho.
            if (!q.isEmpty() && !q.matches("us|is|usi|isi|mere|meri|mera|apna|apni|"
                    + "wahi|woh|wo|ye|yeh|use|usko|isko|uski|iski"))
                return r("YOUTUBE_SUBSCRIBE", q,
                        shortsLikeWanted(s) ? "shorts_like" : "", "");
            // akela "subscribe karo": channel ka naam poochho, search nahi
            return r("SUBSCRIBE_ASK");
        }

        // ---- curated song-naam pehle match karo: "tum hi ho chalao",
        // "mere sapno ki rani chalao", "pal pal dil ke paas chalao"
        // (vague "tum hi" / Maps "paas" inhe kabhi na khaye) ----
        if (has(s, "chalao", "lagao", "bajao", "play", "sunao")) {
            String known = SongPicker.matchKnownSong(s);
            if (!known.isEmpty())
                return r("YOUTUBE_SEARCH", known + " song", "play", "");
        }

        // ---- YouTube compound ----
        boolean ytMention = hasWord(s, "youtube")
                || ("youtube".equals(fuzzyAlias(s)) && has(s, OPEN_VERBS)
                    || "youtube".equals(fuzzyAlias(s)) && has(s, "search", "play"));
        if (ytMention) {
            // "youtube kaun hai / kaise hota hai" sawal hai, search
            // nahi — jawab dimag dega.
            if (has(s, "kaun", "kaise", "kya hai", "kyun", "kab",
                    "ke baare", "matlab")
                    && !has(s, "search", "play", "chalao", "gana",
                            "song", "video", "subscribe"))
                return r("UNKNOWN", raw.trim());
            boolean play = has(s, "play", "chalao", "lagao", "chala do", "bajao");
            boolean songCtx = has(s, "search", "gana", "song", "music", "play", "bajao", "sunao",
                    "chalao", "lagao", "video");
            String q = cleanQuery(s, "youtube", "wahan", "waha", "ye", "yeh", "is");
            if (q.isEmpty() && !songCtx) return openApp("youtube");
            // sirf "youtube chalao" = app kholo; "kuch bhi chalao" = gana poochho
            boolean vagueWords = has(s, "koi bhi", "kuch bhi", "koi sa", "koi si");
            // v7.50: trending (galat suna training/break bhi, song
            // ke saath ho tabhi) = khud trending Hindi song chuno.
            if (hasWord(s, "trending", "training", "break")
                    && has(s, "song", "gana", "music", "play", "chalao",
                            "lagao", "bajao", "sunao"))
                return r("SONG_AUTO", SongPicker.TRENDING);
            // "youtube par best/hit song chalao": sawal nahi, NEW list se naam
            if (isVagueQuery(q) && hasWord(s, "best", "hit", "hits"))
                return r("SONG_AUTO", SongPicker.NEW);
            // "youtube par search karo" akela: search ka sawal, gana ka nahi
            if (isVagueQuery(q) && has(s, "search")
                    && !has(s, "gana", "song", "music", "video", "play",
                            "chalao", "lagao", "bajao", "sunao"))
                return r("SEARCH_ASK", "youtube");
            if (isVagueQuery(q) && (songCtx || vagueWords)
                    && !(q.isEmpty() && !vagueWords
                         && !has(s, "gana", "song", "music", "video", "search", "play"))) {
                // "koi bhi/kuch bhi" = khud chuno, naam mat poochho.
                if (vagueWords || isDelegation(s))
                    return r("SONG_AUTO");
                return r("SONG_ASK");
            }
            if (q.isEmpty()) return openApp("youtube");
            // "YouTube par hindi song play karo": sirf type bola hai,
            // khaas naam nahi — curated list se naam chun kar wahi
            // chalao. "hindi songs" search karke pehli video par
            // saboot-match fail hota tha, play hota hi nahi tha (v4.7).
            if (play && SongPicker.isTypeOnly(s)
                    && hasWord(s, "hindi", "old", "romantic", "punjabi",
                            "bhajan", "lofi", "new", "hit", "best",
                            "trending")) {
                String cat = SongPicker.categoryFromText(s);
                return r("SONG_AUTO", cat.isEmpty() ? SongPicker.NEW : cat);
            }
            if (songCtx && has(s, "gana", "song", "music", "bajao", "sunao"))
                q = smartSongQuery(q);
            return r("YOUTUBE_SEARCH", q, play ? "play" : "", "");
        }
        if (hasWord(s, "trending", "training", "break")
                && has(s, "song", "gana", "music", "play", "chalao",
                        "lagao", "bajao", "sunao"))
            return r("SONG_AUTO", SongPicker.TRENDING);
        if (isDelegation(s) && has(s, "gana", "song", "music")) return r("SONG_AUTO");
        // ---- 10/14) gana kisi bhi order me: "chalao gana arijit ka",
        //      "play arijit song", "neele wala gana chalao" (Telegram nahi) ----
        if (hasWord(s, "gana", "song", "songs", "music")
                && has(s, "chalao", "lagao", "bajao", "play", "sunao",
                        "search", "laga", "sunna", "sunne")) {
            String q = cleanQuery(s, "google", "youtube");
            // "best song chalao" / "hit gana chalao": dobara sawal nahi,
            // NEW category se naam chuna jayega
            if (isVagueQuery(q) && hasWord(s, "best", "hit", "hits"))
                return r("SONG_AUTO", SongPicker.NEW);
            if (isVagueQuery(q)) return isDelegation(s) ? r("SONG_AUTO") : r("SONG_ASK");
            return r("YOUTUBE_SEARCH", smartSongQuery(q), "play", "");
        }
        if (s.equals("gana") || s.equals("song") || s.equals("music")) return r("SONG_ASK");
        // "play arijit" / "play comedy video"
        if (hasWord(s, "play")) {
            String q = cleanQuery(s, "google", "youtube");
            if (isVagueQuery(q)) return r("SONG_ASK");
            return r("YOUTUBE_SEARCH",
                    hasWord(s, "video") ? q : smartSongQuery(q), "play", "");
        }
        if (has(s, "cricket score", "match score", "live score",
                "score batao", "score kya hai"))
            return r("WEB_SEARCH", "cricket score live");
        // ---- Chrome compound search ----
        if (hasWord(s, "chrome") && has(s, "search", "dhundho", "likho")) {
            String q = cleanQuery(s, "chrome", "google");
            if (isVagueQuery(q)) return r("SEARCH_ASK");
            return r("WEB_SEARCH", q);
        }

        // ---- 10) paas me jagah: "paas me hospital" -> MAPS_SEARCH(hospital near me) ----
        if (has(s, "paas", "nazdeek", "nearby", "aas paas")
                && !hasWord(s, "maps", "map")) {
            String place = strip(s, "paas", "nazdeek", "nearby", "aas", "mein", "me", "hai",
                    "hain", "kahan", "dhundho", "search", "karo", "dikhao", "batao", "koi",
                    "near");
            if (!place.isEmpty()) return r("MAPS_SEARCH", place + " near me");
            return r("MAPS_ASK");
        }
        // ---- Maps / directions ----
        if (hasWord(s, "maps", "map") || has(s, "rasta batao", "rasta dikhao", "navigation",
                        "kaise jaun", "kaise jayen", "kaise jaana", "navigate to",
                        "directions to", "rasta kya hai", "location dikhao",
                        "location batao")
                || hasWord(s, "rasta", "directions")) {
            String q = strip(s, "maps", "map", "rasta", "navigation", "location",
                    "directions", "navigate", "to", "kaise", "jaun", "jayen",
                    "jaana", "jana", "kya", "hai", "liye", "ke", "dikhao",
                    "batao", "jaana hai");
            // "maps <dusri bhasha me kholo>": jagah nahi, app kholo
            if (q.matches("[^\\x00-\\x7F]+")) q = "";
            if (q.isEmpty()) {
                if (has(s, "rasta", "navigation", "directions")) return r("MAPS_ASK");
                return openApp("maps");
            }
            return r("MAPS_SEARCH", q);
        }
        // "hospital kahan hai" type jagah
        if (has(s, "kahan hai", "kahan hain")
                && hasWord(s, "hospital", "atm", "bank", "station", "hotel", "restaurant",
                        "medical", "bazaar", "petrol", "school", "mall", "dukaan")) {
            String place = strip(s, "kahan", "hai", "hain", "paas", "mein", "me", "ka", "ki");
            return r("MAPS_SEARCH", place + " near me");
        }

        // ---- camera / photo: photo khicho = capture, camera kholo = app ----
        if (has(s, "photo khicho", "photo lo", "photo kheecho", "photo kheench",
                "selfie lo", "tasveer lo", "meri photo", "photo khich",
                "selfie khicho", "tasveer khicho", "photo le lo", "take a photo",
                "take photo", "click photo", "photo click", "take a selfie",
                "capture photo"))
            return r("PHOTO_CAPTURE");
        // v7.45 video trim: "video 5 se 20 second kaato",
        // "video trim karo 10 second tak". Photo-se-video abhi
        // nahi hai — sach batao, camera mat kholo.
        if (has(s, "photo se video", "photo ka video", "tasveer se video"))
            return r("VIDEO_EDIT_INFO");
        if (hasWord(s, "video") && has(s, "kaato", "kat do", "trim",
                "cut karo", "chhota karo", "edit karo")) {
            java.util.List<Integer> secs = new java.util.ArrayList<>();
            java.util.regex.Matcher sm = java.util.regex.Pattern
                    .compile("(\\d{1,4})\\s*(?:second|sec|s\\b)")
                    .matcher(s);
            while (sm.find()) secs.add(Integer.parseInt(sm.group(1)));
            int from = 0, to = 0;
            if (secs.size() >= 2) { from = secs.get(0); to = secs.get(1); }
            else if (secs.size() == 1) {
                if (has(s, "tak", "sirf", "pehle")) to = secs.get(0);
                else from = secs.get(0);
            }
            return r("VIDEO_TRIM", String.valueOf(from),
                    String.valueOf(to), "");
        }
        if (has(s, "video banao", "video banana", "video record"))
            return r("CAMERA");
        if (hasWord(s, "camera")) return r("CAMERA");
        if (has(s, "photo bhejo", "photo bhej", "tasveer bhejo"))
            return openApp("gallery");
        if (has(s, "meri location", "main kahan hoon", "main kahan hu",
                "my location"))
            return openApp("maps");

        // ---- known app open: alias poora shabd + verb (ya akela alias).
        // Do app bole jayein to pehle bola gaya jeete, map-order nahi. ----
        {
            String bestAlias = null; int bestPos = Integer.MAX_VALUE;
            String padded = " " + s + " ";
            for (String alias : APPS.keySet()) {
                int pos = padded.indexOf(" " + alias + " ");
                if (pos < 0 || pos >= bestPos) continue;
                String rest = strip(s, alias);
                // "google par cricket batao" search hai, Google app
                // kholna nahi; "google kholo" hi app hai (v7.7).
                if (alias.equals("google") && (!rest.isEmpty()
                        || has(s, "search", "dhundho", "batao", "dikhao")))
                    continue;
                boolean verb = has(s, OPEN_VERBS) || has(s, "on karo");
                if (verb || rest.isEmpty()
                        || (has(s, "dikhao", "batao") && rest.split(" ").length <= 3)) {
                    bestAlias = alias; bestPos = pos;
                }
            }
            if (bestAlias != null) return openApp(bestAlias);
        }
        // ---- fuzzy app ----
        if (has(s, OPEN_VERBS) || has(s, "search", "play")) {
            String fa = fuzzyAlias(s);
            if (fa != null && !fa.equals("youtube")) {
                String rest = cleanQuery(s, fa);
                if (rest.isEmpty() || has(s, OPEN_VERBS)) return openApp(fa);
            }
        }

        // ---- device controls ----
        if (hasWord(s, "battery") && has(s, "kitni", "kitna", "batao", "kya hai"))
            return r("BATTERY");
        if (hasWord(s, "torch", "flashlight", "flash"))
            return r("TORCH", has(s, "band", "off", "bujhao") ? "off" : "on");
        // ---- 6) volume/brightness: percent clamp + info sawal ----
        if (hasWord(s, "volume", "awaaz")) {
            String sn = hindiNumbersReplace(s);
            java.util.regex.Matcher pm = java.util.regex.Pattern
                    .compile("(-?\\d{1,3})\\s*(%|percent|pratishat)").matcher(sn);
            if (pm.find()) return r("VOLUME", "percent:" + clampPercent(pm.group(1)));
            if (has(s, "aadha", "half")) return r("VOLUME", "percent:50");
            if (has(s, "mute", "band", "chup", "zero", "shunya"))
                return r("VOLUME", "mute");
            if (has(s, "full", "max", "tez")) return r("VOLUME", "full");
            if (has(s, "kam", "ghata", "down", "dheere")) return r("VOLUME", "down");
            if (has(s, "badhao", "badha", "up", "zyada")) return r("VOLUME", "up");
            // "volume 50 karo" — bare number bhi percent hai
            java.util.regex.Matcher bm = java.util.regex.Pattern
                    .compile("\\b(\\d{1,3})\\b").matcher(sn);
            if (bm.find() && !has(s, "kitna", "kitni", "batao", "kya hai", "hai kya"))
                return r("VOLUME", "percent:" + clampPercent(bm.group(1)));
            if (has(s, "kitna", "kitni", "batao", "kya hai", "hai kya", "kholo", "open"))
                return r("VOLUME", "info");
            return r("VOLUME", s.equals("volume") || s.equals("awaaz") ? "info" : "up");
        }
        if (has(s, "speaker band", "speaker off", "speaker band karo")) return r("SPEAKER", "off");
        if (has(s, "speaker on", "speaker chalao")) return r("SPEAKER", "on");
        if (hasWord(s, "brightness") || has(s, "roshni badhao", "roshni kam", "roshni batao",
                "roshni kitni")) {
            String sn = hindiNumbersReplace(s);
            java.util.regex.Matcher pm = java.util.regex.Pattern
                    .compile("(-?\\d{1,3})\\s*(%|percent|pratishat)").matcher(sn);
            if (pm.find()) return r("BRIGHTNESS", "percent:" + clampPercent(pm.group(1)));
            if (has(s, "aadha", "half")) return r("BRIGHTNESS", "percent:50");
            if (has(s, "band", "off", "kam", "ghata", "down", "dheere"))
                return r("BRIGHTNESS", "down");
            if (has(s, "full", "max", "tez")) return r("BRIGHTNESS", "full");
            if (has(s, "badhao", "badha", "up", "zyada")) return r("BRIGHTNESS", "up");
            // "brightness 50 karo" — bare number bhi percent hai
            java.util.regex.Matcher bm = java.util.regex.Pattern
                    .compile("\\b(\\d{1,3})\\b").matcher(sn);
            if (bm.find() && !has(s, "kitni", "kitna", "batao", "kya hai", "hai kya"))
                return r("BRIGHTNESS", "percent:" + clampPercent(bm.group(1)));
            if (has(s, "kitni", "kitna", "batao", "kya hai", "hai kya", "kholo", "open"))
                return r("BRIGHTNESS", "info");
            return r("BRIGHTNESS", s.equals("brightness") ? "info" : "up");
        }

        // ---- 5) alarm / timer ----
        if (hasWord(s, "alarm") || (has(s, "uthao", "jagao", "utha do", "jaga do",
                        "utha dena", "jaga dena", "utha dijiye")
                && has(s, "baje", "subah", "shaam"))) {
            if (has(s, "baad")) { // "30 minute baad alarm" = timer
                int sec = parseTimerSeconds(s);
                if (sec > 0) return r("TIMER", String.valueOf(sec));
                return r("TIMER_ASK");
            }
            int[] t = parseAlarmTime(s);
            if (t != null)
                return r("ALARM", String.valueOf(t[0]), String.valueOf(t[1]), "");
            return r("ALARM_ASK");
        }
        if (hasWord(s, "timer")) {
            int sec = parseTimerSeconds(s);
            if (sec > 0) return r("TIMER", String.valueOf(sec));
            return r("TIMER_ASK");
        }

        // ---- info ----
        if (has(s, "time table", "timetable"))
            return r("WEB_SEARCH", "time table");
        if (has(s, "aaj ka news", "aaj ki khabar", "news batao",
                "khabar batao", "share market", "sone ka bhav",
                "chandi ka bhav", "dollar ka rate", "petrol ka bhav",
                "diesel ka bhav"))
            return r("WEB_SEARCH", s.replaceAll(
                    "\\b(batao|kaisa hai|kya hai|aaj ka|aaj ki)\\b", " ")
                    .replaceAll("\\s+", " ").trim());
        if (has(s, "photo dikhao", "photos dikhao", "tasveer dikhao",
                "meri photo", "gallery dikhao"))
            return openApp("gallery");
        if (hasWord(s, "meeting") && has(s, "lagao", "rakho", "set karo")) {
            int[] mt = parseAlarmTime(s);
            if (mt != null) return r("REMINDER",
                    String.valueOf(mt[0]), String.valueOf(mt[1]), "meeting");
            return r("REMINDER_ASK", "meeting");
        }
        if (has(s, "samay", "time kya", "kitne baje", "time batao", "samay batao")) return r("TIME");
        if (has(s, "tarikh", "tareekh", "date kya", "date batao",
                "tarikh batao", "aaj kya din", "aaj ka din", "din kya",
                "kaun sa din", "kaunsi tarikh", "what day", "aaj din"))
            return r("DATE");
        if (hasWord(s, "charging") || has(s, "charge ho raha", "charge ho rahi"))
            return r("BATTERY");
        if (hasWord(s, "battery")) return r("BATTERY");
        if (hasWord(s, "storage", "ram") || has(s, "space kitna", "memory kitni")) return r("STORAGE");

        // ---- fun ----
        if (hasWord(s, "joke")) return r("JOKE");
        if (hasWord(s, "shayari")) return r("SHAYARI");
        if (has(s, "coin toss", "coin uchhalo", "coin phenko",
                "sikka uchhalo", "sikka phenko", "sikka toss")
                || s.equals("coin") || s.equals("sikka")) return r("COIN");
        if (hasWord(s, "dice", "paasa", "pasa")) return r("DICE");
        // "15 ka table sunao" (v7.21)
        {
            java.util.regex.Matcher tm = java.util.regex.Pattern
                    .compile("\\b(\\d{1,3})\\s*(?:ka|ki)?\\s*table\\b")
                    .matcher(s);
            if (tm.find()) {
                int n = Integer.parseInt(tm.group(1));
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i <= 10; i++) {
                    if (i > 1) sb.append(", ");
                    sb.append(n * i);
                }
                return r("CALC_RESULT", sb.toString(), "",
                        n + " ka table");
            }
        }

        // ---- 12) calculator chain ----
        Result calc = tryCalc(s);
        if (calc != null) return calc;

        // ---- SMS compose ----
        if (has(s, "sms", "message bhejo", "message karo", "message likho")) {
            if (number.length() >= 10) return r("SMS_NUMBER", number);
            return r("SMS_COMPOSE");
        }

        // ---- voice fallback: galat suna keyword, paas wala matlab ----
        String kw = fuzzyKeyword(s, "torch", "timer", "alarm", "gana", "camera");
        if (kw != null) {
            switch (kw) {
                case "torch": return r("TORCH", has(s, "band", "off") ? "off" : "on");
                case "timer": {
                    int sec = parseTimerSeconds(s);
                    return sec > 0 ? r("TIMER", String.valueOf(sec)) : r("TIMER_ASK");
                }
                case "alarm": {
                    int[] t = parseAlarmTime(s);
                    return t != null ? r("ALARM", String.valueOf(t[0]),
                            String.valueOf(t[1]), "") : r("ALARM_ASK");
                }
                case "gana": return r("SONG_ASK");
                case "camera": return r("CAMERA");
            }
        }


        // ---- known song / type + chalao = gana, app nahi ----
        // ("bhajan chalao", "kesariya chalao" app kholne na jaye)
        if (has(s, "chalao", "lagao", "bajao", "play", "sunao")) {
            String name = strip(s);
            boolean known = !SongPicker.categoryFromText(s).isEmpty();
            if (!known && !name.isEmpty()) {
                for (String c : new String[]{"old","new","bhajan","lofi","punjabi","romantic"})
                    for (String n : SongPicker.list(c))
                        if (n.equalsIgnoreCase(name)
                                || (name.contains(" ") && n.toLowerCase(Locale.ROOT)
                                        .startsWith(name + " "))
                                || name.contains(n.toLowerCase(Locale.ROOT))) known = true;
            }
            if (known && !name.isEmpty())
                return r("YOUTUBE_SEARCH", smartSongQuery(name), "play", "");
        }

        // ---- video/news/match chalao = YouTube search, app dhundhna nahi ----
        if (has(s, "chalao", "lagao", "play", "sunao")
                && hasWord(s, "video", "videos", "news", "match", "comedy", "movie", "film")) {
            String q = cleanQuery(s, "google", "youtube");
            if (isVagueQuery(q)) return r("SONG_ASK");
            return r("YOUTUBE_SEARCH", q, "play", "");
        }
        // ---- generic open app by name ----
        if (has(s, OPEN_VERBS)) {
            String name = strip(s);
            // "koi app kholo" / "ek app kholo": "koi/ek" app ka naam
            // nahi hai — phone me woh app dhundhna ajeeb hai, dimag
            // poochega kaun si app.
            // "g18 channel kholo" / "sumit profile kholo": channel/profile
            // app ka naam nahi hai — context brain dega, warna dimag.
            if (name.matches(".*\\b(channel|group|profile)$"))
                return r("UNKNOWN", raw.trim());
            if (!name.isEmpty() && !stripVague(name).isEmpty()
                    && !name.matches("ek|koi|kuch|mera|meri|apna|apni"))
                return r("OPEN_APP_BY_NAME", name);
            if (!name.isEmpty()) return r("UNKNOWN", raw.trim());
        }

        // ---- explicit search / questions -> web ----
        if (has(s, "search karo", "search kar do", "google par", "google karo")
                || s.equals("search") || s.startsWith("search ")
                || s.startsWith("google search ")) {
            String q = cleanQuery(s, "google");
            if (isVagueQuery(q)) return r("SEARCH_ASK");
            return r("WEB_SEARCH", q);
        }
        if (has(s, "kya hai", "kaun hai", "kab hai", "kahan hai", "kyun", "kaise",
                "khabar", "news", "batao ki", "kya hota", "matlab")) {
            // "ye kya hai" / "kaun hai wo": asal topic hi nahi hai —
            // garbage search ki jagah UNKNOWN (dimag saaf sawal poochega)
            String topic = s.replaceAll("\\b(ye|yeh|wo|woh|kya|hai|hain|kaun|kab|"
                    + "kahan|kyun|kaise|batao|dikhao|matlab|hota|hoti|ki|ka|ke)\\b", " ")
                    .replaceAll("\\s+", " ").trim();
            if (topic.isEmpty()) return r("UNKNOWN", raw.trim());
            // "mera dost kaun hai" / "tumhe gana pasand hai kya": personal
            // sawal ka jawab dimag dega, web search me jumla nahi jayega.
            if (hasWord(s, "tum", "tumhe", "tumhara", "aap", "mera", "meri", "mujhe"))
                return r("UNKNOWN", raw.trim());
            // v7.5: sawal dimag ke paas, search sirf bole par.
            return r("UNKNOWN", raw.trim());
        }

        return r("UNKNOWN", raw.trim());
    }

    private static final java.util.concurrent.atomic.AtomicInteger
            STORY_TURN = new java.util.concurrent.atomic.AtomicInteger();
    private static final String[] STORIES = {
        "Boss, ek chhoti si kahani: ek chidiya roz ek boond paani "
            + "lati thi, aur dheere-dheere poora ghada bhar gaya. "
            + "Matlab chhoti mehnat roz karo, kaam ban jayega.",
        "Boss, ek kisan ne beej boya aur roz paani diya. Mausam "
            + "badla, par woh ruka nahi. Fasal sabse achhi hui. "
            + "Sabr aur mehnat hi asal jeet hai.",
        "Boss, ek dost ne dusre ko mushkil me saath diya, bina "
            + "kuch mange. Saalon baad wahi dost uske kaam aaya. "
            + "Achhai kabhi bekaar nahi jati."};

    /** Aam sawal/baatcheet ka offline jawab (v7.7): dimag
     *  (Gemini) pehle soch kar jawab dega, ye bina-net/key wala
     *  fallback hai (MainActivity offlineFallback). Na mile to
     *  null. Command wale jumle yahan kabhi nahi. */
    public static Result knowledgeChat(String s) {
        if (has(s, "message karo", "message bhejo", "call karo",
                "kholo", "chalao", "search karo", "bhejo"))
            return null;
        if (has(s, "main kaun hoon", "main kaun hu", "who am i"))
            return r("NAME_QUERY");
        if (has(s, "meri umar", "meri age", "my age"))
            return r("CHAT", "Boss, aapki umar mujhe nahi pata. "
                    + "Boliye to yaad rakh lungi: yaad rakho meri umar ...");
        if (has(s, "tum bahut sundar", "tum sundar ho", "you are beautiful",
                "tum bahut pyari", "tum pyari ho"))
            return r("CHAT", "Hayee Boss, sharma gayi main! "
                    + "Shukriya, aap bhi bahut achhe ho.");
        if (s.equals("shabash") || s.equals("wah") || has(s, "shabash siri"))
            return r("CHAT", "Shukriya Boss! Aur koi kaam boliye, "
                    + "turant kar dungi.");
        if (has(s, "kahani sunao", "kahani batao", "story sunao",
                "kahani aur", "aur kahani",
                "tell me a story", "ek kahani"))
            return r("CHAT", STORIES[Math.floorMod(
                    STORY_TURN.getAndIncrement(), STORIES.length)]);
        if (has(s, "sing a song", "sing for me", "gana gao", "gaana gao"))
            return r("SONG_AUTO");
        if (s.equals("bye") || s.equals("alvida") || s.equals("tata"))
            return r("CHAT", "Bye Boss! Jab chahiye, Hey Siri bol dijiyega.");
        // sthir jaankari (badalne wali nahi)
        if (has(s, "rajdhani") && has(s, "bharat", "india", "desh")
                && has(s, "kya", "kaun", "kahan", "batao", "name"))
            return r("CHAT", "Boss, Bharat ki rajdhani New Delhi hai.");
        if (has(s, "pradhan mantri kaun", "prime minister kaun",
                "prime minister of india", "pm kaun hai", "pm of india"))
            return r("CHAT", "Boss, Bharat ke Pradhan Mantri "
                    + "Narendra Modi hain.");
        if (has(s, "taj mahal") && has(s, "kahan", "where"))
            return r("CHAT", "Boss, Taj Mahal Agra, Uttar Pradesh me hai.");
        if (has(s, "paani ka formula", "pani ka formula",
                "formula of water", "water formula"))
            return r("CHAT", "Boss, paani ka formula H2O hai.");
        if (has(s, "rashtriya gaan", "national anthem"))
            return r("CHAT", "Boss, Bharat ka Rashtriya Gaan "
                    + "Jana Gana Mana hai.");
        if (has(s, "rashtriya geet", "national song"))
            return r("CHAT", "Boss, Bharat ka Rashtriya Geet "
                    + "Vande Mataram hai.");
        if (has(s, "rashtriya pashu", "national animal"))
            return r("CHAT", "Boss, Bharat ka Rashtriya Pashu "
                    + "Bengal Tiger hai.");
        if (has(s, "rashtriya pakshi", "national bird"))
            return r("CHAT", "Boss, Bharat ka Rashtriya Pakshi Mor hai.");
        if (has(s, "rashtriya phool", "national flower"))
            return r("CHAT", "Boss, Bharat ka Rashtriya Phool Kamal hai.");
        if (has(s, "suraj kahan se nikalta", "suraj kis disha",
                "sun rise direction"))
            return r("CHAT", "Boss, suraj purab disha se nikalta hai.");
        // naap-tol badlav
        if (has(s, "ghante me kitne minute", "ghanta me kitne minute",
                "hour me kitne minute", "minutes in an hour"))
            return r("CHAT", "Boss, ek ghante me 60 minute hote hain.");
        if (has(s, "minute me kitne second", "minutes me kitne second",
                "seconds in a minute"))
            return r("CHAT", "Boss, ek minute me 60 second hote hain.");
        if (has(s, "din me kitne ghante", "day me kitne ghante",
                "hours in a day"))
            return r("CHAT", "Boss, ek din me 24 ghante hote hain.");
        if (has(s, "hafte me kitne din", "week me kitne din",
                "days in a week"))
            return r("CHAT", "Boss, ek hafte me 7 din hote hain.");
        if (has(s, "saal me kitne mahine", "year me kitne month",
                "months in a year"))
            return r("CHAT", "Boss, ek saal me 12 mahine hote hain.");
        if (has(s, "kilo me kitne gram", "kg me kitne gram",
                "grams in a kg"))
            return r("CHAT", "Boss, ek kilo me 1000 gram hote hain.");
        if (has(s, "litre me kitne ml", "liter me kitne ml",
                "ml in a litre"))
            return r("CHAT", "Boss, ek litre me 1000 ml hote hain.");
        if (has(s, "lakh me kitne hazaar", "lakh me kitne hazar"))
            return r("CHAT", "Boss, ek lakh me 100 hazaar hote hain.");
        if (has(s, "aadha kilo"))
            return r("CHAT", "Boss, aadha kilo matlab 500 gram.");
        if (has(s, "sabse bada desh", "largest country"))
            return r("CHAT", "Boss, duniya ka sabse bada desh "
                    + "kshetrafal me Russia hai.");
        if (has(s, "chand par pehle", "moon par pehle",
                "first man on moon"))
            return r("CHAT", "Boss, chand par pehle Neil Armstrong "
                    + "gaye the, 1969 me.");
        if (has(s, "dp badlo", "profile photo badlo", "dp change"))
            return r("CHAT", "Boss, DP badalne ke liye WhatsApp ya "
                    + "Instagram ki profile me jaakar photo par tap "
                    + "karo. Boliye to app khol dun?");
        if (has(s, "naam badlo mera", "mera naam badlo"))
            return r("CHAT", "Boss, naya naam boliye jaise: "
                    + "mera naam Rahul hai, yaad rakho.");
        if (has(s, "km me kitne meter", "kilometer me kitne meter",
                "meters in a km"))
            return r("CHAT", "Boss, ek kilometer me 1000 meter hote hain.");
        return null;
    }

    /** Screen par dikh rahe naam ko tap karna: "isme se bank of
     *  india ko tap kare", "papa par click karo", "tap karo papa",
     *  "isme se papa kholo". Naam saaf na mile to null. */

    /** Raw text me se emoji nikalo (note me wahi lagega). */
    static String extractEmoji(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        raw.codePoints().forEach(cp -> {
            if (cp >= 0x1F000 || (cp >= 0x2600 && cp <= 0x27BF)
                    || cp == 0xFE0F || cp == 0x200D)
                sb.appendCodePoint(cp);
        });
        return sb.toString().trim();
    }

    /** Schedule command (v7.15): samay + andar wala kaam.
     *  "5 minute baad papa ko hi message bhejna",
     *  "papa ko call karna 1 ghante baad", "kal subah 9 baje
     *  gana chalana", "1 hafte/mahine baad ...". Max 1 mahina. */
    static Result scheduleCommand(String s0) {
        String s = hindiNumbersReplace(s0);
        if (has(s, "yaad dilao", "yaad dilana", "alarm"))
            return null;
        String unit = "(second|minute|min|ghanta|ghante|hour|din|"
                + "hafte|hafta|week|mahina|mahine|month)";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(?:schedule (?:karo|kar do) )?(\\d+) "
                        + unit + " baad (.+)$").matcher(s);
        long delay = -1; String inner = ""; String label = "";
        if (m.find()) {
            delay = unitSeconds(m.group(2))
                    * Long.parseLong(m.group(1));
            inner = m.group(3); label = m.group(1) + " "
                    + m.group(2) + " baad";
        } else {
            m = java.util.regex.Pattern.compile("^(.+?) (\\d+) "
                    + unit + " baad"
                    + "(?: (bhejna|bhejo|karna|karo|lagana|lagao"
                    + "|kholna|kholo|chalana|chalao))?$")
                    .matcher(s);
            if (m.find() && has(m.group(1), "message", "call",
                    "gana", "video", "bhejo", "karo", "kholo",
                    "chalao", "lagao", "bhejna", "karna")) {
                delay = unitSeconds(m.group(3))
                        * Long.parseLong(m.group(2));
                inner = m.group(1) + (m.group(4) == null ? ""
                        : " " + m.group(4));
                label = m.group(2) + " " + m.group(3) + " baad";
            }
        }
        if (delay < 0) {
            m = java.util.regex.Pattern.compile(
                    "^(kal|parson) (subah |shaam |raat |dopahar )?"
                    + "(\\d{1,2})(?::(\\d{2}))? baje (.+)$")
                    .matcher(s);
            if (m.find()) {
                int h = Integer.parseInt(m.group(3));
                int min = m.group(4) == null ? 0
                        : Integer.parseInt(m.group(4));
                String part = m.group(2) == null ? ""
                        : m.group(2).trim();
                if ((part.equals("shaam") || part.equals("raat")
                        || part.equals("dopahar")) && h < 12)
                    h += 12;
                java.util.Calendar c =
                        java.util.Calendar.getInstance();
                c.add(java.util.Calendar.DAY_OF_YEAR,
                        m.group(1).equals("parson") ? 2 : 1);
                c.set(java.util.Calendar.HOUR_OF_DAY, h);
                c.set(java.util.Calendar.MINUTE, min);
                c.set(java.util.Calendar.SECOND, 0);
                delay = (c.getTimeInMillis()
                        - System.currentTimeMillis()) / 1000;
                inner = m.group(5);
                label = m.group(1) + " " + h + ":"
                        + String.format("%02d", min) + " baje";
            }
        }
        if (delay < 5 || inner == null) return null;
        if (delay > 30L * 24 * 3600) delay = 30L * 24 * 3600;
        inner = inner.trim()
                .replaceAll("\\bbhejna hai\\b", "bhejo")
                .replaceAll("\\bbhejna\\b", "bhejo")
                .replaceAll("\\bkarna hai\\b", "karo")
                .replaceAll("\\bkarna\\b", "karo")
                .replaceAll("\\blagana\\b", "lagao")
                .replaceAll("\\bkholna\\b", "kholo")
                .replaceAll("\\bchalana\\b", "chalao")
                .replaceAll("\\s+", " ").trim();
        if (inner.isEmpty() || inner.split(" ").length < 2
                || inner.contains("?")) return null;
        return r("SCHEDULE", String.valueOf(delay), inner, label);
    }
    private static long unitSeconds(String u) {
        switch (u) {
            case "second": return 1;
            case "minute": case "min": return 60;
            case "ghanta": case "ghante": case "hour": return 3600;
            case "din": return 86400;
            case "hafte": case "hafta": case "week":
                return 7 * 86400;
            default: return 30L * 86400; // mahina
        }
    }

    private static Result tapCommand(String s) {
        String t = s.replaceFirst(
                "^(isme se|usme se|isme|usme|is me se|us me se|screen par|"
                        + "yahan se|wahan se) ", "").trim();
        String target = null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "^(.+?)(?: ko| par| pe| wale ko| wali ko| wala| wali)? "
                        + "(?:tap|click|dabao|dabana|daba do)"
                        + "(?: karo| kare| kar do| karna| kar)?$")
                .matcher(t);
        if (m.matches()) target = m.group(1).trim();
        if (target == null) {
            m = java.util.regex.Pattern.compile(
                    "^(?:tap|click|dabao) (?:karo |kare |kar do )?"
                            + "(?:us |is |ye |yeh |wo |woh )?(.+)$")
                    .matcher(t);
            if (m.matches()) target = m.group(1).trim();
        }
        if (target == null && !t.equals(s)) {
            // "isme se papa kholo" — isme/usme bola matlab khuli app
            // ke andar wala naam, nayi app nahi.
            m = java.util.regex.Pattern.compile(
                    "^(.+?)(?: ko| ki chat| ka channel)? "
                            + "(?:kholo|khol do|open karo)$").matcher(t);
            if (m.matches()) target = m.group(1).trim();
        }
        if (target == null) return null;
        target = target.replaceAll(
                "\\s+(ko|par|pe|wala|wali|wale|chat|channel|button)$", "")
                .trim();
        if (target.isEmpty() || target.split(" ").length > 6
                || target.matches("ye|yeh|wo|woh|is|us|wahi|koi|kuch|ek|"
                        + "app|screen|upar|neeche"))
            return null;
        if (target.equals("send")) return r("SEND_NOW");
        return r("CLICK_TEXT", target);
    }

    /** Naam kisi mashhoor app ka hai? Brain context ke liye:
     *  khuli app me "youtube kholo" nayi app hai, "papa kholo"
     *  andar wali chat hai. */
    static boolean isKnownAppName(String name) {
        if (name == null) return false;
        String n = normalize(name);
        if (APPS.containsKey(n)) return true;
        for (String alias : APPS.keySet())
            if (hasWord(n, alias)) return true;
        return false;
    }

    /** Screen wala kaam (v7.5): like / reel kholkar like / comment /
     *  share / save / unsubscribe. App ka naam bola ho to wahi app,
     *  na bola ho to arg2 khali — brain khuli app chipkayega, reel
     *  ho to Instagram, video ho to YouTube khud samjhega.
     *  label = naam (comment me naam + "\n" + likhna kya hai). */
    private static Result screenActionCommand(String s) {
        // "share market" topic hai, share dabana nahi (v7.8)
        if (has(s, "share market")) return null;
        // Subscribe + shorts like ek command hai (v7.9): like
        // akela jeetkar subscribe gayab na kare.
        if ((hasWord(s, "subscribe") || hasWord(s, "unsubscribe"))
                && !shortsSecondAction(s).isEmpty()
                && (hasWord(s, "shorts", "short")))
            return null; // appInner subscribe/unsubscribe sambhalega
        String app = hasWord(s, "instagram") ? "instagram"
                : hasWord(s, "facebook") ? "facebook"
                : hasWord(s, "youtube") ? "youtube"
                : hasWord(s, "telegram") ? "telegram"
                : hasWord(s, "whatsapp") ? "whatsapp" : "";
        boolean imperative = has(s, "karo", "kar do", "kar dena",
                "karna hai", "karna hoga",
                "dabao", "likho", "bhejo", "sakti", "sakte", "kar lo",
                "this", "dekho", "chalao", "kholo", "open", "play")
                || s.startsWith("unsubscribe ") || s.startsWith("like ")
                || hasWord(s, "dislike")
                || s.startsWith("save ") || s.startsWith("share ")
                || s.startsWith("comment ");
        // Story / Shorts kholna (v7.7): "story kholo", "shorts chalao"
        if (hasWord(s, "story", "stories")
                && has(s, "kholo", "khol", "open", "dekho", "chalao",
                        "play", "dikhao")
                && !hasWord(s, "like", "dislike", "comment",
                        "share", "save")
                && !has(s, "kahani")) {
            String nm = screenTargetName(s, app);
            return r("SCREEN_ACTION", "story_open",
                    app.isEmpty() ? "instagram" : app,
                    validInnerName(nm) ? nm : "");
        }
        // "shorts chalao aur like karo" shorts_like hai,
        // sirf kholkar rukna nahi (v7.21).
        if (hasWord(s, "shorts")
                && has(s, "kholo", "khol", "open", "dekho", "chalao",
                        "play", "dikhao", "lagao", "laga do")
                && !hasWord(s, "like", "dislike", "comment",
                        "share", "save"))
            return r("SCREEN_ACTION", "shorts_open", "youtube", "");
        // Unsubscribe: "tseries ko unsubscribe karo" (app-naam na
        // ho tab bhi YouTube hi matlab hai).
        if (hasWord(s, "unsubscribe") && imperative) {
            // "unsubscribe karke like wapas le lo" (v7.14): channel
            // 'wapas le lo' nahi hai — naam pichla channel hai,
            // dusra kaam like wapas lena hai.
            String second = shortsSecondAction(s);
            String name = extractProfileName(s, "youtube");
            if (validInnerName(name)
                    && !hasWord(name, "wapas", "like", "dislike",
                            "shorts", "short"))
                return r("YOUTUBE_UNSUBSCRIBE", name, second, "");
            return r("YOUTUBE_UNSUBSCRIBE", "", second, "");
        }
        boolean reel = hasWord(s, "reel", "reels");
        String verb = null;
        if (hasWord(s, "dislike")) verb = "dislike";
        else if (hasWord(s, "like") && imperative) verb = "like";
        else if (hasWord(s, "comment")
                && (imperative || has(s, "likho"))) verb = "comment";
        else if (hasWord(s, "share") && imperative
                && !hasWord(s, "location", "screenshot")) verb = "share";
        else if (hasWord(s, "save") && imperative
                && !hasWord(s, "number", "note", "notes", "contact",
                        "naam")) verb = "save";
        if (verb == null) {
            // Sirf reel kholna: "reel kholo", "modi ki reel chalao"
            if (reel && has(s, "kholo", "khol", "open", "chalao",
                    "dikhao", "play", "lagao", "laga do", "bajao",
                    "dekho", "sunao")) {
                String name = screenTargetName(s, app);
                return r("SCREEN_ACTION", "reel_open",
                        app.isEmpty() ? "instagram" : app,
                        validInnerName(name) ? name : "");
            }
            return null;
        }
        String name = screenTargetName(s, app);
        if (!validInnerName(name)) name = "";
        String act = verb;
        if (hasWord(s, "shorts", "short")
                && (verb.equals("like") || verb.equals("dislike")))
            act = "shorts_" + verb;
        else if (reel) act = "reel_" + verb;
        else if ((hasWord(s, "post")
                    || (!name.isEmpty()
                        && (app.equals("instagram")
                            || app.equals("facebook"))))
                && (verb.equals("like") || verb.equals("save")
                    || verb.equals("comment")))
            act = "post_" + verb;
        else if (!name.isEmpty() && hasWord(s, "video")
                && (verb.equals("like") || verb.equals("dislike")))
            act = "video_" + verb;
        String label = name;
        if (verb.equals("comment")) {
            String text = commentText(s);
            label = name + "\n" + text;
        } else if (verb.equals("share") && name.isEmpty()) {
            // "papa ko share karo" me papa naam hai (upar nikal
            // aaya hoga); "ye video share karo" me naam nahi hai.
            label = "";
        }
        if (app.isEmpty() && reel) app = "instagram";
        if (app.isEmpty() && (act.startsWith("video_")
                || act.startsWith("shorts_"))) app = "youtube";
        return r("SCREEN_ACTION", act, app, label);
    }

    /** "reel play karo aur like karo" EK hi screen kaam hai
     *  (reel kholkar like), do alag kaam nahi (v7.21 screenshot:
     *  do hisse ek saath chal pade, pehle "pehle se like hai"
     *  phir ulta "Reel nahi ho paya"). Poora jumla reel/post/
     *  shorts/video + verb bane aur har hissa kholna ya wahi
     *  verb ho, to compound splitter use na baante.
     *  Dusra alag verb ("... aur share karo") ho to false —
     *  woh sach me do kaam hain, ek-ek karke honge. */
    static boolean isSingleScreenJob(String raw) {
        if (raw == null) return false;
        Result whole = parse(raw);
        if (!whole.action.equals("SCREEN_ACTION")) return false;
        String verb = screenVerb(whole.arg);
        if (!(verb.equals("like") || verb.equals("dislike")
                || verb.equals("comment") || verb.equals("share")
                || verb.equals("save"))) return false;
        if (!whole.arg.contains("_")) return false;
        String[] parts = raw.split(
                "(?i)\\s+(?:aur phir|uske baad|phir|aur|और|फिर)\\s+");
        if (parts.length < 2) return false;
        for (String part : parts) {
            Result pr = parse(part.trim());
            if (pr.action.equals("OPEN_APP")
                    || pr.action.equals("OPEN_APP_BY_NAME")) continue;
            if (!pr.action.equals("SCREEN_ACTION")) return false;
            String pv = screenVerb(pr.arg);
            if (!pv.equals("open") && !pv.equals(verb)) return false;
        }
        return true;
    }
    private static String screenVerb(String act) {
        if (act == null) return "";
        if (act.equals("share_person")) return "share";
        int i = act.lastIndexOf('_');
        return i >= 0 ? act.substring(i + 1) : act;
    }

    /** Screen kaam ka naam: "modi ki reel like karo" -> modi,
     *  "rahul sharma ki post par comment karo" -> rahul sharma,
     *  "papa ko share karo" -> papa. Na mile to "". */
    private static String screenTargetName(String s, String app) {
        String[] pats = {
            "(.+?) (?:ki|ka|ke) (?:reel|reels|post|video|photo|story|stories)"
                + "(?: par| pe)? (?:kholo|khol|open|chalao|like|"
                + "comment|share|save|dekho).*$",
            "(.+?) (?:ki|ka|ke) (?:reel|reels|post|video|photo|story|stories).*$",
            "(?:instagram|facebook|youtube|telegram|whatsapp)"
                + " (?:par|mein|pe) (.+?) (?:ki|ka|ke) "
                + "(?:reel|reels|post|video|photo).*$",
            "(.+?) ko (?:share|like|comment|save).*$",
            "(?:share|like) (?:karo|kar do|kar dena) (.+?) ko$",
        };
        for (String p : pats) {
            java.util.regex.Matcher m =
                    java.util.regex.Pattern.compile(p).matcher(s);
            if (m.find()) {
                String n = cleanInnerName(m.group(1));
                // "ye video share karo" / "is reel ko like karo":
                // ye/is naam nahi hai.
                n = n.replaceAll("^(ye|yeh|wo|woh|is|us|isi|usi)\\b\\s*",
                        "").trim();
                if (!n.isEmpty() && n.split(" ").length <= 4
                        && !APPS.containsKey(n))
                    return n;
            }
        }
        return "";
    }

    /** Comment me likhna kya hai: "comment karo nice video" ->
     *  nice video; "comment me bahut achha likho" -> bahut achha.
     *  Sirf "comment karo" ho to "" (app poochhegi). */
    private static String commentText(String s) {
        String[] pats = {
            "comment (?:karo|kar do|kar dena) (.+)$",
            "comment (?:mein|me) (.+?) likho$",
            "comment likho (.+)$",
            "(.+?) comment (?:karo|kar do)$",
        };
        for (String p : pats) {
            java.util.regex.Matcher m =
                    java.util.regex.Pattern.compile(p).matcher(s);
            if (m.find()) {
                String t = m.group(1).trim()
                        .replaceAll("\\s+(karo|kar do|likho)$", "")
                        .trim();
                // Naam wala hissa text nahi hai:
                // "modi ki reel par comment karo" -> text khali.
                if (t.isEmpty() || t.matches(
                        ".*\\b(reel|reels|post|video|photo|par|pe)\\b.*")
                        && !p.startsWith("comment"))
                    continue;
                if (t.matches("karo|kar|do|likho|par|pe|is|ye|yeh"))
                    continue;
                return t;
            }
        }
        return "";
    }

    /** Status/story me likhna kya hai (v7.41):
     *  "status lagao good morning" / "status me good morning
     *  likhkar lagao" / "good morning status par lagao" /
     *  "whatsapp par status lagao" (text khali). App ka naam aur
     *  filler text me kabhi nahi ghusega. */
    static String statusText(String s, String word) {
        String[] pats = {
            word + " (?:mein|me|par|pe) (.+?) "
                    + "(?:likhkar|likh kar|likho) "
                    + "(?:lagao|dalo|laga do|dal do|banao).*$",
            word + " (?:lagao|dalo|laga do|dal do|banao|post karo)"
                    + "[: ]+(.+)$",
            "(.+?) " + word + " (?:par|pe|mein|me) "
                    + "(?:lagao|dalo|laga do|dal do|banao).*$",
        };
        for (String p : pats) {
            java.util.regex.Matcher m =
                    java.util.regex.Pattern.compile(p).matcher(s);
            if (!m.find()) continue;
            String t = m.group(1).trim()
                    .replaceAll("\\b(whatsapp|instagram|facebook|"
                            + "par|pe|mein|me|karo|kar do|please|"
                            + "boss|photo|tasveer|image)\\b", " ")
                    .replaceAll("\\s+", " ").trim();
            if (!t.isEmpty() && t.split(" ").length <= 12
                    && !t.matches("lagao|dalo|banao|karo"))
                return t;
        }
        return "";
    }

    /** App ke andar ka exact kaam: Telegram channel/group, Instagram
     *  profile, WhatsApp chat, YouTube channel ka latest video.
     *  Naam "G18" jaisa chhota/number wala bhi chalega. Na mile to null. */
    private static Result appInnerCommand(String s) {
        // v7.50: app ka naam bola = wahi app khule, uske andar ka
        // kaam agent kare. YouTube/Google search kabhi nahi.
        // "DigiLocker open karo aur dekho kaun se document hain",
        // "app open karo DigiLocker aur document batao",
        // "CapCut open karo aur video trim karo" (installed naam
        // MainActivity list se milayega).
        {
            boolean openVerb = has(s, "kholo", "khol", "open", "chalao",
                    "launch", "start");
            boolean innerTask = has(s, "dekho", "batao", "dikhao",
                    "document", "id", "trim", "edit", "like", "follow",
                    "search", "dhundho", "padho", "check karo", "karo");
            if (openVerb && innerTask
                    && (has(s, " aur ", " phir ", " usme", " isme")
                        || hasWord(s, "document"))) {
                // Known app (youtube song wala raasta alag hai)
                for (String alias : APPS.keySet()) {
                    if (alias.equals("youtube") || alias.equals("google")
                            || alias.equals("chrome")
                            || alias.equals("browser")) continue;
                    if (hasWord(s, alias)) {
                        // Sirf kholna ho to aam OPEN_APP aage chalega;
                        // dusra kaam saaf ho tabhi APP_AGENT.
                        String rest = strip(s, alias);
                        if (has(rest, "dekho", "batao", "dikhao",
                                "document", "trim", "edit", "padho",
                                "check", "search", "dhundho"))
                            return r("APP_AGENT", alias, s,
                                    APPS.get(alias)[1]);
                    }
                }
                // Unknown installed app: "X app open karo aur ..."
                // / "app open karo X aur ..." — naam 1-3 shabd.
                java.util.regex.Matcher gm = java.util.regex.Pattern
                    .compile("^(?:app (?:open karo|kholo|khol do) )?"
                            + "(.+?)(?: app)? (?:open karo|kholo|khol do|"
                            + "open kar do) (?:aur|phir) (.+)$")
                    .matcher(s);
                if (gm.matches()) {
                    String name = strip(gm.group(1), "app", "mera",
                            "meri", "ye", "yeh", "wo", "woh");
                    if (!name.isEmpty()
                            && name.split(" ").length <= 3
                            && !isVagueQuery(name)
                            && !hasWord(name, "gana", "song", "video",
                                    "torch", "alarm", "call", "message"))
                        return r("APP_AGENT", name, s, name);
                }
            }
            // Bina "aur" ke bhi: "digilocker me mere document batao"
            if (hasWord(s, "digilocker")
                    && has(s, "document", "id", "dekho", "batao",
                            "dikhao", "padho"))
                return r("APP_AGENT", "digilocker", s, "DigiLocker");
        }
        // Story/status lagana (v7.41): sirf app kholkar nahi
        // rukegi — text nikalo, editor kholo, likho, "laga dun?"
        // poochhkar hi bhejo. Photo bola ho to gallery khulegi,
        // photo Boss khud chunega (galat photo kabhi nahi).
        if (hasWord(s, "story")
                && has(s, "lagao", "dalo", "banao", "laga do",
                        "dal do", "post karo"))
            return r("STATUS_POST", statusText(s, "story"),
                    "instagram",
                    hasWord(s, "photo", "tasveer", "image")
                            ? "photo" : "text");
        if (hasWord(s, "status")
                && has(s, "lagao", "dalo", "banao", "laga do",
                        "dal do", "post karo"))
            return r("STATUS_POST", statusText(s, "status"),
                    "whatsapp",
                    hasWord(s, "photo", "tasveer", "image")
                            ? "photo" : "text");
        // Shopping app ke andar search (v7.7): "amazon par shoes
        // search karo" galat app me search kabhi nahi.
        for (String shop : new String[]{"amazon", "flipkart", "meesho",
                "zomato", "swiggy", "makemytrip", "bookmyshow"}) {
            if (hasWord(s, shop) && has(s, "search", "dhundho", "order",
                    "book", "kharido", "mangao", "dikhao", "dikhana",
                    "chahiye", "lena hai")) {
                String q = cleanQuery(s, shop, "order", "book",
                        "kharido", "mangao", "khana", "se", "from",
                        "ka", "ki", "ke", "karo", "kar");
                if (!q.isEmpty() && !isVagueQuery(q))
                    return r("APP_SEARCH", shop, q, APPS.get(shop)[1]);
                return openApp(shop);
            }
        }
        // Payment/order/book/balance: app khol do, kaam user khud
        // confirm karega — paise wala kaam khud kabhi nahi (v7.7).
        for (String app : new String[]{"phonepe", "paytm", "google pay",
                "gpay", "zomato", "swiggy", "ola", "uber", "irctc",
                "amazon", "flipkart", "meesho"}) {
            if (hasWord(s, app) && has(s, "bhejo", "order", "book",
                    "balance", "dekho", "ticket", "khana", "cab",
                    "paise", "payment")
                    && !has(s, "message", "call", "search"))
                return openApp(app);
        }
        if (has(s, "khana order", "khana mangao", "food order")
                && !has(s, "search", "youtube", "google", "chrome"))
            return openApp("zomato");
        if (has(s, "cab book", "taxi book", "cab bulao", "taxi bulao")
                && !has(s, "search", "youtube", "google", "chrome"))
            return openApp("ola");
        if (has(s, "train ticket", "movie ticket", "flight ticket",
                "ticket book")
                && !has(s, "search", "youtube", "google", "chrome",
                        "chalao"))
            return openApp(has(s, "movie") ? "bookmyshow" : "irctc");
        // v7.5 A-to-Z screen kaam: like/reel/comment/share/save/
        // unsubscribe — app ka naam ho ya na ho, jo bola wahi hoga.
        {
            Result screen = screenActionCommand(s);
            if (screen != null) return screen;
        }
        // Unsubscribe + shorts dislike/like ek command (v7.14):
        // "youtube me @x ko unsubscribe karo aur shorts par dislike"
        if (hasWord(s, "unsubscribe")) {
            String name = extractProfileName(s, "youtube");
            if (validInnerName(name)
                    && !hasWord(name, "wapas", "like", "dislike",
                            "shorts", "short"))
                return r("YOUTUBE_UNSUBSCRIBE", name,
                        shortsSecondAction(s), "");
            return r("YOUTUBE_UNSUBSCRIBE", "",
                    shortsSecondAction(s), "");
        }
        // Aam niyam (v6.5): subscribe bola ho to wahi asal kaam hai —
        // "channel kholo aur subscribe karo" sirf channel kholkar
        // nahi rukega, naam bhi filler saaf karke niklega. Naam
        // pronoun ("ye channel") ho to brain pichli baat se lega.
        if (hasWord(s, "subscribe")) {
            String name = cleanInnerName(strip(
                    s.replace("aaj tak", "aajtak"),
                    "youtube", "subscribe",
                    "channel", "search", "dhundho", "aur", "and", "phir",
                    "uske", "baad", "karke", "kholkar", "shorts", "short",
                    "like", "dislike", "video", "bhi", "par", "ko",
                    "karo", "kar do"));
            name = name.replaceAll("^some\\b", "sms").trim()
                    .replace("aajtak", "aaj tak");
            if (validInnerName(name) && !name.matches(
                    "us|is|usi|isi|mere|meri|mera|apna|apni|wahi|woh|wo|"
                    + "ye|yeh|use|usko|isko|uski|iski|isi channel|ye channel")
                    && !hasWord(name, "torch", "alarm", "timer", "call",
                            "message", "gana", "song", "volume"))
                return r("YOUTUBE_SUBSCRIBE", name,
                        shortsSecondAction(s), "");
            // Dusra alag kaam saath ho ("torch chalao aur subscribe
            // karo") to compound wala niyam pehla kaam chalaye,
            // subscribe uska naam na khaye.
            if (has(s, "torch", "alarm", "timer", "call karo",
                    "message karo", "gana chalao", "volume"))
                return null;
            return r("SUBSCRIBE_ASK");
        }
        // Telegram channel/group: "telegram open karo aur g18 ka
        // channel open karo", "telegram par g18 channel kholo",
        // "g18 ka telegram channel kholo"
        if (hasWord(s, "telegram") && hasWord(s, "channel", "group")) {
            String name = cleanInnerName(strip(s, "telegram", "channel", "group",
                    "search", "dhundho", "aur", "and", "join"));
            if (validInnerName(name))
                return r("TELEGRAM_OPEN", name,
                        hasWord(s, "group") ? "group" : "channel", "");
            return null;
        }
        if (hasWord(s, "telegram") && has(s, "search", "dhundho")) {
            String name = cleanInnerName(strip(s, "telegram", "search", "dhundho", "aur", "and", "join"));
            if (validInnerName(name))
                return r("TELEGRAM_OPEN", name, "channel", "");
            return null;
        }
        // "telegram par g18 kholo" / "telegram par g18 join karo":
        // channel shabd na ho tab bhi naam gayab karke sirf app na khule.
        // Message/call/gana saath ho to woh kaam aage sambhalega.
        if (hasWord(s, "telegram") && has(s, "kholo", "khol", "open", "join")
                && !has(s, "message", "bhejo", "call", "gana", "song",
                        "subscribe", "chat")) {
            // compound ka dusra kaam channel-naam na bane:
            // "telegram kholo aur torch chalao" = sirf Telegram khule
            int sep = s.indexOf(" aur ");
            if (sep > 0 && !has(s.substring(sep + 5), "kholo", "khol", "join"))
                return null;
            String name = cleanInnerName(strip(s, "telegram", "aur", "and", "join"));
            if (validInnerName(name) && !APPS.containsKey(name))
                return r("TELEGRAM_OPEN", name, "channel", "");
            return null;
        }
        // "bjp ke id kharch kar" (v7.28 screenshot): kharch =
        // search galat suna gaya. ID/profile ke saath ho tabhi.
        if ((hasWord(s, "id", "profile") || has(s, "ki id", "ke id"))
                && has(s, "kharch kar", "kharch karo", "kharch")) {
            String nm = knownProfileName(s);
            if (nm.isEmpty()) nm = extractProfileName(
                    s.replace("kharch", "search"), "instagram");
            if (validInnerName(nm))
                return r("INSTAGRAM_PROFILE", nm, "", "");
        }
        // "isme modi ji ..." bina app-naam ke bhi profile search.
        if ((s.startsWith("isme ") || s.startsWith("usme "))
                && !knownProfileName(s).isEmpty()
                && !has(s, "message", "call", "gana", "song", "video"))
            return r("INSTAGRAM_PROFILE", knownProfileName(s), "", "");
        // Instagram profile: "instagram par sumit ki profile kholo",
        // "instagram open karo aur sumit ki profile kholo"
        // v6.3 screenshot: "instagram karo aur usme modi ki id search
        // karo" par naam 'usme modi' ban gaya tha; "tumne abhi search
        // nahi kiya ab instagram me search karo modi ji ki id aur unki
        // id follow karo" par poora jumla naam ban gaya tha. Naam
        // hamesha chhota sahi niklega, follow bola ho to arg2=follow.
        if (hasWord(s, "profile")
                && has(s, "owner", "malik", "sumit yadav")
                && has(s, "kholo", "khol", "open"))
            return r("OWNER_PROFILE_OPEN",
                    "https://www.instagram.com/sumyadav477");
        // v7.5 follow/unfollow aam niyam: app ka naam har baar
        // lena zaruri nahi. "modi ko unfollow karo" = Instagram
        // (unfollow wahi hota hai); facebook/youtube/telegram
        // bola ho to wahi app. Naam badal-badal kar bhi chalega —
        // koi naam set nahi hai. "maine unfollow kar diya hai,
        // phir se follow kar do" me asal kaam phir follow hai.
        if (hasWord(s, "follow", "unfollow")
                && (has(s, "karo", "kar do", "kar dena", "karna",
                        "sakti", "sakte", "kholo", "open", "search",
                        "follow back", "on instagram", "on facebook",
                        "on youtube", "on telegram")
                    || s.matches("^(follow|unfollow) .+")
                    || s.matches(".*\\b(follow|unfollow)$"))) {
            String verb = has(s, "phir se follow", "dobara follow",
                    "follow back") ? "follow"
                    : hasWord(s, "unfollow") ? "unfollow" : "follow";
            if (hasWord(s, "telegram")) {
                String name = extractProfileName(s, "telegram");
                if (validInnerName(name))
                    return r("TELEGRAM_OPEN", name, "channel", "");
                return null;
            }
            if (hasWord(s, "youtube")) {
                String name = extractProfileName(s, "youtube");
                if (validInnerName(name))
                    return r(verb.equals("unfollow")
                            ? "YOUTUBE_UNSUBSCRIBE" : "YOUTUBE_SUBSCRIBE",
                            name);
                return r("SUBSCRIBE_ASK");
            }
            String app = hasWord(s, "facebook") ? "facebook"
                    : "instagram";
            String name = extractProfileName(s, app);
            String action = app.equals("facebook")
                    ? "FACEBOOK_PROFILE" : "INSTAGRAM_PROFILE";
            if (validInnerName(name))
                return r(action, name, verb, "");
            return r(action, "", verb, "");
        }
        // "<naam> ka channel kholo" = YouTube channel (telegram
        // bola ho to upar wala section pehle jeet gaya). Brain
        // context telegram ho to wahi chalega (v7.7).
        if (hasWord(s, "channel")
                && has(s, "kholo", "khol", "open", "dikhao", "chalao")
                && !hasWord(s, "subscribe", "unsubscribe", "telegram")) {
            String name = extractProfileName(s, "youtube");
            if (validInnerName(name)
                    && (hasWord(s, "youtube")
                        || has(s, "ka channel", "ki channel")))
                return r("YOUTUBE_CHANNEL", name);
        }
        // "<naam> ki profile kholo" app-naam bina bhi Instagram hi
        // matlab hai; facebook bola ho to facebook (v7.7).
        if (hasWord(s, "profile")
                && has(s, "kholo", "khol", "open", "dikhao", "search")
                && !has(s, "owner", "malik", "sumit yadav")) {
            String app = hasWord(s, "facebook") ? "facebook"
                    : "instagram";
            String name = extractProfileName(s, app);
            if (validInnerName(name))
                return r(app.equals("facebook")
                        ? "FACEBOOK_PROFILE" : "INSTAGRAM_PROFILE",
                        name, "", "");
        }
        // "<naam> ka instagram kholo": naam gayab karke sirf app
        // khulna galat tha (v7.7). Dusra kaam saath ho to compound.
        if ((hasWord(s, "instagram") || hasWord(s, "facebook"))
                && has(s, "kholo", "khol", "open", "dikhao")
                && !has(s, "message", "chat", "gana", "song", "reel",
                        "story", "torch", "alarm", "call", "search")) {
            String app = hasWord(s, "facebook")
                    && !hasWord(s, "instagram") ? "facebook" : "instagram";
            String name = extractProfileName(s, app);
            if (validInnerName(name) && !APPS.containsKey(name)
                    && has(s, "ka " + app, "ki " + app, "ke " + app))
                return r(app.equals("facebook")
                        ? "FACEBOOK_PROFILE" : "INSTAGRAM_PROFILE",
                        name, "", "");
        }
        if (hasWord(s, "instagram")
                && (hasWord(s, "profile", "id")
                    || has(s, "search", "dhundho"))) {
            String name = extractProfileName(s, "instagram");
            if (validInnerName(name))
                return r("INSTAGRAM_PROFILE", name, "", "");
            return r("INSTAGRAM_PROFILE", "", "", "");
        }
        // Facebook profile: "facebook par papa ki profile kholo"
        if (hasWord(s, "facebook")
                && (hasWord(s, "profile", "id")
                    || has(s, "search", "dhundho"))) {
            String name = extractProfileName(s, "facebook");
            if (validInnerName(name))
                return r("FACEBOOK_PROFILE", name, "", "");
            return r("FACEBOOK_PROFILE", "", "", "");
        }
        // WhatsApp chat (message body nahi): "whatsapp par papa ki
        // chat kholo", "whatsapp open karo aur papa ki chat kholo"
        if (hasWord(s, "whatsapp") && hasWord(s, "chat")
                && !has(s, "message", "bhejo", "likho")) {
            String name = cleanInnerName(strip(s, "whatsapp", "chat", "aur", "and"));
            if (validInnerName(name))
                return r("WHATSAPP_CHAT", name);
            return null;
        }
        // v6.4: "youtube kholo aur kesariya chalao" par gana gayab
        // ho jata tha (gana shabd ho tabhi appInner maanta tha).
        if ((hasWord(s, "youtube") || hasWord(s, "spotify"))
                && !hasWord(s, "offline", "download", "downloaded")
                && has(s, "kholo aur", "kholo phir", "open karo aur",
                        "open karo phir", "chalao aur")
                && has(s, "chalao", "lagao", "bajao", "play", "sunao")
                && !has(s, "message", "subscribe", "channel", "latest",
                        "torch", "alarm", "timer", "call", "hindi", "old",
                        "romantic", "comedy", "kuch", "pehla", "koi")) {
            String app = hasWord(s, "spotify") ? "spotify" : "youtube";
            String name = cleanInnerName(strip(s, app, "aur", "and",
                    "phir", "uske", "baad"));
            name = name.replaceAll("\\b(chalao|lagao|bajao|play|sunao|"
                    + "kholo|khol|open|karo|gana|song|music|video)\\b", " ")
                    .replaceAll("\\s+", " ").trim();
            if (!name.isEmpty() && name.split(" ").length <= 5
                    && !APPS.containsKey(name))
                return app.equals("spotify")
                        ? r("SPOTIFY_SEARCH", name)
                        : r("YOUTUBE_SEARCH", smartSongQuery(name), "play", "");
        }
        // YouTube latest: "youtube par sms sumit 06 ka latest video
        // chalao", "youtube open karo aur tseries ka latest video play karo"
        if (hasWord(s, "youtube") && hasWord(s, "latest")
                && !hasWord(s, "offline", "download", "downloaded")) {
            String name = strip(s, "youtube", "latest", "video", "videos",
                    "channel", "search", "play", "chalao", "lagao", "bajao", "aur", "and");
            String q = name.isEmpty() ? "latest hindi video"
                    : name + " latest video";
            return r("YOUTUBE_SEARCH", q, "play", "");
        }
        return null;
    }

    /** Naam se filler hamesha bahar: usme/tumne/abhi/nahi/kiya/unki/
     *  id/ji/follow jaise shabd naam ka hissa kabhi nahi hain. */
    static String cleanInnerName(String name) {
        if (name == null) return "";
        java.util.Set<String> drop = new java.util.HashSet<>(Arrays.asList(
                "usme","isme","usmein","ismein","usmain","ismain","tumne","tum",
                "abhi","ab","nahi","nahin","kiya","diya","unki","unka","unke",
                "uski","uska","uske","iski","iska","iske","id","ji","follow",
                "following","follower","profile","account","search","dhundho",
                "karo","kar","do","kholo","khol","open","chalao","aur","and",
                "phir","uske","baad","kisi","khud","se","dobara","unfollow","maine",
                "back","use","usko","ise","isko","wahi","to","hai","tha","thi",
                "karna","wala","wali","wale","sirf","bas","arre","are",
                "ka","ki","ke","ko","par","pe","mein","me","wala","wali",
                "wale","bhi","instagram","facebook","telegram","whatsapp",
                "youtube","boss","please","zara","jara","app","chat","channel",
                "group","join","subscribe","unsubscribe","like","unlike",
                "reel","reels","comment","share","save","post","video",
                "mera","meri","mere","mujhe","aap",
                "karke","kholkar","kholke","ye","yeh","wo","woh","us","is","kya","dena","dijiye","de","sakte","sakti","sakta","ho","hain","kripya","batao","suno","dekho","chahiye",
                "pehle","pehla","pehli","sabse","on","this","that","story","stories","shorts","the","yaar","yar"));
        List<String> keep = new ArrayList<>();
        for (String t : name.trim().split("\\s+"))
            if (!t.isEmpty() && !drop.contains(t)) keep.add(t);
        return String.join(" ", keep).trim();
    }

    /** Aam niyam: naam se asal username/link wala roop banao —
     *  shabd jod do (g18 gamer -> g18gamer), mashhoor naam ka asal
     *  username pata ho to wahi (modi -> narendramodi). Har app
     *  (Telegram t.me/, Instagram instagram.com/) yahi use karega. */
    /** Update check: latest version current se naya hai kya
     *  ("v6.6" > "6.5", "6.5" == "v6.5"). */
    static boolean isNewerVersion(String current, String latest) {
        try {
            String[] c = (current == null ? "" : current)
                    .replaceAll("[^0-9.]", "").split("\\.");
            String[] l = (latest == null ? "" : latest)
                    .replaceAll("[^0-9.]", "").split("\\.");
            for (int i = 0; i < Math.max(c.length, l.length); i++) {
                int cv = i < c.length && !c[i].isEmpty()
                        ? Integer.parseInt(c[i]) : 0;
                int lv = i < l.length && !l[i].isEmpty()
                        ? Integer.parseInt(l[i]) : 0;
                if (lv != cv) return lv > cv;
            }
            return false;
        } catch (Throwable t) { return false; }
    }

    /** @handle nikalo, case samet: "@SMSumit06" -> "@SMSumit06".
     *  Email wala @ handle nahi hai. Na mile to "". */
    static String youtubeHandle(String raw) {
        if (raw == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "(?<![A-Za-z0-9._%+\\-])@\\s*([A-Za-z0-9][A-Za-z0-9._\\-]{2,29})")
                .matcher(raw);
        if (!m.find()) return "";
        String h = m.group(1).replaceAll("[._\\-]+$", "");
        return h.length() >= 3 ? "@" + h : "";
    }

    /** @handle ho to seedha channel link, warna "" (search hoga). */
    static String youtubeChannelUrl(String q) {
        String h = youtubeHandle(q == null ? "" : q.trim());
        return h.isEmpty() ? "" : "https://www.youtube.com/" + h;
    }

    static String usernameFor(String name) {
        String n = cleanInnerName(normalize(name == null ? "" : name));
        switch (n) {
            case "modi": case "narendra modi": case "pm modi":
            case "modi ji": case "modiji": case "narendramodi":
                return "narendramodi";
            default:
                return n.replaceAll("[^a-z0-9_.]", "");
        }
    }

    /** In-app search ke liye asal poora naam: modi -> narendra modi
     *  (User not found aaye to yahi search hoga, galat username nahi). */
    static String searchNameFor(String name) {
        String n = cleanInnerName(normalize(name == null ? "" : name));
        if (n.equals("modi") || n.equals("modiji") || n.equals("modi ji") || n.equals("pm modi")
                || n.equals("narendra modi") || n.equals("narendramodi"))
            return "narendra modi";
        return n;
    }

    /** Mashhoor naam jumle me ho to wahi (v7.28): galat suna
     *  aakhri shabd naam ko bigaad na de. */
    public static String knownProfileName(String s) {
        if (s == null) return "";
        String n = normalize(s);
        if (hasWord(n, "modi", "modiji") || n.contains("narendra modi"))
            return "modi";
        if (hasWord(n, "bjp")) return "bjp";
        if (n.contains("virat kohli")) return "virat kohli";
        if (n.contains("rohit sharma")) return "rohit sharma";
        if (n.contains("salman khan")) return "salman khan";
        if (n.contains("shahrukh khan")) return "shahrukh khan";
        if (n.contains("priya")) return "";
        return "";
    }

    /** Profile ka naam chhota sahi nikalo. Pehle pakke pattern:
     *  "search karo modi ji ki id ..." -> modi;
     *  "... usme modi ki id search karo" -> modi;
     *  "modi ko follow karo" -> modi. Na mile to filler saaf karke. */
    private static String extractProfileName(String s, String app) {
        String[] pats = {
            // "search" akela nahi: "search nani kiya ab ... search
            // karo modi ji ki id" me pehla search shikayat hai, naam
            // dusre "search karo" ke baad hai.
            "(?:search karo|search kar do|dhundho) (.+?)"
                + "(?: ki id| ka account| ki profile| id| profile| account)"
                + "(?: aur .*)?$",
            "(?:search karo|search kar do|dhundho) (.+?)(?: aur .*)?$",
            "(.+?) (?:ki id|ka account|ki profile) "
                + "(?:search|kholo|khol|open|follow|unfollow).*$",
            "(.+?) (?:ka|ki|ke) (?:" + app + ") (?:id|profile|account).*$",
            "(.+?) ko (?:unfollow|follow|unsubscribe|subscribe).*$",
            "(.+?) (?:ki profile|ka profile) (?:kholo|khol|open).*$",
            "(?:unfollow|follow|unsubscribe|subscribe)"
                + " (?:karo|kar do|kar dena) (.+?)(?: ko)?$",
            "(.+?) (?:ka|ki) (?:" + app + ") (?:profile|id|account) (?:khol|kholo|open).*$",
            // English verb-first (v7.7): "follow virat kohli",
            // "unfollow salman khan on instagram",
            // "unsubscribe bb ki vines"
            "^(?:follow|unfollow|unsubscribe|subscribe) (.+?)"
                + "(?: on (?:instagram|facebook|youtube|telegram))?$",
            "(.+?) (?:ka|ki|ke) (?:instagram|facebook|youtube|telegram)"
                + "(?: kholo|khol|open|chalao|dikhao)?$",
            "(.+?) (?:ka|ki|ke) channel (?:kholo|khol|open|dikhao|chalao).*$",
        };
        for (String p : pats) {
            java.util.regex.Matcher m =
                    java.util.regex.Pattern.compile(p).matcher(s);
            if (m.find()) {
                String n = cleanInnerName(m.group(1));
                if (!n.isEmpty() && n.split(" ").length <= 4) return n;
            }
        }
        String n = cleanInnerName(strip(s, app, "profile", "search",
                "dhundho", "id", "account", "aur", "and", "follow",
                "unfollow", "subscribe", "unsubscribe"));
        // Poora jumla naam kabhi nahi: 4 shabd se lamba ho to naam
        // pakka nahi hai — khali bhejo, app naam poochhegi.
        return n.split(" ").length <= 4 ? n : "";
    }

    private static boolean validInnerName(String name) {
        if (name == null || name.trim().isEmpty()) return false;
        String n = name.trim();
        // pronoun/filler naam nahi hai; "g18" jaisa chhota naam chalega
        return !n.matches("us|is|usi|isi|mere|meri|mera|apna|apni|wahi|"
                + "woh|wo|ye|yeh|use|usko|isko|koi|kuch|ek|app|open|kholo|"
                + "kisi|khud|koi sa|naam|name|channel naam|phir|uske baad");
    }

    /** Ultra-fast (v6.3): bolte waqt partial sunte hi pehla pakka
     *  hissa — "whatsapp open karo aur papa ko..." me WhatsApp
     *  turant khul jaye, poora jumla khatm hone ka intezaar na ho.
     *  Sirf pakka app+verb par hi; "whatsapp band karo" par nahi,
     *  akele naam par nahi. Na mile to null. */
    /** Video editor ka kaam (v7.17): arg = editor app alias
     *  (khali = jo editor phone me hai / khula hai), arg2 =
     *  kaam spec ("open", "exportset:1080p", "export:720p",
     *  "effect:glitch", dono ho to "+" se jude), label = asal
     *  jumla. Na mile to null — search/sawal apne raaste jayega. */
    private static Result videoEditCommand(String s, String raw) {
        if (has(s, "search karo", "search kar do", "google par",
                "youtube par", "tutorial", "kaise kare", "kaise karu",
                "kaise karun", "kya hai", "kya hota", "sikhna",
                "seekhna", "download karo", "install karo"))
            return null;
        // Jo app pehle bola wahi — list order se CapCut kabhi
        // InShot ki jagah nahi khulega (v7.50 screenshot).
        String app = "";
        int appAt = Integer.MAX_VALUE;
        for (String a : new String[]{"capcut", "kinemaster",
                "alight motion", "inshot", "youcut", "vn"}) {
            int i = (" " + s + " ").indexOf(" " + a + " ");
            if (i >= 0 && i < appAt) { appAt = i; app = a; }
        }
        boolean editorCtx = !app.isEmpty()
                || has(s, "video editor", "editor app", "editing app")
                || (hasWord(s, "editor")
                    && has(s, "kholo", "open", "chalao", "mein", "me"));
        String res = "";
        for (String q : new String[]{"360p", "480p", "720p",
                "1080p", "1440p", "2k", "4k"})
            if (hasWord(s, q)) { res = q; break; }
        boolean exportWord = hasWord(s, "export");
        boolean exportTask = exportWord
                || (!res.isEmpty() && (editorCtx
                    || has(s, "setting", "quality", "resolution",
                            "chuno", "select", "lagao", "karo",
                            "video")));
        String effect = "";
        for (String e : new String[]{"glitch", "blur", "zoom",
                "shake", "flash", "neon", "vintage", "retro",
                "slow motion", "slowmo", "fade", "spin", "rgb",
                "vhs", "film", "glow", "sparkle", "rain", "snow"})
            if (has(s, e)) { effect = e; break; }
        boolean effectTask = hasWord(s, "effect", "effects",
                "filter", "transition")
                && has(s, "lagao", "laga do", "add karo", "chuno",
                        "select", "karo", "dal do", "dalo");
        if (!effect.isEmpty()
                && has(s, "lagao", "laga do", "add karo", "chuno",
                        "select", "effect", "filter"))
            effectTask = true;
        boolean projectTask = hasWord(s, "project", "draft")
                && has(s, "kholo", "open", "chalao", "koi bhi",
                        "pehla", "first");
        boolean cutTask = has(s, "cut lagao", "cut karo", "kaato",
                "split karo", "split lagao", "trim karo");
        // Akela cut/trim = apna VIDEO_TRIM, editor nahi.
        if (!editorCtx && !exportTask && !effectTask
                && !projectTask) return null;
        // Sirf editor kholna hai, aage ka kaam nahi bola.
        java.util.List<String> tasks = new java.util.ArrayList<>();
        if (projectTask) tasks.add("project");
        if (cutTask) {
            java.util.regex.Matcher cm = java.util.regex.Pattern
                    .compile("(\\d+)\\s*(?:se|-|to)\\s*(\\d+)")
                    .matcher(s);
            tasks.add("cut:" + (cm.find()
                    ? cm.group(1) + "-" + cm.group(2) : ""));
        }
        if (effectTask)
            tasks.add("effect:" + (effect.isEmpty()
                    ? "effects" : effect));
        if (exportTask) {
            boolean settingOnly = has(s, "setting", "chuno",
                    "select karo", "quality chuno")
                    && !has(s, "export karo", "export kar do",
                            "export bhi");
            tasks.add((settingOnly ? "exportset:" : "export:")
                    + (res.isEmpty() ? "" : res));
        }
        // Poora edit bola ho to export bhi khud, resolution
        // best (1080p) khud chune — confirm baar-baar nahi.
        if ((projectTask || cutTask) && effectTask
                && !exportTask)
            tasks.add("export:" + (res.isEmpty() ? "1080p" : res));
        if (tasks.isEmpty()) {
            if (!editorCtx) return null;
            tasks.add("open");
        }
        return r("VIDEO_EDIT", app, String.join("+", tasks),
                raw == null ? s : raw.trim());
    }

    /** Bolna rukne ke baad partial command kitni der me chalaye
     *  (v7.4 speed): pakka poora command (verb par khatm, asal
     *  action samajh aaya) = 550ms me chalao, bolte hi kaam shuru.
     *  Adhoora (aur/ki/ko par atka) ya message-body wala jumla
     *  lamba ruko taaki jumla kate nahi. Galat tez kabhi nahi. */
    public static long partialDeliverDelayMs(String partial) {
        // v7.27: aadhi baat par command kabhi nahi. Poori baat
        // suno, rukne par bhi thoda intezaar — aage bol sakta hai.
        if (partial == null || partial.trim().isEmpty()) return 1400;
        String s = stripWake(normalize(partial));
        if (s.isEmpty()) return 1400;
        if (s.matches("haan|ha|yes|nahi|na|no|ok|okay")) return 800;
        String last = s.substring(s.lastIndexOf(' ') + 1);
        if (last.matches("aur|phir|ki|ko|ka|ke|par|mein|me|se|bhi|to|"
                + "wala|wali|liye|baad|karke|kar|open|search|follow|"
                + "subscribe|message|chat|profile|id|channel"))
            return 1600; // jumla adhoora, phir bhi atke nahi (v7.48)
        String a = parse(partial).action;
        if (a.equals("UNKNOWN") || a.equals("CHAT")
                || a.equals("GREETING") || a.equals("WHATSAPP_MESSAGE")
                || a.equals("SMS_TO") || a.equals("APP_MESSAGE")
                || a.equals("TYPE_TEXT") || a.equals("NOTE_ADD")
                || a.endsWith("_ASK"))
            return 1400;
        return 1100;
    }

    public static Result earlyAppOpen(String partial) {
        if (partial == null) return null;
        String s = stripWake(normalize(partial));
        // v6.4: "whatsapp open karo mat" par app khul jata tha.
        if (hasWord(s, "mat", "nahi", "band", "chhodo")) return null;
        String[] apps = {"play store", "whatsapp", "instagram", "youtube",
                "telegram", "facebook", "chrome", "maps", "camera",
                "gallery", "settings", "spotify", "netflix", "gmail",
                "clock", "contacts", "files", "twitter"};
        for (String app : apps) {
            if ((s.matches("^(?:open |kholo )?" + app
                    + " (?:open|kholo|khol|chalao|karo|kar do)( .*)?$")
                    // "open whatsapp" akela bhi pakka hai
                    || s.matches("^(?:open|kholo) " + app + "$"))
                    && APPS.containsKey(app))
                return openApp(app);
        }
        // v7.4: jumle ke beech me app + kaam sunte hi app pehle
        // khol do (garam ho jayega), poora command final par wahi
        // aage badhega. "pm modi ka instagram id open kar do aur
        // follow bhi kar dena" / "youtube me @x ko subscribe karo"
        // par bolte-bolte app khul jayega. Band/mana upar ruk gaya.
        if (hasWord(s, "open", "kholo", "khol", "follow", "subscribe",
                "message", "chat", "search", "chalao", "play", "bhejo")) {
            for (String app : apps) {
                if (hasWord(s, app.split(" ")[0])
                        && s.contains(app) && APPS.containsKey(app))
                    return openApp(app);
            }
        }
        return null;
    }

    private static Result openApp(String alias) {
        String[] a = APPS.get(alias);
        return new Result("OPEN_APP", a[0], a[2], a[1]);
    }
}
