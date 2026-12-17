package com.vmerp.business.chm.member_mgm.newcomer_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 새가족 등록·정착 관리 (MBR-06, REQ-MBR-F-006)
 * CHM_MEMBER_EXT.MEMBER_ST='10'(새가족) 교인 + CHM_NEWCOMER_STEP 4단계(피벗 step10Dt~step40Dt) + NEWCOMER_ST(CHM012)
 * 단계 완료일 그리드 편집 → CHM_NEWCOMER_STEP MERGE, 정식교인 전환 → MEMBER_ST '20' / NEWCOMER_ST '50' / NEWCOMER_STEP '40'
 */
@RestController
@RequestMapping("/chm/newcomerReg")
public class NewcomerRegController {

	@Autowired NewcomerRegService service;

	/** 새가족 명단 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** KPI 4개 : 기간 새가족·교육 진행중·정착 완료(전환)·보류 */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}

	/** 저장 : 단계 완료일·담당·상태·비고 */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}

	/** 정식교인 전환 : custCdList */
	@PostMapping("/convert")
	public Map<String, Object> convert(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.convert(paramMap));
	}
}
