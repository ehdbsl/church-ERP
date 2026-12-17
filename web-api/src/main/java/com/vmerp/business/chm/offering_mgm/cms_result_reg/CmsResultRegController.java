package com.vmerp.business.chm.offering_mgm.cms_result_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - CMS 출금 결과 → 헌금 자동 생성 (CMS-03, REQ-CMS-F-003/004)
 * CHM_CMS_RESULT(출금 결과) ↔ CHM_CMS_PLEDGE(약정) 계좌 매칭 → FIM_SUPPORT_RECEIVE + CHM_OFFERING 생성
 * Author: church ERP
 */
@RestController
@RequestMapping("/chm/cmsResultReg")
public class CmsResultRegController {

	@Autowired CmsResultRegService service;

	/** 출금일·파일·매칭상태 목록 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** KPI : 출금 성공 건수·금액, 생성 완료, 미매칭, 실패 */
	@PostMapping("/queryKpi")
	public Map<String, Object> queryKpi(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryKpi(paramMap));
	}

	/** 출금일의 결과 파일 목록 (콤보) */
	@PostMapping("/queryFiles")
	public Map<String, Object> queryFiles(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryFiles(paramMap));
	}

	/** 자동 매칭 : RESULT_CD '0000' 대기·미매칭 행을 약정 계좌로 매칭 */
	@PostMapping("/autoMatch")
	public Map<String, Object> autoMatch(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.autoMatch(paramMap));
	}

	/** 헌금 생성 : 매칭('20','30') 행 → FIM_SUPPORT_RECEIVE + CHM_OFFERING */
	@PostMapping("/createOffering")
	public Map<String, Object> createOffering(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.createOffering(paramMap));
	}

	/** 수동 처리 저장 (행 추가 / 교인·종류 지정 / 삭제) */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
