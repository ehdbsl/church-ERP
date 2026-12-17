package com.vmerp.business.chm.member_mgm.position_hist_reg;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

@Service
public class PositionHistRegServiceImpl implements PositionHistRegService {

	@Autowired PositionHistRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectPositionHistList(paramMap);
	}

	/**
	 * remove → add → edit 순서로 처리한 뒤, 변경된 교인마다
	 * 1) 종료일 없는 이전 직분을 새 임명일 전날로 종료 (신규 임명 행 기준)
	 * 2) CHM_MEMBER_EXT.POSITION_CD 동기화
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

		List<Map<String, Object>> removeList = (List<Map<String, Object>>) flexFormData.get("remove");
		List<Map<String, Object>> addList = (List<Map<String, Object>>) flexFormData.get("add");
		List<Map<String, Object>> editList = (List<Map<String, Object>>) flexFormData.get("edit");
		Set<String> custCdSet = new LinkedHashSet<String>();

		for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (mapper.deletePositionHist(row) != 1) throw BusinessException.create("직분 이력 삭제 대상을 확인하세요.");
			custCdSet.add(String.valueOf(row.get("custCd")));
			resultCount++;
		}
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			validate(row);
			if (mapper.selectMemberCheck(row) == null) throw BusinessException.create("교인으로 등록되지 않은 코드입니다. [" + row.get("custCd") + "]");
			mapper.insertPositionHist(row);
			// 새 임명이 현재 직분(종료일 없음)이면 이전 현재직분 자동 종료
			if (row.get("toDt") == null) {
				mapper.updateClosePrevPosition(row);
			}
			custCdSet.add(String.valueOf(row.get("custCd")));
			resultCount++;
		}
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			validate(row);
			if (mapper.updatePositionHist(row) != 1) throw BusinessException.create("직분 이력 수정 대상을 확인하세요.");
			custCdSet.add(String.valueOf(row.get("custCd")));
			resultCount++;
		}

		// 현재 직분 동기화 (교인별 1회)
		for (String custCd : custCdSet) {
			Map<String, Object> p = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			p.put("corpCd", corpCd);
			p.put("custCd", custCd);
			mapper.updateCurrentPosition(p);
		}
		return resultCount;
	}

	private void validate(Map<String, Object> row) {
		if (isEmpty(row.get("custCd"))) throw BusinessException.create("교인코드가 없는 행이 있습니다.");
		if (isEmpty(row.get("positionCd"))) throw BusinessException.create("직분을 선택하세요. [" + row.get("custCd") + "]");
		if (row.get("frDt") == null) throw BusinessException.create("임명일을 입력하세요. [" + row.get("custCd") + "]");
		if (row.get("toDt") != null && row.get("frDt") instanceof java.util.Date && row.get("toDt") instanceof java.util.Date
				&& ((java.util.Date) row.get("toDt")).before((java.util.Date) row.get("frDt"))) {
			throw BusinessException.create("종료일은 임명일 이후여야 합니다. [" + row.get("custCd") + "]");
		}
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
