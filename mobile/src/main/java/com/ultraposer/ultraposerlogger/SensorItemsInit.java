package com.ultraposer.ultraposerlogger;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

public class SensorItemsInit {

    private static List<Object> items = new ArrayList<>();
    private static HashMap<String, Integer> switchClickableUltraPose = new HashMap<>();
    private static HashMap<String, Integer> switchStateUltraPose = new HashMap<>();
    private static List<SensorItem> sensorItems = new ArrayList<>();
    private final static String TAG = "SensorItemsInit_TAG";
    private Context context;

    public SensorItemsInit(Context context) {
        this.context = context;
        if (items.isEmpty()) {
            loadDefaultSensorItems();
        }
    }

    protected void loadDefaultSensorItems() {
        // Define the directory and file path
        File dir = new File(context.getExternalFilesDir(null), "configurations");
        File file = new File(dir, "default_configuration.json");

        // Check if directory exists, if not, create it
        if (!dir.exists()) {
            if (dir.mkdirs()) {
                Log.i(TAG, "Directory created: " + dir.getPath());
            } else {
                Log.e(TAG, "Failed to create directory: " + dir.getPath());
                return;
            }
        }

        // create default configuration.json file
        try (FileWriter writer = new FileWriter(file)) {
            String defaultConfig = "[\n" +
                    "    {\n" +
                    "        \"title\": \"PHONE INERTIAL SENSORS\",\n" +
                    "        \"isClickable\": -1,\n" +
                    "        \"isChecked\": -1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Accelerometer\",\n" +
                    "        \"description\": \"Linear Acceleration\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 250\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Gravity\",\n" +
                    "        \"description\": \"Gravity Vector\",\n" +
                    "        \"isClickable\": 0,\n" +
                    "        \"isChecked\": 0\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Gyroscope\",\n" +
                    "        \"description\": \"Rotation Rate\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 250\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Orientation\",\n" +
                    "        \"description\": \"Device Orientation\",\n" +
                    "        \"isClickable\": 0,\n" +
                    "        \"isChecked\": 0\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Audio\",\n" +
                    "        \"description\": \"Device Audio Recording\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 48000\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"PHONE ULTRASOUND SENSORS\",\n" +
                    "        \"isClickable\": -1,\n" +
                    "        \"isChecked\": -1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Ultrasound Doppler\",\n" +
                    "        \"description\": \"Single Frequency Ultrasound\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 48000\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Ultrasound Range-Doppler\",\n" +
                    "        \"description\": \"Zadoff-Chu Ultrasound\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 48000\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"WATCH INERTIAL SENSORS\",\n" +
                    "        \"isClickable\": -1,\n" +
                    "        \"isChecked\": -1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Watch Accelerometer\",\n" +
                    "        \"description\": \"Linear Acceleration\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Watch Gravity\",\n" +
                    "        \"description\": \"Gravity Vector\",\n" +
                    "        \"isClickable\": 0,\n" +
                    "        \"isChecked\": 0\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Watch Gyroscope\",\n" +
                    "        \"description\": \"Rotation Rate\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Watch Orientation\",\n" +
                    "        \"description\": \"Device Orientation\",\n" +
                    "        \"isClickable\": 0,\n" +
                    "        \"isChecked\": 0\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Watch Audio\",\n" +
                    "        \"description\": \"Device Orientation\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"WATCH ULTRASOUND SENSORS\",\n" +
                    "        \"isClickable\": -1,\n" +
                    "        \"isChecked\": -1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Watch Ultrasound Doppler\",\n" +
                    "        \"description\": \"Single Frequency Ultrasound\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Watch Ultrasound Range-Doppler\",\n" +
                    "        \"description\": \"Zadoff-Chu Ultrasound\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"PHONE NON-INERTIAL SENSORS\",\n" +
                    "        \"isClickable\": -1,\n" +
                    "        \"isChecked\": -1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Magnetometer\",\n" +
                    "        \"description\": \"Magnetic Heading\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 0,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 25\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Barometer\",\n" +
                    "        \"description\": \"Altitude & Pressure\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 0,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 25\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"Phone Location\",\n" +
                    "        \"description\": \"GPS Location\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 0\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"ESENSE EARBUD SENSORS\",\n" +
                    "        \"isClickable\": -1,\n" +
                    "        \"isChecked\": -1\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"eSense Accelerometer\",\n" +
                    "        \"description\": \"Linear Acceleration\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 25\n" +
                    "        }\n" +
                    "    },\n" +
                    "    {\n" +
                    "        \"title\": \"eSense Gyroscope\",\n" +
                    "        \"description\": \"Rotation Rate\",\n" +
                    "        \"isClickable\": 1,\n" +
                    "        \"isChecked\": 1,\n" +
                    "        \"configs\": {\n" +
                    "            \"sample_rate\": 25\n" +
                    "        }\n" +
                    "    }\n" +
                    "]";
            writer.write(defaultConfig);
            Log.i(TAG, "Default configuration.json file created");
        } catch (IOException e) {
            Log.e(TAG, "Error creating configuration.json file: " + e.getMessage());
        }
        // load JSON file
        readJSONFile(file);
    }

    protected void loadSensorItemsFromUri(Uri uri) {
        Log.i(TAG, "loadSensorItemsFromUri");
        try {
            File file = new File(uri.getPath());
            if (!file.exists()) {
                Log.e(TAG, "Configuration file not found: " + uri.getPath());
                return;
            } 
            // load JSON file
            readJSONFile(file);
        } catch (Exception e) {
            Log.e(TAG, "Failed to load configuration from URI", e);
        }
    }

    private void readJSONFile(File file) {
        try (FileReader reader = new FileReader(file)) {
            Gson gson = new Gson();
            Type sensorListType = new TypeToken<List<SensorItem>>() {}.getType();
            sensorItems = gson.fromJson(reader, sensorListType);

            items.clear();
            switchClickableUltraPose.clear();
            switchStateUltraPose.clear();

            Log.i(TAG, "Load " + file);
            for (SensorItem item : sensorItems) {
                if (item.getDescription() == null) {
                    items.add(item.getTitle());
                    switchClickableUltraPose.put(item.getTitle(), -1);
                    switchStateUltraPose.put(item.getTitle(), -1);
                } else {
                    items.add(item);
                    switchClickableUltraPose.put(item.getTitle(), item.isClickable() ? 1 : 0);
                    switchStateUltraPose.put(item.getTitle(), item.isChecked() ? 1 : 0);
                }
            }
        } catch (IOException e) {
            Log.w(TAG, "Error reading configuration file", e);
        }
    }

    public List<Object> getItems() {
        return items;
    }

    public HashMap<String, Integer> getSwitchClickable() {
        return switchClickableUltraPose;
    }

    public HashMap<String, Integer> getSwitchState() {
        return switchStateUltraPose;
    }

    protected void saveSensorItems() {
        Log.i(TAG, "saveSensorItems");
        String filePath = context.getExternalFilesDir(null) + "configurations/configuration.json";
        try (FileWriter writer = new FileWriter(filePath)) {
            Gson gson = new Gson();
            gson.toJson(sensorItems, writer);
        } catch (IOException e) {
            Log.w(TAG, e);
            Log.w(TAG, System.getProperty("user.dir"));
        }
    }
}