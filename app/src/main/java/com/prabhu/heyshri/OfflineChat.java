package com.prabhu.heyshri;

/**
 * Aam baat ke offline jawab (v7.12): har baar alag, bina net,
 * bina dimag-limit kharch kiye. Seed badalta rahe to wahi
 * jumla baar-baar nahi aayega. Joke/shayari apne likhe hue.
 */
final class OfflineChat {
    private OfflineChat() {}

    private static String pick(String[] pool, int seed) {
        return pool[Math.floorMod(seed, pool.length)];
    }

    static String reply(String action, int seed, String name) {
        String n = (name == null || name.isEmpty()) ? "Siri" : name;
        switch (action == null ? "" : action) {
            case "GREETING": return pick(new String[]{
                "Namaste Boss! Boliye, kya kaam karun?",
                "Hello Boss! Main taiyaar hoon, boliye.",
                "Namaste Boss, aaj kya karna hai?",
                "Ji Boss, sun rahi hoon. Boliye.",
                "Hey Boss! Kya haal hai, kya karun?",
                "Namaste! Ek command boliye, turant karti hoon.",
                "Ji Boss, haazir hoon. Kya chahiye?",
                "Hello Boss! Gana, call, message — jo bolo."}, seed);
            case "HOW_ARE_YOU": return pick(new String[]{
                "Main bilkul badhiya hoon Boss! Aap bataiye, kya karun?",
                "Ekdam mast hoon Boss, aap kaise ho?",
                "Badhiya hoon Boss, aapki seva ke liye taiyaar.",
                "Main theek hoon Boss. Aap sunao, din kaisa gaya?",
                "Full charge hoon Boss! Boliye kya kaam hai?",
                "Bahut achhi hoon Boss, aap batao kya haal hai?"}, seed);
            case "IDENTITY": return pick(new String[]{
                "Main " + n + " hoon Boss, aapki free Hindi voice assistant. Koi payment, koi plan nahi.",
                "Main " + n + " hoon Boss — bolne par app kholna, gana, call, message sab karti hoon, bilkul free.",
                "Boss, main " + n + " hoon, aapki apni assistant. Hey " + n + " bolo, main haazir."}, seed);
            case "GOOD_MORNING": return pick(new String[]{
                "Good morning Boss! Din achha jaye, boliye kya karun?",
                "Suprabhat Boss! Chai ho gayi? Kya kaam karun?",
                "Good morning Boss! Aaj ka pehla kaam boliye.",
                "Subah ho gayi Boss, main taiyaar hoon."}, seed);
            case "GOOD_NIGHT": return pick(new String[]{
                "Good night Boss, aaram se soiye. Kal milte hain.",
                "Shubh raatri Boss! Hey " + n + " bolte hi aa jaungi.",
                "Good night Boss, achhi neend aaye aapko.",
                "So jaiye Boss, main yahi hoon kal ke liye."}, seed);
            case "THANKS": return pick(new String[]{
                "Welcome Boss! Aur kuch?",
                "Koi baat nahi Boss, ye to mera kaam hai.",
                "Shukriya Boss! Aur koi kaam boliye.",
                "Hamesha haazir hoon Boss.",
                "Welcome Boss, khushi hui madad karke."}, seed);
            case "JOKE": return pick(new String[]{
                "Boss, teacher ne pucha: sabse tez kya hota hai? Student bola: bijli ka bill, aata hai to hosh uda deta hai!",
                "Boss, phone ne charger se kaha: tum bina main adhoora hoon. Charger bola: aur main bina plug ke bekaar!",
                "Boss, alarm clock sabse wafadar dost hai — roz subah bina miss kiye jagata hai, chahe aap gussa hi kyun na ho!",
                "Boss, doctor ne kaha roz subah khali pet paani piyo. Patient bola: doctor sahab, pet khali ho tab tak subah ho hi jaati hai!",
                "Boss, ek aadmi ne bank me kaha: mera balance batao. Clerk bola: aapka balance dekh kar mujhe khud hasi aa gayi!",
                "Boss, bijli gayi to sabne kaha andhera ho gaya. Ek bola: nahi, ye to muft ki candle-light dinner hai!",
                "Boss, student ne copy me likha: sawal mushkil tha isliye jawab bhi mushkil rakha hai!",
                "Boss, mobile ne kaha: main smart hoon. Insaan bola: isliye to main tumhe chalata hoon, tum mujhe nahi!",
                "Boss, baarish me chhata khola to hawa ne kaha: aaj main bhi saath chalungi, chhata ulta kar diya!",
                "Boss, ek machhli ne dusri se kaha: aaj paani bahut thanda hai. Dusri boli: to garam paani me nahane chalein kya!",
                "Boss, train late thi, yaatri bola: ghadi galat hai. Guard bola: ghadi sahi hai, train hi aaram se aa rahi hai!",
                "Boss, ammi ne kaha sabzi le aao. Beta bola: sabzi wale ko ghar bula loon, wo khud chun dega!",
                "Boss, computer ne kaha: main thak gaya. User bola: tum to machine ho. Computer bola: isliye to hang ho gaya!",
                "Boss, ek cheenti haathi ke kaan me boli: aaj main bahut khush hoon. Haathi bola: dheere bolo, gudgudi hoti hai!",
                "Boss, papa ne kaha padho, bade aadmi banoge. Beta bola: bade aadmi to padhai chhod kar bhi bante dekhe hain!",
                "Boss, wifi band hua to ghar wale ek dusre ko dekhne lage — saalo baad pehli baar aamna-saamna hua!",
                "Boss, dukaan par likha tha: udhaar band hai. Graahak bola: to kal aaun? Dukaandaar bola: kal bhi yahi likha milega!",
                "Boss, ek murgi ne ande se kaha: jaldi bahar aa, duniya dekh. Anda bola: andar hi theek hoon, bahar omelette banta hai!",
                "Boss, net slow tha, video ruk-ruk kar chala. Dost bola: ye buffering nahi, suspense hai!",
                "Boss, ghadi ne kaha: main samay batati hoon. Mobile bola: aur main samay barbaad bhi kar deta hoon!"}, seed);
            case "SHAYARI": return pick(new String[]{
                "Mehnat ki raah par chalne wale kabhi haarte nahi, manzil unhi ko milti hai jo rukte nahi.",
                "Chhoti si muskurahat se din ban jata hai, dil se kiya kaam hamesha rang lata hai.",
                "Hausla rakh kar chalo to raaste khud bante hain, andhere me bhi diye apne aap jalte hain.",
                "Waqt sikha deta hai jeene ka saleeka, gir kar uthne wala hi hota hai naseeb wala.",
                "Dhoop me tap kar hi sona chamakta hai, mushkil me pad kar hi insaan banta hai.",
                "Umeed ka diya kabhi bujhna mat dena, raat kitni bhi lambi ho, subah zaroor aati hai.",
                "Sach ki raah thodi kathin hoti hai, par manzil wahi sabse haseen hoti hai.",
                "Khud par bharosa ho to pahaad bhi jhuk jata hai, kismat bhi usi ka saath deti hai jo chalta hai.",
                "Baarish ki boondon se seekho girna bhi kala hai, mitti se milkar hi khushboo banti hai.",
                "Dard ko chhupa kar muskurana seekh liya, humne zindagi ko jeena seekh liya.",
                "Chand ko dekh kar ye khayal aaya, door hokar bhi koi kitna roshan hota hai.",
                "Rishton me mithaas shabdon se aati hai, dil se boli baat dil tak jaati hai."}, seed);
            default: return null;
        }
    }
}
