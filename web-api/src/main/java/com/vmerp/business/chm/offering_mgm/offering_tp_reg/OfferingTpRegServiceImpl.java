package com.vmerp.business.chm.offering_mgm.offering_tp_reg;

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
public class OfferingTpRegServiceImpl implements OfferingTpRegService {

	/** 교회 표준 헌금 종류 템플릿 회사 (04_CHM_DDL_2.sql 15. 온보딩) */
	private static final String TPL_CORP_CD = "TPL_CHURCH";

	@Autowired OfferingTpRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectOfferingTpList(paramMap);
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

		List<Map<String, Object>> removeList = (List<Map<String, Object>>) flexFormData.get("remove");
		List<Map<String, Object>> addList = (List<Map<String, Object>>) flexFormData.get("add");
		List<Map<String, Object>> editList = (List<Map<String, Object>>) flexFormData.get("edit");

		// 삭제 : 헌금 사용 이력이 있으면 거부
		for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (mapper.selectOfferingUseCount(row) > 0) {
				throw BusinessException.create("헌금 입력 이력이 있는 종류는 삭제할 수 없습니다. 사용여부를 '미사용'으로 변경하세요. [" + row.get("offeringCd") + "]");
			}
			if (mapper.deleteOfferingTp(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요. [" + row.get("offeringCd") + "]");
			resultCount++;
		}
		// 추가
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			normalize(row);
			if (mapper.selectOfferingTpCheck(row) != null) throw BusinessException.create("이미 존재하는 헌금코드입니다. [" + row.get("offeringCd") + "]");
			mapper.insertOfferingTp(row);
			resultCount++;
		}
		// 수정
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			normalize(row);
			if (mapper.updateOfferingTp(row) != 1) throw BusinessException.create("수정 대상을 확인하세요. [" + row.get("offeringCd") + "]");
			resultCount++;
		}
		return resultCount;
	}

	private void normalize(Map<String, Object> row) {
		if (isEmpty(row.get("offeringCd"))) throw BusinessException.create("헌금코드를 입력하세요.");
		if (isEmpty(row.get("offeringNm"))) throw BusinessException.create("헌금 종류명을 입력하세요. [" + row.get("offeringCd") + "]");
		row.put("offeringCd", String.valueOf(row.get("offeringCd")).trim().toUpperCase());
		if (isEmpty(row.get("offeringGrp"))) row.put("offeringGrp", "10");
		row.put("receiptYn", yn(row.get("receiptYn"), "1"));
		row.put("bulletinYn", yn(row.get("bulletinYn"), "1"));
		row.put("useYn", yn(row.get("useYn"), "1"));
		if (row.get("sortSeq") == null) row.put("sortSeq", 0);
	}

	@Override
	@Transactional
	public int copyStandard(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		if (TPL_CORP_CD.equals(corpCd)) throw BusinessException.create("템플릿 회사에서는 표준 코드 세팅을 실행할 수 없습니다.");
		Map<String, Object> p = ErpUtil.convertSaveMap(paramMap);
		p.put("corpCd", corpCd);
		p.put("tplCorpCd", TPL_CORP_CD);
		return mapper.insertStandardOfferingTp(p);
	}

	private static String yn(Object o, String dft) {
		if (o == null) return dft;
		String s = String.valueOf(o);
		return ("1".equals(s) || "true".equalsIgnoreCase(s)) ? "1" : "0";
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
