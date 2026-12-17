package com.vmerp.business.chm.offering_mgm.offering_tp_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 헌금 종류·목적 코드 관리 (DON-01, REQ-DON-F-001/002)
 * CHM_OFFERING_TP 그리드 CRUD + 표준 코드 세트(CORP_CD 'TPL_CHURCH') 복사
 * Author: church ERP
 */
@RestController
@RequestMapping("/chm/offeringTpReg")
public class OfferingTpRegController {

	@Autowired OfferingTpRegService service;

	/** 헌금 종류 목록 (사용여부·대분류) */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}

	/** 표준 코드 세팅 : 템플릿 회사(TPL_CHURCH)의 종류를 현재 회사에 없는 코드만 복사 */
	@PostMapping("/copyStandard")
	public int copyStandard(@RequestBody Map<String, Object> paramMap) {
		return service.copyStandard(paramMap);
	}
}
