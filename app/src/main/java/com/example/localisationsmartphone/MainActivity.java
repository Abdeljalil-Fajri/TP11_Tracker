package com.example.localisationsmartphone;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.LocationProvider;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1;
    private static final String SERVER_URL =
            "http://10.0.2.2/localisation/createPosition.php";

    private double currentLatitude = 0;
    private double currentLongitude = 0;
    private double currentAltitude = 0;
    private float currentAccuracy = 0;
    private boolean locationReady = false;

    private TextView tvLatitude, tvLongitude, tvAltitude,
            tvAccuracy, tvDeviceId, tvTimestamp, tvStatus, tvLog;
    private Button btnSend, btnClear;
    private RequestQueue requestQueue;
    private StringBuilder logBuilder = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvLatitude  = findViewById(R.id.tvLatitude);
        tvLongitude = findViewById(R.id.tvLongitude);
        tvAltitude  = findViewById(R.id.tvAltitude);
        tvAccuracy  = findViewById(R.id.tvAccuracy);
        tvDeviceId  = findViewById(R.id.tvDeviceId);
        tvTimestamp = findViewById(R.id.tvTimestamp);
        tvStatus    = findViewById(R.id.tvStatus);
        tvLog       = findViewById(R.id.tvLog);
        btnSend     = findViewById(R.id.btnSend);
        btnClear    = findViewById(R.id.btnClear);

        requestQueue = Volley.newRequestQueue(getApplicationContext());

        // Show device ID immediately
        tvDeviceId.setText(getDeviceIdentifier());

        btnSend.setOnClickListener(v -> {
            if (locationReady) {
                sendLocationToServer(currentLatitude, currentLongitude);
            }
        });

        btnClear.setOnClickListener(v -> {
            logBuilder.setLength(0);
            tvLog.setText("No activity yet.");
            tvLatitude.setText("---");
            tvLongitude.setText("---");
            tvAltitude.setText("---");
            tvAccuracy.setText("---");
            tvTimestamp.setText("---");
            tvStatus.setText("Cleared");
            locationReady = false;
            btnSend.setEnabled(false);
        });

        requestPermissionsAndStartGPS();
    }

    private String getDeviceIdentifier() {
        SharedPreferences prefs =
                getSharedPreferences("tracker_prefs", Context.MODE_PRIVATE);
        String id = prefs.getString("device_id", null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString("device_id", id).apply();
        }
        return id;
    }

    private void requestPermissionsAndStartGPS() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }, PERMISSION_REQUEST_CODE);
        } else {
            startLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        } else {
            tvStatus.setText("Permission denied");
            appendLog("Permission denied by user");
        }
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        LocationManager locationManager =
                (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        tvStatus.setText("Searching for GPS signal...");
        appendLog("GPS listener started");

        locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                60000,
                150,
                new LocationListener() {
                    @Override
                    public void onLocationChanged(@NonNull Location location) {
                        currentLatitude  = location.getLatitude();
                        currentLongitude = location.getLongitude();
                        currentAltitude  = location.getAltitude();
                        currentAccuracy  = location.getAccuracy();
                        locationReady    = true;

                        String timestamp = new SimpleDateFormat(
                                "yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                                .format(new Date());

                        tvLatitude.setText(String.valueOf(currentLatitude));
                        tvLongitude.setText(String.valueOf(currentLongitude));
                        tvAltitude.setText(currentAltitude + " m");
                        tvAccuracy.setText(currentAccuracy + " m");
                        tvTimestamp.setText(timestamp);
                        tvStatus.setText("Location acquired");
                        btnSend.setEnabled(true);

                        appendLog("New position: "
                                + currentLatitude + ", " + currentLongitude);
                        sendLocationToServer(currentLatitude, currentLongitude);
                    }

                    @Override
                    public void onStatusChanged(String provider,
                                                int status, Bundle extras) {
                        String label;
                        switch (status) {
                            case LocationProvider.OUT_OF_SERVICE:
                                label = "Out of service";
                                break;
                            case LocationProvider.TEMPORARILY_UNAVAILABLE:
                                label = "Temporarily unavailable";
                                break;
                            default:
                                label = "Available";
                        }
                        appendLog("Provider " + provider + ": " + label);
                    }

                    @Override
                    public void onProviderEnabled(@NonNull String provider) {
                        Toast.makeText(getApplicationContext(),
                                "Provider enabled: " + provider,
                                Toast.LENGTH_SHORT).show();
                        appendLog("Provider enabled: " + provider);
                    }

                    @Override
                    public void onProviderDisabled(@NonNull String provider) {
                        Toast.makeText(getApplicationContext(),
                                "Provider disabled: " + provider,
                                Toast.LENGTH_SHORT).show();
                        appendLog("Provider disabled: " + provider);
                    }
                });
    }

    private void sendLocationToServer(final double lat, final double lon) {
        tvStatus.setText("Sending to server...");
        appendLog("Sending to server...");

        StringRequest request = new StringRequest(
                Request.Method.POST,
                SERVER_URL,
                response -> {
                    tvStatus.setText("Saved to database");
                    appendLog("Server response: " + response);
                    Toast.makeText(getApplicationContext(),
                            "Location saved!", Toast.LENGTH_SHORT).show();
                },
                error -> {
                    tvStatus.setText("Transmission error");
                    appendLog("Error: " + error.getMessage());
                    Toast.makeText(getApplicationContext(),
                            "Send failed", Toast.LENGTH_SHORT).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() throws AuthFailureError {
                String deviceId = getDeviceIdentifier();
                tvDeviceId.setText(deviceId);

                String timestamp = new SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        .format(new Date());

                Map<String, String> params = new HashMap<>();
                params.put("latitude",      String.valueOf(lat));
                params.put("longitude",     String.valueOf(lon));
                params.put("date_position", timestamp);
                params.put("imei",          deviceId);
                return params;
            }
        };

        requestQueue.add(request);
    }

    private void appendLog(String message) {
        String timestamp = new SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                .format(new Date());
        logBuilder.insert(0, "[" + timestamp + "] " + message + "\n");
        tvLog.setText(logBuilder.toString());
    }
}