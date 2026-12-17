package com.vmerp.business.chm.comm_mgm.agree_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface AgreeRegMapper {

	/** 교인별 수신동의 목록 */
	List<ErpMap> selectAgreeList(Map<String, Object> paramMap);

	/** 교인 1건 현재 동의값 (변경 비교용) */
	ErpMap selectAgreeOne(Map<String, Object> paramMap);

	/** KPI */
	ErpMap selectAgreeSummary(Map<String, Object> paramMap);

	/** 동의 이력 */
	List<ErpMap> selectAgreeHistList(Map<String, Object> paramMap);

	/** CHM_MEMBER_EXT 동의 컬럼 UPDATE */
	int updateMemberAgree(Map<String, Object> saveData);

	/** CHM_AGREE_HIST INSERT (HIST_SEQ selectKey) */
	int insertAgreeHist(Map<String, Object> saveData);
}
