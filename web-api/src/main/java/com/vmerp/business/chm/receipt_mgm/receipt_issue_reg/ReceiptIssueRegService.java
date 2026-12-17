package com.vmerp.business.chm.receipt_mgm.receipt_issue_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface ReceiptIssueRegService {

	List<ErpMap> queryTarget(Map<String, Object> paramMap);

	Map<String, Object> queryKpi(Map<String, Object> paramMap);

	int issue(Map<String, Object> paramMap);

	int send(Map<String, Object> paramMap);
}
