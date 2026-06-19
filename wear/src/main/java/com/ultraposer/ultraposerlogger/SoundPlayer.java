package com.ultraposer.ultraposerlogger;

import static com.ultraposer.ultraposerlogger.ZCSequence.generateCarrier;
import static com.ultraposer.ultraposerlogger.ZCSequence.generateZCOFDM;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.util.Log;

public class SoundPlayer {
    private static AudioTrack audioTrack;
    private static int sampleRate = 48000;

    // Hard code currently, need to move to the configuration
    private static double chirpLenS = 0.016;
    private static int numSamples = (int)(sampleRate*chirpLenS);
    //private static double chirpDuration = (double)(numSamples) / sampleRate;
    // Hard code currently, need to move to the configuration
    private double freqOfTone = 17000;
    private double carrierFreq = 20000;
    private double bandWidth = 4000;
    static double[] sample = new double[numSamples];
    private static String TAG = "SoundPlayer";
    private static int MAX_VOLUME = 30000;
    private static int volumeConst = 5000;

    SoundPlayer(int setSampleRate, String msg) {
        sampleRate=setSampleRate;
        if (msg.contains("Watch Ultrasound Doppler")){
            double[] sampleTone = GenerateTone(volumeConst);
            for (int i = 0; i< numSamples; i++) {
                sample[i] = sample[i] + sampleTone[i];
            }
        }

        if (msg.contains("Watch Ultrasound Range-Doppler")){
            //double[] sampleZC = generateCarrier(sampleRate, bandWidth, carrierFreq, (double)numSamples, volumeConst);
            double[] sampleZC = generateZCOFDM(sampleRate, carrierFreq, bandWidth, chirpLenS);
            for (int i = 0; i< numSamples; i++) {
                sample[i] = sample[i] + sampleZC[i];
            }
        }

        double maxAbsValue = findMaxAbsValue(sample);

        // Step 2: Normalize the array based on the maximum absolute value
        sample = normalizeArray(sample, maxAbsValue);

        audioTrack = new AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT, numSamples*2, AudioTrack.MODE_STATIC);
    }

    public double[] GenerateTone(double volumeConst) {
        double[] sample = new double[numSamples];
        for (int i = 0; i < numSamples; ++i) {
            sample[i] = Math.cos(2 * Math.PI * i / (sampleRate / freqOfTone)) * volumeConst;
        }
        return sample;
    }

    public static void PrepareSound(double[] samples) {

        byte generatedSound[] = new byte[2 * samples.length];
        Log.d(TAG, "PrepareSound: ");
        // convert to 16 bit pcm sound array
        // assumes the sample buffer is normalised.
        int idx = 0;
        for (final double dVal : samples) {
            // scale to maximum amplitude
            final short val = (short) ((dVal * MAX_VOLUME));
            // in 16 bit wav PCM, first byte is the low order byte
            generatedSound[idx++] = (byte) (val & 0x00ff);
            generatedSound[idx++] = (byte) ((val & 0xff00) >>> 8);

        }

        Log.d("prepareSound", "" +audioTrack.write(generatedSound, 0, generatedSound.length));
        audioTrack.setLoopPoints(0, generatedSound.length / 2, -1);
    }

    // Method to find the maximum absolute value in the array
    public static double findMaxAbsValue(double[] array) {
        double maxAbsValue = 0;
        for (double val : array) {
            if (Math.abs(val) > maxAbsValue) {
                maxAbsValue = Math.abs(val);
            }
        }
        return maxAbsValue;
    }

    // Method to normalize the array based on the maximum absolute value
    public static double[] normalizeArray(double[] array, double maxAbsValue) {
        double[] normalizedArray = new double[array.length];
        for (int i = 0; i < array.length; i++) {
            normalizedArray[i] = array[i] / maxAbsValue;
        }
        return normalizedArray;
    }

    public static void play() {
        //16 bit because it's supported by all phones
        PrepareSound(sample);
        audioTrack.play();
    }
    public void pause() {
        audioTrack.pause();
    }

    public static void stop() {
        audioTrack.stop();
        audioTrack.release();
    }
}
