package com.ultraposer.ultraposerlogger;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.util.ArrayList;

public class FileSelectionActivity extends AppCompatActivity {

    private ListView listViewFiles;
    private Button buttonBack;
    private ArrayList<String> fileNames;
    private String dirPath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_selection);

        listViewFiles = findViewById(R.id.listViewFiles);
        buttonBack = findViewById(R.id.buttonBack);

        dirPath = getApplicationContext().getExternalFilesDir(null) + "/configurations";
        fileNames = new ArrayList<>();

        // Get list of JSON files in the directory
        File directory = new File(dirPath);
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile() && file.getName().endsWith(".json")) {
                    fileNames.add(file.getName());
                }
            }
        }

        // Set up the list view with file names
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, fileNames);
        listViewFiles.setAdapter(adapter);

        // Set up item click listener
        listViewFiles.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String fileName = fileNames.get(position);
                Uri fileUri = Uri.fromFile(new File(dirPath, fileName));

                // Load the selected file
                loadSelectedFile(fileUri);

                // Return to MainActivity
                Intent intent = new Intent(FileSelectionActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });

        buttonBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Go back to PopupActivity
                finish();
            }
        });
    }

    private void loadSelectedFile(Uri uri) {
        // Implement your logic to load the configuration file
        SensorItemsInit sensorItemsInit = new SensorItemsInit(getApplicationContext());
        sensorItemsInit.loadSensorItemsFromUri(uri);
    }
}