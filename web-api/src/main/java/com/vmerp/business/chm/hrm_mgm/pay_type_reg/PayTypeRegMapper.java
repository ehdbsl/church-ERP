package com.vmerp.business.chm.hrm_mgm.pay_type_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface PayTypeRegMapper {

	/** 급여 유형별 대상자 : 사원 + 현재 적용 급여유형 + 귀속연월 금액 */
	List<ErpMap> selectPayTypeList(Map<String, Object> paramMap);

	/** KPI */
	ErpMap selectPaySummary(Map<String, Object> paramMap);

	/** 사원 1명의 귀속월 기준 적용 급여유형 */
	ErpMap selectCurrentPayType(Map<String, Object> paramMap);

	/** 급여유형 존재 여부 (EMP_NO + APPLY_FR_DT) */
	ErpMap selectPayTypeOne(Map<String, Object> paramMap);

	int insertPayType(Map<String, Object> saveData);
	int updatePayType(Map<String, Object> saveData);

	/** 귀속연월 급여·세액 MERGE */
	int mergePayMonth(Map<String, Object> saveData);
}
