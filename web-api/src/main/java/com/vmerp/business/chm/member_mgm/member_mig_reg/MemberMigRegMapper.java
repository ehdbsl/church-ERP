package com.vmerp.business.chm.member_mgm.member_mig_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface MemberMigRegMapper {

	/** 회차 목록 (validSt 필터) */
	List<ErpMap> selectMigList(Map<String, Object> paramMap);

	/** 회차 요약 */
	ErpMap selectMigSummary(Map<String, Object> paramMap);

	/** 신규 회차 = MAX+1 */
	int selectNewMigSeq(Map<String, Object> paramMap);

	int insertMig(Map<String, Object> saveData);
	int updateMig(Map<String, Object> saveData);
	int deleteMig(Map<String, Object> saveData);

	/** 검증 결과 반영 */
	int updateMigValid(Map<String, Object> saveData);

	/** 이관 완료 표시 */
	int updateMigDone(Map<String, Object> saveData);

	/** 같은 회차 안의 교인번호 중복 수 (자기 행 제외) */
	int selectDupInMig(Map<String, Object> paramMap);

	/** 기존 거래처(교인) 존재 여부 */
	Map<String, Object> selectCustCheck(Map<String, Object> paramMap);

	/** 후원자 행 존재 여부 */
	Map<String, Object> selectSponsorCheck(Map<String, Object> paramMap);

	/** 교구명 → 교구코드 */
	String selectParishCdByNm(Map<String, Object> paramMap);

	/** 코드명 → 코드 (classCd, comcdNm) */
	String selectCodeByNm(Map<String, Object> paramMap);

	/** 덮어쓰기 : CMM_CUST 기본 항목 */
	int updateCustBasic(Map<String, Object> saveData);

	/** 덮어쓰기 : CHM_MEMBER_EXT MERGE */
	int mergeMemberExt(Map<String, Object> saveData);
}
