package com.vmerp.business.chm.member_mgm.position_hist_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 직분 임명·변경 이력 (MBR-05, REQ-MBR-F-005)
 * CHM_POSITION_HIST 를 전 교인 대상으로 조회·편집한다.
 * 임명 등록 시 같은 교인의 이전 현재직분(TO_DT 없음)은 임명일 전날로 자동 종료하고
 * CHM_MEMBER_EXT.POSITION_CD 를 현재 직분으로 동기화한다.
 */
@RestController
@RequestMapping("/chm/positionHistReg")
public class PositionHistRegController {

	@Autowired PositionHistRegService service;

	/** 직분 이력 목록 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 저장 : add/edit/remove + 이전 직분 종료 + 현재 직분 동기화 */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
