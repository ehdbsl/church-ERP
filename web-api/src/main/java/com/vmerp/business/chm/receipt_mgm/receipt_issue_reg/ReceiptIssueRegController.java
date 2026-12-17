package com.vmerp.business.chm.receipt_mgm.receipt_issue_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 기부금영수증 발급·일괄 발급 (RCT-03, REQ-RCT-F-001/003)
 * 세대주(FAMILY_ID) 기준 연간 헌금 합산(RECEIPT_YN='1' 종류) → CHM_RECEIPT 생성·발송 상태
 * Author: church ERP
 */
@RestController
@RequestMapping("/chm/receiptIssueReg")
public class ReceiptIssueRegController {

	@Autowired ReceiptIssueRegService service;

	/** 발급 대상 (귀속연도·교구·발급상태) */
	@PostMapping("/queryTarget")
	public Map<String, Object> queryTarget(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryTarget(paramMap));
	}

	/** KPI : 발급 대상·생성 완료·발송 완료·수령 방식별 */
	@PostMapping("/queryKpi")
	public Map<String, Object> queryKpi(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryKpi(paramMap));
	}

	/** 선택/일괄 생성 : custCdList → CHM_RECEIPT MERGE (영수증 번호 채번) */
	@PostMapping("/issue")
	public int issue(@RequestBody Map<String, Object> paramMap) {
		return service.issue(paramMap);
	}

	/** 알림톡·메일 발송 : ISSUE_ST '30' (실제 발송 API 는 TODO) */
	@PostMapping("/send")
	public int send(@RequestBody Map<String, Object> paramMap) {
		return service.send(paramMap);
	}
}
