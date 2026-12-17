package com.vmerp.business.chm.offering_mgm.bulletin_report;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface BulletinReportMapper {

	/** 주차 종류별 합계 (주보 집계 대상 BULLETIN_YN='1') */
	List<ErpMap> selectWeekByType(Map<String, Object> paramMap);

	/** 주차 종류별 명단 (마스킹 성명, 메모) */
	List<ErpMap> selectWeekNameList(Map<String, Object> paramMap);

	/** 연초~해당 주차 누적 합계 */
	ErpMap selectYearCum(Map<String, Object> paramMap);

	/** 교회 프로필 (교회명·전화) */
	ErpMap selectCorpProfile(Map<String, Object> paramMap);
}
