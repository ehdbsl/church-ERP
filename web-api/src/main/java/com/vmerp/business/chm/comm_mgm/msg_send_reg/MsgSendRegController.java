package com.vmerp.business.chm.comm_mgm.msg_send_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 교인·교구·부서 대상 알림톡·SMS 발송 (COM-01, REQ-COM-F-001/004)
 * ① 대상 추출(조건 조합 + 제외 규칙) → ② 메시지 작성(치환·예약) → ③ 발송 이력
 * 실제 알림톡·SMS API 호출은 미연동 : CHM_MSG_SEND / CHM_MSG_SEND_DTL 적재 + SEND_ST '10' 대기까지.
 */
@RestController
@RequestMapping("/chm/msgSendReg")
public class MsgSendRegController {

	@Autowired MsgSendRegService service;

	/** 부서 콤보 (CHM_DEPT, 화면 전용) */
	@PostMapping("/queryDepts")
	public Map<String, Object> queryDepts(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryDepts(paramMap));
	}

	/** ① 대상 추출 : 목록 + 요약 count */
	@PostMapping("/extractTarget")
	public Map<String, Object> extractTarget(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.extractTarget(paramMap));
	}

	/** ② 발송(예약) 등록 : 발송 마스터 + 대상별 상세 적재 */
	@PostMapping("/send")
	public Map<String, Object> send(@RequestBody Map<String, Object> saveData) {
		return ErpUtil.responseMap(service.send(saveData));
	}

	/** ③ 발송 이력 */
	@PostMapping("/queryHistory")
	public Map<String, Object> queryHistory(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryHistory(paramMap));
	}

	/** ③ 발송 이력 상세(대상별 결과) */
	@PostMapping("/queryHistoryDtl")
	public Map<String, Object> queryHistoryDtl(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryHistoryDtl(paramMap));
	}
}
