# church-ERP — 교회 ERP (확장 모듈 `chm`)

church ERP 플랫폼(Spring Boot 2.3 / MyBatis / AngularJS + Wijmo) 위에 올리는 교회 관리 모듈. 피그마 화면 초안 v0.1 의 25화면(1차 4 + 2차 21)을 구현했다.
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
| 패치 | `patches/index.html.add` | `index.html` spns-mgm 스크립트 블록 뒤에 붙일 `<script>` 25줄 |


## 2차 증분 화면 (21화면)

| 영역 | 화면ID | 화면 | 프론트 경로(app/chm/…) | API |
|---|---|---|---|---|
| 교인 | MBR-04 | 교인 조회·검색 | member-mgm/member-search | /chm/memberSearch |
| 교인 | MBR-05 | 직분 임명·변경 이력 | member-mgm/position-hist-reg | /chm/positionHistReg |
| 교인 | MBR-06 | 새가족 등록·정착 관리 | member-mgm/newcomer-reg | /chm/newcomerReg |
| 교인 | MBR-09 | 교인 데이터 일괄 이관 | member-mgm/member-mig-reg | /chm/memberMigReg |
| 조직 | ORG-03 | 장기 결석자 추출 | parish-mgm/absent-search | /chm/absentSearch |
| 조직 | ORG-04 | 심방·상담 일지 | parish-mgm/visit-reg | /chm/visitReg |
| 조직 | ORG-05 | 부서·기관 소속 관리 | parish-mgm/dept-member-reg | /chm/deptMemberReg |
| 헌금 | DON-01 | 헌금 종류·목적 코드 | offering-mgm/offering-tp-reg | /chm/offeringTpReg |
| 헌금 | DON-05 | 헌금 주차 마감 | offering-mgm/week-close-reg | /chm/weekCloseReg |
| 헌금 | DON-08 | 작정 헌금 진척 조회 | offering-mgm/pledge-search | /chm/pledgeSearch |
| 헌금 | DON-09 | 주보용 헌금 집계표 | offering-mgm/bulletin-report | /chm/bulletinReport |
| CMS | CMS-03 | CMS 출금 결과 헌금 생성 | offering-mgm/cms-result-reg | /chm/cmsResultReg |
| 영수증 | RCT-03 | 기부금영수증 발급 | receipt-mgm/receipt-issue-reg | /chm/receiptIssueReg |
| 영수증 | RCT-04 | 홈택스 제출 파일 | receipt-mgm/hometax-file-reg | /chm/hometaxFileReg |
| 소통 | COM-01 | 알림톡·SMS 발송 | comm-mgm/msg-send-reg | /chm/msgSendReg |
| 소통 | COM-04 | 수신동의·거부 관리 | comm-mgm/agree-reg | /chm/agreeReg |
| 소통 | COM-05 | 교회 행사·일정 | comm-mgm/event-reg | /chm/eventReg |
| 인사 | HRM-02 | 종교인 소득 급여 유형 | hrm-mgm/pay-type-reg | /chm/payTypeReg |
| 재정 | FIM-07 | 수입·지출 결산서 | fim-mgm/settle-report | /chm/settleReport |
| 시스템 | SYS-01 | 교회별 회사코드 생성(온보딩) | sys-mgm/church-onboard-reg | /chm/churchOnboardReg |
| 시스템 | SYS-06 | 노회·교단 다중 교회 조회 | sys-mgm/church-group-search | /chm/churchGroupSearch |

2차 DB : `db/chm/04_CHM_DDL_2.sql`(테이블 21개 + CHM_MEMBER_EXT 컬럼 추가), `05_CHM_SEED_CODE_2.sql`(CHM012~CHM026, 결산 과목·부서·교회 프로필 샘플), `06_CHM_SEED_PROGRAM_2.sql`(SYS_PROGRAM 21건).

## 외부 연동 TODO (코드에 주석으로 표시)

- 알림톡·SMS 실제 발송 API (현재 CHM_MSG_SEND/DTL 적재 + 대기 상태까지)
- 전표 생성 : 주차 마감 시 FIM_SLIP 일괄 생성, 결산서 지출부 전표 집계
- PDF·리포트 : 영수증 PDF(MinIO 보관), 주보·결산서 PDF (현재 브라우저 인쇄)
- 파일 : 교인 이관 엑셀 파싱, CMS 결과 파일 수신·파싱, 홈택스 국세청 고정길이 서식 확정
- 세액 : 종교인 간이세액표·근로소득 간이세액표 (현재 단순 공식)
- 온보딩 : 회사 마스터·계정과목·관리자·메뉴 권한 복사는 표준 회사 생성 기능 재사용 예정
- 배치 : 장기결석 주간 추출, 일정 D-1 알림, 노회 취합 요약 (현재 화면 수동 실행)
- 코드 확인 : SFI041 의 CMS 입금방법 코드(30 가정), 연말 경계 주차 계산

## 설계 원칙

- 표준 테이블은 바꾸지 않는다. 교인 = `CMM_CUST`(CUST_DIV '41') + `CMM_CUST_SPONSOR`(SPONSOR_TP '17') + `CHM_MEMBER_EXT`.
- 헌금 원장 = `FIM_SUPPORT_RECEIVE`(SUPPORT_TP '1') 그대로, 헌금종류·예배·봉투·주차는 `CHM_OFFERING`(1:1). 전표는 주차 마감 시 일괄 생성(SLIP_NO NULL).
- 거래처 저장·채번은 `CustRegService`, 후원자 INSERT/UPDATE는 `SponsorRegMapper`를 재사용.
- 교인 삭제 금지(상태 이명·별세·탈퇴로 처리) — 후원자 탈퇴여부와 동기화하여 알림 대상에서 제외.

## church ERP에 적용하는 순서

1. `db/chm/01` → `02` → `03` → `04` → `05` → `06` 순서로 실행 (CORP_CD 'CHURCH01' 샘플).
2. `web-api`, `web-page` 폴더를 church ERP 워크스페이스에 그대로 겹쳐 복사.
3. `patches/*.add` 내용을 각각 `CodeNameCmmMapper.xml`, `index.html`에 추가.
4. SYS_MENU 에 4개 프로그램 연결 후 권한 부여.

## 검증 상태 (2026-12-17)

- Java 100개 파일 javac(JDK 21, -source 8) 컴파일 통과. JS 25개 `node --check` 통과. 매퍼 XML 25개 태그 균형·namespace 확인.
- DB 실행·화면 구동은 아직 안 했다 (church ERP 테스트 서버에 DDL 적용 후 확인 필요).

## 다음 단계

테스트 DB 에 DDL·시드 적용 → 25화면 구동 점검, 외부 연동 TODO 순차 구현, 모바일(QR 체크인·교인 앱).
