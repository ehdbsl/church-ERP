package com.vmerp.business.chm.sys_mgm.church_group_search;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface ChurchGroupSearchMapper {

	/** 그룹 콤보 CODE/NAME */
	List<ErpMap> selectGroupCombo(Map<String, Object> paramMap);

	/** 그룹 조회 권한 : 관리자 계정 또는 소속 회사 (1 이상이면 허용) */
	int selectGroupAuthCount(Map<String, Object> paramMap);

	/** 교회별 요약 그리드 */
	List<ErpMap> selectGroupChurchList(Map<String, Object> paramMap);

	/** KPI */
	ErpMap selectGroupSummary(Map<String, Object> paramMap);

	/** 현재 회사 당년 집계 (교인·출석·헌금·영수증·CMS·결산) */
	ErpMap selectCorpYearSummary(Map<String, Object> paramMap);

	/** CHM_GROUP_SUMMARY MERGE */
	int mergeGroupSummary(Map<String, Object> saveData);
}
