package com.vmerp.business.chm.fim_mgm.settle_report;

import java.util.Map;

public interface SettleReportService {

	Map<String, Object> query(Map<String, Object> paramMap);

	Map<String, Object> aggregate(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
