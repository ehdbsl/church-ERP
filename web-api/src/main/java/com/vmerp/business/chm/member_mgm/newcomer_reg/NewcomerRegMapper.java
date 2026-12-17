package com.vmerp.business.chm.member_mgm.newcomer_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface NewcomerRegMapper {

	/** 새가족 명단 + 단계 완료일 피벗 */
	List<ErpMap> selectNewcomerList(Map<String, Object> paramMap);

	/** KPI */
	ErpMap selectNewcomerSummary(Map<String, Object> paramMap);

	/** 새가족 여부 확인 (MEMBER_ST='10') */
	Map<String, Object> selectNewcomerCheck(Map<String, Object> paramMap);

	/** 단계 완료일 MERGE (stepCd, stepDt) */
	int mergeNewcomerStep(Map<String, Object> saveData);

	/** 단계 완료일 삭제 (날짜 비움) */
	int deleteNewcomerStep(Map<String, Object> saveData);

	/** CHM_MEMBER_EXT : 관리상태·담당·비고·현재 단계 */
	int updateNewcomerExt(Map<String, Object> saveData);

	/** 정식교인 전환 */
	int updateConvertMember(Map<String, Object> paramMap);
}
