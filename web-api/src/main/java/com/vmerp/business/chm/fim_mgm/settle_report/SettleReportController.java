package com.vmerp.business.chm.fim_mgm.settle_report;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 수입·지출 결산서 (공동의회 보고) (FIM-07, REQ-FIM-F-007)
 * CHM_SETTLE_ITEM(서식별 보고 과목) × CHM_SETTLE_AMT(연도별 예산·결산) → 수입부/지출부 + 차기 이월금.
 * 결산액 집계는 헌금 원장(FIM_SUPPORT_RECEIVE∘CHM_OFFERING_TP.ACCT_CD)으로 수입부만, 지출부(FIM_SLIP)는 TODO.
 */
@RestController
@RequestMapping("/chm/settleReport")
public class SettleReportController {

	@Autowired SettleReportService service;

	/** 수입부·지출부·합계·차기 이월금 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 결산액 집계 → CHM_SETTLE_AMT MERGE (수입부) */
	@PostMapping("/aggregate")
	public Map<String, Object> aggregate(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.aggregate(paramMap));
	}

	/** 예산·결산 금액 직접 편집 저장 */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
