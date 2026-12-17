package com.vmerp.business.chm.comm_mgm.event_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 교회 행사·일정 관리 (COM-05, REQ-COM-F-005)
 * 월 달력 + 일정 상세 폼 + 이번 주 일정. CHM_EVENT CRUD.
 * D-1 알림톡 자동 발송(ALARM_YN)은 배치 TODO.
 */
@RestController
@RequestMapping("/chm/eventReg")
public class EventRegController {

	@Autowired EventRegService service;

	/** 부서 콤보 (CHM_DEPT, 화면 전용) */
	@PostMapping("/queryDepts")
	public Map<String, Object> queryDepts(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryDepts(paramMap));
	}

	/** 해당 월 일정 목록 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 이번 주(일~토) 일정 */
	@PostMapping("/queryWeek")
	public Map<String, Object> queryWeek(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryWeek(paramMap));
	}

	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}
}
