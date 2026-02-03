package com.example.unifindhubapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapPickerActivity extends FragmentActivity implements OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private GoogleMap mMap;
    private EditText editTextSearch;
    private TextView textViewSelectedLocation, textViewCoordinates;
    private Button buttonConfirm;

    private FusedLocationProviderClient fusedLocationClient;
    private Marker selectedMarker;
    private LatLng selectedLatLng;
    private String selectedLocationName = "";

    private final double defaultLatitude = 3.0738; // Shah Alam
    private final double defaultLongitude = 101.5183;
    private final float defaultZoom = 15f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_picker);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        initializeViews();

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        checkLocationPermission();
    }

    private void initializeViews() {
        editTextSearch = findViewById(R.id.editTextSearch);
        textViewSelectedLocation = findViewById(R.id.textViewSelectedLocation);
        textViewCoordinates = findViewById(R.id.textViewCoordinates);

        Button buttonSearch = findViewById(R.id.btnSearch);
        Button buttonCurrentLocation = findViewById(R.id.btnCurrentLocation);
        buttonConfirm = findViewById(R.id.btnConfirmLocation);

        buttonSearch.setOnClickListener(v -> searchLocation());
        buttonCurrentLocation.setOnClickListener(v -> goToCurrentLocation());
        buttonConfirm.setOnClickListener(v -> confirmLocation());
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                enableLocationFeatures();
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        configureMap();

        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableLocationFeatures();
        } else {
            LatLng defaultLoc = new LatLng(defaultLatitude, defaultLongitude);
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLoc, defaultZoom));
        }

        mMap.setOnMapClickListener(latLng -> {
            updateSelectedLocation(latLng);
            getAddressFromLatLng(latLng);
        });
    }

    private void configureMap() {
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setCompassEnabled(true);
        mMap.getUiSettings().setMyLocationButtonEnabled(true);
        mMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
    }

    private void enableLocationFeatures() {
        if (mMap == null) return;

        try {
            mMap.setMyLocationEnabled(true);
            getLastKnownLocation();
        } catch (SecurityException ignored) {
        }
    }

    private void getLastKnownLocation() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                LatLng current = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(current, defaultZoom));
                updateSelectedLocation(current);
                getAddressFromLatLng(current);
            }
        });
    }

    // =================== ACTIONS ===================

    private void searchLocation() {
        String query = editTextSearch.getText().toString().trim();
        if (TextUtils.isEmpty(query)) {
            Toast.makeText(this, "Enter a location", Toast.LENGTH_SHORT).show();
            return;
        }

        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> results = geocoder.getFromLocationName(query, 1);
            if (results != null && !results.isEmpty()) {
                LatLng latLng = new LatLng(
                        results.get(0).getLatitude(),
                        results.get(0).getLongitude());

                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, defaultZoom));
                updateSelectedLocation(latLng);
                getAddressFromLatLng(latLng);
            } else {
                Toast.makeText(this, "Location not found", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "Search error", Toast.LENGTH_SHORT).show();
        }
    }

    private void goToCurrentLocation() {
        checkLocationPermission();
        getLastKnownLocation();
    }

    private void confirmLocation() {
        if (selectedLatLng == null) {
            Toast.makeText(this, "Please select a location", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent();
        intent.putExtra("latitude", selectedLatLng.latitude);
        intent.putExtra("longitude", selectedLatLng.longitude);
        intent.putExtra("locationName", selectedLocationName);

        setResult(RESULT_OK, intent);
        finish();
    }

    // =================== HELPERS ===================

    private void updateSelectedLocation(LatLng latLng) {
        selectedLatLng = latLng;

        textViewCoordinates.setText(String.format(
                Locale.getDefault(),
                "Lat: %.5f, Lng: %.5f",
                latLng.latitude,
                latLng.longitude));

        if (selectedMarker != null) selectedMarker.remove();

        selectedMarker = mMap.addMarker(new MarkerOptions()
                .position(latLng)
                .title("Selected Location")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
    }

    private void getAddressFromLatLng(LatLng latLng) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> list = geocoder.getFromLocation(
                    latLng.latitude, latLng.longitude, 1);

            if (list != null && !list.isEmpty()) {
                Address a = list.get(0);
                selectedLocationName = a.getAddressLine(0);
            } else {
                selectedLocationName = "Location selected";
            }
        } catch (IOException e) {
            selectedLocationName = "Location selected";
        }

        textViewSelectedLocation.setText(selectedLocationName);
    }

    @Override
    public void onBackPressed() {
        setResult(RESULT_CANCELED);
        finish();
    }
}
