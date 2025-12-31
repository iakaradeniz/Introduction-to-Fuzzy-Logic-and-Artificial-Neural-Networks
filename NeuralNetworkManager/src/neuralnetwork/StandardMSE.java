package neuralnetwork;
import org.neuroph.core.learning.error.ErrorFunction;
import java.io.Serializable;

public class StandardMSE implements ErrorFunction, Serializable {

    private static final long serialVersionUID = 1L;
    private transient double totalError;
    private transient float patternCount;

    public StandardMSE() {
        reset();
    }

    @Override
    public double[] addPatternError(double[] predictedOutput, double[] targetOutput) {
        double[] patternError = new double[targetOutput.length];

        for (int i = 0; i < predictedOutput.length; i++) {
            patternError[i] = predictedOutput[i] - targetOutput[i];
            // Hataların karesini topla
            totalError += patternError[i] * patternError[i];
        }

        patternCount++;
        return patternError;
    }

    @Override
    public void reset() {
        totalError = 0d;
        patternCount = 0;
    }

    @Override
    public double getTotalError() {
        // Neuroph orjinalinde burası: return totalError / (2 * patternCount);
        // Bizim istediğimiz (Standart MSE):
        if (patternCount == 0) return 0;
        return totalError / patternCount;
    }
}