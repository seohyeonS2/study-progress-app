# 개발 문서

**기술 스택**: Kotlin, Jetpack Compose, Glance(위젯), DataStore, WorkManager, OkHttp, Google Apps Script

## 폴더 구조

```
domain/        완료율, 진도, 정렬, 날짜 범위 계산 (순수 Kotlin 모듈)
app/
  data/        시트 통신, 캐시, 체크 대기열, 백그라운드 동기화
  ui/          Compose 화면과 테마
  widget/      홈 화면 위젯
apps-script/   시트를 JSON으로 읽고 쓰는 Code.gs, 설정 안내, 예시 CSV
docs/design/   확정 디자인 목업
```

- 계산 규칙은 모두 `domain`에 둡니다. 안드로이드에 의존하지 않아 기기 없이 테스트할 수 있습니다.
- `ui`와 `widget`은 `data`의 `StudyRepository`만 사용합니다. 앱과 위젯의 체크가 같은 대기열을 지나므로 오프라인 처리도 한 곳에 있습니다.
- 시트는 저장소로만 씁니다. `Code.gs`에는 진도나 완료율 계산을 넣지 않습니다.

## 빌드와 테스트

JDK 21과 Android SDK가 필요합니다.

```sh
./gradlew test assembleDebug       # 테스트와 디버그 APK
./gradlew recordRoborazziDebug     # 화면 이미지를 app/build/screens에 저장
```

디버그 APK와 릴리스 APK는 서명이 달라 서로 덮어 설치할 수 없습니다. 바꿔 설치하려면 기존 앱을 먼저 지워야 합니다.

## 릴리스

1. 변경을 `main`에 머지하고 CI 통과를 확인합니다.
2. 이전보다 큰 버전으로 태그를 푸시합니다. 앱 버전은 태그에서 계산됩니다.

   ```sh
   git switch main && git pull
   git tag v1.2.3 && git push origin v1.2.3
   ```

3. GitHub Actions가 서명된 APK를 Releases에 올립니다.

포크에서 릴리스하려면 저장소 시크릿 4개를 등록해야 합니다: `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`.

## Apps Script 업데이트

`Code.gs`를 고친 뒤에는 기존 배포를 새 버전으로 바꿔야 반영됩니다. 새 배포를 만들면 주소가 달라집니다. 편집기에서 하는 방법은 [코드를 고쳤을 때](../apps-script/SETUP.md#코드를-고쳤을-때)에 있습니다.

명령어로 올리려면 [clasp를 한 번 준비](../apps-script/SETUP.md#명령어로-배포하기-clasp)한 뒤 `apps-script` 폴더에서 실행합니다.

```sh
clasp push
clasp deploy -i <deploymentId>
```

`-i`로 쓰고 있는 배포를 지정해야 주소가 유지됩니다. `.clasp.json`과 `~/.clasprc.json`은 커밋하지 마세요.

## 라이선스

코드는 [MIT](../LICENSE) (© 2026 seohyeonS2), Pretendard 글꼴은 [SIL Open Font License 1.1](../licenses/Pretendard-OFL.txt)을 따릅니다.
