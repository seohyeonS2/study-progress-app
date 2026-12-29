# study-progress-app

과목별 오늘 할 일 체크와 문제집 진도를 관리하는 안드로이드 앱.

- 학생: 할 일 체크, 주/월 진도, 문제집, 홈 화면 위젯
- 보호자: 같은 화면을 읽기 전용으로 확인
- 데이터: Google Sheets + Apps Script 웹 앱 ([설정 방법](apps-script/SETUP.md))
- 확정 디자인: [docs/design/mockup-v19.html](docs/design/mockup-v19.html)

## 폴더 구조

```
domain/        순수 Kotlin 모듈. 완료 수, 클로버 채움, 진도, 정렬, 주/월 범위, 문구 선택
app/
  data/        시트 통신, DataStore 캐시, 체크 대기열, 백그라운드 동기화
  ui/          Compose 화면과 테마
  widget/      Glance 홈 화면 위젯
apps-script/   시트를 JSON으로 읽고 쓰는 Code.gs, 설정 안내, 예시 CSV
```

- 계산 규칙은 모두 `domain`에 둔다. 안드로이드에 의존하지 않는 별도 모듈이라 화면 코드가 섞일 수 없고, 기기 없이 테스트된다.
- `ui`와 `widget`은 `data`의 `StudyRepository` 하나만 바라본다. 앱과 위젯의 체크가 같은 대기열을 지나므로 오프라인 처리도 한 곳에만 있다.
- 시트는 저장소일 뿐이다. `Code.gs`에는 계산 로직을 넣지 않는다.

## 빌드

JDK 21과 Android SDK 필요.

```
./gradlew test assembleDebug        # 테스트와 APK
./gradlew recordRoborazziDebug      # app/build/screens 에 화면 이미지 저장 (목업 비교용)
```

## 설치

1. GitHub의 Actions 탭에서 가장 최근 성공한 Android 실행을 열고 `study-progress-debug-apk`를 내려받아 압축을 푼다.
2. `app-debug.apk`를 휴대폰으로 옮겨 연다. 처음에는 "출처를 알 수 없는 앱" 설치 허용이 필요하다.
3. 역할을 고르고 Apps Script 웹 앱 주소를 입력한다.

CI는 실행마다 다른 디버그 키로 서명하므로, 그대로 두면 새 APK를 설치할 때 기존 앱을 먼저 지워야 한다.
덮어 설치하려면 디버그 키를 한 번 만들어 저장소 시크릿 `DEBUG_KEYSTORE_BASE64`에 base64로 등록한다.

```
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -validity 10000 -dname "CN=Android Debug"
```

## 라이선스

Pretendard 글꼴은 SIL Open Font License 1.1을 따른다 ([전문](licenses/Pretendard-OFL.txt)).
