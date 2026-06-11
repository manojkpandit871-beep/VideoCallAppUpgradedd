package com.example.videocallapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.bumptech.glide.Glide;
import com.example.videocallapp.databinding.ActivityMainBinding;
import com.example.videocallapp.model.UserProfile;
import com.example.videocallapp.ui.CallHistoryActivity;
import com.example.videocallapp.ui.ProfileActivity;
import com.example.videocallapp.utils.NotificationHelper;
import com.example.videocallapp.utils.PermissionHelper;
import com.example.videocallapp.utils.ProfileManager;
import com.example.videocallapp.utils.ThemeManager;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ProfileManager profileManager;
    private ThemeManager themeManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Install splash screen BEFORE super.onCreate
        SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);

        // Apply saved theme
        themeManager = ThemeManager.getInstance(this);
        themeManager.applyTheme();

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Set Toolbar
        setSupportActionBar(binding.toolbar);

        profileManager = ProfileManager.getInstance(this);

        // Create notification channels
        NotificationHelper.createChannels(this);

        // Request permissions
        if (!PermissionHelper.hasCallPermissions(this)) {
            PermissionHelper.requestCallPermissions(this);
        }
        PermissionHelper.requestNotificationPermission(this);

        // Load existing profile
        loadProfile();

        // Pre-fill a random User ID if empty
        if (TextUtils.isEmpty(binding.etUserId.getText())) {
            binding.etUserId.setText("User_" + (int)(Math.random() * 9000 + 1000));
        }

        // Start Video Call
        binding.btnStartCall.setOnClickListener(v -> startCall());

        // Profile avatar click → open profile screen
        binding.imgProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        UserProfile profile = profileManager.loadProfile();
        if (profile.getPhotoUri() != null && !profile.getPhotoUri().isEmpty()) {
            Glide.with(this)
                 .load(Uri.parse(profile.getPhotoUri()))
                 .placeholder(R.drawable.ic_person_placeholder)
                 .circleCrop()
                 .into(binding.imgProfile);
        } else {
            binding.imgProfile.setImageResource(R.drawable.ic_person_placeholder);
        }

        if (!TextUtils.isEmpty(profile.getDisplayName())) {
            binding.tvWelcome.setText("Hello, " + profile.getDisplayName() + "!");
        }

        // Pre-fill saved username if present
        if (!TextUtils.isEmpty(profile.getUserId())
                && TextUtils.isEmpty(binding.etUserId.getText())) {
            binding.etUserId.setText(profile.getUserId());
        }
    }

    private void startCall() {
        String userId = binding.etUserId.getText().toString().trim();
        String callId = binding.etCallId.getText().toString().trim();

        if (TextUtils.isEmpty(userId)) {
            Toast.makeText(this, "Please enter User ID", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(callId)) {
            Toast.makeText(this, "Please enter Call Room ID", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save user ID to profile
        UserProfile profile = profileManager.loadProfile();
        if (TextUtils.isEmpty(profile.getUserId())) {
            profile.setUserId(userId);
            profile.setUserName(userId);
            profile.setDisplayName(userId);
            profileManager.saveProfile(profile);
        }

        Intent intent = new Intent(this, CallActivity.class);
        intent.putExtra("userID",   userId);
        intent.putExtra("userName", userId + "_Name");
        intent.putExtra("callID",   callId);
        startActivity(intent);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_history) {
            startActivity(new Intent(this, CallHistoryActivity.class));
            return true;
        } else if (id == R.id.action_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        } else if (id == R.id.action_theme) {
            showThemeDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showThemeDialog() {
        String[] options = {"System Default", "Light", "Dark"};
        int current = themeManager.getCurrentTheme();

        new AlertDialog.Builder(this)
                .setTitle("Choose Theme")
                .setSingleChoiceItems(options, current, (dialog, which) -> {
                    themeManager.setTheme(which);
                    dialog.dismiss();
                    recreate();
                })
                .show();
    }
}
