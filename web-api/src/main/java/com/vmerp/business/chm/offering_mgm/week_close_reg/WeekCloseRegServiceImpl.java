package com.vmerp.business.chm.offering_mgm.week_close_reg;

import java.util.ArrayList;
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
public class WeekCloseRegServiceImpl implements WeekCloseRegService {

	@Autowired WeekCloseRegMapper mapper;

	/** 연도의 주차 목록 : 1월 1일이 속한 주(일요일 시작)부터 12월 31일이 속한 주까지 */
	@Override
	public List<Map<String, Object>> queryWeeks(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		String year = paramMap.get("closeYear") == null ? null : String.valueOf(paramMap.get("closeYear"));
		if (year == null || year.length() != 4) throw BusinessException.create("연도를 선택하세요.");
		paramMap.put("corpCd", corpCd);
		Map<Integer, ErpMap> closed = new HashMap<Integer, ErpMap>();
		for (ErpMap h : mapper.selectWeekCloseListByYear(paramMap)) {
			closed.put(toInt(h.get("closeWeek")), h);
		}

		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		int y = Integer.parseInt(year);
		Calendar c = Calendar.getInstance();
		c.clear();
		c.set(y, Calendar.JANUARY, 1);
		c.add(Calendar.DAY_OF_MONTH, -(c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY));  // 1월 1일 이전(또는 당일) 일요일
		int week = 1;
		while (c.get(Calendar.YEAR) <= y) {
			Date fr = c.getTime();
			Calendar t = (Calendar) c.clone();
			t.add(Calendar.DAY_OF_MONTH, 6);
			Date to = t.getTime();
			Map<String, Object> w = new HashMap<String, Object>();
			w.put("closeYear", year);
			w.put("closeWeek", week);
			w.put("frDt", fr);
			w.put("toDt", to);
			ErpMap h = closed.get(week);
			w.put("closeYn", h == null ? "0" : String.valueOf(h.get("closeYn")));
			w.put("weekNm", year + "년 " + week + "주차 (" + fmt(fr) + "~" + fmt(to) + ")" + ("1".equals(w.get("closeYn")) ? " [마감]" : ""));
			list.add(w);
			c.add(Calendar.DAY_OF_MONTH, 7);
			week++;
		}
		return list;
	}

	@Override
	public Map<String, Object> query(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		paramMap.put("corpCd", corpCd);
		checkKey(paramMap);
		Map<String, Object> result = new HashMap<String, Object>();

		ErpMap header = mapper.selectWeekClose(paramMap);
		if (header == null) {
			header = new ErpMap();
			header.put("corpCd", corpCd);
			header.put("closeYear", paramMap.get("closeYear"));
			header.put("closeWeek", paramMap.get("closeWeek"));
			header.put("frDt", paramMap.get("frDt"));
			header.put("toDt", paramMap.get("toDt"));
			header.put("closeYn", "0");
		}
		result.put("header", header);

		// 종류별 대사 : DTL 이 있으면 DTL(입력합계는 현재 집계로 갱신 표시), 없으면 집계로 생성
		List<ErpMap> agg = mapper.selectOfferingAggregate(paramMap);
		List<ErpMap> dtl = mapper.selectWeekCloseDtl(paramMap);
		List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
		Map<String, ErpMap> dtlMap = new HashMap<String, ErpMap>();
		for (ErpMap d : dtl) dtlMap.put(String.valueOf(d.get("offeringCd")), d);
		for (ErpMap a : agg) {
			Map<String, Object> r = new HashMap<String, Object>(a);
			ErpMap d = dtlMap.remove(String.valueOf(a.get("offeringCd")));
			if (d != null) {
				r.put("actualAmt", d.get("actualAmt"));
				r.put("remarkTxt", d.get("remarkTxt"));
				r.put("slipNo", d.get("slipNo"));
				r.put("savedYn", "1");
			} else {
				r.put("actualAmt", a.get("inputAmt"));   // 초기값 = 입력 합계
				r.put("savedYn", "0");
			}
			r.put("diffAmt", ErpUtil.convertDouble(r.get("inputAmt")) - ErpUtil.convertDouble(r.get("actualAmt")));
			rows.add(r);
		}
		// 집계에는 없지만 DTL 에 남아있는 종류 (헌금이 삭제된 경우)
		for (ErpMap d : dtlMap.values()) {
			Map<String, Object> r = new HashMap<String, Object>(d);
			r.put("inputAmt", 0);
			r.put("rowCnt", 0);
			r.put("diffAmt", 0 - ErpUtil.convertDouble(d.get("actualAmt")));
			r.put("savedYn", "1");
			rows.add(r);
		}
		result.put("dtl", rows);

		// 체크리스트
		ErpMap chk = mapper.selectChecklist(paramMap);
		double diffSum = 0;
		for (Map<String, Object> r : rows) diffSum += Math.abs(ErpUtil.convertDouble(r.get("diffAmt")));
		Map<String, Object> checklist = new HashMap<String, Object>();
		long rowCnt = chk == null ? 0 : toLong(chk.get("rowCnt"));
		long unmatchedCnt = chk == null ? 0 : toLong(chk.get("unmatchedCnt"));
		long cmsPendingCnt = chk == null ? 0 : toLong(chk.get("cmsPendingCnt"));
		checklist.put("rowCnt", rowCnt);
		checklist.put("batchCnt", chk == null ? 0 : chk.get("batchCnt"));
		checklist.put("batchTxt", chk == null ? "" : chk.get("batchTxt"));
		checklist.put("inputDoneYn", rowCnt > 0 ? "1" : "0");
		checklist.put("unmatchedCnt", unmatchedCnt);
		checklist.put("unmatchedOkYn", unmatchedCnt == 0 ? "1" : "0");
		checklist.put("diffAmt", diffSum);
		checklist.put("diffOkYn", diffSum == 0 ? "1" : "0");
		checklist.put("verifiedYn", dtl.isEmpty() ? "0" : "1");
		checklist.put("cmsPendingCnt", cmsPendingCnt);
		checklist.put("cmsOkYn", cmsPendingCnt == 0 ? "1" : "0");
		checklist.put("confirmOkYn", isEmpty(header.get("confirmEmpNo")) ? "0" : "1");
		result.put("checklist", checklist);
		return result;
	}

	/** 대사 저장 : 헤더 보장 + DTL MERGE(입력합계는 집계로 재계산, DIFF = 입력 - 실물) */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int verify(Map<String, Object> saveData) {
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> p = ErpUtil.convertSaveMap(saveData);
		p.put("corpCd", corpCd);
		checkKey(p);
		ErpMap header = ensureHeader(p);
		if ("1".equals(String.valueOf(header.get("closeYn")))) throw BusinessException.create("이미 마감된 주차입니다. 마감 해제 후 대사를 수정하세요.");

		Map<String, Double> inputMap = new HashMap<String, Double>();
		Map<String, ErpMap> aggMap = new HashMap<String, ErpMap>();
		for (ErpMap a : mapper.selectOfferingAggregate(p)) {
			inputMap.put(String.valueOf(a.get("offeringCd")), ErpUtil.convertDouble(a.get("inputAmt")));
			aggMap.put(String.valueOf(a.get("offeringCd")), a);
		}
		List<Map<String, Object>> dtlList = (List<Map<String, Object>>) saveData.get("dtlList");
		int cnt = 0;
		for (int i = 0, len = dtlList == null ? 0 : dtlList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(dtlList.get(i));
			row.put("corpCd", corpCd);
			row.put("closeYear", p.get("closeYear"));
			row.put("closeWeek", p.get("closeWeek"));
			String offeringCd = String.valueOf(row.get("offeringCd"));
			ErpMap a = aggMap.get(offeringCd);
			double input = inputMap.containsKey(offeringCd) ? inputMap.get(offeringCd) : 0;
			double actual = ErpUtil.convertDouble(row.get("actualAmt"));
			row.put("inputAmt", input);
			row.put("rowCnt", a == null ? 0 : a.get("rowCnt"));
			row.put("acctCd", a == null ? row.get("acctCd") : a.get("acctCd"));
			row.put("actualAmt", actual);
			row.put("diffAmt", input - actual);
			mapper.mergeWeekCloseDtl(row);
			cnt++;
		}
		// 확인자(재정부장)·비고
		if (!isEmpty(p.get("confirmEmpNo")) || !isEmpty(p.get("remarkTxt"))) mapper.updateWeekCloseConfirm(p);
		return cnt;
	}

	/** 마감 실행 */
	@Override
	@Transactional
	public int close(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> p = ErpUtil.convertSaveMap(paramMap);
		p.put("corpCd", corpCd);
		checkKey(p);
		ErpMap header = ensureHeader(p);
		if ("1".equals(String.valueOf(header.get("closeYn")))) throw BusinessException.create("이미 마감된 주차입니다.");

		ErpMap chk = mapper.selectChecklist(p);
		if (chk == null || toLong(chk.get("rowCnt")) == 0) throw BusinessException.create("해당 주차에 입력된 헌금이 없습니다.");
		if (toLong(chk.get("unmatchedCnt")) > 0) throw BusinessException.create("교인 미매칭 헌금이 " + chk.get("unmatchedCnt") + "건 있습니다. 교인을 지정하거나 무기명으로 처리하세요.");

		List<ErpMap> dtl = mapper.selectWeekCloseDtl(p);
		if (dtl.isEmpty()) throw BusinessException.create("종류별 대사 검증을 먼저 실행하세요.");
		Map<String, Double> inputMap = new HashMap<String, Double>();
		for (ErpMap a : mapper.selectOfferingAggregate(p)) inputMap.put(String.valueOf(a.get("offeringCd")), ErpUtil.convertDouble(a.get("inputAmt")));
		for (ErpMap d : dtl) {
			String cd = String.valueOf(d.get("offeringCd"));
			double input = inputMap.containsKey(cd) ? inputMap.get(cd) : 0;
			double actual = ErpUtil.convertDouble(d.get("actualAmt"));
			if (input != actual) throw BusinessException.create("대사 차액이 있습니다. [" + d.get("offeringNm") + " : " + (long) (input - actual) + "] 실물·입금 합계를 확인 후 다시 검증하세요.");
			inputMap.remove(cd);
		}
		if (!inputMap.isEmpty()) throw BusinessException.create("대사 검증 이후 헌금이 추가된 종류가 있습니다. 대사 검증을 다시 실행하세요.");
		if (!isEmpty(p.get("confirmEmpNo")) || !isEmpty(p.get("remarkTxt"))) mapper.updateWeekCloseConfirm(p);

		// TODO: FIM_SLIP 생성 (종류별 ACCT_CD 차변 현금/대변 수입) — 전표 생성 후 CHM_WEEK_CLOSE.SLIP_NO,
		//       CHM_WEEK_CLOSE_DTL.SLIP_NO/SLIP_SEQ, FIM_SUPPORT_RECEIVE.SLIP_NO 갱신. 현재는 SLIP_NO NULL 유지.
		p.put("closeYn", "1");
		p.put("closeUserId", SecurityUtils.getUserId());
		return mapper.updateWeekCloseYn(p);
	}

	/** 마감 해제 : 권한자만 (메뉴 권한으로 통제). TODO: 전표가 생성된 경우 전표 역분개 처리 */
	@Override
	@Transactional
	public int reopen(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		Map<String, Object> p = ErpUtil.convertSaveMap(paramMap);
		p.put("corpCd", corpCd);
		checkKey(p);
		ErpMap header = mapper.selectWeekClose(p);
		if (header == null || !"1".equals(String.valueOf(header.get("closeYn")))) throw BusinessException.create("마감되지 않은 주차입니다.");
		if (!isEmpty(header.get("slipNo"))) throw BusinessException.create("일괄 전표가 생성된 주차입니다. 전표 삭제 후 해제하세요. [" + header.get("slipNo") + "]");
		p.put("closeYn", "0");
		p.put("closeUserId", null);
		return mapper.updateWeekCloseYn(p);
	}

	private ErpMap ensureHeader(Map<String, Object> p) {
		ErpMap header = mapper.selectWeekClose(p);
		if (header == null) {
			if (p.get("frDt") == null || p.get("toDt") == null) throw BusinessException.create("주차의 시작일·종료일이 없습니다. 주차를 다시 선택하세요.");
			mapper.insertWeekClose(p);
			header = mapper.selectWeekClose(p);
		}
		return header;
	}

	/** 키 검증 + 주차 기간(yyyy-MM-dd 문자열) → Date 변환 */
	private static void checkKey(Map<String, Object> p) {
		if (isEmpty(p.get("closeYear")) || isEmpty(p.get("closeWeek"))) throw BusinessException.create("마감 주차를 선택하세요.");
		p.put("frDt", parseDate(p.get("frDt")));
		p.put("toDt", parseDate(p.get("toDt")));
	}

	private static Date parseDate(Object o) {
		if (o == null) return null;
		if (o instanceof Date) return (Date) o;
		try {
			String d = String.valueOf(o).replaceAll("[^0-9]", "");
			if (d.length() < 8) return null;
			return new java.text.SimpleDateFormat("yyyyMMdd").parse(d.substring(0, 8));
		} catch (Exception e) {
			return null;
		}
	}

	private static String fmt(Date d) {
		return new java.text.SimpleDateFormat("MM/dd").format(d);
	}

	private static int toInt(Object o) {
		return o == null ? 0 : (int) ErpUtil.convertDouble(o);
	}

	private static long toLong(Object o) {
		return o == null ? 0 : (long) ErpUtil.convertDouble(o);
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
