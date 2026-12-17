package com.vmerp.business.chm.receipt_mgm.receipt_issue_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface ReceiptIssueRegMapper {

	/** 세대주 기준 합산 발급 대상 (custCd 지정 시 1건) */
	List<ErpMap> selectReceiptTargetList(Map<String, Object> paramMap);

	/** 영수증 MERGE (NOT MATCHED 시 번호 채번) */
	int mergeReceipt(Map<String, Object> saveData);

	/** 발송 완료 처리 */
	int updateReceiptSent(Map<String, Object> saveData);
}
