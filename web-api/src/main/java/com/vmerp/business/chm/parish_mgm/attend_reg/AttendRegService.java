package com.vmerp.business.chm.parish_mgm.attend_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface AttendRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	ErpMap querySummary(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
