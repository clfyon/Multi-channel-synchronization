package com.ultraposer.ultraposerlogger;

import android.util.Log;

import org.apache.commons.math3.complex.Complex;
import org.apache.commons.math3.transform.DftNormalization;
import org.apache.commons.math3.transform.FastFourierTransformer;
import org.apache.commons.math3.transform.TransformType;

import java.util.Arrays;

public class ZCSequence {

    /**
     * Computes the Discrete Fourier Transform (DFT) of a given sequence of Complex numbers.
     *
     * @param seq Input sequence of Complex numbers.
     * @return The DFT of the input sequence.
     */
    public static Complex[] computeDft(Complex[] seq, double sign) {
        int n = seq.length;
        Complex[] outseq = new Complex[n];
        for (int k = 0; k < n; k++) {
            double sumreal = 0;
            double sumimag = 0;
            for (int t = 0; t < n; t++) {
                double angle = 2 * Math.PI * t * k / n;
                double c = Math.cos(angle);
                double s = sign * Math.sin(angle);
                sumreal += seq[t].getReal() * c + seq[t].getImaginary() * s;
                sumimag += seq[t].getImaginary() * c - seq[t].getReal() * s;
            }
            if (sign == -1) {
                double a = 1.0 / n;
                outseq[k] = new Complex(sumreal * a, sumimag * a);
            } else {
                outseq[k] = new Complex(sumreal, sumimag);
            }
        }
        return outseq;
    }

    public static double[] reverseArray(double[] arr) {
        double[] reversed = new double[arr.length];
        for (int i = 0; i < arr.length; i++) {
            reversed[i] = arr[arr.length - i - 1];
        }
        return reversed;
    }

    public static double getMaxAbs(double[] arr) {
        double maxAbs = 0;
        for (double val : arr) {
            maxAbs = Math.max(maxAbs, Math.abs(val));
        }
        return maxAbs;
    }

    /**
     * Generates a padded Zadoff-Chu sequence.
     *
     * @param u          Root index of the Zadoff-Chu sequence.
     * @param len        Length of the Zadoff-Chu sequence.
     * @param paddedSize Desired padded size.
     * @return The padded Zadoff-Chu sequence.
     */
    public static Complex[] generatePadZCSeq(int u, int len, int paddedSize) {
        if (paddedSize < len) {
            Log.e("generatePadZCSeq", "Padded size too short");
            return null;
        }

        try {
            Complex[] zcOrgTrunc = zcSequenceGenerator(u, len);
            Complex[] zcFFT = computeDft(zcOrgTrunc, 1);

            Complex[] zcFFTPadded = new Complex[paddedSize];
            int half = (int) Math.ceil((float) len / 2.0);
            for (int i = 0; i < half; i++) {
                zcFFTPadded[i] = zcFFT[i];
            }
            Arrays.fill(zcFFTPadded, half, zcFFTPadded.length - half + 1, new Complex(0, 0));
            for (int i = half; i < zcFFT.length; i++) {
                zcFFTPadded[i + (zcFFTPadded.length - len)] = zcFFT[i];
            }

            FastFourierTransformer transformer = new FastFourierTransformer(DftNormalization.STANDARD);
            return transformer.transform(zcFFTPadded, TransformType.INVERSE);

        } catch (Exception e) {
            Log.e("generatePadZCSeq", "Error generating padded ZC sequence", e);

        }
        return null;
    }

    /**
     * Generates a Zadoff-Chu sequence.
     *
     * @param u      Root index of the Zadoff-Chu sequence.
     * @param seqLen Length of the Zadoff-Chu sequence.
     * @return The generated Zadoff-Chu sequence.
     */
    public static Complex[] zcSequenceGenerator(int u, int seqLen) {
        Complex[] ret = new Complex[seqLen];
        for (int i = 0; i < seqLen; i++) {
            ret[i] = new Complex(0, -1)
                    .multiply(Math.PI * (double) u * (double) i * (double) (i + 1)).divide((double) seqLen)
                    .exp();
        }
        return ret;
    }

    /**
     * Generates a carrier signal modulated by the given data.
     *
     * @param sampleRate  Sampling rate.
     * @param carrierFreq Frequency of the carrier signal.
     * @param sampleDur   Duration of the sample.
     * @param volumeConst Volume constant.
     * @return The generated carrier signal.
     */
    public static double[] generateCarrier(double sampleRate, double bandWidth, double carrierFreq, double sampleDur, double volumeConst) {
        int seqLength = (int) (bandWidth * sampleDur / sampleRate - 1);
        Complex[] data = generatePadZCSeq(1, seqLength, (int)sampleDur);

        double[] y = new double[(int) sampleDur];

        for (int i = 0; i < sampleDur; i++) {
            y[i] = volumeConst * (
                    Math.cos(2 * Math.PI * carrierFreq * i / sampleRate) * data[i % data.length].getReal()
                            - Math.sin(2 * Math.PI * carrierFreq * i / sampleRate) * data[i % data.length].getImaginary()
            );
        }
        return y;
    }


    public static double[] generateZCOFDM(double sampleFreq, double carrierFreq, double bandWidth, double chirpLenS){
        int num_samples = (int) (chirpLenS * sampleFreq);
        int seq_length = (int) (bandWidth * num_samples / sampleFreq - 1);
        Complex[] zc_baseband = zcSequenceGenerator(1, seq_length);

        Complex[] zcFFT = computeDft(zc_baseband, 1);
        int fft_size = num_samples - 1;
        int ofdm_center = (int) (fft_size * carrierFreq / sampleFreq);
        Complex[] ofdm_signal = new Complex[num_samples / 2];
        for (int i = 0; i< ofdm_signal.length; i++){
            ofdm_signal[i] = new Complex(0, 0);
        }

        for (int i = (ofdm_center - (seq_length - 1) / 2); i <= (ofdm_center + (seq_length - 1) / 2); i++) {
            ofdm_signal[i] = zcFFT[i-(ofdm_center - (seq_length - 1) / 2)];
        }

        Complex[] ofdm_fullband = new Complex[ofdm_signal.length * 2];

        for (int i = 0; i < ofdm_fullband.length; i++) {
            ofdm_fullband[i] = new Complex(0, 0);
        }

        for (int i = 0; i < ofdm_signal.length; i++) {
            ofdm_fullband[i + 1] = ofdm_signal[i];
            ofdm_fullband[ofdm_fullband.length - i - 1] = new Complex(ofdm_signal[i].getReal(), -1*ofdm_signal[i].getImaginary());;
        }
        for (int i = 0; i < ofdm_fullband.length; i++) {
            if (i%2 == 0) ofdm_fullband[i] = new Complex(0, 0);
        }
        Complex[] zcIFFT = computeDft(ofdm_fullband, -1);

        double[] zc_generate = new double[ofdm_fullband.length];
        for (int i = 0; i < zc_generate.length; i++) {
            zc_generate[i] = zcIFFT[i].getReal();
        }

        zc_generate = reverseArray(zc_generate);
        double maxAbs = getMaxAbs(zc_generate);
        for (int i = 0; i < zc_generate.length; i++) {
            zc_generate[i] = zc_generate[i] / maxAbs;
        }

        return zc_generate;
    }


}
