package com.vmerp.business.chm.offering_mgm.offering_tp_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface OfferingTpRegMapper {

	List<ErpMap> selectOfferingTpList(Map<String, Object> paramMap);

	ErpMap selectOfferingTpCheck(Map<String, Object> paramMap);

	/** CHM_OFFERING 사용 건수 (삭제 가능 여부) */
	int selectOfferingUseCount(Map<String, Object> paramMap);

	int insertOfferingTp(Map<String, Object> saveData);
	int updateOfferingTp(Map<String, Object> saveData);
	int deleteOfferingTp(Map<String, Object> saveData);

	/** TPL_CHURCH 표준 코드 → 현재 회사 (없는 코드만) */
	int insertStandardOfferingTp(Map<String, Object> paramMap);
}
