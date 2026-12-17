package com.vmerp.business.chm.parish_mgm.visit_reg;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.security.model.LoginUserVo;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

/**
 * 심방·상담 일지.
 * 비공개(PRIVATE_YN='1') 일지의 내용(CONTENT_TXT)은 담당 교역자(PASTOR_EMP_NO = 로그인 사번) 또는 목회실 권한일 때만 노출.
 * 목회실 권한 판정은 임시로 로그인 부서명에 '목회' 포함 여부 — TODO: 역할(권한그룹) 기반으로 교체
 */
@Service
public class VisitRegServiceImpl implements VisitRegService {

	@Autowired VisitRegMapper mapper;

	private static final String MASKED_TXT = "(비공개 : 담당 교역자·목회실만 열람)";

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		List<ErpMap> list = mapper.selectVisitList(paramMap);
		String empNo = getLoginEmpNo();
		boolean office = isPastoralOffice();
		for (ErpMap r : list) {
			boolean canRead = canRead(r, empNo, office);
			r.put("readableYn", canRead ? "1" : "0");
			if (!canRead) {
				r.put("contentTxt", MASKED_TXT);
				r.put("maskedYn", "1");
			} else {
				r.put("maskedYn", "0");
			}
		}
		return list;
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
		String empNo = getLoginEmpNo();
		boolean office = isPastoralOffice();

		List<Map<String, Object>> removeList = (List<Map<String, Object>>) flexFormData.get("remove");
		List<Map<String, Object>> addList = (List<Map<String, Object>>) flexFormData.get("add");
		List<Map<String, Object>> editList = (List<Map<String, Object>>) flexFormData.get("edit");

		for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			ErpMap before = mapper.selectVisit(row);
			if (before == null) throw BusinessException.create("삭제 대상을 확인하세요.");
			if (!canRead(before, empNo, office)) throw BusinessException.create("비공개 일지는 담당 교역자·목회실만 삭제할 수 있습니다. [" + row.get("visitSeq") + "]");
			mapper.updateAbsentUnlink(row);
			if (mapper.deleteVisit(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요.");
			resultCount++;
		}
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			validate(row, empNo);
			mapper.insertVisit(row);
			resultCount++;
		}
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			ErpMap before = mapper.selectVisit(row);
			if (before == null) throw BusinessException.create("수정 대상을 확인하세요.");
			if (!canRead(before, empNo, office)) throw BusinessException.create("비공개 일지는 담당 교역자·목회실만 수정할 수 있습니다. [" + row.get("visitSeq") + "]");
			validate(row, empNo);
			if (MASKED_TXT.equals(row.get("contentTxt"))) row.put("contentTxt", before.get("contentTxt")); // 마스킹 문구 저장 방지
			if (mapper.updateVisit(row) != 1) throw BusinessException.create("수정 대상을 확인하세요.");
			resultCount++;
		}
		return resultCount;
	}

	private void validate(Map<String, Object> row, String empNo) {
		if (row.get("visitDt") == null) throw BusinessException.create("일자를 입력하세요.");
		if (isEmpty(row.get("visitTp"))) throw BusinessException.create("유형을 선택하세요.");
		if (isEmpty(row.get("custCd"))) throw BusinessException.create("교인을 선택하세요.");
		if (isEmpty(row.get("pastorEmpNo"))) {
			if (isEmpty(empNo)) throw BusinessException.create("담당 교역자를 선택하세요.");
			row.put("pastorEmpNo", empNo);
		}
		if (isEmpty(row.get("titleTxt"))) throw BusinessException.create("제목을 입력하세요.");
		if (isEmpty(row.get("privateYn"))) row.put("privateYn", "1");
	}

	/** 공개 일지이거나, 담당 교역자 본인이거나, 목회실 권한 */
	private static boolean canRead(Map<String, Object> r, String empNo, boolean office) {
		if (!"1".equals(String.valueOf(r.get("privateYn")))) return true;
		if (office) return true;
		return empNo != null && empNo.equals(String.valueOf(r.get("pastorEmpNo")));
	}

	private static String getLoginEmpNo() {
		LoginUserVo vo = SecurityUtils.getLoginUserVo();
		return vo == null ? null : vo.getEmpNo();
	}

	/** 목회실 권한 : 로그인 부서명에 '목회' 포함 (TODO: 권한그룹 기반 판정으로 교체) */
	private static boolean isPastoralOffice() {
		LoginUserVo vo = SecurityUtils.getLoginUserVo();
		if (vo == null) return false;
		String deptNm = vo.getDeptNm();
		return deptNm != null && deptNm.contains("목회");
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
