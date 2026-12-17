package com.vmerp.business.chm.offering_mgm.cms_result_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface CmsResultRegMapper {

	List<ErpMap> selectCmsResultList(Map<String, Object> paramMap);

	ErpMap selectCmsResultKpi(Map<String, Object> paramMap);

	List<ErpMap> selectCmsFileList(Map<String, Object> paramMap);

	/** 자동 매칭 대상 : 출금 성공 + 대기/미매칭 */
	List<ErpMap> selectAutoMatchTarget(Map<String, Object> paramMap);

	/** 계좌(암호화값)로 약정 조회 */
	List<ErpMap> selectPledgeByAcct(Map<String, Object> paramMap);

	int updateCmsResultMatch(Map<String, Object> saveData);

	/** 출금 실패 행 → '90' */
	int updateCmsResultFailed(Map<String, Object> saveData);

	/** 헌금 생성 대상 : 매칭 완료 + 헌금 미생성 */
	List<ErpMap> selectCreateTarget(Map<String, Object> paramMap);

	ErpMap selectMemberOne(Map<String, Object> paramMap);

	ErpMap selectOfferingTp(Map<String, Object> paramMap);

	String selectWeekCloseYn(Map<String, Object> paramMap);

	/** OfferingQuickRegMapper.insertFimSupportReceive 복제 */
	int insertFimSupportReceive(Map<String, Object> saveData);

	/** OfferingQuickRegMapper.insertChmOffering 복제 */
	int insertChmOffering(Map<String, Object> saveData);

	int updateCmsResultCreated(Map<String, Object> saveData);

	int insertCmsResult(Map<String, Object> saveData);
	int updateCmsResultManual(Map<String, Object> saveData);
	int deleteCmsResult(Map<String, Object> saveData);
}
