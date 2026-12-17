package com.vmerp.business.chm.offering_mgm.offering_quick_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface OfferingQuickRegMapper {

	List<ErpMap> selectOfferingList(Map<String, Object> paramMap);

	ErpMap selectOfferingTotal(Map<String, Object> paramMap);

	List<ErpMap> selectOfferingByType(Map<String, Object> paramMap);

	List<ErpMap> selectMemberCandidate(Map<String, Object> paramMap);

	/** 교인 1건 (후원자 속성 : SPONSOR_TP 등) */
	ErpMap selectMemberOne(Map<String, Object> paramMap);

	/** 헌금종류 → 계정·후원금품유형 매핑 */
	ErpMap selectOfferingTp(Map<String, Object> paramMap);

	/** 해당 주차 마감 여부 */
	String selectWeekCloseYn(Map<String, Object> paramMap);

	int insertFimSupportReceive(Map<String, Object> saveData);
	int updateFimSupportReceive(Map<String, Object> saveData);
	int deleteFimSupportReceive(Map<String, Object> saveData);

	int insertChmOffering(Map<String, Object> saveData);
	int updateChmOffering(Map<String, Object> saveData);
	int deleteChmOffering(Map<String, Object> saveData);
}
