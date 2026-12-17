package com.vmerp.business.chm.member_mgm.member_mig_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 교인 데이터 일괄 이관(엑셀) (MBR-09, REQ-MBR-F-009)
 * 흐름 : 회차 채번 → 그리드 붙여넣기/행추가로 CHM_MIG_MEMBER 적재(save)
 *       → 검증(validate : 교인번호 중복·성명/휴대폰 필수·교구명→PARISH_CD·직분명→POSITION_CD, VALID_ST·ERR_TXT 갱신)
 *       → 이관(execute : 정상·경고만 CMM_CUST/CMM_CUST_SPONSOR/CHM_MEMBER_EXT 생성, 중복은 DUP_ACTION_TP 10 덮어쓰기 / 20 건너뛰기)
 * TODO: 엑셀 파일 업로드 파싱(mig-mgm 재사용) 은 미구현. 현재는 그리드 입력(붙여넣기)만 지원.
 */
@RestController
@RequestMapping("/chm/memberMigReg")
public class MemberMigRegController {

	@Autowired MemberMigRegService service;

	/** 회차 검증 목록 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 회차 요약 : 업로드·정상·경고·오류·이관완료 */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}

	/** 신규 회차 채번 */
	@PostMapping("/getNewMigSeq")
	public Map<String, Object> getNewMigSeq(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.getNewMigSeq(paramMap));
	}

	/** 그리드 add/edit/remove → CHM_MIG_MEMBER */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}

	/** 검증 */
	@PostMapping("/validate")
	public Map<String, Object> validate(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.validate(paramMap));
	}

	/** 이관 실행 */
	@PostMapping("/execute")
	public Map<String, Object> execute(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.execute(paramMap));
	}
}
