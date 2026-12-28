package com.prabhu.heyshri;

/** Dimag (v7.21): sirf sabse zyada working API rakhe hain —
 *  Gemini (alag) + Groq yahan, Cartesia awaaz ke liye.
 *  Baaki provider hata diye, jagah kam, confusion kam. */
final class BrainProviders {
    private BrainProviders() {}

    static final class Provider {
        final String id, name, url, model, prefKey, keyUrl;
        final String[] models;
        Provider(String id, String name, String url, String model,
                 String keyUrl, String... moreModels) {
            this.id = id; this.name = name; this.url = url;
            this.model = model; this.keyUrl = keyUrl;
            this.models = new String[moreModels.length + 1];
            this.models[0] = model;
            System.arraycopy(moreModels, 0, this.models, 1,
                    moreModels.length);
            this.prefKey = id + "_api_key";
        }
    }

    static final Provider[] ALL = {
        new Provider("groq", "Groq",
            "https://api.groq.com/openai/v1/chat/completions",
            // v7.25: llama-3.3-70b free plan se band (16 Aug 2026),
            // isiliye "model nahi mila" aata tha. Naya sahi model:
            "openai/gpt-oss-120b",
            "https://console.groq.com/keys",
            "openai/gpt-oss-20b"),
    };

    static String modelsUrl(Provider p) {
        return p.url.replace("/chat/completions", "/models");
    }

    /** Paste me line toot jaye/space aa jaye to key kat-ti thi
     *  (v7.28 screenshot: sahi key bhi galat boli gayi).
     *  Saari whitespace hata kar poori gsk_ key nikalo. */
    static String cleanKey(String raw) {
        if (raw == null) return "";
        String joined = raw.replaceAll("\\s+", "");
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("gsk_[A-Za-z0-9_-]+").matcher(joined);
        if (m.find()) return m.group();
        return joined.replaceAll("^[\"'`,;:]+|[\"'`,;:]+$", "");
    }

    /** Groq key gsk_ se shuru hoti hai (v7.19). */
    static boolean looksLikeGroqKey(String k) {
        return k != null && k.startsWith("gsk_") && k.length() >= 30;
    }

    /** Key test ka natija kam shabdon me (v7.19).
     *  v7.28: asal wajah — 403/access/model ko "key galat"
     *  kabhi mat bolo, sirf invalid key par hi galat bolo. */
    static String keyResult(int code, String name) {
        return keyResult(code, name, "");
    }
    static String keyResult(int code, String name, String body) {
        if (code >= 200 && code < 300)
            return "Ho gaya Boss, dimag chal gaya";
        String b = body == null ? "" : body.toLowerCase(java.util.Locale.ROOT);
        if (b.contains("invalid_api_key") || b.contains("invalid api key")
                || b.contains("incorrect api key"))
            return "Boss, " + name + " key galat hai — nayi key paste karo";
        if (code == 401)
            return "Boss, " + name + " key nahi mani gayi — nayi key banao";
        if (code == 403)
            return "Boss, key sahi lagti hai, " + name
                    + " access band hai — account/model permission dekho";
        if (code == 429)
            return "Boss, key sahi hai, " + name + " limit khatm hai, thodi der baad";
        if (code == 404 || b.contains("model_not_found")
                || b.contains("model not found"))
            return "Boss, key sahi hai, " + name + " model nahi mila";
        if (code == 400)
            return "Boss, key sahi lagti hai, " + name
                    + " request/model nahi chala (400)";
        if (code < 0)
            return "Boss, net nahi mila — key save hai";
        return "Boss, " + name + " nahi chala (" + code + "), key galat nahi boli";
    }

    /** JSON string escape (request body haath se, bina library). */
    static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format(
                            "\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    static String requestBody(Provider p, String system, String user,
                              int maxTokens, double temperature) {
        return requestBody(p, p.model, system, user,
                maxTokens, temperature);
    }

    static String requestBody(Provider p, String model, String system,
                              String user, int maxTokens,
                              double temperature) {
        return "{\"model\":\"" + esc(model)
            // gpt-oss sochne me token khata hai — kam socho,
            // jawab jaldi aur pura aaye.
            + "\",\"reasoning_effort\":\"low\",\"messages\":["
            + "{\"role\":\"system\",\"content\":\"" + esc(system)
            + "\"},{\"role\":\"user\",\"content\":\"" + esc(user)
            + "\"}],\"max_tokens\":" + maxTokens
            + ",\"temperature\":" + temperature + "}";
    }

    /** OpenAI-compatible jawab se content nikalo.
     *  choices[0].message.content — haath se parse, galat
     *  jawab par null (agla provider chalega). */
    static String parseContent(String json) {
        if (json == null) return null;
        int m = json.indexOf("\"message\"");
        int c = json.indexOf("\"content\"", m < 0 ? 0 : m);
        if (c < 0) return null;
        int colon = json.indexOf(':', c);
        if (colon < 0) return null;
        int i = colon + 1;
        while (i < json.length()
                && Character.isWhitespace(json.charAt(i))) i++;
        if (i >= json.length() || json.charAt(i) != '"') return null;
        StringBuilder sb = new StringBuilder();
        for (i++; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (ch == '"') {
                String out = sb.toString().trim();
                return out.isEmpty() ? null : out;
            }
            if (ch == '\\' && i + 1 < json.length()) {
                char e = json.charAt(++i);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'u':
                        if (i + 4 < json.length()) {
                            try {
                                sb.append((char) Integer.parseInt(
                                    json.substring(i + 1, i + 5), 16));
                                i += 4;
                            } catch (NumberFormatException ex) {
                                sb.append('u');
                            }
                        }
                        break;
                    default: sb.append(e);
                }
            } else sb.append(ch);
        }
        return null;
    }
}
