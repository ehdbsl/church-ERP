package com.vmerp.business.chm.member_mgm.member_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface MemberRegService {

	ErpMap query(Map<String, Object> paramMap);

	List<ErpMap> queryFamily(Map<String, Object> paramMap);

	List<ErpMap> queryPosition(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);

	String getNewCustCd(Map<String, Object> paramMap);
}
