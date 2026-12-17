# church-ERP — 교회 ERP (확장 모듈 `chm`)

church ERP 플랫폼(Spring Boot 2.3 / MyBatis / AngularJS + Wijmo) 위에 올리는 교회 관리 모듈 1차 증분.
ERP 본체는 비공개이므로 이 저장소에는 **교회 ERP용으로 새로 만든 파일**과 공유 파일에 **추가할 조각(patches/)**만 있다.

## 구성

| 구분 | 경로 | 내용 |
|---|---|---|
| DB | `db/chm/01_CHM_DDL.sql` | CHM_PARISH, CHM_MEMBER_EXT, CHM_POSITION_HIST, CHM_ATTEND, CHM_OFFERING_TP, CHM_OFFERING, CHM_WEEK_CLOSE (Oracle) |
| DB | `db/chm/02_CHM_SEED_CODE.sql` | SYS_CODE CHM002~CHM011, SFI037 '17' 교인, 헌금종류 표준셋, 교구 샘플 트리 |
| DB | `db/chm/03_CHM_SEED_PROGRAM_MENU.sql` | SYS_PROGRAM 4건 (PROGRAM_ID 채번 규칙은 church ERP 표준에 맞춰 확정 필요) |
| API | `web-api/.../business/chm/member_mgm/member_reg` | 교인 등록 `/chm/memberReg` (query, queryFamily, queryPosition, save, getNewCustCd) |
| API | `web-api/.../business/chm/parish_mgm/parish_reg` | 교구 편성 `/chm/parishReg` (query 트리, save, queryMember, moveMember) |
| API | `web-api/.../business/chm/parish_mgm/attend_reg` | 출석 입력 `/chm/attendReg` (query, querySummary, save=MERGE) |
| API | `web-api/.../business/chm/offering_mgm/offering_quick_reg` | 헌금 빠른입력 `/chm/offeringQuickReg` (query, querySummary, queryMember, save) |
| Mapper | `web-api/src/main/resources/mappers/chm/**` | 위 4화면 MyBatis XML (`mappers/**/*Mapper.xml` 패턴으로 자동 스캔) |
| 화면 | `web-page/app_src/app/chm/**` | member-reg, parish-reg, attend-reg, offering-quick-reg (html + controller.js) |
| 패치 | `patches/CodeNameCmmMapper.xml.add` | `CodeNameCmmMapper.xml` `</mapper>` 앞에 붙일 콤보 쿼리 CHM_PARISH, CHM_OFFERING_TP |
| 패치 | `patches/index.html.add` | `index.html` spns-mgm 스크립트 블록 뒤에 붙일 `<script>` 4줄 |

## 설계 원칙

- 표준 테이블은 바꾸지 않는다. 교인 = `CMM_CUST`(CUST_DIV '41') + `CMM_CUST_SPONSOR`(SPONSOR_TP '17') + `CHM_MEMBER_EXT`.
- 헌금 원장 = `FIM_SUPPORT_RECEIVE`(SUPPORT_TP '1') 그대로, 헌금종류·예배·봉투·주차는 `CHM_OFFERING`(1:1). 전표는 주차 마감 시 일괄 생성(SLIP_NO NULL).
- 거래처 저장·채번은 `CustRegService`, 후원자 INSERT/UPDATE는 `SponsorRegMapper`를 재사용.
- 교인 삭제 금지(상태 이명·별세·탈퇴로 처리) — 후원자 탈퇴여부와 동기화하여 알림 대상에서 제외.

## church ERP에 적용하는 순서

1. `db/chm/01_CHM_DDL.sql` → `02_CHM_SEED_CODE.sql` → `03_CHM_SEED_PROGRAM_MENU.sql` 실행 (CORP_CD 'CHURCH01' 샘플).
2. `web-api`, `web-page` 폴더를 church ERP 워크스페이스에 그대로 겹쳐 복사.
3. `patches/*.add` 내용을 각각 `CodeNameCmmMapper.xml`, `index.html`에 추가.
4. SYS_MENU 에 4개 프로그램 연결 후 권한 부여.

## 검증 상태 (2026-12-17)

- Java 16개 클래스 javac(JDK 21, -source 8) 컴파일 통과. `node --check` JS 4개 통과. 매퍼 XML 태그 균형 확인.
- DB 실행·화면 구동은 아직 안 했다 (church ERP 테스트 서버에 DDL 적용 후 확인 필요).

## 다음 증분(2차)

주차 마감·전표 일괄 생성, 헌금 영수증(기부금영수증 재사용), 교인 조회 화면(sponsor-search 분리), 장기결석 알림톡, QR 체크인 API.
