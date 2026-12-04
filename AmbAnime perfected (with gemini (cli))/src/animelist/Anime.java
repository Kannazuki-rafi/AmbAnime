// Program untuk menambahkan dan menyimpan data anime ke database lokal

package animelist;

// Class ini untuk merepresentasikan 1 data anime (judul, genre, episode, skor, status)
public class Anime {
    public static final String[] VALID_STATUSES = {
        "Watching", "Completed", "On-Hold", "Dropped", "Plan to Watch"
    };

    private int id;
    private String title;
    private String genre;
    private int watchedEpisodes;
    private int totalEpisodes;
    private int score;
    private String status;

    public Anime(int id, String title, String genre, int watchedEpisodes, int totalEpisodes, int score, String status) {
        this.id = id;
        setDetails(title, genre, watchedEpisodes, totalEpisodes, score, status);
    }

    // Ngecek input (judul, episode, skor) 
    public void setDetails(String title, String genre, int watchedEpisodes, int totalEpisodes, int score, String status) {
        String cleanTitle = (title == null) ? "" : title.trim();
        String cleanGenre = (genre == null) ? "" : genre.trim();

        if (cleanTitle.isEmpty()) {
            throw new IllegalArgumentException("Judul anime tidak boleh kosong!");
        }
        if (cleanGenre.isEmpty()) {
            throw new IllegalArgumentException("Genre anime tidak boleh kosong!");
        }
        if (totalEpisodes < 1) {
            throw new IllegalArgumentException("Total episode minimal harus 1!");
        }
        if (watchedEpisodes < 0) {
            throw new IllegalArgumentException("Episode ditonton tidak boleh negatif!");
        }
        if (watchedEpisodes > totalEpisodes) {
            throw new IllegalArgumentException("Episode ditonton (" + watchedEpisodes + ") tidak boleh melebihi total episode (" + totalEpisodes + ")!");
        }
        if (score < 1 || score > 10) {
            throw new IllegalArgumentException("Skor harus berada pada rentang 1 sampai 10!");
        }

        this.title = cleanTitle;
        this.genre = cleanGenre;
        this.watchedEpisodes = watchedEpisodes;
        this.totalEpisodes = totalEpisodes;
        this.score = score;

        // buat status anime updated, dimana kalau episode yang ditonton = total episode, status otomatis jadi Completed
        if (watchedEpisodes == totalEpisodes) {
            this.status = "Completed";
        } else {
            this.status = (status == null || status.trim().isEmpty()) ? "Plan to Watch" : status.trim();
        }
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getGenre() {
        return genre;
    }

    public int getWatchedEpisodes() {
        return watchedEpisodes;
    }

    public int getTotalEpisodes() {
        return totalEpisodes;
    }

    public String getEpisodeDisplay() {
        return watchedEpisodes + "/" + totalEpisodes;
    }

    public int getScore() {
        return score;
    }

    public String getStatus() {
        return status;
    }

    // ngeubah data anime jadi 1 baris CSV (koma diganti titik koma biar kolom CSV nggak berantakan)
    public String toCsvRow() {
        String safeTitle = title.replace(",", ";");
        String safeGenre = genre.replace(",", ";");
        return id + "," + safeTitle + "," + safeGenre + "," + watchedEpisodes + "," + totalEpisodes + "," + score + "," + status;
    }
}
