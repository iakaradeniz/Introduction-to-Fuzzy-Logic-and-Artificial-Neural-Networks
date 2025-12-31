package fuzzylogic;

import net.sourceforge.jFuzzyLogic.FIS;
import net.sourceforge.jFuzzyLogic.FunctionBlock;
import net.sourceforge.jFuzzyLogic.plot.JFuzzyChart;
import net.sourceforge.jFuzzyLogic.rule.Variable;
import java.io.File;
import java.nio.file.Paths;
import java.util.Scanner;

public class MicrowaveMain {
    public static void main(String[] args) {
        // 1️ FCL dosyasını arama
        String projectRoot = System.getProperty("user.dir");
        String fileName = Paths.get(projectRoot, "src", "microwave.fcl").toString();
        File file = new File(fileName);

        if (file.exists()) {
            System.out.println("FCL dosyası bulundu: " + file.getAbsolutePath());
        } else {
            System.err.println("Hata: FCL dosyası bulunamadı!");
            System.err.println("Denenen konum: " + file.getAbsolutePath());
            return;
        }

        // 2️ FCL dosyasını yükle
        FIS fis = FIS.load(file.getAbsolutePath(), true);
        if (fis == null) {
            System.err.println("HATA: FIS yüklenemedi! Sözdizimi hatası olabilir.");
            return;
        }

        System.out.println("\nFCL dosyası başarıyla yüklendi.\n");

        // 3️ Kullanıcıdan girişleri al
        Scanner input = new Scanner(System.in);
        System.out.print("Ürün sıcaklığını girin (°C): ");
        double productTemp = input.nextDouble();

        System.out.print("Nem değerini girin (%): ");
        double humidity = input.nextDouble();
        input.close();

        // 4️ Giriş değişkenlerini ayarla
        fis.setVariable("ProductTemp", productTemp);
        fis.setVariable("Humidity", humidity);

        // 5️ Fuzzy sistemi çalıştır
        fis.evaluate();

        // 6️ Çıkış değişkenini al ve yazdır
        Variable ovenTemp = fis.getVariable("OvenTemp");
        System.out.printf("\n Girdi -> Sıcaklık: %.2f°C, Nem: %.2f%%", productTemp, humidity);
        System.out.printf("\n Çıkış (OvenTemp): %.2f°C%n", ovenTemp.getValue());

        // 7️ Grafik gösterimi
        FunctionBlock fb = fis.getFunctionBlock(null);
        if (fb != null) {
            JFuzzyChart.get().chart(fb);
        }

        System.out.println("\nHesaplama tamamlandı.\n");
    }
}
