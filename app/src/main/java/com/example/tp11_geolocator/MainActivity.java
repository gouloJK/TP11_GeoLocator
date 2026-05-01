package com.example.tp11_geolocator;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.LocationProvider;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private double lat;
    private double lng;
    private double alt;
    private float acc;

    private TextView tvLat;
    private TextView tvLng;
    private TextView tvAlt;
    private TextView tvAcc;
    private TextView tvStatus;
    private TextView tvServer;

    private RequestQueue requestQueue;
    private LocationManager locationManager;

    // For Emulator use 10.0.2.2, for real phone use your IP
    private final String SERVER_URL = "http://10.0.2.2:8080/TP11_geolocator_server/api/save_location.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvLat = findViewById(R.id.tvLat);
        tvLng = findViewById(R.id.tvLng);
        tvAlt = findViewById(R.id.tvAlt);
        tvAcc = findViewById(R.id.tvAcc);
        tvStatus = findViewById(R.id.tvStatus);
        tvServer = findViewById(R.id.tvServer);

        requestQueue = Volley.newRequestQueue(this);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        checkPermissions();
    }

    private void checkPermissions() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }, 1);
            return;
        }
        startLocationUpdates();
    }

    @Override
    public void onRequestPermissionsResult(int code, @NonNull String[] perms, @NonNull int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == 1 && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        } else {
            tvStatus.setText("Permissions denied");
            Toast.makeText(this, "Permissions required for GPS", Toast.LENGTH_LONG).show();
        }
    }

    private void startLocationUpdates() {
        try {
            locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    60000,
                    150,
                    locationListener
            );
            tvStatus.setText("GPS listening...");
        } catch (SecurityException e) {
            tvStatus.setText("Error: " + e.getMessage());
        }
    }

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            lat = location.getLatitude();
            lng = location.getLongitude();
            alt = location.getAltitude();
            acc = location.getAccuracy();

            updateDisplay();
            sendToServer();
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
            String statusText;
            switch (status) {
                case LocationProvider.OUT_OF_SERVICE:
                    statusText = "OUT OF SERVICE";
                    break;
                case LocationProvider.TEMPORARILY_UNAVAILABLE:
                    statusText = "UNAVAILABLE";
                    break;
                case LocationProvider.AVAILABLE:
                    statusText = "AVAILABLE";
                    break;
                default:
                    statusText = "UNKNOWN";
            }
            tvStatus.setText("GPS Status: " + statusText);
        }

        @Override
        public void onProviderEnabled(@NonNull String provider) {
            tvStatus.setText("GPS Enabled");
            Toast.makeText(MainActivity.this, "GPS Enabled", Toast.LENGTH_SHORT).show();
        }

        @Override
        public void onProviderDisabled(@NonNull String provider) {
            tvStatus.setText("GPS Disabled");
            Toast.makeText(MainActivity.this, "GPS Disabled", Toast.LENGTH_LONG).show();
        }
    };

    private void updateDisplay() {
        tvLat.setText(String.format(Locale.US, "Latitude: %.6f", lat));
        tvLng.setText(String.format(Locale.US, "Longitude: %.6f", lng));
        tvAlt.setText(String.format(Locale.US, "Altitude: %.1f m", alt));
        tvAcc.setText(String.format(Locale.US, "Accuracy: %.2f m", acc));

        String msg = String.format("Lat: %.4f, Lng: %.4f", lat, lng);
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void sendToServer() {
        StringRequest request = new StringRequest(
                Request.Method.POST,
                SERVER_URL,
                response -> {
                    tvServer.setText("Server: " + response);
                    Toast.makeText(MainActivity.this, response, Toast.LENGTH_SHORT).show();
                },
                error -> {
                    String errorMsg;
                    if (error.networkResponse != null) {
                        errorMsg = "HTTP " + error.networkResponse.statusCode;
                    } else if (error.getMessage() != null) {
                        errorMsg = error.getMessage();
                    } else {
                        errorMsg = "Unknown error";
                    }
                    tvServer.setText("Server Error: " + errorMsg);
                    Toast.makeText(MainActivity.this, "Error: " + errorMsg, Toast.LENGTH_LONG).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                HashMap<String, String> params = new HashMap<>();
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lng));

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                params.put("datePosition", sdf.format(new Date()));

                // Use Android ID as device identifier
                String deviceId = android.provider.Settings.Secure.getString(
                        getContentResolver(),
                        android.provider.Settings.Secure.ANDROID_ID
                );
                params.put("imei", deviceId != null ? deviceId : "unknown");

                return params;
            }
        };

        requestQueue.add(request);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
        }
        if (requestQueue != null) {
            requestQueue.cancelAll(request -> true);
        }
    }
}