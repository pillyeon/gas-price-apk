# 일산 기름값 (Android APK)

고양시 일산서구·일산동구 주유소의 **휘발유·경유·LPG 가격**을 한 화면에서 비교하는 안드로이드 앱입니다.
Pickle의 `일산역 인근 기름값` 미니앱을 휴대폰에 따로 설치할 수 있게 만든 독립 실행 버전입니다.

<img src="docs/icon-512.png" width="120" alt="일산 기름값 앱 아이콘" />

## 바로 내려받기

- 최신 APK: <https://github.com/pillyeon/gas-price-apk/releases/latest/download/gas-price-v1.1.0.apk>
- v1.1.0 릴리스 페이지: <https://github.com/pillyeon/gas-price-apk/releases/tag/v1.1.0>
- (이전 버전) v1.0.0: <https://github.com/pillyeon/gas-price-apk/releases/tag/v1.0.0>

## 휴대폰에 설치하기

1. 휴대폰(안드로이드 7.0 이상)에서 위 APK 링크를 눌러 `gas-price-v1.1.0.apk` 파일을 내려받습니다.
2. 내려받은 파일을 열면 "출처를 알 수 없는 앱 설치" 안내가 나옵니다.
   - **설정 → 보안 → 출처를 알 수 없는 앱 설치**(또는 앱별 설치 권한)에서 Chrome(또는 파일 앱)의 설치 허용을 켜 주세요.
3. **설치**를 누르면 끝입니다. 홈 화면이나 앱 목록에 **일산 기름값** 아이콘이 생깁니다.
4. v1.0.0이 이미 설치돼 있다면 같은 서명 키로 서명된 v1.1.0을 그대로 덮어쓰기 업데이트할 수 있습니다.
5. "Play 프로텍트" 경고가 뜨면 **무시하고 설치**를 선택하면 됩니다(서명이 디버그 키로 되어 있어서 나오는 안내입니다).

## 주요 기능

- **실시간 새로고침 (v1.1.0 신규)**: 헤더의 **⚙️ API 키**에서 오피넷 무료 오픈API 인증키를 한 번 저장하면, **🔄 새로고침**을 누를 때마다 오피넷 OpenAPI(`aroundAll.do`, `avgSidoPrice.do`, `avgSigunPrice.do`, `avgAllPrice.do`)를 호출해 **지금 기준 위치의 반경 5km** 안 주유소 가격을 실시간으로 다시 불러옵니다.
  - 기준 위치가 `일산역`이면 일산역 좌표(KATEC 변환) 기준, `📍 현위치`면 현재 GPS 좌표(KATEC 변환) 기준으로 조회합니다.
  - 불러온 결과는 앱 안(`localStorage`)에 저장돼 다음에 앱을 열 때 마지막 실시간 가격으로 바로 시작합니다.
  - 키가 없거나 아직 불러오지 않았으면 앱에 내장된 스냅샷(2026-12-27 오후 1:55 오피넷 직접 조회)을 그대로 보여 줍니다.
  - 키는 이 기기의 앱 저장소(`localStorage` `opinet.apiKey.v1`)에만 보관되고 오피넷 호출에만 씁니다. **삭제(내장 데이터 사용)** 를 누르면 키와 캐시를 지우고 내장 스냅샷으로 돌아갑니다.
  - 오류가 나면 배너와 설정 모달에 서버 응답 요약 한 줄을 보여 주며(키 값은 `***`로 가림), 기존에 보던 가격을 그대로 유지합니다.
- **가격 한눈에**: 내장 스냅샷 기준 — 휘발유 19곳(상위 10곳 표시) · 경유 63곳(상위 10곳 표시) · LPG 9곳. 실시간 조회 후에는 반경 5km 안의 모든 회사 주유소를 회사 필터로 골라 볼 수 있습니다.
- **회사 필터**: 휘발유·경유(전체 회사·현대오일뱅크·SK·알뜰주유소·GS칼텍스·NH-OIL·S-OIL), LPG(전체 회사·SK·현대오일뱅크·자가상표·E1).
- **정렬**: 가격순 · 거리순.
- **거리 기준**: `일산역` / `📍 현위치` — 현위치를 누르면 안드로이드 위치 권한을 한 번 묻고, 허용하면 지금 있는 자리에서 가까운 순서로 바꿔 보여 줍니다. 거부해도 일산역 기준으로 그대로 쓸 수 있습니다.
- **기름값 추이 차트**: 1년 · 반년 · 한 달 · 1주일. 실선은 일산서구·일산동구 평균, 점선은 오피넷 공시 평균(휘발유·경유 고양시, LPG 경기도)입니다. 실시간 조회 후에는 오늘 실측 평균이 차트의 마지막 값에 반영됩니다.
- **네이버지도 연결**: 주유소 이름 옆 **[N]** 버튼을 누르면 기본 브라우저에서 네이버지도 검색 결과가 열립니다.
- **선택 기억**: 회사 필터·정렬·기간 선택은 앱을 껐다 켜도 그대로 남습니다.
- **오프라인 화면**: 화면과 기본 가격 데이터는 모두 앱 안에 들어 있어 인터넷 없이도 열립니다.

## 데이터와 업데이트

- 내장 스냅샷 가격은 한국석유공사 [오피넷](https://www.opinet.co.kr)에서 2026. 12. 27. 오후 1:55에 직접 조회한 값입니다. 공식 평균판매가격(점선)은 오피넷 공시 기준일 2026-12-26 기준입니다.
- 실시간 가격은 오피넷 OpenAPI 응답의 `PRICE`·`OS_NM`·`POLL_DIV_CD`·`DISTANCE`·`GIS_X_COOR`·`GIS_Y_COOR`(KATEC)를 앱 안에서 위경도로 변환해 표시합니다. `aroundAll.do` 응답에는 도로명 주소가 없어서, 내장 스냅샷과 상호가 매칭되는 주유소는 기존 주소·이전 기록(12/25·12/18)을 유지하고, 새로운 주유소는 **브랜드명 + 거리**로 표시합니다.
- 기준 위치 ↔ 오피넷 좌표(KATEC/TM128, Bessel 1841) 변환은 앱 안의 순수 JS 함수로 계산합니다(7-parameter Helmert + Transverse Mercator).
- 인증키 발급: <https://www.opinet.co.kr/user/custapi/openApiIntro.do> (오피넷 회원가입 후 무료 오픈API 인증키 발급). 오피넷 무료 API는 하루 호출 한도가 있습니다.
- 시간대와 할인에 따라 실제 결제 가격은 다를 수 있습니다.

## 권한

| 권한 | 쓰는 곳 |
| --- | --- |
| `ACCESS_FINE_LOCATION` · `ACCESS_COARSE_LOCATION` | `📍 현위치`를 눌렀을 때만 요청합니다. 거부해도 일산역 기준으로 모든 기능을 쓸 수 있습니다. |
| `INTERNET` | `🔄 새로고침` 때 오피넷 OpenAPI 호출(허용 주소 `https://www.opinet.co.kr/api/`만), 네이버지도 [N]·인증키 발급 페이지 같은 외부 링크를 기본 브라우저로 넘기는 데 씁니다. |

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
| 버전 | 1.1.0 (versionCode 2) |
| 최소 Android | 7.0 (API 24) |
| 대상 Android | 15 (API 35) |
| 빌드 도구 | AGP 8.7.3 · Gradle 8.9 · JDK 17 · compileSdk 35 |

## 프로젝트 구조

```
app/src/main/
  AndroidManifest.xml
  java/com/pillyeon/gasprice/MainActivity.java   # WebView + 위치 권한·외부 링크 처리 + 오피넷 전용 네이티브 HTTPS 브리지(AndroidGas)
  assets/index.html                              # 독립 실행용 화면 (외부 스크립트 없음 · 실시간 새로고침 시에만 오피넷 OpenAPI 호출)
  res/mipmap-*/ic_launcher.png (+ ic_launcher_foreground.png)  # 숯색·금색 주유기 아이콘
tools/make_icons.py                              # 런처 아이콘 생성 스크립트 (Pillow)
docs/icon-512.png                                # 앱 아이콘 미리보기
```

## 변경 이력

- **v1.1.0** (versionCode 2) — 오피넷 무료 오픈API 인증키 직접 연동: `⚙️ API 키` 설정 모달, `🔄 새로고침` 실시간 가격 조회(일산역/현위치 반경 5km), 결과 캐시, 오류 진단(키 `***` 마스킹), KATEC↔WGS84 변환.
- **v1.0.0** (versionCode 1) — 첫 배포: 내장 스냅샷, 회사 필터, 정렬, 일산역/현위치 거리 기준, 추이 차트, 네이버지도 연결.
