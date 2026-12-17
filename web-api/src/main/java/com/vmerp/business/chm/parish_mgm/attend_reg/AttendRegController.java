package com.vmerp.business.chm.parish_mgm.attend_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 예배별 출석 입력 (REQ-ORG-F-002)
 * 예배일+예배코드+교구 기준으로 소속 교인 전원을 그리드로 펼치고 출석 여부를 토글 저장한다.
 * 저장은 그리드 전체 행을 CHM_ATTEND 에 MERGE (QR 체크인 API 가 적재한 행도 같은 테이블).
 */
@RestController
@RequestMapping("/chm/attendReg")
public class AttendRegController {

	@Autowired AttendRegService service;

	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 요약 : 대상·출석·QR·장기결석 후보 */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}

	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
