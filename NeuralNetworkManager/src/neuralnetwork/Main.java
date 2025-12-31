package neuralnetwork;

import java.util.Scanner;

import org.neuroph.util.TransferFunctionType;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        int secim;

        // Varsayılan Eğitim Parametreleri
        int epoch = 1200;
        double minError = 0.0001;
        double learningRate = 0.2;
        double momentum = 0.7;
        TransferFunctionType transferType = TransferFunctionType.SIGMOID;
        int[] topology = {2, 32, 32, 16, 1};

        // Neural Network Manager nesnesi
        NeuralNetworkManager nn = new NeuralNetworkManager(epoch, minError, learningRate,momentum,transferType,topology);

        do {
            System.out.println("\n-------------------------------------------");
            System.out.println("YAPAY SİNİR AĞI PROJE MENÜSÜ");
            System.out.println("-------------------------------------------");
            System.out.println("1- Ağı Eğit ve Test Et (Momentumlu: " + momentum + ")");
            System.out.println("2- Ağı Eğit ve Test Et (Momentumsuz)");
            System.out.println("3- Ağı Eğit Epoch Göster (Momentumlu)");
            System.out.println("4- Ağı Eğit ve Tekli Test (Kullanıcı Verisi)");
            System.out.println("5- K-Fold Test (10-Fold)");
            System.out.println("0- Çıkış");
            System.out.print("Seçiminiz: ");
            secim = scanner.nextInt();

            switch (secim) {

                case 1:
                    nn.train(true);
                    break;

                case 2:
                    nn.train(false);
                    break;

                case 3:
                    nn.trainWithEpochDisplay();
                    break;

                case 4:
                    System.out.print("Sıcaklık Giriniz (0-100): ");
                    double temp = scanner.nextDouble();

                    System.out.print("Nem Giriniz (30-60): ");
                    double humidity = scanner.nextDouble();

                    nn.trainAndSingleTest(temp, humidity,momentum);
                    break;

                case 5:
                    nn.kFoldCrossValidation(10);
                    break;

                case 0:
                    System.out.println("Programdan çıkılıyor...");
                    break;

                default:
                    System.out.println("Geçersiz seçim!");
            }

        } while (secim != 0);

        scanner.close();
    }
}
