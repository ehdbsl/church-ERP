package com.vmerp.business.chm.fim_mgm.settle_report;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface SettleReportMapper {

	/** 서식별 과목 × 당년 예산/결산 × 전년 결산 (수입·지출 모두) */
	List<ErpMap> selectSettleList(Map<String, Object> paramMap);

	/** 수입부 결산액 집계 MERGE : 헌금 원장 ACCT_CD 범위 합계 */
	int mergeIncomeSettleAmt(Map<String, Object> paramMap);

	/** 예산·결산 금액 MERGE (직접 편집) */
	int mergeSettleAmt(Map<String, Object> saveData);
}
