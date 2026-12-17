package com.vmerp.business.chm.sys_mgm.church_group_search;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface ChurchGroupSearchService {

	List<ErpMap> queryGroups(Map<String, Object> paramMap);

	List<ErpMap> query(Map<String, Object> paramMap);

	ErpMap querySummary(Map<String, Object> paramMap);

	Map<String, Object> summarize(Map<String, Object> paramMap);
}
