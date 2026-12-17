package com.vmerp.business.chm.comm_mgm.agree_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface AgreeRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	ErpMap querySummary(Map<String, Object> paramMap);

	List<ErpMap> queryHist(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
