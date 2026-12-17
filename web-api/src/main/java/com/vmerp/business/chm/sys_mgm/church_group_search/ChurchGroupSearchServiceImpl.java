package com.vmerp.business.chm.sys_mgm.church_group_search;

import java.util.Calendar;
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
 * 노회·교단 다중 교회 조회 서비스.
 * 권한 : CHM_CHURCH_GROUP.ADMIN_USER_ID = 로그인 사용자 또는 로그인 회사의 CHM_CORP_PROFILE.GROUP_CD = 그룹 일 때만 조회 허용.
 * 교회별 상세(교인 개인정보)는 열람 불가 — 집계값(CHM_GROUP_SUMMARY)만 노출.
 */
@Service
public class ChurchGroupSearchServiceImpl implements ChurchGroupSearchService {

	@Autowired ChurchGroupSearchMapper mapper;

	@Override
	public List<ErpMap> queryGroups(Map<String, Object> paramMap) {
		return mapper.selectGroupCombo(paramMap);
	}

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		prepare(paramMap);
		checkAuth(paramMap);
		return mapper.selectGroupChurchList(paramMap);
	}

	@Override
	public ErpMap querySummary(Map<String, Object> paramMap) {
		prepare(paramMap);
		checkAuth(paramMap);
		return mapper.selectGroupSummary(paramMap);
	}

	/** 현재 로그인 회사의 당년 요약 집계 → CHM_GROUP_SUMMARY MERGE */
	@Override
	@Transactional
	public Map<String, Object> summarize(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		String baseYear = baseYear(paramMap.get("baseYear"));
		Map<String, Object> p = ErpUtil.convertSaveMap(new HashMap<String, Object>());
		p.put("corpCd", corpCd);
		p.put("baseYear", baseYear);
		p.put("prevYear", String.valueOf(Integer.parseInt(baseYear) - 1));

		ErpMap s = mapper.selectCorpYearSummary(p);
		if (s == null || isEmpty(s.get("groupCd"))) {
			throw BusinessException.create("현재 회사의 소속 노회(CHM_CORP_PROFILE.GROUP_CD)가 없습니다. 교회 프로필에서 소속 노회를 먼저 등록하세요.");
		}
		p.putAll(s);
		mapper.mergeGroupSummary(p);

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("corpCd", corpCd);
		result.put("groupCd", s.get("groupCd"));
		result.put("baseYear", baseYear);
		result.put("memberCnt", s.get("memberCnt"));
		result.put("attendAvgCnt", s.get("attendAvgCnt"));
		result.put("offeringAmt", s.get("offeringAmt"));
		result.put("message", baseYear + "년 요약 집계 완료 (재적 " + s.get("memberCnt") + "명, 평균 출석 " + s.get("attendAvgCnt") + "명, 헌금 " + s.get("offeringAmt") + "원)");
		return result;
	}

	private void prepare(Map<String, Object> p) {
		if (isEmpty(p.get("groupCd"))) throw BusinessException.create("교회 그룹(노회)을 선택하세요.");
		p.put("baseYear", baseYear(p.get("baseYear")));
		p.put("prevYear", String.valueOf(Integer.parseInt(String.valueOf(p.get("baseYear"))) - 1));
		p.put("userId", SecurityUtils.getUserId());
		p.put("corpCd", SecurityUtils.getCorpCd());
	}

	/** 그룹 조회 권한 검증 */
	private void checkAuth(Map<String, Object> p) {
		if (mapper.selectGroupAuthCount(p) <= 0) {
			throw BusinessException.create("그룹 조회 권한이 없습니다. (노회 사무국 계정 또는 소속 교회만 조회 가능)");
		}
	}

	private static String baseYear(Object o) {
		String s = o == null ? "" : String.valueOf(o).replaceAll("[^0-9]", "");
		if (s.length() < 4) return String.valueOf(Calendar.getInstance().get(Calendar.YEAR));
		return s.substring(0, 4);
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
