package com.example.videocallapp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.videocallapp.db.AppDatabase;
import com.example.videocallapp.model.CallRecord;
import com.example.videocallapp.utils.CallTimer;
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallConfig;
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallFragment;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hosts the ZEGOCLOUD call fragment.
 * Adds call timer overlay and saves call record to Room DB on completion.
 */
public class CallActivity extends AppCompatActivity {

    // ⚠️ Replace with your own credentials from https://console.zegocloud.com
    private static final long   APP_ID   = 12689723L;
    private static final String APP_SIGN = "ebd09eca9e87dbaa55b3fd8cb152b175a329c4ae577bfc547eb1c4d0ac464b79";

    private CallTimer timer;
    private TextView  tvCallTimer;
    private long      callStartTime;
    private String    userID;
    private String    callID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_call);

        tvCallTimer = findViewById(R.id.tv_call_timer);

        userID  = getIntent().getStringExtra("userID");
        String userName = getIntent().getStringExtra("userName");
        callID  = getIntent().getStringExtra("callID");

        addCallFragment(userID, userName, callID);
    }

    private void addCallFragment(String userID, String userName, String callID) {
        ZegoUIKitPrebuiltCallConfig config = ZegoUIKitPrebuiltCallConfig.oneOnOneVideoCall();

        ZegoUIKitPrebuiltCallFragment fragment =
                ZegoUIKitPrebuiltCallFragment.newInstance(
                        APP_ID, APP_SIGN, userID, userName, callID, config
                );

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commitNow();

        // Start timer after fragment is attached
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            callStartTime = System.currentTimeMillis();
            timer = new CallTimer(tvCallTimer);
            tvCallTimer.setVisibility(View.VISIBLE);
            timer.start();
        }, 1000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            long duration = timer.getElapsedSeconds();
            timer.stop();
            saveCallRecord(duration);
        }
    }

    private void saveCallRecord(long durationSeconds) {
        String type = durationSeconds > 0 ? "OUTGOING" : "MISSED";
        CallRecord record = new CallRecord(
                userID != null ? userID : "Unknown",
                callID != null ? callID : "Unknown",
                System.currentTimeMillis(),
                durationSeconds,
                type
        );

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            AppDatabase.getInstance(getApplicationContext())
                       .callDao()
                       .insert(record);
            executor.shutdown();
        });
    }
}
