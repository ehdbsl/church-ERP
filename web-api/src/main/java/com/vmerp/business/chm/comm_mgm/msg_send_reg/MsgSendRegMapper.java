package com.vmerp.business.chm.comm_mgm.msg_send_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface MsgSendRegMapper {

	/** 부서 콤보 (CODE/NAME) */
	List<ErpMap> selectDeptCombo(Map<String, Object> paramMap);

	/** 대상 추출 : 조건 조합 + 제외 사유(EXCLUDE_TP) */
	List<ErpMap> selectTargetList(Map<String, Object> paramMap);

	/** 발송 마스터 INSERT (SEND_SEQ selectKey) */
	int insertMsgSend(Map<String, Object> saveData);

	/** 발송 상세 INSERT */
	int insertMsgSendDtl(Map<String, Object> saveData);

	/** 발송 이력 */
	List<ErpMap> selectHistoryList(Map<String, Object> paramMap);

	/** 발송 이력 상세 */
	List<ErpMap> selectHistoryDtlList(Map<String, Object> paramMap);
}
