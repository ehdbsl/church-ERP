package com.vmerp.business.chm.member_mgm.member_search;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface MemberSearchService {

	List<ErpMap> query(Map<String, Object> paramMap);

	ErpMap querySummary(Map<String, Object> paramMap);
}
