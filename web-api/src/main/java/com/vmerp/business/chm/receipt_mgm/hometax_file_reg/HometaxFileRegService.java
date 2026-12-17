package com.vmerp.business.chm.receipt_mgm.hometax_file_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface HometaxFileRegService {

	List<ErpMap> queryTarget(Map<String, Object> paramMap);

	Map<String, Object> generate(Map<String, Object> paramMap);

	List<ErpMap> queryHistory(Map<String, Object> paramMap);

	int complete(Map<String, Object> paramMap);
}
