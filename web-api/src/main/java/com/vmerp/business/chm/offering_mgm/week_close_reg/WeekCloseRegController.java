package com.vmerp.business.chm.offering_mgm.week_close_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 헌금 주차 마감 (DON-05, REQ-DON-F-005/009)
 * CHM_WEEK_CLOSE(헤더) + CHM_WEEK_CLOSE_DTL(종류별 대사). 주차 = 일요일 시작.
 * Author: church ERP
 */
@RestController
@RequestMapping("/chm/weekCloseReg")
public class WeekCloseRegController {

	@Autowired WeekCloseRegService service;

	/** 연도의 주차 목록 (일요일 시작, FR_DT/TO_DT, 마감여부) */
	@PostMapping("/queryWeeks")
	public Map<String, Object> queryWeeks(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryWeeks(paramMap));
	}

	/** 헤더 + 종류별 대사 + 체크리스트 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 대사 검증 : 실물·입금 합계 저장, 차액 계산 */
	@PostMapping("/verify")
	public int verify(@RequestBody Map<String, Object> saveData) {
		return service.verify(saveData);
	}

	/** 마감 실행 : 차액 0 + 미매칭 0 검증 후 CLOSE_YN '1' */
	@PostMapping("/close")
	public int close(@RequestBody Map<String, Object> paramMap) {
		return service.close(paramMap);
	}

	/** 마감 해제 (권한자) */
	@PostMapping("/reopen")
	public int reopen(@RequestBody Map<String, Object> paramMap) {
		return service.reopen(paramMap);
	}
}
