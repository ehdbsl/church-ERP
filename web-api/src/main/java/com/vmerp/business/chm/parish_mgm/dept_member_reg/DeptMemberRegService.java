package com.vmerp.business.chm.parish_mgm.dept_member_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface DeptMemberRegService {

	List<ErpMap> query(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);

	List<ErpMap> queryMember(Map<String, Object> paramMap);
}
