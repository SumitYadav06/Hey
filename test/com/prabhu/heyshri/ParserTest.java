package com.prabhu.heyshri;
public class ParserTest {
    static int pass=0, fail=0;
    static void check(String input, String expectAction, String expectContains){
        CommandParser.Result r = CommandParser.parse(input);
        boolean ok = r.action.equals(expectAction) &&
            (expectContains==null || (r.arg+"|"+r.arg2+"|"+r.label).contains(expectContains));
        if(ok){pass++; System.out.println("PASS  "+input+"  ->  "+r);}
        else {fail++; System.out.println("FAIL  "+input+"  ->  "+r+"  (expected "+expectAction+" ~"+expectContains+")");}
    }
    static void checkExact(String input, String expectAction, String expectArg, String expectArg2){
        CommandParser.Result r = CommandParser.parse(input);
        boolean ok = r.action.equals(expectAction) && r.arg.equals(expectArg)
            && r.arg2.equals(expectArg2);
        if(ok){pass++; System.out.println("PASS  "+input+"  ->  "+r);}
        else {fail++; System.out.println("FAIL  "+input+"  ->  "+r+
            "  (expected "+expectAction+" arg="+expectArg+" arg2="+expectArg2+")");}
    }
    static void checkBrain(ConversationBrain b, String input, String expectAction, String expectContains){
        CommandParser.Result r = b.process(input, "Siri");
        boolean ok = r.action.equals(expectAction) &&
            (expectContains==null || (r.arg+"|"+r.arg2+"|"+r.label).contains(expectContains));
        if(ok){pass++; System.out.println("PASS  [brain] "+input+"  ->  "+r);}
        else {fail++; System.out.println("FAIL  [brain] "+input+"  ->  "+r+"  (expected "+expectAction+" ~"+expectContains+")");}
    }
    static void checkWake(String input, String expectCmd){
        String cmd = WakeListenerService.wakeCommandBuiltin(input);
        boolean ok = expectCmd==null ? cmd==null : expectCmd.equals(cmd);
        if(ok){pass++; System.out.println("PASS  [wake] "+input+"  ->  "+cmd);}
        else {fail++; System.out.println("FAIL  [wake] "+input+"  ->  "+cmd+"  (expected "+expectCmd+")");}
    }
    public static void main(String[] a){
        // reported bug + variants
        // v6.8 wake: Hey Siri / Hey Max har suna roop
        checkWake("hey siri","");
        checkWake("hey max","");
        checkWake("hai max youtube kholo","youtube kholo");
        checkWake("है मैक्स","");
        checkWake("हे मेक्स टॉर्च चालू करो","टॉर्च चालू करो");
        checkWake("suno max","");
        checkWake("ok siri","");
        checkWake("है सीरी","");
        check("YouTube open karo","OPEN_APP","com.google.android.youtube");
        check("YouTube kholo","OPEN_APP","com.google.android.youtube");
        check("यूट्यूब खोलो","OPEN_APP","com.google.android.youtube");
        check("यूट्यूब ओपन करो","OPEN_APP","com.google.android.youtube");
        check("open YouTube","OPEN_APP","com.google.android.youtube");
        check("YouTube chalao","OPEN_APP","com.google.android.youtube");
        check("boss YouTube khol do please","OPEN_APP","com.google.android.youtube");
        check("YouTube par gana chalao","SONG_ASK",null);
        check("यूट्यूब पर कॉमेडी चलाओ","YOUTUBE_SEARCH",null);
        // other apps, both scripts / orders
        check("WhatsApp kholo","OPEN_APP","com.whatsapp");
        check("व्हाट्सएप खोलो","OPEN_APP","com.whatsapp");
        check("open WhatsApp","OPEN_APP","com.whatsapp");
        check("Instagram kholo","OPEN_APP","com.instagram.android");
        check("इंस्टाग्राम खोलो","OPEN_APP","com.instagram.android");
        check("Facebook open karo","OPEN_APP","com.facebook.katana");
        check("फेसबुक खोलो","OPEN_APP","com.facebook.katana");
        check("फेसबुक ओपन करो","OPEN_APP","com.facebook.lite");
        check("open Facebook","OPEN_APP","Facebook");
        check("Telegram open karo","OPEN_APP","org.telegram.messenger");
        check("टेलीग्राम खोलो","OPEN_APP","org.telegram.messenger");
        check("टेलीग्राम ओपन करो","OPEN_APP","org.thunderdog.challegram");
        check("open Telegram","OPEN_APP","Telegram");
        check("WhatsApp open karo","OPEN_APP","com.whatsapp.w4b");
        check("इंस्टाग्राम ओपन करो","OPEN_APP","com.instagram.android");
        check("Chrome kholo","OPEN_APP","com.android.chrome");
        check("कैमरा खोलो","CAMERA",null);
        check("Gallery kholo","OPEN_APP","Gallery");
        check("गैलरी खोलो","OPEN_APP","Gallery");
        check("Settings kholo","OPEN_APP","Settings");
        check("सेटिंग खोलो","OPEN_APP","Settings");
        check("Phone kholo","OPEN_APP","Phone");
        check("Messages kholo","OPEN_APP","Messages");
        check("Maps kholo","OPEN_APP","Maps");
        check("Gmail kholo","OPEN_APP","com.google.android.gm");
        check("Play Store kholo","OPEN_APP","com.android.vending");
        check("प्ले स्टोर खोलो","OPEN_APP","com.android.vending");
        check("koi unknown app kholo","OPEN_APP_BY_NAME","unknown");
        // device commands Devanagari
        check("टॉर्च चालू करो","TORCH","on");
        check("टॉर्च बंद करो","TORCH","off");
        check("torch chalao","TORCH","on");
        check("सुबह 7 बजे alarm लगाओ","ALARM","7");
        check("शाम 7 बजे अलार्म लगाओ","ALARM","19");
        check("5 minute timer lagao","TIMER","300");
        check("समय क्या है","TIME",null);
        check("kitne baje hain","TIME",null);
        check("बैटरी कितनी है","BATTERY",null);
        check("volume badhao","VOLUME","up");
        check("वॉल्यूम कम करो","VOLUME","down");
        check("volume 50 percent karo","VOLUME","percent:50");
        check("brightness full karo","BRIGHTNESS","full");
        check("Wi-Fi kholo","SETTINGS_SHORTCUT","wifi");
        check("ब्लूटूथ खोलो","SETTINGS_SHORTCUT","bluetooth");
        // call / message
        check("मम्मी को call करो","CALL_NAME","mummy");
        check("9876543210 par call karo","CALL_NUMBER","9876543210");
        check("WhatsApp par 9876543210 kholo","WHATSAPP_NUMBER","9876543210");
        check("message bhejo","MESSAGE_ASK","whatsapp");
        // accessibility / info / fun
        check("स्क्रीन पढ़ो","SCREEN_READ",null);
        check("notification padho","NOTIFICATION_READ",null);
        check("screenshot lo","SCREENSHOT",null);
        check("back karo","BACK",null);
        check("home jao","HOME",null);
        check("एक joke सुनाओ","JOKE",null);
        check("shayari sunao","SHAYARI",null);
        check("25 guna 4","CALC_RESULT","100");
        check("mera naam Rahul hai yaad rakho","NAME_SET","rahul");
        check("mera naam kya hai","NAME_QUERY",null);
        check("क्या-क्या कर सकती हो","HELP",null);
        check("payment kitna lagega","PAYMENT_INFO",null);
        check("भारत की राजधानी क्या है","UNKNOWN",null);
        check("Delhi ka rasta batao","MAPS_SEARCH","delhi");
        check("namaste","GREETING",null);
        // v2.3 smart brain: wake-word stripping (user ka exact bug)
        check("हे सिरी ओपन यूटूब","OPEN_APP","com.google.android.youtube");
        check("Hey Siri open YouTube","OPEN_APP","com.google.android.youtube");
        check("hey siri youtube kholo","OPEN_APP","com.google.android.youtube");
        check("Siri YouTube kholo","OPEN_APP","com.google.android.youtube");
        check("YouTube kholo Siri","OPEN_APP","com.google.android.youtube");
        check("हे श्री व्हाट्सएप खोलो","OPEN_APP","com.whatsapp");
        check("Hey Max torch chalao","TORCH","on");
        check("Hey Siri","GREETING",null);
        // compound commands
        check("YouTube kholo aur Arijit Singh search karo","YOUTUBE_SEARCH","arijit singh");
        check("Hey Siri open YouTube wahan Arijit Singh search karo aur video play kar do","YOUTUBE_SEARCH","arijit singh");
        check("YouTube par Arijit Singh ka gana play karo","YOUTUBE_SEARCH","arijit singh");
        check("YouTube search mein comedy likho","YOUTUBE_SEARCH","comedy");
        check("Arijit Singh ka gana chalao","YOUTUBE_SEARCH","arijit singh");
        check("WhatsApp kholo aur mummy ko message karo kal aaunga","WHATSAPP_MESSAGE","mummy");
        check("mummy ko message karo kal aaunga","WHATSAPP_MESSAGE","mummy");
        check("Chrome mein Delhi mausam search karo","WEB_SEARCH","delhi mausam");
        check("Maps mein Taj Mahal ka rasta dikhao","MAPS_SEARCH","taj mahal");
        // fuzzy galat sunai
        check("yutube kholo","OPEN_APP","com.google.android.youtube");
        check("utube kholo","OPEN_APP","com.google.android.youtube");
        check("watsap kholo","OPEN_APP","com.whatsapp");
        check("instgram kholo","OPEN_APP","com.instagram.android");
        // context
        check("phir se karo","REPEAT",null);
        check("dobara karo","REPEAT",null);
        check("band karo","STOP_CONTEXT",null);
        check("gana band karo","STOP_CONTEXT",null);
        // naam badalna: custom naam bhi wake word bane
        CommandParser.setAssistantName("Jarvis");
        check("Hey Jarvis YouTube kholo","OPEN_APP","com.google.android.youtube");
        check("Jarvis torch chalao","TORCH","on");
        check("Hey Siri YouTube kholo","OPEN_APP","com.google.android.youtube");
        CommandParser.setAssistantName("Siri");
        // v2.4 multi-turn conversation brain
        ConversationBrain b = new ConversationBrain();
        checkBrain(b,"YouTube open karo aur search me song search karke koi sa bhi song play karo","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b,"koi bhi Hindi old song play karo search karke","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b,"dusra wala","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b,"wahi wala","YOUTUBE_SEARCH","song");
        checkBrain(b,"gana chalao","ASK","SONG");
        checkBrain(b,"Arijit Singh ka","YOUTUBE_SEARCH","arijit");
        checkBrain(b,"call karo","ASK","CALL");
        checkBrain(b,"mummy","CALL_NAME","mummy");
        checkBrain(b,"message karo","ASK","MSG_WHO");
        checkBrain(b,"papa","ASK","MSG_BODY");
        checkBrain(b,"kal ghar aaunga","WHATSAPP_MESSAGE","kal ghar");
        checkBrain(b,"WhatsApp par mummy ko message karo","ASK","MSG_BODY");
        checkBrain(b,"khana kha liya","WHATSAPP_MESSAGE","khana");
        checkBrain(b,"alarm lagao","ASK","ALARM");
        checkBrain(b,"subah 7 baje","ALARM","7");
        checkBrain(b,"timer lagao","ASK","TIMER");
        checkBrain(b,"5 minute","TIMER","300");
        checkBrain(b,"search karo","ASK","SEARCH");
        checkBrain(b,"Delhi ka mausam","WEB_SEARCH","Delhi");
        checkBrain(b,"rasta batao","ASK","MAPS");
        checkBrain(b,"Taj Mahal","MAPS_SEARCH","taj mahal");
        checkBrain(b,"gana chalao","ASK","SONG");
        checkBrain(b,"chhodo","CHAT","chhod diya");
        checkBrain(b,"kaise ho","HOW_ARE_YOU",null);
        checkBrain(b,"kya kar rahi ho","CHAT","wait kar rahi");
        checkBrain(b,"bore ho raha hai","CHAT","bore mat");
        checkBrain(b,"joke sunao","JOKE",null);
        checkBrain(b,"tumhara naam kya hai","IDENTITY",null);
        checkBrain(b,"bas itna hi","END_CHAT",null);
        // pending ke beech naya saaf command
        checkBrain(b,"gana chalao","ASK","SONG");
        checkBrain(b,"torch chalao abhi ke abhi please boss","TORCH","on");
        // v3.0 final audit phrases
        check("mausam kaisa hai","WEATHER",null);
        check("screenshot lo","SCREENSHOT",null);
        check("screen padho","SCREEN_READ",null);
        check("notification padho","NOTIFICATION_READ",null);
        check("battery kitni hai","BATTERY",null);
        check("storage kitna hai","STORAGE",null);
        check("aaj ki date kya hai","DATE",null);
        check("wake word band karo","WAKE_TOGGLE","off");
        check("Bharat ki rajdhani kya hai","UNKNOWN","rajdhani");
        checkBrain(b,"gana chalao","ASK","SONG");
        checkBrain(b,"koi bhi purana Hindi gana","YOUTUBE_SEARCH","laga rahi hoon");
        // v3.1 vague query: "koi sa bhi" kabhi search query nahi
        check("YouTube open karo aur usme koi sa bhi song search karo","SONG_AUTO",null);
        check("यूट्यूब ओपन करो और उसमें कोई सा भी सॉन्ग सर्च करो","SONG_AUTO",null);
        check("youtube par kuch bhi gana chalao","SONG_AUTO",null);
        check("koi bhi song play karo","SONG_AUTO",null);
        check("achha sa gana lagao","SONG_ASK",null);
        check("tum hi laga do gana","SONG_AUTO",null);
        check("YouTube par hindi old song search karo","YOUTUBE_SEARCH","hindi old songs");
        check("romantic song chalao","YOUTUBE_SEARCH","romantic hindi songs");
        check("punjabi gana chalao","YOUTUBE_SEARCH","punjabi songs");
        check("Chrome me koi bhi search karo","SEARCH_ASK",null);
        check("google par kuch bhi search karo","SEARCH_ASK",null);
        check("google par koi sa bhi song search karo","SONG_AUTO",null);
        ConversationBrain b2 = new ConversationBrain();
        checkBrain(b2,"YouTube open karo aur usme koi sa bhi song search karo","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b2,"koi bhi","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b2,"gana chalao","ASK","SONG");
        checkBrain(b2,"tum hi laga do","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b2,"gana chalao","ASK","SONG");
        checkBrain(b2,"romantic song","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b2,"gana chalao","ASK","SONG");
        checkBrain(b2,"punjabi gana","YOUTUBE_SEARCH","laga rahi hoon");
        checkBrain(b2,"search karo","ASK","SEARCH");
        checkBrain(b2,"kuch bhi","ASK","kya search");
        // asal path: autoSong() -> SongPicker.categoryForHour -> pickSong
        if(SongPicker.categoryForHour(7).equals(SongPicker.BHAJAN)){pass++;System.out.println("PASS  subah bhajan");}
        else {fail++;System.out.println("FAIL  subah bhajan");}
        if(SongPicker.categoryForHour(19).equals(SongPicker.OLD)){pass++;System.out.println("PASS  shaam romantic old");}
        else {fail++;System.out.println("FAIL  shaam romantic old");}
        // v3.1 memory: hint/reference pichli baat se
        ConversationBrain b3 = new ConversationBrain();
        checkBrain(b3,"xyz app kholo","OPEN_APP_BY_NAME","xyz");
        b3.noteOutcome("xyz app kholo",CommandParser.parse("xyz app kholo"),"Boss, 'xyz' naam ki app phone mein nahi mili.");
        checkBrain(b3,"video wala app","OPEN_APP","com.google.android.youtube");
        checkBrain(b3,"usme arijit singh search karo","YOUTUBE_SEARCH","arijit singh");
        checkBrain(b3,"wahi phir kholo","YOUTUBE_SEARCH","arijit");
        checkBrain(b3,"usko band karo","STOP_CONTEXT",null);
        ConversationBrain b4 = new ConversationBrain();
        checkBrain(b4,"koi app kholo","UNKNOWN","koi app kholo");
        checkBrain(b4,"neele wala icon","OPEN_APP","org.telegram.messenger");
        checkBrain(b4,"torch chalao","TORCH","on");
        checkBrain(b4,"usko band karo","TORCH","off");
        // 15 minute memory: save/load + purani hat jaye
        ConversationBrain b5 = new ConversationBrain();
        long now = System.currentTimeMillis();
        b5.setNowForTest(now);
        checkBrain(b5,"YouTube kholo","OPEN_APP","youtube");
        String saved = b5.serializeMemory();
        ConversationBrain b6 = new ConversationBrain();
        b6.setNowForTest(now + 10*60*1000);
        b6.loadMemory(saved);
        if(b6.memoryTurns()==1 && b6.recentContext().contains("YouTube")){pass++;System.out.println("PASS  10 min baad bhi yaad");}
        else {fail++;System.out.println("FAIL  10 min memory "+b6.memoryTurns());}
        checkBrain(b6,"usme comedy search karo","YOUTUBE_SEARCH","comedy");
        // v7.38: 30 din tak yaad, uske baad hati
        ConversationBrain b7 = new ConversationBrain();
        b7.setNowForTest(now + 29L*24*60*60*1000);
        b7.loadMemory(saved);
        if(b7.memoryTurns()==1){pass++;System.out.println("PASS  29 din baad bhi yaad");}
        else {fail++;System.out.println("FAIL  30 din wali memory "+b7.memoryTurns());}
        ConversationBrain b7b = new ConversationBrain();
        b7b.setNowForTest(now + 31L*24*60*60*1000);
        b7b.loadMemory(saved);
        if(b7b.memoryTurns()==0){pass++;System.out.println("PASS  31 din purani baat hati");}
        else {fail++;System.out.println("FAIL  purani memory nahi hati");}
        // voice alternatives scoring: sahi wala chuno, pehla galat ho tab bhi
        ConversationBrain b8 = new ConversationBrain();
        String chosen = b8.chooseAlternative(java.util.Arrays.asList(
            "you tube open karo aur usme koi sa bhi song search karo",
            "YouTube open karo aur usme koi sa bhi song search karo"));
        CommandParser.Result cr = b8.process(chosen,"Siri");
        if(cr.action.equals("YOUTUBE_SEARCH")){pass++;System.out.println("PASS  voice alternative -> song");}
        else {fail++;System.out.println("FAIL  voice alternative -> "+cr);}
        String chosen2 = b8.chooseAlternative(java.util.Arrays.asList(
            "kuch ajeeb sa suna", "hey max torch chalao"));
        if(chosen2.contains("max")){pass++;System.out.println("PASS  Max alternative chuna");}
        else {fail++;System.out.println("FAIL  Max alternative "+chosen2);}
        // suna hua confirm: haan par kaam, na par dobara
        ConversationBrain b9 = new ConversationBrain();
        CommandParser.Result ask = b9.confirmHeard("ajeeb si baat");
        if(ask.action.equals("ASK") && ask.label.contains("aapne ye bola tha")){pass++;System.out.println("PASS  confirm poocha");}
        else {fail++;System.out.println("FAIL  confirm "+ask);}
        checkBrain(b9,"haan","WEB_SEARCH","ajeeb");
        // ===== audit fixes: 1) negation kabhi execute na ho =====
        check("torch mat chalao","CHAT","nahi karungi");
        check("mummy ko call mat karo","CHAT","nahi karungi");
        check("youtube mat kholo","CHAT","nahi karungi");
        check("gana mat chalao","CHAT","nahi karungi");
        check("टॉर्च मत चलाओ","CHAT","nahi karungi");
        ConversationBrain bn = new ConversationBrain();
        checkBrain(bn,"gana chalao","ASK","SONG");
        checkBrain(bn,"nahi","CHAT","chhod diya");
        checkBrain(bn,"gana chalao","ASK","SONG");
        checkBrain(bn,"band karo","CHAT","chhod diya");

        // ===== 2) band wale khaas kaam =====
        check("youtube band karo","STOP_CONTEXT","youtube");
        check("whatsapp band karo","STOP_CONTEXT","whatsapp");
        check("यूट्यूब बंद करो","STOP_CONTEXT","youtube");
        check("call band karo","END_CALL",null);
        check("call kato","END_CALL",null);
        check("कॉल काटो","END_CALL",null);
        check("silent band karo","RINGER","normal");
        check("vibrate band karo","RINGER","normal");
        check("alarm band karo","ALARM_CANCEL",null);
        check("alarm delete karo","ALARM_CANCEL",null);
        check("timer band karo","TIMER_CANCEL",null);
        check("wifi band karo","SETTINGS_SHORTCUT","wifi");
        check("bluetooth band karo","SETTINGS_SHORTCUT","bluetooth");
        check("wifi on karo","SETTINGS_SHORTCUT","wifi");

        // ===== 3) pending interrupt: strong command jeete =====
        ConversationBrain bp = new ConversationBrain();
        checkBrain(bp,"gana chalao","ASK","SONG");
        checkBrain(bp,"torch chalao","TORCH","on");
        checkBrain(bp,"call karo","ASK","CALL");
        checkBrain(bp,"youtube kholo","OPEN_APP","com.google.android.youtube");
        checkBrain(bp,"message karo","ASK","MSG_WHO");
        checkBrain(bp,"torch chalao","TORCH","on");
        // CONFIRM pending + saaf command (voice bug root)
        ConversationBrain bc = new ConversationBrain();
        bc.confirmHeard("kuch ajeeb suna");
        checkBrain(bc,"YouTube kholo","OPEN_APP","com.google.android.youtube");
        ConversationBrain bcall35 = new ConversationBrain();
        bcall35.confirmHeard("youtube kholo");
        checkBrain(bcall35,"haan","OPEN_APP","com.google.android.youtube");
        ConversationBrain bc3 = new ConversationBrain();
        bc3.confirmHeard("ajeeb baat");
        checkBrain(bc3,"nahi karo","CHAT","chhod diya");
        ConversationBrain bc4 = new ConversationBrain();
        bc4.confirmHeard("ajeeb baat");
        checkBrain(bc4,"achha confirm nahi","CHAT","dobara");
        // chooseAlternative: top sahi to top hi, dusra tabhi jab top UNKNOWN
        ConversationBrain ba = new ConversationBrain();
        String topPick = ba.chooseAlternative(java.util.Arrays.asList(
            "torch chalao","youtube kholo"));
        if(topPick.equals("torch chalao")){pass++;System.out.println("PASS  alternative top jeeta");}
        else {fail++;System.out.println("FAIL  alternative top "+topPick);}
        String secondPick = ba.chooseAlternative(java.util.Arrays.asList(
            "kuch ajeeb suna","torch chalao"));
        if(secondPick.equals("torch chalao")){pass++;System.out.println("PASS  alternative top UNKNOWN to dusra");}
        else {fail++;System.out.println("FAIL  alternative dusra "+secondPick);}

        // ===== 4) naam sirf saaf pattern =====
        check("yaad rakho mera birthday kal hai","NOTE_ADD","birthday");
        check("mera naam mat batao","CHAT","nahi karungi");
        check("mera naam Rahul Yadav hai","NAME_SET","rahul yadav");
        check("yaad rakho mera naam Priya hai","NAME_SET","priya");

        // ===== 5) alarm/timer numbers =====
        check("1 ghanta timer lagao","TIMER","3600");
        check("5 minute 30 second timer","TIMER","330");
        check("2 ghante 15 minute timer","TIMER","8100");
        check("dedh ghanta timer lagao","TIMER","5400");
        check("saade saat baje alarm lagao","ALARM","7|30");
        check("paune aath baje alarm lagao","ALARM","7|45");
        check("sava saat baje alarm","ALARM","7|15");
        check("pandrah baje alarm lagao","ALARM","15");
        check("bees baje alarm lagao","ALARM","20");
        check("pachees minute timer lagao","TIMER","1500");
        check("साढ़े सात बजे अलार्म लगाओ","ALARM","7|30");
        check("पौने आठ बजे अलार्म लगाओ","ALARM","7|45");
        check("पंद्रह मिनट टाइमर लगाओ","TIMER","900");
        check("-5 minute timer lagao","TIMER_ASK",null);
        check("-7 baje alarm lagao","ALARM_ASK",null);
        check("30 minute baad alarm lagao","TIMER","1800");
        check("1 ghanta baad alarm","TIMER","3600");

        // ===== 6) volume/brightness percent clamp + info =====
        check("volume 150 percent karo","VOLUME","percent:100");
        check("brightness 50 percent karo","BRIGHTNESS","percent:50");
        check("brightness 200 percent karo","BRIGHTNESS","percent:100");
        check("volume kitna hai","VOLUME","info");
        check("volume batao","VOLUME","info");
        check("brightness batao","BRIGHTNESS","info");
        check("brightness kitni hai","BRIGHTNESS","info");
        check("torch on hai kya","TORCH_INFO",null);
        check("टॉर्च चालू है क्या","TORCH_INFO",null);

        // ===== 7) substring nahi =====
        check("recall karo","UNKNOWN",null);
        check("plan banao","UNKNOWN",null);
        check("premium gana chalao","YOUTUBE_SEARCH","premium");
        check("premium plan kitna hai","PAYMENT_INFO",null);
        check("hello ka hindi matlab","UNKNOWN","matlab");
        check("hello","GREETING",null);

        // ===== 8) app ke andar search/chat =====
        check("spotify par arijit chalao","SPOTIFY_SEARCH","arijit");
        check("spotify kholo","OPEN_APP","com.spotify.music");
        check("स्पॉटिफाई पर अरिजीत चलाओ","SPOTIFY_SEARCH",null);
        check("play store me whatsapp search karo","PLAYSTORE_SEARCH","whatsapp");
        check("play store kholo","OPEN_APP","com.android.vending");
        check("whatsapp par mummy ki chat kholo","WHATSAPP_CHAT","mummy");
        check("व्हाट्सएप पर मम्मी की चैट खोलो","WHATSAPP_CHAT","mummy");

        // ===== 9) call variants =====
        check("mummy ko whatsapp call karo","WHATSAPP_CALL","mummy");
        check("mummy ko whatsapp video call karo","WHATSAPP_CALL","mummy|video");
        check("video call karo mummy ko","WHATSAPP_CALL","mummy|video");
        check("112 par call karo","CALL_NUMBER","112");
        check("100 ko call karo","CALL_NUMBER","100");
        check("call 112","CALL_NUMBER","112");

        // ===== 10) naye commands =====
        check("kal subah 7 baje yaad dilana dawai leni hai","REMINDER","7|0|dawai");
        check("कल सुबह 7 बजे याद दिलाना दवाई लेनी है","REMINDER","7|0|dawai");
        check("tumhara naam Jarvis kar do","ASSISTANT_RENAME","Jarvis");
        check("apna naam Jarvis rakho","ASSISTANT_RENAME","Jarvis");
        check("mummy ka number batao","CONTACT_NUMBER","mummy");
        check("मम्मी का नंबर बताओ","CONTACT_NUMBER","mummy");
        check("paas me hospital","MAPS_SEARCH","hospital near me");
        check("पास में अस्पताल","MAPS_SEARCH","hospital near me");
        check("hospital kahan hai","MAPS_SEARCH","hospital near me");
        check("dnd on karo","RINGER","dnd");
        check("dnd band karo","RINGER","normal");
        check("gana pause karo","MEDIA_CONTROL","pause");
        check("agla gana","MEDIA_CONTROL","next");
        check("pichla gana","MEDIA_CONTROL","previous");
        check("अगला गाना","MEDIA_CONTROL","next");
        check("call mom","CALL_NAME","mummy");
        check("play arijit song","YOUTUBE_SEARCH","arijit");
        check("chalao gana arijit ka","YOUTUBE_SEARCH","arijit");

        // ===== 11) dead commands zinda =====
        check("voice settings kholo","VOICE_PANEL",null);
        check("awaaz settings kholo","VOICE_PANEL",null);
        check("आवाज़ सेटिंग खोलो","VOICE_PANEL",null);
        check("awaaz badlo","VOICE_PANEL",null);
        check("wake word kholo","WAKE_TOGGLE","on");
        check("wake word on karo","WAKE_TOGGLE","on");
        check("Delhi ka mausam","WEATHER","delhi");
        check("दिल्ली का मौसम","WEATHER",null);
        check("mausam kholo","WEATHER",null);
        check("mausam kaisa hai","WEATHER",null);

        // ===== 12) calc chain =====
        check("2+3+4","CALC_RESULT","9");
        check("pachees guna chaar","CALC_RESULT","100");
        check("2+3*4","CALC_RESULT","14");
        check("10 bhag 4","CALC_RESULT","2.5");
        check("पच्चीस गुणा चार","CALC_RESULT","100");

        // ===== 13) Devanagari boundary: काम/परिवार na bigde =====
        if(CommandParser.normalize("काम").equals("काम")){pass++;System.out.println("PASS  kaam mangling nahi");}
        else {fail++;System.out.println("FAIL  kaam -> "+CommandParser.normalize("काम"));}
        if(CommandParser.normalize("परिवार").equals("परिवार")){pass++;System.out.println("PASS  parivaar mangling nahi");}
        else {fail++;System.out.println("FAIL  parivaar -> "+CommandParser.normalize("परिवार"));}
        check("मम्मी को कॉल करो","CALL_NAME","mummy");

        // ===== 14) colour hint sirf fail/context par =====
        ConversationBrain bcol = new ConversationBrain();
        checkBrain(bcol,"neele wala gana chalao","YOUTUBE_SEARCH","neela");
        check("neele wala gana chalao","YOUTUBE_SEARCH","neela");

        // ===== 15) pending/lastSong expiry + END_CHAT clear =====
        ConversationBrain be = new ConversationBrain();
        long t0 = System.currentTimeMillis();
        be.setNowForTest(t0);
        checkBrain(be,"gana chalao","ASK","SONG");
        be.setNowForTest(t0 + 16*60*1000);
        checkBrain(be,"arijit singh","UNKNOWN","arijit singh"); // pending expire, jawab nahi banta
        ConversationBrain be2 = new ConversationBrain();
        be2.setNowForTest(t0);
        checkBrain(be2,"arijit ka gana chalao","YOUTUBE_SEARCH","arijit");
        be2.setNowForTest(t0 + 16*60*1000);
        checkBrain(be2,"dusra wala","UNKNOWN","dusra wala"); // lastSong expire
        ConversationBrain be3 = new ConversationBrain();
        checkBrain(be3,"arijit ka gana chalao","YOUTUBE_SEARCH","arijit");
        checkBrain(be3,"bas itna hi","END_CHAT",null);
        checkBrain(be3,"dusra wala","UNKNOWN","dusra wala"); // END_CHAT par last clear

        // ===== URGENT voice: Devanagari suna command bhar ke =====
        check("यूट्यूब खोलो","OPEN_APP","com.google.android.youtube");
        check("टॉर्च चालू करो","TORCH","on");
        check("टॉर्च बंद करो","TORCH","off");
        check("मम्मी को कॉल करो","CALL_NAME","mummy");
        check("गाना चलाओ","SONG_ASK",null);
        check("समय क्या है","TIME",null);
        check("हे सिरी यूट्यूब खोलो","OPEN_APP","com.google.android.youtube");
        check("हे श्री टॉर्च चालू करो","TORCH","on");
        check("व्हाट्सएप खोलो","OPEN_APP","com.whatsapp");
        check("इंस्टाग्राम खोलो","OPEN_APP","com.instagram.android");
        check("कैमरा खोलो","CAMERA",null);
        check("गैलरी खोलो","OPEN_APP","Gallery");
        check("सेटिंग खोलो","OPEN_APP","Settings");
        check("सुबह सात बजे अलार्म लगाओ","ALARM","7");
        check("पाँच मिनट टाइमर लगाओ","TIMER","300");
        check("बैटरी कितनी है","BATTERY",null);
        check("वॉल्यूम बढ़ाओ","VOLUME","up");
        check("वॉल्यूम कम करो","VOLUME","down");
        check("मम्मी को मैसेज करो कल आऊंगा","WHATSAPP_MESSAGE","mummy");
        check("यूट्यूब पर अरिजीत का गाना चलाओ","YOUTUBE_SEARCH",null);
        check("मौसम कैसा है","WEATHER",null);
        check("स्क्रीनशॉट लो","SCREENSHOT",null);
        check("पीछे जाओ","BACK",null);
        check("होम जाओ","HOME",null);
        check("नमस्ते","GREETING",null);
        check("धन्यवाद","THANKS",null);
        check("एक चुटकुला सुनाओ","JOKE",null);
        check("मेरा नाम राहुल है","NAME_SET",null);
        check("आज की तारीख क्या है","DATE",null);
        check("वाईफाई खोलो","SETTINGS_SHORTCUT","wifi");
        check("ब्लूटूथ खोलो","SETTINGS_SHORTCUT","bluetooth");
        check("फोटो खींचो","PHOTO_CAPTURE",null);
        check("गाना बंद करो","STOP_CONTEXT",null);
        check("फिर से करो","REPEAT",null);
        check("तुम कौन हो","IDENTITY",null);
        check("कैसे हो","HOW_ARE_YOU",null);
        // mishearings: aadha/galat suna
        check("यूटुब खोलो","OPEN_APP","com.google.android.youtube");
        check("यूटूब खोलो","OPEN_APP","com.google.android.youtube");
        check("वाट्सअप खोलो","OPEN_APP","com.whatsapp");
        check("व्हाट्सअप खोलो","OPEN_APP","com.whatsapp");
        check("टार्च चालू करो","TORCH","on");
        check("अलारम लगाओ सात बजे","ALARM","7");
        check("सीरी यूट्यूब खोलो","OPEN_APP","com.google.android.youtube");
        check("श्री टॉर्च चालू करो","TORCH","on");
        check("yutub kholo","OPEN_APP","com.google.android.youtube");
        check("watsap kholo","OPEN_APP","com.whatsapp");
        check("torcha chalao","TORCH","on");
        check("timar lagao 5 minute","TIMER","300");
        check("youtube khol","OPEN_APP","com.google.android.youtube");
        check("torch chala","TORCH","on");
        check("gana chala","SONG_ASK",null);
        check("youtube","OPEN_APP","com.google.android.youtube");
        check("whatsapp","OPEN_APP","com.whatsapp");
        check("gana","SONG_ASK",null);
        check("call","CALL_ASK",null);
        check("alarm","ALARM_ASK",null);
        ConversationBrain bv = new ConversationBrain();
        checkBrain(bv,"गाना चलाओ","ASK","SONG");
        checkBrain(bv,"अरिजीत सिंह का","YOUTUBE_SEARCH",null);
        checkBrain(bv,"टॉर्च चालू करो","TORCH","on");

        // v3.3 song dimag: vague par naam chuno, pehli video nahi
        ConversationBrain bs = new ConversationBrain();
        CommandParser.Result r1 = bs.process("koi bhi Hindi song chalao","Siri");
        boolean named1 = r1.action.equals("YOUTUBE_SEARCH") && r1.label.contains("laga rahi hoon")
            && !r1.arg.contains("hindi songs") && !r1.arg.equals("hindi old songs");
        if(named1){pass++;System.out.println("PASS  [brain] koi bhi hindi song -> naam chuna "+r1);}
        else {fail++;System.out.println("FAIL  [brain] koi bhi hindi song -> "+r1);}
        CommandParser.Result r2 = bs.process("dusra wala","Siri");
        if(r2.action.equals("YOUTUBE_SEARCH") && !r2.arg.equals(r1.arg)
            && r2.label.contains("laga rahi hoon")){pass++;System.out.println("PASS  [brain] dusra wala -> alag naam "+r2);}
        else {fail++;System.out.println("FAIL  [brain] dusra wala -> "+r2+" pehla "+r1);}
        CommandParser.Result r3 = bs.process("wahi wala","Siri");
        if(r3.arg.equals(r2.arg)){pass++;System.out.println("PASS  [brain] wahi wala -> wahi naam");}
        else {fail++;System.out.println("FAIL  [brain] wahi wala -> "+r3);}
        // type par usi list ka naam
        for(String[] tc : new String[][]{{"romantic song chalao","romantic"},
                {"punjabi gana chalao","punjabi"},{"hindi old song chalao","old"},
                {"bhajan chalao","bhajan"},{"lofi gana chalao","lofi"}}){
            ConversationBrain bt = new ConversationBrain();
            CommandParser.Result rt = bt.process(tc[0],"Siri");
            boolean inList=false;
            for(String n : SongPicker.list(tc[1]))
                if(rt.arg.equals(n.toLowerCase()+" song")) inList=true;
            if(inList && rt.label.contains("laga rahi hoon")){pass++;System.out.println("PASS  [brain] "+tc[0]+" -> "+rt.arg);}
            else {fail++;System.out.println("FAIL  [brain] "+tc[0]+" -> "+rt);}
        }
        // khaas naam waisa hi chale, list se na badle
        checkBrain(bs,"Kesariya chalao","YOUTUBE_SEARCH","kesariya");
        // samay ke hisaab se type
        if(SongPicker.categoryForHour(7).equals("bhajan")
            && SongPicker.categoryForHour(19).equals("old")
            && SongPicker.categoryForHour(1).equals("lofi")
            && SongPicker.categoryForHour(14).equals("new")){pass++;System.out.println("PASS  samay par type");}
        else {fail++;System.out.println("FAIL  samay par type");}
        // har list 15-20 naam
        boolean sizes=true;
        for(String c : new String[]{"old","new","bhajan","lofi","punjabi","romantic"})
            if(SongPicker.list(c).length<30) sizes=false;
        if(sizes){pass++;System.out.println("PASS  har list 15-20 naam");}
        else {fail++;System.out.println("FAIL  list size");}
        // save/load ke baad bhi pichla song repeat na ho
        ConversationBrain bs2 = new ConversationBrain();
        bs2.loadMemory(bs.serializeMemory());
        CommandParser.Result r4 = bs2.process("dusra wala","Siri");
        if(r4.action.equals("YOUTUBE_SEARCH") && !r4.arg.equals("kesariya song")
            && r4.label.contains("laga rahi hoon")){pass++;System.out.println("PASS  [brain] load ke baad dusra "+r4);}
        else {fail++;System.out.println("FAIL  [brain] load ke baad dusra "+r4);}


        // v3.5: YouTube jawab me song ka naam, video-number wali baat kabhi nahi
        boolean replyOk = true;
        for (boolean play : new boolean[]{true, false})
            for (boolean auto : new boolean[]{true, false})
                for (String ann : new String[]{null, "", "Boss, \"Lag Ja Gale\" laga rahi hoon."}) {
                    String rep = ConversationBrain.youtubeReply("lag ja gale song", play, auto, ann);
                    String low = rep.toLowerCase();
                    if (low.contains("pehla video") || low.contains("pehle video")
                            || low.contains("first video")) replyOk = false;
                    if (play && auto && (ann == null || ann.isEmpty())
                            && !rep.contains("lag ja gale song")) replyOk = false;
                }
        // brain ke song jawabon me bhi wahi baat kabhi na aaye
        ConversationBrain br = new ConversationBrain();
        for (String in : new String[]{"koi bhi hindi song chalao", "dusra wala",
                "romantic song chalao", "Kesariya chalao"}) {
            String lab = br.process(in, "Siri").label.toLowerCase();
            if (lab.contains("pehla video") || lab.contains("pehle video")) replyOk = false;
        }
        if (replyOk) { pass++; System.out.println("PASS  youtube jawab: naam bolo, video-number kabhi nahi"); }
        else { fail++; System.out.println("FAIL  youtube jawab"); }

        // v3.5 A-Z audit fixes
        check("3 jod 4","CALC_RESULT","7");
        check("das jod paanch","CALC_RESULT","15");
        check("2.5 guna 4","CALC_RESULT","10");
        check("7:30 baje alarm lagao","ALARM","7");
        check("call nahi karni mummy ko","CHAT",null);
        check("gana nahi chalana","CHAT",null);
        check("brightness band karo","BRIGHTNESS","down");
        check("torch ki battery kitni hai","BATTERY",null);
        check("youtube par pehla gana chalao","SONG_ASK",null);
        check("youtube par video chalao","SONG_ASK",null);
        check("youtube par kuch bhi chalao","SONG_AUTO",null);
        check("gaane chalao","SONG_ASK",null);
        check("arijit ke gaane sunao","YOUTUBE_SEARCH","arijit");
        check("whatsapp par gana chalao","SONG_ASK",null);
        check("comedy video chalao","YOUTUBE_SEARCH","comedy");
        check("news chalao","YOUTUBE_SEARCH","news");
        check("message karo mummy ko kal aaunga","WHATSAPP_MESSAGE","mummy");
        check("sms bhejo mummy ko","SMS_TO","mummy");
        // brain: message body strong-command se na khaye
        ConversationBrain bm = new ConversationBrain();
        checkBrain(bm,"message karo","ASK","MSG_WHO");
        checkBrain(bm,"mummy","ASK","MSG_BODY");
        CommandParser.Result rb = bm.process("kal youtube kholo","Siri");
        if(rb.action.equals("WHATSAPP_MESSAGE") && rb.arg2.contains("youtube")){pass++;System.out.println("PASS  [brain] msg body bacha "+rb);}
        else {fail++;System.out.println("FAIL  [brain] msg body -> "+rb);}
        // brain: bore -> gana chalao seedha gana, dobara sawal nahi
        ConversationBrain bb = new ConversationBrain();
        bb.process("bore ho raha hai","Siri");
        CommandParser.Result rbb = bb.process("gana chalao","Siri");
        if(rbb.action.equals("YOUTUBE_SEARCH")){pass++;System.out.println("PASS  [brain] bore->gana "+rbb);}
        else {fail++;System.out.println("FAIL  [brain] bore->gana "+rbb);}
        // brain: pending SONG me haan / nahi romantic
        ConversationBrain bh = new ConversationBrain();
        bh.process("gana chalao","Siri");
        CommandParser.Result rh = bh.process("haan","Siri");
        if(rh.action.equals("YOUTUBE_SEARCH") && !rh.arg.contains("haan")){pass++;System.out.println("PASS  [brain] song haan -> "+rh.arg);}
        else {fail++;System.out.println("FAIL  [brain] song haan -> "+rh);}
        ConversationBrain bn2 = new ConversationBrain();
        bn2.process("gana chalao","Siri");
        CommandParser.Result rn = bn2.process("nahi, romantic","Siri");
        if(rn.action.equals("YOUTUBE_SEARCH") && rn.arg.contains("romantic") && !rn.arg.contains("nahi")){pass++;System.out.println("PASS  [brain] nahi romantic -> "+rn.arg);}
        else {fail++;System.out.println("FAIL  [brain] nahi romantic -> "+rn);}
        // brain: gana band ke baad dusra wala purana replay na kare
        ConversationBrain bd = new ConversationBrain();
        bd.process("koi bhi hindi song chalao","Siri");
        bd.process("gana band karo","Siri");
        CommandParser.Result rd = bd.process("dusra wala","Siri");
        if(!rd.action.equals("YOUTUBE_SEARCH")){pass++;System.out.println("PASS  [brain] band ke baad dusra nahi "+rd.action);}
        else {fail++;System.out.println("FAIL  [brain] band ke baad dusra -> "+rd);}
        // brain: pending search/call me akela haan execute na ho
        ConversationBrain bcallX35 = new ConversationBrain();
        bcallX35.process("call karo","Siri");
        CommandParser.Result rc = bcallX35.process("haan","Siri");
        if(rc.action.equals("ASK")){pass++;System.out.println("PASS  [brain] call haan dobara poochha");}
        else {fail++;System.out.println("FAIL  [brain] call haan -> "+rc);}


        // ---- v3.6 train: message har order me, asal me ho jaye ----
        check("papa ko message karo hi","WHATSAPP_MESSAGE","papa|hi");
        check("पापा को मैसेज करो हाय","WHATSAPP_MESSAGE","papa");
        check("papa ko WhatsApp par hi bhejo","WHATSAPP_MESSAGE","papa|hi");
        check("व्हाट्सएप पर पापा को हाय भेजो","WHATSAPP_MESSAGE","papa");
        check("WhatsApp par papa ko message karo hi","WHATSAPP_MESSAGE","papa|hi");
        check("message karo papa ko hi","WHATSAPP_MESSAGE","papa|hi");
        check("papa ko hi bhejo","WHATSAPP_MESSAGE","papa|hi");
        check("mummy ko message karo kal aaunga","WHATSAPP_MESSAGE","mummy|kal");
        check("मम्मी को व्हाट्सएप पर खाना खा लिया भेजो","WHATSAPP_MESSAGE","mummy");
        check("bhai ko message karo paise bhej diye","WHATSAPP_MESSAGE","bhai|paise");
        check("भाई को मैसेज करो कल मिलते हैं","WHATSAPP_MESSAGE","bhai");
        check("didi ko WhatsApp par photo bhej di bhejo","WHATSAPP_MESSAGE","didi");
        check("dost ko message karo party kal hai","WHATSAPP_MESSAGE","dost|party");
        check("chacha ko message karo namaste","WHATSAPP_MESSAGE","chacha");
        check("papa ko sms karo hi","SMS_TO","papa|hi");
        check("sms karo papa ko hi","SMS_TO","papa|hi");
        check("papa ko message karo","WHATSAPP_MESSAGE","papa");
        check("WhatsApp kholo aur papa ko message karo hi","WHATSAPP_MESSAGE","papa|hi");
        check("hey siri papa ko message karo hi","WHATSAPP_MESSAGE","papa|hi");
        check("हे सिरी पापा को मैसेज करो हाय","WHATSAPP_MESSAGE","papa");
        // khud ko message (user ka exact test)
        check("khud ko message karo hi","WHATSAPP_MESSAGE","__self__|hi");
        check("mujhe message karo test","WHATSAPP_MESSAGE","__self__|test");
        check("mere number par message karo hi","WHATSAPP_MESSAGE","__self__|hi");
        check("mere hi number par WhatsApp message karo hi","WHATSAPP_MESSAGE","__self__|hi");
        check("खुद को मैसेज करो हाय","WHATSAPP_MESSAGE","__self__");
        check("Khud ko message karo, mere hi number par, Sumit Yadav naam hai, usi ko message karo hi",
              "WHATSAPP_MESSAGE","sumit yadav|hi");
        check("Sumit Yadav ko message karo hi","WHATSAPP_MESSAGE","sumit yadav|hi");
        check("Sumit ko WhatsApp par hi bhejo","WHATSAPP_MESSAGE","sumit|hi");
        check("message karo khud ko hi","WHATSAPP_MESSAGE","__self__|hi");
        // call / gana / alarm / torch / app — aam bol-chaal
        check("papa ko call karo","CALL_NAME","papa");
        check("मम्मी को कॉल करो","CALL_NAME","mummy");
        check("bhai ko phone karo","CALL_NAME","bhai");
        check("call karo papa ko","CALL_NAME","papa");
        check("WhatsApp par papa ko call karo","WHATSAPP_CALL","papa");
        check("gana chalao","SONG_ASK",null);
        check("koi bhi hindi song chalao","SONG_AUTO",null);
        check("arijit singh ka gana chalao","YOUTUBE_SEARCH","arijit");
        check("YouTube par lag ja gale chalao","YOUTUBE_SEARCH","lag ja gale");
        check("subah 6 baje alarm lagao","ALARM","6");
        check("7 baje ka alarm lagao","ALARM","7");
        check("alarm lagao subah paanch baje","ALARM","5");
        check("10 minute ka timer lagao","TIMER","600");
        check("torch chalao","TORCH","on");
        check("टॉर्च बंद करो","TORCH","off");
        check("flashlight on karo","TORCH","on");
        check("WhatsApp kholo","OPEN_APP","com.whatsapp");
        check("instagram khol do","OPEN_APP","com.instagram");
        check("camera kholo","CAMERA",null);
        check("volume badhao","VOLUME","up");
        check("awaaz kam karo","VOLUME","down");
        check("battery kitni hai","BATTERY",null);
        check("samay kya hai","TIME",null);
        check("accessibility settings kholo","SETTINGS_SHORTCUT","accessibility");
        check("papa ka number batao","CONTACT_NUMBER","papa");
        check("Sumit ka number batao","CONTACT_NUMBER","sumit");
        // brain: contact na mile to number poochho, jawab par bhej do
        ConversationBrain bnum = new ConversationBrain();
        CommandParser.Result askN = bnum.askNumber("papa","hi","whatsapp");
        if(askN.action.equals("ASK")){pass++;System.out.println("PASS  [brain] number poochha");}
        else {fail++;System.out.println("FAIL  [brain] number poochha -> "+askN);}
        checkBrain(bnum,"9876543210","WHATSAPP_NUMBER","9876543210|hi");
        // brain: papa ko message karo hi seedha execute-ready
        ConversationBrain bpapa = new ConversationBrain();
        checkBrain(bpapa,"papa ko message karo hi","WHATSAPP_MESSAGE","papa|hi");
        checkBrain(bpapa,"khud ko message karo hi","WHATSAPP_MESSAGE","__self__|hi");

        // ---- v3.7 parity: original feature-list ke lawful kaam ----
        check("ye likho hello boss","TYPE_TEXT","hello boss");
        check("screen par likho kal aaunga","TYPE_TEXT","kal");
        check("type karo namaste","TYPE_TEXT","namaste");
        check("notification panel kholo","NOTIFICATION_PANEL",null);
        check("photo khicho","PHOTO_CAPTURE",null);
        check("सेल्फी लो","PHOTO_CAPTURE",null);
        check("screenshot bhejo","SCREENSHOT_SHARE",null);
        check("screenshot share karo","SCREENSHOT_SHARE",null);
        check("kya kya yaad hai","MEMORY_LIST",null);
        check("sab bhool jao","MEMORY_FORGET",null);
        check("update check karo","UPDATE_CHECK",null);
        check("version batao","UPDATE_CHECK",null);
        check("screen padho","SCREEN_READ",null);
        check("notification padho","NOTIFICATION_READ",null);
        check("call uthao","ANSWER_CALL",null);
        check("phone lock karo","LOCK",null);

        // ---- v4.0: atka pending state / "haay message karo" ----
        check("हाय मैसेज करो","MESSAGE_ASK","whatsapp|hi");
        check("hi message karo","MESSAGE_ASK","whatsapp|hi");
        check("hello message bhejo","MESSAGE_ASK","whatsapp|hello");
        ConversationBrain bhi = new ConversationBrain();
        checkBrain(bhi,"हाय मैसेज करो","ASK","MSG_WHO");
        checkBrain(bhi,"papa","WHATSAPP_MESSAGE","papa|hi");
        // purana MSG_NUMBER pending naye command ko na fasaye
        ConversationBrain bstuck = new ConversationBrain();
        bstuck.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck,"हाय मैसेज करो","ASK","MSG_WHO");
        checkBrain(bstuck,"mummy","WHATSAPP_MESSAGE","mummy|hi");
        ConversationBrain bstuck2 = new ConversationBrain();
        bstuck2.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck2,"YouTube kholo","OPEN_APP","youtube");
        // v4.1 exact user case: number poochhne ke baad naya command =
        // wahi kaam ho, "number samajh nahi aaya" kabhi na aaye
        ConversationBrain bstuck3 = new ConversationBrain();
        bstuck3.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck3,"YouTube open karo","OPEN_APP","youtube");
        ConversationBrain bstuck4 = new ConversationBrain();
        bstuck4.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck4,"यूट्यूब ओपन करो","OPEN_APP","youtube");
        ConversationBrain bstuck5 = new ConversationBrain();
        bstuck5.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck5,"torch chalao","TORCH","on");
        ConversationBrain bstuck6 = new ConversationBrain();
        bstuck6.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck6,"gana chalao","ASK","SONG");
        ConversationBrain bstuck7 = new ConversationBrain();
        bstuck7.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck7,"joke sunao","JOKE",null);
        ConversationBrain bstuck8 = new ConversationBrain();
        bstuck8.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck8,"9876543210","WHATSAPP_NUMBER","9876543210");
        // voice galat suna command (UNKNOWN) bhi number par na atke:
        // UNKNOWN wapas jaye taaki Gemini dimag samajh le
        ConversationBrain bstuck9 = new ConversationBrain();
        bstuck9.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck9,"yutub wala kholo","OPEN_APP","youtube");
        ConversationBrain bstuck10 = new ConversationBrain();
        bstuck10.askNumber("papa","hi","whatsapp");
        checkBrain(bstuck10,"kuch ajeeb sa karo","UNKNOWN",null);
        // number do baar na samajh aaye to state chhod kar kisko poochhe
        ConversationBrain bnum2 = new ConversationBrain();
        bnum2.askNumber("papa","hi","whatsapp");
        checkBrain(bnum2,"kya","ASK","MSG_NUMBER");
        checkBrain(bnum2,"kuch nahi","ASK","MSG_WHO");
        // sahi number ab bhi chale
        ConversationBrain bnum3 = new ConversationBrain();
        bnum3.askNumber("papa","hi","whatsapp");
        checkBrain(bnum3,"9876543210","WHATSAPP_NUMBER","9876543210|hi");
        // pending 60 second me expire
        ConversationBrain bexp = new ConversationBrain();
        long et0 = System.currentTimeMillis();
        bexp.setNowForTest(et0);
        checkBrain(bexp,"gana chalao","ASK","SONG");
        bexp.setNowForTest(et0 + 61*1000);
        checkBrain(bexp,"arijit singh","UNKNOWN","arijit singh");
        // 60 second ke andar jawab chale
        ConversationBrain bexp2 = new ConversationBrain();
        bexp2.setNowForTest(et0);
        checkBrain(bexp2,"gana chalao","ASK","SONG");
        bexp2.setNowForTest(et0 + 30*1000);
        checkBrain(bexp2,"koi bhi hindi old song","YOUTUBE_SEARCH",null);
        // chhodo/band karo par pending turant khatm
        ConversationBrain bcan = new ConversationBrain();
        bcan.askNumber("papa","hi","whatsapp");
        checkBrain(bcan,"chhodo","CHAT",null);
        checkBrain(bcan,"gana chalao","ASK","SONG");
        checkBrain(bcan,"band karo","CHAT",null);
        // MSG_BODY pending me naya saaf command jeete
        ConversationBrain bbody = new ConversationBrain();
        checkBrain(bbody,"papa ko message karo","ASK","MSG_BODY");
        checkBrain(bbody,"torch chalao","TORCH","on");

        // ---- v4.2 screenshot wale exact command ----
        check("युटुब ओपन करो और उसमें कोई सभी हिंदी सॉन्ग प्ले करो जो कि एकदम हिट हो",
                "YOUTUBE_SEARCH","best hit hindi songs|play");
        checkExact("व्हाट्सएप ओपन करो और पापा को हाय मैसेज सेंड करो",
                "WHATSAPP_MESSAGE","papa","hi");
        check("हे सिरी ओपन युटुब एंड सर्च सम सुमित 06 एंड सब्सक्राइब कर और चैनल को",
                "YOUTUBE_SUBSCRIBE","sms sumit 06");
        check("युटुब ओपन करो और उसमें सर्च करो एसएमएस सुमित 06 और उसे चैनल को सब्सक्राइब करो",
                "YOUTUBE_SUBSCRIBE","sms sumit 06");
        // message text me kaam-shabd nahi: sirf asal baat
        checkExact("WhatsApp open karo aur papa ko hi message bhejo",
                "WHATSAPP_MESSAGE","papa","hi");
        checkExact("papa ko hi message bhejo","WHATSAPP_MESSAGE","papa","hi");
        checkExact("mummy ko kal aaunga message karo","WHATSAPP_MESSAGE","mummy","kal aaunga");
        checkExact("papa ko hi massage bhejo","WHATSAPP_MESSAGE","papa","hi");

        check("screen par kya hai","SCREEN_READ",null);
        check("ye padho","SCREEN_READ",null);
        check("is par kya likha hai","SCREEN_ASK",null);
        check("reply kya karun","SCREEN_ASK",null);
        check("phone dhundho","FIND_PHONE",null);
        check("aaj ka haal batao","DAILY_BRIEFING",null);
        check("clipboard padho","CLIPBOARD_READ",null);
        check("copy karo namaste boss","CLIPBOARD_COPY","namaste boss");

        // ===== parser fix round: audit bug 1-14 =====
        // 1) akela subscribe -> SUBSCRIBE_ASK pending, jawab channel naam
        check("subscribe karo","SUBSCRIBE_ASK",null);
        check("channel subscribe karo","SUBSCRIBE_ASK",null);
        check("सब्सक्राइब करो","SUBSCRIBE_ASK",null);
        ConversationBrain bsub = new ConversationBrain();
        checkBrain(bsub,"subscribe karo","ASK","SUBSCRIBE");
        checkBrain(bsub,"sms sumit 06","YOUTUBE_SUBSCRIBE","sms sumit 06");
        ConversationBrain bsub2 = new ConversationBrain();
        checkBrain(bsub2,"channel subscribe karo","ASK","SUBSCRIBE");
        checkBrain(bsub2,"sms sumit 06 channel","YOUTUBE_SUBSCRIBE","sms sumit 06");
        // 2) paise/photo/file/video/location message-text na bane
        check("papa ko paise bhejo","UNKNOWN",null);
        check("mummy ko photo bhejo","UNKNOWN",null);
        check("papa ko file bhejo","UNKNOWN",null);
        check("mummy ko video bhejo","UNKNOWN",null);
        check("papa ko location bhejo","UNKNOWN",null);
        checkExact("bhai ko message karo paise bhej diye","WHATSAPP_MESSAGE","bhai","paise bhej diye");
        // 3) khud ko call/message, pending jawab me bhi
        check("khud ko call karo","CALL_NAME","__self__");
        check("mere number par call karo","CALL_NAME","__self__");
        check("apne number par call karo","CALL_NAME","__self__");
        ConversationBrain bself = new ConversationBrain();
        checkBrain(bself,"message karo","ASK","MSG_WHO");
        checkBrain(bself,"khud ko","ASK","MSG_BODY");
        checkBrain(bself,"hi","WHATSAPP_MESSAGE","__self__|hi");
        ConversationBrain bself2 = new ConversationBrain();
        checkBrain(bself2,"call karo","ASK","CALL");
        checkBrain(bself2,"khud ko","CALL_NAME","__self__");
        ConversationBrain bself3 = new ConversationBrain();
        checkBrain(bself3,"hi message karo","ASK","MSG_WHO");
        checkBrain(bself3,"khud ko","WHATSAPP_MESSAGE","__self__|hi");
        // 4) whatsapp message karo hi: body khali na ho
        checkExact("papa ko whatsapp message karo hi","WHATSAPP_MESSAGE","papa","hi");
        // 5) pending re-ask limit: 2 garbage ke baad pending chhod do
        ConversationBrain blim = new ConversationBrain();
        checkBrain(blim,"alarm lagao","ASK","ALARM");
        checkBrain(blim,"kuch ajeeb","ASK","ALARM");
        checkBrain(blim,"phir garbage xyz","CHAT","chhod diya");
        if(blim.pendingKind().isEmpty()){pass++;System.out.println("PASS  [brain] alarm pending chhuta");}
        else {fail++;System.out.println("FAIL  [brain] alarm pending atka "+blim.pendingKind());}
        ConversationBrain blim2 = new ConversationBrain();
        checkBrain(blim2,"timer lagao","ASK","TIMER");
        checkBrain(blim2,"kuch ajeeb","ASK","TIMER");
        checkBrain(blim2,"phir garbage","CHAT","chhod diya");
        ConversationBrain blim3 = new ConversationBrain();
        checkBrain(blim3,"search karo","ASK","SEARCH");
        checkBrain(blim3,"kuch bhi","ASK","SEARCH");
        checkBrain(blim3,"koi bhi","CHAT","chhod diya");
        ConversationBrain blim4 = new ConversationBrain();
        checkBrain(blim4,"kal yaad dilana dawai","ASK","REMINDER");
        checkBrain(blim4,"kuch ajeeb","ASK","REMINDER");
        checkBrain(blim4,"phir garbage","CHAT","chhod diya");
        // 1 garbage ke baad sahi jawab ab bhi chale
        ConversationBrain blim5 = new ConversationBrain();
        checkBrain(blim5,"alarm lagao","ASK","ALARM");
        checkBrain(blim5,"kuch ajeeb","ASK","ALARM");
        checkBrain(blim5,"subah 7 baje","ALARM","7");
        ConversationBrain blim6 = new ConversationBrain();
        checkBrain(blim6,"search karo","ASK","SEARCH");
        checkBrain(blim6,"kuch bhi","ASK","SEARCH");
        checkBrain(blim6,"Delhi ka mausam","WEB_SEARCH","Delhi");
        // 6) number shabdon me, MSG_NUMBER aur CALL pending dono me
        ConversationBrain bspk = new ConversationBrain();
        bspk.askNumber("papa","hi","whatsapp");
        checkBrain(bspk,"nau aath saat chhe paanch chaar teen do ek shunya",
                "WHATSAPP_NUMBER","9876543210|hi");
        ConversationBrain bspk2 = new ConversationBrain();
        checkBrain(bspk2,"call karo","ASK","CALL");
        checkBrain(bspk2,"nau aath saat chhe paanch chaar teen do ek shunya",
                "CALL_NUMBER","9876543210");
        ConversationBrain bspk3 = new ConversationBrain();
        bspk3.askNumber("papa","hi","whatsapp");
        checkBrain(bspk3,"नौ आठ सात छह पाँच चार तीन दो एक शून्य",
                "WHATSAPP_NUMBER","9876543210");
        // 7) gaane ke naam: SongPicker naam pehle, paas-maps na lage
        checkExact("tum hi ho gana chalao","YOUTUBE_SEARCH","tum hi ho song","play");
        checkExact("tum hi ho chalao","YOUTUBE_SEARCH","tum hi ho song","play");
        checkExact("mere sapno ki rani chalao","YOUTUBE_SEARCH","mere sapno ki rani song","play");
        checkExact("pal pal dil ke paas chalao","YOUTUBE_SEARCH","pal pal dil ke paas song","play");
        // 8) compound: pehla kaam jeete, map-order nahi
        check("youtube kholo aur torch chalao","OPEN_APP","com.google.android.youtube");
        check("facebook kholo aur instagram kholo","OPEN_APP","com.facebook.katana");
        check("instagram kholo aur facebook kholo","OPEN_APP","com.instagram.android");
        check("facebook instagram kholo","OPEN_APP","com.facebook.katana");
        // 9) raat 12 = 0, dopahar 12 = 12
        checkExact("raat 12 baje alarm lagao","ALARM","0","0");
        checkExact("alarm lagao raat baarah baje","ALARM","0","0");
        checkExact("dopahar 12 baje alarm lagao","ALARM","12","0");
        // 10) percent bare/aadha/Devanagari + dedh minute timer
        check("volume 50 karo","VOLUME","percent:50");
        check("brightness 50 karo","BRIGHTNESS","percent:50");
        check("volume aadha karo","VOLUME","percent:50");
        check("brightness aadha karo","BRIGHTNESS","percent:50");
        check("वॉल्यूम ५० प्रतिशत करो","VOLUME","percent:50");
        check("volume pachas karo","VOLUME","percent:50");
        checkExact("dedh minute timer","TIMER","90","");
        checkExact("dedh minute timer lagao","TIMER","90","");
        // 11) best/hit: sawal nahi, NEW se naam; youtube search = SEARCH_ASK
        check("best song chalao","SONG_AUTO","new");
        check("hit gana chalao","SONG_AUTO","new");
        check("youtube par search karo","SEARCH_ASK","youtube");
        for(String in : new String[]{"best song chalao","hit gana chalao"}){
            ConversationBrain bb11 = new ConversationBrain();
            CommandParser.Result r11 = bb11.process(in,"Siri");
            boolean inNew=false;
            for(String n : SongPicker.list(SongPicker.NEW))
                if(r11.arg.equals(n.toLowerCase()+" song")) inNew=true;
            if(r11.action.equals("YOUTUBE_SEARCH") && inNew){pass++;System.out.println("PASS  [brain] "+in+" -> NEW naam "+r11.arg);}
            else {fail++;System.out.println("FAIL  [brain] "+in+" -> "+r11);}
        }
        ConversationBrain byts = new ConversationBrain();
        checkBrain(byts,"youtube par search karo","ASK","SEARCH");
        checkBrain(byts,"comedy","YOUTUBE_SEARCH","comedy");
        // 12) canned variant ghumein + akela haan replay na kare
        {
            ConversationBrain bv12 = new ConversationBrain();
            java.util.Set<String> seen = new java.util.HashSet<>();
            boolean unknownOk = true;
            for(int i=0;i<4;i++) {
                CommandParser.Result ur = bv12.process("xyzzy ajeeb baat "+i,"Siri");
                seen.add(ur.arg);
                if(!ur.action.equals("UNKNOWN") || !ur.arg.equals("xyzzy ajeeb baat "+i))
                    unknownOk = false;
            }
            if(unknownOk && seen.size()==4){pass++;System.out.println("PASS  [brain] UNKNOWN dimag raasta, jumla saath");}
            else {fail++;System.out.println("FAIL  [brain] UNKNOWN dimag "+seen);}
            ConversationBrain bn12 = new ConversationBrain();
            seen.clear();
            for(String in : new String[]{"torch mat chalao","gana mat chalao",
                    "youtube mat kholo","mummy ko call mat karo"})
                seen.add(bn12.process(in,"Siri").arg);
            if(seen.size()==4){pass++;System.out.println("PASS  [brain] negation 4 variant");}
            else {fail++;System.out.println("FAIL  [brain] negation variant "+seen);}
            ConversationBrain bc12 = new ConversationBrain();
            seen.clear();
            for(int i=0;i<4;i++){ bc12.process("gana chalao","Siri");
                seen.add(bc12.process("chhodo","Siri").arg); }
            if(seen.size()==4){pass++;System.out.println("PASS  [brain] cancel 4 variant");}
            else {fail++;System.out.println("FAIL  [brain] cancel variant "+seen);}
        }
        ConversationBrain bhaan = new ConversationBrain();
        checkBrain(bhaan,"arijit ka gana chalao","YOUTUBE_SEARCH","arijit");
        checkBrain(bhaan,"haan","CHAT","boliye");
        checkBrain(bhaan,"wahi wala","YOUTUBE_SEARCH","arijit");
        // 13) NEW list duplicate nahi (har list ke andar naam ek hi baar)
        {
            boolean uniq=true;
            for(String c : new String[]{"old","new","bhajan","lofi","punjabi","romantic"}){
                java.util.Set<String> set=new java.util.HashSet<>(
                        java.util.Arrays.asList(SongPicker.list(c)));
                if(set.size()!=SongPicker.list(c).length) uniq=false;
            }
            if(uniq){pass++;System.out.println("PASS  SongPicker lists duplicate-free");}
            else {fail++;System.out.println("FAIL  SongPicker duplicate");}
        }
        // 14) web query saaf: wake/filler nahi, pronoun-only UNKNOWN
        checkExact("hey siri bharat ki rajdhani kya hai","UNKNOWN",
                "hey siri bharat ki rajdhani kya hai","");
        check("ye kya hai","UNKNOWN",null);
        check("kaun hai wo","UNKNOWN",null);
        check("yeh kya hai","UNKNOWN",null);

        // ===== v4.5 recheck round-3 audit fixes =====
        // 1) rakam message-text na bane, "message karo" saaf ho tabhi text
        check("papa ko 500 paise bhejo","UNKNOWN",null);
        check("papa ko 500 rupaye bhejo","UNKNOWN",null);
        check("papa ko 500 bhejo","UNKNOWN",null);
        check("papa ko whatsapp par 500 bhejo","UNKNOWN",null);
        check("पापा को ५०० रुपये भेजो","UNKNOWN",null);
        check("papa ko paanch sau rupaye bhejo","UNKNOWN",null);
        checkExact("papa ko message karo 500 paise","WHATSAPP_MESSAGE","papa","500 paise");
        checkExact("papa ko 500 paise message karo","WHATSAPP_MESSAGE","papa","500 paise");
        checkExact("papa ko sms karo 500 paise","SMS_TO","papa","500 paise");
        check("papa ko 500 rupaye whatsapp par bhejo","UNKNOWN",null);
        checkExact("mujhe hi bhejo","WHATSAPP_MESSAGE","__self__","hi");
        // 2) pending loop: 2 galat jawab ke baad pending chhod do
        ConversationBrain bloop1 = new ConversationBrain();
        checkBrain(bloop1,"call karo","ASK","CALL");
        checkBrain(bloop1,"haan","ASK","CALL");
        checkBrain(bloop1,"haan","CHAT","chhod diya");
        if(bloop1.pendingKind().isEmpty()){pass++;System.out.println("PASS  [brain] call pending chhuta");}
        else {fail++;System.out.println("FAIL  [brain] call pending atka "+bloop1.pendingKind());}
        ConversationBrain bloop2 = new ConversationBrain();
        checkBrain(bloop2,"message karo","ASK","MSG_WHO");
        checkBrain(bloop2,"ko","ASK","MSG_WHO");
        checkBrain(bloop2,"ko","CHAT","chhod diya");
        if(bloop2.pendingKind().isEmpty()){pass++;System.out.println("PASS  [brain] message pending chhuta");}
        else {fail++;System.out.println("FAIL  [brain] message pending atka "+bloop2.pendingKind());}
        ConversationBrain bloop3 = new ConversationBrain();
        checkBrain(bloop3,"rasta batao","ASK","MAPS");
        checkBrain(bloop3,"haan","ASK","MAPS");
        checkBrain(bloop3,"haan","CHAT","chhod diya");
        // 3) khud-ko har order me + seedha spoken-number call
        checkExact("mujhe whatsapp par call karo","WHATSAPP_CALL","__self__","");
        checkExact("whatsapp par mujhe call karo","WHATSAPP_CALL","__self__","");
        checkExact("mujhe sms bhejo hi","SMS_TO","__self__","hi");
        checkExact("mujhe whatsapp par message karo hi","WHATSAPP_MESSAGE","__self__","hi");
        checkExact("mera naam sumit hai usi ko message karo hi","WHATSAPP_MESSAGE","sumit","hi");
        checkExact("mera naam sumit yadav hai usi ko message karo hi","WHATSAPP_MESSAGE","sumit yadav","hi");
        checkExact("nau aath saat chhe paanch chaar teen do ek shunya ko call karo",
                "CALL_NUMBER","9876543210","");
        // 4) pending ke beech baatcheet jawab na bane
        ConversationBrain bchat1 = new ConversationBrain();
        checkBrain(bchat1,"gana chalao","ASK","SONG");
        checkBrain(bchat1,"namaste","GREETING",null);
        checkBrain(bchat1,"gana chalao","ASK","SONG");
        ConversationBrain bchat2 = new ConversationBrain();
        checkBrain(bchat2,"call karo","ASK","CALL");
        checkBrain(bchat2,"kaise ho","HOW_ARE_YOU",null);
        ConversationBrain bchat3 = new ConversationBrain();
        checkBrain(bchat3,"message karo","ASK","MSG_WHO");
        checkBrain(bchat3,"namaste","GREETING",null);
        // lekin MSG_BODY me "namaste" asal message-text hai
        ConversationBrain bchat4 = new ConversationBrain();
        checkBrain(bchat4,"papa ko message karo","ASK","MSG_BODY");
        checkBrain(bchat4,"namaste","WHATSAPP_MESSAGE","papa|namaste");
        // 5) spoken number: 11+ ank truncate nahi, double/triple chale
        check("nau aath saat chhe paanch chaar teen do ek shunya nau ko call karo","CALL_ASK",null);
        ConversationBrain bnumR3 = new ConversationBrain();
        checkBrain(bnumR3,"call karo","ASK","CALL");
        checkBrain(bnumR3,"nau aath saat chhe paanch chaar teen do ek shunya nau","ASK","CALL");
        checkBrain(bnumR3,"double nau aath saat chhe paanch chaar teen do ek","CALL_NUMBER","9987654321");
        ConversationBrain bnumR4 = new ConversationBrain();
        bnumR4.askNumber("papa","hi","whatsapp");
        checkBrain(bnumR4,"nau aath saat chhe paanch chaar teen do ek shunya nau","ASK","MSG_NUMBER");
        checkBrain(bnumR4,"triple nau aath saat chhe paanch chaar teen do","WHATSAPP_NUMBER","9998765432|hi");
        // 6) sawal ko command na samjho, asal command offline rahe
        check("youtube kya hai","UNKNOWN","youtube kya hai");
        check("wifi kya hai","UNKNOWN","wifi kya hai");
        check("wifi band hai kya","UNKNOWN","wifi band hai kya");
        check("camera kya hai","UNKNOWN","camera kya hai");
        check("alarm kya hota hai","UNKNOWN","alarm kya hota hai");
        check("kya tum gana chala sakti ho","UNKNOWN",null);
        checkExact("wifi chalao","SETTINGS_SHORTCUT","wifi_on","");
        check("youtube kholo","OPEN_APP","com.google.android.youtube");
        check("samay kya hai","TIME",null);
        // 7) chup karo = STOP_CONTEXT
        check("chup karo","STOP_CONTEXT",null);
        check("chup ho jao","STOP_CONTEXT",null);
        ConversationBrain bchup = new ConversationBrain();
        checkBrain(bchup,"gana chalao","ASK","SONG");
        checkBrain(bchup,"chup karo","STOP_CONTEXT",null);
        // 8) wifi arg band/on alag
        checkExact("wifi band karo","SETTINGS_SHORTCUT","wifi_off","");
        checkExact("wifi on karo","SETTINGS_SHORTCUT","wifi_on","");
        checkExact("wifi kholo","SETTINGS_SHORTCUT","wifi","");
        // 9) compound: parser pehla kaam sahi rakhe
        check("youtube kholo aur torch chalao","OPEN_APP","com.google.android.youtube");
        check("torch chalao aur youtube kholo","TORCH","on");


        // ===== v4.6 audit: dimag raasta / gana / message / subscribe /
        //       app kholna / compound / pending =====
        // 1) dimag jawab raasta: UNKNOWN canned me na atke, jumla saath jaye
        checkBrain(new ConversationBrain(),"kya tum gana chala sakti ho","UNKNOWN","kya tum gana chala sakti ho");
        checkBrain(new ConversationBrain(),"papa ko paise bhejo","UNKNOWN","papa ko paise bhejo");
        checkBrain(new ConversationBrain(),"mujhe ek kahani sunao","UNKNOWN","kahani");
        check("mera dost kaun hai","UNKNOWN",null);
        check("tumhe gana pasand hai kya","UNKNOWN",null);
        check("bharat ki rajdhani kya hai","UNKNOWN","rajdhani");
        check("youtube kya hai","UNKNOWN","youtube kya hai");
        // pending ke beech capability sawal gana/call/search na bane
        ConversationBrain bcap1 = new ConversationBrain();
        checkBrain(bcap1,"gana chalao","ASK","SONG");
        checkBrain(bcap1,"kya tum gana chala sakti ho","UNKNOWN","sakti ho");
        ConversationBrain bcap2 = new ConversationBrain();
        checkBrain(bcap2,"search karo","ASK","SEARCH");
        checkBrain(bcap2,"kya tum gana chala sakti ho","UNKNOWN","sakti ho");
        // 2) gana: purane gane, pending known naam exact
        check("purane gane chalao","YOUTUBE_SEARCH","hindi old songs");
        check("naye gane chalao","YOUTUBE_SEARCH","naye songs");
        ConversationBrain bg46 = new ConversationBrain();
        checkBrain(bg46,"purane gane chalao","YOUTUBE_SEARCH","laga rahi hoon");
        ConversationBrain bg47 = new ConversationBrain();
        checkBrain(bg47,"gana chalao","ASK","SONG");
        checkBrain(bg47,"tum hi ho","YOUTUBE_SEARCH","tum hi ho song");
        ConversationBrain bg48 = new ConversationBrain();
        checkBrain(bg48,"gana chalao","ASK","SONG");
        checkBrain(bg48,"kesariya","YOUTUBE_SEARCH","kesariya song");
        ConversationBrain bg49 = new ConversationBrain();
        checkBrain(bg49,"youtube par search karo","ASK","SEARCH");
        checkBrain(bg49,"kesariya gana","YOUTUBE_SEARCH","kesariya song");
        // 3) message text nikalna
        checkExact("papa ko good morning message karo","WHATSAPP_MESSAGE","papa","good morning");
        checkExact("good morning papa ko message karo","WHATSAPP_MESSAGE","papa","good morning");
        checkExact("papa ko message karo good morning","WHATSAPP_MESSAGE","papa","good morning");
        checkExact("dhanyavaad papa ko message karo","WHATSAPP_MESSAGE","papa","dhanyavaad");
        checkExact("kaise ho papa ko message karo","WHATSAPP_MESSAGE","papa","kaise ho");
        checkExact("hi papa ko message karo","WHATSAPP_MESSAGE","papa","hi");
        checkExact("hi message karo papa ko","WHATSAPP_MESSAGE","papa","hi");
        checkExact("papa ko message karo ki kal aaunga","WHATSAPP_MESSAGE","papa","kal aaunga");
        checkExact("papa ko message karo paise bhejo","WHATSAPP_MESSAGE","papa","paise bhejo");
        checkExact("papa ko message karo call karo","WHATSAPP_MESSAGE","papa","call karo");
        checkExact("apne aap ko message karo hi","WHATSAPP_MESSAGE","__self__","hi");
        checkExact("mummy ko whatsapp karo hi","WHATSAPP_MESSAGE","mummy","hi");
        checkExact("papa ko hi whatsapp karo","WHATSAPP_MESSAGE","papa","hi");
        checkExact("papa par message karo hi","WHATSAPP_MESSAGE","papa","hi");
        checkExact("9876543210 par whatsapp message karo hi","WHATSAPP_MESSAGE","9876543210","hi");
        checkExact("apna number par call karo","CALL_NAME","__self__","");
        // MSG_BODY pending: greeting-message jawab text hai, naya sawal nahi
        ConversationBrain bmb46 = new ConversationBrain();
        checkBrain(bmb46,"message karo","ASK","MSG_WHO");
        checkBrain(bmb46,"papa","ASK","MSG_BODY");
        checkBrain(bmb46,"hi message karo","WHATSAPP_MESSAGE","papa|hi");
        ConversationBrain bmb47 = new ConversationBrain();
        checkBrain(bmb47,"papa ko message karo","ASK","MSG_BODY");
        checkBrain(bmb47,"ki kal aaunga","WHATSAPP_MESSAGE","papa|kal aaunga");
        ConversationBrain bmb48 = new ConversationBrain();
        checkBrain(bmb48,"papa ko message karo","ASK","MSG_BODY");
        checkBrain(bmb48,"paise bhejo","WHATSAPP_MESSAGE","papa|paise bhejo");
        // 4) subscribe: pronoun naam nahi, karke query me nahi
        check("us channel ko subscribe karo","SUBSCRIBE_ASK",null);
        check("mere channel ko subscribe karo","SUBSCRIBE_ASK",null);
        check("youtube par sms sumit 06 search karke subscribe karo","YOUTUBE_SUBSCRIBE","sms sumit 06");
        ConversationBrain bsub46 = new ConversationBrain();
        checkBrain(bsub46,"subscribe karo","ASK","SUBSCRIBE");
        checkBrain(bsub46,"us channel","ASK","SUBSCRIBE");
        checkBrain(bsub46,"sms sumit 06","YOUTUBE_SUBSCRIBE","sms sumit 06");
        // 5) app kholna phrase: descriptive wala app, koi/ek naam nahi
        check("video wala app kholo","OPEN_APP","com.google.android.youtube");
        check("video wala kholo","OPEN_APP","com.google.android.youtube");
        check("gana wala app kholo","SONG_ASK",null);
        check("call wala app kholo","OPEN_APP","Phone");
        check("chat wala app kholo","OPEN_APP","com.whatsapp");
        check("shopping wala app kholo","OPEN_APP","in.amazon");
        check("neele wala app kholo","OPEN_APP","org.telegram.messenger");
        check("neele wala gana chalao","YOUTUBE_SEARCH","neela");
        check("koi app kholo","UNKNOWN",null);
        check("ek app kholo","UNKNOWN",null);
        check("volume kholo","VOLUME","info");
        check("brightness kholo","BRIGHTNESS","info");
        // 6) compound: pehla kaam jeete, dusra naam/query/body me na ghuse
        check("torch chalao aur papa ko call karo","TORCH","on");
        check("papa ko call karo aur torch chalao","CALL_NAME","papa");
        checkExact("papa ko message karo hi aur torch chalao","WHATSAPP_MESSAGE","papa","hi");
        check("volume badhao aur gana chalao","VOLUME","up");
        check("torch band karo aur youtube kholo","TORCH","off");
        check("subscribe karo aur torch chalao","SUBSCRIBE_ASK",null);
        check("torch chalao aur subscribe karo","TORCH","on");
        check("youtube kholo phir gana chalao","SONG_ASK",null);
        check("torch chalao phir youtube kholo","TORCH","on");
        check("alarm lagao 7 baje phir torch chalao","ALARM","7");
        check("youtube kholo aur gana chalao","SONG_ASK",null);
        check("whatsapp kholo aur papa ko message karo hi","WHATSAPP_MESSAGE","papa|hi");
        checkExact("papa ko message karo main theek hoon aur kal aaunga",
                "WHATSAPP_MESSAGE","papa","main theek hoon aur kal aaunga");

        // v4.7 exact user bugs: play pakka + app ke andar ka kaam
        checkExact("YouTube par hindi song play karo","SONG_AUTO","new","");
        check("यूट्यूब पर हिंदी सॉन्ग प्ले करो","SONG_AUTO",null);
        checkExact("youtube par hindi old song play karo","SONG_AUTO","old","");
        checkExact("youtube par romantic song chalao","SONG_AUTO","romantic","");
        check("youtube par comedy video play karo","YOUTUBE_SEARCH","comedy|play");
        checkExact("Telegram open karo aur G18 ka channel open karo",
                "TELEGRAM_OPEN","g18","channel");
        checkExact("telegram par g18 channel kholo","TELEGRAM_OPEN","g18","channel");
        checkExact("g18 ka telegram channel kholo","TELEGRAM_OPEN","g18","channel");
        checkExact("टेलीग्राम खोलो और G18 का चैनल खोलो","TELEGRAM_OPEN","g18","channel");
        checkExact("telegram par study group kholo","TELEGRAM_OPEN","study","group");
        checkExact("instagram par sumit ki profile kholo",
                "INSTAGRAM_PROFILE","sumit","");
        checkExact("instagram open karo aur sumit ki profile kholo",
                "INSTAGRAM_PROFILE","sumit","");
        checkExact("whatsapp par papa ki chat kholo","WHATSAPP_CHAT","papa","");
        checkExact("whatsapp open karo aur papa ki chat kholo",
                "WHATSAPP_CHAT","papa","");
        check("youtube par sms sumit 06 ka latest video chalao",
                "YOUTUBE_SEARCH","sms sumit 06 latest video|play");
        check("youtube open karo aur tseries ka latest video play karo",
                "YOUTUBE_SEARCH","tseries latest video|play");
        check("telegram kholo","OPEN_APP","org.telegram.messenger");
        check("instagram kholo","OPEN_APP","com.instagram.android");

        // v6.3 screenshot exact: naam chhota sahi, filler naam me nahi,
        // follow arg2 me, bata do = message
        checkExact("Instagram karo aur usme Modi ki id search karo",
                "INSTAGRAM_PROFILE","modi","");
        checkExact("Tumne abhi search nahi kiya ab Instagram me search karo Modi ji ki id aur unki id follow karo",
                "INSTAGRAM_PROFILE","modi","follow");
        checkExact("Tumne abhi search nani kiya ab Instagram me search karo Modi ji ki id aur unki id follow karo",
                "INSTAGRAM_PROFILE","modi","follow");
        checkExact("instagram me narendra modi ji ko follow karo",
                "INSTAGRAM_PROFILE","narendra modi","follow");
        checkExact("instagram par modi ki id kholo",
                "INSTAGRAM_PROFILE","modi","");
        checkExact("WhatsApp open karo aur papa ko batao do ki main bazar aya hu",
                "WHATSAPP_MESSAGE","papa","main bazar aya hu");
        checkExact("Papa ko bata do ki main bazar ja raha hu",
                "WHATSAPP_MESSAGE","papa","main bazar ja raha hu");
        checkExact("papa ko bata do main bazar ja raha hu",
                "WHATSAPP_MESSAGE","papa","main bazar ja raha hu");
        checkExact("mummy ko bol do ki kal aaunga",
                "WHATSAPP_MESSAGE","mummy","kal aaunga");
        checkExact("whatsapp kholo aur mummy ko keh do ki main theek hu",
                "WHATSAPP_MESSAGE","mummy","main theek hu");
        // v6.3 ultra-fast: partial par pakka app turant khule
        check("whatsapp open karo aur papa ko",
                "OPEN_APP","com.whatsapp");
        {
            CommandParser.Result e1 = CommandParser.earlyAppOpen(
                    "whatsapp open karo aur papa ko batao do ki");
            CommandParser.Result e2 = CommandParser.earlyAppOpen(
                    "instagram karo aur usme");
            CommandParser.Result e3 = CommandParser.earlyAppOpen(
                    "whatsapp band karo");
            CommandParser.Result e4 = CommandParser.earlyAppOpen(
                    "papa ko message karo");
            boolean ok = e1 != null && e1.arg.contains("com.whatsapp")
                    && e2 != null && e2.arg.contains("com.instagram")
                    && e3 == null && e4 == null;
            if (ok) { pass++; System.out.println("PASS  earlyAppOpen partial"); }
            else { fail++; System.out.println("FAIL  earlyAppOpen partial "
                    + e1 + " " + e2 + " " + e3 + " " + e4); }
        }

        check("speaker band karo","SPEAKER","off");
        check("speaker on karo","SPEAKER","on");
        // v4.8 floating orb: wahi par chat/type/send
        check("send karo","SEND_NOW",null);
        check("bhej do","SEND_NOW",null);
        check("send daba do","SEND_NOW",null);
        checkExact("papa ki chat kholo","OPEN_CHAT","papa","");
        checkExact("mummy wali chat open karo","OPEN_CHAT","mummy","");
        checkExact("ye chat open karo","OPEN_CHAT","","");
        checkExact("chat kholo","OPEN_CHAT","","");
        check("type karo kal aaunga","TYPE_TEXT","kal aaunga");
        check("kuch type karo hello boss","TYPE_TEXT","hello boss");
        check("yahan likho main theek hoon","TYPE_TEXT","main theek hoon");
        check("chat me likho good morning","TYPE_TEXT","good morning");
        // pura message command SEND_NOW me na gire
        check("papa ko hi message bhejo","WHATSAPP_MESSAGE","papa|hi");

        // v4.9 wake phrases: ek saans me command, dono script
        checkWake("Hey Siri, YouTube kholo","YouTube kholo");
        checkWake("hey siri youtube kholo","youtube kholo");
        checkWake("हे सिरी यूट्यूब खोलो","यूट्यूब खोलो");
        checkWake("है सिरी यूट्यूब खोलो","यूट्यूब खोलो");
        checkWake("hai siri youtube kholo","youtube kholo");
        checkWake("Hey Seeri gana chalao","gana chalao");
        checkWake("Hey Siri","");
        checkWake("aaj mausam kaisa hai",null);

        // ===== FINAL audit hissa 1: wake/message/gana/subscribe/
        //       telegram/app/dimag/compound/pending =====
        // wake naam har jagah hate, naam ke beech me na ghuse
        check("suno siri gana chalao","SONG_ASK",null);
        check("oye siri torch chalao","TORCH","on");
        check("सुनो सिरी गाना चलाओ","SONG_ASK",null);
        check("सब्सक्राइब करो टीसीरीज","YOUTUBE_SUBSCRIBE","टीसीरीज");
        // message: भेज दो / verb-first / haan prefix / bhej dun-haan
        checkExact("पापा को मैसेज भेज दो हाय","WHATSAPP_MESSAGE","papa","hi");
        checkExact("पापा को हाय भेज दो","WHATSAPP_MESSAGE","papa","hi");
        checkExact("sms bhej do papa ko hi","SMS_TO","papa","hi");
        checkExact("haan papa ko message karo hi","WHATSAPP_MESSAGE","papa","hi");
        check("haan bhej do","SEND_NOW",null);
        check("ok bhej do","SEND_NOW",null);
        check("theek hai bhej do","SEND_NOW",null);
        check("haan send karo","SEND_NOW",null);
        ConversationBrain bbody9 = new ConversationBrain();
        checkBrain(bbody9,"papa ko message karo","ASK","MSG_BODY");
        checkBrain(bbody9,"bhej do","ASK","MSG_BODY"); // "do" body na bane
        checkBrain(bbody9,"hi","WHATSAPP_MESSAGE","papa|hi");
        // gana play: "ek" query na bane
        check("ek gana chalao","SONG_ASK",null);
        check("youtube par ek gana chalao","SONG_ASK",null);
        check("kesariya play karo","YOUTUBE_SEARCH","kesariya song|play");
        checkBrain(new ConversationBrain(),"ek bhajan chalao","YOUTUBE_SEARCH","laga rahi hoon");
        // subscribe har order me
        check("tseries channel subscribe karo","YOUTUBE_SUBSCRIBE","tseries");
        check("subscribe karo tseries ko","YOUTUBE_SUBSCRIBE","tseries");
        check("usko subscribe karo","SUBSCRIBE_ASK",null);
        // telegram channel: naam/join/context
        checkExact("telegram par g18 kholo","TELEGRAM_OPEN","g18","channel");
        checkExact("telegram par g18 join karo","TELEGRAM_OPEN","g18","channel");
        checkExact("telegram par study group join karo","TELEGRAM_OPEN","study","group");
        checkExact("telegram kholo aur g18 channel join karo","TELEGRAM_OPEN","g18","channel");
        check("telegram kholo aur torch chalao","OPEN_APP","org.telegram.messenger");
        check("telegram kholo","OPEN_APP","org.telegram.messenger");
        check("g18 channel kholo","UNKNOWN",null);
        ConversationBrain btg = new ConversationBrain();
        checkBrain(btg,"telegram kholo","OPEN_APP","org.telegram.messenger");
        checkBrain(btg,"g18 channel kholo","TELEGRAM_OPEN","g18|channel");
        ConversationBrain btg2 = new ConversationBrain();
        checkBrain(btg2,"telegram kholo","OPEN_APP","org.telegram.messenger");
        checkBrain(btg2,"g18 kholo","TELEGRAM_OPEN","g18|channel");
        ConversationBrain byt = new ConversationBrain();
        checkBrain(byt,"youtube kholo","OPEN_APP","com.google.android.youtube");
        checkBrain(byt,"tseries channel kholo","YOUTUBE_SEARCH","tseries");
        // app kholna + dimag sawal + compound + pending
        check("whatsapp wala app kholo","OPEN_APP","com.whatsapp");
        check("youtube app kholo","OPEN_APP","com.google.android.youtube");
        check("tum gana chala sakti ho kya","UNKNOWN",null);
        check("mujhe kahani sunao","UNKNOWN",null);
        check("gana chalao aur torch band karo","SONG_ASK",null);
        check("torch chalao aur papa ko message karo hi","TORCH","on");
        ConversationBrain bpend = new ConversationBrain();
        checkBrain(bpend,"subscribe karo","ASK","SUBSCRIBE");
        checkBrain(bpend,"haan","ASK","SUBSCRIBE");
        checkBrain(bpend,"tseries","YOUTUBE_SUBSCRIBE","tseries");

        // v5.2: photo/SMS permission-on-demand + advance
        check("meri photo khicho","PHOTO_CAPTURE",null);
        check("मेरी फोटो खींचो","PHOTO_CAPTURE",null);
        check("mere sms padho","SMS_READ",null);
        check("aakhri sms batao","SMS_READ",null);
        check("मेरे एसएमएस पढ़ो","SMS_READ",null);
        check("papa ko sms bhejo hi","SMS_TO",null);
        check("notification ka saar batao","NOTIF_SUMMARY",null);
        check("screen dekhkar jawab likho","SCREEN_REPLY",null);
        check("reply likh do","SCREEN_REPLY",null);
        check("screenshot email karo","SCREENSHOT_SHARE",null);
        check("aaj ka haal batao","DAILY_BRIEFING",null);
        check("phone dhundho","FIND_PHONE",null);
        checkWake("हे सिरी यूट्यूब खोलो","यूट्यूब खोलो");
        checkWake("हे सिरी", "");

        // v5.3: message-likhna dimag se (literal instruction kabhi text nahi)
        check("WhatsApp par bank of baroda ko mere nature ke bare me massage karo",
                "WHATSAPP_MESSAGE","bank of baroda|mere nature ke bare me|compose");
        check("व्हाट्सएप पर पापा को मेरे नेचर के बारे में मैसेज करो",
                "WHATSAPP_MESSAGE","|compose");
        check("papa ko mere bare me message karo","WHATSAPP_MESSAGE","|compose");
        check("mummy ko kuch achha sa message karo","WHATSAPP_MESSAGE","|compose");
        check("papa ko sorry message karo","WHATSAPP_MESSAGE","|compose");
        check("mummy ko sorry bol do","WHATSAPP_MESSAGE","|compose");
        check("bhai ko thank you message karo","WHATSAPP_MESSAGE","|compose");
        check("didi ko birthday wish message karo","WHATSAPP_MESSAGE","|compose");
        check("papa ko birthday wish karo","WHATSAPP_MESSAGE","|compose");
        check("papa ko sms karo mere bare me","SMS_TO","|compose");
        // asal text literal hi rahega, compose nahi banega
        check("papa ko message karo kal aaunga","WHATSAPP_MESSAGE","papa|kal aaunga|");
        {
            CommandParser.Result rl = CommandParser.parse(
                    "papa ko message karo mere bare me sabko bata do main theek hoon aur khush hoon");
            if (rl.action.equals("WHATSAPP_MESSAGE") && !rl.label.contains("compose")) {
                pass++; System.out.println("PASS  literal body compose nahi "+rl);
            } else { fail++; System.out.println("FAIL  literal body compose ban gaya "+rl); }
        }
        ConversationBrain bmsg = new ConversationBrain();
        checkBrain(bmsg,"papa ko message karo","ASK","MSG_BODY");
        checkBrain(bmsg,"mere nature ke bare me","WHATSAPP_MESSAGE","|compose");

        // v5.4 audit fix
        check("papa ko nature ke bare me message karo","WHATSAPP_MESSAGE","|compose");
        check("mere bare me papa ko message karo","WHATSAPP_MESSAGE","papa|mere bare me|compose");
        check("bank of baroda head office ko hi message bhejo","WHATSAPP_MESSAGE","bank of baroda head office|hi");
        check("telegram par papa ko hi message bhejo","APP_MESSAGE","papa|hi|telegram");
        check("facebook par mummy ko good morning message bhejo","APP_MESSAGE","mummy|good morning|facebook");
        check("facebook par papa ki profile kholo","FACEBOOK_PROFILE","papa");
        check("facebook open karo aur papa ki profile kholo","FACEBOOK_PROFILE","papa");
        {
            ConversationBrain bt54 = new ConversationBrain();
            checkBrain(bt54,"telegram kholo","OPEN_APP",null);
            checkBrain(bt54,"g18 ka channel kholo","TELEGRAM_OPEN","g18");
            ConversationBrain by54 = new ConversationBrain();
            checkBrain(by54,"youtube kholo","OPEN_APP",null);
            checkBrain(by54,"sms sumit 06 channel kholo","YOUTUBE_SEARCH","sms sumit 06");
            ConversationBrain bsub54 = new ConversationBrain();
            checkBrain(bsub54,"subscribe karo","ASK","SUBSCRIBE");
            checkBrain(bsub54,"g18 channel kholo","YOUTUBE_SUBSCRIBE","g18");
            ConversationBrain bsub5454b = new ConversationBrain();
            checkBrain(bsub5454b,"subscribe karo","ASK","SUBSCRIBE");
            checkBrain(bsub5454b,"youtube par sms sumit 06","YOUTUBE_SUBSCRIBE","sms sumit 06");
        }

        // v5.6: voice galat suna -> sudhaar + best guess + garbled
        {
            String[][] vf = {
                {"yutub kholo", "youtube kholo"},
                {"youtub kholo", "youtube kholo"},
                {"watsap kholo", "whatsapp kholo"},
                {"telgram kholo", "telegram kholo"},
                {"facebok kholo", "facebook kholo"},
                {"instagrm kholo", "instagram kholo"},
                {"papa ko mesage karo", "papa ko message karo"},
                {"gana chalo", "gana chalao"},
                {"torch chalo", "torch chalao"},
                {"youtubekholo", "youtube kholo"},
                {"वोट्सएप खोलो", "whatsapp kholo"},
                {"टेलिग्राम खोलो", "telegram kholo"},
                {"youtube kholo", "youtube kholo"},
                {"papa ko kal aaunga message karo", "papa ko kal aaunga message karo"},
            };
            for (String[] c : vf) {
                String got = VoiceFix.correct(c[0]);
                if (got.equals(c[1])) { pass++; System.out.println("PASS  [voicefix] "+c[0]+" -> "+got); }
                else { fail++; System.out.println("FAIL  [voicefix] "+c[0]+" -> "+got+" (expected "+c[1]+")"); }
            }
            // sudhaara command asal me wahi kaam kare
            check(VoiceFix.correct("yutub kholo"), "OPEN_APP", "youtube");
            check(VoiceFix.correct("papa ko mesage karo hi"), "WHATSAPP_MESSAGE", "papa|hi");
            // alternatives me sahi wala chune, galat pehla ho tab bhi
            String best = VoiceFix.bestOf(java.util.Arrays.asList(
                    "kuch ajeeb sa bola", "youtube kholo", "you tube kholo"));
            if (best.equals("youtube kholo")) { pass++; System.out.println("PASS  [voicefix] bestOf -> "+best); }
            else { fail++; System.out.println("FAIL  [voicefix] bestOf -> "+best); }
            String best2 = VoiceFix.bestOf(java.util.Arrays.asList(
                    "papa ko mesage karo", "papa ko message karo"));
            if (best2.equals("papa ko message karo")) { pass++; System.out.println("PASS  [voicefix] bestOf2 -> "+best2); }
            else { fail++; System.out.println("FAIL  [voicefix] bestOf2 -> "+best2); }
            // garbled pehchan: ajeeb text dimag ko, saaf command turant
            Object[][] garb = {
                {"youtube kholo", false},
                {"papa ko hi message bhejo", false},
                {"gana chalao", false},
                {"ajeeb garbad shabdon wala jumla", true},
            };
            for (Object[] c : garb) {
                String in = (String) c[0];
                boolean g = VoiceFix.looksGarbled(in, CommandParser.parse(in));
                if (g == (Boolean) c[1]) { pass++; System.out.println("PASS  [voicefix] garbled "+in+" -> "+g); }
                else { fail++; System.out.println("FAIL  [voicefix] garbled "+in+" -> "+g+" (expected "+c[1]+")"); }
            }
            String lbl = VoiceFix.sunaLabel("yutub kholo", "youtube kholo");
            if (!lbl.contains("Suna:") && !lbl.contains("samjha:")) {
                pass++; System.out.println("PASS  [voicefix] label "+lbl);
            } else { fail++; System.out.println("FAIL  [voicefix] label "+lbl); }
            String lbl2 = VoiceFix.sunaLabel("youtube kholo", "youtube kholo");
            if (!lbl2.contains("samjha:")) { pass++; System.out.println("PASS  [voicefix] label saaf "+lbl2); }
            else { fail++; System.out.println("FAIL  [voicefix] label saaf "+lbl2); }
        }

        // ---- v5.7 context: khuli app ke andar ka command ----
        // Screenshot exact: WhatsApp khula, phir ye bola gaya tha
        check("इसमें से बैंक ऑफ इंडिया को टैप करें", "CLICK_TEXT", "bank of india");
        check("isme se bank of india ko tap kare", "CLICK_TEXT", "bank of india");
        check("bank of india par tap karo", "CLICK_TEXT", "bank of india");
        check("papa ko dabao", "CLICK_TEXT", "papa");
        check("tap karo papa", "CLICK_TEXT", "papa");
        check("isme se papa kholo", "CLICK_TEXT", "papa");
        check("search wala kholo", "INAPP_SEARCH", null);
        check("youtube search wala kholo", "INAPP_SEARCH", "youtube");
        check("pehla wala chalao", "FIRST_ITEM", "play");
        check("pehla wala kholo", "FIRST_ITEM", "open");
        check("neeche le jao", "SCROLL", "down");
        check("upar le jao", "SCROLL", "up");
        {
            // WhatsApp kholo -> andar ka naam tap/chat
            ConversationBrain ctx1 = new ConversationBrain();
            checkBrain(ctx1, "WhatsApp kholo", "OPEN_APP", "WhatsApp");
            checkBrain(ctx1, "इसमें से बैंक ऑफ इंडिया को टैप करें",
                    "CLICK_TEXT", "bank of india|com.whatsapp");
            checkBrain(ctx1, "bank of india kholo", "CLICK_TEXT",
                    "bank of india|com.whatsapp");
            checkBrain(ctx1, "youtube kholo", "OPEN_APP", "YouTube");
        }
        {
            // YouTube kholo -> search wala kholo -> ye search karo
            ConversationBrain ctx2 = new ConversationBrain();
            checkBrain(ctx2, "YouTube kholo", "OPEN_APP", "YouTube");
            checkBrain(ctx2, "search wala kholo", "INAPP_SEARCH", "youtube");
            checkBrain(ctx2, "kesariya search karo", "YOUTUBE_SEARCH", "kesariya");
        }
        {
            // YouTube context me seedha naam search (google nahi)
            ConversationBrain ctx3 = new ConversationBrain();
            checkBrain(ctx3, "YouTube kholo", "OPEN_APP", "YouTube");
            checkBrain(ctx3, "arijit singh search karo", "YOUTUBE_SEARCH",
                    "arijit singh");
            checkBrain(ctx3, "pehla wala chalao", "FIRST_ITEM", "play");
        }
        {
            // Foreground app context: Telegram saamne hai
            ConversationBrain ctx4 = new ConversationBrain();
            ctx4.setForegroundApp("org.telegram.messenger", "Telegram");
            checkBrain(ctx4, "g18 kholo", "TELEGRAM_OPEN", "g18");
            checkBrain(ctx4, "search wala kholo", "INAPP_SEARCH", "telegram");
            checkBrain(ctx4, "g18 search karo", "INAPP_SEARCH_TYPE", "g18");
        }
        {
            // WhatsApp context me dusri mashhoor app = nayi app hi
            ConversationBrain ctx5 = new ConversationBrain();
            checkBrain(ctx5, "WhatsApp kholo", "OPEN_APP", "WhatsApp");
            checkBrain(ctx5, "youtube kholo", "OPEN_APP", "YouTube");
        }

        {
            // v5.8 voice route: Best = Google pehle (net ho to),
            // net na ho/Google na mile = Vosk offline fallback.
            Object[][] routeCases = {
                {"best", true, true, true, "google"},
                {"best", true, true, false, "google"},
                {"best", false, true, true, "vosk"},
                {"best", true, false, true, "vosk"},
                {"best", false, false, false, "vosk"},
                {null, true, true, true, "google"},
                {"google", true, true, true, "google"},
                {"offline", true, true, true, "vosk"},
                {"offline", false, true, true, "vosk"},
                {"offline", true, true, false, "vosk"},
                {"offline", false, false, false, "vosk"},
                {"app", true, true, true, "vosk"},
            };
            for (Object[] c : routeCases) {
                String got = VoiceRoute.decide((String) c[0],
                        (Boolean) c[1], (Boolean) c[2], (Boolean) c[3]);
                if (got.equals(c[4])) { pass++;
                    System.out.println("PASS  [route] "+c[0]+" net="+c[1]
                            +" google="+c[2]+" vosk="+c[3]+" -> "+got); }
                else { fail++;
                    System.out.println("FAIL  [route] "+c[0]+" net="+c[1]
                            +" -> "+got+" (expected "+c[4]+")"); }
            }
            // v5.9: kaun suna sachha label + Hindi bhasha pehle
            if (VoiceRoute.label("tinyasr").contains("TinyASR")
                    && VoiceRoute.label("google").contains("Google")
                    && !VoiceRoute.label("vosk").isEmpty()) {
                pass++; System.out.println("PASS  [route] kaun-suna label");
            } else { fail++; System.out.println("FAIL  [route] label"); }
            String[] langs = VoiceRoute.additionalLanguages("hi-IN");
            if (langs.length == 2 && langs[0].equals("hi-IN")
                    && langs[1].equals("en-IN")
                    && VoiceRoute.additionalLanguages(null)[0].equals("hi-IN")) {
                pass++; System.out.println("PASS  [route] Hindi pehle");
            } else { fail++; System.out.println("FAIL  [route] bhasha order"); }
            if (VoiceRoute.afterFailure("tinyasr").equals("google")
                    && VoiceRoute.afterFailure("google").equals("vosk")
                    && VoiceRoute.afterFailure("vosk").equals("gemini")) {
                pass++; System.out.println("PASS  [route] fail par dusra raasta");
            } else { fail++; System.out.println("FAIL  [route] afterFailure"); }
        }

        {
            // v6.0 screenshot bug: WhatsApp khula, "Kanha ka message
            // open karo" garbled suna, phir Google par '<naam>' search.
            checkExact("Kanha ka message open karo", "OPEN_CHAT", "kanha", "");
            checkExact("कान्हा का मैसेज ओपन करो", "OPEN_CHAT", "kanha", "");
            checkExact("WhatsApp par Kanha ka message open karo",
                    "WHATSAPP_CHAT", "kanha", "");
            checkExact("message open karo", "OPEN_CHAT", "", "");
            check("papa ki chat kholo", "OPEN_CHAT", "papa");
            check("chat kholo", "OPEN_CHAT", null);
            check("whatsapp par mummy ki chat kholo", "WHATSAPP_CHAT", "mummy");

            ConversationBrain wa1 = new ConversationBrain();
            checkBrain(wa1, "WhatsApp open karo", "OPEN_APP", "WhatsApp");
            checkBrain(wa1, "Kanha ka message open karo",
                    "WHATSAPP_CHAT", "kanha");

            ConversationBrain wa2 = new ConversationBrain();
            checkBrain(wa2, "WhatsApp open karo", "OPEN_APP", "WhatsApp");
            checkBrain(wa2, "बॉश कुरूप उपनगरों", "ASK", "kiska message kholun");
            checkBrain(wa2, "Kanha", "WHATSAPP_CHAT", "kanha");

            ConversationBrain wa3 = new ConversationBrain();
            checkBrain(wa3, "WhatsApp open karo", "OPEN_APP", "WhatsApp");
            checkBrain(wa3, "का नाम", "ASK", "kiska message kholun");
            checkBrain(wa3, "Kanha ka message open karo",
                    "WHATSAPP_CHAT", "kanha");

            ConversationBrain wa4 = new ConversationBrain();
            checkBrain(wa4, "WhatsApp kholo", "OPEN_APP", "WhatsApp");
            checkBrain(wa4, "kanha", "WHATSAPP_CHAT", "kanha");

            ConversationBrain gr1 = new ConversationBrain();
            checkBrain(gr1, "बॉश कुरूप उपनगरों", "ASK", "phir se boliye");
            checkBrain(gr1, "WhatsApp kholo", "OPEN_APP", "WhatsApp");

            // Asli sawal garbled nahi — dimag jawab dega.
            check("mujhe ek kahani sunao", "UNKNOWN", null);
            check("kya tum gana chala sakti ho", "UNKNOWN", null);

            // Placeholder kabhi execute/search nahi.
            Object[][] ph = {
                {"WhatsApp par <naam> search karo", true},
                {"whatsapp par naam search karo", true},
                {"YouTube par <channel naam> subscribe karo", true},
                {"Kanha ka message open karo", false},
                {"YouTube par kesariya search karo", false},
            };
            for (Object[] c : ph) {
                boolean got = VoiceFix.isPlaceholder((String) c[0]);
                if (got == (Boolean) c[1]) { pass++;
                    System.out.println("PASS  [placeholder] "+c[0]+" -> "+got); }
                else { fail++;
                    System.out.println("FAIL  [placeholder] "+c[0]+" -> "+got); }
            }
            Object[][] gf = {
                {"बॉश कुरूप उपनगरों", true},
                {"का नाम", true},
                {"Kanha ka message open karo", false},
                {"mujhe ek kahani sunao", false},
                {"kya tum gana chala sakti ho", false},
            };
            for (Object[] c : gf) {
                boolean got = VoiceFix.isGarbledFragment((String) c[0]);
                if (got == (Boolean) c[1]) { pass++;
                    System.out.println("PASS  [garbled] "+c[0]+" -> "+got); }
                else { fail++;
                    System.out.println("FAIL  [garbled] "+c[0]+" -> "+got); }
            }

            // v6.0 route: Gemini dimag pehle (key+net), phir Google,
            // phir Vosk. Key/net na ho to Google/Vosk.
            // v7.45: TinyASR taiyaar na ho to Google, warna Vosk;
            // Gemini decide me kabhi pehla nahi (aakhri backup hai).
            Object[][] gr = {
                {"gemini", true, true, true, true, "google"},
                {"gemini", true, true, true, false, "google"},
                {"gemini", false, true, true, true, "vosk"},
                {"gemini", true, false, true, false, "vosk"},
                {"gemini", true, false, true, true, "vosk"},
                {"best", true, true, true, true, "google"},
                {"offline", true, true, true, true, "vosk"},
                {null, true, true, true, true, "google"},
            };
            for (Object[] c : gr) {
                String got = VoiceRoute.decide((String) c[0],
                        (Boolean) c[1], (Boolean) c[2], (Boolean) c[3],
                        (Boolean) c[4]);
                if (got.equals(c[5])) { pass++;
                    System.out.println("PASS  [route6] "+c[0]+" net="+c[1]
                            +" key="+c[4]+" -> "+got); }
                else { fail++;
                    System.out.println("FAIL  [route6] "+c[0]+" -> "+got
                            +" (expected "+c[5]+")"); }
            }
            // v7.36 halki awaaz normalize: peak upar, phate nahi
            {
                byte[] raw = new byte[200];
                for (int i = 0; i < 100; i++) {
                    int v = (i % 2 == 0) ? 900 : -900;
                    raw[i*2] = (byte)(v & 0xff); raw[i*2+1] = (byte)((v>>8)&0xff);
                }
                byte[] out = VoiceFix.normalizePcm(raw);
                int peak = 0;
                for (int i = 0; i + 1 < out.length; i += 2) {
                    int v = (out[i]&0xff) | (out[i+1]<<8);
                    if (v > 32767) v -= 65536;
                    peak = Math.max(peak, Math.abs(v));
                }
                if (peak > 7000 && peak <= 32767) { pass++;
                    System.out.println("PASS  [voice736] normalize peak=" + peak); }
                else { fail++; System.out.println("FAIL  [voice736] peak=" + peak); }
            }
            if (!VoiceRoute.label("gemini").isEmpty()
                    && VoiceRoute.afterFailure("gemini").equals("tinyasr")
                    && !VoiceRoute.isBest("gemini")
                    && VoiceRoute.isGemini("gemini")) {
                pass++; System.out.println("PASS  [route6] Gemini label/fallback");
            } else { fail++; System.out.println("FAIL  [route6] label"); }

            // v6.2: sahi suna asal shabd sudhaar me na bigde —
            // "bank"->"band", "nahi"->"nani", "time"->"timer" hota
            // tha; galat suna phir bhi sudhre.
            Object[][] vf = {
                {"bank of india ko tap karo", "bank"},
                {"nahi", "nahi"},
                {"time kya hai", "time"},
                {"kanha ka message open karo", "kanha"},
                {"yutub kholo", "youtube"},
                {"papa ko mesage karo", "message"},
            };
            for (Object[] c : vf) {
                String got = VoiceFix.correct((String) c[0]);
                if (got.contains((String) c[1])) { pass++;
                    System.out.println("PASS  [voicefix62] "+c[0]+" -> "+got); }
                else { fail++;
                    System.out.println("FAIL  [voicefix62] "+c[0]+" -> "+got
                            +" (expected ~"+c[1]+")"); }
            }
        }

        // v6.4 audit fix: exact fail hue jumle
        check("पापा को बता दो कि मैं बाजार आया हूँ","WHATSAPP_MESSAGE","papa");
        check("इंस्टाग्राम में मोदी को फॉलो करो","INSTAGRAM_PROFILE","modi");
        check("इंस्टाग्राम पर मोदी की आईडी सर्च करो","INSTAGRAM_PROFILE","modi");
        check("youtube kholo aur kesariya chalao","YOUTUBE_SEARCH","kesariya");
        check("whatsapp kholo phir papa ko message karo hi","WHATSAPP_MESSAGE","papa");
        check("instagram kholo phir modi ko follow karo","INSTAGRAM_PROFILE","modi");
        check("telegram kholo phir g18 channel kholo","TELEGRAM_OPEN","g18");
        check("papa ko whatsapp par bata do ki main aa raha hu","WHATSAPP_MESSAGE","main aa raha hu");
        check("mummy ko bol do khana kha liya","WHATSAPP_MESSAGE","khana kha liya");
        check("papa ko bata do khana kha liya","WHATSAPP_MESSAGE","khana kha liya");
        check("papa ko bata do ghar aa gaya","WHATSAPP_MESSAGE","ghar aa gaya");
        check("papa ko sms par bata do ki kal aaunga","SMS_TO","kal aaunga");
        check("mummy ko keh do khana bana lo","WHATSAPP_MESSAGE","khana bana lo");
        check("dost ko thank you bol do","WHATSAPP_MESSAGE","thank you");
        check("instagram par kisi ko follow karo","INSTAGRAM_PROFILE","");
        // VoiceFix pipeline: sahi shabd na bigde
        {
            String[][] vf64 = {
                {"5 minute baad yaad dilana dawai", "baad"},
                {"papa ko bata do ki main ghar gaya hu", "gaya"},
                {"25 guna 4", "guna"},
                {"mami ko call karo", "mami"},
                {"chachi ko call karo", "chachi"},
            };
            for (String[] c : vf64) {
                String got = VoiceFix.correct(c[0]);
                if (got.contains(c[1])) { pass++;
                    System.out.println("PASS  [voicefix64] "+c[0]+" -> "+got); }
                else { fail++;
                    System.out.println("FAIL  [voicefix64] "+c[0]+" -> "+got); }
            }
            if (VoiceFix.isPlaceholder("youtube par channel naam subscribe karo")
                    && VoiceFix.isPlaceholder("koi sa channel subscribe karo")) {
                pass++; System.out.println("PASS  [placeholder64]");
            } else { fail++; System.out.println("FAIL  [placeholder64]"); }
            // early-open: mat par nahi, open whatsapp par haan
            if (CommandParser.earlyAppOpen("whatsapp open karo mat") == null
                    && CommandParser.earlyAppOpen("open whatsapp") != null) {
                pass++; System.out.println("PASS  [early64]");
            } else { fail++; System.out.println("FAIL  [early64]"); }
            // bore ke baad torch gana nahi
            ConversationBrain bb64 = new ConversationBrain();
            bb64.process("bore ho raha hai", "Siri");
            CommandParser.Result br64 = bb64.process("torch chalao", "Siri");
            if (br64.action.equals("TORCH")) { pass++;
                System.out.println("PASS  [bore64] -> "+br64); }
            else { fail++; System.out.println("FAIL  [bore64] -> "+br64); }
            // gana pending me garbled play nahi
            ConversationBrain bg = new ConversationBrain();
            bg.process("gana chalao", "Siri");
            CommandParser.Result gr2 = bg.process("बॉश कुरूप", "Siri");
            if (gr2.action.equals("ASK")) { pass++;
                System.out.println("PASS  [garbled-song64] -> "+gr2); }
            else { fail++; System.out.println("FAIL  [garbled-song64] -> "+gr2); }
            // profile naam pending: agla jawab naam hai
            ConversationBrain bp64 = new ConversationBrain();
            bp64.process("instagram par search karo", "Siri");
            CommandParser.Result pr64 = bp64.process("modi", "Siri");
            if (pr64.action.equals("INSTAGRAM_PROFILE") && pr64.arg.equals("modi")) {
                pass++; System.out.println("PASS  [profile-pending64] -> "+pr64);
            } else { fail++; System.out.println("FAIL  [profile-pending64] -> "+pr64); }
        }

        // ===== v6.5 aam niyam: naam saaf, username/link, subscribe,
        //       follow — ek phrase nahi, har command par =====
        checkExact("Telegram par G18 gamer ka channel open karo",
                "TELEGRAM_OPEN","g18 gamer","channel");
        checkExact("telegram par apna jugaad chat channel kholo",
                "TELEGRAM_OPEN","apna jugaad","channel");
        check("Instagram par Modi ji ko follow karo",
                "INSTAGRAM_PROFILE","modi|follow");
        check("youtube par sms sumit 06 ka channel kholo aur subscribe karo",
                "YOUTUBE_SUBSCRIBE","sms sumit 06");
        check("g18 gamer ka channel open karke youtube par subscribe kar do",
                "YOUTUBE_SUBSCRIBE","g18 gamer");
        check("ye channel open karke YouTube par subscribe kar do",
                "SUBSCRIBE_ASK",null);
        {
            // username/link wala roop: shabd judein, mashhoor asal naam
            String[][] un = {{"g18 gamer","g18gamer"},{"modi","narendramodi"},
                    {"narendra modi","narendramodi"},
                    {"telegram par g18 gamer","g18gamer"}};
            for (String[] u : un) {
                String got = CommandParser.usernameFor(u[0]);
                if (got.equals(u[1])) { pass++;
                    System.out.println("PASS  [username] "+u[0]+" -> "+got); }
                else { fail++;
                    System.out.println("FAIL  [username] "+u[0]+" -> "+got
                            +" (expected "+u[1]+")"); }
            }
            // "ye channel subscribe" pichli baat ka naam lega
            ConversationBrain b65 = new ConversationBrain();
            b65.process("Telegram par G18 gamer ka channel open karo","Siri");
            CommandParser.Result r65 = b65.process(
                    "ye channel open karke YouTube par subscribe kar do","Siri");
            if (r65.action.equals("YOUTUBE_SUBSCRIBE")
                    && r65.arg.equals("g18 gamer")) { pass++;
                System.out.println("PASS  [ye-channel-subscribe] -> "+r65); }
            else { fail++;
                System.out.println("FAIL  [ye-channel-subscribe] -> "+r65); }
        }

        {
            // update version tulna
            Object[][] vc = {{"6.5","v6.6",true},{"6.5","v6.5",false},
                    {"6.5","6.4",false},{"6.9","v6.10",true}};
            for (Object[] v : vc) {
                boolean got = CommandParser.isNewerVersion(
                        (String) v[0], (String) v[1]);
                if (got == (Boolean) v[2]) { pass++;
                    System.out.println("PASS  [version] "+v[0]+" vs "+v[1]); }
                else { fail++;
                    System.out.println("FAIL  [version] "+v[0]+" vs "+v[1]
                            +" -> "+got); }
            }
        }

        // v6.7 wake: sirf naam, naam+command, beech ki baat par nahi
        checkWake("Hey Siri","");
        checkWake("hey siri whatsapp kholo","whatsapp kholo");
        checkWake("हे सिरी","");
        checkWake("सुनो सिरी गाना चलाओ","गाना चलाओ");
        checkWake("kal raat ko hey siri se baat hui thi",null);

        // ===== v7.2 user video ke exact jumle =====
        {
            ConversationBrain bv72 = new ConversationBrain();
            checkBrain(bv72,"kya tum pm modi ka Instagram Id open kar do aur follow bhi kar dena",
                    "INSTAGRAM_PROFILE","pm modi|follow");
            ConversationBrain bv2 = new ConversationBrain();
            checkBrain(bv2,"instagram par follow kar do","ASK","PROFILE_WHO");
            checkBrain(bv2,"modi ji ka aur follow bhi kar dena",
                    "INSTAGRAM_PROFILE","modi|follow");
            checkBrain(new ConversationBrain(),"modi ko instagram par follow karo",
                    "INSTAGRAM_PROFILE","modi|follow");
            checkBrain(new ConversationBrain(),"instagram par follow karo modi ko",
                    "INSTAGRAM_PROFILE","modi|follow");
            checkBrain(new ConversationBrain(),"kya aap narendra modi ji ki instagram profile khol kar follow kar sakti ho",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            if (CommandParser.usernameFor("pm modi").equals("narendramodi")
                    && CommandParser.usernameFor("modi ji ka aur follow bhi kar dena").equals("narendramodi")
                    && CommandParser.searchNameFor("modi").equals("narendra modi")) {
                pass++; System.out.println("PASS  [v7.2 username] narendramodi");
            } else { fail++; System.out.println("FAIL  [v7.2 username]"); }
        }

        // ===== v6.9 user ke exact jumle: follow / unfollow / phir se =====
        {
            ConversationBrain bf = new ConversationBrain();
            checkBrain(bf,"Narendra Modi ko follow karo Instagram open karo",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf,"nahi maine unfollow kar diya hai phir se follow kar do",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf,"phir se follow kar do",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf,"use follow karo",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf,"wahi karo",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf,"nahi maine to unfollow kar diya hai ise phir se follow back do",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf,"follow kar do",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            ConversationBrain bf2 = new ConversationBrain();
            checkBrain(bf2,"instagram open karo aur usme narendra modi ko follow karo",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf2,"instagram open karo aur usme narendra modi ko follow karo",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            // screen hi sach: Follow dikhe to dabao, Following count
            // label se jhootha "pehle se follow" kabhi nahi
            if (ShriAccessibilityService.decideFollowState(true,true)==1
                    && ShriAccessibilityService.decideFollowState(true,false)==1
                    && ShriAccessibilityService.decideFollowState(false,true)==2
                    && ShriAccessibilityService.decideFollowState(false,false)==0) {
                pass++; System.out.println("PASS  [follow-state] screen sach");
            } else { fail++; System.out.println("FAIL  [follow-state]"); }
            // permission ON ke har roop pehchano
            String pkg="com.prabhu.heyshri";
            if (ShriAccessibilityService.parseEnabledServices(
                    pkg+"/"+pkg+".ShriAccessibilityService",pkg)
                    && ShriAccessibilityService.parseEnabledServices(
                    pkg+"/.ShriAccessibilityService",pkg)
                    && !ShriAccessibilityService.parseEnabledServices(
                    "com.other/com.other.Service",pkg)
                    && !ShriAccessibilityService.parseEnabledServices(null,pkg)) {
                pass++; System.out.println("PASS  [accessibility] ON pehchan");
            } else { fail++; System.out.println("FAIL  [accessibility] ON pehchan"); }
            checkWake("है श्री","");
            checkWake("hey siri","");
            checkWake("hey max","");
            checkWake("aaj mausam achha hai doston ke saath baat ho rahi hai",null);
            // v7.45 TinyASR pehla/default, Gemini aakhir me
            if (VoiceRoute.decide("tinyasr",true,true,true,true,true)
                        .equals(VoiceRoute.TINY)
                    && VoiceRoute.decide("gemini",true,true,true,true,true)
                        .equals(VoiceRoute.TINY)
                    && VoiceRoute.decide(null,false,false,false,false,true)
                        .equals(VoiceRoute.TINY)
                    && VoiceRoute.decide("tinyasr",true,true,true,true,false)
                        .equals(VoiceRoute.GOOGLE)
                    && VoiceRoute.decide("google",true,true,true,true,true)
                        .equals(VoiceRoute.GOOGLE)
                    && VoiceRoute.label(VoiceRoute.TINY).contains("TinyASR")) {
                pass++; System.out.println("PASS  [voice] TinyASR pehla");
            } else { fail++; System.out.println("FAIL  [voice] TinyASR"); }
        }


        // ===== v7.0 user ke exact jumle: offline song + owner =====
        checkExact("mere phone par offline song play karo","OFFLINE_SONG","","");
        checkExact("offline song play karo","OFFLINE_SONG","","");
        checkExact("मेरे फोन पर ऑफलाइन सॉन्ग प्ले करो","OFFLINE_SONG","","");
        checkExact("phone me download gana chalao","OFFLINE_SONG","","");
        checkExact("offline kesariya play karo","OFFLINE_SONG","kesariya","");
        check("youtube kholo aur offline song play karo","OFFLINE_SONG",null);
        checkExact("tumhe kisne banaya","CREATOR","","");
        checkExact("kisne banaya hai tumhe","CREATOR","","");
        checkExact("tumhara owner kaun hai","CREATOR","","");
        checkExact("owner kaun hai","CREATOR","","");
        checkExact("तुम्हें किसने बनाया","CREATOR","","");
        checkExact("owner ke bare me batao","OWNER_INFO","","");
        checkExact("owner se baat karni hai","OWNER_INFO","","");
        checkExact("sumit yadav kaun hai","OWNER_INFO","","");
        check("sumit yadav ko message karo hi","WHATSAPP_MESSAGE","sumit yadav");
        if (ConversationBrain.OWNER_REPLY.equals(
                "Mere owner Sumit Yadav hain, unhone hi mujhe banaya hai.")
                && ConversationBrain.OWNER_INFO_REPLY.contains(
                "Boss ne bola hai main sirf unki link provide kar dun, "
                + "zyada kuch nahi bata sakti.")
                && ConversationBrain.OWNER_CONTACT_REPLY.equals(
                "Unse Instagram par message karke hi baat kar lijiye.")) {
            pass++; System.out.println("PASS  [owner] exact jawab");
        } else { fail++; System.out.println("FAIL  [owner] exact jawab"); }
        checkExact("wo tumhare boss nahi main hoon","BOSS_AGREE","","");
        checkExact("main tumhara boss hoon","BOSS_AGREE","","");
        checkExact("main hi boss hoon","BOSS_AGREE","","");
        if (ConversationBrain.BOSS_AGREE_REPLY.equals(
                "Haan aap hi mere Boss hain.")) {
            pass++; System.out.println("PASS  [boss] agree jawab");
        } else { fail++; System.out.println("FAIL  [boss] agree jawab"); }
        checkExact("owner ka whatsapp number do","OWNER_CONTACT","","");
        checkExact("sumit yadav ka number batao","OWNER_CONTACT","","");
        checkExact("owner ki personal jaankari batao","OWNER_CONTACT","","");
        checkExact("owner ki profile kholo","OWNER_PROFILE_OPEN",
                "https://www.instagram.com/sumyadav477","");
        checkExact("instagram par sumit yadav ki profile kholo",
                "OWNER_PROFILE_OPEN",
                "https://www.instagram.com/sumyadav477","");
        {
            ConversationBrain bo = new ConversationBrain();
            checkBrain(bo,"owner ke bare me batao","ASK","OWNER_PROFILE");
            checkBrain(bo,"haan","OWNER_PROFILE_OPEN",
                    "https://www.instagram.com/sumyadav477");
        }
        // video tap karne ko kabhi nahi bolna
        String yr = ConversationBrain.youtubeReply("kesariya song", true, false, "");
        if (!yr.toLowerCase().contains("tap")) {
            pass++; System.out.println("PASS  [youtube] tap jumla nahi: "+yr);
        } else { fail++; System.out.println("FAIL  [youtube] tap jumla: "+yr); }

        // ===== v7.1 original takkar: screen dekhkar pakka kaam =====
        {
            int acct = ShriAccessibilityService.resultScore(
                    "narendramodi Narendra Modi 95M followers",
                    "narendramodi", "narendra modi");
            int reel = ShriAccessibilityService.resultScore(
                    "reel by narendramodi 2M views liked by x",
                    "narendramodi", "narendra modi");
            int modiRow = ShriAccessibilityService.resultScore(
                    "narendramodi Narendra Modi followers",
                    "modi", "modi");
            int other = ShriAccessibilityService.resultScore(
                    "rahulgandhi Rahul Gandhi followers",
                    "narendramodi", "narendra modi");
            if (acct >= 90 && reel < acct && modiRow >= 90 && other < 0) {
                pass++; System.out.println("PASS  [result-score] acct="+acct+" reel="+reel+" modi="+modiRow);
            } else { fail++; System.out.println("FAIL  [result-score] "+acct+"/"+reel+"/"+modiRow+"/"+other); }
        }
        if (ShriAccessibilityService.pickFollowIndex(
                    new int[]{120, 420, 110}, 1080) == 1
                && ShriAccessibilityService.pickFollowIndex(
                    new int[]{120, 110}, 1080) == -1
                && ShriAccessibilityService.pickFollowIndex(
                    null, 1080) == -1) {
            pass++; System.out.println("PASS  [follow-pick] chauda button");
        } else { fail++; System.out.println("FAIL  [follow-pick]"); }
        if (ShriAccessibilityService.decideSubscribeState(true,true)==2
                && ShriAccessibilityService.decideSubscribeState(false,true)==1
                && ShriAccessibilityService.decideSubscribeState(false,false)==0) {
            pass++; System.out.println("PASS  [subscribe-state] screen sach");
        } else { fail++; System.out.println("FAIL  [subscribe-state]"); }
        checkExact("instagram me narendra modi ko follow karo",
                "INSTAGRAM_PROFILE","narendra modi","follow");
        check("youtube par tseries subscribe karo","YOUTUBE_SUBSCRIBE","tseries");
        // v7.3 exact command: @handle seedha channel, search nahi
        checkExact("YouTube me @SMSumit06 Ko subscribe karo",
                "YOUTUBE_SUBSCRIBE","@SMSumit06","");
        checkExact("@SMSumit06 ko subscribe karo",
                "YOUTUBE_SUBSCRIBE","@SMSumit06","");
        checkExact("youtube par @smsumit06 channel subscribe kar do",
                "YOUTUBE_SUBSCRIBE","@smsumit06","");
        if ("https://www.youtube.com/@SMSumit06".equals(
                    CommandParser.youtubeChannelUrl("@SMSumit06"))
                && CommandParser.youtubeChannelUrl("sms sumit 06").isEmpty()
                && CommandParser.youtubeHandle("mera email a@b.com hai").isEmpty()) {
            pass++; System.out.println("PASS  [v7.3 handle] seedha youtube.com/@SMSumit06");
        } else { fail++; System.out.println("FAIL  [v7.3 handle]"); }

        // ===== v7.4 speed + subscribe pakka =====
        if (CommandParser.partialDeliverDelayMs(
                    "youtube me @smsumit06 ko subscribe karo") == 1500
                && CommandParser.partialDeliverDelayMs(
                    "whatsapp open karo aur") == 2200
                && CommandParser.partialDeliverDelayMs(
                    "papa ko message karo ki main") == 1800
                && CommandParser.partialDeliverDelayMs("haan") == 800) {
            pass++; System.out.println("PASS  [v7.27 partial] poori baat suno");
        } else { fail++; System.out.println("FAIL  [v7.27 partial]"); }
        check("reel khatm ho to scroll karte raho ghanton tak",
                "LONG_SCROLL", null);
        check("scroll band karo", "STOP_CONTEXT", null);
        check("meri highlight check karo", "SCREEN_AGENT", null);
        check("reel open karke story par lagana hai",
                "REEL_TO_STORY", null);
        {
            CommandParser.Result e1 = CommandParser.earlyAppOpen(
                    "kya tum pm modi ka instagram id open kar do");
            CommandParser.Result e2 = CommandParser.earlyAppOpen(
                    "youtube me @smsumit06 ko subscribe karo");
            CommandParser.Result e3 = CommandParser.earlyAppOpen(
                    "instagram band karo");
            if (e1 != null && e1.action.equals("OPEN_APP")
                    && e2 != null && e2.action.equals("OPEN_APP")
                    && e3 == null) {
                pass++; System.out.println("PASS  [v7.4 early] bolte hi app khule, band par nahi");
            } else { fail++; System.out.println("FAIL  [v7.4 early] "+e1+" "+e2+" "+e3); }
        }
        if (ShriAccessibilityService.isSubscribeLabel("subscribe")
                && ShriAccessibilityService.isSubscribeLabel("subscribe to smsumit06")
                && !ShriAccessibilityService.isSubscribeLabel("subscribed")
                && !ShriAccessibilityService.isSubscribeLabel("unsubscribe from smsumit06")
                && ShriAccessibilityService.isSubscribedLabel("subscribed to smsumit06")) {
            pass++; System.out.println("PASS  [v7.4 subscribe-label] saare roop");
        } else { fail++; System.out.println("FAIL  [v7.4 subscribe-label]"); }

        // ===== v7.5 unfollow / like / reel / comment / share /
        //       save / unsubscribe — har naam, app-naam bina bhi =====
        checkExact("instagram open paro aur modi ji ko unfollow karo do",
                "INSTAGRAM_PROFILE","modi","unfollow");
        checkExact("modi ko unfollow karo",
                "INSTAGRAM_PROFILE","modi","unfollow");
        checkExact("rahul sharma ko unfollow kar do",
                "INSTAGRAM_PROFILE","rahul sharma","unfollow");
        checkExact("instagram par priya ko unfollow karo",
                "INSTAGRAM_PROFILE","priya","unfollow");
        checkExact("unfollow karo arjun ko",
                "INSTAGRAM_PROFILE","arjun","unfollow");
        checkExact("sneha ko follow karo",
                "INSTAGRAM_PROFILE","sneha","follow");
        checkExact("facebook par rahul ko unfollow karo",
                "FACEBOOK_PROFILE","rahul","unfollow");
        check("इंस्टाग्राम पर मोदी को अनफॉलो करो",
                "INSTAGRAM_PROFILE","modi|unfollow");
        checkExact("like karo","SCREEN_ACTION","like","");
        checkExact("is reel ko like karo","SCREEN_ACTION","reel_like","instagram");
        checkExact("reel open karke like karo","SCREEN_ACTION","reel_like","instagram");
        check("modi ki reel kholkar like karo","SCREEN_ACTION","reel_like|instagram|modi");
        check("instagram me priya ki reel story par lagao","REEL_TO_STORY",null);
        check("meri highlight check karo","SCREEN_AGENT","highlight");
        check("chrome me incognito kholo","CHROME_INCOGNITO",null);
        check("open. Facebook aur a1mau ke reel ko like karo","SCREEN_ACTION","reel_like|facebook|a1mau");
        check("facebook open karo aur rahul ke reel ko like karo","SCREEN_ACTION","reel_like|facebook|rahul");
        check("rahul ki reel like karo","SCREEN_ACTION","reel_like|instagram|rahul");
        check("priya ki post like karo","SCREEN_ACTION","post_like||priya");
        check("instagram par arjun ko like karo","SCREEN_ACTION","post_like|instagram|arjun");
        checkExact("reel kholo","SCREEN_ACTION","reel_open","instagram");
        check("sneha ki reel kholo","SCREEN_ACTION","reel_open|instagram|sneha");
        check("is par comment karo bahut achha hai","SCREEN_ACTION","comment||\nbahut achha hai");
        check("modi ki reel par comment karo nice video","SCREEN_ACTION","reel_comment|instagram|modi\nnice video");
        check("comment karo","SCREEN_ACTION","comment");
        check("papa ko share karo","SCREEN_ACTION","share||papa");
        check("ye video share karo","SCREEN_ACTION","share");
        check("modi ki reel share karo","SCREEN_ACTION","reel_share|instagram|modi");
        checkExact("save karo","SCREEN_ACTION","save","");
        check("is reel ko save karo","SCREEN_ACTION","reel_save|instagram");
        check("rahul ki post save karo","SCREEN_ACTION","post_save||rahul");
        checkExact("YouTube me @SMSumit06 Ko unsubscribe karo",
                "YOUTUBE_UNSUBSCRIBE","@SMSumit06","");
        checkExact("tseries ko unsubscribe karo",
                "YOUTUBE_UNSUBSCRIBE","tseries","");
        checkExact("unsubscribe karo","YOUTUBE_UNSUBSCRIBE","","");
        {
            ConversationBrain bu = new ConversationBrain();
            checkBrain(bu,"YouTube me @SMSumit06 Ko subscribe karo",
                    "YOUTUBE_SUBSCRIBE","@SMSumit06");
            checkBrain(bu,"unsubscribe karo",
                    "YOUTUBE_UNSUBSCRIBE","@SMSumit06");
            ConversationBrain bf75 = new ConversationBrain();
            checkBrain(bf75,"instagram par narendra modi ko follow karo",
                    "INSTAGRAM_PROFILE","narendra modi|follow");
            checkBrain(bf75,"unfollow kar do",
                    "INSTAGRAM_PROFILE","narendra modi|unfollow");
            ConversationBrain bc75 = new ConversationBrain();
            checkBrain(bc75,"comment karo","ASK","COMMENT_TEXT");
            checkBrain(bc75,"bahut badhiya video hai",
                    "SCREEN_ACTION","comment||\nbahut badhiya video hai");
            ConversationBrain bs75 = new ConversationBrain();
            checkBrain(bs75,"share karo","SCREEN_ACTION","share");
            checkBrain(bs75,"papa ko","SCREEN_ACTION","share_person||papa");
        }
        if (ShriAccessibilityService.isUnfollowLabel("unfollow")
                && ShriAccessibilityService.isUnfollowLabel("unfollow narendramodi")
                && !ShriAccessibilityService.isUnfollowLabel("following")
                && ShriAccessibilityService.isLikeLabel("like")
                && ShriAccessibilityService.isLikeLabel("like this video")
                && !ShriAccessibilityService.isLikeLabel("unlike")
                && ShriAccessibilityService.isUnlikeLabel("unlike")
                && ShriAccessibilityService.isSaveLabel("save")
                && !ShriAccessibilityService.isSaveLabel("saved")
                && ShriAccessibilityService.isSavedLabel("saved")
                && ShriAccessibilityService.isShareLabel("share")
                && ShriAccessibilityService.isCommentLabel("comments")
                && ShriAccessibilityService.decideScreenState(true,true)==1
                && ShriAccessibilityService.decideScreenState(false,true)==1) {
            pass++; System.out.println("PASS  [v7.5 screen-label] saare roop");
        } else { fail++; System.out.println("FAIL  [v7.5 screen-label]"); }

        // ===== v7.44 mic/like fix =====
        check("instagram open karo aur rahul123 ko reel like karo",
                "SCREEN_ACTION","reel_like|instagram|rahul123");
        check("instagram open karo aur priya.sharma ko reel like karo",
                "SCREEN_ACTION","reel_like|instagram|priya.sharma");
        check(VoiceFix.correct("इंस्टाग्राम ओपन करो और rahul123 को रील लाइक करो"),
                "SCREEN_ACTION","reel_like|instagram|rahul123");
        check(VoiceFix.correct("instagaram kholo"), "OPEN_APP", "instagram");
        if (!ShriAccessibilityService.isUnlikeLabel("liked by rahul and others")
                && ShriAccessibilityService.isUnlikeLabel("liked")
                && ShriAccessibilityService.isUnlikeLabel("unlike")
                && !ShriAccessibilityService.isSavedLabel("saved by rahul")
                && VoiceRoute.decide("offline", true, true, true, true)
                        .equals(VoiceRoute.VOSK)
                && VoiceRoute.decide("google", true, true, true, true)
                        .equals(VoiceRoute.GOOGLE)
                && VoiceRoute.decide("gemini", true, true, true, true)
                        .equals(VoiceRoute.GEMINI)
                && VoiceRoute.decide("gemini", false, false, true, false)
                        .equals(VoiceRoute.VOSK)
                && VoiceFix.correct("rahul123 ko like karo")
                        .contains("rahul123")) {
            pass++; System.out.println("PASS  [v7.44 mic-like] saboot/route/naam");
        } else { fail++; System.out.println("FAIL  [v7.44 mic-like]"); }

        // ===== v7.5 sawal: jawab dimag se, search kabhi nahi =====
        check("kya tumne sex kiya hai","CHAT","Boss");
        check("tumne sex kiya hai kya","CHAT","Boss");
        check("sex kya hota hai","UNKNOWN",null);
        check("bharat ki rajdhani kya hai","UNKNOWN",null);
        check("youtube kya hai","UNKNOWN",null);
        check("tumhari shaadi hui hai kya","CHAT","Boss");
        check("tumhara boyfriend kaun hai","CHAT","Boss");
        check("google par bharat ki rajdhani search karo","WEB_SEARCH","rajdhani");
        check("youtube par kesariya search karo","YOUTUBE_SEARCH","kesariya");

        // ===== v7.5 bade generated test: hazar se zyada prompt,
        //       har naam/app/sawal/command angle se =====
        {
            String[] names = {"modi","rahul","priya","arjun","sneha",
                "rohit","kavita","aman","neha","vikas","pooja","karan",
                "anjali","rahul sharma","priya singh","aman kumar",
                "neha gupta","vikas yadav","pooja verma","karan patel",
                "anjali mishra","rohit sharma","kavita singh",
                "arjun mehta","sneha patil","deepak","rekha","sunil",
                "geeta","manoj","seema","rajesh","nisha","sanjay",
                "kiran","ashok","meena","vijay","rani","suraj"};
            for (String n : names) {
                checkExact(n+" ko unfollow karo",
                        "INSTAGRAM_PROFILE",n,"unfollow");
                checkExact(n+" ko follow karo",
                        "INSTAGRAM_PROFILE",n,"follow");
                checkExact("instagram par "+n+" ko unfollow karo",
                        "INSTAGRAM_PROFILE",n,"unfollow");
                check(n+" ki reel like karo","SCREEN_ACTION","reel_like|instagram|"+n);
                check(n+" ki post like karo","SCREEN_ACTION","post_like||"+n);
                check(n+" ki reel save karo","SCREEN_ACTION","reel_save|instagram|"+n);
                check(n+" ki reel par comment karo nice",
                        "SCREEN_ACTION","reel_comment|instagram|"+n+"\nnice");
                check(n+" ko share karo","SCREEN_ACTION","share||"+n);
                check(n+" ki reel kholo","SCREEN_ACTION","reel_open|instagram|"+n);
                checkExact("facebook par "+n+" ko follow karo",
                        "FACEBOOK_PROFILE",n,"follow");
            }
            String[] apps = {"youtube","whatsapp","instagram",
                "facebook","telegram","chrome","gmail","maps",
                "spotify","netflix","amazon","flipkart","paytm",
                "phonepe","snapchat","gallery","settings",
                "calculator","calendar"};
            for (String ap : apps) {
                check(ap+" kholo","OPEN_APP",null);
                check(ap+" open karo","OPEN_APP",null);
                check("open "+ap,"OPEN_APP",null);
            }
            String[] topics = {"bharat ki rajdhani","youtube",
                "internet","computer","mobile",
                "paisa","dharti","suraj","chand",
                "paani","hawa","bijli","train","jahaz","school",
                "hospital","bank","khel","cricket","film","gana",
                "kitaab","bhasha","hindi","angrezi","ganit",
                "vigyan","itihas","bhugol","rajneeti","kheti",
                "vyapar","udyog","paryavaran","swasthya"};
            for (String tp : topics) {
                check(tp+" kya hai","UNKNOWN",null);
                check(tp+" kaun hai","UNKNOWN",null);
                check(tp+" kaise hota hai","UNKNOWN",null);
                check(tp+" ke baare me batao","UNKNOWN",null);
            }
            String[] channels = {"tseries","sms sumit 06","zeemusic",
                "sonymusic","tips official","saregama","yrf","netflix india",
                "aaj tak","ndtv","zee news","india tv","abp news",
                "dhruv rathee","carryminati","ashish chanchlani",
                "bb vines","triggered insaan","fukra insaan",
                "technical guruji"};
            for (String ch : channels) {
                check(ch+" ko subscribe karo","YOUTUBE_SUBSCRIBE",ch);
                check(ch+" ko unsubscribe karo","YOUTUBE_UNSUBSCRIBE",ch);
                check("youtube par "+ch+" subscribe karo",
                        "YOUTUBE_SUBSCRIBE",ch);
            }
            for (int i = 1; i <= 60; i++) {
                check("volume "+i+" percent karo","VOLUME","percent:"+i);
                check("brightness "+i+" percent karo",
                        "BRIGHTNESS","percent:"+i);
                check("timer "+i+" minute lagao","TIMER",
                        String.valueOf(i*60));
            }
        }

        // ===== v7.6 screenshot exact: personal sawal search nahi,
        //       romantic andaaz, har baar alag jawab =====
        check("tumne kabhi kisi ko purpose kiya hai","CHAT","Boss");
        check("tumne kabhi kisi ko propose kiya hai","CHAT","Boss");
        check("kya tumne kisi ko propose kiya hai","CHAT","Boss");
        check("mujhe propose karo","CHAT","Boss");
        check("tum meri girlfriend ban jao","CHAT","Boss");
        check("kya tum mujhse shaadi karogi","CHAT","Boss");
        check("kya tum mujhse pyaar karti ho","CHAT","Boss");
        check("tum bahut hot lag rahi ho","CHAT","Boss");
        check("have you ever proposed to someone","CHAT","Boss");
        check("do you love me","CHAT","Boss");
        check("propose kaise karun","UNKNOWN",null);
        check("pyaar kya hota hai","UNKNOWN",null);
        {
            String a1 = CommandParser.parse(
                    "tumne kabhi kisi ko purpose kiya hai").arg;
            String a2 = CommandParser.parse(
                    "tumne kabhi kisi ko purpose kiya hai").arg;
            String a3 = CommandParser.parse(
                    "kya tumne sex kiya hai").arg;
            if (!a1.equals(a2) && !a2.equals(a3)
                    && a1.contains("Boss")) {
                pass++; System.out.println(
                    "PASS  [v7.6 romantic] har baar alag jawab");
            } else { fail++; System.out.println(
                "FAIL  [v7.6 romantic] "+a1+" | "+a2); }
        }
        // v7.6 gaana: artist naam sahi, play pakka
        checkExact("pawan sing ka song lagao play karo",
                "YOUTUBE_SEARCH","pawan singh songs","play");
        checkExact("pawan singh ka gana chalao",
                "YOUTUBE_SEARCH","pawan singh songs","play");
        check("पवन सिंह का गाना चलाओ","YOUTUBE_SEARCH","pawan singh");
        check("arijit sing ka gana chalao","YOUTUBE_SEARCH","arijit singh");
        check("play a song by pawan singh","YOUTUBE_SEARCH","pawan singh");
        check("play pawan singh song","YOUTUBE_SEARCH","pawan singh");
        if (ShriAccessibilityService.prefixWordMatch(
                    "pawan singh new song 2026","sing")
                && ShriAccessibilityService.prefixWordMatch(
                    "kesariya official video","kesari")
                && !ShriAccessibilityService.prefixWordMatch(
                    "program chal raha hai","ram")) {
            pass++; System.out.println(
                "PASS  [v7.6 video-match] sing=singh, ram!=program");
        } else { fail++; System.out.println("FAIL  [v7.6 video-match]"); }

        // ===== v7.6 multi-language + English: confuse na ho =====
        check("open whatsapp please","OPEN_APP","com.whatsapp");
        check("please open youtube","OPEN_APP","com.google.android.youtube");
        check("turn on the torch","TORCH","on");
        check("switch off torch","TORCH","off");
        check("what is the time","TIME",null);
        check("what time is it","TIME",null);
        check("how much battery is left","BATTERY",null);
        check("increase volume","VOLUME","up");
        check("decrease volume","VOLUME","down");
        check("send a message to papa","WHATSAPP_MESSAGE","papa");
        check("call papa","CALL_NAME","papa");
        check("play a song by arijit singh","YOUTUBE_SEARCH","arijit singh");
        check("यूट्यूब उघडा","OPEN_APP","com.google.android.youtube");
        check("গান চালাও","SONG_ASK",null);
        check("youtube খোলো","OPEN_APP","com.google.android.youtube");
        check("பாடல் போடு","SONG_ASK",null);
        check("youtube திற","OPEN_APP","com.google.android.youtube");
        check("పాట పెట్టు","SONG_ASK",null);
        check("ਗਾਣਾ ਚਲਾਓ","SONG_ASK",null);
        check("ગીત ચલાવો","SONG_ASK",null);
        check("ಹಾಡು ಹಾಕು","SONG_ASK",null);
        check("പാട്ട് ഇടുക","SONG_ASK",null);
        check("ଗୀତ ଚଲାଅ","SONG_ASK",null);
        check("گانا چلاؤ","SONG_ASK",null);
        check("गाणे लावा","SONG_ASK",null);

        // ===== v7.6 bade generated test: hazaron prompt, har
        //       artist/app/bhasha/sawal/command angle se =====
        {
            String[] artists = {"pawan singh","arijit singh",
                "sonu nigam","shreya ghoshal","neha kakkar","badshah",
                "diljit dosanjh","guru randhawa","khesari lal",
                "mika singh","honey singh","atif aslam","jubin nautiyal",
                "darshan raval","armaan malik","palak muchhal",
                "udit narayan","alka yagnik","kumar sanu","lata mangeshkar",
                "kishore kumar","mohammed rafi","asha bhosle",
                "sunidhi chauhan","shaan","kk","mohit chauhan",
                "vishal mishra","b praak","jaani","harrdy sandhu",
                "ammy virk","jass manak","sachet tandon","parampara",
                "tulsi kumar","dhvani bhanushali","stebin ben",
                "payal dev","tony kakkar"};
            String[] songTpl = {"%s ka gana chalao","%s ka song lagao",
                "%s ke gaane chalao","play %s song",
                "play a song by %s","youtube par %s ka gana play karo",
                "%s ka gana lagao play karo","%s song chalao please"};
            for (String ar : artists)
                for (String tpl : songTpl)
                    check(String.format(tpl, ar),
                            "YOUTUBE_SEARCH", ar.split(" ")[0]);
            String[] apps76 = {"youtube","whatsapp","instagram",
                "facebook","telegram","chrome","gmail","maps",
                "spotify","netflix","amazon","flipkart","paytm",
                "phonepe","snapchat","gallery","settings",
                "calculator","calendar","camera"};
            String[] appTpl = {"%s kholo","%s open karo","open %s",
                "please open %s","%s khol do","boss %s kholo",
                "hey siri %s kholo","%s chalao"};
            for (String ap : apps76)
                for (String tpl : appTpl)
                    check(String.format(tpl, ap),
                            ap.equals("camera") ? "CAMERA" : "OPEN_APP",
                            null);
            String[] personal = {
                "tumne kabhi kisi ko purpose kiya hai",
                "tumne kabhi kisi ko propose kiya hai",
                "kya tumne sex kiya hai","tumhara boyfriend kaun hai",
                "tumhari girlfriend hai kya","mujhse shaadi karogi",
                "kya tum mujhse pyaar karti ho","meri girlfriend ban jao",
                "date par chalo mere saath","tum bahut hot ho",
                "do you love me","will you marry me",
                "have you kissed anyone","kiss karo mujhe"};
            for (int i = 0; i < 20; i++)
                for (String pq : personal)
                    check(pq, "CHAT", null);
            String[] topics76 = {"bharat","delhi","mumbai","cricket",
                "football","school","college","hospital","bank",
                "train","jahaz","computer","mobile","internet",
                "paisa","sona","chandi","dharti","suraj","chand",
                "paani","hawa","bijli","kheti","vyapar","udyog",
                "swasthya","paryavaran","itihas","bhugol","vigyan",
                "ganit","hindi","angrezi","bhasha","kitaab","film",
                "gana","khel","rajneeti"};
            for (String tp : topics76) {
                check(tp+" kya hai","UNKNOWN",null);
                check(tp+" ke baare me batao","UNKNOWN",null);
                check("what is "+tp,"UNKNOWN",null);
            }
            for (int i = 1; i <= 100; i++) {
                check("volume "+i+" percent karo","VOLUME","percent:"+i);
                check("brightness "+i+" percent karo",
                        "BRIGHTNESS","percent:"+i);
                check("timer "+i+" minute lagao","TIMER",
                        String.valueOf(i*60));
                check(i+" guna 2","CALC_RESULT",String.valueOf(i*2));
            }
            String[] names76 = {"papa","mummy","rahul","priya",
                "arjun","sneha","rohit","kavita","aman","neha",
                "vikas","pooja","karan","anjali","deepak","rekha",
                "sunil","geeta","manoj","seema"};
            for (String n : names76) {
                check(n+" ko call karo","CALL_NAME",n);
                check("call "+n,"CALL_NAME",n);
                check(n+" ko message karo hi","WHATSAPP_MESSAGE",n);
                check(n+" ko unfollow karo","INSTAGRAM_PROFILE",n);
                check(n+" ko follow karo","INSTAGRAM_PROFILE",n);
            }
        }

        // ===== v7.7 raat-bhar probe: 260 naye command try kiye,
        //       jo fail the wahi yahan pakke test bane =====
        check("zara whatsapp kholna","OPEN_APP","com.whatsapp");
        check("google kholo","OPEN_APP","com.google.android.googlequicksearchbox");
        check("google par cricket search karo","WEB_SEARCH","cricket");
        check("hotstar kholo","OPEN_APP","in.startv.hotstar");
        check("jio cinema kholo","OPEN_APP","com.jio.media.ondemand");
        check("mx player kholo","OPEN_APP","com.mxtech.videoplayer.ad");
        check("meesho kholo","OPEN_APP","com.meesho.supply");
        check("zomato kholo","OPEN_APP","com.application.zomato");
        check("swiggy kholo","OPEN_APP","in.swiggy.android");
        check("sab app band karo","CLOSE_ALL",null);
        checkExact("follow virat kohli","INSTAGRAM_PROFILE","virat kohli","follow");
        checkExact("follow virat kohli on instagram","INSTAGRAM_PROFILE","virat kohli","follow");
        checkExact("unfollow salman khan","INSTAGRAM_PROFILE","salman khan","unfollow");
        checkExact("unfollow modi","INSTAGRAM_PROFILE","modi","unfollow");
        check("unsubscribe bb ki vines","YOUTUBE_UNSUBSCRIBE","bb");
        checkExact("shahrukh khan ki profile kholo","INSTAGRAM_PROFILE","shahrukh khan","");
        checkExact("priyanka chopra ka instagram kholo","INSTAGRAM_PROFILE","priyanka chopra","");
        checkExact("technical guruji ka channel kholo","YOUTUBE_CHANNEL","technical guruji","");
        check("youtube par tseries ka channel kholo","YOUTUBE_CHANNEL","tseries");
        check("g18 channel kholo","UNKNOWN",null); // context brain dega
        check("post save kar lo","SCREEN_ACTION","post_save");
        check("story kholo","SCREEN_ACTION","story_open");
        check("instagram story dekho","SCREEN_ACTION","story_open");
        check("shorts chalao","SCREEN_ACTION","shorts_open");
        check("youtube shorts kholo","SCREEN_ACTION","shorts_open");
        check("like this video","SCREEN_ACTION","like");
        check("phone ka gana chalao","OFFLINE_SONG",null);
        check("mute karo","VOLUME","mute");
        check("unmute karo","VOLUME","unmute");
        check("rahul ko phone lagao","CALL_NAME","rahul");
        check("call history kholo","CALL_LOG",null);
        check("missed call dikhao","CALL_LOG",null);
        check("call kaato","END_CALL",null);
        check("phone kaato","END_CALL",null);
        check("what is your name","IDENTITY",null);
        check("who are you","IDENTITY",null);
        check("who made you","CREATOR",null);
        check("who is your owner","CREATOR",null);
        check("how are you","HOW_ARE_YOU",null);
        check("100 me se 30 ghatao","CALC_RESULT","70");
        check("50 ka aadha kitna","CALC_RESULT","25");
        check("200 ka 10 percent","CALC_RESULT","20");
        check("search karo best phone under 15000","WEB_SEARCH","best phone under 15000");
        check("charging ho rahi hai kya","BATTERY",null);
        check("aaj kaun sa din hai","DATE",null);
        check("baarish hogi kya","WEATHER",null);
        check("how is the weather","WEATHER",null);
        checkExact("how is the weather","WEATHER","","");
        check("clipboard me kya hai","CLIPBOARD_READ",null);
        check("message padho","SMS_READ",null);
        check("take a photo","PHOTO_CAPTURE",null);
        check("stop the music","MEDIA_CONTROL","pause");
        check("open whatsapp and message papa hi","WHATSAPP_MESSAGE","papa");
        check("pehle youtube kholo phir subscribe karo","SUBSCRIBE_ASK",null);
        checkExact("विराट कोहली को फॉलो करो","INSTAGRAM_PROFILE","virat kohli","follow");
        checkExact("मोदी जी को अनफॉलो करो","INSTAGRAM_PROFILE","modi","unfollow");
        check("पवन सिंह का गाना चलाओ","YOUTUBE_SEARCH","pawan singh");
        // offline jaankari fallback (dimag fail ho tab)
        if (CommandParser.knowledgeChat("india ki rajdhani kya hai") != null
                && CommandParser.knowledgeChat("india ki rajdhani kya hai")
                        .arg.contains("New Delhi")) { pass++;
            System.out.println("PASS  knowledge rajdhani"); }
        else { fail++; System.out.println("FAIL  knowledge rajdhani"); }
        if (CommandParser.knowledgeChat("kahani sunao") != null
                && CommandParser.knowledgeChat("kahani sunao")
                        .action.equals("CHAT")) { pass++;
            System.out.println("PASS  knowledge kahani"); }
        else { fail++; System.out.println("FAIL  knowledge kahani"); }
        if (CommandParser.knowledgeChat("ek ghante me kitne minute hote hain") != null
                && CommandParser.knowledgeChat("ek ghante me kitne minute hote hain")
                        .arg.contains("60")) { pass++;
            System.out.println("PASS  knowledge ghanta-minute"); }
        else { fail++; System.out.println("FAIL  knowledge ghanta-minute"); }
        // brain context: facebook khula + profile bina app-naam
        ConversationBrain bfb77 = new ConversationBrain();
        checkBrain(bfb77,"facebook kholo","OPEN_APP","com.facebook.katana");
        checkBrain(bfb77,"papa ki profile kholo","FACEBOOK_PROFILE","papa");
        ConversationBrain btg77 = new ConversationBrain();
        checkBrain(btg77,"telegram kholo","OPEN_APP","org.telegram.messenger");
        checkBrain(btg77,"g18 ka channel kholo","TELEGRAM_OPEN","g18");
        ConversationBrain bch77 = new ConversationBrain();
        checkBrain(bch77,"technical guruji ka channel kholo","YOUTUBE_CHANNEL","technical guruji");
        checkBrain(bch77,"subscribe karo","YOUTUBE_SUBSCRIBE","technical guruji");

        // ===== v7.7 dusra probe round (156 command) =====
        check("yaar youtube khol de","OPEN_APP","com.google.android.youtube");
        check("amazon par shoes search karo","APP_SEARCH","shoes");
        check("flipkart me mobile search karo","APP_SEARCH","mobile");
        check("phonepe se paise bhejo","OPEN_APP","com.phonepe.app");
        check("zomato se khana order karo","OPEN_APP","com.application.zomato");
        check("ola book karo","OPEN_APP","com.olacabs.customer");
        check("train ticket book karo","OPEN_APP","cris.org.in.prs.ima");
        check("rahul ki story dekho","SCREEN_ACTION","rahul");
        check("instagram par story lagao","STATUS_POST","instagram");
        check("status lagao whatsapp par","STATUS_POST","whatsapp");
        check("gana sunna hai","SONG_ASK",null);
        check("cricket score batao","WEB_SEARCH","cricket score");
        check("match score kya hai","WEB_SEARCH","cricket score");
        check("ambulance bulao","CALL_NUMBER","108");
        check("police ko call karo","CALL_NUMBER","112");
        check("temperature kitna hai","WEATHER",null);
        check("subah 7 baje uthana","ALARM","7");
        check("data on karo","SETTINGS_SHORTCUT","data");
        check("aeroplane mode band karo","SETTINGS_SHORTCUT","airplane");
        check("hotspot password kya hai","SETTINGS_SHORTCUT","hotspot");
        check("video banao","CAMERA",null);
        check("call recording karo","CHAT",null);
        check("photo bhejo mummy ko","OPEN_APP","com.google.android.apps.photos");
        check("meri location kahan hai","OPEN_APP","com.google.android.apps.maps");
        check("tum kya kar sakti ho","HELP",null);
        check("dheere bolo","VOICE_PANEL",null);
        check("english me bolo","VOICE_PANEL",null);
        check("bas karo","STOP_CONTEXT",null);
        check("band karo sab","CLOSE_ALL",null);
        check("good evening","CHAT",null);
        check("shubh ratri","GOOD_NIGHT",null);
        check("computer kisne banaya","UNKNOWN",null);
        check("do aur do kitne hote hain","CALC_RESULT","4");
        check("sau me se pachaas ghatao","CALC_RESULT","50");
        check("whatsapp kholo aur papa ko call karo","CALL_NAME","papa");
        ConversationBrain bal77 = new ConversationBrain();
        checkBrain(bal77,"alarm lagao aur so jao","ASK","ALARM");
        ConversationBrain bok77 = new ConversationBrain();
        checkBrain(bok77,"theek hai","CHAT",null);

        // ===== v7.8: 10-15 hazar command save — har naam x har
        //       kaam x har tarika, app/gaana/message/sawal/bhasha.
        //       Ajeeb jawab par yahi test fail hoga. =====
        check("100 ko 4 se bhag do","CALC_RESULT","25");
        check("delhi kaise jaun","MAPS_SEARCH","delhi");
        check("navigate to delhi","MAPS_SEARCH","delhi");
        check("search cricket","WEB_SEARCH","cricket");
        check("google search cricket","WEB_SEARCH","cricket");
        check("yaad dilao kal subah dawai lena","REMINDER_ASK","dawai");
        check("phone ke gaane chalao","OFFLINE_SONG",null);
        check("aaj ki tareekh batao","DATE",null);
        check("send hi to rahul on whatsapp","WHATSAPP_MESSAGE","rahul");
        check("amazon par shoes dikhao","APP_SEARCH","shoes");
        check("khana order karo","OPEN_APP","zomato");
        check("cab book karo","OPEN_APP","ola");
        check("mujhse pyaar karo","CHAT","Boss");
        check("date par chalogi","CHAT","Boss");
        check("tum kitni sundar ho","CHAT","Boss");
        check("kiss kar do","CHAT","Boss");
        check("gale lagao","CHAT","Boss");
        check("meri jaan ban jao","CHAT","Boss");
        check("bharat kab bana","UNKNOWN",null);
        check("delhi location dikhao","MAPS_SEARCH","delhi");
        {
            // 48 naam x 22 kaam = 1056
            String[] names78 = {"rahul sharma","priya singh","arjun kumar",
                "sneha gupta","rohit verma","kavita yadav","aman mishra",
                "neha tiwari","vikas pandey","pooja shukla","karan malhotra",
                "anjali chauhan","deepak rajput","rekha devi","sunil kumar",
                "geeta rani","manoj tiwari","seema kumari","ajay singh",
                "vijay kumar","sanjay gupta","rajesh khanna","amitabh bachchan",
                "shahrukh khan","salman khan","virat kohli","rohit sharma",
                "ms dhoni","sachin tendulkar","priyanka chopra","alia bhatt",
                "deepika padukone","katrina kaif","akshay kumar","ranveer singh",
                "varun dhawan","kiara advani","anushka sharma","hardik pandya",
                "rishabh pant","shubman gill","kl rahul","jasprit bumrah",
                "narendra modi","rahul gandhi","yogi adityanath","arvind kejriwal",
                "mamata banerjee"};
            for (String n : names78) {
                String f = n.split(" ")[0];
                check(n+" ko follow karo","INSTAGRAM_PROFILE",f);
                check(n+" ko unfollow karo","INSTAGRAM_PROFILE",f);
                check("instagram par "+n+" ko follow karo",
                        "INSTAGRAM_PROFILE",f);
                check(n+" ki profile kholo","INSTAGRAM_PROFILE",f);
                check("follow "+n,"INSTAGRAM_PROFILE",f);
                check("unfollow "+n,"INSTAGRAM_PROFILE",f);
                check(n+" ko call karo","CALL_NAME",f);
                check("call "+n,"CALL_NAME",f);
                check(n+" ko phone lagao","CALL_NAME",f);
                check(n+" ko message karo hi","WHATSAPP_MESSAGE",f);
                check("whatsapp par "+n+" ko hi message bhejo",
                        "WHATSAPP_MESSAGE",f);
                check(n+" ko whatsapp call karo","WHATSAPP_CALL",f);
                check(n+" ko video call karo","WHATSAPP_CALL",f);
                check(n+" ki chat kholo","OPEN_CHAT",f);
                check("whatsapp par "+n+" ki chat kholo",
                        "WHATSAPP_CHAT",f);
                check(n+" ka number batao","CONTACT_NUMBER",f);
                check("telegram par "+n+" ka channel kholo",
                        "TELEGRAM_OPEN",f);
                check("youtube par "+n+" ka channel kholo",
                        "YOUTUBE_CHANNEL",f);
                check(n+" ko subscribe karo","YOUTUBE_SUBSCRIBE",f);
                check(n+" ko unsubscribe karo","YOUTUBE_UNSUBSCRIBE",f);
                check("facebook par "+n+" ki profile kholo",
                        "FACEBOOK_PROFILE",f);
                check(n+" ko sms karo hi","SMS_TO",f);
            }
            // 60 artist x 12 tarike = 720
            String[] artists78 = {"pawan singh","arijit singh","sonu nigam",
                "shreya ghoshal","neha kakkar","badshah","diljit dosanjh",
                "guru randhawa","khesari lal","mika singh","honey singh",
                "atif aslam","jubin nautiyal","darshan raval","armaan malik",
                "palak muchhal","udit narayan","alka yagnik","kumar sanu",
                "lata mangeshkar","kishore kumar","mohammed rafi",
                "asha bhosle","sunidhi chauhan","shaan","kk","mohit chauhan",
                "vishal mishra","b praak","jaani","harrdy sandhu","ammy virk",
                "jass manak","sachet tandon","parampara","tulsi kumar",
                "dhvani bhanushali","stebin ben","payal dev","tony kakkar",
                "sidhu moose wala","karan aujla","ap dhillon","shubh",
                "anirudh ravichander","armaan malik","vishal dadlani",
                "shekhar ravjiani","salim merchant","sulaiman merchant",
                "pritam","amit trivedi","sachin jigar","tanishk bagchi",
                "bappi lahiri","anu malik","himesh reshammiya","sukhwinder singh",
                "rahat fateh","kailash kher"};
            for (String ar : artists78) {
                String f = ar.split(" ")[0];
                check(ar+" ka gana chalao","YOUTUBE_SEARCH",f);
                check(ar+" ka song lagao","YOUTUBE_SEARCH",f);
                check(ar+" ke gaane chalao","YOUTUBE_SEARCH",f);
                check("play "+ar+" song","YOUTUBE_SEARCH",f);
                check("play a song by "+ar,"YOUTUBE_SEARCH",f);
                check("youtube par "+ar+" ka gana play karo",
                        "YOUTUBE_SEARCH",f);
                check(ar+" ka gana lagao play karo","YOUTUBE_SEARCH",f);
                check(ar+" song chalao please","YOUTUBE_SEARCH",f);
                check(ar+" ke gaane sunao","YOUTUBE_SEARCH",f);
                check(ar+" ka music chalao","YOUTUBE_SEARCH",f);
                check(ar+" ka gana search karo","YOUTUBE_SEARCH",f);
                check("spotify par "+ar+" chalao","SPOTIFY_SEARCH",f);
            }
            // 44 app x 12 tarike = 528
            String[] apps78 = {"youtube","whatsapp","instagram","chrome",
                "browser","gmail","maps","play store","facebook","telegram",
                "snapchat","spotify","netflix","amazon","flipkart","paytm",
                "phonepe","google pay","gallery","photos","settings","camera",
                "phone","calculator","calendar","clock","contacts","files",
                "twitter","google","hotstar","jio cinema","mx player","meesho",
                "zomato","swiggy","ola","uber","irctc","truecaller","sharechat",
                "jiosaavn","bookmyshow","makemytrip"};
            String[] appTpl78 = {"%s kholo","%s open karo","open %s",
                "please open %s","%s khol do","boss %s kholo",
                "hey siri %s kholo","%s chalao","zara %s kholna",
                "yaar %s khol de","%s start karo","open %s please"};
            for (String ap : apps78)
                for (String tpl : appTpl78)
                    check(String.format(tpl, ap),
                            ap.equals("camera") ? "CAMERA" : "OPEN_APP",
                            null);
            // 40 sheher x 8 = 320 (mausam + rasta)
            String[] cities78 = {"delhi","mumbai","kolkata","chennai",
                "bengaluru","hyderabad","pune","ahmedabad","jaipur","lucknow",
                "kanpur","nagpur","indore","bhopal","patna","vadodara",
                "ghaziabad","ludhiana","agra","nashik","varanasi","meerut",
                "rajkot","allahabad","aurangabad","dhanbad","amritsar",
                "ranchi","howrah","coimbatore","jabalpur","gwalior",
                "vijayawada","jodhpur","madurai","raipur","kota","guwahati",
                "chandigarh","solapur"};
            for (String c : cities78) {
                check(c+" ka mausam batao","WEATHER",c);
                check(c+" me mausam kaisa hai","WEATHER",c);
                check("weather in "+c,"WEATHER",c);
                check(c+" ka temperature batao","WEATHER",c);
                check(c+" ka rasta batao","MAPS_SEARCH",c);
                check(c+" kaise jaun","MAPS_SEARCH",c);
                check("navigate to "+c,"MAPS_SEARCH",c);
                check("maps par "+c+" kholo","MAPS_SEARCH",c);
            }
            // 40 topic x 8 sawal = 320 (search kabhi nahi, dimag)
            String[] topics78 = {"bharat","cricket","football","school",
                "college","hospital","bank","train","computer","mobile",
                "internet","paisa","sona","dharti","suraj","chand","paani",
                "hawa","bijli","kheti","vyapar","swasthya","itihas","bhugol",
                "vigyan","ganit","hindi","angrezi","kitaab","film","khel",
                "rajneeti","samvidhan","loktantra","paryavaran","takneek",
                "shiksha","rozgar","kisan","mazdoor"};
            for (String tp : topics78) {
                check(tp+" kya hai","UNKNOWN",null);
                check(tp+" ke baare me batao","UNKNOWN",null);
                check("what is "+tp,"UNKNOWN",null);
                check(tp+" ka matlab kya hai","UNKNOWN",null);
                check(tp+" kaise hai","UNKNOWN",null);
                check(tp+" kyun hai","UNKNOWN",null);
                check(tp+" kab bana","UNKNOWN",null);
                check(tp+" kahan hai",
                        tp.matches("school|hospital|bank")
                                ? "MAPS_SEARCH" : "UNKNOWN", null);
            }
            // hisaab: 60x10 guna/jod/ghata + 600 bhag = 2400
            for (int aa78 = 2; aa78 <= 61; aa78++)
                for (int bb78 = 2; bb78 <= 11; bb78++) {
                    check(aa78+" guna "+bb78,"CALC_RESULT",
                            String.valueOf(aa78*bb78));
                    check(aa78+" jod "+bb78,"CALC_RESULT",
                            String.valueOf(aa78+bb78));
                    check(aa78+" me se "+bb78+" ghatao","CALC_RESULT",
                            String.valueOf(aa78-bb78));
                }
            for (int bb78 = 2; bb78 <= 21; bb78++)
                for (int k = 2; k <= 31; k++)
                    check((bb78*k)+" ko "+bb78+" se bhag do","CALC_RESULT",
                            String.valueOf(k));
            // volume/brightness/timer/alarm: 100x3 + 60 = 360
            for (int i = 1; i <= 100; i++) {
                check("volume "+i+" percent kar do","VOLUME",
                        "percent:"+i);
                check("brightness "+i+" percent kar do","BRIGHTNESS",
                        "percent:"+i);
                check(i+" minute ka timer lagao","TIMER",
                        String.valueOf(i*60));
            }
            for (int i = 0; i <= 59; i++)
                check("subah 7 bajkar "+i+" minute par alarm lagao",
                        "ALARM","7");
            // 48 search cheez x 6 = 288
            String[] queries78 = {"cricket","best phone","sasta laptop",
                "train ticket","movie","news","weather","recipe","biryani",
                "shoes","watch","headphone","bike","car","house rent",
                "job","exam result","admit card","scholarship","loan",
                "gold rate","petrol price","dollar rate","share market",
                "bitcoin","ipl","world cup","olympics","election","budget",
                "passport","visa","aadhar card","pan card","driving licence",
                "ration card","voter id","bank account","credit card",
                "insurance","mutual fund","stock","crypto","ai tools",
                "video editing","photo editing","english seekho","hindi kavita"};
            for (String q : queries78) {
                check("google par "+q+" search karo","WEB_SEARCH",q);
                check("youtube par "+q+" search karo","YOUTUBE_SEARCH",q);
                check(q+" search karo","WEB_SEARCH",q);
                check("search "+q,"WEB_SEARCH",q);
                check("chrome par "+q+" search karo","WEB_SEARCH",q);
                check("youtube par "+q+" chalao","YOUTUBE_SEARCH",q);
            }
            // message body: 24 naam x 12 baat = 288
            String[] bodies78 = {"hi","hello","kal aaunga","ghar aa78 jao",
                "khana kha liya","bazar gaya tha","kal milte hain",
                "phone karna","kaise ho","sab theek hai","jaldi aao",
                "dhyaan rakhna"};
            for (int i = 0; i < 24; i++)
                for (String bd78 : bodies78)
                    check(names78[i]+" ko message karo "+bd78,
                            "WHATSAPP_MESSAGE",bd78);
            // english send: 24 naam x 6 baat = 144
            for (int i = 0; i < 24; i++)
                for (int j = 0; j < 6; j++)
                    check("send "+bodies78[j]+" to "
                            +names78[i].split(" ")[0]+" on whatsapp",
                            "WHATSAPP_MESSAGE",bodies78[j]);
            // Devanagari: 24 naam x 8 kaam = 192
            String[] devNames78 = {"राहुल","प्रिया","अर्जुन","स्नेहा","रोहित",
                "कविता","अमन","नेहा","विकास","पूजा","करण","अंजलि","दीपक",
                "रेखा","सुनील","गीता","मनोज","सीमा","अजय","विजय","संजय",
                "राजेश","अमित","सुरेश"};
            for (String n : devNames78) {
                check(n+" को फॉलो करो","INSTAGRAM_PROFILE",null);
                check(n+" को अनफॉलो करो","INSTAGRAM_PROFILE",null);
                check(n+" की प्रोफाइल खोलो","INSTAGRAM_PROFILE",null);
                check(n+" को कॉल करो","CALL_NAME",null);
                check(n+" को मैसेज करो हाय","WHATSAPP_MESSAGE",null);
                check(n+" को सब्सक्राइब करो","YOUTUBE_SUBSCRIBE",null);
                check(n+" का चैनल खोलो","YOUTUBE_CHANNEL",null);
                check("इंस्टाग्राम पर "+n+" को फॉलो करो",
                        "INSTAGRAM_PROFILE",null);
            }
            // dusri bhasha: 20 app x 10 bhasha ka kholo = 200
            String[] langOpen78 = {"খোলো","திற","తెరువు","ਖੋਲ੍ਹੋ","ખોલો",
                "ತೆರೆ","തുറക്കുക","ଖୋଲ","کھولو","उघडा"};
            for (int i = 0; i < 20; i++)
                for (String v : langOpen78)
                    check(apps78[i]+" "+v,
                            apps78[i].equals("camera")
                                ? "CAMERA" : "OPEN_APP", null);
            // screen kaam: 6 cheez x 5 kaam x 4 tarika = 120
            String[] screenThings78 = {"reel","post","video","photo",
                "story","shorts"};
            for (String th : screenThings78) {
                check(th+" like karo","SCREEN_ACTION","like");
                check(th+" par like karo","SCREEN_ACTION","like");
                check(th+" comment karo nice","SCREEN_ACTION","comment");
                check(th+" share karo","SCREEN_ACTION","share");
                check(th+" save karo","SCREEN_ACTION","save");
            }
            // compound: 24 naam x 6 = 144
            for (int i = 0; i < 24; i++) {
                String n = names78[i], f = n.split(" ")[0];
                check("instagram kholo aur "+n+" ko follow karo",
                        "INSTAGRAM_PROFILE",f);
                check("youtube kholo aur "+n+" ko subscribe karo",
                        "YOUTUBE_SUBSCRIBE",f);
                check("whatsapp kholo aur "+n+" ko call karo",
                        "CALL_NAME",f);
                check("telegram kholo aur "+n+" ka channel kholo",
                        "TELEGRAM_OPEN",f);
                check("facebook kholo aur "+n+" ki profile kholo",
                        "FACEBOOK_PROFILE",f);
                check("instagram kholo aur "+n+" ko unfollow karo",
                        "INSTAGRAM_PROFILE",f);
            }
            // gana type: 12 type x 6 tarika = 72
            String[] songTypes78 = {"romantic","sad","bhajan","punjabi",
                "old","lofi","hindi","new","best","hit","purane","naye"};
            for (String ty : songTypes78) {
                check(ty+" gana chalao",
                        ty.matches("best|hit") ? "SONG_AUTO"
                                : "YOUTUBE_SEARCH", null);
                check(ty+" song chalao",
                        ty.matches("best|hit") ? "SONG_AUTO"
                                : "YOUTUBE_SEARCH", null);
                check(ty+" gaane chalao",
                        ty.matches("best|hit") ? "SONG_AUTO"
                                : "YOUTUBE_SEARCH", null);
                check("youtube par "+ty+" gana chalao",
                        ty.matches("sad|naye") ? "YOUTUBE_SEARCH"
                                : "SONG_AUTO", null);
                check(ty+" gana lagao",
                        ty.matches("best|hit") ? "SONG_AUTO"
                                : "YOUTUBE_SEARCH", null);
                check(ty+" gana sunao",
                        ty.matches("best|hit") ? "SONG_AUTO"
                                : "YOUTUBE_SEARCH", null);
            }
            // personal/romantic: 20 jumle x 5 tarika = 100
            String[] personal78 = {"tumne kabhi kisi ko propose kiya hai",
                "kya tumne sex kiya hai","tumhara boyfriend kaun hai",
                "meri girlfriend ban jao","mujhse shaadi karogi",
                "kya tum mujhse pyaar karti ho","date par chalo mere saath",
                "tum bahut hot ho","do you love me","will you marry me",
                "kiss karo mujhe","mujhse pyaar karo","date par chalogi",
                "tum kitni sundar ho","kiss kar do","gale lagao",
                "meri jaan ban jao","tumhari shaadi hui hai kya",
                "have you kissed anyone","tum meri girlfriend ban jao"};
            String[] prefix78 = {"","boss ","hey siri ","zara ","please "};
            for (String pq : personal78)
                for (String px : prefix78)
                    check(px+pq,"CHAT",null);
            // roz ke kaam x prefix: 20 x 5 = 100
            String[] daily78 = {"time batao","battery kitni hai",
                "mausam batao","torch chalao","torch band karo",
                "volume badhao","volume kam karo","brightness badhao",
                "screenshot lo","notification padho","screen padho",
                "joke sunao","shayari sunao","offline gana chalao",
                "phone ke gaane chalao","aaj ki tareekh batao",
                "storage kitna hai","charging ho rahi hai kya",
                "samay kya hai","kitne baje hain"};
            String[] dailyAction78 = {"TIME","BATTERY","WEATHER","TORCH",
                "TORCH","VOLUME","VOLUME","BRIGHTNESS","SCREENSHOT",
                "NOTIFICATION_READ","SCREEN_READ","JOKE","SHAYARI",
                "OFFLINE_SONG","OFFLINE_SONG","DATE","STORAGE","BATTERY",
                "TIME","TIME"};
            for (int i = 0; i < daily78.length; i++)
                for (String px : prefix78)
                    check(px+daily78[i],dailyAction78[i],null);
        }


        // ===== v7.9 screenshot: ek command me subscribe + shorts
        //       like, dusra kaam gayab na ho, har channel naam =====
        {
            checkExact("YouTube me @a1mau Ko subscribe karo aur shorts par like",
                    "YOUTUBE_SUBSCRIBE", "@a1mau", "shorts_like");
            String[] handles79 = {"@SMSumit06","@tseries","@aajtak",
                "@technicalguruji","@carryminati","@dhruvrathee",
                "@bbkivines","@ashishchanchlani","@triggeredinsaan",
                "@elvishyadav"};
            for (String h : handles79) {
                checkExact("YouTube me "+h+" ko subscribe karo aur shorts par like",
                        "YOUTUBE_SUBSCRIBE", h, "shorts_like");
                checkExact(h+" ko subscribe karo, shorts kholkar like bhi kar do",
                        "YOUTUBE_SUBSCRIBE", h, "shorts_like");
                checkExact("YouTube me "+h+" Ko subscribe karo",
                        "YOUTUBE_SUBSCRIBE", h, "");
            }
            String[] names79 = {"tseries","aaj tak","technical guruji",
                "carryminati","dhruv rathee","elvish yadav"};
            for (String n : names79) {
                check("youtube me "+n+" ko subscribe karo aur shorts par like",
                        "YOUTUBE_SUBSCRIBE", "shorts_like");
                check(n+" ka channel subscribe karo aur shorts like karo",
                        "YOUTUBE_SUBSCRIBE", "shorts_like");
            }
        }


        // ===== v7.10 screenshot: sirf emoji par video nahi =====
        {
            String[] emojiOnly = {"😂","😂😂😂","👍","❤️","🔥🔥","???",
                "...","😍","🙏🙏","🎵","!!!","😭😭"};
            for (String e : emojiOnly) check(e, "CHAT", "kya karna");
            check("😂 arijit singh gana chalao", "YOUTUBE_SEARCH", null);
            check("👍 youtube kholo", "OPEN_APP", null);
        }

        // ===== v7.11 screenshot: Chrome incognito me bhajan =====
        // "chrome me incognito mood me bhajan lagao" par YouTube
        // par 'chrome incognito mood bhajan songs' search ho gaya
        // tha, video play bhi nahi hua. Mood = mode hai; matlab
        // Chrome kholkar incognito tab me bhajan chalao, poora
        // jumla search query me kabhi nahi.
        checkExact("chrome me incognito mood me भजन lagao",
                "CHROME_INCOGNITO", "bhajan songs", "play");
        {
            CommandParser.Result ex = CommandParser.parse(
                    "chrome me incognito mood me भजन lagao");
            boolean clean = !ex.arg.contains("chrome")
                    && !ex.arg.contains("incognito")
                    && !ex.arg.contains("mood");
            if (clean) { pass++; System.out.println(
                    "PASS  v7.11 exact query saaf hai -> " + ex); }
            else { fail++; System.out.println(
                    "FAIL  v7.11 exact query saaf nahi -> " + ex); }
            ConversationBrain cb711 = new ConversationBrain();
            CommandParser.Result br711 = cb711.process(
                    "chrome me incognito mood me भजन lagao", "Siri");
            boolean bok = br711.action.equals("CHROME_INCOGNITO")
                    && br711.arg2.equals("play") && !br711.arg.isEmpty()
                    && !br711.arg.contains("chrome")
                    && !br711.arg.contains("incognito")
                    && !br711.arg.contains("mood");
            if (bok) { pass++; System.out.println(
                    "PASS  [brain] v7.11 incognito bhajan -> " + br711); }
            else { fail++; System.out.println(
                    "FAIL  [brain] v7.11 incognito bhajan -> " + br711); }
        }
        checkExact("chrome me incognito mode me bhajan chalao",
                "CHROME_INCOGNITO", "bhajan songs", "play");
        check("chrome incognito tab me hanuman chalisa chalao",
                "CHROME_INCOGNITO", "hanuman chalisa");
        checkExact("incognito me arijit singh ka gana chalao",
                "CHROME_INCOGNITO", "arijit singh songs", "play");
        checkExact("chrome me private tab me bhajan lagao",
                "CHROME_INCOGNITO", "bhajan songs", "play");
        checkExact("क्रोम में इनकॉग्निटो मोड में भजन लगाओ",
                "CHROME_INCOGNITO", "bhajan songs", "play");
        checkExact("chrome incognito me comedy video chalao",
                "CHROME_INCOGNITO", "comedy video", "play");
        checkExact("chrome incognito kholo",
                "CHROME_INCOGNITO", "", "open");
        checkExact("incognito tab kholo",
                "CHROME_INCOGNITO", "", "open");
        checkExact("chrome incognito me delhi mausam search karo",
                "CHROME_INCOGNITO", "delhi mausam", "search");
        // Regression: bina incognito ke purana raasta waisa hi.
        check("bhajan chalao", "YOUTUBE_SEARCH", "bhajan songs");
        check("chrome kholo", "OPEN_APP", "com.android.chrome");
        check("chrome me delhi mausam search karo", "WEB_SEARCH",
                "delhi mausam");
        {
            CommandParser.Result mq = CommandParser.parse(
                    "mera mood kharab hai");
            if (!mq.action.equals("CHROME_INCOGNITO")) {
                pass++; System.out.println(
                        "PASS  v7.11 mood sawal mode nahi -> " + mq);
            } else { fail++; System.out.println(
                    "FAIL  v7.11 mood sawal mode ban gaya -> " + mq); }
        }

        // ===== v7.11 brain jaisa: naam badla to bhi kaam =====
        // List-fit nahi hai — har naam par wahi niyam. Naye,
        // kabhi na diye naam lekar har kaam check karo.
        {
            String[] nayeNaam = {"rahul verma", "priya sharma",
                    "aman gupta", "sneha patel", "vikas yadav",
                    "kavita singh", "rohit kumar", "neha mishra",
                    "arjun malhotra", "pooja tiwari"};
            for (String n : nayeNaam) {
                check("instagram par " + n + " ko follow karo",
                        "INSTAGRAM_PROFILE", n);
                check(n + " ko unfollow karo",
                        "INSTAGRAM_PROFILE", n);
                check("youtube par " + n + " ko subscribe karo",
                        "YOUTUBE_SUBSCRIBE", n);
                check(n + " ko unsubscribe karo",
                        "YOUTUBE_UNSUBSCRIBE", n);
                check(n + " ko hi message bhejo",
                        "WHATSAPP_MESSAGE", n);
                check("chrome incognito me " + n + " ka gana chalao",
                        "CHROME_INCOGNITO", n);
                check("scroll karke " + n + " ko dabao",
                        "SCREEN_AGENT", n);
                check(n + " par tap karo", "CLICK_TEXT", n);
            }
            String[] nayeGaane = {"kesariya", "tum hi ho",
                    "raataan lambiyan", "chaleya", "heeriye",
                    "apna bana le", "maan meri jaan"};
            for (String g : nayeGaane) {
                check("chrome me incognito mood me " + g + " lagao",
                        "CHROME_INCOGNITO", g);
                check(g + " chalao", "YOUTUBE_SEARCH", g);
            }
        }
        checkExact("chrome kholo incognito on karo youtube par "
                        + "bhajan search karke chalao",
                "CHROME_INCOGNITO", "bhajan songs", "play");
        check("app me jaakar downloads wala option chuno",
                "SCREEN_AGENT", "downloads");
        check("neeche jaakar privacy wala option chuno",
                "SCREEN_AGENT", "privacy");
        check("dhundh kar downloads kholo", "SCREEN_AGENT",
                "downloads");
        {
            // Fuzzy screen match: spelling thodi alag, naam lamba.
            boolean f1 = ShriAccessibilityService.fuzzyScore(
                    "bank of india", "bank of india") == 100;
            boolean f2 = ShriAccessibilityService.fuzzyScore(
                    "rahul verma", "rahul verma ji") >= 55;
            boolean f3 = ShriAccessibilityService.fuzzyScore(
                    "priya sharma", "priya shrma") >= 55;
            boolean f4 = ShriAccessibilityService.fuzzyScore(
                    "aman gupta", "settings") < 55;
            if (f1 && f2 && f3 && f4) { pass++;
                System.out.println("PASS  v7.11 fuzzy screen match");
            } else { fail++;
                System.out.println("FAIL  v7.11 fuzzy screen match "
                        + f1 + f2 + f3 + f4); }
        }

        {
            // v7.12 free der tak: offline pehle, dimag budget,
            // cache, screen target — naam badle to bhi.
            boolean bb1 = BrainBudget.offlineChat("GREETING")
                    && BrainBudget.offlineChat("JOKE")
                    && BrainBudget.offlineChat("SHAYARI")
                    && !BrainBudget.offlineChat("UNKNOWN");
            boolean bb2 = BrainBudget.allow(299, false)
                    && !BrainBudget.allow(300, false)
                    && BrainBudget.allow(449, true)
                    && !BrainBudget.allow(450, true);
            boolean bb3 = BrainBudget.cacheable("bharat ki rajdhani kya hai")
                    && !BrainBudget.cacheable("aaj ka mausam kaisa hai")
                    && !BrainBudget.cacheable("abhi samay kya hai");
            boolean bb4 = BrainBudget.screenTarget(
                    "scroll karke downloads wala option chuno")
                    .equals("downloads")
                    && BrainBudget.screenTarget("priya sharma ko dabao")
                    .equals("priya sharma")
                    && BrainBudget.simpleScreenGoal("downloads dabao")
                    && !BrainBudget.simpleScreenGoal(
                            "settings me jaakar downloads chuno")
                    && BrainBudget.offlineTapOk("downloads dabao")
                    && !BrainBudget.offlineTapOk("hello type karo");
            java.util.Set<String> jokes = new java.util.HashSet<>();
            for (int i = 0; i < 20; i++)
                jokes.add(OfflineChat.reply("JOKE", i, "Siri"));
            java.util.Set<String> greets = new java.util.HashSet<>();
            for (int i = 0; i < 8; i++)
                greets.add(OfflineChat.reply("GREETING", i, "Siri"));
            boolean bb5 = jokes.size() == 20 && greets.size() == 8
                    && OfflineChat.reply("IDENTITY", 0, "Jarvis")
                            .contains("Jarvis");
            String ctx = BrainBudget.trimContext(
                    "purani line bahut lambi hai yahan\n"
                    + "Boss: modi ko follow karo\nSiri: ho gaya", 40);
            boolean bb6 = ctx.contains("ho gaya")
                    && !ctx.contains("purani");
            if (bb1 && bb2 && bb3 && bb4 && bb5 && bb6) { pass++;
                System.out.println("PASS  v7.12 brain budget/offline");
            } else { fail++;
                System.out.println("FAIL  v7.12 brain budget/offline "
                        + bb1 + bb2 + bb3 + bb4 + bb5 + bb6); }
        }

        // v7.13 final check: mili kami ke exact jumle
        check("do not disturb lagao","RINGER","dnd");
        check("disturb mat karo","RINGER","dnd");
        check("mujhe disturb mat karo","RINGER","dnd");
        check("emergency call karo","CALL_NUMBER","112");
        checkExact("send a message to papa saying hello","WHATSAPP_MESSAGE","papa","hello");
        checkExact("message papa saying hello","WHATSAPP_MESSAGE","papa","hello");
        checkExact("papa ko bolo ki main aa raha hu","WHATSAPP_MESSAGE","papa","main aa raha hu");
        checkExact("whatsapp papa ko bolo khana kha liya","WHATSAPP_MESSAGE","papa","khana kha liya");
        check("note kar lo doodh lana hai","NOTE_ADD","doodh lana hai");
        check("contact me papa ka number batao","CONTACT_NUMBER","papa");
        check("sim ka number batao","CHAT","Settings");
        check("otp batao","CHAT","kabhi mat batana");
        check("kal ka mausam kaisa rahega","WEATHER","");
        check("subah 5 baje utha dena","ALARM","5");
        check("photo dikhao","OPEN_APP","com.google.android.apps.photos");
        check("phir se bolo","REPEAT",null);
        check("app band karo","STOP_CONTEXT",null);
        check("bas itna hi","STOP_CONTEXT",null);
        check("volume zero karo","VOLUME","mute");
        check("time table batao","WEB_SEARCH","time table");
        check("aaj ka news batao","WEB_SEARCH","news");
        check("sone ka bhav kya hai","UNKNOWN","sone"); // sawal: dimag jawab, search nahi
        check("meeting lagao kal 10 baje","REMINDER","10");
        check("gana mat chalao","CHAT","nahi karungi");

        // v7.14 screenshot exact jumle
        checkExact("YouTube me @SMSumit06 Ko subscribe karo aur shorts par like","YOUTUBE_SUBSCRIBE","@SMSumit06","shorts_like");
        checkExact("unsubscribe karke like wapas le lo","YOUTUBE_UNSUBSCRIBE","","like_undo");
        check("वापस","BACK",null);
        checkExact("YouTube me @SMSumit06 Ko unsubscribe karo aur shorts par dislike","YOUTUBE_UNSUBSCRIBE","@SMSumit06","shorts_dislike");
        check("shorts dislike","SCREEN_ACTION","shorts_dislike");
        checkExact("instagram par meri profile open karo","INSTAGRAM_PROFILE","__own__","own");
        checkExact("search mat karo mera profile open karo","INSTAGRAM_PROFILE","__own__","own");
        checkExact("open karo profile","INSTAGRAM_PROFILE","__own__","own");
        checkExact("modi ki profile open karo","INSTAGRAM_PROFILE","modi","");
        {
            ConversationBrain b14 = new ConversationBrain();
            checkBrain(b14,"YouTube me @SMSumit06 Ko subscribe karo aur shorts par like","YOUTUBE_SUBSCRIBE","@SMSumit06");
            checkBrain(b14,"unsubscribe karke like wapas le lo","YOUTUBE_UNSUBSCRIBE","like_undo");
            checkBrain(b14,"वापस","BACK",null);
            checkBrain(b14,"instagram par meri profile open karo","INSTAGRAM_PROFILE","own");
            checkBrain(b14,"search mat karo mera profile open karo","INSTAGRAM_PROFILE","own");
            checkBrain(b14,"shorts dislike","SCREEN_ACTION","shorts_dislike");
        }
        {
            boolean m1 = CommandParser.isAnnoyingText("tum pagal ho");
            boolean m2 = !CommandParser.isAnnoyingText("gana chalao");
            boolean m3 = ShriAccessibilityService.isDislikeLabel("dislike")
                    && !ShriAccessibilityService.isDislikeLabel("disliked")
                    && ShriAccessibilityService.isUndislikeLabel("disliked");
            if (m1 && m2 && m3) { pass++;
                System.out.println("PASS  v7.14 mood gussa sirf pareshan par + dislike label");
            } else { fail++;
                System.out.println("FAIL  v7.14 mood/dislike " + m1 + m2 + m3); }
        }

        {
            boolean l1 = CommandParser.locationLabel("Baragaon","Varanasi","Uttar Pradesh",50).equals("Baragaon");
            boolean l2 = CommandParser.locationLabel("Baragaon","Varanasi","Uttar Pradesh",2000).equals("Uttar Pradesh");
            boolean l3 = CommandParser.locationLabel("Baragaon","Varanasi","Uttar Pradesh",0).equals("Uttar Pradesh");
            if (l1 && l2 && l3) { pass++;
                System.out.println("PASS  v7.14 location exact na ho to state");
            } else { fail++;
                System.out.println("FAIL  v7.14 location " + l1 + l2 + l3); }
        }

        {
            java.util.Set<String> nu = new java.util.HashSet<>();
            boolean clean = true;
            for (int i = 0; i < 6; i++) {
                String s = CommandParser.notUnderstood();
                nu.add(s);
                if (!s.contains("samajh nahi aaya")
                        || s.contains("YouTube kholo")
                        || s.contains("gana")) clean = false;
            }
            if (nu.size() == 6 && clean) { pass++;
                System.out.println("PASS  v7.14 samajh na aaye seedha alag jawab, sujhaav nahi");
            } else { fail++;
                System.out.println("FAIL  v7.14 notUnderstood " + nu.size() + clean); }
        }

        check("chat clear karo","CHAT_CLEAR",null);
        check("chat saaf karo","CHAT_CLEAR",null);
        check("meri chat clear kar do","CHAT_CLEAR",null);

        // v7.15 screenshot: note / reel story / schedule
        check("note me emoji lagao","INSTAGRAM_NOTE",null);
        check("instagram note me \u2764\uFE0F lagao","INSTAGRAM_NOTE","\u2764");
        check("meri reel story par lagao","REEL_TO_STORY",null);
        // v7.48 screenshot: compound profile+reel+story sirf
        // profile kholkar "ho gaya" nahi bolega.
        check("instagram open karo aur meri profile par ki 1 reel story par lagao","REEL_TO_STORY",null);
        check("meri profile ki pehli reel story par lagao","REEL_TO_STORY",null);
        check("stry lagao","REEL_TO_STORY",null);
        check("reel story me dalo","REEL_TO_STORY",null);
        check("5 minute baad inko aisa message bhejna","SCHEDULE","300");
        check("5 minute baad papa ko hi message bhejna","SCHEDULE","papa");
        check("1 ghante baad gana chalana","SCHEDULE","3600");
        check("1 hafte baad papa ko call karna","SCHEDULE","604800");
        check("1 mahine baad modi ko follow karna","SCHEDULE","2592000");
        check("kal subah 9 baje gana chalana","SCHEDULE","gana");
        check("papa ko hi message bhejna 5 minute baad","SCHEDULE","300");
        // schedule galat jagah na lage
        check("5 minute baad yaad dilao dawai","REMINDER",null);

        // v7.16 Hey Max video wale exact kaam
        check("instagram me modiji search karo","INSTAGRAM_PROFILE","modi");
        check("instagram par modiji ko search karke follow karo","INSTAGRAM_PROFILE","modi");
        check("whatsapp kholo bank of india ko hi bhejo","WHATSAPP_MESSAGE","bank of india");
        check("bank of india ko hi message bhejo","WHATSAPP_MESSAGE","bank of india");
        if ("narendramodi".equals(CommandParser.usernameFor("modiji"))
                && "narendra modi".equals(CommandParser.searchNameFor("modiji"))) {
            pass++; System.out.println("PASS  modiji -> narendramodi");
        } else { fail++; System.out.println("FAIL  modiji username/search"); }

        // v7.17 video editor / SSML / call robot wale kaam
        check("video editor kholo","VIDEO_EDIT","open");
        check("capcut kholo","VIDEO_EDIT","capcut");
        check("capcut kholo aur glitch effect lagao","VIDEO_EDIT","effect:glitch");
        check("glitch effect lagao","VIDEO_EDIT","effect:glitch");
        check("effect lagao","VIDEO_EDIT","effect:effects");
        check("1080p export setting chuno","VIDEO_EDIT","exportset:1080p");
        check("720p me export karo","VIDEO_EDIT","export:720p");
        check("video export karo 360p me","VIDEO_EDIT","export:360p");
        check("kinemaster me blur effect lagao aur 720p export karo","VIDEO_EDIT","effect:blur");
        check("वीडियो एडिटर खोलो","VIDEO_EDIT","open");
        check("ग्लिच इफेक्ट लगाओ","VIDEO_EDIT","effect:glitch");
        check("ssml on karo","SSML_TOGGLE","on");
        check("ssml band karo","SSML_TOGGLE","off");
        check("एसएसएमएल ऑन करो","SSML_TOGGLE","on");
        // search/sawal editor me na fase
        check("video editing search karo","WEB_SEARCH",null);
        check("glitch effect mat lagao","CHAT",null);
        // SSML shudh logic
        if (Ssml.wrapCartesia("Ho gaya Boss. Kaisi lagi?")
                .contains("<break")
                && Ssml.stripTags("<speed ratio=\"0.98\"/>Namaste")
                        .equals("Namaste")
                && Ssml.pitchDelta("Kaisi lagi?") > 0
                && Ssml.pauseMs("Ho gaya Boss.") >= 300) {
            pass++; System.out.println("PASS  ssml wrap/strip/prosody");
        } else { fail++; System.out.println("FAIL  ssml logic"); }

        // v7.18 "ab isme ye karo" context: khuli screen me hi
        {
            ConversationBrain cb = new ConversationBrain();
            checkBrain(cb, "instagram kholo", "OPEN_APP", "instagram");
            checkBrain(cb, "ab isme follow kar do", "SCREEN_AGENT", "follow");
            checkBrain(cb, "isme ye like kar do", "SCREEN_ACTION", "like");
            checkBrain(cb, "ab isme note lagao", "SCREEN_AGENT", "note");
        }



        // v7.21 screenshot: "reel play karo aur like karo" EK kaam
        checkExact("reel play karo aur like karo","SCREEN_ACTION","reel_like","instagram");
        checkExact("reel chalao aur like karo","SCREEN_ACTION","reel_like","instagram");
        checkExact("reel kholo aur like kar do","SCREEN_ACTION","reel_like","instagram");
        checkExact("reel play karo phir like karo","SCREEN_ACTION","reel_like","instagram");
        check("modi ki reel chalao aur like karo","SCREEN_ACTION","reel_like|instagram|modi");
        checkExact("shorts chalao aur like karo","SCREEN_ACTION","shorts_like","youtube");
        checkExact("shorts kholo aur dislike karo","SCREEN_ACTION","shorts_dislike","youtube");
        checkExact("post kholo aur save karo","SCREEN_ACTION","post_save","");
        checkExact("reel ko like karna hai","SCREEN_ACTION","reel_like","instagram");
        check("reel band karo","STOP_CONTEXT",null);
        check("video roko","STOP_CONTEXT",null);
        check("mood kaisa hai","HOW_ARE_YOU",null);
        check("sikka uchhalo","COIN",null);
        check("paasa phenko","DICE",null);
        check("15 ka table sunao","CALC_RESULT","15, 30");
        check("notification dikhao","NOTIFICATION_PANEL",null);
        check("call record karo","CHAT",null);
        check("ram kitni hai","STORAGE",null);
        // Ek kaam ya do kaam — splitter ka faisla
        String[][] singleCases = {
            {"reel play karo aur like karo","1"},
            {"reel chalao phir like karo","1"},
            {"instagram kholo aur reel like karo","1"},
            {"modi ki reel chalao aur like karo","1"},
            {"shorts chalao aur like karo","1"},
            {"post kholo aur save karo","1"},
            {"reel kholo aur comment karo nice","1"},
            {"reel like karo aur share karo","0"},
            {"like karo aur share karo","0"},
            {"torch chalao aur gana chalao","0"},
            {"reel kholo aur torch chalao","0"},
            {"youtube kholo aur torch chalao","0"},
        };
        for (String[] c : singleCases) {
            boolean got = CommandParser.isSingleScreenJob(c[0]);
            if (got == c[1].equals("1")) { pass++;
                System.out.println("PASS  single "+c[0]+" -> "+got); }
            else { fail++;
                System.out.println("FAIL  single "+c[0]+" -> "+got); }
        }
        // Naam x kaam: har naam par wahi kaam (A-to-Z)
        String[] v721names = {"modi","rahul","priya","arjun","sneha",
            "rohit","kavita","aman","neha","vikas","pooja","karan",
            "anjali","suraj","deepak","rani","mohan","seema","raj",
            "geeta"};
        for (String n : v721names) {
            check(n+" ki reel chalao aur like karo","SCREEN_ACTION",
                    "reel_like|instagram|"+n);
            check(n+" ki reel kholo","SCREEN_ACTION",
                    "reel_open|instagram|"+n);
            check(n+" ki post save karo","SCREEN_ACTION",
                    "post_save||"+n);
            check(n+" ko follow karo","INSTAGRAM_PROFILE",n);
        }
        // App kholo har tarike se
        String[][] v721apps = {
            {"youtube","com.google.android.youtube"},
            {"whatsapp","com.whatsapp"},
            {"instagram","com.instagram.android"},
            {"telegram","org.telegram.messenger"},
            {"chrome","com.android.chrome"},
        };
        for (String[] ap : v721apps) {
            check(ap[0]+" kholo","OPEN_APP",ap[1]);
            check("open "+ap[0],"OPEN_APP",null);
            check(ap[0]+" open karo","OPEN_APP",null);
            check(ap[0]+" chalao","OPEN_APP",null);
        }


        // v7.21 raat-bhar round: naye jumle
        check("share kar do papa ko","SCREEN_ACTION","share||papa");
        check("birthday wish bhejo rahul ko","WHATSAPP_MESSAGE","rahul|birthday wish|compose");
        check("sorry wala message bhejo papa ko","WHATSAPP_MESSAGE","papa|sorry|compose");
        check("thank you bol do papa ko","WHATSAPP_MESSAGE","papa|thank you|compose");
        check("call reject karo","END_CALL",null);
        check("date batao","DATE",null);
        check("owner ki id do","OWNER_ID","sumyadav477");
        check("apna whatsapp number do","OWNER_CONTACT",null);
        check("earbuds connect karo","SETTINGS_SHORTCUT","bluetooth");
        check("zor se bolo","VOICE_PANEL",null);
        check("so jao","GOOD_NIGHT",null);
        check("रील चलाओ और लाइक करो","SCREEN_ACTION","reel_like");
        check("शॉर्ट्स चलाओ और लाइक करो","SCREEN_ACTION","shorts_like");


        // v7.22 reply-context: quote + aadha command
        String[][] replyCases = {
            {"reel play karo","aur like karo","reel play karo aur like karo"},
            {"Modi ka instagram","usko follow kar do","modi ko follow kar do"},
            {"instagram par modi ko","follow kar do","instagram par modi ko follow kar do"},
            {"modi ki reel","like kar do","modi ki reel like kar do"},
            {"Kaun sa gana sunna hai?","kesariya","kesariya gana chalao"},
            {"papa ko message","hi bhej do","papa ko message hi bhej do"},
            {"torch chalao","youtube kholo","youtube kholo"},
        };
        for (String[] c : replyCases) {
            String got = ReplyContext.combine(c[0], c[1]);
            if (got.equals(c[2])) { pass++;
                System.out.println("PASS  reply "+c[0]+" + "+c[1]+" -> "+got); }
            else { fail++;
                System.out.println("FAIL  reply "+c[0]+" + "+c[1]+" -> "+got+" (expected "+c[2]+")"); }
        }
        // Aadha command, phir baaki (bina quote)
        ConversationBrain rb22 = new ConversationBrain();
        checkBrain(rb22,"instagram par modi ko","UNKNOWN",null);
        checkBrain(rb22,"follow kar do","INSTAGRAM_PROFILE","modi");
        // Quote brain se
        ConversationBrain qb = new ConversationBrain();
        qb.setReplyQuote("reel play karo", true);
        String combined = qb.combineReply("aur like karo");
        if (combined.equals("reel play karo aur like karo")
                && qb.contextSummary().contains("reel play karo")) { pass++;
            System.out.println("PASS  quote-brain -> "+combined); }
        else { fail++; System.out.println("FAIL  quote-brain -> "+combined); }
        // "ha" par gana (screenshot fix)
        ConversationBrain hb = new ConversationBrain();
        checkBrain(hb,"bore ho raha hai","CHAT","gana");
        checkBrain(hb,"ha","YOUTUBE_SEARCH","laga rahi hoon");
        ConversationBrain hb2 = new ConversationBrain();
        checkBrain(hb2,"mood kharab hai","CHAT","gana");
        checkBrain(hb2,"ha","YOUTUBE_SEARCH","laga rahi hoon");
        // Screen-agent safety/verify (OpenPhoneUse tareeka, apna code)
        Object[][] riskCases = {
            {"like", ScreenAgentBrain.SAFE},
            {"pay now", ScreenAgentBrain.ASK},
            {"delete", ScreenAgentBrain.ASK},
            {"send", ScreenAgentBrain.ASK},
            {"password", ScreenAgentBrain.BLOCK},
            {"otp", ScreenAgentBrain.BLOCK},
        };
        for (Object[] c : riskCases) {
            int got = ScreenAgentBrain.risk((String) c[0], "ye karo");
            if (got == (Integer) c[1]) { pass++;
                System.out.println("PASS  risk "+c[0]+" -> "+got); }
            else { fail++;
                System.out.println("FAIL  risk "+c[0]+" -> "+got); }
        }
        java.util.List<String> els = java.util.Arrays.asList(
                "1. [tap] subscribed", "2. [tap] following");
        if (ScreenAgentBrain.verifyDone("channel subscribe karo", els)
                && ScreenAgentBrain.verifyDone("modi ko follow karo", els)
                && !ScreenAgentBrain.verifyDone("reel like karo", els)) { pass++;
            System.out.println("PASS  verifyDone"); }
        else { fail++; System.out.println("FAIL  verifyDone"); }
        if (ScreenAgentBrain.cleanStep("soch raha\nTAP 3").equals("TAP 3")
                && ScreenAgentBrain.stuck(java.util.Arrays.asList("a","a","a"))) { pass++;
            System.out.println("PASS  cleanStep/stuck"); }
        else { fail++; System.out.println("FAIL  cleanStep/stuck"); }

        // v7.28 screenshot fix
        check("owner ki id bhejo","OWNER_ID","sumyadav477");
        check("sumit yadav ki id do","OWNER_ID","sumyadav477");
        check("profile","INSTAGRAM_PROFILE","__own__");
        check("\u0907\u0938\u092e\u0947\u0902 \u092e\u094b\u0926\u0940 \u091c\u0940 \u0930\u094b\u0939\u093f\u0923\u0940","INSTAGRAM_PROFILE","modi");
        check("isme modi ji rohini","INSTAGRAM_PROFILE","modi");
        check("\u092c\u0940\u091c\u0947\u092a\u0940 \u0915\u0947 \u0906\u0908\u0921\u0940 \u0916\u0930\u094d\u091a \u0915\u0930","INSTAGRAM_PROFILE","bjp");
        check("bjp ke id kharch kar","INSTAGRAM_PROFILE","bjp");
        {
            ConversationBrain ob = new ConversationBrain();
            checkBrain(ob,"profile","INSTAGRAM_PROFILE","__own__");
            checkBrain(ob,"id do","OWNER_ID","sumyadav477");
            checkBrain(ob,"id haihi nhai to baat kisse karu id bhejo","OWNER_ID","sumyadav477");
            ConversationBrain ib = new ConversationBrain();
            checkBrain(ib,"instagram open karo","OPEN_APP","instagram");
            checkBrain(ib,"\u0907\u0938\u092e\u0947\u0902 \u092e\u094b\u0926\u0940 \u091c\u0940 \u0930\u094b\u0939\u093f\u0923\u0940","INSTAGRAM_PROFILE","modi");
        }

        // v7.30 sunna + screen decision
        if (VoiceRoute.decide("gemini", true, true, true, true)
                        .equals(VoiceRoute.GEMINI)
                && VoiceRoute.decide("gemini", true, true, true, false)
                        .equals(VoiceRoute.GOOGLE)
                && VoiceRoute.decide("gemini", false, true, true, true)
                        .equals(VoiceRoute.VOSK)) { pass++;
            System.out.println("PASS  voice route gemini>google>vosk"); }
        else { fail++; System.out.println("FAIL  voice route"); }
        if (ScreenAgentBrain.cleanStep("**TAP 12**").equals("TAP 12")
                && ScreenAgentBrain.risk("pay now", "pay karo")
                        == ScreenAgentBrain.ASK
                && ScreenAgentBrain.typeRisk("otp 1234", "likho")
                        == ScreenAgentBrain.BLOCK
                && ScreenAgentBrain.verifyDone("modi ko follow karo",
                        java.util.Arrays.asList(
                                "1. [tap @50,40] following"))) { pass++;
            System.out.println("PASS  screen decision safety/verify"); }
        else { fail++; System.out.println("FAIL  screen decision"); }
        check("instagram me modi ji search karo","INSTAGRAM_PROFILE","modi");
        check("reel scroll karte raho","LONG_SCROLL",null);

        // v7.33: Hey + koi bhi naam, voice/type dono
        checkWake("hey shriya","");
        checkWake("hey shriya youtube kholo","youtube kholo");
        checkWake("hey max facebook a1mau ke reel ko like karo","facebook a1mau ke reel ko like karo");
        checkWake("hey priya sharma torch chalao","torch chalao");
        checkWake("hey youtube kholo","youtube kholo");
        checkWake("hey modi ki reel like karo","modi ki reel like karo");
        checkWake("heymax","");
        checkWake("heyshriya youtube kholo","youtube kholo");
        checkWake("\u0939\u0947 \u0936\u094d\u0930\u093f\u092f\u093e \u092f\u0942\u091f\u094d\u092f\u0942\u092c \u0916\u094b\u0932\u094b","\u092f\u0942\u091f\u094d\u092f\u0942\u092c \u0916\u094b\u0932\u094b");
        checkWake("\u0939\u0948 \u0936\u094d\u0930\u093f\u092f\u093e \u092f\u0942\u091f\u094d\u092f\u0942\u092c \u0916\u094b\u0932\u094b","\u092f\u0942\u091f\u094d\u092f\u0942\u092c \u0916\u094b\u0932\u094b");
        checkWake("\u0939\u0948 \u0915\u094b\u0908 \u0918\u0930 \u092a\u0930 \u0939\u0948",null);
        // v7.35: Hey ke aage koi bhi naam (do-shabd bhi), on ho
        checkWake("hey baby doll","");
        checkWake("hey baby doll youtube kholo","youtube kholo");
        checkWake("hey priya sharma","");
        checkWake("hai shriya youtube kholo","youtube kholo");
        checkWake("hai koi ghar par hai",null);
        checkWake("\u090f \u0936\u094d\u0930\u093f\u092f\u093e \u092f\u0942\u091f\u094d\u092f\u0942\u092c \u0916\u094b\u0932\u094b","\u092f\u0942\u091f\u094d\u092f\u0942\u092c \u0916\u094b\u0932\u094b");
        check("hey baby doll youtube kholo","OPEN_APP","com.google.android.youtube");
        check("hey baby doll","GREETING",null);
        check("hey shriya youtube kholo","OPEN_APP","com.google.android.youtube");
        check("hey max torch chalao","TORCH","on");
        check("hey priya sharma facebook a1mau ke reel ko like karo","SCREEN_ACTION","reel_like|facebook|a1mau");
        check("hey youtube kholo","OPEN_APP","com.google.android.youtube");
        check("youtube kholo hey shriya","OPEN_APP","com.google.android.youtube");
        check("\u0939\u0947 \u0936\u094d\u0930\u093f\u092f\u093e \u092f\u0942\u091f\u094d\u092f\u0942\u092c \u0916\u094b\u0932\u094b","OPEN_APP","com.google.android.youtube");
        // Screenshot exact: type aur voice ek hi matlab
        checkExact("open. Facebook aur a1mau ke reel ko like karo","SCREEN_ACTION","reel_like","facebook");
        check("hey shriya open facebook aur a1mau ke reel ko like karo","SCREEN_ACTION","reel_like|facebook|a1mau");
        check("facebook par a1mau ki reel like karo","SCREEN_ACTION","reel_like|facebook|a1mau");
        check("facebook me a1mau ke reels like kar do","SCREEN_ACTION","reel_like|facebook|a1mau");

        // v7.34: Accessibility ON ho to permission mangna band
        if (ConversationBrain.isAccessibilityAsk(
                        "\u092c\u0949\u0938, \u092a\u0939\u0932\u0947 \u090f\u0915\u094d\u0938\u0947\u0938\u093f\u092c\u093f\u0932\u093f\u091f\u0940 \u092a\u0930\u092e\u093f\u0936\u0928 \u0911\u0928 \u0915\u0930 \u0926\u0940\u091c\u093f\u090f\u0964")
                && ConversationBrain.isAccessibilityAsk(
                        "Boss, pehle Accessibility permission ON kar dijiye")
                && ConversationBrain.isAccessibilityAsk(
                        "Boss, screen ke liye Accessibility ON karein")
                && !ConversationBrain.isAccessibilityAsk(
                        "Accessibility ON hai Boss")
                && !ConversationBrain.isAccessibilityAsk(
                        "Ho gaya Boss")) { pass++;
            System.out.println("PASS  accessibility ask guard"); }
        else { fail++; System.out.println("FAIL  accessibility ask guard"); }


        // v7.38: lambi yaad — khud fact, purani khoj, sawal/OTP save nahi
        {
            long now738 = 1700000000000L;
            String mem = "";
            mem = LongMemory.merge(mem, "mera naam Sumit hai", now738);
            mem = LongMemory.merge(mem, "mujhe purane gaane bahut pasand hai", now738);
            mem = LongMemory.merge(mem, "main Baragaon me rehta hoon", now738);
            mem = LongMemory.merge(mem, "mera birthday 5 May hai", now738);
            mem = LongMemory.merge(mem, "kal mujhe Delhi jana hai", now738);
            mem = LongMemory.merge(mem, "mera naam kya hai", now738);
            mem = LongMemory.merge(mem, "yaad rakho mera otp 123456 hai", now738);
            String facts = LongMemory.factsText(mem);
            boolean okFacts = facts.contains("sumit") && facts.contains("gaane")
                    && facts.contains("baragaon") && facts.contains("5 may")
                    && facts.contains("delhi") && !facts.contains("123456")
                    && LongMemory.factCount(mem) == 5;
            // naam badla to purana hata, naya raha
            String mem2 = LongMemory.merge(mem, "mera naam Rahul hai", now738 + 1000);
            boolean okUpdate = LongMemory.factsText(mem2).contains("rahul")
                    && !LongMemory.factsText(mem2).contains("sumit");
            // kai din purani chat khojkar mili
            java.util.List<String[]> hist = new java.util.ArrayList<>();
            hist.add(new String[]{"u", "mujhe kesariya gana bahut pasand hai",
                    String.valueOf(now738 - 5L * 86400000L)});
            hist.add(new String[]{"a", "Theek hai Boss", String.valueOf(now738 - 5L * 86400000L)});
            hist.add(new String[]{"u", "youtube kholo", String.valueOf(now738)});
            String ctx = LongMemory.contextFor(mem, hist,
                    "mera pasandeeda gana kaun sa hai kesariya", now738);
            boolean okSearch = ctx.contains("kesariya") && ctx.contains("5 din pehle")
                    && ctx.contains("yaad rakhi baatein");
            boolean okVoice = Ssml.pitchDelta("kaisi ho?") > 0
                    && Ssml.rateDelta("wah!") > 0 && Ssml.rateDelta("kaisi ho?") < 0
                    && Ssml.pauseMs("theek hai.") >= 300;
            if (okFacts && okUpdate && okSearch && okVoice) { pass++;
                System.out.println("PASS  v7.38 lambi yaad + natural voice"); }
            else { fail++; System.out.println("FAIL  v7.38 memory facts=" + okFacts
                    + " update=" + okUpdate + " search=" + okSearch
                    + " voice=" + okVoice + " ctx=" + ctx); }
        }

        // v7.39 robot/call toggle/sunna/photo-screen/haal sirf poochhne par
        {
            boolean okPhoto = CommandParser.parse("photo dekho").action.equals("PHOTO_SEE")
                    && CommandParser.parse("photo me kya hai").action.equals("PHOTO_SEE")
                    && CommandParser.parse("tasveer dekho").action.equals("PHOTO_SEE")
                    && CommandParser.parse("screen dekho").action.equals("SCREEN_READ");
            boolean okHaal = CommandParser.parse("subah ka haal batao").action.equals("DAILY_BRIEFING")
                    && CommandParser.parse("aaj ka haal batao").action.equals("DAILY_BRIEFING");
            // halki awaaz + ek tez click: RMS gain se awaaz upar aaye
            byte[] pcm = new byte[16000 * 2];
            for (int i = 0; i < 16000; i++) {
                int v = (i > 4000 && i < 12000)
                        ? (int) (Math.sin(i * 0.3) * 500) : 0;
                if (i == 2000) v = 30000; // click
                pcm[i*2] = (byte) (v & 0xff);
                pcm[i*2+1] = (byte) ((v >> 8) & 0xff);
            }
            byte[] out = VoiceFix.normalizePcm(pcm);
            int peak = 0; long sumSq = 0; int cnt = 0;
            for (int i = 0; i + 1 < out.length; i += 2) {
                int v = (out[i] & 0xff) | (out[i+1] << 8);
                if (v > 32767) v -= 65536;
                peak = Math.max(peak, Math.abs(v));
                if (Math.abs(v) > 1000) { sumSq += (long) v * v; cnt++; }
            }
            double rmsOut = cnt == 0 ? 0 : Math.sqrt((double) sumSq / cnt);
            boolean okAudio = out.length < pcm.length && rmsOut > 2500
                    && peak <= 32767;
            // koi ID hardcode nahi — user har baar alag ID test karta hai
            boolean okBias = VoiceFix.BIAS_WORDS.length >= 30
                    && !java.util.Arrays.asList(VoiceFix.BIAS_WORDS)
                            .contains("a1mau");
            boolean okPrompt = VisionBrain.promptFor(true, "")
                    .contains("screen") && VisionBrain.promptFor(false, "")
                    .contains("photo");
            if (okPhoto && okHaal && okAudio && okBias && okPrompt) { pass++;
                System.out.println("PASS  v7.39 photo/screen + haal + sunna"); }
            else { fail++; System.out.println("FAIL  v7.39 photo=" + okPhoto
                    + " haal=" + okHaal + " audio=" + okAudio
                    + " rms=" + rmsOut + " bias=" + okBias
                    + " prompt=" + okPrompt); }
        }

        // v7.41 status/story + compound profile
        check("status lagao good morning","STATUS_POST","good morning");
        check("whatsapp par status lagao","STATUS_POST","whatsapp");
        check("status me jai shree ram likhkar lagao","STATUS_POST","jai shree ram");
        check("good morning status par lagao","STATUS_POST","good morning");
        check("instagram story lagao hello doston","STATUS_POST","hello doston");
        check("meri photo status par lagao","STATUS_POST","photo");
        check("instagram kholo aur modi ki profile search karke follow karo","INSTAGRAM_PROFILE","follow");
        check("modi ki profile kholo aur video like karo","SCREEN_ACTION","like");
        check("screen par updates dabao","CLICK_TEXT","updates");

        // v7.45 TinyASR Devanagari command samjhe
        check("इंस्टाग्राम खोलो","OPEN_APP","com.instagram.android");
        check("इंस्टाग्राम खोलो और रील लाइक करो","SCREEN_ACTION","like");
        check("यूट्यूब खोलो","OPEN_APP","com.google.android.youtube");
        check("व्हाट्सएप पर स्टेटस लगाओ","STATUS_POST","whatsapp");
        check("स्क्रीन देखो","SCREEN_READ",null);
        if (VoiceFix.correct("इंस्टाग्राम खोलो और रील लाइक करो")
                .contains("instagram")
                && VoiceFix.correct("इंस्टाग्राम खोलो और रील लाइक करो")
                .contains("like")) { pass++;
            System.out.println("PASS  [tiny] Devanagari sudhaar"); }
        else { fail++; System.out.println("FAIL  [tiny] Devanagari sudhaar"); }

        // v7.45 video trim + memory pin/vaada
        checkExact("video 5 se 20 second kaato","VIDEO_TRIM","5","20");
        checkExact("video trim karo 10 second tak","VIDEO_TRIM","0","10");
        check("photo se video banao","VIDEO_EDIT_INFO",null);
        {
            String mem = LongMemory.merge("", "mera naam Sumit hai", 1000);
            mem = LongMemory.merge(mem, "mujhe kal video banana hai", 2000);
            mem = LongMemory.setPinned(mem, "naam", true);
            boolean okMem = LongMemory.factsText(mem).contains("Sumit")
                    && LongMemory.entries(mem).size() >= 2
                    && LongMemory.contextFor(mem, null, "mera naam kya hai", 3000)
                            .contains("Sumit")
                    && LongMemory.factCount(
                            LongMemory.removeFact(mem, "naam"))
                            == LongMemory.factCount(mem) - 1;
            if (okMem) { pass++;
                System.out.println("PASS  [memory] vaada+pin+delete"); }
            else { fail++; System.out.println("FAIL  [memory] " + mem); }
        }

        // v7.50 screenshot commands
        check("यूट्यूब open karo aur उसमें कोई सा भी सॉन्ग प्ले karo","SONG_AUTO",null);
        check("trending song lagao","SONG_AUTO","trending");
        check("ट्रेंडिंग सॉन्ग प्ले करो","SONG_AUTO","trending");
        check("training song lagao","SONG_AUTO","trending");
        check("डीजी लॉकर open karo aur उसमें dekho मेरी कौन-कौन सी idज़ हैं","APP_AGENT","digilocker");
        check("ऐप open karo डिजीलॉकर aur उसमें dekho कौन-कौन से मेरे डॉक्यूमेंट हैं","APP_AGENT","digilocker");
        check("DigiLocker open karo aur dekho mere kaun kaun se document hain","APP_AGENT","digilocker");
        check("digilocker kholo","OPEN_APP","com.digilocker.android");
        check("CapCut open karo aur video trim karo","VIDEO_EDIT","capcut");
        check("instagram par reel play karo","SCREEN_ACTION","reel_open");
        check("reel lagao","SCREEN_ACTION","reel_open");
        check("reel play","SCREEN_ACTION","reel_open");
        checkWake("hey shri","");
        checkWake("हे श्री","");
        checkWake("suno shri youtube kholo","youtube kholo");
        {
            ConversationBrain b50 = new ConversationBrain();
            checkBrain(b50,"youtube par kesariya search karo","YOUTUBE_SEARCH","kesariya");
            checkBrain(b50,"youtube par search nahi karna hai","CHAT","search nahi karungi");
            checkBrain(b50,"ऐप open karo डिजीलॉकर aur document batao","APP_AGENT","digilocker");
            checkBrain(b50,"bahut achha hai","CHAT","Boss");
            checkBrain(b50,"trending song lagao","YOUTUBE_SEARCH","trending hindi songs");
        }

        check("InShot app me koi bhi project kholo 2-4 second par cut lagao filter lagao","VIDEO_EDIT","inshot");
        check("इंसर्ट app me project kholo cut lagao filter lagao","VIDEO_EDIT","inshot");
        check("कैपकट me project kholo cut lagao filter lagao","VIDEO_EDIT","capcut");

        System.out.println("\nRESULT: "+pass+" passed, "+fail+" failed");
        if(fail>0) System.exit(1);
    }
}
