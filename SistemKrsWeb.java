import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;


enum HariKuliah {
    SENIN,
    SELASA,
    RABU,
    KAMIS,
    JUMAT,
}
/**
 * Merepresentasikan data satu mata kuliah beserta jadwal dan bobot SKS-nya.
 */
class MataKuliah {
    String kode;
    String nama;
    int sks;
    HariKuliah hari;
    int jamMulai;
    int jamSelesai;
    
    /**
     * Menginisialisasi objek MataKuliah dengan informasi lengkap.
     *
     * @param kode       Kode unik mata kuliah
     * @param nama       Nama mata kuliah
     * @param sks        Jumlah satuan kredit semester
     * @param hari       Hari pelaksanaan kuliah
     * @param jamMulai   Jam mulai kuliah (format 24 jam, misal 8 atau 13)
     * @param jamSelesai Jam selesai kuliah (format 24 jam)
     */
 public MataKuliah(String kode, String nama, int sks, HariKuliah hari, int jamMulai, int jamSelesai) {
        this.kode = kode;
        this.nama = nama;
        this.sks = sks;
        this.hari = hari;
        this.jamMulai = jamMulai;
        this.jamSelesai = jamSelesai;
    }
}

/**
 * Merepresentasikan data mahasiswa aktif beserta batas dan daftar SKS yang diambil.
 */
class Mahasiswa {
    String nama = "Belum Diisi";
    String nim = "-";
    double ipLalu = 0.0;
    int maksSKS = 0;
    MataKuliah[] daftarKRS = new MataKuliah[12];
    int jumlahDiambil = 0;
}

public class SistemKrsWeb {
    static MataKuliah[] katalogMK = new MataKuliah[10];
    static Mahasiswa mhsAktif = new Mahasiswa();
    // =====================================================================
    // [ WIGUNA]: PENGISIAN DATA ARRAY KATALOG & LOG TERMINAL
    // =====================================================================
   static void inisialisasiKatalog() {
    // Jam dalam menit sejak 00.00 (08.30 = 510, 10.10 = 610)
    katalogMK[0] = new MataKuliah("24BSKE03X035", "Kimia (C)", 3, HariKuliah.SENIN, 510, 610);
    katalogMK[1] = new MataKuliah("24STEE03X034", "Pemrograman Komputer + Lab (C)", 3, HariKuliah.SENIN, 760, 910);
    katalogMK[2] = new MataKuliah("24BSFE03X036", "Fisika I (C)", 3, HariKuliah.RABU, 510, 660);
    katalogMK[3] = new MataKuliah("24UNDE03X011", "Bahasa Indonesia dan Tata Tulis Karya Ilmiah (C)", 2,
            HariKuliah.SELASA, 510, 610);
    katalogMK[4] = new MataKuliah("24STEE03X002", "Literasi Teknologi Informasi dan Komunikasi (C)", 3,
            HariKuliah.SELASA, 760, 860);
    katalogMK[5] = new MataKuliah("24UNDE03X004", "Bahasa Inggris (C)", 2, HariKuliah.SELASA, 860, 960);
    katalogMK[6] = new MataKuliah("24BSME03X037", "Kalkulus Variabel Tunggal (C)", 3, HariKuliah.KAMIS, 510, 660);
    katalogMK[7] = new MataKuliah("24STEE03X033", "Dasar Sistem Telekomunikasi + Lab (C)", 3, HariKuliah.KAMIS, 760,
            910);

    // Data uji bentrok: SENIN 10.00-11.40 beririsan dengan Kimia (08.30-10.10)
    katalogMK[8] = new MataKuliah("TEST001", "Uji Bentrok", 2, HariKuliah.SENIN, 600, 700);

    System.out.println("[LOG] Data katalog mata kuliah berhasil dimuat.");
}
    // =====================================================================
    // [ BONI]: LOGIKA VALIDASI KUOTA SKS & DETEKSI BENTROK JADWAL
    // =====================================================================
    static int hitungMaksSKS(double ip) {
        // CONTOH: Kondisi IP >= 3.00 sudah dibulatkan, lanjutkan untuk rentang IP di bawahnya
        if (ip >= 3.00) {
            return 24;
        }
        else if (ip >= 2.50) {
            return 21;
        }
        else if (ip >= 2.00) {
            return 18;
        } else {
            return 15;
        }
    }
        //  (Boni): Tambahkan else if (ip >= 2.50) -> 21, else if (ip >= 2.00) -> 18, dan else -> 15
    

    static int hitungTotalSKS(Mahasiswa mhs) {
        int total = 0;
        for (int i = 0 ; i < mhs.jumlahDiambil; i++)
            total += mhs.daftarKRS[i].sks;
        // (Boni): Gunakan perulangan for (int i = 0; i < mhs.jumlahDiambil; i++) untuk menjumlahkan mhs.daftarKRS[i].sks ke variabel total
        return total;
    }

    static String prosesTambahMK(Mahasiswa mhs, MataKuliah mkBaru) {
        // CONTOH: Pengecekan apakah profil sudah diisi
        if (mhs.maksSKS == 0) {
            return "ERROR: Silakan simpan profil dan IPS terlebih dahulu!";
        }

        // (Boni): 
        // 1. Cek duplikat mata kuliah (bandingkan mhs.daftarKRS[i].kode.equals(mkBaru.kode))
        for (int i = 0; i< mhs.jumlahDiambil ; i++){
            if (mhs.daftarKRS[i].kode.equals(mkBaru.kode)) {
                return "ERROR: Mata kuliah " + mkBaru.nama + " sudah diambil!";
                }
        }
        // 2. Cek batas SKS (jika hitungTotalSKS(mhs) + mkBaru.sks > mhs.maksSKS)
        if(hitungTotalSKS(mhs) + mkBaru.sks > mhs.maksSKS){
            return "ERROR: Total SKS melebihi batas maksimal (" + mhs.maksSKS + " SKS)!";
        } 
        // 3. Cek bentrok jadwal (jika mkLama.hari == mkBaru.hari && mkBaru.jamMulai < mkLama.jamSelesai && mkLama.jamMulai < mkBaru.jamSelesai)
       for (int i = 0; i < mhs.jumlahDiambil; i++) {
            MataKuliah mkLama = mhs.daftarKRS[i];
            if (mkLama.hari == mkBaru.hari &&
                mkBaru.jamMulai < mkLama.jamSelesai &&
                mkLama.jamMulai < mkBaru.jamSelesai) {
                return "ERROR: Jadwal bentrok dengan " + mkLama.nama + " pada hari " + mkLama.hari + "!";
            }
        }

        // 4. Cek kapasitas array, simpan mkBaru, dan tambah jumlahDiambil
        if (mhs.jumlahDiambil >= mhs.daftarKRS.length) {
            return "ERROR: Kapasitas daftar KRS sudah penuh!";
        }

        mhs.daftarKRS[mhs.jumlahDiambil] = mkBaru;
        mhs.jumlahDiambil++;

        return "SUKSES: Mata kuliah " + mkBaru.nama + " berhasil ditambahkan.";
    }

    static String prosesHapusMK(Mahasiswa mhs, String kodeMK) {
        int indexHapus = -1;

        // 1. Cari index kodeMK di mhs.daftarKRS
        for (int i = 0; i < mhs.jumlahDiambil; i++) {
            if (mhs.daftarKRS[i].kode.equals(kodeMK)) {
                indexHapus = i;
                break;
            }
        }

        if (indexHapus == -1) {
            return "ERROR: Mata kuliah dengan kode " + kodeMK + " tidak ditemukan di KRS.";
        }

        String namaMK = mhs.daftarKRS[indexHapus].nama;

        // 2. Geser elemen array ke kiri
        for (int i = indexHapus; i < mhs.jumlahDiambil - 1; i++) {
            mhs.daftarKRS[i] = mhs.daftarKRS[i + 1];
        }

        // 3. Kosongkan elemen terakhir dan kurangi jumlahDiambil
        mhs.daftarKRS[mhs.jumlahDiambil - 1] = null;
        mhs.jumlahDiambil--;

        return "SUKSES: Mata kuliah " + namaMK + " berhasil dihapus dari KRS.";
    }
        //  (Boni): Cari index kodeMK di mhs.daftarKRS, geser elemen array ke kiri, dan kurangi mhs.jumlahDiambil--
    public static void main(String[] args) throws IOException {
        inisialisasiKatalog();

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new StaticHtmlHandler());
        server.createContext("/api/data", new DataHandler());
        server.createContext("/api/profil", new ProfilHandler());
        server.createContext("/api/tambah", new TambahMKHandler());
        server.createContext("/api/hapus", new HapusMKHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("=== SERVER SISTEM KRS BERJALAN DI http://localhost:8080 ===");
        System.out.println("Tekan Ctrl + C untuk menghentikan server.");
    }

    static class StaticHtmlHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            byte[] response = Files.readAllBytes(Paths.get("index.html"));
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            OutputStream os = exchange.getResponseBody();
            os.write(response);
            os.close();
        }
    }

static class DataHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            StringBuilder json = new StringBuilder();
            json.append("{")
                .append("\"nama\":\"").append(escapeJson(mhsAktif.nama)).append("\",")
                .append("\"nim\":\"").append(escapeJson(mhsAktif.nim)).append("\",")
                .append("\"ipLalu\":").append(mhsAktif.ipLalu).append(",")
                .append("\"maksSKS\":").append(mhsAktif.maksSKS).append(",")
                .append("\"totalSKS\":").append(hitungTotalSKS(mhsAktif)).append(",")
                .append("\"katalog\":[");

            boolean firstKatalog = true;
            for (int i = 0; i < katalogMK.length; i++) {
                MataKuliah mk = katalogMK[i];
                if (mk != null) {
                    if (!firstKatalog) json.append(",");
                    json.append(String.format(
                        "{\"kode\":\"%s\",\"nama\":\"%s\",\"sks\":%d,\"hari\":\"%s\",\"jam\":\"%s - %s\"}",
                        escapeJson(mk.kode), escapeJson(mk.nama), mk.sks, mk.hari,
                        formatJam(mk.jamMulai), formatJam(mk.jamSelesai)
                    ));
                    firstKatalog = false;
                }
            }

            json.append("],\"krs\":[");
            boolean firstKrs = true;
            for (int i = 0; i < mhsAktif.jumlahDiambil; i++) {
                MataKuliah mk = mhsAktif.daftarKRS[i];
                if (mk != null) {
                    if (!firstKrs) json.append(",");
                    json.append(String.format(
                        "{\"kode\":\"%s\",\"nama\":\"%s\",\"sks\":%d,\"hari\":\"%s\",\"jam\":\"%s - %s\"}",
                        escapeJson(mk.kode), escapeJson(mk.nama), mk.sks, mk.hari,
                        formatJam(mk.jamMulai), formatJam(mk.jamSelesai)
                    ));
                    firstKrs = false;
                }
            }
            json.append("]}");

            kirimRespon(exchange, json.toString(), "application/json");
        }
    }
    

    static class ProfilHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String nama = ambilParam(query, "nama");
            String nim = ambilParam(query, "nim");
            String ipStr = ambilParam(query, "ip");

            try {
                double ip = Double.parseDouble(ipStr);
                if (ip < 0.0 || ip > 4.0) {
                    kirimRespon(exchange, "ERROR: Nilai IP harus berada di antara 0.00 hingga 4.00!", "text/plain");
                    return;
                }
                mhsAktif.nama = nama.isEmpty() ? "Mahasiswa" : nama;
                mhsAktif.nim = nim.isEmpty() ? "-" : nim;
                mhsAktif.ipLalu = ip;
                mhsAktif.maksSKS = hitungMaksSKS(ip);
                kirimRespon(exchange, "SUKSES: Profil disimpan. Kuota maksimal Anda adalah " + mhsAktif.maksSKS + " SKS.", "text/plain");
            } catch (NumberFormatException e) {
                kirimRespon(exchange, "ERROR: Format nilai IP tidak valid!", "text/plain");
            }
        }
    }

    static class TambahMKHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String kode = ambilParam(exchange.getRequestURI().getQuery(), "kode");
            MataKuliah ditemukan = null;

            for (int i = 0; i < katalogMK.length; i++) {
                if (katalogMK[i] != null && katalogMK[i].kode.equals(kode)) {
                    ditemukan = katalogMK[i];
                    break;
                }
            }

            String pesan = (ditemukan != null)
                ? prosesTambahMK(mhsAktif, ditemukan)
                : "ERROR: Kode mata kuliah tidak ditemukan di katalog.";
            kirimRespon(exchange, pesan, "text/plain");
        }
    }

    static class HapusMKHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String kode = ambilParam(exchange.getRequestURI().getQuery(), "kode");
            String pesan = prosesHapusMK(mhsAktif, kode);
            kirimRespon(exchange, pesan, "text/plain");
        }
    }

    static void kirimRespon(HttpExchange exchange, String teks, String contentType) throws IOException {
        byte[] bytes = teks.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    static String ambilParam(String query, String key) {
        if (query == null) return "";
        for (String param : query.split("&")) {
            String[] pair = param.split("=");
            if (pair.length == 2 && pair[0].equals(key)) {
                return URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    static String escapeJson(String teks) {
        if (teks == null) return "";
        return teks.replace("\\", "\\\\").replace("\"", "\\\"");
    }
    static String formatJam(int totalMenit) {
        int jam = totalMenit / 60;
        int menit = totalMenit % 60;
        return String.format("%02d:%02d", jam, menit);
    }
}

 
