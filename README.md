# SA 체크

폰이 5G SA(단독 모드)로 연결됐는지 확인하는 안드로이드 앱 (Android 12 이상, Kotlin)

## 판별 방식
- 데이터 망이 NR → SA
- LTE이고 5G 표시가 감지됨 → NSA (추정)
- 그 외 LTE → LTE
- 3G → 3G (통계에서 제외)

## 빌드
Android Studio에서 이 폴더를 열고 Run

## 권한
- READ_PHONE_STATE: 망 종류와 SIM 정보 확인
- ACCESS_NETWORK_STATE: Wi-Fi 사용 여부 확인

## 참고
시간 집계는 앱이 켜져 있는 동안만 됩니다.
