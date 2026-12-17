package com.vmerp.business.chm.member_mgm.member_search;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface MemberSearchMapper {

	/** 교인 목록 : CHM_MEMBER_EXT + CMM_CUST + CMM_CUST_SPONSOR (교구 하위 포함) */
	List<ErpMap> selectMemberList(Map<String, Object> paramMap);

	/** 요약 건수 */
	ErpMap selectMemberSummary(Map<String, Object> paramMap);
}
