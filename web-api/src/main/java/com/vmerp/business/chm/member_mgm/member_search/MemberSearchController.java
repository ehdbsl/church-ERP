package com.vmerp.business.chm.member_mgm.member_search;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 교인 조회·검색 (MBR-04, REQ-MBR-F-004/007)
 * fim/spns-mgm/sponsor-search(후원자조회)에 교구(하위 포함)·직분·상태·연령 조건을 더한 교인 전용 조회.
 * 더블클릭 → 교인 등록(member-reg) 이동, 선택 교인 → 알림톡 발송(msgSendReg) 대상 전달.
 */
@RestController
@RequestMapping("/chm/memberSearch")
public class MemberSearchController {

	@Autowired MemberSearchService service;

	/** 교인 목록 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 요약 : 조회 결과·정식교인·새가족·제외(이명·별세·탈퇴) 건수 */
	@PostMapping("/querySummary")
	public Map<String, Object> querySummary(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.querySummary(paramMap));
	}
}
