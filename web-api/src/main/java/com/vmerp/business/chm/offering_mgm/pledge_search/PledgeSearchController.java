package com.vmerp.business.chm.offering_mgm.pledge_search;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 작정(약정) 헌금 진척 조회 (DON-08, REQ-DON-F-008)
 * CHM_PLEDGE + 납입 누계(FIM_SUPPORT_RECEIVE ∘ CHM_OFFERING, 같은 연도·교인·헌금종류)
 * Author: church ERP
 */
@RestController
@RequestMapping("/chm/pledgeSearch")
public class PledgeSearchController {

	@Autowired PledgeSearchService service;

	/** 교인별(가족합산 시 세대별) 작정 대비 납입 + KPI */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 작정 등록 그리드 (연도) */
	@PostMapping("/queryPledge")
	public Map<String, Object> queryPledge(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryPledge(paramMap));
	}

	/** 작정 등록 저장 (add/edit/remove) */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
