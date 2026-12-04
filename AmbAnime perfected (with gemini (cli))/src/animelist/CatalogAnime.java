// Model sederhana untuk menampung data anime dari katalog online/offline
package animelist;

// Class ini untuk menyimpan info anime yang diambil dari API (Jikan/AniList) atau CSV offline
public class CatalogAnime {
    private final int malId;
    private final String title;
    private final String genre;
    private final int totalEpisodes;
    private final String score;
    private final String status;

    public CatalogAnime(int malId, String title, String genre, int totalEpisodes, String score, String status) {
        this.malId = malId;
        this.title = title;
        this.genre = genre;
        this.totalEpisodes = totalEpisodes;
        this.score = score;
        this.status = status;
    }

    public int getMalId() {
        return malId;
    }

    public String getTitle() {
        return title;
    }

    public String getGenre() {
        return genre;
    }

    public int getTotalEpisodes() {
        return totalEpisodes;
    }

    public String getScore() {
        return score;
    }

    public String getStatus() {
        return status;
    }

    public String toCsvRow() {
        return malId + ","
                + title.replace(",", ";") + ","
                + genre.replace(",", ";") + ","
                + totalEpisodes + ","
                + score.replace(",", ".") + ","
                + status.replace(",", ";");
    }
}
