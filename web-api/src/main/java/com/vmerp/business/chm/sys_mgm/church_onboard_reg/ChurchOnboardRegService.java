package com.vmerp.business.chm.sys_mgm.church_onboard_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface ChurchOnboardRegService {

	ErpMap query(Map<String, Object> paramMap);

	int saveProfile(Map<String, Object> saveData);

	List<Map<String, Object>> previewCopy(Map<String, Object> paramMap);

	Map<String, Object> execute(Map<String, Object> saveData);
}
