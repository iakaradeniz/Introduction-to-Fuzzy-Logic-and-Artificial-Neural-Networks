package fuzzylogic;

import net.sourceforge.jFuzzyLogic.FIS;
import java.io.File;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

public class MicrowaveFuzzyTester {
    public static void main(String[] args) {
        //FCL dosyasını arama
    	String projectRoot = System.getProperty("user.dir");
    	String fileName = Paths.get(projectRoot, "src", "microwave.fcl").toString();
        File file = new File(fileName);
        if (file.exists()) {
            System.out.println("FCL dosyası bulundu: " + file.getAbsolutePath());
        } else {
            System.err.println("Hata: FCL dosyası bulunamadı!");
            System.err.println(" Denenen konum: " + file.getAbsolutePath());
            return;
        }

        //FCL dosyasını yükle
        FIS fis = FIS.load(file.getAbsolutePath(), true);
        if (fis == null) {
            System.err.println(" HATA: FIS yüklenemedi! Sözdizimi hatası olabilir.");
            return;
        }
        System.out.println("\n FCL dosyası başarıyla yüklendi.\n");

     //test senaryoları
        List<double[]> tests = Arrays.asList(
            // --- Geçerli aralık içi testler ---
            new double[]{10, 30},   // Soğuk ve kuru (minimum nem) → VeryHigh
            new double[]{10, 60},   // Soğuk ve maksimum nem → Medium
            new double[]{25, 45},   // Ilık ve orta nem → Medium
            new double[]{45, 30},   // Ilık ve kuru → High
            new double[]{45, 60},   // Ilık ve nemli → Low
            new double[]{80, 30},   // Sıcak ve kuru → Medium
            new double[]{80, 60},   // Sıcak ve nemli → VeryLow

            // --- Sınır değer testleri ---
            new double[]{0, 30},    // En soğuk ürün, minimum nem
            new double[]{100, 60},  // En sıcak ürün, maksimum nem
            new double[]{0, 60},    // Soğuk ürün, nemli ortam
            new double[]{100, 30},  // Sıcak ürün, kuru ortam

            // --- Sınır dışı testler (robustness) ---
            new double[]{50, 20},   // Nem çok düşük → clamp 30
            new double[]{50, 70},   // Nem çok yüksek → clamp 60
            new double[]{-10, 40},  // Negatif ürün sıcaklığı
            new double[]{120, 40},  // Gereğinden büyük ürün sıcaklığı
            new double[]{50, -10},  // Nem negatif
            new double[]{50, 120},  // Nem aşırı yüksek
            new double[]{-100, -100}, 
            new double[]{200, 200}
        );


        //Test sonuçlarını yazdır
        System.out.println("ProductTemp | Humidity | -> OvenTemp | Durum");
        System.out.println("----------------------------------------------");

        for (double[] t : tests) {
            double temp = t[0];
            double hum = t[1];
            boolean outOfRange = (temp < 0 || temp > 100 || hum < 0 || hum > 100);

            fis.setVariable("ProductTemp", temp);
            fis.setVariable("Humidity", hum);
            fis.evaluate();

            double oven = fis.getVariable("OvenTemp").getValue();
            String note = outOfRange ? " Sınır dışı" : " Normal";

            System.out.printf("%10.1f°C | %8.1f%% | -> %8.2f°C | %s%n", temp, hum, oven, note);
        }

        //Kapanış bilgisi
        System.out.println("\n Tüm testler başarıyla tamamlandı.");
        
    }
}
