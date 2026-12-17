package com.vmerp.business.chm.parish_mgm.absent_search;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface AbsentSearchService {

	/** 추출 : MERGE 건수 */
	int extract(Map<String, Object> paramMap);

	List<ErpMap> query(Map<String, Object> paramMap);

	int save(Map<String, Object> saveData);

	/** 심방 요청 생성 건수 */
	int createVisit(Map<String, Object> paramMap);
}
