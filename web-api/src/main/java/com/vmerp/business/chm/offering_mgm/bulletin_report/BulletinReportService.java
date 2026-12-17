package com.vmerp.business.chm.offering_mgm.bulletin_report;

import java.util.List;
import java.util.Map;

public interface BulletinReportService {

	List<Map<String, Object>> queryWeeks(Map<String, Object> paramMap);

	Map<String, Object> query(Map<String, Object> paramMap);
}
