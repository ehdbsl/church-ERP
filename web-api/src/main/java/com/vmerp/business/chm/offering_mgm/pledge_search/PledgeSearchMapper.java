package com.vmerp.business.chm.offering_mgm.pledge_search;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface PledgeSearchMapper {

	/** 진척 조회 (familySumYn '1' 이면 FAMILY_ID 로 그룹) */
	List<ErpMap> selectPledgeProgressList(Map<String, Object> paramMap);

	/** 작정 등록 그리드 */
	List<ErpMap> selectPledgeList(Map<String, Object> paramMap);

	ErpMap selectPledgeCheck(Map<String, Object> paramMap);

	int selectMemberCount(Map<String, Object> paramMap);

	int insertPledge(Map<String, Object> saveData);
	int updatePledge(Map<String, Object> saveData);
	int deletePledge(Map<String, Object> saveData);
}
