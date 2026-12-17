package com.vmerp.business.chm.parish_mgm.visit_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface VisitRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
