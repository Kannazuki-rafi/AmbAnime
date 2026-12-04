// Program buat interface (GUI) utama AmbAnime berbasis Java Swing
package animelist;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// Class ini untuk membangun seluruh tampilan jendela, tabel, tombol, dan aksi CRUD di GUI
public class AnimeListFrame extends JFrame {
    private static final String CSV_FILE_PATH = "my_anime_list.csv";

    private final AnimeManager manager;

    // Komponen pencarian & filter
    private JTextField searchField;
    private JComboBox<String> filterStatusCombo;

    // Komponen tabel
    private JTable animeTable;
    private DefaultTableModel tableModel;

    // Komponen form input
    private JTextField titleField;
    private JTextField genreField;
    private JTextField watchedField;
    private JTextField totalField;
    private JTextField scoreField;
    private JComboBox<String> statusCombo;

    // ID anime yang sedang dipilih di tabel (-1 berarti belum ada yang dipilih)
    private int selectedAnimeId = -1;

    // Label statistik di bagian bawah
    private JLabel statsLabel;

    public AnimeListFrame() {
        this.manager = new AnimeManager(CSV_FILE_PATH);
        initUI();
        loadDataOnStartup();
    }

    private void initUI() {
        setTitle("AMBANIME");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 620);
        setMinimumSize(new Dimension(880, 540));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        add(createTopPanel(), BorderLayout.NORTH);
        add(createCenterTablePanel(), BorderLayout.CENTER);
        add(createFormPanel(), BorderLayout.EAST);
        add(createBottomStatsPanel(), BorderLayout.SOUTH);
    }

    private JPanel createTopPanel() {
        JPanel topPanel = new JPanel(new BorderLayout(10, 6));
        topPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 215, 220)),
                BorderFactory.createEmptyBorder(0, 0, 8, 0)
        ));

        JLabel headerLabel = new JLabel("AMBANIME");
        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        headerLabel.setForeground(new Color(46, 81, 162));
        topPanel.add(headerLabel, BorderLayout.WEST);

        JPanel searchFilterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchFilterPanel.add(new JLabel("Cari Judul:"));
        searchField = new JTextField(18);
        searchField.setToolTipText("Ketik judul anime untuk mencari secara real-time");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshTable();
            }
        });
        searchFilterPanel.add(searchField);

        searchFilterPanel.add(new JLabel("Filter Status:"));
        String[] filterOptions = {"All", "Watching", "Completed", "On-Hold", "Dropped", "Plan to Watch"};
        filterStatusCombo = new JComboBox<>(filterOptions);
        filterStatusCombo.addActionListener(e -> refreshTable());
        searchFilterPanel.add(filterStatusCombo);

        topPanel.add(searchFilterPanel, BorderLayout.EAST);
        return topPanel;
    }

    private JScrollPane createCenterTablePanel() {
        String[] columns = {"ID", "Judul Anime", "Genre", "Episode", "Skor (1-10)", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        animeTable = new JTable(tableModel);
        animeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        animeTable.setRowHeight(26);
        animeTable.getTableHeader().setReorderingAllowed(false);
        animeTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));

        animeTable.getColumnModel().getColumn(0).setPreferredWidth(40);
        animeTable.getColumnModel().getColumn(0).setMaxWidth(55);
        animeTable.getColumnModel().getColumn(1).setPreferredWidth(210);
        animeTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        animeTable.getColumnModel().getColumn(3).setPreferredWidth(75);
        animeTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        animeTable.getColumnModel().getColumn(5).setPreferredWidth(110);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        animeTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        animeTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        animeTable.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);
        animeTable.getColumnModel().getColumn(5).setCellRenderer(centerRenderer);

        animeTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelectedRow();
            }
        });

        JScrollPane scrollPane = new JScrollPane(animeTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Daftar Anime"));
        return scrollPane;
    }

    private JPanel createFormPanel() {
        JPanel formContainer = new JPanel(new BorderLayout(0, 10));
        formContainer.setPreferredSize(new Dimension(320, 0));
        formContainer.setBorder(BorderFactory.createTitledBorder("Kelola Data Anime"));

        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        titleField = new JTextField(16);
        genreField = new JTextField(16);
        watchedField = new JTextField(16);
        totalField = new JTextField(16);
        scoreField = new JTextField(16);
        statusCombo = new JComboBox<>(Anime.VALID_STATUSES);

        int row = 0;
        addFormRow(fieldsPanel, gbc, row++, "Judul Anime:", titleField);
        addFormRow(fieldsPanel, gbc, row++, "Genre:", genreField);
        addFormRow(fieldsPanel, gbc, row++, "Episode Ditonton:", watchedField);
        addFormRow(fieldsPanel, gbc, row++, "Total Episode:", totalField);
        addFormRow(fieldsPanel, gbc, row++, "Skor (1-10):", scoreField);
        addFormRow(fieldsPanel, gbc, row++, "Status:", statusCombo);

        JLabel hintLabel = new JLabel("<html><i>*Catatan: Jika Episode Ditonton = Total Episode,<br>status otomatis menjadi Completed.</i></html>");
        hintLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hintLabel.setForeground(new Color(90, 95, 105));
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        fieldsPanel.add(hintLabel, gbc);

        formContainer.add(fieldsPanel, BorderLayout.NORTH);

        JPanel buttonsPanel = new JPanel(new GridBagLayout());
        GridBagConstraints btnGbc = new GridBagConstraints();
        btnGbc.insets = new Insets(4, 6, 4, 6);
        btnGbc.fill = GridBagConstraints.HORIZONTAL;
        btnGbc.weightx = 1.0;

        JButton addButton = new JButton("Tambah");
        addButton.setBackground(new Color(46, 81, 162));
        addButton.setForeground(Color.WHITE);
        addButton.addActionListener(e -> handleCreate());

        JButton updateButton = new JButton("Perbarui");
        updateButton.addActionListener(e -> handleUpdate());

        JButton deleteButton = new JButton("Hapus");
        deleteButton.setForeground(new Color(180, 40, 40));
        deleteButton.addActionListener(e -> handleDelete());

        JButton resetButton = new JButton("Reset Form");
        resetButton.addActionListener(e -> clearForm());

        JButton saveCsvButton = new JButton("Simpan CSV");
        saveCsvButton.addActionListener(e -> handleManualSaveCsv());

        JButton loadCsvButton = new JButton("Muat CSV");
        loadCsvButton.addActionListener(e -> handleManualLoadCsv());

        btnGbc.gridx = 0; btnGbc.gridy = 0;
        buttonsPanel.add(addButton, btnGbc);
        btnGbc.gridx = 1; btnGbc.gridy = 0;
        buttonsPanel.add(updateButton, btnGbc);

        btnGbc.gridx = 0; btnGbc.gridy = 1;
        buttonsPanel.add(deleteButton, btnGbc);
        btnGbc.gridx = 1; btnGbc.gridy = 1;
        buttonsPanel.add(resetButton, btnGbc);

        btnGbc.gridx = 0; btnGbc.gridy = 2;
        buttonsPanel.add(saveCsvButton, btnGbc);
        btnGbc.gridx = 1; btnGbc.gridy = 2;
        buttonsPanel.add(loadCsvButton, btnGbc);

        formContainer.add(buttonsPanel, BorderLayout.SOUTH);
        return formContainer;
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0.35;
        panel.add(new JLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(comp, gbc);
    }

    private JPanel createBottomStatsPanel() {
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 215, 220)),
                BorderFactory.createEmptyBorder(8, 4, 2, 4)
        ));

        statsLabel = new JLabel("Total Anime: 0  |  Completed: 0  |  Mean Score: 0.00");
        statsLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statsLabel.setForeground(new Color(40, 45, 55));
        bottomPanel.add(statsLabel, BorderLayout.WEST);

        JLabel fileInfoLabel = new JLabel("File CSV: " + CSV_FILE_PATH);
        fileInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        fileInfoLabel.setForeground(new Color(100, 105, 115));
        bottomPanel.add(fileInfoLabel, BorderLayout.EAST);

        return bottomPanel;
    }

    // Muat data dari CSV saat aplikasi dirun
    private void loadDataOnStartup() {
        try {
            manager.loadFromCsv();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal membaca file " + CSV_FILE_PATH + ": " + ex.getMessage(),
                    "Error I/O", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Angka pada " + CSV_FILE_PATH + " tidak valid: " + ex.getMessage(),
                    "Error Format Angka", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    "Format data di " + CSV_FILE_PATH + " tidak valid: " + ex.getMessage(),
                    "Error Format Data", JOptionPane.ERROR_MESSAGE);
        }
        refreshTable();
        updateStats();
    }

    // Isi form otomatis saat salah satu baris di tabel diklik
    private void populateFormFromSelectedRow() {
        int selectedRow = animeTable.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }
        int id = (int) tableModel.getValueAt(selectedRow, 0);
        Anime anime = manager.findById(id);
        if (anime == null) {
            return;
        }
        selectedAnimeId = anime.getId();
        titleField.setText(anime.getTitle());
        genreField.setText(anime.getGenre());
        watchedField.setText(String.valueOf(anime.getWatchedEpisodes()));
        totalField.setText(String.valueOf(anime.getTotalEpisodes()));
        scoreField.setText(String.valueOf(anime.getScore()));
        statusCombo.setSelectedItem(anime.getStatus());
    }

    // nge-cek input angka, lalu simpan ke list & CSV
    private void handleCreate() {
        try {
            String title = titleField.getText();
            String genre = genreField.getText();
            int watched = Integer.parseInt(watchedField.getText().trim());
            int total = Integer.parseInt(totalField.getText().trim());
            int score = Integer.parseInt(scoreField.getText().trim());
            String status = (String) statusCombo.getSelectedItem();

            manager.addAnime(title, genre, watched, total, score, status);
            refreshTable();
            updateStats();
            clearForm();
            JOptionPane.showMessageDialog(this, "Anime berhasil ditambahkan!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Episode dan Skor harus berupa angka bulat yang valid!",
                    "Input Angka Tidak Valid", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Gagal", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal menyimpan ke CSV: " + ex.getMessage(),
                    "Error I/O", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ubah data anime yang dipilih di tabel
    private void handleUpdate() {
        if (selectedAnimeId == -1) {
            JOptionPane.showMessageDialog(this,
                    "Pilih baris anime di tabel terlebih dahulu untuk diperbarui.",
                    "Belum Ada Pilihan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            String title = titleField.getText();
            String genre = genreField.getText();
            int watched = Integer.parseInt(watchedField.getText().trim());
            int total = Integer.parseInt(totalField.getText().trim());
            int score = Integer.parseInt(scoreField.getText().trim());
            String status = (String) statusCombo.getSelectedItem();

            manager.updateAnime(selectedAnimeId, title, genre, watched, total, score, status);
            refreshTable();
            updateStats();
            clearForm();
            JOptionPane.showMessageDialog(this, "Data anime berhasil diperbarui!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Episode dan Skor harus berupa angka bulat yang valid!",
                    "Input Angka Tidak Valid", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Gagal", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal menyimpan perubahan ke CSV: " + ex.getMessage(),
                    "Error I/O", JOptionPane.ERROR_MESSAGE);
        }
    }

    // konfirmasi buat user sebelum menghapus dari list & CSV
    private void handleDelete() {
        if (selectedAnimeId == -1) {
            JOptionPane.showMessageDialog(this,
                    "Pilih baris anime di tabel terlebih dahulu untuk dihapus.",
                    "Belum Ada Pilihan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus anime \"" + titleField.getText().trim() + "\"?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            manager.deleteAnime(selectedAnimeId);
            refreshTable();
            updateStats();
            clearForm();
            JOptionPane.showMessageDialog(this, "Anime berhasil dihapus!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal memperbarui file CSV: " + ex.getMessage(),
                    "Error I/O", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleManualSaveCsv() {
        try {
            manager.saveToCsv();
            JOptionPane.showMessageDialog(this,
                    "Seluruh data berhasil disimpan ke " + CSV_FILE_PATH,
                    "Simpan CSV Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal menyimpan file CSV: " + ex.getMessage(),
                    "Error I/O", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleManualLoadCsv() {
        try {
            manager.loadFromCsv();
            refreshTable();
            updateStats();
            clearForm();
            JOptionPane.showMessageDialog(this,
                    "Data berhasil dimuat ulang dari " + CSV_FILE_PATH,
                    "Muat CSV Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal membaca file CSV: " + ex.getMessage(),
                    "Error I/O", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Angka pada file CSV tidak valid: " + ex.getMessage(),
                    "Error Format Angka", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    "Isi file CSV tidak valid: " + ex.getMessage(),
                    "Error Format Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        String query = searchField.getText();
        String statusFilter = (String) filterStatusCombo.getSelectedItem();
        ArrayList<Anime> filtered = manager.filterAnime(query, statusFilter);

        for (Anime a : filtered) {
            tableModel.addRow(new Object[]{
                a.getId(),
                a.getTitle(),
                a.getGenre(),
                a.getEpisodeDisplay(),
                a.getScore(),
                a.getStatus()
            });
        }
    }

    private void updateStats() {
        int total = manager.getTotalCount();
        int completed = manager.getCompletedCount();
        double meanScore = manager.getMeanScore();
        statsLabel.setText(String.format(
                "Total Anime: %d  |  Completed: %d  |  Mean Score: %.2f",
                total, completed, meanScore
        ));
    }

    private void clearForm() {
        selectedAnimeId = -1;
        titleField.setText("");
        genreField.setText("");
        watchedField.setText("");
        totalField.setText("");
        scoreField.setText("");
        statusCombo.setSelectedIndex(0);
        animeTable.clearSelection();
    }
}
