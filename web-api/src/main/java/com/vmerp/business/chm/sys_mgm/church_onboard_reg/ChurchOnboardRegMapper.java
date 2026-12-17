package com.vmerp.business.chm.sys_mgm.church_onboard_reg;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface ChurchOnboardRegMapper {

	/** 교회 프로필 1건 */
	ErpMap selectCorpProfile(Map<String, Object> paramMap);

	/** 프로필 MERGE */
	int mergeCorpProfile(Map<String, Object> saveData);

	/** 템플릿 건수 : 헌금종류 / 교구 / CHM 공통코드 / 대상 회사 기존 건수 */
	ErpMap selectTemplateCounts(Map<String, Object> paramMap);

	/** 템플릿 → 대상 회사 헌금종류 복사 (없는 것만) */
	int insertOfferingTpFromTpl(Map<String, Object> saveData);

	/** 템플릿 → 대상 회사 교구 복사 (없는 것만, 상위 관계 유지) */
	int insertParishFromTpl(Map<String, Object> saveData);
}
