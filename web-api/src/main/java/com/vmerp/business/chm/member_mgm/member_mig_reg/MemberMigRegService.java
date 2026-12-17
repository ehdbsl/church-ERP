package com.vmerp.business.chm.member_mgm.member_mig_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface MemberMigRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	ErpMap querySummary(Map<String, Object> paramMap);

	int getNewMigSeq(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);

	/** 검증 : 회차 전체 행 VALID_ST·ERR_TXT 갱신, 반환 = 오류 행 수 */
	ErpMap validate(Map<String, Object> paramMap);

	/** 이관 : 정상·경고 행 → 교인 생성/덮어쓰기, 반환 = 생성·갱신·건너뜀 건수 */
	ErpMap execute(Map<String, Object> paramMap);
}
