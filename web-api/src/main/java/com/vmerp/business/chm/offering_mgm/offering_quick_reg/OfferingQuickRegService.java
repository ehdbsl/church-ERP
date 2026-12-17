package com.vmerp.business.chm.offering_mgm.offering_quick_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface OfferingQuickRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	Map<String, Object> querySummary(Map<String, Object> paramMap);

	List<ErpMap> queryMember(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
