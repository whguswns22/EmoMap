package com.example.emomap;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.Calendar;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private ActivityResultLauncher<Intent> emotionResultLauncher;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private static final String CHANNEL_ID = "blacklist_channel";
    private String lastNotifiedMarker = ""; // [복구] 중복 알림 방지용 변수

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        createNotificationChannel();
        requestAppPermissions();

        emotionResultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        String emotion = result.getData().getStringExtra("selected_emotion");
                        if (mMap != null && emotion != null) {
                            showMemoInputDialog(emotion);
                        }
                    }
                }
        );

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        FloatingActionButton btnRecord = findViewById(R.id.btnRecord);
        btnRecord.setOnClickListener(v -> emotionResultLauncher.launch(new Intent(this, SubActivity.class)));

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_record) emotionResultLauncher.launch(new Intent(this, SubActivity.class));
            else if (item.getItemId() == R.id.nav_stats) startActivity(new Intent(this, StatisticsActivity.class));
            return true;
        });

        initLocationListener();
    }

    private void showMemoInputDialog(String emotion) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("📝 한 줄 메모 추가");
        builder.setMessage("이 장소에 짧은 기억을 남겨보세요.");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("여기에 메모를 입력하세요 (생략 가능)");

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT);
        input.setLayoutParams(lp);
        builder.setView(input);

        builder.setPositiveButton("등록", (dialog, which) -> {
            String memo = input.getText().toString().trim();
            if (memo.isEmpty()) {
                memo = "기록된 메모 없음";
            }
            createAndSaveMarker(emotion, memo);
        });

        builder.setNegativeButton("취소", (dialog, which) -> {
            createAndSaveMarker(emotion, "기록된 메모 없음");
        });

        builder.show();
    }

    private void createAndSaveMarker(String emotion, String memo) {
        LatLng currentCenter = mMap.getCameraPosition().target;
        String markerTitle = getMarkerTitleByEmotion(emotion);
        String emoji = getEmojiByEmotion(emotion);

        mMap.addMarker(new MarkerOptions()
                .position(currentCenter)
                .title(markerTitle)
                .snippet("💬 " + memo)
                .icon(createPureTextIcon(emoji)));

        SharedPreferences sharedPreferences = getSharedPreferences("MoodMapsPrefs", MODE_PRIVATE);
        int currentCount = sharedPreferences.getInt("record_count", 0);
        sharedPreferences.edit().putInt("record_count", currentCount + 1).apply();

        saveMarkerToStorage(currentCenter.latitude, currentCenter.longitude, emotion, memo);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
        }
        LatLng seoul = new LatLng(37.5665, 126.9780);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(seoul, 14f));
        loadSavedMarkers();
        startLocationTracking();

        mMap.setOnInfoWindowClickListener(marker -> {
            String currentMemo = marker.getSnippet();
            if (currentMemo == null || currentMemo.isEmpty()) {
                currentMemo = "💬 기록된 메모가 없습니다.";
            }

            String rawMemo = currentMemo.replace("💬 ", "").trim();
            if (rawMemo.equals("기록된 메모 없음")) {
                rawMemo = "";
            }

            final String finalRawMemo = rawMemo;

            AlertDialog.Builder menuBuilder = new AlertDialog.Builder(this);
            menuBuilder.setTitle(marker.getTitle());
            menuBuilder.setMessage(currentMemo + "\n\n원하시는 작업을 선택하세요.");

            menuBuilder.setPositiveButton("삭제", (d, w) -> {
                deleteMarkerFromStorage(marker.getPosition().latitude, marker.getPosition().longitude);
                marker.remove();
            });

            menuBuilder.setNeutralButton("메모 등록/수정", (d, w) -> {
                showMemoEditDialog(marker, finalRawMemo);
            });

            menuBuilder.setNegativeButton("닫기", null);
            menuBuilder.show();
        });
    }

    private void showMemoEditDialog(Marker marker, String existingMemo) {
        AlertDialog.Builder editBuilder = new AlertDialog.Builder(this);
        editBuilder.setTitle("📝 메모 등록 및 수정");

        final EditText editInput = new EditText(this);
        editInput.setInputType(InputType.TYPE_CLASS_TEXT);
        editInput.setText(existingMemo);
        editInput.setSelection(editInput.getText().length());
        editInput.setHint("새로운 메모를 입력하세요.");

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT);
        editInput.setLayoutParams(lp);
        editBuilder.setView(editInput);

        editBuilder.setPositiveButton("저장", (dialog, which) -> {
            String newMemo = editInput.getText().toString().trim();
            if (newMemo.isEmpty()) {
                newMemo = "기록된 메모 없음";
            }

            marker.setSnippet("💬 " + newMemo);
            if (marker.isInfoWindowShown()) {
                marker.hideInfoWindow();
                marker.showInfoWindow();
            }

            updateMarkerMemoInStorage(marker.getPosition().latitude, marker.getPosition().longitude, newMemo);
        });

        editBuilder.setNegativeButton("취소", null);
        editBuilder.show();
    }

    private void updateMarkerMemoInStorage(double lat, double lng, String newMemo) {
        SharedPreferences sp = getSharedPreferences("MoodMapsPrefs", MODE_PRIVATE);
        String saved = sp.getString("saved_markers", "");
        if (saved.isEmpty()) return;

        String[] markers = saved.split("\\|");
        StringBuilder sb = new StringBuilder();

        for (String m : markers) {
            if (m.isEmpty()) continue;
            String[] p = m.split(",");
            if (Math.abs(Double.parseDouble(p[0]) - lat) < 0.0001 && Math.abs(Double.parseDouble(p[1]) - lng) < 0.0001) {
                String emotion = p[2];
                String day = p[3];
                if (sb.length() > 0) sb.append("|");
                sb.append(p[0]).append(",").append(p[1]).append(",").append(emotion).append(",").append(day).append(",").append(newMemo);
            } else {
                if (sb.length() > 0) sb.append("|");
                sb.append(m);
            }
        }
        sp.edit().putString("saved_markers", sb.toString()).apply();
    }

    public BitmapDescriptor createPureTextIcon(String text) {
        try {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(100f);
            paint.setColor(Color.BLACK);
            paint.setTextAlign(Paint.Align.CENTER);
            float width = paint.measureText(text);
            Bitmap bitmap = Bitmap.createBitmap((int) width + 20, 120, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.drawText(text, width / 2f + 10, 90f, paint);
            return BitmapDescriptorFactory.fromBitmap(bitmap);
        } catch (Exception e) { return BitmapDescriptorFactory.defaultMarker(); }
    }

    private String getEmojiByEmotion(String emotion) {
        switch (emotion) {
            case "Best": return "😆"; case "Happy": return "😊";
            case "Calm": return "😐"; case "Sad": return "😢";
            case "Angry": return "😡"; case "Anxious": return "😰";
            default: return "📍";
        }
    }

    private String getMarkerTitleByEmotion(String emotion) {
        switch (emotion) {
            case "Best": return "😆 최고야! 더할 나위 없다";
            case "Happy": return "😊 기분 좋은 순간";
            case "Calm": return "😐 마음이 평온한 상태";
            case "Sad": return "😢 위로가 필요해..";
            case "Angry": return "😡 킹받는 순간!";
            case "Anxious": return "😰 마음이 불안해";
            default: return "기록된 감정";
        }
    }

    private String getCurrentDayOfWeek() {
        Calendar c = Calendar.getInstance();
        String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        return days[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    private void saveMarkerToStorage(double lat, double lng, String emotion, String memo) {
        SharedPreferences sp = getSharedPreferences("MoodMapsPrefs", MODE_PRIVATE);
        String saved = sp.getString("saved_markers", "");
        String newData = lat + "," + lng + "," + emotion + "," + getCurrentDayOfWeek() + "," + memo;
        sp.edit().putString("saved_markers", saved.isEmpty() ? newData : saved + "|" + newData).apply();
    }

    private void deleteMarkerFromStorage(double lat, double lng) {
        SharedPreferences sp = getSharedPreferences("MoodMapsPrefs", MODE_PRIVATE);
        String[] markers = sp.getString("saved_markers", "").split("\\|");
        StringBuilder sb = new StringBuilder();
        for (String m : markers) {
            if (m.isEmpty()) continue;
            String[] p = m.split(",");
            if (Math.abs(Double.parseDouble(p[0]) - lat) > 0.0001 || Math.abs(Double.parseDouble(p[1]) - lng) > 0.0001) {
                if (sb.length() > 0) sb.append("|");
                sb.append(m);
            }
        }
        sp.edit().putString("saved_markers", sb.toString()).putInt("record_count", Math.max(0, sp.getInt("record_count", 0) - 1)).apply();
    }

    private void loadSavedMarkers() {
        SharedPreferences sp = getSharedPreferences("MoodMapsPrefs", MODE_PRIVATE);
        String saved = sp.getString("saved_markers", "");
        if (saved.isEmpty()) return;
        for (String m : saved.split("\\|")) {
            String[] p = m.split(",");
            if (p.length >= 3) {
                String emotion = p[2];
                String memo = (p.length >= 5) ? p[4] : "기록된 메모 없음";

                mMap.addMarker(new MarkerOptions()
                        .position(new LatLng(Double.parseDouble(p[0]), Double.parseDouble(p[1])))
                        .title(getMarkerTitleByEmotion(emotion))
                        .snippet("💬 " + memo)
                        .icon(createPureTextIcon(getEmojiByEmotion(emotion))));
            }
        }
    }

    // [수정 핵심] 비어있던 위치 리스너에 실시간 블랙리스트 거리 계산 및 푸시 알림 로직 주입
    private void initLocationListener() {
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location loc) {
                SharedPreferences sp = getSharedPreferences("MoodMapsPrefs", MODE_PRIVATE);
                String saved = sp.getString("saved_markers", "");
                if (saved.isEmpty()) return;

                // 내 현재 위치 객체 생성
                float[] distance = new float[1];

                for (String m : saved.split("\\|")) {
                    if (m.isEmpty()) continue;
                    String[] p = m.split(",");
                    if (p.length >= 3) {
                        String emotion = p[2];

                        // 부정적 감정인 'Angry(분노)' 또는 'Anxious(불안)' 마커만 블랙리스트 필터링
                        if (emotion.equals("Angry") || emotion.equals("Anxious")) {
                            double targetLat = Double.parseDouble(p[0]);
                            double targetLng = Double.parseDouble(p[1]);

                            // 현재 내 위치(loc)와 저장된 분노 마커 간의 거리를 미터(m) 단위로 측정
                            Location.distanceBetween(loc.getLatitude(), loc.getLongitude(), targetLat, targetLng, distance);

                            // 반경 50미터 이내로 근접했을 때
                            if (distance[0] < 50) {
                                String markerId = targetLat + "," + targetLng;
                                // 동일한 장소에서 연속으로 알림이 수만 번 발생하는 현상 방지
                                if (!lastNotifiedMarker.equals(markerId)) {
                                    lastNotifiedMarker = markerId;
                                    sendBlacklistNotification(emotion);
                                }
                                return; // 한 번 알림을 쐈으면 루프 탈출
                            }
                        }
                    }
                }
            }
            @Override public void onProviderEnabled(@NonNull String p) {}
            @Override public void onProviderDisabled(@NonNull String p) {}
        };
    }

    // [추가] 상단 바 시스템 알림을 빌드하고 전송하는 안드로이드 컴포넌트 로직
    private void sendBlacklistNotification(String emotion) {
        String message = emotion.equals("Angry") ? "주의! 과거에 대단히 분노했던 장소 인근입니다." : "주의! 과거에 불안감을 느꼈던 장소 인근입니다.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("⚠️ Mood Maps 경고")
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify((int) System.currentTimeMillis(), builder.build());
        }
    }

    private void startLocationTracking() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            // 5초마다 혹은 5미터 이동할 때마다 실시간 내 위치 갱신 감시
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 5, locationListener);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Alerts", NotificationManager.IMPORTANCE_HIGH);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private void requestAppPermissions() {
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
    }
}