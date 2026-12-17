package com.vmerp.business.chm.parish_mgm.dept_member_reg;

import java.util.Date;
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
public class DeptMemberRegServiceImpl implements DeptMemberRegService {

	@Autowired DeptMemberRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalizeYear(paramMap);
		return mapper.selectDeptList(paramMap);
	}

	@Override
	public List<ErpMap> queryMember(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalizeYear(paramMap);
		return mapper.selectDeptMemberList(paramMap);
	}

	/** 기준연도 → 연초/연말 (빈값이면 올해) */
	private void normalizeYear(Map<String, Object> paramMap) {
		Object y = paramMap.get("baseYear");
		String year = y == null || String.valueOf(y).trim().isEmpty()
				? new java.text.SimpleDateFormat("yyyy").format(new Date())
				: String.valueOf(y).trim();
		paramMap.put("baseYear", year);
		paramMap.put("yearFr", year + "0101");
		paramMap.put("yearTo", year + "1231");
	}

	/** saveData = { treeData: {add,edit,remove,columnTypes}, memberData: {add,edit,remove,columnTypes} } */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int save(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();

		// 1) 부서 트리
		Map<String, Object> treeData = (Map<String, Object>) saveData.get("treeData");
		if (treeData != null) {
			String columnTypes = (String) treeData.get("columnTypes");
			List<Map<String, Object>> removeList = (List<Map<String, Object>>) treeData.get("remove");
			List<Map<String, Object>> addList = (List<Map<String, Object>>) treeData.get("add");
			List<Map<String, Object>> editList = (List<Map<String, Object>>) treeData.get("edit");

			for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				if (mapper.selectChildCount(row) > 0) throw BusinessException.create("하위 부서가 있는 부서는 삭제할 수 없습니다. [" + row.get("chmDeptNm") + "]");
				if (mapper.selectDeptMemberCount(row) > 0) throw BusinessException.create("소속 교인이 있는 부서는 삭제할 수 없습니다. 소속을 먼저 정리하세요. [" + row.get("chmDeptNm") + "]");
				if (mapper.deleteDept(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요.");
				resultCount++;
			}
			for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				normalize(row);
				if (mapper.selectDeptCheck(row) != null) throw BusinessException.create("이미 존재하는 부서코드입니다. [" + row.get("chmDeptCd") + "]");
				mapper.insertDept(row);
				resultCount++;
			}
			for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				normalize(row);
				if (String.valueOf(row.get("chmDeptCd")).equals(String.valueOf(row.get("prChmDeptCd")))) {
					throw BusinessException.create("자기 자신을 상위로 지정할 수 없습니다. [" + row.get("chmDeptCd") + "]");
				}
				if (mapper.updateDept(row) != 1) throw BusinessException.create("수정 대상을 확인하세요.");
				resultCount++;
			}
		}

		// 2) 소속 교인
		Map<String, Object> memberData = (Map<String, Object>) saveData.get("memberData");
		if (memberData != null) {
			String columnTypes = (String) memberData.get("columnTypes");
			List<Map<String, Object>> removeList = (List<Map<String, Object>>) memberData.get("remove");
			List<Map<String, Object>> addList = (List<Map<String, Object>>) memberData.get("add");
			List<Map<String, Object>> editList = (List<Map<String, Object>>) memberData.get("edit");

			for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				if (row.get("orgFrDt") == null) row.put("orgFrDt", row.get("frDt"));
				if (mapper.deleteDeptMember(row) != 1) throw BusinessException.create("소속 삭제 대상을 확인하세요. [" + row.get("custCd") + "]");
				resultCount++;
			}
			for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				validateMember(row);
				if (mapper.selectDeptMemberCheck(row) != null) throw BusinessException.create("같은 부서·교인·시작일 소속이 이미 있습니다. [" + row.get("custCd") + "]");
				mapper.insertDeptMember(row);
				resultCount++;
			}
			for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				validateMember(row);
				if (row.get("orgFrDt") == null) row.put("orgFrDt", row.get("frDt"));
				if (mapper.updateDeptMember(row) != 1) throw BusinessException.create("소속 수정 대상을 확인하세요. [" + row.get("custCd") + "]");
				resultCount++;
			}
		}
		return resultCount;
	}

	/** vm-tree 루트(_root_) 표식 제거 */
	private void normalize(Map<String, Object> row) {
		Object pr = row.get("prChmDeptCd");
		if (pr == null || "_root_".equals(pr) || String.valueOf(pr).trim().isEmpty()) row.put("prChmDeptCd", null);
		if (row.get("useYn") == null) row.put("useYn", "1");
		if (row.get("sortSeq") == null) row.put("sortSeq", 0);
		if (isEmpty(row.get("chmDeptCd"))) throw BusinessException.create("부서코드를 입력하세요.");
		if (isEmpty(row.get("chmDeptNm"))) throw BusinessException.create("부서명을 입력하세요. [" + row.get("chmDeptCd") + "]");
	}

	private void validateMember(Map<String, Object> row) {
		if (isEmpty(row.get("chmDeptCd"))) throw BusinessException.create("부서가 없는 소속 행이 있습니다.");
		if (isEmpty(row.get("custCd"))) throw BusinessException.create("교인을 선택하세요.");
		if (row.get("frDt") == null) throw BusinessException.create("시작일을 입력하세요. [" + row.get("custCd") + "]");
		if (row.get("toDt") instanceof Date && row.get("frDt") instanceof Date && ((Date) row.get("toDt")).before((Date) row.get("frDt"))) {
			throw BusinessException.create("종료일은 시작일 이후여야 합니다. [" + row.get("custCd") + "]");
		}
		if (isEmpty(row.get("roleTp"))) row.put("roleTp", "90");
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
