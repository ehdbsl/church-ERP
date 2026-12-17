package com.vmerp.business.chm.offering_mgm.offering_quick_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 헌금 봉투 빠른 입력 (REQ-DON-F-004, REQ-SYS-NF-005)
 * 헌금 원장은 FIM_SUPPORT_RECEIVE(SUPPORT_TP='1', 후원금)를 그대로 쓰고
 * 헌금종류·예배·봉투·주차는 CHM_OFFERING(1:1)에 둔다. 전표는 주차 마감 때 일괄 생성(SLIP_NO NULL).
 */
@RestController
@RequestMapping("/chm/offeringQuickReg")
public class OfferingQuickRegController {

	@Autowired OfferingQuickRegService service;

	/** 헌금일·예배·묶음 기준 입력 내역 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 종류별 소계 + 건수·합계·미매칭 */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}

	/** 교인 자동완성 : 코드·성명 일부 → 후보 목록 (동명이인 구분용 교구·생년) */
	@PostMapping("/queryMember")
	public Map<String, Object> queryMember(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryMember(paramMap));
	}

	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
