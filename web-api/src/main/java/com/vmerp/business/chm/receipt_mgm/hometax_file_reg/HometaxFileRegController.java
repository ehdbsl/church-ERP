package com.vmerp.business.chm.receipt_mgm.hometax_file_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 홈택스 연말정산 간소화 제출 파일 (RCT-04, REQ-RCT-F-004/005)
 * 세대주 합산 대상 추출·검증 → 고정길이 텍스트 생성(문자열 반환, 프론트 Blob 다운로드) → CHM_HOMETAX_FILE 이력
 * Author: church ERP
 */
@RestController
@RequestMapping("/chm/hometaxFileReg")
public class HometaxFileRegController {

	@Autowired HometaxFileRegService service;

	/** 제출 대상 + 검증 결과 */
	@PostMapping("/queryTarget")
	public Map<String, Object> queryTarget(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryTarget(paramMap));
	}

	/** 제출 파일 생성 : 검증 통과 행으로 고정길이 레코드 조립 + 이력 INSERT. {fileNm, submitSeq, rowCnt, totalAmt, errCnt, content} */
	@PostMapping("/generate")
	public Map<String, Object> generate(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.generate(paramMap));
	}

	/** 제출 이력 */
	@PostMapping("/queryHistory")
	public Map<String, Object> queryHistory(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.queryHistory(paramMap));
	}

	/** 홈택스 제출 완료 표시 (SUBMIT_ST '20') */
	@PostMapping("/complete")
	public int complete(@RequestBody Map<String, Object> paramMap) {
		return service.complete(paramMap);
	}
}
