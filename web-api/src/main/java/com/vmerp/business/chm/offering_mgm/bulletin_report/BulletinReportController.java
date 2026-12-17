package com.vmerp.business.chm.offering_mgm.bulletin_report;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 주보용 헌금 집계표 (DON-09, REQ-DON-F-009)
 * 주차·종류 집계, 명단 마스킹, 전주 대비, 연초 누적. 양식 CHM026 (A 명단 / B 합계만)
 * Author: church ERP
 */
@RestController
@RequestMapping("/chm/bulletinReport")
public class BulletinReportController {

	@Autowired BulletinReportService service;

	/** 연도의 주차 목록 (일요일 시작) */
	@PostMapping("/queryWeeks")
	public Map<String, Object> queryWeeks(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryWeeks(paramMap));
	}

	/** 종류별 합계·전주 대비·명단·누적 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}
}
