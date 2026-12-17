package com.vmerp.business.chm.parish_mgm.dept_member_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 부서·기관 소속 관리 (ORG-05, REQ-ORG-F-005)
 * 좌 : CHM_DEPT 트리(vm-tree, PR_CHM_DEPT_CD)  우 : 부서 폼 + 소속 교인 그리드(CHM_DEPT_MEMBER, 다대다)
 * 기준연도 조건 : FR_DT <= 연말 AND (TO_DT IS NULL OR TO_DT >= 연초)
 */
@RestController
@RequestMapping("/chm/deptMemberReg")
public class DeptMemberRegController {

	@Autowired DeptMemberRegService service;

	/** 부서 트리 (평면 목록 + 기준연도 소속 인원) */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 저장 : 트리(treeData) + 소속 교인(memberData) */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}

	/** 선택 부서(하위 포함) 소속 교인 */
	@PostMapping("/queryMember")
	public Map<String, Object> queryMember(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryMember(paramMap));
	}
}
