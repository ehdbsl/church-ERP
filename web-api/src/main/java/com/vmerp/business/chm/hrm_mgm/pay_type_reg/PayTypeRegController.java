package com.vmerp.business.chm.hrm_mgm.pay_type_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 종교인 소득 급여 유형 (HRM-02, REQ-HRM-F-002/005)
 * CMM_EMP × CHM_PAY_TYPE(적용 시작일 기준 현재 유형) × CHM_PAY_MONTH(귀속연월 금액·세액)
 * 종교인(기타소득) 필요경비 공제 간이세액 재계산 / 근로소득은 간이세액표 TODO.
 */
@RestController
@RequestMapping("/chm/payTypeReg")
public class PayTypeRegController {

	@Autowired PayTypeRegService service;

	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** KPI : 종교인 N명 / 직원 N명 / 급여총액 / 원천세합계 */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}

	/** 그리드 금액 편집 → 간이세액 재계산 → CHM_PAY_MONTH MERGE */
	@PostMapping("/recalc")
	public int recalc(@RequestBody Map<String, Object> saveData) {
		return service.recalc(saveData);
	}

	/** 표준 [저장] = 재계산 저장 */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.recalc(saveData);
	}

	/** 우측 폼 : 선택 사원 급여유형 설정 (CHM_PAY_TYPE INSERT/UPDATE) */
	@PostMapping("/savePayType")
	public int savePayType(@RequestBody Map<String, Object> saveData) {
		return service.savePayType(saveData);
	}
}
