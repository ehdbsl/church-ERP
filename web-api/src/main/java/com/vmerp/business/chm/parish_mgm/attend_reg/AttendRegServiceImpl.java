package com.vmerp.business.chm.parish_mgm.attend_reg;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

@Service
public class AttendRegServiceImpl implements AttendRegService {

	@Autowired AttendRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		validateCond(paramMap);
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectAttendList(paramMap);
	}

	@Override
	public ErpMap querySummary(Map<String, Object> paramMap) {
		validateCond(paramMap);
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectAttendSummary(paramMap);
	}

	private void validateCond(Map<String, Object> paramMap) {
		if (isEmpty(paramMap.get("attendDt"))) throw BusinessException.create("예배일을 입력하세요.");
		if (isEmpty(paramMap.get("worshipCd"))) throw BusinessException.create("예배를 선택하세요.");
	}

	/**
	 * 그리드의 add/edit 행을 모두 MERGE 한다.
	 * 조회 결과는 교인 전원이므로 CHM_ATTEND 에 없는 행(미출석)도 edit 로 올라올 수 있다 → MERGE 로 흡수.
	 */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int save(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> flexFormData = (Map<String, Object>) saveData.get("flexFormData");
		if (flexFormData == null) return 0;
		String columnTypes = (String) flexFormData.get("columnTypes");

		List<Map<String, Object>> rows = ErpUtil.unionList(
				(List<Map<String, Object>>) flexFormData.get("add"),
				(List<Map<String, Object>>) flexFormData.get("edit"));

		for (int i = 0, len = rows == null ? 0 : rows.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(rows.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (isEmpty(row.get("attendDt")) || isEmpty(row.get("worshipCd")) || isEmpty(row.get("custCd"))) {
				throw BusinessException.create("예배일·예배·교인코드가 없는 행이 있습니다.");
			}
			if (isEmpty(row.get("attendYn"))) row.put("attendYn", "0");
			if (isEmpty(row.get("checkinTp"))) row.put("checkinTp", "10"); // 수기
			resultCount += mapper.mergeAttend(row);
		}
		return resultCount;
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
