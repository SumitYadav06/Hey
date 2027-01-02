package com.prabhu.heyshri;

import java.util.*;

/**
 * Song dimag: vague "koi bhi song" par search ki pehli video andhe ki
 * tarah nahi — curated list se ek achhe song ka NAAM chun kar wahi
 * chalaya jata hai. Sirf song ke naam hain, koi lyrics nahi.
 */
public final class SongPicker {

    public static final String OLD = "old", NEW = "new", BHAJAN = "bhajan",
            LOFI = "lofi", PUNJABI = "punjabi", ROMANTIC = "romantic",
            TRENDING = "trending";

    private static final Map<String, String[]> LISTS = new LinkedHashMap<>();
    static {
        LISTS.put(OLD, new String[]{
            "Lag Ja Gale", "Ajeeb Dastan Hai Yeh", "Pyar Hua Ikrar Hua",
            "Chaudvin Ka Chand", "Likhe Jo Khat Tujhe", "Gulabi Aankhen",
            "Mere Sapno Ki Rani", "Roop Tera Mastana", "Yeh Sham Mastani",
            "Pal Pal Dil Ke Paas", "Chura Liya Hai Tumne",
            "Kabhi Kabhie Mere Dil Mein", "Ek Pyar Ka Nagma Hai",
            "Tere Bina Zindagi Se", "Aap Ki Nazron Ne Samjha",
            "Woh Shaam Kuch Ajeeb Thi", "Tum Aa Gaye Ho Noor Aa Gaya",
            "Chalte Chalte Yun Hi Koi", "Jai Jai Shiv Shankar",
            "Aaj Mausam Bada Beimaan Hai", "Yeh Jo Mohabbat Hai",
            "Dum Maro Dum", "Piya Tu Ab To Aaja", "Mehbooba Mehbooba",
            "Zindagi Ek Safar Hai Suhana", "Khaike Paan Banaras Wala",
            "Mere Mehboob Qayamat Hogi", "Dil Ke Jharokhe Mein",
            "Aa Jaane Jaan", "Badan Pe Sitare", "Yeh Duniya Yeh Mehfil",
            "Wada Karle Sajna", "Tere Mere Sapne Ab Ek Rang Hain",
            "Kuch To Log Kahenge", "Zindagi Kaisi Hai Paheli",
            "Aanewala Pal Janewala Hai", "Humein Tumse Pyar Kitna"});
        LISTS.put(NEW, new String[]{
            "Kesariya", "Raataan Lambiyan", "Tum Hi Ho", "Chaleya",
            "Apna Bana Le", "Heeriye", "Pehle Bhi Main", "Satranga",
            "O Maahi", "Gerua", "Hawayein", "Enna Sona", "Raabta",
            "Dil Diyan Gallan", "Maan Meri Jaan", "Kahani Suno",
            "Pasoori", "Jhoome Jo Pathaan", "Arijit Singh Best Songs",
            "Shreya Ghoshal Best Songs", "Atif Aslam Best Songs",
            "Jubin Nautiyal Best Songs", "Darshan Raval Best Songs",
            "Armaan Malik Best Songs", "Tum Mile", "Agar Tum Saath Ho",
            "Channa Mereya", "Ae Dil Hai Mushkil", "Kalank Title Track",
            "Bekhayali", "Tujhe Kitna Chahne Lage", "Vaaste",
            "Lut Gaye", "Sajni", "Kya Loge Tum",
            "Tum Hi Aana", "Jaan Ban Gaye", "Dil Galti Kar Baitha Hai"});
        LISTS.put(BHAJAN, new String[]{
            "Achyutam Keshavam", "Hanuman Chalisa", "Om Jai Jagdish Hare",
            "Shri Ram Jai Ram", "Govind Bolo Hari Gopal Bolo",
            "Hey Ram Hey Ram", "Subah Subah Le Shiv Ka Naam",
            "Mangal Bhavan Amangal Hari", "Payoji Maine Ram Ratan Dhan Payo",
            "Vaishnav Jan To", "Raghupati Raghav Raja Ram",
            "Om Namah Shivaya Dhun", "Gayatri Mantra",
            "Mahamrityunjaya Mantra", "Aarti Kunj Bihari Ki",
            "Bhor Bhai Din Chad Gaya", "Jai Shri Ram Dhun",
            "Shiv Tandav Stotram", "Durga Chalisa", "Krishna Bhajan",
            "Ram Siya Ram", "Mere Ghar Ram Aaye Hain", "Sita Ram Dhun",
            "Hanuman Bhajan", "Shiv Bhajan", "Mata Bhajan",
            "Khatu Shyam Bhajan", "Radhe Radhe Dhun", "Hare Krishna Dhun",
            "Sai Baba Bhajan", "Ganesh Vandana", "Lakshmi Aarti",
            "Saraswati Vandana", "Ram Aarti", "Shani Dev Aarti"});
        LISTS.put(LOFI, new String[]{
            "Tum Hi Ho Lofi", "Kesariya Lofi", "Raataan Lambiyan Lofi",
            "Pal Pal Dil Ke Paas Lofi", "Lag Ja Gale Lofi",
            "Chura Liya Hai Tumne Lofi", "Hawayein Lofi",
            "Apna Bana Le Lofi", "Pehle Bhi Main Lofi", "O Maahi Lofi",
            "Heeriye Lofi", "Kahani Suno Lofi", "Dil Diyan Gallan Lofi",
            "Enna Sona Lofi", "Kabhi Kabhie Lofi", "Gulabi Aankhen Lofi",
            "Agar Tum Saath Ho Lofi", "Channa Mereya Lofi",
            "Bekhayali Lofi", "Kalank Lofi", "Vaaste Lofi",
            "Lut Gaye Lofi", "Hindi Lofi Mashup", "Bollywood Lofi Mix",
            "Old Hindi Lofi Mix", "Arijit Singh Lofi Mix",
            "Night Drive Lofi Hindi", "Rain Lofi Hindi", "Study Lofi Hindi", "Midnight Lofi Hindi", "Chai Lofi Hindi"});
        LISTS.put(PUNJABI, new String[]{
            "Lover Diljit Dosanjh", "Born To Shine", "Patiala Peg",
            "Proper Patola", "Laung Laachi", "Qismat Ammy Virk", "Filhall",
            "Bijlee Bijlee", "Excuses AP Dhillon", "Brown Munde",
            "Insane AP Dhillon", "295 Sidhu Moose Wala", "So High",
            "Suit Suit", "High Rated Gabru", "Jatt Da Muqabala",
            "G.O.A.T Diljit Dosanjh", "Hass Hass Diljit Dosanjh",
            "With You AP Dhillon", "Summer High AP Dhillon",
            "Lehanga Jass Manak", "Prada Jass Manak", "Surma Surma",
            "Kya Baat Ay", "Photo Singga", "Jatti Jeone Morh Wargi",
            "Old Skool Prem Dhillon", "Levels Sidhu Moose Wala",
            "Watch Out Sidhu Moose Wala", "52 Bars Karan Aujla",
            "Admirin You Karan Aujla", "Softly Karan Aujla"});
        LISTS.put(ROMANTIC, new String[]{
            "Kesariya", "Tum Hi Ho", "Raataan Lambiyan", "Lag Ja Gale",
            "Pal Pal Dil Ke Paas", "Hawayein", "Enna Sona",
            "Dil Diyan Gallan", "Pehle Bhi Main", "O Maahi",
            "Apna Bana Le", "Chura Liya Hai Tumne", "Likhe Jo Khat Tujhe",
            "Heeriye", "Satranga", "Kabhi Kabhie Mere Dil Mein",
            "Agar Tum Saath Ho", "Channa Mereya", "Bekhayali",
            "Tujhe Kitna Chahne Lage", "Vaaste", "Lut Gaye",
            "Jaan Ban Gaye", "Maan Meri Jaan", "Kahani Suno",
            "Tum Mile", "Kalank", "Ae Dil Hai Mushkil", "Raabta",
            "Gerua", "Janam Janam", "Zaalima", "Nashe Si Chadh Gayi"});
    }

    static { LISTS.put(TRENDING, LISTS.get(NEW)); }

    public static String[] list(String category) {
        String[] l = LISTS.get(category);
        return l == null ? LISTS.get(NEW) : l;
    }
    public static boolean isCategory(String c) { return LISTS.containsKey(c); }

    /** Samay ke hisaab se type: subah bhajan, shaam old romantic,
     *  raat lofi, din me new hits. */
    public static String categoryForHour(int hour) {
        if (hour >= 5 && hour < 11) return BHAJAN;
        if (hour >= 17 && hour < 23) return OLD;
        if (hour >= 23 || hour < 5) return LOFI;
        return NEW;
    }

    /** User ne type bola ho to wahi type, warna "". */
    public static String categoryFromText(String s) {
        if (s == null) return "";
        String x = " " + s + " ";
        if (x.contains(" trending ")) return TRENDING;
        if (x.contains(" punjabi ")) return PUNJABI;
        if (x.contains(" bhajan ") || x.contains(" aarti ")
                || x.contains(" mantra ") || x.contains(" chalisa ")) return BHAJAN;
        if (x.contains(" lofi ") || x.contains(" sukoon ")) return LOFI;
        if (x.contains(" old ") || x.contains(" purane ") || x.contains(" purana ")
                || x.contains(" purani ")) return OLD;
        if (x.contains(" romantic ")) return ROMANTIC;
        if (x.contains(" new ") || x.contains(" naya ") || x.contains(" naye ")
                || x.contains(" latest ") || x.contains(" hit ")
                || x.contains(" best ")) return NEW;
        return "";
    }

    private static final Set<String> GENERIC = new HashSet<>(Arrays.asList(
            "koi", "sa", "bhi", "kuch", "ek", "achha", "acha", "badhiya",
            "hindi", "song", "songs", "gana", "gane", "music", "video",
            "old", "purane", "purana", "purani", "romantic", "punjabi",
            "bhajan", "aarti", "mantra", "lofi", "sukoon", "new", "naya",
            "naye", "latest", "hit", "hits", "best", "trending",
            "training", "wala", "wali",
            "chalao", "chala", "do", "lagao", "laga", "play", "karo",
            "wale", "gane", "haan", "please", "boss", "zara", "jara", "aur",
            "search", "karke", "youtube", "par", "mein", "me", "sunao",
            "bajao", "sunna", "hai", "tum", "hi", "apni", "pasand",
            "ka", "ki", "ke"));

    /** Command me curated list ka koi poora song-naam hai to wahi naam
     *  (lowercase), sabse lamba match jeetega: "tum hi ho chalao" ->
     *  "tum hi ho", "pal pal dil ke paas chalao" -> wahi poora naam
     *  ("paas" dekh kar Maps kabhi nahi). Naam na mile to "". */
    public static String matchKnownSong(String normalized) {
        if (normalized == null || normalized.trim().isEmpty()) return "";
        String padded = " " + normalized.trim() + " ";
        String best = "";
        for (String[] list : LISTS.values())
            for (String name : list) {
                String n = name.toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9 ]", " ")
                        .replaceAll("\\s+", " ").trim();
                if (n.length() > best.length() && padded.contains(" " + n + " "))
                    best = n;
            }
        return best;
    }

    /** Sirf type/generic shabd hon, koi khaas naam na ho -> true.
     *  "romantic song", "koi bhi hindi old song" = true;
     *  "arijit singh ka gana", "kesariya chalao" = false. */
    public static boolean isTypeOnly(String normalized) {
        if (normalized == null || normalized.trim().isEmpty()) return true;
        for (String w : normalized.trim().split("\\s+"))
            if (!GENERIC.contains(w)) return false;
        return true;
    }
}
