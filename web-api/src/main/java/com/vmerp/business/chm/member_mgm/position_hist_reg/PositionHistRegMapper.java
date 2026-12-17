package com.vmerp.business.chm.member_mgm.position_hist_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface PositionHistRegMapper {

	/** 직분 이력 목록 (전 교인) */
	List<ErpMap> selectPositionHistList(Map<String, Object> paramMap);

	/** 교인 존재 확인 */
	Map<String, Object> selectMemberCheck(Map<String, Object> paramMap);

	int insertPositionHist(Map<String, Object> saveData);
	int updatePositionHist(Map<String, Object> saveData);
	int deletePositionHist(Map<String, Object> saveData);

	/** 같은 교인의 이전 현재직분(TO_DT 없음, 임명일이 더 이른 것)을 새 임명일 전날로 종료 */
	int updateClosePrevPosition(Map<String, Object> paramMap);

	/** 종료일 없는 최근 임명 → CHM_MEMBER_EXT.POSITION_CD (MemberRegMapper.updateCurrentPosition 복제) */
	int updateCurrentPosition(Map<String, Object> paramMap);
}
