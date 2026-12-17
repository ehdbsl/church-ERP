package com.vmerp.business.chm.member_mgm.member_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 교인 등록 (REQ-MBR-F-001/002/003/005)
 * fim/spns-mgm/sponsor-reg(후원자등록)를 교인 용어로 확장한 화면.
 * CMM_CUST(거래처) + CMM_CUST_SPONSOR(후원자, CUST_DIV='41') + CHM_MEMBER_EXT(교인 확장)
 */
@RestController
@RequestMapping("/chm/memberReg")
public class MemberRegController {

	@Autowired MemberRegService service;

	/** 교인 기본+확장 정보 1건 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 가족(세대) 목록 */
	@PostMapping("/queryFamily")
	public Map<String, Object> queryFamily(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryFamily(paramMap));
	}

	/** 직분 이력 목록 */
	@PostMapping("/queryPosition")
	public Map<String, Object> queryPosition(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryPosition(paramMap));
	}

	/** 저장 : 거래처 + 후원자 + 교인확장 + 직분이력 */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}

	/** 교인코드 자동채번 (거래처코드 채번 공유) */
	@PostMapping("/getNewCustCd")
	public Map<String, Object> getNewCustCd(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.getNewCustCd(paramMap));
	}
}
