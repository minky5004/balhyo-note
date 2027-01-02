# 노트 발효 (note-balhyo)

![CI](https://github.com/minky5004/note-balhyo/actions/workflows/ci.yml/badge.svg)

> 주제마다 노트를 한 권씩 만들어 생각을 적어 두면, 정한 날에 그 노트를 다시 꺼내 주는 윈도우용 노트 프로그램

**개발 중** — 2026년 12월 시작 · 지금은 윈도우 설치 파일, 주소창 없는 창과 작업 표시줄 아이콘, 새 노트를 만들어 책장에 꽂고 고치는 데까지 · 메모 쓰기와 노트 꺼내기는 아직 없음

적어 둔 생각은 다시 펼쳐 보지 않으면 잊힌다. 노트 발효는 적는 것보다 다시 꺼내 보는 쪽을 맡는다. 서버와 로그인 없이
내 컴퓨터 안에서만 돌고, 노트도 내 컴퓨터의 파일로 남는다.

![왼쪽에 오늘 날짜와 새 노트 버튼, 오른쪽 선반에 색과 글씨체가 저마다 다른 노트 여덟 권이 꽂힌 책장](docs/screenshots/home.png)

## 기술 스택

| 구분 | 기술 |
|---|---|
| Language | Java 25 · TypeScript 7 |
| Framework | Spring Boot 4.2 · Spring Data JPA · QueryDSL 7.9(OpenFeign 배포판) |
| Database | H2 파일 저장 — 따로 설치할 DB 없음 · 스키마는 Flyway, Hibernate 는 `validate` 만 |
| 화면 | React 19 · Vite 8 — 빌드 결과를 서버 jar 안에 함께 포장 |
| Test | JUnit 6 · Vitest 5 — 껐다 켠 뒤 · 강제 종료 뒤에도 남는 데이터 · 내 컴퓨터 전용 접속 주소까지 |
| 설치 파일 | jpackage · WiX 5 — Java 까지 함께 포장 · 사용자별 설치 |
| CI | GitHub Actions · 우분투와 윈도우 둘 다 — 윈도우에서는 설치 · 실행 · 제거까지 |

## 실행

전제 JDK 25 · Node 는 첫 빌드 때 자동 설치

```bash
git clone https://github.com/minky5004/note-balhyo.git && cd note-balhyo
./gradlew bootJar
java -jar build/libs/note-balhyo-0.0.1-SNAPSHOT.jar   # → http://localhost:8080
```

`127.0.0.1` 로만 여는 서버 — 같은 공유기의 다른 기기에서는 접속 불가 · 브라우저로 연 다른 웹사이트의 요청은 403 · 데이터 위치는 사용자 폴더의 `.note-balhyo-dev`

왼쪽 아래의 `하루 뒤` · `7일 뒤` 는 며칠 뒤 화면을 미리 보는 개발용 버튼 — 설치한 프로그램에는 없음

윈도우 설치 파일을 만드는 통로 · 전제 .NET SDK

```bash
dotnet tool install --global wix --version 5.0.2
wix extension add --global WixToolset.Util.wixext/5.0.2
./gradlew packageInstaller   # → build/installer/노트 발효-0.0.1.exe
```

설치한 프로그램의 데이터와 로그 위치는 `.note-balhyo` — 프로그램 제거 뒤에도 남는 노트 · 끄는 자리는 작업 표시줄 아이콘의 `완전히 끄기` · 주소는 `127.0.0.1:47821`, 사용 중이면 비어 있는 다른 포트

## 구조

```
note-balhyo/
├── .github/
│   ├── workflows/ci.yml       우분투 · 윈도우에서 서버 테스트 · jar 빌드 · 화면 테스트
│   └── scripts/               윈도우 러너의 설치 · 실행 · 제거 확인
├── build.gradle               화면 빌드 결과를 jar 에 넣는 작업 · 설치 파일 작업 포함
├── frontend/                  React 화면
├── packaging/                 아이콘 · 한국어 설치 문구
└── src/main/
    ├── java/.../notebalhyo/
    │   ├── common/            서버 상태 확인 주소(/api/status) · 다른 웹사이트의 요청 거절 · 오늘 날짜와 개발용 날짜 넘기기
    │   ├── notebook/          노트 만들기 · 고치기 · 책장 목록
    │   └── window/            주소창 없는 Edge 창 · 작업 표시줄 아이콘 · 중복 실행 방지
    └── resources/             접속 범위 · 저장 위치 · DB 설정 · 테이블(db/migration)
```
