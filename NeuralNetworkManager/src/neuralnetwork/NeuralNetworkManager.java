package neuralnetwork;
import org.neuroph.core.NeuralNetwork;
import org.neuroph.core.data.DataSet;
import org.neuroph.core.data.DataSetRow;
import org.neuroph.core.learning.LearningRule;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.nnet.learning.BackPropagation;
import org.neuroph.nnet.learning.MomentumBackpropagation;
import org.neuroph.util.TransferFunctionType;


public class NeuralNetworkManager {
	
	//DataSet
	private DataSet fullData;
	
    // Normalization Constants
    private static final double MIN_IN1 = 0;     // Product Temp
    private static final double MAX_IN1 = 100;

    private static final double MIN_IN2 = 30;    // Humidity
    private static final double MAX_IN2 = 60;

    private static final double MIN_OUT = 120;   // OvenTemp
    private static final double MAX_OUT = 230;

    // Training Parameters
    private int maxEpoch;
    private double minError;
    private double learningRate;
    private double momentum;
    private TransferFunctionType transferType;
    private int[] topology;

    public NeuralNetworkManager(int epoch, double error, double lr, double momentum, TransferFunctionType transferType, int[] topology ) {
        this.maxEpoch = epoch;
        this.minError = error;
        this.learningRate = lr;
        this.momentum = momentum;
        this.transferType = transferType;
        this.topology = topology;
        //DataSet Load
        this.fullData = loadDataset("dataset_full.csv");
        //Normalization
        normalizeDataset(this.fullData);
    }
    
    //TRAINING
    public void train(boolean useMomentum) {

     System.out.println("\n--- Eğitim Başlıyor | Momentum: " + (useMomentum ? "Açık" : "Kapalı") + " ---");

     // Veri hazırlığı
     DataSet[] dataSets = preprocessDataset();
     DataSet trainSet = dataSets[0];
     DataSet testSet  = dataSets[1];

     // Model 
     MultiLayerPerceptron mlp =
             new MultiLayerPerceptron(transferType, topology);

     // Öğrenme kuralı(momentumlu veya momentumsuz)
     LearningRule rule = configureLearningRule(mlp, useMomentum);

     // Doğru tipe cast et
     BackPropagation bp;
     if (useMomentum)
         bp = (MomentumBackpropagation) rule;
     else
         bp = (BackPropagation) rule;

     // Eğitim
     mlp.learn(trainSet);
     System.out.println("Eğitim tamamlandı.");

     // Train MSE
     double trainError = bp.getTotalNetworkError();
     System.out.println("Eğitim Hatası (MSE): " + trainError);

     // Test MSE
     double testError = calcMSE(mlp, testSet);
     System.out.println("Test Hatası (MSE): " + testError);
 }


    
    // EPOCH DISPLAY TRAINING
    public void trainWithEpochDisplay() {

        System.out.println("\n--- Epoch Gösterimli Eğitim Başlıyor ---");

        DataSet[] dataSets = preprocessDataset();
        DataSet trainSet = dataSets[0];
        DataSet testSet = dataSets[1];

        // Model
        MultiLayerPerceptron mlp =
                new MultiLayerPerceptron(transferType,topology);

        BackPropagation bp = new BackPropagation();
        bp.setErrorFunction(new StandardMSE());
        bp.setLearningRate(learningRate);
        bp.setMaxIterations(1);
        bp.setMaxError(minError);
        mlp.setLearningRule(bp);

        // MANUAL EPOCH LOOP
        for (int epoch = 1; epoch <= maxEpoch; epoch++) {

            bp.doLearningEpoch(trainSet);

            double trainError = bp.getTotalNetworkError();
            double testError = calcMSE(mlp, testSet);

            System.out.println("Epoch " + epoch +
                    "  Train MSE: " + String.format("%.6f", trainError) +
                    "  Test MSE: " + String.format("%.6f", testError));
        }

        System.out.println("Eğitim tamamlandı.");
    }




    // =========================================================
    // SINGLE TEST (Prediction)
    // =========================================================
    public void trainAndSingleTest(double temp, double hum, double momentum) {

        System.out.println("\n--- Momentumlu Eğitim + Tekli Test Başlıyor ---");

        DataSet[] dataSets=preprocessDataset();
        DataSet trainSet = dataSets[0];
        

        //Model
        MultiLayerPerceptron mlp =
                new MultiLayerPerceptron(transferType,topology);
        LearningRule rule = configureLearningRule(mlp, true);
        MomentumBackpropagation mbp = (MomentumBackpropagation) rule;

        //Train
        mlp.learn(trainSet);
        System.out.println("Eğitim tamamlandı.");

        //Normalization for Test
        double normT = (temp - MIN_IN1) / (MAX_IN1 - MIN_IN1);
        double normH = (hum - MIN_IN2) / (MAX_IN2 - MIN_IN2);

        //Prediction
        mlp.setInput(normT, normH);
        mlp.calculate();

        double outputNorm = mlp.getOutput()[0];

        //Denormalization
        double result = outputNorm * (MAX_OUT - MIN_OUT) + MIN_OUT;
       
        System.out.println("Test Sonucu");
        System.out.println(
                "\nGirdi: Temp=" + temp + "  Hum=" + hum +
                " → Tahmini Fırın Sıcaklığı:: " + result
        );
    }




    // =========================================================
    // K-FOLD CROSS VALIDATION
    // =========================================================
    public void kFoldCrossValidation(int k) {

        System.out.println("\n--- K-Fold Başladı (" + k + "-Fold) ---");

        fullData.shuffle();
        int foldSize = fullData.size() / k;

        double totalTrain = 0;
        double totalTest = 0;

        for (int i = 0; i < k; i++) {

            DataSet train = new DataSet(2, 1);
            DataSet test = new DataSet(2, 1);

            for (int j = 0; j < fullData.size(); j++) {
                if (j >= i * foldSize && j < (i + 1) * foldSize)
                    test.add(fullData.getRowAt(j));
                else
                    train.add(fullData.getRowAt(j));
            }

            MultiLayerPerceptron mlp =
                    new MultiLayerPerceptron(transferType,topology );
            LearningRule rule = configureLearningRule(mlp, true);
            MomentumBackpropagation mbp = (MomentumBackpropagation) rule;
            
            mlp.learn(train);

            double trainError = mbp.getTotalNetworkError();
            double testError = calcMSE(mlp, test);

            totalTrain += trainError;
            totalTest += testError;

            System.out.println("Fold " + (i + 1) +
                    "  Train MSE: " + trainError +
                    "  Test MSE: " + testError);
        }

        System.out.println("--------------------------------");
        System.out.println("Ortalama Train MSE: " + (totalTrain / k));
        System.out.println("Ortalama Test MSE: " + (totalTest / k));
    }

    public LearningRule configureLearningRule(NeuralNetwork network, boolean useMomentum) {
        
        // Eğer Momentum kullanılacaksa
        if (useMomentum) {
            MomentumBackpropagation mbp = new MomentumBackpropagation();
            mbp.setErrorFunction(new StandardMSE());
            mbp.setLearningRate(this.learningRate); 
            mbp.setMomentum(this.momentum);
            mbp.setMaxIterations(this.maxEpoch);   
            mbp.setMaxError(this.minError);     
            network.setLearningRule(mbp);
            return mbp;
            
        } else {
            // Standart Geri Yayılım (Momentumsuz)
            BackPropagation bp = new BackPropagation();
            bp.setErrorFunction(new StandardMSE());
            bp.setLearningRate(this.learningRate);  
            bp.setMaxIterations(this.maxEpoch);    
            bp.setMaxError(this.minError);         
            network.setLearningRule(bp);
            return bp;
        }
    }
    
    public DataSet loadDataset(String file) {
        return DataSet.createFromFile(file, 2, 1, ",", true);
    }


    public void split75_25(DataSet full, DataSet train, DataSet test) {

        int split = (int) (full.size() * 0.75);

        for (int i = 0; i < full.size(); i++) {
            if (i < split)
                train.add(full.getRowAt(i));
            else
                test.add(full.getRowAt(i));
        }
    }


    public void normalizeDataset(DataSet ds) {

        for (DataSetRow row : ds.getRows()) {
            double[] in = row.getInput();
            double[] out = row.getDesiredOutput();

            in[0] = (in[0] - MIN_IN1) / (MAX_IN1 - MIN_IN1);
            in[1] = (in[1] - MIN_IN2) / (MAX_IN2 - MIN_IN2);

            if (out.length > 0)
                out[0] = (out[0] - MIN_OUT) / (MAX_OUT - MIN_OUT);

            row.setInput(in);
            row.setDesiredOutput(out);
        }
    }

    public double calcMSE(NeuralNetwork nn, DataSet set) {

        double sum = 0;

        for (DataSetRow row : set.getRows()) {
            nn.setInput(row.getInput());
            nn.calculate();

            double p = nn.getOutput()[0];
            double a = row.getDesiredOutput()[0];

            sum += (a - p) * (a - p);
        }

        return sum / set.size();
    }
    
    public DataSet[] preprocessDataset(){
    	//Dataset Shuffle
        this.fullData.shuffle();

        //Split
        DataSet trainSet = new DataSet(2, 1);
        DataSet testSet = new DataSet(2, 1);
        split75_25(this.fullData, trainSet, testSet);
        return new DataSet[]{trainSet, testSet};
    }
    
}
