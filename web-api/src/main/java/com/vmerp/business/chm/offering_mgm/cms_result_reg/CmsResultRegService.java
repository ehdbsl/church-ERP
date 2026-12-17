package com.vmerp.business.chm.offering_mgm.cms_result_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface CmsResultRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	Map<String, Object> queryKpi(Map<String, Object> paramMap);

	List<ErpMap> queryFiles(Map<String, Object> paramMap);

	Map<String, Object> autoMatch(Map<String, Object> paramMap);

	Map<String, Object> createOffering(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
