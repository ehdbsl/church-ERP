package com.vmerp.business.chm.parish_mgm.visit_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 심방·상담 일지 (ORG-04, REQ-ORG-F-004)
 * 좌 : 일지 목록 그리드(기간·유형·담당·교인)  우 : 폼(vm-grid-form-id)
 * PRIVATE_YN='1' 행의 내용은 담당 교역자(로그인 사번) 또는 목회실 권한일 때만 노출 (서비스에서 마스킹)
 * TODO: 인쇄
 */
@RestController
@RequestMapping("/chm/visitReg")
public class VisitRegController {

	@Autowired VisitRegService service;

	/** 일지 목록 (+내용, 비공개 마스킹) */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 저장 : add/edit/remove */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
