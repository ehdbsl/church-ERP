package com.vmerp.business.chm.hrm_mgm.pay_type_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface PayTypeRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	ErpMap querySummary(Map<String, Object> paramMap);

	int recalc(Map<String, Object> saveData);

	int savePayType(Map<String, Object> saveData);
}
