package com.vmerp.business.chm.offering_mgm.week_close_reg;

import java.util.List;
import java.util.Map;

public interface WeekCloseRegService {

	List<Map<String, Object>> queryWeeks(Map<String, Object> paramMap);

	Map<String, Object> query(Map<String, Object> paramMap);

	int verify(Map<String, Object> saveData);

	int close(Map<String, Object> paramMap);

	int reopen(Map<String, Object> paramMap);
}
