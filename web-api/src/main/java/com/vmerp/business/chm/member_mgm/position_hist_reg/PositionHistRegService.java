package com.vmerp.business.chm.member_mgm.position_hist_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface PositionHistRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);
}
