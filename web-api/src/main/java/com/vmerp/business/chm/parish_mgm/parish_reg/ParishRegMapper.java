package com.vmerp.business.chm.parish_mgm.parish_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface ParishRegMapper {

	List<ErpMap> selectParishList(Map<String, Object> paramMap);

	Map<String, Object> selectParishCheck(Map<String, Object> paramMap);

	int insertParish(Map<String, Object> saveData);
	int updateParish(Map<String, Object> saveData);
	int deleteParish(Map<String, Object> saveData);

	/** 하위 노드·소속 교인이 있으면 삭제 불가 */
	int selectChildCount(Map<String, Object> paramMap);
	int selectMemberCount(Map<String, Object> paramMap);

	List<ErpMap> selectParishMemberList(Map<String, Object> paramMap);

	int updateMemberParish(Map<String, Object> paramMap);
}
