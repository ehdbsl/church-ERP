package com.vmerp.business.chm.parish_mgm.absent_search;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.DateUtil;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.security.model.LoginUserVo;
import com.vmerp.common.util.SecurityUtils;

@Service
public class AbsentSearchServiceImpl implements AbsentSearchService {

	@Autowired AbsentSearchMapper mapper;

	/**
	 * 기준일(집계 주 일요일)·결석 기준 주수(기본 4)로 집계해 CHM_ABSENT 에 MERGE.
	 * 최근 출석일 = 기준일 이전(포함) 마지막 출석(ATTEND_YN='1'); 출석 기록이 없으면 교회등록일 기준.
	 * 이미 처리중(PROC_ST <> '10')인 행은 집계값만 갱신하고 처리상태는 유지한다.
	 */
	@Override
	@Transactional
	public int extract(Map<String, Object> paramMap) {
		Map<String, Object> p = ErpUtil.convertSaveMap(new HashMap<String, Object>(paramMap), "baseDt");
		p.put("corpCd", SecurityUtils.getCorpCd());
		if (p.get("baseDt") == null) throw BusinessException.create("기준일을 입력하세요.");
		int weeks = toInt(p.get("absentWeeks"), 4);
		if (weeks < 1) throw BusinessException.create("결석 기준 주수는 1 이상이어야 합니다.");
		p.put("absentWeeks", weeks);
		if (isEmpty(p.get("worshipCd"))) p.put("worshipCd", null);

		mapper.deleteAbsentResumed(p);     // 출석 재개된 미처리 행 제거
		return mapper.mergeAbsent(p);
	}

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		if (paramMap.get("baseDt") != null && !(paramMap.get("baseDt") instanceof Date)) {
			paramMap.put("baseDt", DateUtil.parseDate(String.valueOf(paramMap.get("baseDt"))));
		}
		paramMap.put("absentWeeks", toInt(paramMap.get("absentWeeks"), 0));
		return mapper.selectAbsentList(paramMap);
	}

	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int save(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> flexFormData = (Map<String, Object>) saveData.get("flexFormData");
		if (flexFormData == null) return 0;
		String columnTypes = (String) flexFormData.get("columnTypes");
		List<Map<String, Object>> editList = (List<Map<String, Object>>) flexFormData.get("edit");
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (isEmpty(row.get("procSt"))) row.put("procSt", "10");
			if (mapper.updateAbsent(row) != 1) throw BusinessException.create("수정 대상을 확인하세요. [" + row.get("custCd") + "]");
			resultCount++;
		}
		return resultCount;
	}

	/**
	 * 선택 행(baseDt, custCd) 마다 CHM_VISIT 신규(VISIT_TP '10' 심방, 제목 '장기결석 심방', 담당 = 결석자 담당 교역자 → 없으면 로그인 사번)
	 * + CHM_ABSENT.VISIT_SEQ 연결, PROC_ST '30'(심방예정). 이미 심방이 연결된 행은 건너뛴다.
	 */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int createVisit(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		List<Map<String, Object>> rows = (List<Map<String, Object>>) paramMap.get("rows");
		if (rows == null || rows.isEmpty()) throw BusinessException.create("심방 요청을 생성할 결석자를 선택하세요.");
		String loginEmpNo = getLoginEmpNo();

		int resultCount = 0;
		for (Map<String, Object> r : rows) {
			Map<String, Object> key = ErpUtil.convertSaveMap(new HashMap<String, Object>(r), "baseDt");
			key.put("corpCd", corpCd);
			ErpMap absent = mapper.selectAbsent(key);
			if (absent == null) throw BusinessException.create("결석자 행을 찾을 수 없습니다. [" + r.get("custCd") + "]");
			if (!isEmpty(absent.get("visitSeq"))) continue;

			String pastorEmpNo = isEmpty(absent.get("pastorEmpNo")) ? loginEmpNo : String.valueOf(absent.get("pastorEmpNo"));
			if (isEmpty(pastorEmpNo)) throw BusinessException.create("담당 교역자가 없고 로그인 사용자에 사번이 없어 심방 일지를 만들 수 없습니다. [" + r.get("custCd") + "]");

			Map<String, Object> v = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			v.put("corpCd", corpCd);
			v.put("visitDt", new Date());
			v.put("visitTp", "10");                       // 심방 (CHM013)
			v.put("custCd", absent.get("custCd"));
			v.put("pastorEmpNo", pastorEmpNo);
			v.put("titleTxt", "장기결석 심방");
			v.put("contentTxt", "장기 결석 " + absent.get("absentWeeks") + "주 (최근 출석일 "
					+ (absent.get("lastAttendDt") == null ? "없음" : new java.text.SimpleDateFormat("yyyy-MM-dd").format((Date) absent.get("lastAttendDt"))) + ") 자동 생성");
			v.put("followTp", "20");                      // 재심방
			v.put("privateYn", "1");
			mapper.insertVisit(v);                        // visitSeq selectKey

			Map<String, Object> u = ErpUtil.convertSaveMap(new HashMap<String, Object>(key));
			u.put("visitSeq", v.get("visitSeq"));
			mapper.updateAbsentVisit(u);
			resultCount++;
		}
		return resultCount;
	}

	private static String getLoginEmpNo() {
		LoginUserVo vo = SecurityUtils.getLoginUserVo();
		return vo == null ? null : vo.getEmpNo();
	}

	private static int toInt(Object o, int def) {
		if (o == null || String.valueOf(o).trim().isEmpty()) return def;
		try {
			return (int) Double.parseDouble(String.valueOf(o).trim());
		} catch (NumberFormatException e) {
			return def;
		}
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
