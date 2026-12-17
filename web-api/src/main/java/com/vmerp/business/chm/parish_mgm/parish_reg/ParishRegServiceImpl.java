package com.vmerp.business.chm.parish_mgm.parish_reg;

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
public class ParishRegServiceImpl implements ParishRegService {

	@Autowired ParishRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectParishList(paramMap);
	}

	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int save(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();
		String columnTypes = (String) saveData.get("columnTypes");

		List<Map<String, Object>> removeList = (List<Map<String, Object>>) saveData.get("remove");
		List<Map<String, Object>> addList = (List<Map<String, Object>>) saveData.get("add");
		List<Map<String, Object>> editList = (List<Map<String, Object>>) saveData.get("edit");

		// 삭제 : 하위·소속 교인 없는 노드만
		for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (mapper.selectChildCount(row) > 0) throw BusinessException.create("하위 구역·셀이 있는 교구는 삭제할 수 없습니다. [" + row.get("parishNm") + "]");
			if (mapper.selectMemberCount(row) > 0) throw BusinessException.create("소속 교인이 있는 교구는 삭제할 수 없습니다. 교인을 먼저 이동하세요. [" + row.get("parishNm") + "]");
			if (mapper.deleteParish(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요.");
			resultCount++;
		}
		// 추가
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			normalize(row);
			if (mapper.selectParishCheck(row) != null) throw BusinessException.create("이미 존재하는 교구코드입니다. [" + row.get("parishCd") + "]");
			mapper.insertParish(row);
			resultCount++;
		}
		// 수정
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			normalize(row);
			if (String.valueOf(row.get("parishCd")).equals(String.valueOf(row.get("prParishCd")))) {
				throw BusinessException.create("자기 자신을 상위로 지정할 수 없습니다. [" + row.get("parishCd") + "]");
			}
			if (mapper.updateParish(row) != 1) throw BusinessException.create("수정 대상을 확인하세요.");
			resultCount++;
		}
		return resultCount;
	}

	/** vm-tree 루트(_root_) 표식 제거, 레벨은 상위 유무로 보정 */
	private void normalize(Map<String, Object> row) {
		Object pr = row.get("prParishCd");
		if (pr == null || "_root_".equals(pr) || String.valueOf(pr).trim().isEmpty()) {
			row.put("prParishCd", null);
			if (row.get("parishLv") == null) row.put("parishLv", 1);
		}
		if (row.get("useYn") == null) row.put("useYn", "1");
		if (row.get("sortSeq") == null) row.put("sortSeq", 0);
	}

	@Override
	public List<ErpMap> queryMember(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectParishMemberList(paramMap);
	}

	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int moveMember(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		String toParishCd = (String) paramMap.get("toParishCd");
		List<String> custCdList = (List<String>) paramMap.get("custCdList");
		if (toParishCd == null || toParishCd.trim().isEmpty()) throw BusinessException.create("이동할 교구·구역·셀을 선택하세요.");
		if (custCdList == null || custCdList.isEmpty()) throw BusinessException.create("이동할 교인을 선택하세요.");

		Map<String, Object> chk = new HashMap<String, Object>();
		chk.put("corpCd", corpCd);
		chk.put("parishCd", toParishCd);
		if (mapper.selectParishCheck(chk) == null) throw BusinessException.create("존재하지 않는 교구입니다. [" + toParishCd + "]");

		Map<String, Object> p = ErpUtil.convertSaveMap(new HashMap<String, Object>());
		p.put("corpCd", corpCd);
		p.put("parishCd", toParishCd);
		p.put("custCdList", custCdList);
		return mapper.updateMemberParish(p);
	}
}
