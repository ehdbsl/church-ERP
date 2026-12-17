package com.vmerp.business.chm.parish_mgm.visit_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface VisitRegMapper {

	List<ErpMap> selectVisitList(Map<String, Object> paramMap);

	ErpMap selectVisit(Map<String, Object> paramMap);

	int insertVisit(Map<String, Object> saveData);
	int updateVisit(Map<String, Object> saveData);
	int deleteVisit(Map<String, Object> saveData);

	/** 삭제 시 CHM_ABSENT.VISIT_SEQ 연결 해제 */
	int updateAbsentUnlink(Map<String, Object> saveData);
}
