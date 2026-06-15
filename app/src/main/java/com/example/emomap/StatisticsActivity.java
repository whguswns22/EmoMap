package com.example.emomap;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class StatisticsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        TextView tvRecordCount = findViewById(R.id.tvRecordCount);

        SharedPreferences sharedPreferences = getSharedPreferences("MoodMapsPrefs", MODE_PRIVATE);
        int totalCount = sharedPreferences.getInt("record_count", 0);
        tvRecordCount.setText("이번 주 기록: " + totalCount + "회");

        // 감정 트렌드 변수
        int countBest = 0;
        int countHappy = 0;
        int countCalm = 0;
        int countSad = 0;
        int countAngry = 0;
        int countAnxious = 0;

        // [진짜 요일별 데이터] 카운팅용 변수 초기화
        int countMon = 0;
        int countTue = 0;
        int countWed = 0;
        int countThu = 0;
        int countFri = 0;
        int countSat = 0;
        int countSun = 0;

        String savedMarkers = sharedPreferences.getString("saved_markers", "");

        if (!savedMarkers.isEmpty()) {
            String[] markerArray = savedMarkers.split("\\|");
            for (String markerStr : markerArray) {
                String[] parts = markerStr.split(",");

                // 1. 감정 카운팅 파싱
                if (parts.length >= 3) {
                    String emotion = parts[2];
                    switch (emotion) {
                        case "Best": countBest++; break;
                        case "Happy": countHappy++; break;
                        case "Calm": countCalm++; break;
                        case "Sad": countSad++; break;
                        case "Angry": countAngry++; break;
                        case "Anxious": countAnxious++; break;
                    }
                }

                // 2. [핵심 변경] 저장된 진짜 요일 텍스트(4번째 인자) 파싱 연산
                if (parts.length >= 4) {
                    String day = parts[3];
                    switch (day) {
                        case "Mon": countMon++; break;
                        case "Tue": countTue++; break;
                        case "Wed": countWed++; break;
                        case "Thu": countThu++; break;
                        case "Fri": countFri++; break;
                        case "Sat": countSat++; break;
                        case "Sun": countSun++; break;
                    }
                }
            }
        }

        int totalParsed = countBest + countHappy + countCalm + countSad + countAngry + countAnxious;

        // 감정 트렌드 텍스트 뷰 매핑
        ((TextView) findViewById(R.id.tvCountBest)).setText(countBest + "회");
        ((TextView) findViewById(R.id.tvCountHappy)).setText(countHappy + "회");
        ((TextView) findViewById(R.id.tvCountCalm)).setText(countCalm + "회");
        ((TextView) findViewById(R.id.tvCountSad)).setText(countSad + "회");
        ((TextView) findViewById(R.id.tvCountAngry)).setText(countAngry + "회");
        ((TextView) findViewById(R.id.tvCountAnxious)).setText(countAnxious + "회");

        // 감정 비율 게이지 바 드로잉
        if (totalParsed > 0) {
            updateBarWeight(findViewById(R.id.viewBarBest), (countBest * 100) / totalParsed);
            updateBarWeight(findViewById(R.id.viewBarHappy), (countHappy * 100) / totalParsed);
            updateBarWeight(findViewById(R.id.viewBarCalm), (countCalm * 100) / totalParsed);
            updateBarWeight(findViewById(R.id.viewBarSad), (countSad * 100) / totalParsed);
            updateBarWeight(findViewById(R.id.viewBarAngry), (countAngry * 100) / totalParsed);
            updateBarWeight(findViewById(R.id.viewBarAnxious), (countAnxious * 100) / totalParsed);
        }

        // [핵심 변경] 진짜 요일 데이터 기반 수직 막대 그래프 스케일링 레이아웃 갱신
        int maxDailyCount = Math.max(countMon, Math.max(countTue, Math.max(countWed, Math.max(countThu, Math.max(countFri, Math.max(countSat, countSun))))));

        if (maxDailyCount > 0) {
            updateBarWeight(findViewById(R.id.viewBarMon), (countMon * 100) / maxDailyCount);
            updateBarWeight(findViewById(R.id.viewBarTue), (countTue * 100) / maxDailyCount);
            updateBarWeight(findViewById(R.id.viewBarWed), (countWed * 100) / maxDailyCount);
            updateBarWeight(findViewById(R.id.viewBarThu), (countThu * 100) / maxDailyCount);
            updateBarWeight(findViewById(R.id.viewBarFri), (countFri * 100) / maxDailyCount);
            updateBarWeight(findViewById(R.id.viewBarSat), (countSat * 100) / maxDailyCount);
            updateBarWeight(findViewById(R.id.viewBarSun), (countSun * 100) / maxDailyCount);
        } else {
            updateBarWeight(findViewById(R.id.viewBarMon), 0);
            updateBarWeight(findViewById(R.id.viewBarTue), 0);
            updateBarWeight(findViewById(R.id.viewBarWed), 0);
            updateBarWeight(findViewById(R.id.viewBarThu), 0);
            updateBarWeight(findViewById(R.id.viewBarFri), 0);
            updateBarWeight(findViewById(R.id.viewBarSat), 0);
            updateBarWeight(findViewById(R.id.viewBarSun), 0);
        }

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setSelectedItemId(R.id.nav_stats);

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_map) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
                return true;
            } else if (id == R.id.nav_record) {
                Intent intent = new Intent(this, SubActivity.class);
                startActivity(intent);
                finish();
                return true;
            }
            return true;
        });
    }

    private void updateBarWeight(View view, int weight) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.weight = weight;
        view.setLayoutParams(params);
    }
}