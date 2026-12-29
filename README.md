# 오늘한잎

학생은 과목별로 오늘 할 일을 체크하고, 보호자는 진도를 함께 확인하는 안드로이드 앱입니다.

<p>
  <img src="docs/screenshots/day.png" width="24%" alt="일: 오늘 할 일">
  <img src="docs/screenshots/week.png" width="24%" alt="주: 과목별 완료율">
  <img src="docs/screenshots/month.png" width="24%" alt="월: 달력">
  <img src="docs/screenshots/books.png" width="24%" alt="문제집별 진도">
</p>

**학생**

- 국어, 수학, 영어, 과학의 오늘 할 일을 보고 체크합니다. 홈 화면 위젯에서도 할 수 있습니다.
- 주·월 완료율과 밀린 할 일, 문제집마다 어디까지 풀었는지 확인합니다.
- 인터넷이 끊겨도 체크할 수 있고, 다시 연결되면 저장됩니다.

**보호자**

- 자기 휴대폰에서 학생과 같은 화면을 봅니다. 체크는 바꿀 수 없습니다.

할 일과 문제집은 구글 시트에 적습니다. 학생과 보호자 누구든 시트를 편집해 계획을 세울 수 있습니다.

## 시작하기

Android 8.0 이상 휴대폰과 구글 계정이 필요합니다. 2번과 3번은 PC에서 한 번만 하면 됩니다.

1. **앱 설치**: 휴대폰에서 [최신 릴리스](https://github.com/seohyeonS2/study-progress-app/releases/latest)의 APK를 내려받아 엽니다. 처음에는 "출처를 알 수 없는 앱" 설치를 허용해야 합니다.
2. **시트 만들기**: 빈 구글 시트를 만들고 [예시 CSV 3개](apps-script/sample)를 가져옵니다. ([자세히](apps-script/SETUP.md#1-시트-만들기))
3. **웹 앱 배포**: 시트의 **확장 프로그램 > Apps Script**에 [Code.gs](apps-script/Code.gs) 내용을 [붙여 넣고](apps-script/SETUP.md#3-코드-붙여-넣기), [웹 앱으로 배포](apps-script/SETUP.md#4-웹-앱으로-배포하기)합니다. 앱이 시트를 읽고 쓰는 데 필요합니다.
4. **앱 연결**: 앱에서 학생 또는 보호자를 고르고, 배포 후 나온 `/exec`로 끝나는 주소를 입력합니다. 두 사람 모두 같은 주소를 씁니다.

> [!WARNING]
> 이 주소를 아는 사람은 누구나 할 일을 보고 체크를 바꿀 수 있습니다. 주소를 공개하지 말고, 시트에 이름이나 학교 같은 개인정보를 적지 마세요.

## 시트에 적는 것

| 탭 | 내용 |
|---|---|
| `tasks` | 날짜별 할 일: 과목, 문제집, 범위 |
| `books` | 문제집 목록: 제목, 과목, 전체 분량 |
| `quotes` | 할 일을 모두 끝냈을 때 나오는 문구 |

열마다 적는 방법은 [시트에 적는 법](apps-script/SETUP.md#2-시트에-적는-법)에 있습니다.

## 라이선스

[MIT](LICENSE) © 2026 seohyeonS2. 앱에 포함된 Pretendard 글꼴은 [SIL Open Font License 1.1](licenses/Pretendard-OFL.txt)을 따릅니다.

[개발 문서](docs/DEVELOPMENT.md)
