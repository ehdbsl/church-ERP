package com.vmerp.business.chm.parish_mgm.absent_search;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface AbsentSearchMapper {

	/** 기준일·주수 기준 집계 → CHM_ABSENT MERGE (처리상태는 유지) */
	int mergeAbsent(Map<String, Object> paramMap);

	/** 기준일에 더 이상 해당하지 않는 미처리 행 정리 (출석 재개) */
	int deleteAbsentResumed(Map<String, Object> paramMap);

	List<ErpMap> selectAbsentList(Map<String, Object> paramMap);

	ErpMap selectAbsent(Map<String, Object> paramMap);

	/** 처리상태·조치·비고 */
	int updateAbsent(Map<String, Object> saveData);

	/** 심방일지 신규 (VISIT_SEQ selectKey) */
	int insertVisit(Map<String, Object> saveData);

	/** CHM_ABSENT.VISIT_SEQ 연결 + PROC_ST '30' */
	int updateAbsentVisit(Map<String, Object> saveData);
}
