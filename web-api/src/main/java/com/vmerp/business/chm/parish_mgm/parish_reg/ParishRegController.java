package com.vmerp.business.chm.parish_mgm.parish_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 교구·구역·셀 편성 (REQ-ORG-F-001)
 * 좌: CHM_PARISH 트리(vm-tree)  우: 선택 노드(하위 포함) 소속 교인 그리드 + 일괄 이동
 */
@RestController
@RequestMapping("/chm/parishReg")
public class ParishRegController {

	@Autowired ParishRegService service;

	/** 교구 트리 전체 (vm-tree 평면 목록) */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 트리 저장 (add/edit/remove) */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}

	/** 선택 노드(하위 포함) 소속 교인 */
	@PostMapping("/queryMember")
	public Map<String, Object> queryMember(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryMember(paramMap));
	}

	/** 교인 일괄 이동 : custCdList → toParishCd */
	@PostMapping("/moveMember")
	public Map<String, Object> moveMember(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.moveMember(paramMap));
	}
}
