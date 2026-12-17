-- =====================================================================
-- 교회 ERP (CHM) 확장 테이블 DDL  v0.1  2026-12-17
-- 기준 : 교회ERP_구축기획서_v0.1 / 교회ERP_요구사항추적표_v0.1
-- 원칙 : bizbee ERP 표준 테이블(CMM_CUST, CMM_CUST_SPONSOR, FIM_SUPPORT_RECEIVE,
--        FIM_SUPPORT_PROMISE, SYS_CODE)은 변경하지 않고 CHM_* 테이블로 확장한다.
-- 대상 : Oracle (VMERP 스키마)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. CHM_PARISH  교구·구역·셀 (트리)            REQ-ORG-F-001
-- ---------------------------------------------------------------------
CREATE TABLE CHM_PARISH (
    CORP_CD          VARCHAR2(10)   NOT NULL,              /* 회사코드(교회) */
    PARISH_CD        VARCHAR2(10)   NOT NULL,              /* 교구코드 */
    PARISH_NM        VARCHAR2(100)  NOT NULL,              /* 교구명 */
    PR_PARISH_CD     VARCHAR2(10),                         /* 상위교구코드 (NULL=최상위) */
    PARISH_LV        NUMBER(1)      DEFAULT 1 NOT NULL,    /* 레벨 1:교구 2:구역 3:셀 (SYS_CODE CHM009) */
    LEADER_CUST_CD   VARCHAR2(10),                         /* 구역장·셀장 교인코드(CMM_CUST.CUST_CD) */
    PASTOR_EMP_NO    VARCHAR2(20),                         /* 담당 교역자 사번(CMM_EMP.EMP_NO) */
    SORT_SEQ         NUMBER(5)      DEFAULT 0,             /* 정렬순서 */
    USE_YN           VARCHAR2(1)    DEFAULT '1' NOT NULL,  /* 사용여부 */
    REMARK_TXT       VARCHAR2(500),                        /* 비고 */
    INSERT_USER_ID   VARCHAR2(20),
    INSERT_DATETIME  DATE,
    UPDATE_USER_ID   VARCHAR2(20),
    UPDATE_DATETIME  DATE,
    CONSTRAINT PK_CHM_PARISH PRIMARY KEY (CORP_CD, PARISH_CD)
);
COMMENT ON TABLE  CHM_PARISH IS '교회-교구·구역·셀';
CREATE INDEX IX_CHM_PARISH_PR ON CHM_PARISH (CORP_CD, PR_PARISH_CD);

-- ---------------------------------------------------------------------
-- 2. CHM_MEMBER_EXT  교인 확장정보 (CMM_CUST_SPONSOR 1:1)   REQ-MBR-F-002/003/007
-- ---------------------------------------------------------------------
CREATE TABLE CHM_MEMBER_EXT (
    CORP_CD          VARCHAR2(10)   NOT NULL,              /* 회사코드 */
    CUST_CD          VARCHAR2(10)   NOT NULL,              /* 교인코드 = CMM_CUST.CUST_CD (CUST_DIV '41') */
    PARISH_CD        VARCHAR2(10),                         /* 소속 교구·구역·셀 (최하위 노드) */
    POSITION_CD      VARCHAR2(10),                         /* 직분 (SYS_CODE CHM002) */
    MEMBER_ST        VARCHAR2(10)   DEFAULT '20' NOT NULL, /* 교인상태 (SYS_CODE CHM003) */
    ENTRY_DT         DATE,                                 /* 교회 등록일 */
    BAPTISM_DT       DATE,                                 /* 세례일 */
    CONFIRM_DT       DATE,                                 /* 입교일 */
    BIRTH_DT         DATE,                                 /* 생년월일 */
    PASTOR_EMP_NO    VARCHAR2(20),                         /* 담당 교역자 */
    FAMILY_ID        VARCHAR2(20),                         /* 세대ID (세대주 교인코드) */
    FAMILY_REL_TP    VARCHAR2(10),                         /* 세대주와의 관계 (SYS_CODE CHM004) */
    HEAD_YN          VARCHAR2(1)    DEFAULT '0',           /* 세대주 여부 */
    NEWCOMER_STEP    VARCHAR2(10),                         /* 새가족 정착단계 (SYS_CODE CHM005) */
    INTRODUCER_CUST_CD VARCHAR2(10),                       /* 인도자 교인코드 */
    RECV_AGREE_YN    VARCHAR2(1)    DEFAULT '1',           /* 알림톡·SMS 수신동의 */
    AD_AGREE_YN      VARCHAR2(1)    DEFAULT '0',           /* 광고성 수신동의 */
    AGREE_DT         DATE,                                 /* 동의일 */
    DROP_OUT_TP      VARCHAR2(10),                         /* 탈퇴사유 (SYS_CODE CHM010: 이명·별세·탈퇴) */
    PHOTO_FILE_ID    VARCHAR2(100),                        /* 사진 파일ID (MinIO) */
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20),
    INSERT_DATETIME  DATE,
    UPDATE_USER_ID   VARCHAR2(20),
    UPDATE_DATETIME  DATE,
    CONSTRAINT PK_CHM_MEMBER_EXT PRIMARY KEY (CORP_CD, CUST_CD)
);
COMMENT ON TABLE  CHM_MEMBER_EXT IS '교회-교인 확장정보';
CREATE INDEX IX_CHM_MEMBER_EXT_PARISH ON CHM_MEMBER_EXT (CORP_CD, PARISH_CD);
CREATE INDEX IX_CHM_MEMBER_EXT_FAMILY ON CHM_MEMBER_EXT (CORP_CD, FAMILY_ID);

-- ---------------------------------------------------------------------
-- 3. CHM_POSITION_HIST  직분 임명·변경 이력      REQ-MBR-F-005
-- ---------------------------------------------------------------------
CREATE TABLE CHM_POSITION_HIST (
    CORP_CD          VARCHAR2(10)   NOT NULL,
    CUST_CD          VARCHAR2(10)   NOT NULL,              /* 교인코드 */
    HIST_SEQ         NUMBER(5)      NOT NULL,              /* 이력순번 */
    POSITION_CD      VARCHAR2(10)   NOT NULL,              /* 직분 */
    APPOINT_TP       VARCHAR2(10),                         /* 임명구분 (SYS_CODE CHM011: 임직·임명·해임) */
    FR_DT            DATE           NOT NULL,              /* 임명일 */
    TO_DT            DATE,                                 /* 종료일 */
    BASIS_TXT        VARCHAR2(300),                        /* 임명 근거 */
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20),
    INSERT_DATETIME  DATE,
    UPDATE_USER_ID   VARCHAR2(20),
    UPDATE_DATETIME  DATE,
    CONSTRAINT PK_CHM_POSITION_HIST PRIMARY KEY (CORP_CD, CUST_CD, HIST_SEQ)
);
COMMENT ON TABLE  CHM_POSITION_HIST IS '교회-직분 임명 이력';

-- ---------------------------------------------------------------------
-- 4. CHM_ATTEND  예배별 출석                      REQ-ORG-F-002/003
-- ---------------------------------------------------------------------
CREATE TABLE CHM_ATTEND (
    CORP_CD          VARCHAR2(10)   NOT NULL,
    ATTEND_DT        DATE           NOT NULL,              /* 예배일 */
    WORSHIP_CD       VARCHAR2(10)   NOT NULL,              /* 예배코드 (SYS_CODE CHM006) */
    CUST_CD          VARCHAR2(10)   NOT NULL,              /* 교인코드 */
    ATTEND_YN        VARCHAR2(1)    DEFAULT '1' NOT NULL,  /* 출석여부 */
    CHECKIN_TP       VARCHAR2(10)   DEFAULT '10',          /* 체크인방식 (SYS_CODE CHM008: 10수기 20QR 30온라인) */
    CHECKIN_TIME     VARCHAR2(5),                          /* 체크인시각 HH:MI */
    PARISH_CD        VARCHAR2(10),                         /* 출석 당시 소속 (집계용 스냅샷) */
    REMARK_TXT       VARCHAR2(300),
    INSERT_USER_ID   VARCHAR2(20),
    INSERT_DATETIME  DATE,
    UPDATE_USER_ID   VARCHAR2(20),
    UPDATE_DATETIME  DATE,
    CONSTRAINT PK_CHM_ATTEND PRIMARY KEY (CORP_CD, ATTEND_DT, WORSHIP_CD, CUST_CD)
);
COMMENT ON TABLE  CHM_ATTEND IS '교회-예배 출석';
CREATE INDEX IX_CHM_ATTEND_CUST ON CHM_ATTEND (CORP_CD, CUST_CD, ATTEND_DT);

-- ---------------------------------------------------------------------
-- 5. CHM_OFFERING_TP  헌금 종류·계정 매핑           REQ-DON-F-001/002
-- ---------------------------------------------------------------------
CREATE TABLE CHM_OFFERING_TP (
    CORP_CD          VARCHAR2(10)   NOT NULL,
    OFFERING_CD      VARCHAR2(10)   NOT NULL,              /* 헌금코드 */
    OFFERING_NM      VARCHAR2(100)  NOT NULL,              /* 헌금 종류명 */
    OFFERING_GRP     VARCHAR2(10)   DEFAULT '10',          /* 대분류 (SYS_CODE CHM007: 10경상 20목적 30건축 40약정) */
    ACCT_CD          VARCHAR2(20),                         /* 계정과목 (FIM_ACCT) */
    BGT_CD           VARCHAR2(20),                         /* 예산과목 */
    SUPPORT_KD       VARCHAR2(10),                         /* 후원금품유형(SFI040) 매핑 - 기존 집계·영수증 호환 */
    RECEIPT_YN       VARCHAR2(1)    DEFAULT '1',           /* 기부금영수증 대상 */
    BULLETIN_YN      VARCHAR2(1)    DEFAULT '1',           /* 주보 집계 표시 */
    DEPOSIT_METHOD_TP VARCHAR2(10)  DEFAULT '11',          /* 기본 입금방법 */
    SORT_SEQ         NUMBER(5)      DEFAULT 0,
    USE_YN           VARCHAR2(1)    DEFAULT '1' NOT NULL,
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20),
    INSERT_DATETIME  DATE,
    UPDATE_USER_ID   VARCHAR2(20),
    UPDATE_DATETIME  DATE,
    CONSTRAINT PK_CHM_OFFERING_TP PRIMARY KEY (CORP_CD, OFFERING_CD)
);
COMMENT ON TABLE  CHM_OFFERING_TP IS '교회-헌금 종류·계정 매핑';

-- ---------------------------------------------------------------------
-- 6. CHM_OFFERING  헌금 부가정보 (FIM_SUPPORT_RECEIVE 1:1)   REQ-DON-F-004/005
--    헌금 원장은 FIM_SUPPORT_RECEIVE(SUPPORT_TP='1')를 그대로 쓰고,
--    교회 전용 항목(헌금종류·예배·봉투·주차)만 여기 둔다.
-- ---------------------------------------------------------------------
CREATE TABLE CHM_OFFERING (
    CORP_CD          VARCHAR2(10)   NOT NULL,
    SUPPORT_DT       DATE           NOT NULL,              /* 헌금일 = FIM_SUPPORT_RECEIVE.SUPPORT_DT */
    SUPPORT_SEQ      NUMBER(10)     NOT NULL,              /* = FIM_SUPPORT_RECEIVE.SUPPORT_SEQ */
    OFFERING_CD      VARCHAR2(10)   NOT NULL,              /* 헌금종류 (CHM_OFFERING_TP) */
    WORSHIP_CD       VARCHAR2(10),                         /* 예배코드 */
    ENVELOPE_NO      VARCHAR2(20),                         /* 봉투번호(바코드) */
    BATCH_NO         VARCHAR2(20),                         /* 봉투 묶음번호 */
    CLOSE_YEAR       VARCHAR2(4),                          /* 마감 연도 */
    CLOSE_WEEK       NUMBER(2),                            /* 마감 주차 */
    UNSIGNED_YN      VARCHAR2(1)    DEFAULT '0',           /* 무기명 */
    MEMO_TXT         VARCHAR2(300),                        /* 메모(감사 사유 등) */
    INSERT_USER_ID   VARCHAR2(20),
    INSERT_DATETIME  DATE,
    UPDATE_USER_ID   VARCHAR2(20),
    UPDATE_DATETIME  DATE,
    CONSTRAINT PK_CHM_OFFERING PRIMARY KEY (CORP_CD, SUPPORT_DT, SUPPORT_SEQ)
);
COMMENT ON TABLE  CHM_OFFERING IS '교회-헌금 부가정보';
CREATE INDEX IX_CHM_OFFERING_WEEK ON CHM_OFFERING (CORP_CD, CLOSE_YEAR, CLOSE_WEEK);

-- ---------------------------------------------------------------------
-- 7. CHM_WEEK_CLOSE  헌금 주차 마감                 REQ-DON-F-005
-- ---------------------------------------------------------------------
CREATE TABLE CHM_WEEK_CLOSE (
    CORP_CD          VARCHAR2(10)   NOT NULL,
    CLOSE_YEAR       VARCHAR2(4)    NOT NULL,
    CLOSE_WEEK       NUMBER(2)      NOT NULL,
    FR_DT            DATE           NOT NULL,              /* 주차 시작일(일요일) */
    TO_DT            DATE           NOT NULL,              /* 주차 종료일(토요일) */
    CLOSE_YN         VARCHAR2(1)    DEFAULT '0' NOT NULL,  /* 마감여부 */
    CLOSE_USER_ID    VARCHAR2(20),                         /* 마감자 */
    CLOSE_DATETIME   DATE,                                 /* 마감일시 */
    CONFIRM_EMP_NO   VARCHAR2(20),                         /* 확인자(재정부장) */
    SLIP_NO          VARCHAR2(20),                         /* 마감 시 생성한 일괄 전표번호 */
    REMARK_TXT       VARCHAR2(500),
    INSERT_USER_ID   VARCHAR2(20),
    INSERT_DATETIME  DATE,
    UPDATE_USER_ID   VARCHAR2(20),
    UPDATE_DATETIME  DATE,
    CONSTRAINT PK_CHM_WEEK_CLOSE PRIMARY KEY (CORP_CD, CLOSE_YEAR, CLOSE_WEEK)
);
COMMENT ON TABLE  CHM_WEEK_CLOSE IS '교회-헌금 주차 마감';
