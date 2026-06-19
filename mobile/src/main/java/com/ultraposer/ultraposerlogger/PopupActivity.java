package com.ultraposer.ultraposerlogger;

import android.content.Intent;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class PopupActivity extends AppCompatActivity {

    private SensorItemsInit sensorItemsInit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Set the content view
        setContentView(R.layout.activity_popup);

        // Adjust window parameters
        Window window = getWindow();
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = (int) (getResources().getDisplayMetrics().widthPixels * 0.8);
        params.y = (int) (getResources().getDisplayMetrics().heightPixels * 0.35);
        window.setAttributes(params);


        // Initialize the SensorItemsInit instance
        sensorItemsInit = new SensorItemsInit(getApplicationContext());

        Button buttonLoadConfig = findViewById(R.id.buttonLoadConfig);
        Button buttonSaveConfig = findViewById(R.id.buttonSaveConfig);

        buttonLoadConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start the FileSelectionActivity to display the list of files
                Intent intent = new Intent(PopupActivity.this, FileSelectionActivity.class);
                startActivity(intent);

            }
        });

        buttonSaveConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Implement your save configuration logic here
                sensorItemsInit.saveSensorItems();
                Toast.makeText(PopupActivity.this, "Configuration Saved", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // If the user clicks outside the pop-up window, finish the activity
        if (event.getAction() == MotionEvent.ACTION_DOWN && isOutOfBounds(this, event)) {
            finish();
            return true;
        }
        return super.onTouchEvent(event);
    }

    private boolean isOutOfBounds(PopupActivity context, MotionEvent event) {
        int x = (int) event.getX();
        int y = (int) event.getY();
        int slop = ViewConfiguration.get(context).getScaledWindowTouchSlop();
        View decorView = context.getWindow().getDecorView();
        return (x < -slop || y < -slop || x > (decorView.getWidth() + slop) || y > (decorView.getHeight() + slop));
    }
}