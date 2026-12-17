-- =====================================================================
-- 교회 ERP (CHM) 프로그램·메뉴 시드  v0.1  2026-12-17
-- SYS_PROGRAM 컬럼은 MenuProgramRegMapper.insert 기준.
-- PROGRAM_ID 채번 규칙(church ERP 표준)은 운영 DB 확인 후 치환한다 → 임시 'CHM_xxx'.
-- 회사별 메뉴(SYS_CMENU_*)는 '회사메뉴등록' 화면에서 CHM 프로그램을 끌어다 구성한다.
-- =====================================================================

DELETE FROM SYS_PROGRAM WHERE PROGRAM_ID LIKE 'CHM\_%' ESCAPE '\';

INSERT INTO SYS_PROGRAM (PROGRAM_ID, PROGRAM_NM, SYSTEM_CD, MODULE_CD, DEV_LANG_TP, URL_SAME_YN, PROGRAM_URL, EXCLUSIVE_TP, PAGE_TP,
                         SELECT_YN, INSERT_YN, DELETE_YN, UPDATE_YN, PRINT_YN, EXCEL_YN,
                         BTN01_YN, BTN02_YN, BTN03_YN, BTN04_YN, BTN05_YN, BTN01_TXT, BTN02_TXT, BTN03_TXT, BTN04_TXT, BTN05_TXT,
                         USE_YN, REMARK_TXT, INSERT_USER_ID, INSERT_DATETIME, UPDATE_USER_ID, UPDATE_DATETIME)
VALUES ('CHM_MBR_REG', '교인 등록', 'CHM', 'MBR', '10', '1', 'app/chm/member-mgm/member-reg/member-reg.html', '10', '10',
        '1','1','1','1','0','0', '1','0','0','0','0', '자동채번',NULL,NULL,NULL,NULL,
        '1', 'REQ-MBR-F-001/002/003 (sponsor-reg 확장)', 'ADMIN', SYSDATE, 'ADMIN', SYSDATE);

INSERT INTO SYS_PROGRAM (PROGRAM_ID, PROGRAM_NM, SYSTEM_CD, MODULE_CD, DEV_LANG_TP, URL_SAME_YN, PROGRAM_URL, EXCLUSIVE_TP, PAGE_TP,
                         SELECT_YN, INSERT_YN, DELETE_YN, UPDATE_YN, PRINT_YN, EXCEL_YN,
                         BTN01_YN, BTN02_YN, BTN03_YN, BTN04_YN, BTN05_YN, BTN01_TXT, BTN02_TXT, BTN03_TXT, BTN04_TXT, BTN05_TXT,
                         USE_YN, REMARK_TXT, INSERT_USER_ID, INSERT_DATETIME, UPDATE_USER_ID, UPDATE_DATETIME)
VALUES ('CHM_ORG_PARISH', '교구·구역·셀 편성', 'CHM', 'ORG', '10', '1', 'app/chm/parish-mgm/parish-reg/parish-reg.html', '10', '10',
        '1','1','1','1','0','1', '1','0','0','0','0', '교인 일괄이동',NULL,NULL,NULL,NULL,
        '1', 'REQ-ORG-F-001', 'ADMIN', SYSDATE, 'ADMIN', SYSDATE);

INSERT INTO SYS_PROGRAM (PROGRAM_ID, PROGRAM_NM, SYSTEM_CD, MODULE_CD, DEV_LANG_TP, URL_SAME_YN, PROGRAM_URL, EXCLUSIVE_TP, PAGE_TP,
                         SELECT_YN, INSERT_YN, DELETE_YN, UPDATE_YN, PRINT_YN, EXCEL_YN,
                         BTN01_YN, BTN02_YN, BTN03_YN, BTN04_YN, BTN05_YN, BTN01_TXT, BTN02_TXT, BTN03_TXT, BTN04_TXT, BTN05_TXT,
                         USE_YN, REMARK_TXT, INSERT_USER_ID, INSERT_DATETIME, UPDATE_USER_ID, UPDATE_DATETIME)
VALUES ('CHM_ORG_ATTEND', '예배별 출석 입력', 'CHM', 'ORG', '10', '1', 'app/chm/parish-mgm/attend-reg/attend-reg.html', '10', '10',
        '1','0','0','1','0','1', '1','0','0','0','0', '전체 출석',NULL,NULL,NULL,NULL,
        '1', 'REQ-ORG-F-002', 'ADMIN', SYSDATE, 'ADMIN', SYSDATE);

INSERT INTO SYS_PROGRAM (PROGRAM_ID, PROGRAM_NM, SYSTEM_CD, MODULE_CD, DEV_LANG_TP, URL_SAME_YN, PROGRAM_URL, EXCLUSIVE_TP, PAGE_TP,
                         SELECT_YN, INSERT_YN, DELETE_YN, UPDATE_YN, PRINT_YN, EXCEL_YN,
                         BTN01_YN, BTN02_YN, BTN03_YN, BTN04_YN, BTN05_YN, BTN01_TXT, BTN02_TXT, BTN03_TXT, BTN04_TXT, BTN05_TXT,
                         USE_YN, REMARK_TXT, INSERT_USER_ID, INSERT_DATETIME, UPDATE_USER_ID, UPDATE_DATETIME)
VALUES ('CHM_DON_QUICK', '헌금 봉투 빠른 입력', 'CHM', 'DON', '10', '1', 'app/chm/offering-mgm/offering-quick-reg/offering-quick-reg.html', '10', '10',
        '1','1','1','1','0','1', '0','0','0','0','0', NULL,NULL,NULL,NULL,NULL,
        '1', 'REQ-DON-F-004 (FIM_SUPPORT_RECEIVE 재사용)', 'ADMIN', SYSDATE, 'ADMIN', SYSDATE);

COMMIT;
