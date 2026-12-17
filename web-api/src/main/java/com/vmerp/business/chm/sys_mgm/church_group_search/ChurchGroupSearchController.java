package com.vmerp.business.chm.sys_mgm.church_group_search;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 노회·교단 다중 교회 조회 (SYS-06, REQ-SYS-F-006)
 * CHM_CHURCH_GROUP(노회) × CHM_GROUP_SUMMARY(교회별 연간 요약) × CHM_CORP_PROFILE(교회명·담임).
 * 회사별 데이터 격리는 유지하고 집계값만 그룹 권한(노회 사무국 계정 또는 소속 교회)으로 노출.
 */
@RestController
@RequestMapping("/chm/churchGroupSearch")
public class ChurchGroupSearchController {

	@Autowired ChurchGroupSearchService service;

	/** 그룹 콤보 (CHM_CHURCH_GROUP 전체, 화면 전용) */
	@PostMapping("/queryGroups")
	public Map<String, Object> queryGroups(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryGroups(paramMap));
	}

	/** 교회별 요약 그리드 (권한 검증 포함) */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** KPI : 교회수 / 재적 합 / 헌금 합 / 결산 제출 n/m */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}

	/** 현재 회사의 당년 요약을 집계해 CHM_GROUP_SUMMARY MERGE (배치 대용) */
	@PostMapping("/summarize")
	public Map<String, Object> summarize(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.summarize(paramMap));
	}
}
