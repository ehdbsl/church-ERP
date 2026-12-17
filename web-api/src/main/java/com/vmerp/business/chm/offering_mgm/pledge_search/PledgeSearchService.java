package com.vmerp.business.chm.offering_mgm.pledge_search;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface PledgeSearchService {

	Map<String, Object> query(Map<String, Object> paramMap);

	List<ErpMap> queryPledge(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
