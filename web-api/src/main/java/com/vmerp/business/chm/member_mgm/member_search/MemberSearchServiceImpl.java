package com.vmerp.business.chm.member_mgm.member_search;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.SecurityUtils;

@Service
public class MemberSearchServiceImpl implements MemberSearchService {

	@Autowired MemberSearchMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalize(paramMap);
		return mapper.selectMemberList(paramMap);
	}

	@Override
	public ErpMap querySummary(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalize(paramMap);
		return mapper.selectMemberSummary(paramMap);
	}

	/** 연령 범위는 숫자만, 빈값은 null */
	private void normalize(Map<String, Object> paramMap) {
		paramMap.put("ageFr", toInt(paramMap.get("ageFr")));
		paramMap.put("ageTo", toInt(paramMap.get("ageTo")));
		Object kw = paramMap.get("keyword");
		paramMap.put("keyword", kw == null ? "" : String.valueOf(kw).trim());
	}

	private static Integer toInt(Object o) {
		if (o == null || String.valueOf(o).trim().isEmpty()) return null;
		try {
			return Integer.valueOf(String.valueOf(o).trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
