package com.vmerp.business.chm.sys_mgm.church_onboard_reg;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

/**
 * 교회 온보딩 서비스.
 * 템플릿 회사코드 기본값 'TPL_CHURCH' (CHM_OFFERING_TP / CHM_PARISH 표준 세트를 담아 둔 회사).
 * CHM_CORP_PROFILE 은 회사 자체가 키이므로 세션 회사코드 격리 대상이 아니다 (SaaS 관리자 화면).
 */
@Service
public class ChurchOnboardRegServiceImpl implements ChurchOnboardRegService {

	@Autowired ChurchOnboardRegMapper mapper;

	public static final String DEFAULT_TPL_CORP_CD = "TPL_CHURCH";

	@Override
	public ErpMap query(Map<String, Object> paramMap) {
		if (isEmpty(paramMap.get("corpCd"))) throw BusinessException.create("회사코드를 입력하세요.");
		paramMap.put("corpCd", corpCd(paramMap.get("corpCd")));
		return mapper.selectCorpProfile(paramMap);
	}

	@Override
	@Transactional
	public int saveProfile(Map<String, Object> saveData) {
		Map<String, Object> row = prepareProfile(saveData);
		if (isEmpty(row.get("onboardSt"))) row.put("onboardSt", "10");
		return mapper.mergeCorpProfile(row);
	}

	/** 4단계 미리보기 : 항목 / 원본 / 건수 / 비고 */
	@Override
	public List<Map<String, Object>> previewCopy(Map<String, Object> paramMap) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("corpCd", corpCd(paramMap.get("corpCd")));
		p.put("tplCorpCd", tplCorpCd(paramMap.get("tplCorpCd")));
		ErpMap c = mapper.selectTemplateCounts(p);
		String tpl = String.valueOf(p.get("tplCorpCd"));

		List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
		rows.add(row("헌금 종류", tpl, c.get("offeringTpCnt"), yn(paramMap.get("copyOfferingYn"), "1"), "CHM_OFFERING_TP 복사 (기존 " + c.get("targetOfferingTpCnt") + "건은 유지)"));
		rows.add(row("교구 구조", tpl, c.get("parishCnt"), yn(paramMap.get("copyParishYn"), "1"), "CHM_PARISH 복사 (기존 " + c.get("targetParishCnt") + "건은 유지)"));
		rows.add(row("직분·예배·교인상태 등 공통코드", "SYS_CODE CHM*", c.get("chmCodeCnt"), "1", "전사 공통 코드 — 복사 불필요(공유)"));
		rows.add(row("계정과목", "TPL_CHURCH_PCK", null, yn(paramMap.get("copyAcctYn"), "1"), "TODO: 표준 corp-create 계정과목 템플릿 복사 재사용"));
		rows.add(row("예산과목", "TPL_CHURCH_PCK", null, yn(paramMap.get("copyBgtYn"), "1"), "TODO: 표준 corp-create 예산과목 복사 재사용"));
		rows.add(row("메뉴·프로그램", "TPL_CHURCH_MENU", null, yn(paramMap.get("copyMenuYn"), "1"), "TODO: 표준 메뉴세트 복사(사용자 메뉴 권한) 재사용"));
		rows.add(row("언어 리소스", "ko-church", null, yn(paramMap.get("copyLangYn"), "1"), "TODO: 후원자→교인 등 용어 치환 리소스 적용"));
		rows.add(row("권한 그룹", "TPL_CHURCH_ROLE", null, "1", "TODO: 표준 권한그룹 복사 재사용"));
		rows.add(row("관리자 계정", "입력값", isEmpty(paramMap.get("adminUserId")) ? 0 : 1, "1", "TODO: SYS_USER 생성(표준 user-reg 재사용) — " + str(paramMap.get("adminUserId"))));
		return rows;
	}

	private Map<String, Object> row(String itemNm, String srcNm, Object cnt, String copyYn, String remark) {
		Map<String, Object> m = new HashMap<String, Object>();
		m.put("itemNm", itemNm);
		m.put("srcNm", srcNm);
		m.put("cnt", cnt);
		m.put("copyYn", copyYn);
		m.put("remarkTxt", remark);
		return m;
	}

	/** 5단계 실행 : 프로필 확정(ONBOARD_ST '50') + 템플릿 복사 */
	@Override
	@Transactional
	public Map<String, Object> execute(Map<String, Object> saveData) {
		Map<String, Object> row = prepareProfile(saveData);
		row.put("onboardSt", "50");
		mapper.mergeCorpProfile(row);

		Map<String, Object> p = ErpUtil.convertSaveMap(new HashMap<String, Object>());
		p.put("corpCd", row.get("corpCd"));
		p.put("tplCorpCd", row.get("tplCorpCd"));

		int offeringCnt = 0, parishCnt = 0;
		if ("1".equals(yn(saveData.get("copyOfferingYn"), "1"))) offeringCnt = mapper.insertOfferingTpFromTpl(p);
		if ("1".equals(yn(saveData.get("copyParishYn"), "1"))) parishCnt = mapper.insertParishFromTpl(p);

		// TODO: 회사 마스터(CMM_CORP·회계환경 FIM_ACCT_ENV 등) 생성 → 표준 corp-create 서비스 재사용 (교회 템플릿 옵션 추가)
		// TODO: 계정과목·예산과목(TPL_CHURCH_PCK) 복사 → 표준 corp-create 계정 템플릿 복사 재사용
		// TODO: 관리자 사용자(SYS_USER)·메뉴 권한(TPL_CHURCH_MENU)·권한그룹(TPL_CHURCH_ROLE) 생성 → 표준 user-reg / 메뉴권한 서비스 재사용
		// TODO: 언어 리소스 ko-church 적용 (후원자→교인 용어 치환)

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("corpCd", row.get("corpCd"));
		result.put("offeringTpCnt", offeringCnt);
		result.put("parishCnt", parishCnt);
		result.put("onboardSt", "50");
		result.put("message", "교회 프로필 생성 완료. 헌금 종류 " + offeringCnt + "건, 교구 " + parishCnt + "건 복사. (회사 마스터·사용자·메뉴·계정과목은 표준 회사생성 후속 처리)");
		return result;
	}

	/** 프로필 공통 검증·정리 */
	private Map<String, Object> prepareProfile(Map<String, Object> saveData) {
		Map<String, Object> row = ErpUtil.convertSaveMap(new HashMap<String, Object>(saveData), "openDt");
		String corpCd = corpCd(row.get("corpCd"));
		if (corpCd.isEmpty()) throw BusinessException.create("회사코드를 입력하세요.");
		if (!corpCd.matches("^[A-Z0-9_]{2,10}$")) throw BusinessException.create("회사코드는 영문 대문자·숫자 2~10자리입니다.");
		if (isEmpty(row.get("churchNm"))) throw BusinessException.create("교회명을 입력하세요.");
		row.put("corpCd", corpCd);
		row.put("tplCorpCd", tplCorpCd(row.get("tplCorpCd")));
		if (isEmpty(row.get("parishLvTp"))) row.put("parishLvTp", "3");
		if (isEmpty(row.get("fiscalFrMm"))) row.put("fiscalFrMm", "01");
		String mm = String.valueOf(row.get("fiscalFrMm"));
		if (mm.length() == 1) row.put("fiscalFrMm", "0" + mm);
		return row;
	}

	private static String corpCd(Object o) {
		return o == null ? "" : String.valueOf(o).trim().toUpperCase();
	}

	private static String tplCorpCd(Object o) {
		return isEmpty(o) ? DEFAULT_TPL_CORP_CD : String.valueOf(o).trim().toUpperCase();
	}

	private static String yn(Object o, String def) {
		if (isEmpty(o)) return def;
		String s = String.valueOf(o).trim();
		return ("1".equals(s) || "true".equalsIgnoreCase(s)) ? "1" : "0";
	}

	private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
	private static boolean isEmpty(Object o) { return o == null || String.valueOf(o).trim().isEmpty(); }

	@SuppressWarnings("unused")
	private String sessionCorpCd() { return SecurityUtils.getCorpCd(); }
}
