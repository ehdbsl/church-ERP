package com.vmerp.business.chm.offering_mgm.cms_result_reg;

import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

@Service
public class CmsResultRegServiceImpl implements CmsResultRegService {

	/** CMS 입금방법 코드 : SFI041 에 CMS 전용 코드가 없으면 '30' 가정. TODO: SFI041 코드 확정 후 교체 */
	private static final String CMS_DEPOSIT_METHOD_TP = "30";

	@Autowired CmsResultRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalizeDate(paramMap);
		return mapper.selectCmsResultList(paramMap);
	}

	@Override
	public Map<String, Object> queryKpi(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalizeDate(paramMap);
		ErpMap kpi = mapper.selectCmsResultKpi(paramMap);
		return kpi == null ? new HashMap<String, Object>() : kpi;
	}

	@Override
	public List<ErpMap> queryFiles(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalizeDate(paramMap);
		return mapper.selectCmsFileList(paramMap);
	}

	/** 자동 매칭 : 계좌(ACCT_NO_ENC) 로 CHM_CMS_PLEDGE 조회 → 1건 매칭 / 0건·복수 미매칭, 금액 불일치는 사유 기록 */
	@Override
	@Transactional
	public Map<String, Object> autoMatch(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> p = ErpUtil.convertSaveMap(paramMap);
		p.put("corpCd", corpCd);
		normalizeDate(p);
		if (p.get("withdrawDt") == null) throw BusinessException.create("출금일을 선택하세요.");

		int failed = mapper.updateCmsResultFailed(p);
		int matched = 0, unmatched = 0;
		for (ErpMap r : mapper.selectAutoMatchTarget(p)) {
			Map<String, Object> u = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			u.put("corpCd", corpCd);
			u.put("withdrawDt", r.get("withdrawDt"));
			u.put("resultSeq", r.get("resultSeq"));
			List<ErpMap> pledges = isEmpty(r.get("acctNoEnc")) ? new java.util.ArrayList<ErpMap>() : mapper.selectPledgeByAcct(r);
			double amt = ErpUtil.convertDouble(r.get("withdrawAmt"));
			ErpMap pick = null;
			String reason = null;
			if (pledges.size() == 1) {
				pick = pledges.get(0);
			} else if (pledges.size() > 1) {
				// 같은 계좌에 약정 복수(가족·종류 2개) : 금액이 일치하는 약정이 1건이면 확정
				for (ErpMap pl : pledges) {
					if (ErpUtil.convertDouble(pl.get("pledgeAmt")) == amt) {
						if (pick != null) { pick = null; break; }
						pick = pl;
					}
				}
				if (pick == null) reason = "동일 계좌 약정 " + pledges.size() + "건 (교인·종류 확인)";
			} else {
				reason = isEmpty(r.get("acctNoEnc")) ? "계좌번호 없음" : "계좌 미등록 (약정 없음)";
			}
			if (pick != null) {
				u.put("custCd", pick.get("custCd"));
				u.put("offeringCd", pick.get("offeringCd"));
				u.put("matchSt", "20");
				double pledgeAmt = ErpUtil.convertDouble(pick.get("pledgeAmt"));
				u.put("matchReasonTxt", pledgeAmt > 0 && pledgeAmt != amt ? "금액 불일치(약정 " + (long) pledgeAmt + ")" : null);
				matched++;
			} else {
				u.put("custCd", null);
				u.put("offeringCd", null);
				u.put("matchSt", "40");
				u.put("matchReasonTxt", reason);
				unmatched++;
			}
			mapper.updateCmsResultMatch(u);
		}
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("matchedCnt", matched);
		result.put("unmatchedCnt", unmatched);
		result.put("failedCnt", failed);
		return result;
	}

	/** 헌금 생성 : 매칭('20','30') + 미생성 행 → FIM_SUPPORT_RECEIVE + CHM_OFFERING, MATCH_ST '50' */
	@Override
	@Transactional
	public Map<String, Object> createOffering(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> p = ErpUtil.convertSaveMap(paramMap);
		p.put("corpCd", corpCd);
		normalizeDate(p);
		if (p.get("withdrawDt") == null) throw BusinessException.create("출금일을 선택하세요.");

		int created = 0;
		double amtSum = 0;
		for (ErpMap r : mapper.selectCreateTarget(p)) {
			Map<String, Object> row = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			row.put("corpCd", corpCd);
			row.put("supportDt", r.get("withdrawDt"));
			row.put("custCdSponsor", r.get("custCd"));
			row.put("offeringCd", r.get("offeringCd"));
			row.put("supportAmt", r.get("withdrawAmt"));
			if (ErpUtil.convertDouble(row.get("supportAmt")) <= 0) throw BusinessException.create("출금 금액이 0 이하입니다. [" + r.get("acctHolderNm") + "]");

			ErpMap tp = mapper.selectOfferingTp(row);
			if (tp == null) throw BusinessException.create("등록되지 않은 헌금 종류입니다. [" + row.get("offeringCd") + "]");
			ErpMap m = mapper.selectMemberOne(row);
			if (m == null) throw BusinessException.create("교인(후원자)으로 등록되지 않은 코드입니다. [" + row.get("custCdSponsor") + "]");
			row.put("supportKd", tp.get("supportKd"));
			row.put("acctCd", tp.get("acctCd"));
			row.put("spcmNm", tp.get("offeringNm"));
			row.put("supportTxt", "CMS 자동이체 " + tp.get("offeringNm"));
			row.put("depositMethodTp", CMS_DEPOSIT_METHOD_TP);
			row.put("sponsorNm", m.get("custNm"));
			row.put("sponsorTp", m.get("sponsorTp"));
			row.put("noneProfitCorpTp", m.get("noneProfitCorpTp"));
			row.put("fundRaiserTp", m.get("fundRaiserTp"));
			row.put("donationPartyTp", m.get("donationPartyTp"));
			row.put("uoaCd", null);   // TODO: 회사 기본 사업장(UOA_CD) 세팅 — 헌금 빠른 입력은 화면의 vmerp.uoaCd() 사용
			row.put("regDt", new Date());
			row.put("regDeptCd", null);
			row.put("regEmpNo", null);
			row.put("worshipCd", null);
			row.put("envelopeNo", null);
			row.put("batchNo", "CMS");
			row.put("unsignedYn", "0");
			row.put("memoTxt", "CMS 출금 " + (r.get("acctNoMask") == null ? "" : r.get("acctNoMask")));
			withWeek(row);
			if ("1".equals(mapper.selectWeekCloseYn(row))) {
				throw BusinessException.create("출금일이 속한 주차가 이미 마감되었습니다. 마감 해제 후 생성하세요. [" + row.get("closeYear") + "년 " + row.get("closeWeek") + "주차]");
			}
			mapper.insertFimSupportReceive(row);   // selectKey 로 supportSeq 채번
			mapper.insertChmOffering(row);

			Map<String, Object> u = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			u.put("corpCd", corpCd);
			u.put("withdrawDt", r.get("withdrawDt"));
			u.put("resultSeq", r.get("resultSeq"));
			u.put("supportDt", row.get("supportDt"));
			u.put("supportSeq", row.get("supportSeq"));
			mapper.updateCmsResultCreated(u);
			created++;
			amtSum += ErpUtil.convertDouble(row.get("supportAmt"));
		}
		if (created == 0) throw BusinessException.create("헌금을 생성할 매칭 완료 건이 없습니다. 먼저 [자동 매칭 실행] 또는 미매칭 수동 처리를 하세요.");
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("createdCnt", created);
		result.put("createdAmt", amtSum);
		return result;
	}

	/** 수동 처리 : 행 추가(수동 결과 입력) / 교인·종류 지정 → '30' / 삭제(헌금 미생성 건만) */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int save(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> flexFormData = (Map<String, Object>) saveData.get("flexFormData");
		if (flexFormData == null) return 0;
		String columnTypes = (String) flexFormData.get("columnTypes");

		List<Map<String, Object>> removeList = (List<Map<String, Object>>) flexFormData.get("remove");
		List<Map<String, Object>> addList = (List<Map<String, Object>>) flexFormData.get("add");
		List<Map<String, Object>> editList = (List<Map<String, Object>>) flexFormData.get("edit");

		for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (mapper.deleteCmsResult(row) != 1) throw BusinessException.create("헌금이 생성된 결과 행은 삭제할 수 없습니다. [" + row.get("acctHolderNm") + "]");
			resultCount++;
		}
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (row.get("withdrawDt") == null) throw BusinessException.create("출금일을 입력하세요.");
			if (ErpUtil.convertDouble(row.get("withdrawAmt")) <= 0) throw BusinessException.create("출금 금액은 0보다 커야 합니다.");
			if (isEmpty(row.get("resultCd"))) row.put("resultCd", "0000");
			if (isEmpty(row.get("fileNm"))) row.put("fileNm", "MANUAL");
			decideManualState(row);
			mapper.insertCmsResult(row);   // selectKey 로 resultSeq 채번
			resultCount++;
		}
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			decideManualState(row);
			if (mapper.updateCmsResultManual(row) != 1) throw BusinessException.create("헌금이 생성된 행은 수정할 수 없습니다. [" + row.get("acctHolderNm") + "]");
			resultCount++;
		}
		return resultCount;
	}

	/** 교인·종류가 모두 지정되면 '30' 수동매칭, 아니면 '40' 미매칭(출금 실패는 '90') */
	private void decideManualState(Map<String, Object> row) {
		if (!"0000".equals(String.valueOf(row.get("resultCd")))) {
			row.put("matchSt", "90");
			return;
		}
		if (!isEmpty(row.get("custCd")) && !isEmpty(row.get("offeringCd"))) {
			if (mapper.selectMemberOne(toSponsorParam(row)) == null) throw BusinessException.create("교인(후원자)으로 등록되지 않은 코드입니다. [" + row.get("custCd") + "]");
			row.put("matchSt", "30");
			row.put("matchReasonTxt", "수동 지정");
		} else {
			row.put("matchSt", "40");
			if (isEmpty(row.get("matchReasonTxt"))) row.put("matchReasonTxt", isEmpty(row.get("custCd")) ? "교인 미지정" : "약정 종류 미지정");
		}
	}

	private static Map<String, Object> toSponsorParam(Map<String, Object> row) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("corpCd", row.get("corpCd"));
		p.put("custCdSponsor", row.get("custCd"));
		return p;
	}

	/** 주차(일요일 시작) 계산 : OfferingQuickRegServiceImpl.withWeek 와 동일 */
	private static void withWeek(Map<String, Object> row) {
		Object dtObj = row.get("supportDt");
		if (dtObj == null) return;
		Date dt = dtObj instanceof Date ? (Date) dtObj : parseDate(dtObj);
		if (dt == null) return;
		Calendar c = Calendar.getInstance();
		c.setTime(dt);
		c.setFirstDayOfWeek(Calendar.SUNDAY);
		c.setMinimalDaysInFirstWeek(1);
		row.put("closeYear", String.valueOf(c.get(Calendar.YEAR)));
		row.put("closeWeek", c.get(Calendar.WEEK_OF_YEAR));
	}

	private static void normalizeDate(Map<String, Object> p) {
		if (p.get("withdrawDt") != null && !(p.get("withdrawDt") instanceof Date)) p.put("withdrawDt", parseDate(p.get("withdrawDt")));
	}

	private static Date parseDate(Object o) {
		try {
			String d = String.valueOf(o).replaceAll("[^0-9]", "");
			if (d.length() < 8) return null;
			return new java.text.SimpleDateFormat("yyyyMMdd").parse(d.substring(0, 8));
		} catch (Exception e) {
			return null;
		}
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
