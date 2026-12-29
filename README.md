# 오늘한잎

과목별 오늘 할 일 체크와 문제집 진도를 관리하는 안드로이드 앱.

- 학생: 할 일 체크, 주/월 진도와 밀린 할 일, 문제집, 홈 화면 위젯
- 보호자: 같은 화면을 읽기 전용으로 확인
- 데이터: Google Sheets + Apps Script 웹 앱 ([설정 방법](apps-script/SETUP.md))
- 확정 디자인: [docs/design/mockup-v24.html](docs/design/mockup-v24.html)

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

1. 휴대폰에서 GitHub에 로그인하고(비공개 저장소) Releases의 가장 최근 버전을 열고 `오늘한잎-v….apk`를 내려받아 연다. 처음에는 "출처를 알 수 없는 앱" 설치 허용이 필요하다.
2. 역할을 고르고 Apps Script 웹 앱 주소를 입력한다.

새 버전은 그대로 덮어 설치하면 된다. 디버그 APK를 쓰던 휴대폰은 서명이 달라 한 번 지우고 설치해야 한다.

## 새 버전 내기

1. 변경을 `main`에 머지하고 CI 통과를 확인한다.
2. `git switch main && git pull && git tag v1.0.2 && git push origin v1.0.2` (번호는 항상 이전보다 크게)
3. 몇 분 뒤 Releases에 서명된 APK가 올라오면 휴대폰에서 받아 덮어 설치한다.

## 라이선스

Pretendard 글꼴은 SIL Open Font License 1.1을 따른다 ([전문](licenses/Pretendard-OFL.txt)).
