package com.vmerp.business.chm.parish_mgm.attend_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface AttendRegMapper {

	List<ErpMap> selectAttendList(Map<String, Object> paramMap);

	ErpMap selectAttendSummary(Map<String, Object> paramMap);

	/** 출석 1건 MERGE (있으면 UPDATE, 없으면 INSERT) */
	int mergeAttend(Map<String, Object> saveData);
}
