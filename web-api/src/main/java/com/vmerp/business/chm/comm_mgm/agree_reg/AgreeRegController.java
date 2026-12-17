package com.vmerp.business.chm.comm_mgm.agree_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 수신동의·거부 관리 (COM-04, REQ-COM-F-004)
 * 교인별 알림톡/SMS·광고성·이메일 동의를 그리드에서 편집 → CHM_MEMBER_EXT 갱신 + 변경 채널마다 CHM_AGREE_HIST 이력.
 */
@RestController
@RequestMapping("/chm/agreeReg")
public class AgreeRegController {

	@Autowired AgreeRegService service;

	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** KPI : 전체 교인·알림톡 동의·광고 동의·수신 거부 */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}

	/** 선택 교인 동의 이력 */
	@PostMapping("/queryHist")
	public Map<String, Object> queryHist(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryHist(paramMap));
	}

	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
