package neuralnetwork;
import java.awt.BasicStroke;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JFrame;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.neuroph.core.NeuralNetwork;
import org.neuroph.core.data.DataSet;
import org.neuroph.core.data.DataSetRow;
import org.neuroph.core.events.LearningEvent;
import org.neuroph.core.events.LearningEventListener;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.nnet.learning.MomentumBackpropagation;
import org.neuroph.util.TransferFunctionType;

public class NetworkTopologyAnalyzer {

    //Ara Katmanlar
    private static final int[][] TOPOLOGIES = {
            {8}, {32},
            {4,2}, {8,4}, {16,8}, {32,16},
            {16,8,4},{8,16,8}, {16,16,8}, {32,32,16}
    		
    };

    // Train ve Test grafik datasetleri
    private XYSeriesCollection trainCollection;
    private XYSeriesCollection testCollection;

    
    private final int logInterval = 25;
    public NetworkTopologyAnalyzer() {
        this.trainCollection = new XYSeriesCollection();
        this.testCollection = new XYSeriesCollection();
        
    }

    public void startAnalysis() {
    	System.out.println("==========================================================================================");
        System.out.println("                         10 FARKLI AĞ TOPOLOJİSİ ANALİZ RAPORU");
        System.out.println("==============================================================================================");
        System.out.printf("%-5s %-25s %-15s %-20s %-20s\n",
                "No", "Topoloji", "Süre (sn)", "Final Train MSE", "Final Test MSE");
        System.out.println("----------------------------------------------------------------------------------------------");

        DataSet full = DataSet.createFromFile("dataset_full.csv", 2, 1, ",", true);
        normalizeDataset(full);
        full.shuffle();

        int splitIndex = (int) (full.size() * 0.75);
        DataSet trainSet = new DataSet(2, 1);
        DataSet testSet = new DataSet(2, 1);

        for (int i = 0; i < full.size(); i++) {
            if (i < splitIndex) trainSet.add(full.getRowAt(i));
            else testSet.add(full.getRowAt(i));
        }

        int bestIndex = -1;
        double bestTest = Double.MAX_VALUE;

        for (int i = 0; i < TOPOLOGIES.length; i++) {

            String name = Arrays.toString(TOPOLOGIES[i]);
            XYSeries trainSeries = new XYSeries("Train " + name);
            XYSeries testSeries = new XYSeries("Test " + name);

            trainCollection.addSeries(trainSeries);
            testCollection.addSeries(testSeries);

            MultiLayerPerceptron net = createNetwork(TOPOLOGIES[i]);
            MomentumBackpropagation mbp = configureLearningRule(net);

            // Listener
            mbp.addListener(new LearningEventListener() {
                @Override
                public void handleLearningEvent(LearningEvent event) {
                    MomentumBackpropagation r = (MomentumBackpropagation) event.getSource();
                    int iter = r.getCurrentIteration();

                    if (iter == 1 || iter % logInterval == 0) {
                        double trainErr = r.getTotalNetworkError();
                        double testErr = calcMSE(net, testSet);

                        trainSeries.add(iter, trainErr);
                        testSeries.add(iter, testErr);
                    }
                }
            });

            long t1 = System.currentTimeMillis();
            net.learn(trainSet);
            long t2 = System.currentTimeMillis();

            double finalTrain = mbp.getTotalNetworkError();
            double finalTest = calcMSE(net, testSet);
            int lastIter = mbp.getCurrentIteration();

            trainSeries.add(lastIter, finalTrain);
            testSeries.add(lastIter, finalTest);

            System.out.printf("%-5d %-25s %-15.3f %-20.6f %-20.6f\n",
                    (i + 1), name, (t2 - t1) / 1000.0, finalTrain, finalTest);

            if (finalTest < bestTest) {
                bestTest = finalTest;
                bestIndex = i;
            }
        }

        System.out.println("==========================================================================================");
        System.out.println(" En İyi Model: #" + (bestIndex + 1) + "  Topoloji: " +
                Arrays.toString(TOPOLOGIES[bestIndex]) +
                "  Test MSE: " + bestTest);
        System.out.println("==========================================================================================");

        // İki ayrı grafik aç
        showSeparateGraphs();
    }

   
    private void showSeparateGraphs() {

        // --- TRAIN GRAPH ---
        JFreeChart trainChart = ChartFactory.createXYLineChart(
                "Train MSE", "Epoch", "Train MSE",
                trainCollection, PlotOrientation.VERTICAL, true, true, false
        );
        stylePlot(trainChart.getXYPlot(), trainCollection.getSeriesCount());

        JFrame trainFrame = new JFrame("Train MSE Grafiği");
        trainFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        trainFrame.add(new ChartPanel(trainChart));
        trainFrame.setSize(900, 600);
        trainFrame.setVisible(true);

        // --- TEST GRAPH ---
        JFreeChart testChart = ChartFactory.createXYLineChart(
                "Test MSE", "Epoch", "Test MSE",
                testCollection, PlotOrientation.VERTICAL, true, true, false
        );
        stylePlot(testChart.getXYPlot(), testCollection.getSeriesCount());

        JFrame testFrame = new JFrame("Test MSE Grafiği");
        testFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        testFrame.add(new ChartPanel(testChart));
        testFrame.setSize(900, 600);
        testFrame.setLocation(trainFrame.getX() + trainFrame.getWidth() + 20, trainFrame.getY());
        testFrame.setVisible(true);
    }

    

    private void stylePlot(XYPlot plot, int seriesCount) {
        plot.setBackgroundPaint(Color.white);
        plot.setDomainGridlinePaint(Color.lightGray);
        plot.setRangeGridlinePaint(Color.lightGray);

        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();

        for (int i = 0; i < seriesCount; i++) {
            renderer.setSeriesShapesVisible(i, false);
            renderer.setSeriesStroke(i, new BasicStroke(2.0f));
        }
        plot.setRenderer(renderer);
    }

    private MultiLayerPerceptron createNetwork(int[] hiddenLayers) {
        List<Integer> layers = new ArrayList<>();
        layers.add(2);
        for (int h : hiddenLayers) layers.add(h);
        layers.add(1);
        return new MultiLayerPerceptron(layers, TransferFunctionType.SIGMOID);
    }

    private MomentumBackpropagation configureLearningRule(MultiLayerPerceptron network) {
        MomentumBackpropagation mbp = new MomentumBackpropagation();
        mbp.setErrorFunction(new StandardMSE());
        mbp.setLearningRate(0.2);
        mbp.setMomentum(0.7);
        mbp.setMaxIterations(2000);
        mbp.setMaxError(0.00001);
        network.setLearningRule(mbp);
        return mbp;
    }

    private double calcMSE(NeuralNetwork net, DataSet set) {
        double sum = 0;
        for (DataSetRow row : set.getRows()) {
            net.setInput(row.getInput());
            net.calculate();
            double out = net.getOutput()[0];
            double d = row.getDesiredOutput()[0];
            sum += Math.pow(d - out, 2);
        }
        return sum / set.size();
    }

    private void normalizeDataset(DataSet ds) {
        final double MIN_IN1 = 0, MAX_IN1 = 100;
        final double MIN_IN2 = 30, MAX_IN2 = 60;
        final double MIN_OUT = 120, MAX_OUT = 230;

        for (DataSetRow row : ds.getRows()) {
            double[] in = row.getInput();
            double[] out = row.getDesiredOutput();

            in[0] = (in[0] - MIN_IN1) / (MAX_IN1 - MIN_IN1);
            in[1] = (in[1] - MIN_IN2) / (MAX_IN2 - MIN_IN2);
            out[0] = (out[0] - MIN_OUT) / (MAX_OUT - MIN_OUT);

            row.setInput(in);
            row.setDesiredOutput(out);
        }
    }
}
