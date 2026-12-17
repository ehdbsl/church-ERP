package com.vmerp.business.chm.offering_mgm.offering_quick_reg;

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
public class OfferingQuickRegServiceImpl implements OfferingQuickRegService {

	@Autowired OfferingQuickRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectOfferingList(paramMap);
	}

	@Override
	public Map<String, Object> querySummary(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("total", mapper.selectOfferingTotal(paramMap));
		result.put("byType", mapper.selectOfferingByType(paramMap));
		result.put("closeYn", mapper.selectWeekCloseYn(withWeek(paramMap)));
		return result;
	}

	@Override
	public List<ErpMap> queryMember(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectMemberCandidate(paramMap);
	}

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

		// 삭제
		for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			checkNotClosed(row);
			mapper.deleteChmOffering(row);
			if (mapper.deleteFimSupportReceive(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요. 전표가 생성된 헌금은 주차 마감 해제 후 삭제합니다.");
			resultCount++;
		}
		// 추가
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			prepare(row);
			checkNotClosed(row);
			mapper.insertFimSupportReceive(row);   // selectKey 로 supportSeq 채번
			mapper.insertChmOffering(row);
			resultCount++;
		}
		// 수정
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			prepare(row);
			checkNotClosed(row);
			if (mapper.updateFimSupportReceive(row) != 1) throw BusinessException.create("수정 대상을 확인하세요. 전표가 생성된 헌금은 수정할 수 없습니다.");
			if (mapper.updateChmOffering(row) == 0) mapper.insertChmOffering(row);
			resultCount++;
		}
		return resultCount;
	}

	/** 교인·헌금종류 검증 + FIM_SUPPORT_RECEIVE 필수값 채움 */
	private void prepare(Map<String, Object> row) {
		if (isEmpty(row.get("supportDt"))) throw BusinessException.create("헌금일을 입력하세요.");
		if (isEmpty(row.get("offeringCd"))) throw BusinessException.create("헌금 종류를 선택하세요.");
		Object amt = row.get("supportAmt");
		if (amt == null || ErpUtil.convertDouble(amt) <= 0) throw BusinessException.create("헌금 금액은 0보다 커야 합니다.");

		ErpMap tp = mapper.selectOfferingTp(row);
		if (tp == null) throw BusinessException.create("등록되지 않은 헌금 종류입니다. [" + row.get("offeringCd") + "]");
		row.put("supportKd", tp.get("supportKd"));
		row.put("acctCd", tp.get("acctCd"));
		if (isEmpty(row.get("spcmNm"))) row.put("spcmNm", tp.get("offeringNm"));
		if (isEmpty(row.get("supportTxt"))) row.put("supportTxt", tp.get("offeringNm"));
		if (isEmpty(row.get("depositMethodTp"))) row.put("depositMethodTp", tp.get("depositMethodTp"));

		boolean unsigned = "1".equals(String.valueOf(row.get("unsignedYn")));
		if (unsigned) {
			row.put("custCdSponsor", null);
			if (isEmpty(row.get("sponsorNm"))) row.put("sponsorNm", "무명");
			row.put("sponsorTp", "11");  // 개인
		} else {
			if (isEmpty(row.get("custCdSponsor"))) throw BusinessException.create("교인을 선택하세요. 무기명 헌금은 '무기명'을 체크하세요.");
			ErpMap m = mapper.selectMemberOne(row);
			if (m == null) throw BusinessException.create("교인으로 등록되지 않은 코드입니다. [" + row.get("custCdSponsor") + "]");
			row.put("sponsorNm", m.get("custNm"));
			row.put("sponsorTp", m.get("sponsorTp"));
			row.put("noneProfitCorpTp", m.get("noneProfitCorpTp"));
			row.put("fundRaiserTp", m.get("fundRaiserTp"));
			row.put("donationPartyTp", m.get("donationPartyTp"));
		}
		if (isEmpty(row.get("regDt"))) row.put("regDt", new Date());
		withWeek(row);
	}

	/** 주차(일요일 시작) 계산 : closeYear / closeWeek */
	private Map<String, Object> withWeek(Map<String, Object> row) {
		Object dtObj = row.get("supportDt");
		if (dtObj == null) return row;
		Date dt = dtObj instanceof Date ? (Date) dtObj : parseDate(String.valueOf(dtObj));
		if (dt == null) return row;
		Calendar c = Calendar.getInstance();
		c.setTime(dt);
		c.setFirstDayOfWeek(Calendar.SUNDAY);
		c.setMinimalDaysInFirstWeek(1);
		row.put("closeYear", String.valueOf(c.get(Calendar.YEAR)));
		row.put("closeWeek", c.get(Calendar.WEEK_OF_YEAR));
		return row;
	}

	private void checkNotClosed(Map<String, Object> row) {
		withWeek(row);
		if ("1".equals(mapper.selectWeekCloseYn(row))) {
			throw BusinessException.create("마감된 주차의 헌금입니다. 주차 마감 해제 후 수정하세요. [" + row.get("closeYear") + "년 " + row.get("closeWeek") + "주차]");
		}
	}

	private static Date parseDate(String s) {
		try {
			String d = s.replaceAll("[^0-9]", "");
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
