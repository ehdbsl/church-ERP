package com.vmerp.business.chm.member_mgm.newcomer_reg;

import java.util.Date;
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

@Service
public class NewcomerRegServiceImpl implements NewcomerRegService {

	@Autowired NewcomerRegMapper mapper;

	/** 새가족 정착 단계 (SYS_CODE CHM005) ↔ 그리드 피벗 컬럼 */
	private static final String[] STEP_CDS = { "10", "20", "30", "40" };
	private static final String[] STEP_COLS = { "step10Dt", "step20Dt", "step30Dt", "step40Dt" };

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectNewcomerList(paramMap);
	}

	@Override
	public ErpMap querySummary(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectNewcomerSummary(paramMap);
	}

	/**
	 * 그리드 edit 행 : 단계 완료일 4개 → CHM_NEWCOMER_STEP MERGE/DELETE,
	 * 관리상태·담당·비고 → CHM_MEMBER_EXT. NEWCOMER_STEP 은 완료일이 있는 가장 높은 단계.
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
			if (isEmpty(row.get("custCd"))) throw BusinessException.create("교인코드가 없는 행이 있습니다.");

			String maxStep = null;
			Date prev = null;
			for (int s = 0; s < STEP_CDS.length; s++) {
				Object dt = row.get(STEP_COLS[s]);
				Map<String, Object> p = new HashMap<String, Object>(row);
				p.put("stepCd", STEP_CDS[s]);
				if (dt instanceof Date) {
					if (prev != null && ((Date) dt).before(prev)) {
						throw BusinessException.create("단계 완료일은 이전 단계보다 빠를 수 없습니다. [" + row.get("custCd") + " / " + STEP_CDS[s] + "단계]");
					}
					p.put("stepDt", dt);
					mapper.mergeNewcomerStep(p);
					maxStep = STEP_CDS[s];
					prev = (Date) dt;
				} else {
					mapper.deleteNewcomerStep(p);
				}
			}
			row.put("newcomerStep", maxStep);
			if (isEmpty(row.get("newcomerSt"))) row.put("newcomerSt", "10");
			// 4단계 수료이면 전환대기로 올림 (정착완료 '50' 은 전환 시에만)
			if ("40".equals(maxStep) && !"50".equals(row.get("newcomerSt"))) row.put("newcomerSt", "40");
			mapper.updateNewcomerExt(row);
			resultCount++;
		}
		return resultCount;
	}

	/** 새가족 → 정식교인 : MEMBER_ST '20', NEWCOMER_ST '50', NEWCOMER_STEP '40' (+ 4단계 완료일 없으면 오늘로 MERGE) */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int convert(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		List<String> custCdList = (List<String>) paramMap.get("custCdList");
		if (custCdList == null || custCdList.isEmpty()) throw BusinessException.create("전환할 새가족을 선택하세요.");

		int resultCount = 0;
		for (String custCd : custCdList) {
			Map<String, Object> p = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			p.put("corpCd", corpCd);
			p.put("custCd", custCd);
			if (mapper.selectNewcomerCheck(p) == null) throw BusinessException.create("새가족 상태가 아닌 교인은 전환할 수 없습니다. [" + custCd + "]");
			p.put("stepCd", "40");
			p.put("stepDt", new Date());
			p.put("keepExistingYn", "1");
			mapper.mergeNewcomerStep(p);   // 이미 완료일이 있으면 유지 (XML keepExistingYn)
			resultCount += mapper.updateConvertMember(p);
		}
		return resultCount;
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
