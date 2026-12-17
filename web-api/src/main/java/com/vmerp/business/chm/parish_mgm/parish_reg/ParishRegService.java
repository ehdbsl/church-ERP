package com.vmerp.business.chm.parish_mgm.parish_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface ParishRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);

	List<ErpMap> queryMember(Map<String, Object> paramMap);

	int moveMember(Map<String, Object> paramMap);
}
