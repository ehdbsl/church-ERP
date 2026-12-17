package com.vmerp.business.chm.member_mgm.member_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface MemberRegMapper {

	/** 교인 1건 : CMM_CUST_SPONSOR + CMM_CUST + CHM_MEMBER_EXT */
	ErpMap selectMember(Map<String, Object> paramMap);

	/** 교인 확장 존재 여부 */
	Map<String, Object> selectMemberExtCheck(Map<String, Object> paramMap);

	/** 가족(세대) 목록 : 같은 FAMILY_ID */
	List<ErpMap> selectFamilyList(Map<String, Object> paramMap);

	/** 직분 이력 */
	List<ErpMap> selectPositionHistList(Map<String, Object> paramMap);

	int insertMemberExt(Map<String, Object> saveData);
	int updateMemberExt(Map<String, Object> saveData);

	int insertPositionHist(Map<String, Object> saveData);
	int updatePositionHist(Map<String, Object> saveData);
	int deletePositionHist(Map<String, Object> saveData);

	/** 직분 이력 중 현재(종료일 없음) 직분으로 CHM_MEMBER_EXT.POSITION_CD 동기화 */
	int updateCurrentPosition(Map<String, Object> paramMap);
}
