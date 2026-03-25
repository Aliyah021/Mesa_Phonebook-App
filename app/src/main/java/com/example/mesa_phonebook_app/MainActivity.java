package com.example.mesa_phonebook_app;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import android.Manifest;
import android.content.ContentProviderOperation;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    ImageView profileIcon;
    EditText firstName, lastName, phoneNumber, email, address;
    Button saveBtn;
    FloatingActionButton fabSave;

    private static final int PERMISSION_CODE = 200;

    private Uri imageUri;
    private byte[] photoBytes;

    private final ActivityResultLauncher<Intent> imagePickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {

                            Uri uri = result.getData().getData();

                            if (uri == null) {
                                Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            try {
                                imageUri = uri;
                                profileIcon.setImageURI(uri);

                                Bitmap bitmap;

                                if (Build.VERSION.SDK_INT >= 28) {
                                    ImageDecoder.Source source =
                                            ImageDecoder.createSource(getContentResolver(), uri);
                                    bitmap = ImageDecoder.decodeBitmap(source);
                                } else {
                                    bitmap = MediaStore.Images.Media.getBitmap(
                                            getContentResolver(), uri);
                                }

                                ByteArrayOutputStream stream = new ByteArrayOutputStream();
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream);
                                photoBytes = stream.toByteArray();

                            } catch (Exception e) {
                                Toast.makeText(this, "Image loading failed", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        profileIcon = findViewById(R.id.profileIcon);
        firstName = findViewById(R.id.firstName);
        lastName = findViewById(R.id.lastName);
        phoneNumber = findViewById(R.id.phoneNumber);
        email = findViewById(R.id.email);
        address = findViewById(R.id.address);
        saveBtn = findViewById(R.id.saveBtn);
        fabSave = findViewById(R.id.fabSave);

        requestPermissions();

        saveBtn.setOnClickListener(v -> saveContact());
        fabSave.setOnClickListener(v -> saveContact());
        profileIcon.setOnClickListener(v -> openGallery());
    }

    private void requestPermissions() {

        ArrayList<String> permissions = new ArrayList<>();

        permissions.add(Manifest.permission.WRITE_CONTACTS);
        permissions.add(Manifest.permission.READ_CONTACTS);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES);
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        }

        ArrayList<String> permissionList = new ArrayList<>();

        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionList.add(permission);
            }
        }

        if (!permissionList.isEmpty()) {
            ActivityCompat.requestPermissions(
                    this,
                    permissionList.toArray(new String[0]),
                    PERMISSION_CODE
            );
        }
    }

    private void openGallery() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {

                Toast.makeText(this, "Permission required", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        Intent intent = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);

        imagePickerLauncher.launch(intent);
    }

    private void saveContact() {

        String first = firstName.getText().toString().trim();
        String last = lastName.getText().toString().trim();
        String phone = phoneNumber.getText().toString().trim();
        String mail = email.getText().toString().trim();
        String addr = address.getText().toString().trim();

        if (first.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this,
                    "First Name and Phone Number required",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        ArrayList<ContentProviderOperation> ops = new ArrayList<>();

        ops.add(ContentProviderOperation.newInsert(
                        ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build());

        // NAME
        ops.add(ContentProviderOperation.newInsert(
                        ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(
                        ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME,
                        first)
                .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME,
                        last)
                .build());

        // PHONE
        ops.add(ContentProviderOperation.newInsert(
                        ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(
                        ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                .withValue(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        phone)
                .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                .build());

        // EMAIL
        if (!mail.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(
                            ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(
                            ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                            ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                    .withValue(
                            ContactsContract.CommonDataKinds.Email.ADDRESS,
                            mail)
                    .build());
        }

        // ADDRESS
        if (!addr.isEmpty()) {
            ops.add(ContentProviderOperation.newInsert(
                            ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(
                            ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                            ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE)
                    .withValue(
                            ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS,
                            addr)
                    .build());
        }

        // PHOTO
        if (photoBytes != null) {
            ops.add(ContentProviderOperation.newInsert(
                            ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(
                            ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                            ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                    .withValue(
                            ContactsContract.CommonDataKinds.Photo.PHOTO,
                            photoBytes)
                    .build());
        }

        try {
            getContentResolver().applyBatch(
                    ContactsContract.AUTHORITY, ops);

            Toast.makeText(this,
                    "Contact saved successfully!",
                    Toast.LENGTH_LONG).show();

            clearFields();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Failed to save contact",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void clearFields() {

        firstName.setText("");
        lastName.setText("");
        phoneNumber.setText("");
        email.setText("");
        address.setText("");

        profileIcon.setImageResource(R.drawable.baseline_person_24);

        imageUri = null;
        photoBytes = null;
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_CODE) {

            boolean granted = true;

            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    granted = false;
                }
            }

            if (!granted) {
                Toast.makeText(this,
                        "Permissions required for app",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}