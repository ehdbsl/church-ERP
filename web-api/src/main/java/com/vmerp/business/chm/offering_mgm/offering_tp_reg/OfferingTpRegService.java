package com.vmerp.business.chm.offering_mgm.offering_tp_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface OfferingTpRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);

	int copyStandard(Map<String, Object> paramMap);
}
