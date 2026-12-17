package com.vmerp.business.chm.parish_mgm.absent_search;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 장기 결석자 자동 추출 (ORG-03, REQ-ORG-F-003)
 * extract : 기준일·결석 기준 주수로 CHM_ATTEND 를 집계해 CHM_ABSENT 에 MERGE (주 1회 배치 대용, 수동 실행)
 * query   : CHM_ABSENT 조회(기준일·주수·교구·처리상태), 그리드에서 처리상태·조치·비고 편집 저장
 * createVisit : 선택 행으로 CHM_VISIT 신규(심방, '장기결석 심방') + CHM_ABSENT.VISIT_SEQ 연결, PROC_ST '30'
 * TODO: 배치(batch-mgm) 주간 스케줄 등록, 알림톡 발송 연동
 */
@RestController
@RequestMapping("/chm/absentSearch")
public class AbsentSearchController {

	@Autowired AbsentSearchService service;

	/** 장기 결석자 추출 (집계 → CHM_ABSENT MERGE) */
	@PostMapping("/extract")
	public Map<String, Object> extract(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.extract(paramMap));
	}

	/** 장기 결석자 목록 */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 처리상태·조치·비고 저장 */
	@PostMapping("/save")
	public int save(@RequestBody Map<String, Object> saveData) {
		return service.save(saveData);
	}

	/** 심방 요청 생성 */
	@PostMapping("/createVisit")
	public Map<String, Object> createVisit(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.createVisit(paramMap));
	}
}
