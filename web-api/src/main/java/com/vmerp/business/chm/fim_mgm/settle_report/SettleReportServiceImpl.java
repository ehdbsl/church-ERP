package com.vmerp.business.chm.fim_mgm.settle_report;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.DateUtil;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

/**
 * 수입·지출 결산서 서비스.
 * 집행률 = 결산/예산, 증감 = 당년결산/전년결산 − 1, 차기 이월금 = 전기이월(입력) + 수입 합계 − 지출 합계.
 */
@Service
public class SettleReportServiceImpl implements SettleReportService {

	@Autowired SettleReportMapper mapper;

	@Override
	public Map<String, Object> query(Map<String, Object> paramMap) {
		prepare(paramMap);
		List<ErpMap> list = mapper.selectSettleList(paramMap);

		List<ErpMap> income = new ArrayList<ErpMap>();
		List<ErpMap> expense = new ArrayList<ErpMap>();
		long inBudget = 0, inSettle = 0, inPrev = 0, exBudget = 0, exSettle = 0, exPrev = 0;
		for (ErpMap row : list) {
			long b = toLong(row.get("budgetAmt")), s = toLong(row.get("settleAmt")), p = toLong(row.get("prevSettleAmt"));
			row.put("execRate", rate(s, b));
			row.put("changeRate", change(s, p));
			if ("I".equals(String.valueOf(row.get("ioTp")))) {
				income.add(row); inBudget += b; inSettle += s; inPrev += p;
			} else {
				expense.add(row); exBudget += b; exSettle += s; exPrev += p;
			}
		}
		long carryIn = toLong(paramMap.get("carryInAmt"));
		Map<String, Object> total = new HashMap<String, Object>();
		total.put("inBudgetAmt", inBudget);
		total.put("inSettleAmt", inSettle);
		total.put("inPrevSettleAmt", inPrev);
		total.put("inExecRate", rate(inSettle, inBudget));
		total.put("inChangeRate", change(inSettle, inPrev));
		total.put("exBudgetAmt", exBudget);
		total.put("exSettleAmt", exSettle);
		total.put("exPrevSettleAmt", exPrev);
		total.put("exExecRate", rate(exSettle, exBudget));
		total.put("exChangeRate", change(exSettle, exPrev));
		total.put("carryInAmt", carryIn);
		total.put("carryOutAmt", carryIn + inSettle - exSettle);

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("income", income);
		result.put("expense", expense);
		result.put("total", total);
		result.put("itemCnt", list.size());
		return result;
	}

	/** 결산액 집계 : 수입부 = 헌금 원장 합계(FIM_SUPPORT_RECEIVE ∘ CHM_OFFERING ∘ CHM_OFFERING_TP.ACCT_CD BETWEEN 과목 범위) */
	@Override
	@Transactional
	public Map<String, Object> aggregate(Map<String, Object> paramMap) {
		prepare(paramMap);
		if (paramMap.get("frDt") == null || paramMap.get("toDt") == null) throw BusinessException.create("집계 기간을 입력하세요.");
		ErpUtil.convertSaveMap(paramMap);
		int incomeCnt = mapper.mergeIncomeSettleAmt(paramMap);
		// TODO: 지출부 결산액 = FIM_SLIP(전표) 차변 합계를 CHM_SETTLE_ITEM.ACCT_CD_FR~TO 범위로 집계해 MERGE (전표 모듈 계정 구조 확인 후)
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("incomeCnt", incomeCnt);
		result.put("expenseCnt", 0);
		result.put("message", "수입부 " + incomeCnt + "개 과목 집계 완료. 지출부는 전표 집계 연동 전까지 직접 입력합니다.");
		return result;
	}

	/** 예산·결산 직접 편집 : 수입부(flexInData)·지출부(flexExData) edit 행 MERGE */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int save(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();
		String fiscalYear = str(saveData.get("fiscalYear"));
		String formTp = str(saveData.get("formTp"));
		long unit = Math.max(1, toLong(saveData.get("unitDiv")));
		if (fiscalYear.isEmpty() || formTp.isEmpty()) throw BusinessException.create("회계연도·서식을 확인하세요.");

		for (String key : new String[] { "flexInData", "flexExData" }) {
			Map<String, Object> data = (Map<String, Object>) saveData.get(key);
			if (data == null) continue;
			String columnTypes = (String) data.get("columnTypes");
			List<Map<String, Object>> rows = ErpUtil.unionList(
					(List<Map<String, Object>>) data.get("add"),
					(List<Map<String, Object>>) data.get("edit"));
			for (int i = 0, len = rows == null ? 0 : rows.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(rows.get(i), columnTypes);
				row.put("corpCd", corpCd);
				row.put("fiscalYear", fiscalYear);
				row.put("formTp", formTp);
				if (isEmpty(row.get("itemCd"))) throw BusinessException.create("과목코드가 없는 행이 있습니다.");
				row.put("budgetAmt", toLong(row.get("budgetAmt")) * unit);   // 표시 단위 → 원
				row.put("settleAmt", toLong(row.get("settleAmt")) * unit);
				mapper.mergeSettleAmt(row);
				resultCount++;
			}
		}
		return resultCount;
	}

	/** corpCd, fiscalYear(4), prevYear, formTp, unitDiv, frDt/toDt(Date) */
	private void prepare(Map<String, Object> p) {
		p.put("corpCd", SecurityUtils.getCorpCd());
		String fy = str(p.get("fiscalYear")).replaceAll("[^0-9]", "");
		if (fy.length() < 4) throw BusinessException.create("회계연도를 입력하세요.");
		fy = fy.substring(0, 4);
		p.put("fiscalYear", fy);
		p.put("prevYear", String.valueOf(Integer.parseInt(fy) - 1));
		if (isEmpty(p.get("formTp"))) throw BusinessException.create("서식을 선택하세요.");
		long unit = toLong(p.get("unitDiv"));
		p.put("unitDiv", unit <= 0 ? 1 : unit);
		p.put("frDt", toDate(p.get("frDt")));
		p.put("toDt", toDate(p.get("toDt")));
	}

	private static Date toDate(Object o) {
		return isEmpty(o) ? null : DateUtil.parseDate(String.valueOf(o));
	}

	private static Double rate(long settle, long budget) {
		if (budget == 0) return null;
		return Math.round(settle * 10000.0 / budget) / 100.0;
	}

	private static Double change(long cur, long prev) {
		if (prev == 0) return null;
		return Math.round((cur * 10000.0 / prev) - 10000.0) / 100.0;
	}

	private static long toLong(Object o) {
		if (o == null || String.valueOf(o).trim().isEmpty()) return 0L;
		try { return Math.round(Double.parseDouble(String.valueOf(o).replace(",", ""))); }
		catch (NumberFormatException e) { throw BusinessException.create("금액 형식을 확인하세요. [" + o + "]"); }
	}

	private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
	private static boolean isEmpty(Object o) { return o == null || String.valueOf(o).trim().isEmpty(); }
}
