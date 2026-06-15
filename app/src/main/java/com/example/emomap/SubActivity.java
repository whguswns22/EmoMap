package com.example.emomap; // 본인의 패키지명에 맞게 수정하세요.

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class SubActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sub);

        // 6가지 감정 버튼 컴포넌트 연결 및 클릭 이벤트 바인딩
        Button btnBest = findViewById(R.id.btnBest);
        Button btnHappy = findViewById(R.id.btnHappy);
        Button btnCalm = findViewById(R.id.btnCalm);
        Button btnSad = findViewById(R.id.btnSad);
        Button btnAngry = findViewById(R.id.btnAngry);
        Button btnAnxious = findViewById(R.id.btnAnxious);

        btnBest.setOnClickListener(v -> sendEmotionBack("Best", "최고의 순간을 기록합니다!"));
        btnHappy.setOnClickListener(v -> sendEmotionBack("Happy", "기쁜 감정을 기록합니다."));
        btnCalm.setOnClickListener(v -> sendEmotionBack("Calm", "평온한 감정을 기록합니다."));
        btnSad.setOnClickListener(v -> sendEmotionBack("Sad", "슬픈 감정을 기록합니다."));
        btnAngry.setOnClickListener(v -> sendEmotionBack("Angry", "분노의 순간을 기록합니다."));
        btnAnxious.setOnClickListener(v -> sendEmotionBack("Anxious", "불안한 감정을 기록합니다."));

        // 하단 탭 바(Bottom Navigation) 설정
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setSelectedItemId(R.id.nav_record); // 현재 선택 상태를 '기록'으로 표시
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_map) {
                finish(); // 지도로 복귀 (현재 감정 화면 종료)
                return true;
            } else if (id == R.id.nav_stats) {
                // 통계 화면으로 이동하면서 감정 화면 종료
                Intent intent = new Intent(this, StatisticsActivity.class);
                startActivity(intent);
                finish();
                return true;
            }
            return true;
        });
    }

    // 감정 데이터를 인텐트에 담아 메인 화면으로 전달하고 화면을 닫는 공통 메서드
    private void sendEmotionBack(String emotion, String message) {
        Toast.makeText(SubActivity.this, message, Toast.LENGTH_SHORT).show();

        Intent returnIntent = new Intent();
        returnIntent.putExtra("selected_emotion", emotion); // "selected_emotion" 키값으로 전달
        setResult(RESULT_OK, returnIntent);
        finish();
    }
}