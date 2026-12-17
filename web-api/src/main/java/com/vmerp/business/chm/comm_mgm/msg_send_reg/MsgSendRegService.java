package com.vmerp.business.chm.comm_mgm.msg_send_reg;

import java.util.List;
import java.util.Map;

import com.vmerp.common.util.ErpMap;

public interface MsgSendRegService {

	List<ErpMap> queryDepts(Map<String, Object> paramMap);

	Map<String, Object> extractTarget(Map<String, Object> paramMap);

	Map<String, Object> send(Map<String, Object> saveData);

	List<ErpMap> queryHistory(Map<String, Object> paramMap);

	List<ErpMap> queryHistoryDtl(Map<String, Object> paramMap);
}
