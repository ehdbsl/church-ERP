-- =====================================================================
-- 교회 ERP (chm) 2차 증분 DDL  v0.1  2026-12-17  Oracle
-- 대상 화면 : MBR-04/05/06/09, ORG-03/04/05, DON-01/05/08/09, RCT-03/04, CMS-03,
--            COM-01/04/05, HRM-02, FIM-07, SYS-01/06
-- 원칙 : church ERP 표준 테이블은 변경하지 않고 CHM_ 접두 테이블만 추가. 모든 테이블 CORP_CD 격리.
-- 공통 감사 컬럼 : INSERT_USER_ID, INSERT_DATETIME, UPDATE_USER_ID, UPDATE_DATETIME
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 새가족 정착 단계 이력 (MBR-06)  CHM_MEMBER_EXT.NEWCOMER_STEP 와 병행
-- ---------------------------------------------------------------------
CREATE TABLE CHM_NEWCOMER_STEP (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    CUST_CD          VARCHAR2(10)  NOT NULL,  -- 교인코드
    STEP_CD          VARCHAR2(2)   NOT NULL,  -- CHM005 새가족단계 (10 환영,20 교육,30 소그룹,40 수료)
    STEP_DT          DATE          NOT NULL,  -- 단계 완료일
    PASTOR_EMP_NO    VARCHAR2(10),            -- 담당
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_NEWCOMER_STEP PRIMARY KEY (CORP_CD, CUST_CD, STEP_CD)
);
COMMENT ON TABLE CHM_NEWCOMER_STEP IS '교회-새가족 정착 단계 이력';

-- 새가족 관리 상태 컬럼 추가 (CHM012 : 10 등록,20 교육중,30 보류,40 전환대기,50 정착완료)
ALTER TABLE CHM_MEMBER_EXT ADD (NEWCOMER_ST VARCHAR2(2) DEFAULT '10');
COMMENT ON COLUMN CHM_MEMBER_EXT.NEWCOMER_ST IS '새가족 관리상태 CHM012';

-- ---------------------------------------------------------------------
-- 2. 장기 결석자 추출·처리 (ORG-03)  주 1회 배치 적재 + 수동 처리
-- ---------------------------------------------------------------------
CREATE TABLE CHM_ABSENT (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    BASE_DT          DATE          NOT NULL,  -- 기준일(집계 주 일요일)
    CUST_CD          VARCHAR2(10)  NOT NULL,
    ABSENT_WEEKS     NUMBER(5)     NOT NULL,  -- 연속 결석 주수
    LAST_ATTEND_DT   DATE,                    -- 최근 출석일
    PARISH_CD        VARCHAR2(10),
    PASTOR_EMP_NO    VARCHAR2(10),
    PROC_ST          VARCHAR2(2)   DEFAULT '10', -- CHM015 (10 미처리,20 연락완료,30 심방예정,40 심방완료,90 종결)
    ACTION_TXT       VARCHAR2(200),           -- 조치
    REMARK_TXT       VARCHAR2(500),
    VISIT_SEQ        NUMBER(10),              -- 연결된 심방일지
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_ABSENT PRIMARY KEY (CORP_CD, BASE_DT, CUST_CD)
);
COMMENT ON TABLE CHM_ABSENT IS '교회-장기 결석자 추출·처리';

-- ---------------------------------------------------------------------
-- 3. 심방·상담 일지 (ORG-04)  민감정보 : PRIVATE_YN='1' 이면 담당·목회실만 열람
-- ---------------------------------------------------------------------
CREATE TABLE CHM_VISIT (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    VISIT_SEQ        NUMBER(10)    NOT NULL,  -- 회사별 MAX+1
    VISIT_DT         DATE          NOT NULL,
    VISIT_TP         VARCHAR2(2)   NOT NULL,  -- CHM013 (10 심방,20 상담,30 병문안,40 전화,90 기타)
    CUST_CD          VARCHAR2(10)  NOT NULL,
    PASTOR_EMP_NO    VARCHAR2(10)  NOT NULL,  -- 담당 교역자
    COMPANION_TXT    VARCHAR2(100),           -- 동행
    TITLE_TXT        VARCHAR2(200) NOT NULL,
    CONTENT_TXT      VARCHAR2(4000),
    FOLLOW_TP        VARCHAR2(2),             -- CHM014 후속조치 (10 없음,20 재심방,30 셀변경요청,40 기도요청,90 기타)
    FOLLOW_DT        DATE,
    PRIVATE_YN       VARCHAR2(1)   DEFAULT '1',
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_VISIT PRIMARY KEY (CORP_CD, VISIT_SEQ)
);
COMMENT ON TABLE CHM_VISIT IS '교회-심방·상담 일지';

-- ---------------------------------------------------------------------
-- 4. 부서·기관 + 교인 다대다 소속 (ORG-05)
-- ---------------------------------------------------------------------
CREATE TABLE CHM_DEPT (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    CHM_DEPT_CD      VARCHAR2(10)  NOT NULL,
    CHM_DEPT_NM      VARCHAR2(100) NOT NULL,
    PR_CHM_DEPT_CD   VARCHAR2(10),            -- 상위 (예배부 > 찬양대)
    LEADER_CUST_CD   VARCHAR2(10),            -- 부서장(교인)
    PASTOR_EMP_NO    VARCHAR2(10),            -- 담당 교역자
    SORT_SEQ         NUMBER(5)     DEFAULT 0,
    USE_YN           VARCHAR2(1)   DEFAULT '1',
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_DEPT PRIMARY KEY (CORP_CD, CHM_DEPT_CD)
);
COMMENT ON TABLE CHM_DEPT IS '교회-부서·기관 (교회 조직, CMM_DEPT와 별개)';

CREATE TABLE CHM_DEPT_MEMBER (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    CHM_DEPT_CD      VARCHAR2(10)  NOT NULL,
    CUST_CD          VARCHAR2(10)  NOT NULL,
    FR_DT            DATE          NOT NULL,  -- 시작일
    TO_DT            DATE,                    -- 종료일(NULL=현재)
    ROLE_TP          VARCHAR2(2)   DEFAULT '90', -- CHM018 (10 부서장,20 총무,30 회계,40 반주자,50 교사,90 대원)
    PART_TXT         VARCHAR2(50),            -- 파트(소프라노 등)
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_DEPT_MEMBER PRIMARY KEY (CORP_CD, CHM_DEPT_CD, CUST_CD, FR_DT)
);
COMMENT ON TABLE CHM_DEPT_MEMBER IS '교회-부서 소속 교인(다대다)';

-- ---------------------------------------------------------------------
-- 5. 작정(약정) 헌금 (DON-08)  납입 누계는 CHM_OFFERING 집계
-- ---------------------------------------------------------------------
CREATE TABLE CHM_PLEDGE (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    PLEDGE_YEAR      VARCHAR2(4)   NOT NULL,
    CUST_CD          VARCHAR2(10)  NOT NULL,
    OFFERING_CD      VARCHAR2(10)  NOT NULL,  -- 작정 헌금종류
    PLEDGE_DT        DATE          NOT NULL,
    PLEDGE_AMT       NUMBER(18)    NOT NULL,
    PAY_METHOD_TP    VARCHAR2(2),             -- SFI041 입금방법
    FAMILY_SUM_YN    VARCHAR2(1)   DEFAULT '0', -- 가족 합산 작정
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_PLEDGE PRIMARY KEY (CORP_CD, PLEDGE_YEAR, CUST_CD, OFFERING_CD)
);
COMMENT ON TABLE CHM_PLEDGE IS '교회-작정(약정) 헌금';

-- ---------------------------------------------------------------------
-- 6. 주차 마감 종류별 대사 (DON-05)  CHM_WEEK_CLOSE 하위
-- ---------------------------------------------------------------------
CREATE TABLE CHM_WEEK_CLOSE_DTL (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    CLOSE_YEAR       VARCHAR2(4)   NOT NULL,
    CLOSE_WEEK       NUMBER(2)     NOT NULL,
    OFFERING_CD      VARCHAR2(10)  NOT NULL,
    ROW_CNT          NUMBER(10)    DEFAULT 0,
    INPUT_AMT        NUMBER(18)    DEFAULT 0, -- 입력 합계
    ACTUAL_AMT       NUMBER(18)    DEFAULT 0, -- 실물·입금 합계(수기)
    DIFF_AMT         NUMBER(18)    DEFAULT 0,
    ACCT_CD          VARCHAR2(20),
    SLIP_NO          VARCHAR2(20),            -- 생성 전표
    SLIP_SEQ         NUMBER(5),
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_WEEK_CLOSE_DTL PRIMARY KEY (CORP_CD, CLOSE_YEAR, CLOSE_WEEK, OFFERING_CD)
);
COMMENT ON TABLE CHM_WEEK_CLOSE_DTL IS '교회-헌금 주차 마감 종류별 대사';

-- ---------------------------------------------------------------------
-- 7. 기부금영수증 발급·발송 (RCT-03)
-- ---------------------------------------------------------------------
CREATE TABLE CHM_RECEIPT (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    RECEIPT_YEAR     VARCHAR2(4)   NOT NULL,  -- 귀속연도
    CUST_CD          VARCHAR2(10)  NOT NULL,  -- 세대주(합산 대표)
    RECEIPT_NO       VARCHAR2(20),            -- YYYY-000001 채번
    TOTAL_AMT        NUMBER(18)    DEFAULT 0,
    FAMILY_CUST_TXT  VARCHAR2(500),           -- 합산 가족 코드 목록
    ISSUE_ST         VARCHAR2(2)   DEFAULT '10', -- CHM022 (10 미발급,20 생성완료,30 발송완료,40 보류)
    RECV_TP          VARCHAR2(2)   DEFAULT '10', -- CHM019 수령방식 (10 알림톡,20 메일,30 우편,40 직접)
    FILE_ID          VARCHAR2(50),            -- PDF 파일(MinIO)
    ISSUE_DT         DATE,
    SEND_DT          DATE,
    SEND_RESULT_TXT  VARCHAR2(200),
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_RECEIPT PRIMARY KEY (CORP_CD, RECEIPT_YEAR, CUST_CD)
);
COMMENT ON TABLE CHM_RECEIPT IS '교회-기부금영수증 발급';

-- ---------------------------------------------------------------------
-- 8. 홈택스 제출 파일 이력 (RCT-04)
-- ---------------------------------------------------------------------
CREATE TABLE CHM_HOMETAX_FILE (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    RECEIPT_YEAR     VARCHAR2(4)   NOT NULL,
    SUBMIT_SEQ       NUMBER(3)     NOT NULL,  -- 제출 차수
    FILE_NM          VARCHAR2(200),
    FILE_ID          VARCHAR2(50),
    ROW_CNT          NUMBER(10)    DEFAULT 0,
    TOTAL_AMT        NUMBER(18)    DEFAULT 0,
    ERR_CNT          NUMBER(10)    DEFAULT 0,
    SUBMIT_ST        VARCHAR2(2)   DEFAULT '10', -- 10 생성,20 제출완료
    SUBMIT_DT        DATE,
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_HOMETAX_FILE PRIMARY KEY (CORP_CD, RECEIPT_YEAR, SUBMIT_SEQ)
);
COMMENT ON TABLE CHM_HOMETAX_FILE IS '교회-홈택스 기부금 명세 제출 이력';

-- ---------------------------------------------------------------------
-- 9. CMS 출금 결과 (CMS-03)  결과 파일 수신 행 + 매칭 결과
-- ---------------------------------------------------------------------
CREATE TABLE CHM_CMS_RESULT (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    WITHDRAW_DT      DATE          NOT NULL,  -- 출금일
    RESULT_SEQ       NUMBER(10)    NOT NULL,
    FILE_NM          VARCHAR2(200),
    ACCT_HOLDER_NM   VARCHAR2(100),           -- 예금주
    BANK_CD          VARCHAR2(10),
    ACCT_NO_MASK     VARCHAR2(50),            -- 마스킹 계좌
    ACCT_NO_ENC      VARCHAR2(200),           -- AES 암호화 계좌
    WITHDRAW_AMT     NUMBER(18)    DEFAULT 0,
    RESULT_CD        VARCHAR2(4),             -- 은행 결과코드 (0000 성공)
    RESULT_MSG       VARCHAR2(200),
    CUST_CD          VARCHAR2(10),            -- 매칭 교인
    OFFERING_CD      VARCHAR2(10),            -- 매칭 헌금종류
    MATCH_ST         VARCHAR2(2)   DEFAULT '10', -- CHM023 (10 대기,20 자동매칭,30 수동매칭,40 미매칭,50 헌금생성,90 출금실패)
    MATCH_REASON_TXT VARCHAR2(200),
    SUPPORT_DT       DATE,                    -- 생성된 헌금
    SUPPORT_SEQ      NUMBER(10),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_CMS_RESULT PRIMARY KEY (CORP_CD, WITHDRAW_DT, RESULT_SEQ)
);
COMMENT ON TABLE CHM_CMS_RESULT IS '교회-CMS 출금 결과·헌금 매칭';

-- CMS 약정 (교인-계좌-헌금종류)  표준 FIM_CMS_ACC 대신 교회 전용 단순 약정
CREATE TABLE CHM_CMS_PLEDGE (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    CUST_CD          VARCHAR2(10)  NOT NULL,
    ACCT_NO_ENC      VARCHAR2(200) NOT NULL,  -- AES 암호화 계좌
    ACCT_NO_MASK     VARCHAR2(50),
    BANK_CD          VARCHAR2(10),
    ACCT_HOLDER_NM   VARCHAR2(100),
    OFFERING_CD      VARCHAR2(10)  NOT NULL,
    PLEDGE_AMT       NUMBER(18)    DEFAULT 0, -- 약정 금액(월)
    WITHDRAW_DAY     NUMBER(2),               -- 출금일(5/10/15/25)
    USE_YN           VARCHAR2(1)   DEFAULT '1',
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_CMS_PLEDGE PRIMARY KEY (CORP_CD, CUST_CD, ACCT_NO_ENC, OFFERING_CD)
);
COMMENT ON TABLE CHM_CMS_PLEDGE IS '교회-CMS 자동이체 약정';

-- ---------------------------------------------------------------------
-- 10. 알림톡·SMS 발송 (COM-01)  외부 발송 API 연동은 CHM_MSG_SEND.SEND_ST 로 추적
-- ---------------------------------------------------------------------
CREATE TABLE CHM_MSG_SEND (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    SEND_SEQ         NUMBER(10)    NOT NULL,
    CHANNEL_TP       VARCHAR2(2)   NOT NULL,  -- CHM017 (10 알림톡,20 SMS,30 알림톡→SMS,40 메일)
    TEMPLATE_CD      VARCHAR2(30),
    TEMPLATE_NM      VARCHAR2(100),
    SENDER_NO        VARCHAR2(20),
    MSG_TXT          VARCHAR2(2000) NOT NULL,
    AD_YN            VARCHAR2(1)   DEFAULT '0', -- 광고성
    RESERVE_DATETIME DATE,                    -- 예약
    COND_TXT         VARCHAR2(1000),          -- 대상 추출 조건(JSON 문자열)
    TARGET_CNT       NUMBER(10)    DEFAULT 0,
    SUCCESS_CNT      NUMBER(10)    DEFAULT 0,
    FAIL_CNT         NUMBER(10)    DEFAULT 0,
    COST_AMT         NUMBER(12)    DEFAULT 0,
    SEND_ST          VARCHAR2(2)   DEFAULT '10', -- 10 대기,20 발송중,30 완료,40 취소
    SEND_DATETIME    DATE,
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_MSG_SEND PRIMARY KEY (CORP_CD, SEND_SEQ)
);
COMMENT ON TABLE CHM_MSG_SEND IS '교회-알림톡·SMS 발송 마스터';

CREATE TABLE CHM_MSG_SEND_DTL (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    SEND_SEQ         NUMBER(10)    NOT NULL,
    DTL_SEQ          NUMBER(10)    NOT NULL,
    CUST_CD          VARCHAR2(10)  NOT NULL,
    MOBIL_NO         VARCHAR2(20),
    MSG_TXT          VARCHAR2(2000),          -- 치환 완료 본문
    RESULT_CD        VARCHAR2(4),             -- 0000 성공
    RESULT_MSG       VARCHAR2(200),
    SEND_DATETIME    DATE,
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_MSG_SEND_DTL PRIMARY KEY (CORP_CD, SEND_SEQ, DTL_SEQ)
);
COMMENT ON TABLE CHM_MSG_SEND_DTL IS '교회-발송 대상 상세';

-- ---------------------------------------------------------------------
-- 11. 수신동의 이력 (COM-04)  현재값은 CHM_MEMBER_EXT.RECV_AGREE_YN/AD_AGREE_YN/AGREE_DT
-- ---------------------------------------------------------------------
ALTER TABLE CHM_MEMBER_EXT ADD (EMAIL_AGREE_YN VARCHAR2(1) DEFAULT '1', AGREE_METHOD_TP VARCHAR2(2), REFUSE_DT DATE);
COMMENT ON COLUMN CHM_MEMBER_EXT.EMAIL_AGREE_YN IS '이메일 수신동의';
COMMENT ON COLUMN CHM_MEMBER_EXT.AGREE_METHOD_TP IS '동의방법 CHM021';
COMMENT ON COLUMN CHM_MEMBER_EXT.REFUSE_DT IS '수신거부일';

CREATE TABLE CHM_AGREE_HIST (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    CUST_CD          VARCHAR2(10)  NOT NULL,
    HIST_SEQ         NUMBER(10)    NOT NULL,
    AGREE_DATETIME   DATE          NOT NULL,
    CHANNEL_TP       VARCHAR2(2)   NOT NULL,  -- 10 알림톡/SMS, 20 광고성, 30 이메일
    AGREE_YN         VARCHAR2(1)   NOT NULL,
    METHOD_TP        VARCHAR2(2),             -- CHM021 (10 등록카드,20 모바일,30 알림톡회신,40 080수신거부,90 기타)
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_AGREE_HIST PRIMARY KEY (CORP_CD, CUST_CD, HIST_SEQ)
);
COMMENT ON TABLE CHM_AGREE_HIST IS '교회-수신동의 변경 이력';

-- ---------------------------------------------------------------------
-- 12. 교회 행사·일정 (COM-05)
-- ---------------------------------------------------------------------
CREATE TABLE CHM_EVENT (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    EVENT_SEQ        NUMBER(10)    NOT NULL,
    EVENT_DT         DATE          NOT NULL,
    FR_TIME          VARCHAR2(5),             -- HH:MI
    TO_TIME          VARCHAR2(5),
    EVENT_TP         VARCHAR2(2)   NOT NULL,  -- CHM016 (10 예배,20 행사,30 회의,40 교육,90 기타)
    TITLE_TXT        VARCHAR2(200) NOT NULL,
    CHM_DEPT_CD      VARCHAR2(10),            -- 부서(NULL=전체)
    PLACE_TXT        VARCHAR2(100),
    OWNER_TXT        VARCHAR2(100),           -- 담당
    MOBILE_YN        VARCHAR2(1)   DEFAULT '1', -- 모바일 공유
    BULLETIN_YN      VARCHAR2(1)   DEFAULT '1', -- 주보 게재
    ALARM_YN         VARCHAR2(1)   DEFAULT '0', -- D-1 알림톡
    CONTENT_TXT      VARCHAR2(2000),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_EVENT PRIMARY KEY (CORP_CD, EVENT_SEQ)
);
COMMENT ON TABLE CHM_EVENT IS '교회-행사·일정';

-- ---------------------------------------------------------------------
-- 13. 종교인 소득 급여 유형 (HRM-02)  표준 급여 테이블은 그대로, 교역자별 과세 방식만 보관
-- ---------------------------------------------------------------------
CREATE TABLE CHM_PAY_TYPE (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    EMP_NO           VARCHAR2(10)  NOT NULL,
    APPLY_FR_DT      DATE          NOT NULL,  -- 적용 시작
    PAY_TP           VARCHAR2(2)   NOT NULL,  -- CHM020 (10 종교인-기타소득, 20 종교인-근로소득, 30 근로소득)
    TAX_METHOD_TP    VARCHAR2(2),             -- 10 필요경비 공제, 20 근로 간이세액
    EXPENSE_RATE_TP  VARCHAR2(2)   DEFAULT '10', -- 10 구간별(법정)
    SIMPLE_TAX_YN    VARCHAR2(1)   DEFAULT '1', -- 종교인 간이세액표 적용
    FORM_TP          VARCHAR2(2),             -- 10 기타소득 원천징수영수증(종교인), 20 근로소득
    YEAR_END_TP      VARCHAR2(2),             -- 10 종교인 연말정산, 20 근로 연말정산
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_PAY_TYPE PRIMARY KEY (CORP_CD, EMP_NO, APPLY_FR_DT)
);
COMMENT ON TABLE CHM_PAY_TYPE IS '교회-교역자 급여 유형(종교인 소득)';

-- 월 급여 요약 (HRM-02 조회용 : 표준 급여대장이 없는 교회를 위한 간이 입력)
CREATE TABLE CHM_PAY_MONTH (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    PAY_YM           VARCHAR2(6)   NOT NULL,
    EMP_NO           VARCHAR2(10)  NOT NULL,
    PAY_AMT          NUMBER(18)    DEFAULT 0, -- 월 급여
    NONTAX_AMT       NUMBER(18)    DEFAULT 0, -- 비과세
    INCOME_TAX_AMT   NUMBER(18)    DEFAULT 0, -- 소득세
    LOCAL_TAX_AMT    NUMBER(18)    DEFAULT 0, -- 지방세
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_PAY_MONTH PRIMARY KEY (CORP_CD, PAY_YM, EMP_NO)
);
COMMENT ON TABLE CHM_PAY_MONTH IS '교회-월 급여·원천세 요약';

-- ---------------------------------------------------------------------
-- 14. 결산 보고 과목 매핑 (FIM-07)  교단 서식 과목 ↔ 계정과목
-- ---------------------------------------------------------------------
CREATE TABLE CHM_SETTLE_ITEM (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    FORM_TP          VARCHAR2(2)   NOT NULL,  -- CHM024 서식 (10 예장통합, 20 예장합동, 30 기감, 90 자체)
    ITEM_CD          VARCHAR2(10)  NOT NULL,
    ITEM_NM          VARCHAR2(100) NOT NULL,  -- 보고 과목명
    IO_TP            VARCHAR2(1)   NOT NULL,  -- I 수입, E 지출
    ACCT_CD_FR       VARCHAR2(20),            -- 계정코드 범위 시작
    ACCT_CD_TO       VARCHAR2(20),
    SORT_SEQ         NUMBER(5)     DEFAULT 0,
    USE_YN           VARCHAR2(1)   DEFAULT '1',
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_SETTLE_ITEM PRIMARY KEY (CORP_CD, FORM_TP, ITEM_CD)
);
COMMENT ON TABLE CHM_SETTLE_ITEM IS '교회-결산 보고 과목 매핑';

-- 결산 금액 (예산·결산·전년) : 표준 FIM 예산·전표 집계가 없는 경우의 입력/적재용
CREATE TABLE CHM_SETTLE_AMT (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    FISCAL_YEAR      VARCHAR2(4)   NOT NULL,
    FORM_TP          VARCHAR2(2)   NOT NULL,
    ITEM_CD          VARCHAR2(10)  NOT NULL,
    BUDGET_AMT       NUMBER(18)    DEFAULT 0,
    SETTLE_AMT       NUMBER(18)    DEFAULT 0,
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_SETTLE_AMT PRIMARY KEY (CORP_CD, FISCAL_YEAR, FORM_TP, ITEM_CD)
);
COMMENT ON TABLE CHM_SETTLE_AMT IS '교회-결산 보고 금액';

-- ---------------------------------------------------------------------
-- 15. 교회 온보딩 템플릿 (SYS-01)  CORP_CD='TPL_CHURCH' 의 CHM_OFFERING_TP/CHM_PARISH/SYS_CODE 를 복사
-- ---------------------------------------------------------------------
CREATE TABLE CHM_CORP_PROFILE (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    CHURCH_NM        VARCHAR2(100) NOT NULL,
    DENOM_TP         VARCHAR2(2),             -- CHM025 교단 (10 예장통합,20 예장합동,30 기감,40 기장,50 성결,90 기타)
    TPL_CORP_CD      VARCHAR2(10),            -- 복사 원본
    PARISH_LV_TP     VARCHAR2(1)   DEFAULT '3', -- 교구 단계 수
    FISCAL_FR_MM     VARCHAR2(2)   DEFAULT '01',
    OPEN_DT          DATE,                    -- 개시일
    SENIOR_PASTOR_NM VARCHAR2(50),
    ORG_REG_NO       VARCHAR2(20),            -- 고유번호 (영수증·홈택스)
    TEL_NO           VARCHAR2(20),
    ADDR_TXT         VARCHAR2(300),
    GROUP_CD         VARCHAR2(10),            -- 소속 노회
    ONBOARD_ST       VARCHAR2(2)   DEFAULT '10', -- 10 작성,20 템플릿선택,30 관리자,40 초기데이터,50 완료
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_CORP_PROFILE PRIMARY KEY (CORP_CD)
);
COMMENT ON TABLE CHM_CORP_PROFILE IS '교회-회사(교회) 프로필·온보딩';

-- ---------------------------------------------------------------------
-- 16. 노회·교단 교회 그룹 (SYS-06)  집계값만 노출
-- ---------------------------------------------------------------------
CREATE TABLE CHM_CHURCH_GROUP (
    GROUP_CD         VARCHAR2(10)  NOT NULL,
    GROUP_NM         VARCHAR2(100) NOT NULL,
    DENOM_TP         VARCHAR2(2),
    ADMIN_USER_ID    VARCHAR2(20),            -- 노회 사무국 계정
    USE_YN           VARCHAR2(1)   DEFAULT '1',
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_CHURCH_GROUP PRIMARY KEY (GROUP_CD)
);
COMMENT ON TABLE CHM_CHURCH_GROUP IS '교회-노회·교단 그룹 (회사 공통)';

CREATE TABLE CHM_GROUP_SUMMARY (
    GROUP_CD         VARCHAR2(10)  NOT NULL,
    CORP_CD          VARCHAR2(10)  NOT NULL,
    BASE_YEAR        VARCHAR2(4)   NOT NULL,
    MEMBER_CNT       NUMBER(10)    DEFAULT 0, -- 재적
    ATTEND_AVG_CNT   NUMBER(10)    DEFAULT 0, -- 평균 출석
    OFFERING_AMT     NUMBER(18)    DEFAULT 0, -- 연간 헌금
    PREV_OFFERING_AMT NUMBER(18)   DEFAULT 0,
    SETTLE_SUBMIT_YN VARCHAR2(1)   DEFAULT '0',
    RECEIPT_CNT      NUMBER(10)    DEFAULT 0,
    CMS_USE_YN       VARCHAR2(1)   DEFAULT '0',
    LAST_LOGIN_DT    DATE,
    SUMMARY_DATETIME DATE,
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_GROUP_SUMMARY PRIMARY KEY (GROUP_CD, CORP_CD, BASE_YEAR)
);
COMMENT ON TABLE CHM_GROUP_SUMMARY IS '교회-노회 취합 요약(배치 적재, 개인정보 없음)';

-- ---------------------------------------------------------------------
-- 17. 엑셀 이관 임시 (MBR-09)
-- ---------------------------------------------------------------------
CREATE TABLE CHM_MIG_MEMBER (
    CORP_CD          VARCHAR2(10)  NOT NULL,
    MIG_SEQ          NUMBER(10)    NOT NULL,  -- 업로드 회차
    ROW_NO           NUMBER(10)    NOT NULL,  -- 엑셀 행
    CUST_CD          VARCHAR2(10),
    CUST_NM          VARCHAR2(50),
    SEX_TP2          VARCHAR2(2),
    BIRTH_DT_TXT     VARCHAR2(20),
    MOBIL_NO_TXT     VARCHAR2(30),
    EMAIL_ID         VARCHAR2(100),
    ADDR_TXT         VARCHAR2(300),
    PARISH_NM        VARCHAR2(100),
    PARISH_CD        VARCHAR2(10),            -- 매칭 결과
    POSITION_NM      VARCHAR2(50),
    POSITION_CD      VARCHAR2(2),
    ENTRY_DT_TXT     VARCHAR2(20),
    FAMILY_ID        VARCHAR2(10),
    FAMILY_REL_NM    VARCHAR2(20),
    VALID_ST         VARCHAR2(2)   DEFAULT '10', -- 10 정상,20 경고,30 오류,40 이관완료
    ERR_TXT          VARCHAR2(500),
    DUP_ACTION_TP    VARCHAR2(2),             -- 10 덮어쓰기,20 건너뛰기
    INSERT_USER_ID   VARCHAR2(20), INSERT_DATETIME DATE, UPDATE_USER_ID VARCHAR2(20), UPDATE_DATETIME DATE,
    CONSTRAINT PK_CHM_MIG_MEMBER PRIMARY KEY (CORP_CD, MIG_SEQ, ROW_NO)
);
COMMENT ON TABLE CHM_MIG_MEMBER IS '교회-교인 엑셀 이관 검증 임시';

-- 인덱스
CREATE INDEX IX_CHM_VISIT_CUST   ON CHM_VISIT (CORP_CD, CUST_CD, VISIT_DT);
CREATE INDEX IX_CHM_EVENT_DT     ON CHM_EVENT (CORP_CD, EVENT_DT);
CREATE INDEX IX_CHM_MSG_DTL_CUST ON CHM_MSG_SEND_DTL (CORP_CD, CUST_CD);
CREATE INDEX IX_CHM_CMS_RES_ST   ON CHM_CMS_RESULT (CORP_CD, MATCH_ST);
