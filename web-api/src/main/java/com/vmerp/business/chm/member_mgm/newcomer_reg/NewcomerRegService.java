package com.vmerp.business.chm.member_mgm.newcomer_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface NewcomerRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	ErpMap querySummary(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);

	int convert(Map<String, Object> paramMap);
}
