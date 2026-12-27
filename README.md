# 일산 기름값 (Android APK)

고양시 일산서구·일산동구 주유소의 **휘발유·경유·LPG 가격**을 한 화면에서 비교하는 안드로이드 앱입니다.
Pickle의 `일산역 인근 기름값` 미니앱을 휴대폰에 따로 설치할 수 있게 만든 독립 실행 버전입니다.

<img src="docs/icon-512.png" width="120" alt="일산 기름값 앱 아이콘" />

## 바로 내려받기

- 최신 APK: <https://github.com/pillyeon/gas-price-apk/releases/latest/download/gas-price-v1.0.0.apk>
- v1.0.0 릴리스 페이지: <https://github.com/pillyeon/gas-price-apk/releases/tag/v1.0.0>

## 휴대폰에 설치하기

1. 휴대폰(안드로이드 7.0 이상)에서 위 APK 링크를 눌러 `gas-price-v1.0.0.apk` 파일을 내려받습니다.
2. 내려받은 파일을 열면 "출처를 알 수 없는 앱 설치" 안내가 나옵니다.
   - **설정 → 보안 → 출처를 알 수 없는 앱 설치**(또는 앱별 설치 권한)에서 Chrome(또는 파일 앱)의 설치 허용을 켜 주세요.
3. **설치**를 누르면 끝입니다. 홈 화면이나 앱 목록에 **일산 기름값** 아이콘이 생깁니다.
4. "Play 프로텍트" 경고가 뜨면 **무시하고 설치**를 선택하면 됩니다(서명이 디버그 키로 되어 있어서 나오는 안내입니다).

## 주요 기능

- **가격 한눈에**: 2026-12-27 오후 1:55 오피넷 직접 조회 기준 — 휘발유 10곳(일산 최저가 순) · 경유 63곳 · LPG 9곳.
- **회사 필터**: 휘발유·경유(현대오일뱅크·SK·알뜰주유소·GS칼텍스·NH-OIL·S-OIL), LPG(SK·현대오일뱅크·자가상표·E1).
- **정렬**: 가격순 · 거리순.
- **거리 기준**: `일산역` / `📍 현위치` — 현위치를 누르면 안드로이드 위치 권한을 한 번 묻고, 허용하면 지금 있는 자리에서 가까운 순서로 바꿔 보여 줍니다. 거부해도 일산역 기준으로 그대로 쓸 수 있습니다.
- **기름값 추이 차트**: 1년 · 반년 · 한 달 · 1주일. 실선은 일산서구·일산동구 평균, 점선은 오피넷 공시 평균(휘발유·경유 고양시, LPG 경기도)입니다.
- **네이버지도 연결**: 주유소 이름 옆 **[N]** 버튼을 누르면 기본 브라우저에서 네이버지도 검색 결과가 열립니다.
- **선택 기억**: 회사 필터·정렬·기간 선택은 앱을 껐다 켜도 그대로 남습니다.
- **오프라인 화면**: 화면과 가격 데이터는 모두 앱 안에 들어 있어 인터넷 없이도 열립니다.

## 데이터와 업데이트

- 가격은 한국석유공사 [오피넷](https://www.opinet.co.kr)에서 2026. 12. 27. 오후 1:55에 직접 조회한 값입니다. 공식 평균판매가격(점선)은 오피넷 공시 기준일 2026-12-26 기준입니다.
- 주유소 좌표는 오피넷 지도 좌표를 위경도로 변환한 값이고, 거리는 일산역 또는 현위치에서의 직선거리(하버사인)입니다.
- 이 APK는 조회 시점의 가격을 안에 품은 스냅샷입니다. 최신 가격을 반영하려면 `app/src/main/assets/index.html`을 새 데이터로 바꿔 다시 빌드해 다음 버전을 올리면 됩니다.
- 시간대와 할인에 따라 실제 결제 가격은 다를 수 있습니다.

## 권한

| 권한 | 쓰는 곳 |
| --- | --- |
| `ACCESS_FINE_LOCATION` · `ACCESS_COARSE_LOCATION` | `📍 현위치`를 눌렀을 때만 요청합니다. 거부해도 일산역 기준으로 모든 기능을 쓸 수 있습니다. |
| `INTERNET` | 네이버지도 [N] 같은 외부 링크를 기본 브라우저로 넘기는 데 씁니다. 앱 화면 자체는 오프라인입니다. |

## 직접 빌드하기

외부 라이브러리 없이 안드로이드 기본 `Activity` + `WebView`만 씁니다.

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk   # platforms;android-35, build-tools;35.0.0 필요
gradle :app:assembleDebug
# 결과: app/build/outputs/apk/debug/app-debug.apk
```

| 항목 | 값 |
| --- | --- |
| 애플리케이션 ID | `com.pillyeon.gasprice` |
| 버전 | 1.0.0 (versionCode 1) |
| 최소 Android | 7.0 (API 24) |
| 대상 Android | 15 (API 35) |
| 빌드 도구 | AGP 8.7.3 · Gradle 8.9 · JDK 17 · compileSdk 35 |

## 프로젝트 구조

```
app/src/main/
  AndroidManifest.xml
  java/com/pillyeon/gasprice/MainActivity.java   # WebView 한 장 + 위치 권한·외부 링크 처리
  assets/index.html                              # 독립 실행용 화면 (외부 스크립트·네트워크 호출 없음)
  res/mipmap-*/ic_launcher.png (+ ic_launcher_foreground.png)  # 숯색·금색 주유기 아이콘
tools/make_icons.py                              # 런처 아이콘 생성 스크립트 (Pillow)
docs/icon-512.png                                # 앱 아이콘 미리보기
```
