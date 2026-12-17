package com.vmerp.business.chm.comm_mgm.event_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface EventRegMapper {

	List<ErpMap> selectDeptCombo(Map<String, Object> paramMap);

	/** 기간 내 일정 (월 / 주 공용) */
	List<ErpMap> selectEventList(Map<String, Object> paramMap);

	int insertEvent(Map<String, Object> saveData);
	int updateEvent(Map<String, Object> saveData);
	int deleteEvent(Map<String, Object> saveData);
}
