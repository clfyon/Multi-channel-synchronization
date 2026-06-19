package com.ultraposer.ultraposerlogger;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.wearable.DataClient.OnDataChangedListener;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.NodeClient;
import com.google.android.gms.wearable.Wearable;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import android.view.WindowManager;
import android.widget.Toast;

public class MainActivity extends Activity implements OnDataChangedListener {

private static final String TAG = "MainActivity";
    private String nodeId;

    // ----- Audio -----
    private AudioManager mAudioManager;
    private boolean builtInAudioAvailable;
    private boolean sonarEnabled = false;

    private AudioRecord mAudioRecorder = null;
    private String[] permissions = {Manifest.permission.RECORD_AUDIO};
    private String recordingCacheFileName;

    // State Variables
    private boolean isDataCollectionActive = false;
    private boolean isDataCollectionLogging = false;
    private boolean isAccelerometerLogging = false, isGyroscopeLogging = false, isAudioLogging = false;

    // Sensor Manager
    private SensorManager sensorManager;
    private Sensor accelerometerSensor, gyroscopeSensor;
    private SensorEventListener sensorEventListener;

    // Sample Rates
    private static final int AUDIO_SAMPLE_RATE_IN_HZ = 48000;
    private static final int ACCELEROMETER_SAMPLE_RATE_IN_HZ = 250;
    private static final int GYROSCOPE_SAMPLE_RATE_IN_HZ = 250;

    // Sample Periods
    private static final int ACCELEROMETER_SAMPLE_PERIOD_IN_US = 1000000 / ACCELEROMETER_SAMPLE_RATE_IN_HZ;
    private static final int GYROSCOPE_SAMPLE_PERIOD_IN_US = 1000000 / GYROSCOPE_SAMPLE_RATE_IN_HZ;

    private int TIME_LENGTH = 60 * 10;//60*10;
    private Queue<Double> accelerometerDataBuffer = new ArrayDeque<>(ACCELEROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3);
    private Queue<Long> accelerometerTimestampBuffer = new ArrayDeque<>(ACCELEROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1));

    private Queue<Double> gyroscopeDataBuffer = new ArrayDeque<>(GYROSCOPE_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3);
    private Queue<Long> gyroscopeTimestampBuffer = new ArrayDeque<>(GYROSCOPE_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1));


    // ----- Constants -----

    private static final int BUFFER_SIZE = 50;
    private static final int REQUEST_RECORD_AUDIO_PERMISSION = 200;
    private static final int REQUEST_BLUETOOTH_PERMISSIONS = 201;
    private static final UUID MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private static final String PATH = "/data_path";

    private int sampleRateInHz = 48000;
    private String receivedMSG;
    private long collectTime;
    private TextView statusTextView;
    private Button controlRecording;

    // ----- Threads and sockets -----
    private SocketMsgThread socketMsgThread;
    private SocketIMUThread socketIMUThread;
    private ServerSocket msgServerSocket;

    private Socket audioClientSocket;
    private Socket msgClientSocket;
    private ServerSocket audioServerSocket;
    private OutputStream audioStream;
    private Socket imuClientSocket;
    private ServerSocket imuServerSocket;
    private OutputStream imuStream;
    private PrintWriter imuWriter;

    private PowerManager.WakeLock mWakeLock;
    private int recordBufferSize;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


//        controlRecording = findViewById(R.id.controlRecording);
//        controlRecording.setEnabled(true);
//        // Set up button click listener for watch stop recording
//        controlRecording.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                if (isDataCollectionActive){
//                    isDataCollectionActive = false;
//                    isAccelerometerLogging=false;
//                    isGyroscopeLogging=false;
//                    isAudioLogging=false;
//                    sonarEnabled = false;
//                    sendMessage("STOP");
//                }
//            }
//        });

        ////////////////////////////////////////////////////////////////
//        Log.i(TAG, "IP");
//        String ipAddress = getIpAddress();
//        Log.i(TAG, ipAddress);
//        getNodeIdAndSendMessage(ipAddress);


        recordingCacheFileName = getExternalCacheDir().getAbsolutePath() + "/record_cache";
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Create server socket
        try {
            msgServerSocket = new ServerSocket(1234);
            audioServerSocket = new ServerSocket(12345);
            imuServerSocket = new ServerSocket(23456);
            Log.d(TAG, "Message Server Built!");
        } catch (IOException e) {
            e.printStackTrace();
        }

        socketMsgThread = new SocketMsgThread();
        socketMsgThread.start();


//        ListenFromPhoneStart listenFromPhoneStart = new ListenFromPhoneStart();
//        listenFromPhoneStart.start();

        mAudioManager = (AudioManager) getSystemService(AUDIO_SERVICE);

        int maxVolume = mAudioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int currentVolume = mAudioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
        Log.d("volume", "max: " + maxVolume + "  current:" + currentVolume);

        builtInAudioAvailable = checkBuiltInSpeakerAvailability();

        // Initialize sensors and listener

        sensorEventListener = new SensorDataListener();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);



    }

    @Override
    protected void onResume() {
        super.onResume();
        Wearable.getDataClient(this).addListener(this);
        sensorManager.registerListener(sensorEventListener, accelerometerSensor, ACCELEROMETER_SAMPLE_PERIOD_IN_US);
        sensorManager.registerListener(sensorEventListener, gyroscopeSensor, GYROSCOPE_SAMPLE_PERIOD_IN_US);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Wearable.getDataClient(this).removeListener(this);
        sensorManager.unregisterListener(sensorEventListener);
    }

    @Override
    public void onDataChanged(DataEventBuffer dataEventBuffer) {
        Log.d(TAG, "onDataChanged: " + dataEventBuffer);
    }

    private String getIpAddress() {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wifiManager != null) {
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            int ipAddress = wifiInfo.getIpAddress();
            return String.format("%d.%d.%d.%d",
                    (ipAddress & 0xff),
                    (ipAddress >> 8 & 0xff),
                    (ipAddress >> 16 & 0xff),
                    (ipAddress >> 24 & 0xff));
        }
        return null;
    }

    private void getNodeIdAndSendMessage(String message) {
        NodeClient nodeClient = Wearable.getNodeClient(this);
        nodeClient.getConnectedNodes().addOnSuccessListener(new OnSuccessListener<List<Node>>() {
            @Override
            public void onSuccess(List<Node> nodes) {
                Log.i(TAG, Integer.toString(nodes.size()));
                if (!nodes.isEmpty()) {
                    nodeId = nodes.get(0).getId();
                    Log.i(TAG, nodeId.toString());
                    sendMessageToPhone(nodeId, message);
                }
            }
        });
    }

    private boolean checkBuiltInSpeakerAvailability() {
        for (AudioDeviceInfo info : mAudioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
            if (info.getType() == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
                return true;

        return false;
    }


    private void sendMessageToPhone(String nodeID, String message) {


        Task<Integer> sendMessageTask = Wearable.getMessageClient(this).sendMessage(
                nodeID, // You can use a specific node ID or use NodeApi to get the node
                "/message_path",
                message.getBytes());

        sendMessageTask.addOnSuccessListener(integer -> {
            // Message sent successfully
            Log.i( TAG, "Successfully:" + message);
        }).addOnFailureListener(e -> {
            // Failed to send message
            Log.i( TAG, "Unsuccessfully:" + message);
        });
    }

    class SocketMsgThread extends Thread {

        @Override
        public void run() {

            Log.i(TAG, "Message Client");
            try {
                msgClientSocket = msgServerSocket.accept();
                Log.i(TAG, "Message Client CORRECT!");
            } catch (IOException e) {
                Log.i(TAG, "Message Client ERROR!");
                e.printStackTrace();
                return;//accept error
            }
            Log.i(TAG, "client connected");
            startRecordReader(msgClientSocket);

        }
    }

    public void sendMessage(final String msg) {

        if (msg.length() == 0) {
            return;
        }
        new Thread() {
            @Override
            public void run() {
                try {
                    DataOutputStream writer = new DataOutputStream(msgClientSocket.getOutputStream());
                    writer.writeUTF(msg);
                    Log.d("msg", "send message");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }.start();
    }

    private void startRecordReader(final Socket socket) {
        new Thread() {
            @Override
            public void run() {
                DataInputStream reader;
                try {
                    reader = new DataInputStream(socket.getInputStream());
                    while (true) {
                        receivedMSG = reader.readUTF();
                        if (receivedMSG.startsWith("SYNC_REQUEST")) {
                            sendTimeSyncResponse(receivedMSG);
                        } else if (receivedMSG.contains("START") && !isDataCollectionActive) {
                            isDataCollectionActive = true;
                            Log.d("tcp", "receive msg from the phone: " + receivedMSG);
                            if (receivedMSG.contains("Watch Accelerometer")) isAccelerometerLogging=true;
                            if (receivedMSG.contains("Watch Gyroscope")) isGyroscopeLogging=true;
                            if (receivedMSG.contains("Watch Audio")) isAudioLogging=true;
                            if (receivedMSG.contains("Watch Ultrasound Doppler")||receivedMSG.contains("Watch Ultrasound Range-Doppler")) sonarEnabled=true;

                            socketIMUThread = new SocketIMUThread();
                            socketIMUThread.start();

                            collectAudioData();


                        } else if (receivedMSG.equals("STOP")) {
                            isDataCollectionActive = false;
                            isAccelerometerLogging=false;
                            isGyroscopeLogging=false;
                            isAudioLogging=false;
                            sonarEnabled = false;
                            Log.d("tcp", "receive msg from the phone: " + receivedMSG);
                        }

                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }.start();
    }

    private void sendTimeSyncResponse(String requestMessage) {
        String[] parts = requestMessage.split(",");
        if (parts.length < 3) {
            Log.w(TAG, "Invalid sync request: " + requestMessage);
            return;
        }

        String sequence = parts[1];
        String phoneSendTime = parts[2];
        long watchReceiveTime = System.currentTimeMillis();
        long watchSendTime = System.currentTimeMillis();
        sendMessage("SYNC_RESPONSE," + sequence + "," + phoneSendTime + "," + watchReceiveTime + "," + watchSendTime);
    }


    class UltrasoundPlayThread extends Thread {
        @Override
        public void run() {
            SoundPlayer soundPlayer = new SoundPlayer(AUDIO_SAMPLE_RATE_IN_HZ, receivedMSG);
            SoundPlayer.play();
            int count = 0;
            while (count < TIME_LENGTH && sonarEnabled) {
                try {
                    count += 1;
                    Thread.sleep((long) (1000));
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }

            SoundPlayer.stop();
        }
    }

    class SocketAudioThread extends Thread {
        @Override
        public void run() {
            try {
                audioClientSocket = audioServerSocket.accept();
                audioStream = audioClientSocket.getOutputStream();
            } catch (IOException e) {
                e.printStackTrace();
                return;//accept error
            }
            Log.d("tcp", "client connected");
            //startReader(clientSocket);
        }
    }

    private void collectAudioData(){
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, permissions, REQUEST_RECORD_AUDIO_PERMISSION);
            return;
        }

        recordBufferSize = AudioRecord.getMinBufferSize(
                sampleRateInHz, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2;
        mAudioRecorder = new AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRateInHz)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build())
                .setBufferSizeInBytes(recordBufferSize)
                .build();

        SocketAudioThread socketAudioThread = new SocketAudioThread();
        socketAudioThread.start();

        if (isAudioLogging){
            AudioRecordingThread audioRecord = new AudioRecordingThread();
            audioRecord.start();
        }
        if (sonarEnabled) {
            UltrasoundPlayThread ThreadPlay = new UltrasoundPlayThread();
            ThreadPlay.start();
        }

    }

    class AudioRecordingThread extends Thread {

        @Override
        public void run() {

            short[] bsRecord = new short[recordBufferSize * 2];
            byte[] networkbuf = new byte[recordBufferSize * 4];
            int frameSize = 1024;
            while (isAudioLogging == false) {
            }
            sendMessage(Long.toString(System.currentTimeMillis()));
            mAudioRecorder.startRecording();

            try{
                while (isAudioLogging) {
                    int line = mAudioRecorder.read(bsRecord, 0, frameSize * 2);

                    if (line >= frameSize && audioStream != null) {

                        int j = 0;
                        for (int i = 0; i < line; i++) {
                            //sum = sum + bsRecord[i];
                            networkbuf[j++] = (byte) (bsRecord[i] & 0xFF);
                            networkbuf[j++] = (byte) (bsRecord[i] >> 8);
                        }
                        try {
                            audioStream.write(networkbuf, 0, j);
                            Log.d("tcp", "socket write" + j);
                        } catch (Exception e) {
                            // TODO: handle this
                            Log.e("tcp", "socket error" + e);
                        }
                    }
                }
            }finally {
                mAudioRecorder.stop();
                mAudioRecorder.release();
            }

        }

    }


    class SocketIMUThread extends Thread {
        @Override
        public void run() {
            Log.d("tcp", "SocketIMUThread");
            try {
                imuClientSocket = imuServerSocket.accept();
                imuStream = imuClientSocket.getOutputStream();
                imuWriter = new PrintWriter(imuStream);
            } catch (IOException e) {
                e.printStackTrace();
                return;//accept error
            }
            Log.d("tcp", "imu client connected");
            while (imuWriter!=null){
                if (isDataCollectionActive) {
                    int acc_size = accelerometerDataBuffer.size();
                    int gyro_size = gyroscopeDataBuffer.size();
                    if (acc_size>0&& acc_size%3==0){
                        long acc_timestamp = accelerometerTimestampBuffer.remove();
                        double acc_x = accelerometerDataBuffer.remove();
                        double acc_y = accelerometerDataBuffer.remove();
                        double acc_z = accelerometerDataBuffer.remove();
                        imuWriter.println("Acc,"+acc_timestamp+","+acc_x+","+acc_y+","+acc_z);
                        imuWriter.flush();
                        Log.d("imu socket", "send acc");
                    }
                    if (gyro_size>0 && gyro_size%3 == 0){
                        long gyro_timestamp = gyroscopeTimestampBuffer.remove();
                        double gyro_x = gyroscopeDataBuffer.remove();
                        double gyro_y = gyroscopeDataBuffer.remove();
                        double gyro_z = gyroscopeDataBuffer.remove();
                        imuWriter.println("Gyro,"+gyro_timestamp+","+gyro_x+","+gyro_y+","+gyro_z);
                        imuWriter.flush();
                        Log.d("imu socket", "send gyro");
                    }
                }
            }

        }
    }

    private class SensorDataListener implements SensorEventListener {

        public BroadcastReceiver mReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {

                if (!isDataCollectionActive
                        && !intent.getAction().equals(Intent.ACTION_SCREEN_OFF)) {
                    return;
                }
                if (sensorManager != null) {
                    sensorManager.unregisterListener(SensorDataListener.this);
                    sensorManager
                            .registerListener(
                                    SensorDataListener.this,
                                    sensorManager
                                            .getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
                                    ACCELEROMETER_SAMPLE_PERIOD_IN_US);
                    sensorManager
                            .registerListener(
                                    SensorDataListener.this,
                                    sensorManager
                                            .getDefaultSensor(Sensor.TYPE_GYROSCOPE),
                                    GYROSCOPE_SAMPLE_PERIOD_IN_US);
                }

            }

        };

        @Override
        public void onSensorChanged(SensorEvent event) {
            Sensor source = event.sensor;
            // 1000000 convert ns to ms
            long timestamp = System.currentTimeMillis() + (event.timestamp - SystemClock.elapsedRealtimeNanos()) / 1000000;

            if (isAccelerometerLogging && source.equals(accelerometerSensor)) {
                accelerometerTimestampBuffer.add(timestamp);
                for (float value : event.values) {
                    accelerometerDataBuffer.add((double) value);
                }
            }

            if (isGyroscopeLogging && source.equals(gyroscopeSensor)) {
                gyroscopeTimestampBuffer.add(timestamp);
                for (float value : event.values) {
                    gyroscopeDataBuffer.add((double) value);
                }
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    }
}
