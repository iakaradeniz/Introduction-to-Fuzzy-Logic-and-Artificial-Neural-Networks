package fuzzylogic;

import net.sourceforge.jFuzzyLogic.FIS;
import net.sourceforge.jFuzzyLogic.rule.Variable;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class DatasetGenerator {

    // ---------- AYARLAR ----------
    // Ödevde belirtilen satır sayısı [cite: 218]
    static final int NUM_SAMPLES = 4000;
    
    // Eğitim/Test Oranı (%75 - %25) [cite: 219]
    static final double TRAIN_RATIO = 0.75; 

    // Tekrarlanabilirlik için Sabit Tohum (Seed)
    // Bunu değiştirmeyin, böylece her çalıştırışta aynı "rastgele" seti alırsınız.
    static final long SEED = 987654321L; 

    // Girdi Aralıkları 
    static final double TEMP_MIN = 0.0;
    static final double TEMP_MAX = 100.0;
    static final double HUM_MIN = 30.0;
    static final double HUM_MAX = 60.0;

    // FCL Dosya Yolu
    static final String FCL_FILENAME = "microwave.fcl";

    public static void main(String[] args) {
        System.out.println(">>> Veri Seti Oluşturucu Başlatıldı (HAM VERİ MODU) <<<");

        // 1. FCL Dosyasını Bul ve Yükle
        String projectRoot = System.getProperty("user.dir");
        String fclPath = Paths.get(projectRoot, "src", FCL_FILENAME).toString();
        File fclFile = new File(fclPath);

        if (!fclFile.exists()) {
            System.err.println("HATA: FCL dosyası bulunamadı -> " + fclPath);
            return;
        }

        FIS fis = FIS.load(fclFile.getAbsolutePath(), true);
        if (fis == null) {
            System.err.println("HATA: FIS yüklenemedi (Sözdizimi hatası olabilir).");
            return;
        }
        System.out.println("-> Model başarıyla yüklendi.");

        // 2. Rastgele Veri Üretimi
        // Seed kullanımı sayesinde veriler rastgele ama tutarlıdır.
        Random rnd = new Random(SEED);
        List<String> dataRows = new ArrayList<>(NUM_SAMPLES);

        System.out.println("-> 4000 Satır ham veri üretiliyor...");

        for (int i = 0; i < NUM_SAMPLES; i++) {
            // Belirtilen aralıklarda rastgele değer üret (double hassasiyeti)
            double inputTemp = uniform(rnd, TEMP_MIN, TEMP_MAX);
            double inputHum = uniform(rnd, HUM_MIN, HUM_MAX);

            // Fuzzy Sisteme Ver
            fis.setVariable("ProductTemp", inputTemp);
            fis.setVariable("Humidity", inputHum);
            fis.evaluate();

            // Çıktıyı Al (Ham COG değeri)
            Variable outVar = fis.getVariable("OvenTemp");
            double outputOven = outVar.getValue();

            // NaN kontrolü (Model hatasına karşı güvenlik)
            if (Double.isNaN(outputOven)) {
                outputOven = 120.0; // Varsayılan min değer
            }

            // Veriyi String'e çevir (US Locale ile nokta kullanarak)
            // Örn: 23.456,45.123,180.567
            String csvLine = String.format(Locale.US, "%.5f,%.5f,%.5f", inputTemp, inputHum, outputOven);
            dataRows.add(csvLine);
        }

        // 3. Karıştırma (Shuffling) [cite: 219]
        // Verilerin sırasını tamamen rastgele hale getiriyoruz.
        System.out.println("-> Veriler karıştırılıyor (Shuffling)...");
        Collections.shuffle(dataRows, rnd);

        // 4. Veriyi Bölme (%75 Eğitim, %25 Test)
        int trainCount = (int) (NUM_SAMPLES * TRAIN_RATIO); // 3000
        
        List<String> allData = new ArrayList<>(dataRows);
        List<String> trainData = dataRows.subList(0, trainCount);
        List<String> testData = dataRows.subList(trainCount, NUM_SAMPLES);

        // 5. Dosyalara Yazma (Header ekleyerek)
        String header = "ProductTemp,Humidity,OvenTemp"; // Sütun isimleri
        
        try {
            saveToCsv("dataset_full.csv", header, allData);
            saveToCsv("dataset_train.csv", header, trainData);
            saveToCsv("dataset_test.csv", header, testData);

            System.out.println("\n>>> İŞLEM TAMAMLANDI <<<");
            System.out.println("1. dataset_full.csv  : " + allData.size() + " satır (Tümü)");
            System.out.println("2. dataset_train.csv : " + trainData.size() + " satır (Eğitim)");
            System.out.println("3. dataset_test.csv  : " + testData.size() + " satır (Test)");
            System.out.println("Dosyalar proje ana dizininde oluşturuldu.");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // --- YARDIMCI METOTLAR ---

    // Belirli aralıkta düzgün dağılımlı random sayı
    private static double uniform(Random rnd, double min, double max) {
        return min + rnd.nextDouble() * (max - min);
    }

    // CSV dosyasına yazma fonksiyonu
    private static void saveToCsv(String fileName, String header, List<String> lines) throws IOException {
        try (PrintWriter writer = new PrintWriter(new BufferedWriter(new FileWriter(fileName)))) {
            // Önce başlığı yaz
            writer.println(header);
            // Sonra verileri yaz
            for (String line : lines) {
                writer.println(line);
            }
        }
    }
}