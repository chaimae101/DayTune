package com.example.daytune;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;

public class ProfileActivity extends AppCompatActivity {

    private static final String PREFS = "daytune_prefs";
    private static final String KEY_PROFILE_IMAGE_URI = "profile_image_uri";

    // user info keys
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_GENDER = "user_gender";
    private static final String KEY_USER_AGE = "user_age";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_PHONE = "user_phone";

    private SharedPreferences prefs;

    private ImageView profileImage;
    private TextView userName;

    private EditText editName;
    private EditText editAge;
    private MaterialAutoCompleteTextView editGender;

    private TextInputEditText editEmail;
    private TextInputEditText editPhone;

    private Uri pendingCameraUri;

    private ActivityResultLauncher<String[]> pickImageLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;

    private final String[] genders = {"Male", "Female"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        // UI elements
        profileImage = findViewById(R.id.profileImage);
        userName = findViewById(R.id.userName);

        editName = findViewById(R.id.editName);
        editAge = findViewById(R.id.editAge);
        editGender = findViewById(R.id.editGender);

        editEmail = findViewById(R.id.editEmail);
        editPhone = findViewById(R.id.editPhone);

        registerActivityResultLaunchers();

        // Gender dropdown (Male/Female)
        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(
                this,
                com.google.android.material.R.layout.mtrl_auto_complete_simple_item,
                genders
        );
        editGender.setAdapter(genderAdapter);

        // Prevent typing in gender dropdown
        editGender.setInputType(InputType.TYPE_NULL);
        editGender.setKeyListener(null);
        editGender.setCursorVisible(false);

        // Show dropdown on tap
        editGender.setOnClickListener(v -> editGender.showDropDown());

        // Load saved data
        String name = prefs.getString(KEY_USER_NAME, "");
        String gender = prefs.getString(KEY_USER_GENDER, "");
        int age = prefs.getInt(KEY_USER_AGE, 0);
        String email = prefs.getString(KEY_USER_EMAIL, "");
        String phone = prefs.getString(KEY_USER_PHONE, "");

        // Personal info
        userName.setText(TextUtils.isEmpty(name) ? getString(R.string.profile_username_default) : name);
        editName.setText(name);
        editGender.setText(gender, false);
        editAge.setText(age <= 0 ? "" : String.valueOf(age));
        editEmail.setText(email);
        editPhone.setText(phone);

        // Save when leaving fields
        editName.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String vName = editName.getText() == null ? "" : editName.getText().toString().trim();
                prefs.edit().putString(KEY_USER_NAME, vName).apply();
                userName.setText(TextUtils.isEmpty(vName) ? getString(R.string.profile_username_default) : vName);
            }
        });

        editAge.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String s = editAge.getText() == null ? "" : editAge.getText().toString().trim();
                int vAge = 0;
                try { vAge = Integer.parseInt(s); } catch (Exception ignored) {}
                prefs.edit().putInt(KEY_USER_AGE, vAge).apply();
            }
        });

        editGender.setOnItemClickListener((parent, view, position, id) -> {
            String vGender = genders[position];
            prefs.edit().putString(KEY_USER_GENDER, vGender).apply();
        });

        editEmail.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String vEmail = editEmail.getText() == null ? "" : editEmail.getText().toString().trim();
                prefs.edit().putString(KEY_USER_EMAIL, vEmail).apply();
            }
        });

        editPhone.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String vPhone = editPhone.getText() == null ? "" : editPhone.getText().toString().trim();
                prefs.edit().putString(KEY_USER_PHONE, vPhone).apply();
            }
        });

        // Profile picture: tap to set from camera/gallery
        loadProfileImageFromPrefs();
        profileImage.setOnClickListener(v -> showProfileImageChooser());

        Button logoutButton = findViewById(R.id.logoutButton);
        logoutButton.setOnClickListener(v -> finish());
    }

    private void registerActivityResultLaunchers() {
        // Pick image (persistable access)
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri == null) return;
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (SecurityException ignored) { }
                    saveAndShowProfileImage(uri);
                }
        );

        // Take picture (camera app) into a FileProvider uri
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && pendingCameraUri != null) {
                        saveAndShowProfileImage(pendingCameraUri);
                    }
                }
        );
    }

    private void showProfileImageChooser() {
        String[] items = new String[]{"Take photo", "Choose from gallery", "Remove"};
        new AlertDialog.Builder(this)
                .setTitle("Profile picture")
                .setItems(items, (d, which) -> {
                    if (which == 0) startCameraCapture();
                    else if (which == 1) pickImageLauncher.launch(new String[]{"image/*"});
                    else {
                        prefs.edit().remove(KEY_PROFILE_IMAGE_URI).apply();
                        profileImage.setImageResource(R.mipmap.ic_launcher);
                    }
                })
                .show();
    }

    private void startCameraCapture() {
        Uri uri = createCameraImageUri();
        if (uri == null) {
            Toast.makeText(this, "Could not create image file", Toast.LENGTH_SHORT).show();
            return;
        }
        pendingCameraUri = uri;
        takePictureLauncher.launch(uri);
    }

    private Uri createCameraImageUri() {
        try {
            File dir = new File(getFilesDir(), "profile");
            if (!dir.exists() && !dir.mkdirs()) return null;

            File file = new File(dir, "profile_" + System.currentTimeMillis() + ".jpg");
            return FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );
        } catch (Exception e) {
            return null;
        }
    }

    private void loadProfileImageFromPrefs() {
        String uriStr = prefs.getString(KEY_PROFILE_IMAGE_URI, null);
        if (uriStr == null || uriStr.trim().isEmpty()) return;

        try {
            Uri uri = Uri.parse(uriStr);
            profileImage.setImageURI(null);
            profileImage.setImageURI(uri);
        } catch (Exception ignored) { }
    }

    private void saveAndShowProfileImage(Uri uri) {
        prefs.edit().putString(KEY_PROFILE_IMAGE_URI, String.valueOf(uri)).apply();
        profileImage.setImageURI(null);
        profileImage.setImageURI(uri);
    }
}
