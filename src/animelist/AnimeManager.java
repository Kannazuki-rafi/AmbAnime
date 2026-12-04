// Program pengelola daftar anime pribadi (CRUD, pencarian, statistik, dan simpan ke CSV)
package animelist;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

// Class ini untuk mengatur list anime di memori (ArrayList) sekaligus baca/tulis file my_anime_list.csv
public class AnimeManager {
    private static final String CSV_HEADER = "ID,Judul Anime,Genre,Watched,Total,Skor,Status";

    private final ArrayList<Anime> animeList = new ArrayList<>();
    private final File csvFile;

    public AnimeManager(String csvFilePath) {
        this.csvFile = new File(csvFilePath);
    }

    public ArrayList<Anime> getAllAnime() {
        return animeList;
    }

    public Anime addAnime(String title, String genre, int watched, int total, int score, String status) throws IOException {
        int nextId = 1;
        for (Anime a : animeList) {
            if (a.getId() >= nextId) {
                nextId = a.getId() + 1;
            }
        }
        Anime newAnime = new Anime(nextId, title, genre, watched, total, score, status);
        animeList.add(newAnime);
        saveToCsv();
        return newAnime;
    }

    public void updateAnime(int id, String title, String genre, int watched, int total, int score, String status) throws IOException {
        Anime target = findById(id);
        if (target == null) {
            throw new IllegalArgumentException("Anime dengan ID " + id + " tidak ditemukan.");
        }
        target.setDetails(title, genre, watched, total, score, status);
        saveToCsv();
    }

    public void deleteAnime(int id) throws IOException {
        Anime target = findById(id);
        if (target == null) {
            throw new IllegalArgumentException("Anime dengan ID " + id + " tidak ditemukan.");
        }
        animeList.remove(target);
        saveToCsv();
    }

    public Anime findById(int id) {
        for (Anime a : animeList) {
            if (a.getId() == id) {
                return a;
            }
        }
        return null;
    }

    // Cari anime berdasarkan judul (huruf besar/kecil diabaikan) dan filter status
    public ArrayList<Anime> filterAnime(String searchQuery, String statusFilter) {
        ArrayList<Anime> result = new ArrayList<>();
        String query = (searchQuery == null) ? "" : searchQuery.trim().toLowerCase();
        String status = (statusFilter == null) ? "All" : statusFilter;

        for (Anime a : animeList) {
            boolean matchesSearch = query.isEmpty() || a.getTitle().toLowerCase().contains(query);
            boolean matchesStatus = status.equals("All") || a.getStatus().equalsIgnoreCase(status);
            if (matchesSearch && matchesStatus) {
                result.add(a);
            }
        }
        return result;
    }

    public int getTotalCount() {
        return animeList.size();
    }

    public int getCompletedCount() {
        int count = 0;
        for (Anime a : animeList) {
            if ("Completed".equalsIgnoreCase(a.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public double getMeanScore() {
        if (animeList.isEmpty()) {
            return 0.0;
        }
        double sum = 0;
        for (Anime a : animeList) {
            sum += a.getScore();
        }
        return sum / animeList.size();
    }

    // Simpan seluruh isi ArrayList ke file CSV pakai BufferedWriter
    public void saveToCsv() throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(csvFile), StandardCharsets.UTF_8))) {
            writer.write(CSV_HEADER);
            writer.newLine();
            for (Anime a : animeList) {
                writer.write(a.toCsvRow());
                writer.newLine();
            }
        }
    }

    // Baca data dari file CSV pakai BufferedReader lalu masukkan lagi ke ArrayList
    public void loadFromCsv() throws IOException {
        animeList.clear();
        if (!csvFile.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8))) {
            String line;
            boolean isFirstLine = true;
            while ((line = reader.readLine()) != null) {
                if (isFirstLine) {
                    isFirstLine = false;
                    if (line.startsWith("ID,")) {
                        continue;
                    }
                }
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] parts = line.split(",");
                if (parts.length < 7) {
                    continue;
                }

                int id = Integer.parseInt(parts[0].trim());
                String title = parts[1].trim();
                String genre = parts[2].trim();
                int watched = Integer.parseInt(parts[3].trim());
                int total = Integer.parseInt(parts[4].trim());
                int score = Integer.parseInt(parts[5].trim());
                String status = parts[6].trim();

                animeList.add(new Anime(id, title, genre, watched, total, score, status));
            }
        }
    }
}
