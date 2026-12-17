package com.vmerp.business.chm.comm_mgm.event_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface EventRegService {

	List<ErpMap> queryDepts(Map<String, Object> paramMap);

	List<ErpMap> query(Map<String, Object> paramMap);

	List<ErpMap> queryWeek(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
