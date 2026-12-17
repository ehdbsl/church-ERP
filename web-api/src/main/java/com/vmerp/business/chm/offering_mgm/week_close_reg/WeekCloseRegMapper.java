package com.vmerp.business.chm.offering_mgm.week_close_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface WeekCloseRegMapper {

	/** 연도의 마감 헤더 목록 (주차 콤보 마감여부 표시용) */
	List<ErpMap> selectWeekCloseListByYear(Map<String, Object> paramMap);

	ErpMap selectWeekClose(Map<String, Object> paramMap);

	List<ErpMap> selectWeekCloseDtl(Map<String, Object> paramMap);

	/** CHM_OFFERING + FIM_SUPPORT_RECEIVE 종류별 집계 (DTL 없을 때 초기값·검증 시 재집계) */
	List<ErpMap> selectOfferingAggregate(Map<String, Object> paramMap);

	/** 체크리스트 : 건수·묶음 수·미매칭 수·CMS 미처리 수 */
	ErpMap selectChecklist(Map<String, Object> paramMap);

	int insertWeekClose(Map<String, Object> saveData);

	int mergeWeekCloseDtl(Map<String, Object> saveData);

	int updateWeekCloseConfirm(Map<String, Object> saveData);

	int updateWeekCloseYn(Map<String, Object> saveData);
}
