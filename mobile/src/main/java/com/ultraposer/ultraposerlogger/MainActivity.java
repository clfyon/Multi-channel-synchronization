package com.ultraposer.ultraposerlogger;

import static android.Manifest.permission.ACCESS_FINE_LOCATION;
import static android.Manifest.permission.RECORD_AUDIO;
import static android.Manifest.permission.WRITE_EXTERNAL_STORAGE;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothHeadset;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.MediaScannerConnection;
import android.os.Bundle;
import android.view.WindowManager;

import androidx.core.content.ContextCompat;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.wearable.DataClient;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.Wearable;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.Priority;
import com.google.android.gms.location.LocationRequest;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;

import android.content.DialogInterface;
import android.os.Bundle;
import android.app.AlertDialog;
import android.view.MotionEvent;


public class MainActivity extends AppCompatActivity implements DataClient.OnDataChangedListener {

    // Constants
    private static final String TAG = "MainActivity_TAG";
    private static final int PERMISSION_REQUEST_CODE = 200;
    // TODO: Can not log longterm data because of the data buffer. We will log at most 10 mins data for each session.
    private static final int TIME_LENGTH = 60 * 10;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
    };
    // Sample Rates
    private static final int AUDIO_SAMPLE_RATE_IN_HZ = 48000;
    private static final int ACCELEROMETER_SAMPLE_RATE_IN_HZ = 250;
    private static final int GYROSCOPE_SAMPLE_RATE_IN_HZ = 250;
    private static final int MAGNETOMETER_SAMPLE_RATE_IN_HZ = 25;
    private static final int BAROMETER_SAMPLE_RATE_IN_HZ = 25;
    private static final double LOCATION_SAMPLE_RATE_IN_HZ = 0.2;
    // Sample Periods
    private static final int ACCELEROMETER_SAMPLE_PERIOD_IN_US = 1000000 / ACCELEROMETER_SAMPLE_RATE_IN_HZ;
    private static final int GYROSCOPE_SAMPLE_PERIOD_IN_US = 1000000 / GYROSCOPE_SAMPLE_RATE_IN_HZ;
    private static final int MAGNETOMETER_SAMPLE_PERIOD_IN_US = 1000000 / MAGNETOMETER_SAMPLE_RATE_IN_HZ;
    private static final int BAROMETER_SAMPLE_PERIOD_IN_US = 1000000 / BAROMETER_SAMPLE_RATE_IN_HZ;
    private static final int LOCATION_SAMPLE_PERIOD_IN_MS = (int) (1000 / LOCATION_SAMPLE_RATE_IN_HZ);

    // UI View
    private Button buttonWatchConnect, buttonDataCollect;
    private Button buttonSaveDeviceIP;
    private RecyclerView recyclerViewSensors;
    private TextView textViewIPAddress;
    private Spinner spinnerDeviceIP;
    private EditText editTextDeviceIP;
    private SensorAdapter sensorAdapter;
    private ImageView viewSetting;

    //Display always on
    private PowerManager.WakeLock wakeLock;

    // Default Setup for UltraPose
    // TODO: load and save the setup in the file, this needs to match with the recyclerView
    private SensorItemsInit sensorItems;

    // Sensor Manager
    // TODO: Add more sensors, see https://www.tszheichoi.com/sensorlogger
    private SensorManager sensorManager;
    private Sensor accelerometerSensor, gyroscopeSensor,
            magnetometerSensor, barometerSensor, locationSensor;
    private SensorEventListener sensorEventListener;

    // State Variables
    private boolean isDataCollectionActive = false;
    private boolean isDataCollectionLogging = false;
    private boolean isAccelerometerLogging = false, isGyroscopeLogging = false, isAudioLogging = false,
            isMagnetometerLogging = false, isBarometerLogging = false, isLocationLogging = false;
    private boolean isWatchDataConnection = false;
    private boolean isWatchAudioLogging = false;
    private int updateCounter = 0; // To keep track of the data collection duration
    private Handler uiHandler;
    private Runnable updateRunnable;

    // Watch Connection
    private String watchWiFiIP;
    private Socket msgClientSocket;
    private Socket audioClientSocket;
    private Socket imuClientSocket;

    //PI Connection
    private String radarPiIP;
    private static final int RADAR_PORT = 34567;
    private Socket radarClientSocket;
    private boolean isRadarConnection = false;
    private final Object piTimeSyncLock = new Object();
    private volatile boolean hasPiTimeSync = false;
    private volatile long piToPhoneTimeOffsetMs = 0; // phone_time_ms = pi_time_ms + piToPhoneTimeOffsetMs
    private volatile long bestPiTimeSyncRttMs = Long.MAX_VALUE;
    private volatile int latestPiTimeSyncSequence = 0;

    // AR glasses connection
    private String arGlassIP;
    private static final int AR_PORT = 45678;
    private Socket arClientSocket;
    private boolean isArConnection = false;
    private final Object arTimeSyncLock = new Object();
    private volatile boolean hasArTimeSync = false;
    private volatile long phoneToArElapsedOffsetMs = 0; // phone_elapsed_ms = ar_elapsed_ms + offset
    private volatile long arToPiOffsetMs = 0; // pi_wall_ms = ar_elapsed_ms + arToPiOffsetMs
    private volatile long bestArTimeSyncRttMs = Long.MAX_VALUE;
    private volatile int latestArTimeSyncSequence = 0;


    // Smartwatch audio recording for both audible sound and ultrasound sensing
    private String watchAudioStartTime;
    private final Object watchTimeSyncLock = new Object();
    private volatile boolean hasWatchTimeSync = false;
    private volatile long watchToPhoneTimeOffsetMs = 0;
    private volatile long bestWatchTimeSyncRttMs = Long.MAX_VALUE;
    private volatile int latestWatchTimeSyncSequence = 0;

    // Smartphone audio recording for both audible sound and ultrasound sensing
    private AudioRecord audioRecorder;
    private int audioBufferSize = 0;
    private String phoneAudioStartTime;

    // eSense
    private int TIMEOUT = 30000;

    // Data Buffer
    private Queue<Double> accelerometerDataBuffer = new ArrayDeque<>(ACCELEROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3);
    private Queue<Long> accelerometerTimestampBuffer = new ArrayDeque<>(ACCELEROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1));
    private long[] accelerometerTimestampArray = new long[ACCELEROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1)];
    private double[] accelerometerDataArray = new double[ACCELEROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3];

    private Queue<Double> gyroscopeDataBuffer = new ArrayDeque<>(GYROSCOPE_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3);
    private Queue<Long> gyroscopeTimestampBuffer = new ArrayDeque<>(GYROSCOPE_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1));
    private long[] gyroscopeTimestampArray = new long[GYROSCOPE_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1)];
    private double[] gyroscopeDataArray = new double[GYROSCOPE_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3];

    private Queue<Double> magnetometerDataBuffer = new ArrayDeque<>(MAGNETOMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3);
    private Queue<Long> magnetometerTimestampBuffer = new ArrayDeque<>(MAGNETOMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1));
    private long[] magnetometerTimestampArray = new long[MAGNETOMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1)];
    private double[] magnetometerDataArray = new double[MAGNETOMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3];

    private Queue<Double> barometerDataBuffer = new ArrayDeque<>(BAROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1));
    private Queue<Long> barometerTimestampBuffer = new ArrayDeque<>(BAROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1));
    private long[] barometerTimestampArray = new long[BAROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1)];
    private double[] barometerDataArray = new double[BAROMETER_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1)];

    private Queue<Double> locationDataBuffer = new ArrayDeque<>((int) (LOCATION_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3) + 1);
    private Queue<Long> locationTimestampBuffer = new ArrayDeque<>((int) (LOCATION_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1)) + 1);
    private long[] locationTimestampArray = new long[(int) (LOCATION_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1)) + 1];
    private double[] locationDataArray = new double[(int) (LOCATION_SAMPLE_RATE_IN_HZ * (TIME_LENGTH + 1) * 3) + 1];

    String startTimeStamp;

    // Broadcast Receiver
    private BroadcastReceiver messageReceiver;

    // Location services
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private Handler buttonHandler = new Handler();
    private boolean isLongPress = false;
    private Runnable runnable;
    private Handler watchHandler = new Handler(Looper.getMainLooper());
    private static final String DEVICE_WATCH = "Watch";
    private static final String DEVICE_PI = "Pi";
    private static final String DEVICE_AR = "AR Glass";
    private static final String[] DEVICE_IP_OPTIONS = {DEVICE_WATCH, DEVICE_PI, DEVICE_AR};
    private final HashMap<String, String> deviceIpMap = new HashMap<>();

    private void setupDeviceIpEditor() {
        deviceIpMap.put(DEVICE_WATCH, "192.168.50.92");
        deviceIpMap.put(DEVICE_PI, "192.168.43.193");
        deviceIpMap.put(DEVICE_AR, "192.168.43.186");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, DEVICE_IP_OPTIONS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDeviceIP.setAdapter(adapter);
        spinnerDeviceIP.setSelection(0);
        editTextDeviceIP.setText(deviceIpMap.get(DEVICE_WATCH));

        spinnerDeviceIP.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedDevice = DEVICE_IP_OPTIONS[position];
                editTextDeviceIP.setText(deviceIpMap.get(selectedDevice));
                textViewIPAddress.setText(buildDeviceIpStatusText());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        buttonSaveDeviceIP.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveSelectedDeviceIp(true);
            }
        });
    }

    private void saveSelectedDeviceIp(boolean showToast) {
        Object selectedItem = spinnerDeviceIP.getSelectedItem();
        if (selectedItem == null) {
            return;
        }
        String selectedDevice = selectedItem.toString();
        String selectedIp = editTextDeviceIP.getText().toString().trim();
        deviceIpMap.put(selectedDevice, selectedIp);
        textViewIPAddress.setText(buildDeviceIpStatusText());
        if (showToast) {
            Toast.makeText(getBaseContext(), selectedDevice + " IP saved", Toast.LENGTH_SHORT).show();
        }
    }

    private String buildDeviceIpStatusText() {
        return "Watch: " + deviceIpMap.get(DEVICE_WATCH)
                + "  Pi: " + deviceIpMap.get(DEVICE_PI)
                + "  AR: " + deviceIpMap.get(DEVICE_AR);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Request permissions
        ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);

        // Initialize UI components
        textViewIPAddress = findViewById(R.id.IPTextView);
        buttonWatchConnect = findViewById(R.id.btnConnectWatch);
        buttonSaveDeviceIP = findViewById(R.id.btnSaveDeviceIP);
        spinnerDeviceIP = findViewById(R.id.spinnerDeviceIP);
        editTextDeviceIP = findViewById(R.id.editTextDeviceIP);

        buttonDataCollect = findViewById(R.id.btnDataCollect);
        recyclerViewSensors = findViewById(R.id.recyclerView);
        viewSetting = findViewById(R.id.viewSetting);


        ///////////////////////////////////////////////////////
//        watchWiFiIP = "192.168.3.28";
//        textViewIPAddress.setText("Watch IP Address: " + watchWiFiIP);
//        buttonWatchConnect.setEnabled(true);
        /////////////////
        setupDeviceIpEditor();
        textViewIPAddress.setText(buildDeviceIpStatusText());
//        buttonWatchConnect.setEnabled(false);
        buttonWatchConnect.setBackgroundColor(Color.BLACK);
        buttonWatchConnect.setTextColor(Color.WHITE);
        buttonWatchConnect.setEnabled(true);

        buttonDataCollect.setEnabled(true);
        buttonDataCollect.setBackgroundColor(Color.BLACK);
        recyclerViewSensors.setLayoutManager(new LinearLayoutManager(this));

        // Initialize sensors and listener
        sensorEventListener = new SensorDataListener();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        barometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE);


        sensorItems = new SensorItemsInit(getApplicationContext());

        // Initialize sensor adapter -- using SensorItemsInit to add sensor
        sensorAdapter = new SensorAdapter(sensorItems.getItems());
        recyclerViewSensors.setAdapter(sensorAdapter);

        PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyApp::MyWakeLockTag");
        wakeLock.acquire();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // Set switch clickable and state for each item in recyclerViewSensor
        for (int i = 0; i < sensorItems.getItems().size(); i++) {
            Object item = sensorItems.getItems().get(i);
            String nowSensorName;
            if (item instanceof SensorItem) {
                SensorItem sensorItem = (SensorItem) item;
                nowSensorName = sensorItem.getTitle();
            } else {
                nowSensorName = (String) item;
            }

            int nowSwitchClickable = (int) sensorItems.getSwitchClickable().get(nowSensorName);
            Log.i(TAG, nowSensorName + String.valueOf(nowSwitchClickable));
            if (nowSwitchClickable != -1)
                if (nowSwitchClickable == 0)
                    sensorAdapter.setSwitchClickable(i, false);
                else
                    sensorAdapter.setSwitchClickable(i, true);

            int nowSwitchState = (int) sensorItems.getSwitchState().get(nowSensorName);

            if (nowSwitchState != -1)
                if (nowSwitchState == 0)
                    sensorAdapter.setSwitchState(i, false);
                else
                    sensorAdapter.setSwitchState(i, true);
        }
        Log.i(TAG, "Finished Adapter");

//        // Set up the BroadcastReceiver for IP address
//        messageReceiver = new BroadcastReceiver() {
//            @Override
//            public void onReceive(Context context, Intent intent) {
//                String message = intent.getStringExtra("message_key");
//                textViewIPAddress.setText("Watch IP Address: " + message);
//                Toast.makeText(getBaseContext(), "Watch IP received.", Toast.LENGTH_SHORT).show();
//                buttonWatchConnect.setEnabled(true);
//                Log.i(TAG, "IP received successfully.");
//            }W
//        };

        // Register the receiver to listen for broadcasts
        LocalBroadcastManager.getInstance(this).registerReceiver(messageReceiver,
                new IntentFilter("message_intent"));

        // Update UI every 1000ms (1s)
        uiHandler = new Handler(Looper.getMainLooper());
        updateRunnable = new Runnable() {
            @Override
            public void run() {
                // Update button text
                updateCounter++;
                buttonDataCollect.setText("Stop Record (" + updateCounter + " seconds)");
                // Schedule the next update after 1 second
                uiHandler.postDelayed(this, 1000);
            }
        };

        viewSetting.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start pop-up activity
                Intent intent = new Intent(MainActivity.this, PopupActivity.class);
                startActivity(intent);
            }
        });

        // Set up button click listener for data collection
//        buttonDataCollect.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                // TODO: button should be disabled when logging/storing data
//                if (!isDataCollectionActive) {
//                    startDataCollection();
//                } else {
//                    stopDataCollection();
//                }
//            }
//        });
        // set OnTouchListener
        buttonDataCollect.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        if (!isDataCollectionActive) {
                            startDataCollection();
                        } else {
                            runnable = new Runnable() {
                                @Override
                                public void run() {
                                    stopDataCollection();
                                }
                            };
                            buttonHandler.postDelayed(runnable, 1000);
                            break;
                        }

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        buttonHandler.removeCallbacks(runnable);
                        break;
                }
                return true;
            }
        });




        buttonWatchConnect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d(TAG, "Connect button clicked");
                saveSelectedDeviceIp(false);
                String watchIP = deviceIpMap.get(DEVICE_WATCH);
                String piIP = deviceIpMap.get(DEVICE_PI);
                String arIP = deviceIpMap.get(DEVICE_AR);

                if (watchIP.isEmpty() || piIP.isEmpty() || arIP.isEmpty()) {
                    Toast.makeText(getBaseContext(), "Please enter Watch, Pi and AR IP addresses", Toast.LENGTH_SHORT).show();
                    return;
                }

                watchWiFiIP = watchIP;
                radarPiIP = piIP;
                arGlassIP = arIP;

                try {
                    new SocketMsgThread().start();
                    new SocketAudioThread().start();
                    new SocketIMUThread().start();
                    new SocketRadarThread().start();
                    new SocketArThread().start();
                } catch (Exception e) {
                    Log.e(TAG, "Failed to create socket threads", e);
                    Toast.makeText(getBaseContext(), "Failed to start connection threads.", Toast.LENGTH_SHORT).show();
                    return;
                }

                new Thread(() -> {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }

                    boolean watchConnected = msgClientSocket != null && msgClientSocket.isConnected();
                    boolean radarConnected = radarClientSocket != null && radarClientSocket.isConnected();
                    boolean arConnected = arClientSocket != null && arClientSocket.isConnected();

                    isWatchDataConnection = watchConnected;
                    isRadarConnection = radarConnected;
                    isArConnection = arConnected;

                    runOnUiThread(() -> {
                        if (watchConnected && radarConnected && arConnected) {
                            Toast.makeText(getBaseContext(), "Connected to Watch, Pi and AR", Toast.LENGTH_SHORT).show();
                            buttonWatchConnect.setEnabled(false);
                            buttonWatchConnect.setText("Watch + Pi + AR Connected");
                            buttonWatchConnect.setBackgroundColor(Color.RED);
                            textViewIPAddress.setText(buildDeviceIpStatusText());
                        } else {
                            String state = "Watch:" + watchConnected + " Pi:" + radarConnected + " AR:" + arConnected;
                            Toast.makeText(getBaseContext(), state, Toast.LENGTH_SHORT).show();
                            buttonWatchConnect.setText(state);
                            buttonWatchConnect.setBackgroundColor(Color.YELLOW);
                            textViewIPAddress.setText(buildDeviceIpStatusText());
                        }
                    });
                }).start();
            }
        });

        // Initialize Location services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
//                Log.i(TAG, "onLocationResult");
                if (isDataCollectionActive && isLocationLogging) {
                    for (Location location : locationResult.getLocations()) {
                        Log.i(TAG, "update locationTimestampBuffer and locationDataBuffer");
                        long timestamp = System.currentTimeMillis();
                        locationTimestampBuffer.add(timestamp);
                        locationDataBuffer.add(location.getLatitude());
                        locationDataBuffer.add(location.getLongitude());
                        locationDataBuffer.add(location.getAltitude());
                        Log.d(TAG, "Location Update: Lat: " + location.getLatitude() + ", Lon: " + location.getLongitude());
                    }
                }
            }
        };

    }

    private void startDataCollection() {
        buttonDataCollect.setBackgroundColor(Color.RED);
        uiHandler.post(updateRunnable);
        isDataCollectionActive = true;
        startTimeStamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new java.util.Date());

        if (isWatchDataConnection) {
            synchronizeWatchClock();
        }
        if (isRadarConnection) {
            synchronizePiClock();
        }
        if (isArConnection) {
            synchronizeArClock();
        }

        if (isWatchDataConnection) {
            startCollectWatchData();
        }
        if (isRadarConnection) {
            startCollectRadarData();
        }
        if (isArConnection) {
            startCollectArData();
        }

        if (sensorItems.getSwitchState().get("Phone Location") == 1) {
            isLocationLogging = true;
            startLocationUpdates();
        }
        collectPhoneData();
    }

    private void startCollectRadarData() {
        String message = "RADAR_START_" + String.valueOf(TIME_LENGTH);
        sendRadarMessage(message);
    }

    private void startCollectArData() {
        long phoneWallMinusElapsedMs = System.currentTimeMillis() - SystemClock.elapsedRealtime();
        arToPiOffsetMs = phoneWallMinusElapsedMs + phoneToArElapsedOffsetMs - piToPhoneTimeOffsetMs;
        String sessionId = startTimeStamp == null ? "" : startTimeStamp;
        String message = "AR_START_" + String.valueOf(TIME_LENGTH)
                + "," + sessionId
                + "," + phoneToArElapsedOffsetMs
                + "," + piToPhoneTimeOffsetMs
                + "," + arToPiOffsetMs
                + "," + bestArTimeSyncRttMs
                + "," + bestPiTimeSyncRttMs;
        sendArMessage(message);
    }






    public boolean isESenseDeviceConnected() {
        BluetoothAdapter mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        Log.i(TAG, "isESenseDeviceConnected");
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH) != PackageManager.PERMISSION_GRANTED) {
            Log.i(TAG, "isESenseDeviceConnected1");
            return false;
        }
        return mBluetoothAdapter != null && mBluetoothAdapter.isEnabled()
                && mBluetoothAdapter.getProfileConnectionState(BluetoothHeadset.HEADSET) == BluetoothAdapter.STATE_CONNECTED;
    }


    private void stopCollectRadarData() {
        sendRadarMessage("RADAR_STOP");
    }

    private void stopCollectArData() {
        sendArMessage("AR_STOP");
    }

    private void stopDataCollection() {
        Log.i(TAG, "TEST BUTTON");
        uiHandler.removeCallbacks(updateRunnable);
        updateCounter = 0;
        isDataCollectionActive = false;
        isDataCollectionLogging = true;

        if (isLocationLogging) {
            stopLocationUpdates();
            isLocationLogging = false;
        }
        // if (isWatchDataConnection)
        //    stopCollectWatchData();


        if (isWatchDataConnection) {
            stopCollectWatchData();
        }
        if (isRadarConnection) {
            stopCollectRadarData();
        }
        if (isArConnection) {
            stopCollectArData();
        }

        buttonDataCollect.setEnabled(false);
        buttonDataCollect.setText("Logging Data...");
        Log.i(TAG, "Data Logging Started!");

        // Create a handler to periodically check if logging is complete
        Handler loggingHandler = new Handler(Looper.getMainLooper());
        Runnable loggingCheckRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isDataCollectionLogging) {
                    // Logging is complete, update the UI
                    buttonDataCollect.setEnabled(true);
                    buttonDataCollect.setBackgroundColor(Color.BLACK);
                    buttonDataCollect.setText("Start Recording");
                    Log.i(TAG, "Data Logging Finished!");
                } else {
                    // Re-post the runnable to check again after a delay
                    loggingHandler.postDelayed(this, 100);
                }
            }
        };
        // Post the runnable for the first time
        loggingHandler.post(loggingCheckRunnable);
    }




    private void startLocationUpdates() {
        // Check permission
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
            }, PERMISSION_REQUEST_CODE);
            return;
        }
        Log.d(TAG, "Creating location request");
        LocationRequest locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY, LOCATION_SAMPLE_PERIOD_IN_MS)
                .setWaitForAccurateLocation(false)
                .setIntervalMillis(LOCATION_SAMPLE_PERIOD_IN_MS)
                .setMinUpdateIntervalMillis(LOCATION_SAMPLE_PERIOD_IN_MS)
                .setMaxUpdateDelayMillis(LOCATION_SAMPLE_PERIOD_IN_MS)
                .build();
        Log.d(TAG, "Requesting location updates");
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private void stopLocationUpdates() {
        Log.i(TAG, "stopLocationUpdates");
        fusedLocationClient.removeLocationUpdates(locationCallback);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                Toast.makeText(this, "Location permission is required for this app to function properly", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Wearable.getDataClient(this).addListener(this);
        sensorManager.registerListener(sensorEventListener, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME);
        sensorManager.registerListener(sensorEventListener, gyroscopeSensor, SensorManager.SENSOR_DELAY_GAME);
        sensorManager.registerListener(sensorEventListener, magnetometerSensor, MAGNETOMETER_SAMPLE_PERIOD_IN_US);
        sensorManager.registerListener(sensorEventListener, barometerSensor, BAROMETER_SAMPLE_PERIOD_IN_US);
        if (isLocationLogging) {
            startLocationUpdates();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        Wearable.getDataClient(this).removeListener(this);
        sensorManager.unregisterListener(sensorEventListener);
        if (isLocationLogging) {
            stopLocationUpdates();
        }
    }

    private void startCollectWatchData() {
        // Start the Sensors on Watch
        String message = "START_" + String.valueOf(TIME_LENGTH);
        if (sensorItems.getSwitchState().get("Watch Accelerometer") == 1) message += "_Watch Accelerometer";
        if (sensorItems.getSwitchState().get("Watch Gyroscope") == 1) message += "_Watch Gyroscope";
        if (sensorItems.getSwitchState().get("Watch Ultrasound Doppler") == 1) message += "_Watch Ultrasound Doppler";
        if (sensorItems.getSwitchState().get("Watch Ultrasound Range-Doppler") == 1) message += "_Watch Ultrasound Range-Doppler";
        if (sensorItems.getSwitchState().get("Watch Audio") == 1) message += "_Watch Audio";
        sendMessage(message);


        // Start the Data Capture and Logging on Watch
//        if (sensorItems.getSwitchState().get("Watch Ultrasound Doppler") == 1 || sensorItems.getSwitchState().get("Watch Ultrasound Range-Doppler") == 1 ||
//                sensorItems.getSwitchState().get("Watch Audio") == 1) {
//            startWatchReceiveAudioData();
//        }

        if (sensorItems.getSwitchState().get("Watch Audio") == 1) {
            startWatchReceiveAudioData();
        }

        if (sensorItems.getSwitchState().get("Watch Accelerometer") == 1 || sensorItems.getSwitchState().get("Watch Gyroscope") == 1) {
            startWatchReceiveIMUData();
        }
    }

    private void startWatchReceiveAudioData() {
        new Thread() {
            @Override
            public void run() {
                try {
                    DataInputStream audioReader = new DataInputStream(audioClientSocket.getInputStream());
                    byte[] saveRecordingBuffer = new byte[AUDIO_SAMPLE_RATE_IN_HZ * 2 * (TIME_LENGTH + 1)];


                    int bytesRead = 0;
//                    while (bytesRead < TIME_LENGTH * AUDIO_SAMPLE_RATE_IN_HZ * 2 && audioReader != null) {
//                        bytesRead += audioReader.read(saveRecordingBuffer, bytesRead, TIME_LENGTH * AUDIO_SAMPLE_RATE_IN_HZ * 2 - bytesRead);
//                    }
                    while (isDataCollectionActive && audioReader != null) {
                        bytesRead += audioReader.read(saveRecordingBuffer, bytesRead, TIME_LENGTH * AUDIO_SAMPLE_RATE_IN_HZ * 2 - bytesRead);
                    }
                    saveAudioData(saveRecordingBuffer, AUDIO_SAMPLE_RATE_IN_HZ, bytesRead);
                    Log.d("watch audio", "save record");


                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }.start();
    }

    private void saveAudioData(byte[] data, int sampleRate, int duration) {
        try {
            WavFileWriter fileWriter = new WavFileWriter();
            String filePath = getApplicationContext().getExternalFilesDir("") + "/" + startTimeStamp + "/";
            File destinationDir = new File(getApplicationContext().getExternalFilesDir(""), "/" + startTimeStamp + "/");
            if (!destinationDir.exists()) destinationDir.mkdirs();
            String fileName = filePath + startTimeStamp + "_" + watchAudioStartTime + "_Watch_Audio.wav";

            fileWriter.openFile(fileName, sampleRate, 16, 1);
            fileWriter.writeData(data, 0, duration);
            fileWriter.closeFile();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    private void startWatchReceiveIMUData() {
        new Thread() {
            @Override
            public void run() {
                int watchIMUSampleRateInHz = 200;
                int bufferLength = watchIMUSampleRateInHz * (TIME_LENGTH + 1);
                long[] wAccTimeStampBuffer = new long[bufferLength];
                long[] wAccPhoneSyncedTimeStampBuffer = new long[bufferLength];
                double[] wAccBuffer = new double[bufferLength * 3];
                long[] wGyroTimeStampBuffer = new long[bufferLength];
                long[] wGyroPhoneSyncedTimeStampBuffer = new long[bufferLength];
                double[] wGyroBuffer = new double[bufferLength * 3];
                Log.d(TAG, "Start receiving watch accelerometer data");

                try {
                    InputStream imuInputStream = imuClientSocket.getInputStream();
                    BufferedReader imuReader = new BufferedReader(new InputStreamReader(imuInputStream));

                    int countAcc = 0;
                    int countGyro = 0;
                    String line;
                    while ((line = imuReader.readLine()) != null) {
                        if (isDataCollectionActive == false) break;
                        Log.d("IMU Socket", line);
                        String[] strs = line.split(",");
                        Log.d("IMU Socket", strs[0] + strs[1] + strs[2]);

                        if (strs[0].equals("Acc")) {
                            countAcc = processIMUData(strs, wAccTimeStampBuffer, wAccPhoneSyncedTimeStampBuffer, wAccBuffer, countAcc);
                        }
                        if (strs[0].equals("Gyro")) {
                            countGyro = processIMUData(strs, wGyroTimeStampBuffer, wGyroPhoneSyncedTimeStampBuffer, wGyroBuffer, countGyro);
                        }
                    }
                    Log.d(TAG, "Start saving accelerometer data");

                    saveIMUData("ACC", wAccTimeStampBuffer, wAccPhoneSyncedTimeStampBuffer, wAccBuffer, countAcc);
                    saveIMUData("GYRO", wGyroTimeStampBuffer, wGyroPhoneSyncedTimeStampBuffer, wGyroBuffer, countGyro);

                    Log.i(TAG, "Accelerometer data saved successfully");

                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }.start();
    }

    private int processIMUData(String[] strs, long[] watchTimeStampBuffer, long[] phoneSyncedTimeStampBuffer, double[] dataBuffer, int count) {
        long watchTimeStamp = Long.parseLong(strs[1]);
        watchTimeStampBuffer[count] = watchTimeStamp;
        phoneSyncedTimeStampBuffer[count] = getPhoneSyncedWatchTime(watchTimeStamp);
        dataBuffer[count * 3] = Double.parseDouble(strs[2]);
        dataBuffer[count * 3 + 1] = Double.parseDouble(strs[3]);
        dataBuffer[count * 3 + 2] = Double.parseDouble(strs[4]);
        return count + 1;
    }

    private void saveIMUData(String sensorType, long[] watchTimeStampBuffer, long[] phoneSyncedTimeStampBuffer, double[] dataBuffer, int count) {
        List<String> header = Arrays.asList("PhoneSyncedTime", "WatchTime", "X", "Y", "Z");
        List<List<String>> contents = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            contents.add(Arrays.asList(
                    String.valueOf(phoneSyncedTimeStampBuffer[i]),
                    String.valueOf(watchTimeStampBuffer[i]),
                    String.valueOf(dataBuffer[i * 3]),
                    String.valueOf(dataBuffer[i * 3 + 1]),
                    String.valueOf(dataBuffer[i * 3 + 2])
            ));
        }

        String filename = getApplicationContext().getExternalFilesDir("") + "/" + startTimeStamp + "/";
        File destinationDir = new File(getApplicationContext().getExternalFilesDir(""), "/" + startTimeStamp + "/");
        if (!destinationDir.exists()) destinationDir.mkdirs();
        filename += startTimeStamp + "_Watch_" + sensorType + ".csv";
        Log.i(TAG, filename);
        CsvWriter.toCsvFile(header, contents, filename);
    }

    private void stopCollectWatchData() {
        sendMessage("STOP");
    }


    private void saveSyncMeta(String filePrefix) {
            List<String> header = List.of(
            "has_watch_sync",
            "phone_minus_watch_offset_ms",
            "watch_best_rtt_ms",
            "has_pi_sync",
            "phone_minus_pi_offset_ms",
            "pi_best_rtt_ms",
            "has_ar_sync",
            "phone_elapsed_minus_ar_elapsed_offset_ms",
            "ar_to_pi_offset_ms",
            "ar_best_rtt_ms",
            "phone_save_time_ms"
        );
        List<List<String>> contents = new ArrayList<>();
        contents.add(List.of(
            String.valueOf(hasWatchTimeSync),
            String.valueOf(watchToPhoneTimeOffsetMs),
            String.valueOf(bestWatchTimeSyncRttMs),
            String.valueOf(hasPiTimeSync),
            String.valueOf(piToPhoneTimeOffsetMs),
            String.valueOf(bestPiTimeSyncRttMs),
            String.valueOf(hasArTimeSync),
            String.valueOf(phoneToArElapsedOffsetMs),
            String.valueOf(arToPiOffsetMs),
            String.valueOf(bestArTimeSyncRttMs),
            String.valueOf(System.currentTimeMillis())
        ));
        String filename = filePrefix + "_SyncMeta.csv";
        CsvWriter.toCsvFile(header, contents, filename);
    }


    private void collectPhoneData() {
        // Check permission
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);
            return;
        }

        audioBufferSize = AudioRecord.getMinBufferSize(AUDIO_SAMPLE_RATE_IN_HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        audioRecorder = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, AUDIO_SAMPLE_RATE_IN_HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, audioBufferSize);

//        for (int i = 0; i < sensorItems.getItems().size(); i++) {
//            Object item = sensorItems.getItems().get(i);
//            if (item instanceof SensorItem) {
//                SensorItem sensorItem = (SensorItem) item;
//                int nowState = sensorAdapter.getSwitchState(i) ? 1 : 0;
//                String nowSensor = sensorItem.getTitle();
//                sensorItems.setSwitchStateUltraPose(nowSensor, Integer.valueOf(nowState));
//            }
//        }

        if (startTimeStamp == null || startTimeStamp.length() == 0) {
            startTimeStamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new java.util.Date());
        }
        String fileDirectory = getApplicationContext().getExternalFilesDir("") + "/" + startTimeStamp + "/";
        Log.i(TAG, fileDirectory);
        File destinationDir = new File(fileDirectory);
        if (!destinationDir.exists())
            destinationDir.mkdirs();
        fileDirectory = fileDirectory + startTimeStamp;

        saveSyncMeta(fileDirectory);


        DataRecordingThread ThreadRecord = new DataRecordingThread();
        ThreadRecord.setConfiguration(fileDirectory);
        ThreadRecord.start();

        // If ultrasound is turned on, Start the ultrasound playing threat
        if (sensorItems.getSwitchState().get("Phone Ultrasound Doppler") == 1 ||
                sensorItems.getSwitchState().get("Phone Ultrasound Range-Doppler") == 1) {
            UltrasoundPlayThread ThreadPlay = new UltrasoundPlayThread();
            ThreadPlay.start();
        }

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Unregister the receiver
        LocalBroadcastManager.getInstance(this).unregisterReceiver(messageReceiver);
        // Release the WakeLock
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
    }

    @Override
    public void onDataChanged(@NonNull DataEventBuffer dataEventBuffer) {

        Log.d(TAG, "onDataChanged: " + dataEventBuffer);

    }

    class UltrasoundPlayThread extends Thread {
        @Override
        public void run() {
            SoundPlayer soundPlayer = new SoundPlayer(AUDIO_SAMPLE_RATE_IN_HZ, sensorItems);
            SoundPlayer.play();
            int count = 0;
            while (count < TIME_LENGTH && isDataCollectionActive) {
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

    class SocketMsgThread extends Thread {
        public void run() {
            try {
                // IP Address and Port for Msg
                Log.i(TAG, "msg socket" + watchWiFiIP);
                msgClientSocket = new Socket(watchWiFiIP, 1234);
                Log.d("tcp", "msg socket" + msgClientSocket);
            } catch (Exception e) {
                Log.d("tcp", "msg socket failed");
                ;
                return;
            }
            startReader(msgClientSocket);
        }

    }


    // 鏂板
    class SocketRadarThread extends Thread {
        public void run() {
            try {
                Log.i(TAG, "radar socket " + radarPiIP + ":" + RADAR_PORT);
                radarClientSocket = new Socket(radarPiIP, RADAR_PORT);
                Log.d("radar", "radar socket connected: " + radarClientSocket);
                isRadarConnection = true;
                startRadarReader(radarClientSocket);
            } catch (Exception e) {
                Log.d("radar", "radar socket failed", e);
                isRadarConnection = false;
            }
        }
    }

    class SocketArThread extends Thread {
        public void run() {
            try {
                Log.i(TAG, "AR socket " + arGlassIP + ":" + AR_PORT);
                arClientSocket = new Socket(arGlassIP, AR_PORT);
                Log.d("ar", "AR socket connected: " + arClientSocket);
                isArConnection = true;
                startArReader(arClientSocket);
            } catch (Exception e) {
                Log.d("ar", "AR socket failed", e);
                isArConnection = false;
            }
        }
    }

    // 鏂板
    private void startRadarReader(final Socket socket) {
        new Thread() {
            @Override
            public void run() {
            DataInputStream reader;
            try {
                reader = new DataInputStream(socket.getInputStream());
                while (true) {
                    String msg = reader.readUTF();
                    Log.d("radar", "received from Pi: " + msg);
                    if (msg.startsWith("PI_SYNC_RESPONSE")) {
                        handlePiTimeSyncResponse(msg, System.currentTimeMillis());
                    }
                }
                } catch (IOException e) {
                    e.printStackTrace();
                    isRadarConnection = false;
                }
            }
        }.start();
    }

    private void startArReader(final Socket socket) {
        new Thread() {
            @Override
            public void run() {
                DataInputStream reader;
                try {
                    reader = new DataInputStream(socket.getInputStream());
                    while (true) {
                        String msg = reader.readUTF();
                        Log.d("ar", "received from AR: " + msg);
                        if (msg.startsWith("AR_SYNC_RESPONSE")) {
                            handleArTimeSyncResponse(msg, SystemClock.elapsedRealtime());
                        }
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                    isArConnection = false;
                }
            }
        }.start();
    }



    private void startReader(final Socket socket) {
        new Thread() {
            @Override
            public void run() {
                DataInputStream reader;
                try {
                    reader = new DataInputStream(socket.getInputStream());
                    while (true) {
                        String msg = reader.readUTF();
                        if (msg.startsWith("SYNC_RESPONSE")) {
                            handleWatchTimeSyncResponse(msg, System.currentTimeMillis());
                            continue;
                        }
//                        if (msg.equals("STOP")&&isDataCollectionActive){
//                            watchHandler.post(new Runnable() {
//                                @Override
//                                public void run() {
//                                    stopDataCollection();
//                                }
//                            });
//                        }
//                        else watchAudioStartTime = msg;
                        watchAudioStartTime = getPhoneSyncedWatchTimeString(msg);

                        Log.d("msg", "received msg from watch: "+msg);
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }.start();
    }

    private void synchronizeWatchClock() {
        hasWatchTimeSync = false;
        bestWatchTimeSyncRttMs = Long.MAX_VALUE;
        latestWatchTimeSyncSequence = 0;

        for (int i = 1; i <= 8; i++) {
            long phoneSendTime = System.currentTimeMillis();
            sendMessage("SYNC_REQUEST," + i + "," + phoneSendTime);
            synchronized (watchTimeSyncLock) {
                long deadline = System.currentTimeMillis() + 250;
                while (latestWatchTimeSyncSequence < i && System.currentTimeMillis() < deadline) {
                    try {
                        long waitTimeMs = deadline - System.currentTimeMillis();
                        if (waitTimeMs > 0) {
                            watchTimeSyncLock.wait(waitTimeMs);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }

        if (hasWatchTimeSync) {
            Log.i(TAG, "Watch clock synced. Offset phone-watch ms: " + watchToPhoneTimeOffsetMs
                    + ", RTT ms: " + bestWatchTimeSyncRttMs);
        } else {
            Log.w(TAG, "Watch clock sync failed; using watch timestamps without offset.");
        }
    }


    private void synchronizePiClock() {
        hasPiTimeSync = false;
        bestPiTimeSyncRttMs = Long.MAX_VALUE;
        latestPiTimeSyncSequence = 0;
        for (int i = 1; i <= 8; i++) {
            long phoneSendTime = System.currentTimeMillis();
            sendRadarMessage("PI_SYNC_REQUEST," + i + "," + phoneSendTime);
            synchronized (piTimeSyncLock) {
                long deadline = System.currentTimeMillis() + 250;
                while (latestPiTimeSyncSequence < i && System.currentTimeMillis() < deadline) {
                try {
                    long waitTimeMs = deadline - System.currentTimeMillis();
                if (waitTimeMs > 0) {
                    piTimeSyncLock.wait(waitTimeMs);
            }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                }
            }
            }
            if (hasPiTimeSync) {
                Log.i(TAG, "Pi clock synced. Offset phone-pi ms: "
                + piToPhoneTimeOffsetMs + ", RTT ms: " + bestPiTimeSyncRttMs);
            } else {
                Log.w(TAG, "Pi clock sync failed.");
        }
    }

    private void synchronizeArClock() {
        hasArTimeSync = false;
        bestArTimeSyncRttMs = Long.MAX_VALUE;
        latestArTimeSyncSequence = 0;
        for (int i = 1; i <= 8; i++) {
            long phoneSendTime = SystemClock.elapsedRealtime();
            sendArMessage("AR_SYNC_REQUEST," + i + "," + phoneSendTime);
            synchronized (arTimeSyncLock) {
                long deadline = SystemClock.elapsedRealtime() + 250;
                while (latestArTimeSyncSequence < i && SystemClock.elapsedRealtime() < deadline) {
                    try {
                        long waitTimeMs = deadline - SystemClock.elapsedRealtime();
                        if (waitTimeMs > 0) {
                            arTimeSyncLock.wait(waitTimeMs);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
        if (hasArTimeSync) {
            Log.i(TAG, "AR clock synced. Phone elapsed minus AR elapsed ms: "
                    + phoneToArElapsedOffsetMs + ", RTT ms: " + bestArTimeSyncRttMs);
        } else {
            Log.w(TAG, "AR clock sync failed.");
        }
    }



    private void handlePiTimeSyncResponse(String message, long phoneReceiveTime) {
        String[] parts = message.split(",");
        if (parts.length < 5) {
            Log.w(TAG, "Invalid Pi sync response: " + message);
            return;
        }
        try {
            int sequence = Integer.parseInt(parts[1]);
            long phoneSendTime = Long.parseLong(parts[2]);
            long piReceiveTime = Long.parseLong(parts[3]);
            long piSendTime = Long.parseLong(parts[4]);
            long roundTripTime = (phoneReceiveTime - phoneSendTime) - (piSendTime - piReceiveTime);
            // offset 鍚箟锛?            // phone_time_ms = pi_time_ms + piToPhoneTimeOffsetMs
            long offsetMs = ((phoneSendTime - piReceiveTime) + (phoneReceiveTime - piSendTime)) /2;
            synchronized (piTimeSyncLock) {
            latestPiTimeSyncSequence = Math.max(latestPiTimeSyncSequence, sequence);
                if (roundTripTime >= 0 && roundTripTime < bestPiTimeSyncRttMs) {
                    bestPiTimeSyncRttMs = roundTripTime;
                    piToPhoneTimeOffsetMs = offsetMs;
                    hasPiTimeSync = true;
                }
                piTimeSyncLock.notifyAll();
            }
        } catch (NumberFormatException e) {
            Log.w(TAG, "Failed to parse Pi sync response: " + message, e);
        }
    }

    private void handleArTimeSyncResponse(String message, long phoneReceiveTime) {
        String[] parts = message.split(",");
        if (parts.length < 5) {
            Log.w(TAG, "Invalid AR sync response: " + message);
            return;
        }
        try {
            int sequence = Integer.parseInt(parts[1]);
            long phoneSendTime = Long.parseLong(parts[2]);
            long arReceiveTime = Long.parseLong(parts[3]);
            long arSendTime = Long.parseLong(parts[4]);
            long roundTripTime = (phoneReceiveTime - phoneSendTime) - (arSendTime - arReceiveTime);
            long offsetMs = ((phoneSendTime - arReceiveTime) + (phoneReceiveTime - arSendTime)) / 2;
            synchronized (arTimeSyncLock) {
                latestArTimeSyncSequence = Math.max(latestArTimeSyncSequence, sequence);
                if (roundTripTime >= 0 && roundTripTime < bestArTimeSyncRttMs) {
                    bestArTimeSyncRttMs = roundTripTime;
                    phoneToArElapsedOffsetMs = offsetMs;
                    hasArTimeSync = true;
                }
                arTimeSyncLock.notifyAll();
            }
        } catch (NumberFormatException e) {
            Log.w(TAG, "Failed to parse AR sync response: " + message, e);
        }
    }
















    private void handleWatchTimeSyncResponse(String message, long phoneReceiveTime) {
        String[] parts = message.split(",");
        if (parts.length < 5) {
            Log.w(TAG, "Invalid sync response: " + message);
            return;
        }

        try {
            int sequence = Integer.parseInt(parts[1]);
            long phoneSendTime = Long.parseLong(parts[2]);
            long watchReceiveTime = Long.parseLong(parts[3]);
            long watchSendTime = Long.parseLong(parts[4]);
            long roundTripTime = (phoneReceiveTime - phoneSendTime) - (watchSendTime - watchReceiveTime);
            long offsetMs = ((phoneSendTime - watchReceiveTime) + (phoneReceiveTime - watchSendTime)) / 2;

            synchronized (watchTimeSyncLock) {
                latestWatchTimeSyncSequence = Math.max(latestWatchTimeSyncSequence, sequence);
                if (roundTripTime >= 0 && roundTripTime < bestWatchTimeSyncRttMs) {
                    bestWatchTimeSyncRttMs = roundTripTime;
                    watchToPhoneTimeOffsetMs = offsetMs;
                    hasWatchTimeSync = true;
                }
                watchTimeSyncLock.notifyAll();
            }
        } catch (NumberFormatException e) {
            Log.w(TAG, "Failed to parse sync response: " + message, e);
        }
    }

    private long getPhoneSyncedWatchTime(long watchTimeMs) {
        if (!hasWatchTimeSync) {
            return watchTimeMs;
        }
        return watchTimeMs + watchToPhoneTimeOffsetMs;
    }

    private String getPhoneSyncedWatchTimeString(String watchTimeMs) {
        try {
            return String.valueOf(getPhoneSyncedWatchTime(Long.parseLong(watchTimeMs)));
        } catch (NumberFormatException e) {
            return watchTimeMs;
        }
    }

    class SocketAudioThread extends Thread {
        public void run() {
            try {
                audioClientSocket = new Socket(watchWiFiIP, 12345);
                Log.d("tcp", "audio data socket connected" + audioClientSocket);

            } catch (Exception e) {
                Log.d("tcp", "audio data socket failed");
                return;
            }

        }

    }

    class SocketIMUThread extends Thread {
        public void run() {
            try {
                imuClientSocket = new Socket(watchWiFiIP, 23456);
                Log.d("tcp", "imu data socket connected" + imuClientSocket);

            } catch (Exception e) {
                Log.d("tcp", "imu data socket failed");
                return;
            }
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
                    Log.d("tcp", "send to client: " + msg);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }.start();
    }


    // 鏂板
    public void sendRadarMessage(final String msg) {
    if (msg.length() == 0 || radarClientSocket == null) {
        return;
    }
    new Thread() {
    @Override
    public void run() {
    try {
        DataOutputStream writer = new
        DataOutputStream(radarClientSocket.getOutputStream());
        writer.writeUTF(msg);
        Log.d("radar", "send to Pi: " + msg);
    } catch (IOException e) {
            e.printStackTrace();
            isRadarConnection = false;
        }
    }}.start();
    }

    public void sendArMessage(final String msg) {
        if (msg.length() == 0 || arClientSocket == null) {
            return;
        }
        new Thread() {
            @Override
            public void run() {
                try {
                    DataOutputStream writer = new DataOutputStream(arClientSocket.getOutputStream());
                    writer.writeUTF(msg);
                    Log.d("ar", "send to AR: " + msg);
                } catch (IOException e) {
                    e.printStackTrace();
                    isArConnection = false;
                }
            }
        }.start();
    }



    class DataRecordingThread extends Thread {
        private String filePath;
        private int[] config;

        public void setConfiguration(String filePath) {
            this.filePath = filePath;
        }

        @Override
        public void run() {

            // Audio Recording Buffer
            short[] audioBuffer = new short[audioBufferSize * 2];
            byte[] audioData = new byte[AUDIO_SAMPLE_RATE_IN_HZ * 2 * (TIME_LENGTH + 1)];
            // # of received audio samples
            int dataCount = 0;
            WavFileWriter fileWriter = new WavFileWriter();

            Log.i(TAG, "Recording Start Time Stamp" + Long.toString(System.currentTimeMillis()));

            if (sensorItems.getSwitchState().get("Phone Accelerometer") == 1) isAccelerometerLogging = true;
            if (sensorItems.getSwitchState().get("Phone Gyroscope") == 1) isGyroscopeLogging = true;
            if (sensorItems.getSwitchState().get("Phone Magnetometer") == 1) isMagnetometerLogging = true;
            if (sensorItems.getSwitchState().get("Phone Barometer") == 1) isBarometerLogging = true;
            if (sensorItems.getSwitchState().get("Phone Location") == 1) isLocationLogging = true;
            if (sensorItems.getSwitchState().get("Phone Ultrasound Doppler") == 1 ||
                    sensorItems.getSwitchState().get("Phone Ultrasound Range-Doppler") == 1 ||
                    sensorItems.getSwitchState().get("Phone Audio") == 1) {
                isAudioLogging = true;
                phoneAudioStartTime = Long.toString(System.currentTimeMillis());
                audioRecorder.startRecording();
            }

            // Data Collection using Audio Recording as Trigger
            try {
                while (isDataCollectionActive) {
                    int readCount = audioRecorder.read(audioBuffer, 0, audioBufferSize * 2);
                    dataCount += readCount;

                    if (isAudioLogging && readCount >= audioBufferSize) {
                        int offset = (dataCount - readCount) * 2;
                        for (int i = 0; i < readCount; i++) {
                            audioData[offset++] = (byte) (audioBuffer[i] & 0xFF);
                            audioData[offset++] = (byte) (audioBuffer[i] >> 8);
                        }
                    }

                    if (dataCount > TIME_LENGTH * AUDIO_SAMPLE_RATE_IN_HZ) break;
                }
            } finally {
                audioRecorder.stop();
                audioRecorder.release();
            }

            Log.i(TAG, "Audio Recording: " + String.valueOf(dataCount));

            // Data Collection inactive
            isAccelerometerLogging = false;
            isGyroscopeLogging = false;
            isMagnetometerLogging = false;
            isBarometerLogging = false;
            isLocationLogging = false;
            isAudioLogging = false;
            logSensorData(filePath, dataCount, audioData, fileWriter);
        }

        private void logSensorData(String filePath, int dataCount, byte[] audioData, WavFileWriter fileWriter) {
            if (sensorItems.getSwitchState().get("Phone Accelerometer") == 1) logAccelerometerData(filePath);
            if (sensorItems.getSwitchState().get("Phone Gyroscope") == 1) logGyroscopeData(filePath);
            if (sensorItems.getSwitchState().get("Phone Magnetometer") == 1) logMagnetometerData(filePath);
            if (sensorItems.getSwitchState().get("Phone Barometer") == 1) logBarometerData(filePath);
            if (sensorItems.getSwitchState().get("Phone Location") == 1) logLocationData(filePath);
            if (sensorItems.getSwitchState().get("Phone Ultrasound Doppler") == 1 ||
                        sensorItems.getSwitchState().get("Phone Ultrasound Range-Doppler") == 1 ||
                        sensorItems.getSwitchState().get("Phone Audio") == 1)
                    logAudioData(filePath, dataCount, audioData, fileWriter);

            isDataCollectionLogging = false;
        }

        private void logAccelerometerData(String filePath) {
            Log.i(TAG, "StartAccLogging...");
            String accelerometerFilePath = filePath + "_Phone_Acc.csv";
            prepareDataForLogging(accelerometerTimestampBuffer, accelerometerDataBuffer, accelerometerTimestampArray, accelerometerDataArray);
            Log.i(TAG, "EndAccPrepare...");

            List<String> header = List.of("Time", "X", "Y", "Z");
            List<List<String>> contents = new ArrayList<>();
            for (int i = 0; i < accelerometerTimestampBuffer.size(); i++) {
                contents.add(List.of(
                        // Time
                        String.valueOf(accelerometerTimestampArray[i]),
                        // X, Y, Z
                        String.valueOf(accelerometerDataArray[i * 3]),
                        String.valueOf(accelerometerDataArray[i * 3 + 1]),
                        String.valueOf(accelerometerDataArray[i * 3 + 2])
                ));
            }
            Log.i(TAG, "EndAccCSVPrepare...");

            CsvWriter.toCsvFile(header, contents, accelerometerFilePath);
            Log.i(TAG, "EndAccLogging...");
//            MediaScannerConnection.scanFile(getApplicationContext(), new String[]{accelerometerFilePath}, null, null);
            accelerometerDataBuffer.clear();
            accelerometerTimestampBuffer.clear();
        }

        private void logGyroscopeData(String filePath) {
            Log.i(TAG, "StartGyroLogging...");
            String gyroscopeFilePath = filePath + "_Phone_Gyro.csv";
            prepareDataForLogging(gyroscopeTimestampBuffer, gyroscopeDataBuffer, gyroscopeTimestampArray, gyroscopeDataArray);
            Log.i(TAG, "EndGyroPrepare...");

            List<String> header = List.of("Time", "X", "Y", "Z");
            List<List<String>> contents = new ArrayList<>();
            for (int i = 0; i < gyroscopeTimestampBuffer.size(); i++) {
                contents.add(List.of(
                        // Time
                        String.valueOf(gyroscopeTimestampArray[i]),
                        // X, Y, Z
                        String.valueOf(gyroscopeDataArray[i * 3]),
                        String.valueOf(gyroscopeDataArray[i * 3 + 1]),
                        String.valueOf(gyroscopeDataArray[i * 3 + 2])
                ));
            }
            Log.i(TAG, "EndGyroCSVPrepare");

            CsvWriter.toCsvFile(header, contents, gyroscopeFilePath);
            Log.i(TAG, "EndGyroLogging...");
//            MediaScannerConnection.scanFile(getApplicationContext(), new String[]{gyroscopeFilePath}, null, null);
            gyroscopeDataBuffer.clear();
            gyroscopeTimestampBuffer.clear();
        }

        private void logMagnetometerData(String filePath) {
            Log.i(TAG, "StartMagLogging...");
            String magnetometerFilePath = filePath + "_Phone_Mag.csv";
            prepareDataForLogging(magnetometerTimestampBuffer, magnetometerDataBuffer, magnetometerTimestampArray, magnetometerDataArray);
            Log.i(TAG, "EndMagPrepare...");

            List<String> header = List.of("Time", "X", "Y", "Z");
            List<List<String>> contents = new ArrayList<>();
            for (int i = 0; i < magnetometerTimestampBuffer.size(); i++) {
                contents.add(List.of(
                        // Time
                        String.valueOf(magnetometerTimestampArray[i]),
                        // X, Y, Z
                        String.valueOf(magnetometerDataArray[i * 3]),
                        String.valueOf(magnetometerDataArray[i * 3 + 1]),
                        String.valueOf(magnetometerDataArray[i * 3 + 2])
                ));
            }
            Log.i(TAG, "EndMagCSVPrepare");

            CsvWriter.toCsvFile(header, contents, magnetometerFilePath);
            Log.i(TAG, "EndMagLogging...");
//            MediaScannerConnection.scanFile(getApplicationContext(), new String[]{gyroscopeFilePath}, null, null);
            magnetometerDataBuffer.clear();
            magnetometerTimestampBuffer.clear();
        }

        private void logBarometerData(String filePath) {
            Log.i(TAG, "StartBarLogging...");
            String barometerFilePath = filePath + "_Phone_Bar.csv";
            prepareDataForLogging(barometerTimestampBuffer, barometerDataBuffer, barometerTimestampArray, barometerDataArray);
            Log.i(TAG, "EndBarPrepare...");

            List<String> header = List.of("Time", "hPa");
            List<List<String>> contents = new ArrayList<>();
            for (int i = 0; i < barometerTimestampBuffer.size(); i++) {
                contents.add(List.of(
                        // Time
                        String.valueOf(barometerTimestampArray[i]),
                        // hPa
                        String.valueOf(barometerDataArray[i])
                ));
            }
            Log.i(TAG, "EndBarCSVPrepare");

            CsvWriter.toCsvFile(header, contents, barometerFilePath);
            Log.i(TAG, "EndBarLogging...");
            barometerDataBuffer.clear();
            barometerTimestampBuffer.clear();
        }

        private void logLocationData(String filePath) {
            Log.i(TAG, "StartLocationLogging...");
            String locationFilePath = filePath + "_Phone_Location.csv";
            prepareDataForLogging(locationTimestampBuffer, locationDataBuffer, locationTimestampArray, locationDataArray);
            Log.i(TAG, "EndLocationPrepare...");

            List<String> header = List.of("Time", "Latitude", "Longitude", "Altitude");
            List<List<String>> contents = new ArrayList<>();
            for (int i = 0; i < locationTimestampBuffer.size(); i++) {
                contents.add(List.of(
                        // Time
                        String.valueOf(locationTimestampArray[i]),
                        // Latitude, Longitude, Altitude
                        String.valueOf(locationDataArray[i * 3]),
                        String.valueOf(locationDataArray[i * 3 + 1]),
                        String.valueOf(locationDataArray[i * 3 + 2])
                ));
            }
            Log.i(TAG, "EndLocationCSVPrepare");

            CsvWriter.toCsvFile(header, contents, locationFilePath);
            Log.i(TAG, "EndLocationLogging...");
            locationDataBuffer.clear();
            locationTimestampBuffer.clear();
        }

        private void logAudioData(String filePath, int dataCount, byte[] audioData, WavFileWriter fileWriter) {
            Log.i(TAG, "StartAudioLogging...");
            String audioFilePath = filePath + "_" + phoneAudioStartTime + "_Phone_Audio.wav";
            try {
                fileWriter.openFile(audioFilePath, AUDIO_SAMPLE_RATE_IN_HZ, 16, 1);
                fileWriter.writeData(audioData, 0, dataCount * 2);
                fileWriter.closeFile();
//                MediaScannerConnection.scanFile(getApplicationContext(), new String[]{audioFilePath}, null, null);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            Log.i(TAG, "EndAudioLogging...");
        }

        // Transfer elements from buffers to arrays
        private void prepareDataForLogging(Queue<Long> timestampBuffer, Queue<Double> dataBuffer, long[] timestampArray, double[] dataArray) {
            int index = 0;
            Log.i(TAG, "Number of Data:" + String.valueOf(timestampBuffer.size()));
            for (Long timestamp : timestampBuffer) {
                timestampArray[index++] = timestamp;
            }
            index = 0;
            for (Double value : dataBuffer) {
                dataArray[index++] = value;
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
                    sensorManager
                            .registerListener(
                                    SensorDataListener.this,
                                    sensorManager
                                            .getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD),
                                    MAGNETOMETER_SAMPLE_PERIOD_IN_US);
                    sensorManager
                            .registerListener(
                                    SensorDataListener.this,
                                    sensorManager
                                            .getDefaultSensor(Sensor.TYPE_PRESSURE),
                                    BAROMETER_SAMPLE_PERIOD_IN_US);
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

            if (isMagnetometerLogging && source.equals(magnetometerSensor)) {
                magnetometerTimestampBuffer.add(timestamp);
                for (float value : event.values) {
                    magnetometerDataBuffer.add((double) value);
                }
            }

            if (isBarometerLogging && source.equals(barometerSensor)) {
                barometerTimestampBuffer.add(timestamp);
                for (float value : event.values) {
                    barometerDataBuffer.add((double) value);
                }
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
            uiHandler.removeCallbacks(updateRunnable);
        }

    }

}


