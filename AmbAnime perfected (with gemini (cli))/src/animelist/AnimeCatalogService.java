// Program penghubung ke database anime online (Jikan & AniList) beserta cadangan offline
package animelist;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;

// Class ini untuk mengambil daftar anime terbaru secara online dulu, kalau gagal baru pakai daftar offline
public class AnimeCatalogService {
    private static final String JIKAN_SEASON_NOW_URL = "https://api.jikan.moe/v4/seasons/now?limit=25";
    private static final String JIKAN_SEARCH_URL = "https://api.jikan.moe/v4/anime?limit=25&q=";
    private static final String ANILIST_GRAPHQL_URL = "https://graphql.anilist.co";
    private static final String OFFLINE_CATALOG_PATH = "offline_anime_catalog.csv";

    private final HttpClient httpClient;
    private final File offlineFile;

    public static class CatalogResult {
        public final boolean online;
        public final String message;
        public final ArrayList<CatalogAnime> items;

        public CatalogResult(boolean online, String message, ArrayList<CatalogAnime> items) {
            this.online = online;
            this.message = message;
            this.items = items;
        }
    }

    public AnimeCatalogService() {
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        this.offlineFile = new File(OFFLINE_CATALOG_PATH);
        ensureOfflineCatalogExists();
    }

    // Urutan pengambilan data: coba Jikan API -> kalau gagal coba AniList API -> kalau offline pakai CSV lokal
    public CatalogResult fetchCatalog(String query) {
        String cleanQuery = (query == null) ? "" : query.trim();

        // 1. Try Jikan REST API v4
        CatalogResult jikanResult = tryFetchJikan(cleanQuery);
        if (jikanResult != null) {
            return jikanResult;
        }

        // 2. Fallback to AniList GraphQL API (in case Jikan is blocked/timed out)
        CatalogResult anilistResult = tryFetchAniList(cleanQuery);
        if (anilistResult != null) {
            return anilistResult;
        }

        // 3. Offline fallback
        ArrayList<CatalogAnime> offlineItems = loadOfflineCatalog(cleanQuery);
        return new CatalogResult(false, "anda sedang offline, berikut adalah daftar offline", offlineItems);
    }

    private CatalogResult tryFetchJikan(String cleanQuery) {
        try {
            String url = cleanQuery.isEmpty()
                    ? JIKAN_SEASON_NOW_URL
                    : JIKAN_SEARCH_URL + URLEncoder.encode(cleanQuery, StandardCharsets.UTF_8);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("Accept", "application/json")
                    .header("User-Agent", "AMBANIME-JavaSwing/1.0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() == 200) {
                ArrayList<CatalogAnime> onlineItems = parseJikanDataArray(response.body());
                if (!onlineItems.isEmpty() || !cleanQuery.isEmpty()) {
                    String msg = cleanQuery.isEmpty()
                            ? "Online (Jikan API) — Menampilkan anime terbaru musim ini."
                            : "Online (Jikan API) — Hasil pencarian untuk \"" + cleanQuery + "\".";
                    return new CatalogResult(true, msg, onlineItems);
                }
            }
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
        return null;
    }

    private CatalogResult tryFetchAniList(String cleanQuery) {
        try {
            String escapedQuery = cleanQuery.replace("\\", "\\\\").replace("\"", "\\\"");
            String gql = cleanQuery.isEmpty()
                    ? "query { Page(page: 1, perPage: 25) { media(type: ANIME, sort: TRENDING_DESC) { id idMal title { romaji english } genres episodes averageScore status } } }"
                    : "query { Page(page: 1, perPage: 25) { media(type: ANIME, search: \"" + escapedQuery + "\") { id idMal title { romaji english } genres episodes averageScore status } } }";

            String body = "{\"query\":\"" + gql.replace("\"", "\\\"") + "\"}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ANILIST_GRAPHQL_URL))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("User-Agent", "AMBANIME-JavaSwing/1.0")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() == 200) {
                ArrayList<CatalogAnime> onlineItems = parseAniListMediaArray(response.body());
                String msg = cleanQuery.isEmpty()
                        ? "Online (AniList API) — Menampilkan anime trending terbaru."
                        : "Online (AniList API) — Hasil pencarian untuk \"" + cleanQuery + "\".";
                return new CatalogResult(true, msg, onlineItems);
            }
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
        return null;
    }

    private ArrayList<CatalogAnime> loadOfflineCatalog(String query) {
        ArrayList<CatalogAnime> result = new ArrayList<>();
        String lowerQuery = (query == null) ? "" : query.trim().toLowerCase();

        if (!offlineFile.exists()) {
            ensureOfflineCatalogExists();
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(offlineFile), StandardCharsets.UTF_8))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false;
                    if (line.startsWith("MAL_ID,")) {
                        continue;
                    }
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 6) {
                    continue;
                }
                int malId = Integer.parseInt(parts[0].trim());
                String title = parts[1].trim();
                String genre = parts[2].trim();
                int episodes = Integer.parseInt(parts[3].trim());
                String score = parts[4].trim();
                String status = parts[5].trim();

                if (lowerQuery.isEmpty() || title.toLowerCase().contains(lowerQuery)) {
                    result.add(new CatalogAnime(malId, title, genre, episodes, score, status));
                }
            }
        } catch (IOException | NumberFormatException ignored) {
            // Return whatever was parsed
        }
        return result;
    }

    private void ensureOfflineCatalogExists() {
        if (offlineFile.exists()) {
            return;
        }
        String[] seedRows = {
            "MAL_ID,Judul Anime,Genre,Episode,Skor,Status",
            "52991,Sousou no Frieren,Adventure; Drama; Fantasy,28,9.32,Finished Airing",
            "5114,Fullmetal Alchemist: Brotherhood,Action; Adventure; Drama; Fantasy,64,9.09,Finished Airing",
            "9253,Steins;Gate,Drama; Sci-Fi; Suspense,24,9.07,Finished Airing",
            "16498,Shingeki no Kyojin,Action; Award Winning; Drama; Suspense,25,8.55,Finished Airing",
            "38000,Kimetsu no Yaiba,Action; Fantasy,26,8.45,Finished Airing",
            "40748,Jujutsu Kaisen,Action; Fantasy,24,8.58,Finished Airing",
            "30276,One Punch Man,Action; Comedy,12,8.49,Finished Airing",
            "21,One Piece,Action; Adventure; Fantasy,1100,8.72,Currently Airing",
            "1735,Naruto: Shippuuden,Action; Adventure; Fantasy,500,8.27,Finished Airing",
            "31933,JoJo no Kimyou na Bouken: Diamond wa Kudakenai,Action; Adventure; Supernatural,39,8.50,Finished Airing",
            "51009,Jujutsu Kaisen 2nd Season,Action; Fantasy,23,8.78,Finished Airing",
            "54492,Kusuriya no Hitorigoto,Drama; Mystery,24,8.89,Finished Airing"
        };
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(offlineFile), StandardCharsets.UTF_8))) {
            for (String row : seedRows) {
                writer.write(row);
                writer.newLine();
            }
        } catch (IOException ignored) {
            // Non-fatal
        }
    }

    // --- Lightweight JSON parser for Jikan v4 response ---

    private ArrayList<CatalogAnime> parseJikanDataArray(String json) {
        ArrayList<CatalogAnime> list = new ArrayList<>();
        int dataKeyIdx = json.indexOf("\"data\"");
        if (dataKeyIdx < 0) {
            return list;
        }
        int arrayStart = json.indexOf('[', dataKeyIdx);
        if (arrayStart < 0) {
            return list;
        }
        int arrayEnd = findMatchingBracket(json, arrayStart, '[', ']');
        if (arrayEnd < 0) {
            return list;
        }

        int i = arrayStart + 1;
        while (i < arrayEnd) {
            char c = json.charAt(i);
            if (c == '{') {
                int objEnd = findMatchingBracket(json, i, '{', '}');
                if (objEnd < 0) {
                    break;
                }
                String objJson = json.substring(i, objEnd + 1);
                CatalogAnime item = parseJikanAnimeObject(objJson);
                if (item != null) {
                    list.add(item);
                }
                i = objEnd + 1;
            } else {
                i++;
            }
        }
        return list;
    }

    private CatalogAnime parseJikanAnimeObject(String obj) {
        int malId = extractInt(obj, "mal_id", 0);
        String title = extractString(obj, "title");
        if (title == null || title.isEmpty()) {
            return null;
        }
        int episodes = extractInt(obj, "episodes", 1);
        if (episodes < 1) {
            episodes = 1;
        }
        String score = extractNumberAsString(obj, "score", "-");
        String status = extractString(obj, "status");
        if (status == null || status.isEmpty()) {
            status = "Unknown";
        }
        String genres = extractJikanGenreNames(obj);
        if (genres.isEmpty()) {
            genres = "Anime";
        }
        return new CatalogAnime(malId, title, genres, episodes, score, status);
    }

    private String extractJikanGenreNames(String obj) {
        int idx = obj.indexOf("\"genres\"");
        if (idx < 0) {
            return "";
        }
        int arrStart = obj.indexOf('[', idx);
        if (arrStart < 0) {
            return "";
        }
        int arrEnd = findMatchingBracket(obj, arrStart, '[', ']');
        if (arrEnd < 0) {
            return "";
        }
        String genresArr = obj.substring(arrStart, arrEnd + 1);
        StringBuilder sb = new StringBuilder();
        int pos = 0;
        while (pos < genresArr.length()) {
            int nameIdx = genresArr.indexOf("\"name\"", pos);
            if (nameIdx < 0) {
                break;
            }
            String name = extractStringFromIndex(genresArr, nameIdx + 6);
            if (name != null && !name.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(name);
            }
            pos = nameIdx + 6;
        }
        return sb.toString();
    }

    // --- Lightweight JSON parser for AniList GraphQL response ---

    private ArrayList<CatalogAnime> parseAniListMediaArray(String json) {
        ArrayList<CatalogAnime> list = new ArrayList<>();
        int mediaKeyIdx = json.indexOf("\"media\"");
        if (mediaKeyIdx < 0) {
            return list;
        }
        int arrayStart = json.indexOf('[', mediaKeyIdx);
        if (arrayStart < 0) {
            return list;
        }
        int arrayEnd = findMatchingBracket(json, arrayStart, '[', ']');
        if (arrayEnd < 0) {
            return list;
        }

        int i = arrayStart + 1;
        while (i < arrayEnd) {
            char c = json.charAt(i);
            if (c == '{') {
                int objEnd = findMatchingBracket(json, i, '{', '}');
                if (objEnd < 0) {
                    break;
                }
                String objJson = json.substring(i, objEnd + 1);
                CatalogAnime item = parseAniListAnimeObject(objJson);
                if (item != null) {
                    list.add(item);
                }
                i = objEnd + 1;
            } else {
                i++;
            }
        }
        return list;
    }

    private CatalogAnime parseAniListAnimeObject(String obj) {
        int idMal = extractInt(obj, "idMal", 0);
        if (idMal == 0) {
            idMal = extractInt(obj, "id", 0);
        }

        String title = extractNestedTitle(obj);
        if (title == null || title.isEmpty()) {
            return null;
        }

        int episodes = extractInt(obj, "episodes", 1);
        if (episodes < 1) {
            episodes = 1;
        }

        int avgScore = extractInt(obj, "averageScore", -1);
        String score = (avgScore > 0) ? String.format(java.util.Locale.US, "%.2f", avgScore / 10.0) : "-";

        String rawStatus = extractString(obj, "status");
        String status = formatAniListStatus(rawStatus);

        String genres = extractAniListGenres(obj);
        if (genres.isEmpty()) {
            genres = "Anime";
        }
        return new CatalogAnime(idMal, title, genres, episodes, score, status);
    }

    private String extractNestedTitle(String obj) {
        int titleIdx = findTopLevelKey(obj, "title");
        if (titleIdx < 0) {
            return null;
        }
        int braceStart = obj.indexOf('{', titleIdx);
        if (braceStart < 0) {
            return null;
        }
        int braceEnd = findMatchingBracket(obj, braceStart, '{', '}');
        if (braceEnd < 0) {
            return null;
        }
        String titleObj = obj.substring(braceStart, braceEnd + 1);
        String romaji = extractString(titleObj, "romaji");
        if (romaji != null && !romaji.isEmpty()) {
            return romaji;
        }
        return extractString(titleObj, "english");
    }

    private String extractAniListGenres(String obj) {
        int idx = findTopLevelKey(obj, "genres");
        if (idx < 0) {
            return "";
        }
        int arrStart = obj.indexOf('[', idx);
        if (arrStart < 0) {
            return "";
        }
        int arrEnd = findMatchingBracket(obj, arrStart, '[', ']');
        if (arrEnd < 0) {
            return "";
        }
        String arr = obj.substring(arrStart + 1, arrEnd);
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < arr.length()) {
            int quote1 = arr.indexOf('"', i);
            if (quote1 < 0) {
                break;
            }
            int quote2 = arr.indexOf('"', quote1 + 1);
            if (quote2 < 0) {
                break;
            }
            String g = arr.substring(quote1 + 1, quote2).trim();
            if (!g.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(g);
            }
            i = quote2 + 1;
        }
        return sb.toString();
    }

    private String formatAniListStatus(String raw) {
        if (raw == null) {
            return "Unknown";
        }
        switch (raw) {
            case "FINISHED":
                return "Finished Airing";
            case "RELEASING":
                return "Currently Airing";
            case "NOT_YET_RELEASED":
                return "Not Yet Aired";
            case "CANCELLED":
                return "Cancelled";
            case "HIATUS":
                return "Hiatus";
            default:
                return raw;
        }
    }

    // --- Shared JSON helpers ---

    private int extractInt(String json, String key, int defaultVal) {
        String raw = extractNumberAsString(json, key, null);
        if (raw == null) {
            return defaultVal;
        }
        try {
            return (int) Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    private String extractNumberAsString(String json, String key, String defaultVal) {
        int keyIdx = findTopLevelKey(json, key);
        if (keyIdx < 0) {
            return defaultVal;
        }
        int colon = json.indexOf(':', keyIdx + key.length() + 2);
        if (colon < 0) {
            return defaultVal;
        }
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        if (i >= json.length() || json.startsWith("null", i)) {
            return defaultVal;
        }
        int start = i;
        while (i < json.length()) {
            char c = json.charAt(i);
            if ((c >= '0' && c <= '9') || c == '.' || c == '-') {
                i++;
            } else {
                break;
            }
        }
        return (i > start) ? json.substring(start, i) : defaultVal;
    }

    private String extractString(String json, String key) {
        int keyIdx = findTopLevelKey(json, key);
        if (keyIdx < 0) {
            return null;
        }
        return extractStringFromIndex(json, keyIdx + key.length() + 2);
    }

    private String extractStringFromIndex(String json, int afterKeyIdx) {
        int colon = json.indexOf(':', afterKeyIdx);
        if (colon < 0) {
            return null;
        }
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        if (i >= json.length() || json.charAt(i) != '"') {
            return null;
        }
        i++; // skip opening quote
        StringBuilder sb = new StringBuilder();
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                if (next == '"' || next == '\\' || next == '/') {
                    sb.append(next);
                    i += 2;
                    continue;
                } else if (next == 'n') {
                    sb.append(' ');
                    i += 2;
                    continue;
                } else if (next == 'u' && i + 5 < json.length()) {
                    try {
                        int code = Integer.parseInt(json.substring(i + 2, i + 6), 16);
                        sb.append((char) code);
                        i += 6;
                        continue;
                    } catch (NumberFormatException ignored) {
                    }
                }
            } else if (c == '"') {
                break;
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    private int findTopLevelKey(String objJson, String key) {
        String target = "\"" + key + "\"";
        int depth = 0;
        boolean inString = false;
        for (int i = 0; i < objJson.length(); i++) {
            char c = objJson.charAt(i);
            if (c == '\\' && inString) {
                i++;
                continue;
            }
            if (c == '"') {
                if (!inString && depth == 1 && objJson.startsWith(target, i)) {
                    int after = i + target.length();
                    while (after < objJson.length() && Character.isWhitespace(objJson.charAt(after))) {
                        after++;
                    }
                    if (after < objJson.length() && objJson.charAt(after) == ':') {
                        return i;
                    }
                }
                inString = !inString;
            } else if (!inString) {
                if (c == '{' || c == '[') {
                    depth++;
                } else if (c == '}' || c == ']') {
                    depth--;
                }
            }
        }
        return -1;
    }

    private int findMatchingBracket(String s, int openIdx, char openChar, char closeChar) {
        int depth = 0;
        boolean inString = false;
        for (int i = openIdx; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && inString) {
                i++;
                continue;
            }
            if (c == '"') {
                inString = !inString;
            } else if (!inString) {
                if (c == openChar) {
                    depth++;
                } else if (c == closeChar) {
                    depth--;
                    if (depth == 0) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }
}
