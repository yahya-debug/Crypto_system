package project1;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;

public class KasiskiTest {
    /* Gemini API — same setup as ShiftCipherBreaker */
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String MODEL   = "gemini-2.5-flash";
    private static final String API_KEY = "AIzaSyAOOEktn4G7ffO-mh3DSkMJGl7Z4IFH-xs";

    public static ArrayList<int[]> estimateKeyLengths(String ciphertext) {
        // Clean
        ciphertext = ciphertext.toLowerCase().replaceAll("[^a-z]", "");

        // divisorFreq: how many substring produced a per-substring GCD equal to each d
        MyObject<Integer, Integer> divisorFreq = new MyObject<>();

        // Search for repeated substrings of each length in the allowed range
        for (int len = 3; len <= 5; len++) {

            // Match each substring with all starting positions where it appears.
            // keys tracks insertion order so we can iterate (MyObject has no values())
            MyObject<String, ArrayList<Integer>> occurrences = new MyObject<>();
            ArrayList<String> keys = new ArrayList<>();

            for (int i = 0; i <= ciphertext.length() - len; i++) {
                String sub = ciphertext.substring(i, i + len);
                if (occurrences.get(sub) == null) {
                    occurrences.set(sub, new ArrayList<>());
                    keys.add(sub);
                }
                occurrences.get(sub).add(i);
            }

            // For every substring that appears more than once, compute distances
            for (String key : keys) {
                ArrayList<Integer> positions = occurrences.get(key);
                if (positions.size() < 2) continue;

                // distances between substring copies will be calculated
                // the GCD of all distances for is computed
                // then all divisors of that GCD are counted in divisorFreq
                int g = 0;
                for (int i = 1; i < positions.size(); i++)
                    g = gcd(g, positions.get(i) - positions.get(i - 1));

                addDivisors(g, divisorFreq);
            }
        }

        // Collect (divisor, count) pairs for d and sort by count descending.
        ArrayList<int[]> entries = new ArrayList<>();
        for (int d = 3; d <= ciphertext.length(); d++) {
            Integer count = divisorFreq.get(d);
            if (count != null) entries.add(new int[]{d, count});
        }

        entries.sort((a, b) -> {
            return Integer.compare(b[1], a[1]);
        });

        return entries;
    }

    // Adds all divisors of n to freq
    private static void addDivisors(int n, MyObject<Integer, Integer> freq) {
        for (int d = 2; d <= n; d++) {
            if (n % d == 0) {
                Integer cur = freq.get(d);
                if (cur != null)
                    freq.set(d, cur + 1);
                else freq.set(d, 1);
            }
        }
    }

    /* Expected frequency of each letter a-z in normal English text */
    private static final double[] ENGLISH_FREQ = {
        0.08167, 0.01492, 0.02782, 0.04253, 0.12702, 0.02228, 0.02015,
        0.06094, 0.06966, 0.00153, 0.00772, 0.04025, 0.02406, 0.06749,
        0.07507, 0.01929, 0.00095, 0.05987, 0.06327, 0.09056, 0.02758,
        0.00978, 0.02360, 0.00150, 0.01974, 0.00074
    };

    //  Guesses the Vigenere key for a given key length.
    //  try all 26 shifts and picks the one that letter counts best line up with English — measured by multiplying
    //  each letter's count by its English frequency and summing (dot product).
    //  The shift with the highest score is the most likely key letter.
    public static String guessKey(String ciphertext, int keyLength) {
        ciphertext = ciphertext.toLowerCase().replaceAll("[^a-z]", "");
        StringBuilder key = new StringBuilder();

        for (int i = 0; i < keyLength; i++) {
            // count how many times letter appears at position j in substrtings of length keyLength
            int[] freq = new int[26];
            for (int j = i; j < ciphertext.length(); j += keyLength) 
                // jump by keyLength
                // ssss for example 
                // we dont want to count 4 's' if the key length we are trying is 3
                // in such case it will be just 2 's' at position 0 (position of key not cipher)
                freq[ciphertext.charAt(j) - 'a']++;

            // Try every possible shift and score it:
            // score = count of (observed count of letter k) * (expected English frequency of k) 
            // A high score means common ciphertext letters line up with common English letters
            // score is measured for each shift
            double bestScore = -1;
            int bestShift = 0;
            for (int shift = 0; shift < 26; shift++) {
                double score = 0;
                for (int k = 0; k < 26; k++)
                    score += freq[(k + shift) % 26] * ENGLISH_FREQ[k];
                if (score > bestScore) {
                    bestScore = score;
                    bestShift = shift;
                }
            }
            key.append((char) ('a' + bestShift));
        }
        return key.toString();
    }

    /* Sends candidateText to Gemini and returns true if it's readable English */
    public static boolean isReadable(String candidateText) {
        try {
            // Use only the first 200 characters to keep the request small
            String sample = candidateText.length() > 200
                    ? candidateText.substring(0, 200)
                    : candidateText;

            String prompt = "Is the following text readable and meaningful English? "
                    + "Answer only Yes or No.\n\n" + sample;

            String responseBody = callGemini(prompt);

            // Gemini response nesting: candidates[0].content.parts[0].text
            String answer = extractText(responseBody).trim().toLowerCase();
            return answer.startsWith("yes");

        } catch (Exception e) {
            System.err.println("AI readability check failed: " + e.getMessage());
            return false;
        }
    }

    /* Calls the Gemini generateContent endpoint — mirrors ShiftCipherBreaker.callGemini */
    private static String callGemini(String userPrompt) throws Exception {
        // the way to write request to gemini in JSON format
        // i took this from gemini itself
        String jsonBody = "{"
                + "\"contents\": [{"
                +   "\"parts\": [{"
                +     "\"text\": " + jsonString(userPrompt)
                +   "}]"
                + "}]"
                + "}";

        String fullUrl = API_URL + MODEL + ":generateContent?key=" + API_KEY; // the URL structure to call the API

        // send HTTP request
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200)
            throw new RuntimeException("Gemini API error " + response.statusCode() + ": " + response.body());

        return response.body();
    }

    /* Escapes a Java string into a JSON string literal — mirrors ShiftCipherBreaker.jsonString */
    // JSON we get will be stringified so i took this way from internet to just parse the JSON
    private static String jsonString(String s) {
        return "\"" + s.replace("\\", "\\\\")
                       .replace("\"", "\\\"")
                       .replace("\n", "\\n")
                       .replace("\r", "\\r")
                       .replace("\t", "\\t")
               + "\"";
    }

    
    /* Extracts the LAST "text": value from a Gemini JSON response.
     * Gemini 2.5 Flash prepends a thinking block whose "text": appears first,
     * so lastIndexOf skips it and lands on the actual answer. */
    private static String extractText(String json) {
        String marker = "\"text\":"; // we should skip the last marker string we find
        int idx = json.lastIndexOf(marker); // last occurrence = actual answer, not thinking

        if (idx == -1) return ""; // no answer
        
        int start = idx + marker.length(); // start is afterrr skipping the marker

        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == ':')) start++; // the real start without spaces or colons

        if (start >= json.length() || json.charAt(start) != '"') return ""; // no answer

        // json parsing
        StringBuilder sb = new StringBuilder();
        int i = start + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case 'n'  -> sb.append('\n');
                    case '"'  -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default   -> sb.append(next);
                }
                i += 2;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    public static String breakVigenere(String ciphertext) {
        // candidate keys
        ArrayList<int[]> candidates = estimateKeyLengths(ciphertext);

        if (candidates.isEmpty()) {
            return "no repeated sequences.";
        }

        // print lengths
        System.out.print("Candidate key lengths: [");
        for (int i = 0; i < candidates.size()-1; i++)
            System.out.print(candidates.get(i)[0] + ", ");
        System.out.println(candidates.getLast()[0] + "]");

        int test = 0; // we will not use more than 20 tests because of free limit


        // Try each candidate key length in order of likelihood
        // the output of sorting by count descending
        for (int[] keyLen : candidates) {
            test++;
            if (test == 20) break;
            String guessedKey = guessKey(ciphertext, keyLen[0]);
            String decrypted  = VigenereCipher.decrypt(ciphertext, guessedKey);

            String preview = decrypted.substring(0, Math.min(60, decrypted.length()));
            System.out.printf("Key length %d -> key: %-20s -> \"%s\"\n",
                    keyLen[0], "\"" + guessedKey + "\"", preview);

            // Ask the AI whether this decryption is valid English
            if (isReadable(decrypted)) {
                System.out.println("\nAI confirmed readable plaintext.");
                // Reduce the key to its shortest repeating unit in case a multiple
                // of the real key length was found ("secretsecret" -> "secret")
                String reducedKey = noDuplicate(guessedKey);

                // String output
                StringBuilder out = new StringBuilder();
                out.append("Key length: " + reducedKey.length());
                out.append("\nkey: " + reducedKey);
                out.append("\nPlain: " + decrypted);
                return out.toString();
            }
        }

        return "Could not determine the key. Try providing a longer ciphertext.";
    }

    // key like secret may be repeated "secretsecret" and this will also give the same result
    private static String noDuplicate(String key) {
        int n = key.length();
        for (int len = 1; len <= n / 2; len++) {
            // if there is a duplicate then the length of key is divisible by the real key's length
            if (n % len != 0) continue;
            String period = key.substring(0, len); // part that we will check if it is the real key
            boolean isRepeating = true;
            for (int i = len; i < n; i += len) {
                // check if it's repeated
                // if so then the next dubstring with same length will be equal to period
                // else skip to next index
                if (!key.substring(i, i + len).equals(period)) {
                    isRepeating = false;
                    break;
                }
            }
            if (isRepeating) return period; // yes, period is really the repeated part (real key with no repetition)
        }
        return key;
    }

    // EEA GCD
    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
