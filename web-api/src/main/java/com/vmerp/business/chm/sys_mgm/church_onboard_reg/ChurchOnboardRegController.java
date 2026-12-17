package com.vmerp.business.chm.sys_mgm.church_onboard_reg;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vmerp.common.util.ErpUtil;

/**
 * 교회 ERP - 교회별 회사코드 생성 (SaaS 온보딩) (SYS-01, REQ-SYS-F-001/002/004)
 * 5단계 위저드 : 1 교회정보 → 2 템플릿 선택 → 3 관리자·메뉴 → 4 초기 데이터 미리보기 → 5 생성 실행
 * CHM_CORP_PROFILE MERGE + 템플릿 회사(TPL_CHURCH)에서 CHM_OFFERING_TP / CHM_PARISH 복사.
 * 회사 마스터(CMM_CORP 등)·사용자·메뉴·계정과목·예산과목 복사는 표준 corp-create 재사용 TODO.
 */
@RestController
@RequestMapping("/chm/churchOnboardReg")
public class ChurchOnboardRegController {

	@Autowired ChurchOnboardRegService service;

	/** 교회 프로필 1건 (기존 진행 중 온보딩 불러오기) */
	@PostMapping("/query")
	public Map<String, Object> query(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.query(paramMap));
	}

	/** 단계 저장 : CHM_CORP_PROFILE MERGE (ONBOARD_ST 갱신) */
	@PostMapping("/saveProfile")
	public int saveProfile(@RequestBody Map<String, Object> saveData) {
		return service.saveProfile(saveData);
	}

	/** 4단계 : 복사될 초기 데이터 미리보기 (템플릿 건수) */
	@PostMapping("/previewCopy")
	public Map<String, Object> previewCopy(@RequestBody Map<String, Object> paramMap) {
		return ErpUtil.responseMap(service.previewCopy(paramMap));
	}

	/** 5단계 : 생성 실행 */
	@PostMapping("/execute")
	public Map<String, Object> execute(@RequestBody Map<String, Object> saveData) {
		return ErpUtil.responseMap(service.execute(saveData));
	}
}
