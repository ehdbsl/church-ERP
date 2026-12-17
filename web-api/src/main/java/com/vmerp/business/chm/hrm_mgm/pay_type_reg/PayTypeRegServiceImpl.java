package com.vmerp.business.chm.hrm_mgm.pay_type_reg;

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

/**
 * 종교인 소득 급여 유형 서비스.
 *
 * 간이세액 계산(종교인 기타소득, PAY_TP '10') — 소득세법 §21 종교인소득 필요경비 구간 :
 *   연간 과세급여(월 과세급여 × 12) 기준
 *   - 2천만 이하              : 80%
 *   - 2천만 초과 ~ 4천만 이하 : 1,600만 + 초과분 50%
 *   - 4천만 초과 ~ 6천만 이하 : 2,600만 + 초과분 30%
 *   - 6천만 초과              : 3,200만 + 초과분 20%
 *   소득세 = (연간 과세급여 − 필요경비) × 20% ÷ 12, 지방소득세 = 소득세 × 10%
 * TODO: 위 공식은 월 환산을 연간/12 로 단순화한 임시 계산. 종교인 간이세액표(국세청 고시) 적용 및 부양가족 공제 반영 필요.
 * TODO: 근로소득(PAY_TP '30') 및 종교인 근로소득 선택(PAY_TP '20')은 근로소득 간이세액표 연동 전까지 0 처리.
 */
@Service
public class PayTypeRegServiceImpl implements PayTypeRegService {

	@Autowired PayTypeRegMapper mapper;

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		paramMap.put("payYm", payYm(paramMap.get("payYm")));
		return mapper.selectPayTypeList(paramMap);
	}

	@Override
	public ErpMap querySummary(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		paramMap.put("payYm", payYm(paramMap.get("payYm")));
		return mapper.selectPaySummary(paramMap);
	}

	/** 그리드 add/edit 행의 PAY_AMT/NONTAX_AMT 로 세액 재계산 후 CHM_PAY_MONTH MERGE */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int recalc(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();
		String ym = payYm(saveData.get("payYm"));
		Map<String, Object> flexFormData = (Map<String, Object>) saveData.get("flexFormData");
		if (flexFormData == null) return 0;
		String columnTypes = (String) flexFormData.get("columnTypes");
		List<Map<String, Object>> rows = ErpUtil.unionList(
				(List<Map<String, Object>>) flexFormData.get("add"),
				(List<Map<String, Object>>) flexFormData.get("edit"));

		for (int i = 0, len = rows == null ? 0 : rows.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(rows.get(i), columnTypes);
			row.put("corpCd", corpCd);
			row.put("payYm", ym);
			if (isEmpty(row.get("empNo"))) throw BusinessException.create("사번이 없는 행이 있습니다.");

			long payAmt = toLong(row.get("payAmt"));
			long nontaxAmt = toLong(row.get("nontaxAmt"));
			if (payAmt < 0 || nontaxAmt < 0) throw BusinessException.create("급여·비과세 금액은 0 이상이어야 합니다. [" + row.get("empNo") + "]");
			if (nontaxAmt > payAmt) throw BusinessException.create("비과세가 월 급여보다 큽니다. [" + row.get("empNo") + "]");

			// 귀속월 기준 적용 급여유형 (그리드 값이 없으면 DB 재조회)
			String payTp = str(row.get("payTp"));
			if (isEmpty(payTp)) {
				ErpMap t = mapper.selectCurrentPayType(row);
				payTp = t == null ? "30" : str(t.get("payTp"));
			}
			long[] tax = calcTax(payTp, payAmt, nontaxAmt);
			row.put("payAmt", payAmt);
			row.put("nontaxAmt", nontaxAmt);
			row.put("incomeTaxAmt", tax[0]);
			row.put("localTaxAmt", tax[1]);
			mapper.mergePayMonth(row);
			resultCount++;
		}
		return resultCount;
	}

	/**
	 * 간이세액 계산. 반환 [소득세, 지방소득세] (10원 미만 절사)
	 */
	static long[] calcTax(String payTp, long payAmt, long nontaxAmt) {
		long taxableMonth = Math.max(0, payAmt - nontaxAmt);
		if ("10".equals(payTp)) {
			long annual = taxableMonth * 12;
			long expense;
			if (annual <= 20000000L) {
				expense = Math.round(annual * 0.8);
			} else if (annual <= 40000000L) {
				expense = 16000000L + Math.round((annual - 20000000L) * 0.5);
			} else if (annual <= 60000000L) {
				expense = 26000000L + Math.round((annual - 40000000L) * 0.3);
			} else {
				expense = 32000000L + Math.round((annual - 60000000L) * 0.2);
			}
			long income = Math.max(0, annual - expense);
			// TODO: 종교인 간이세액표(기타소득 20% 단일세율 원천징수) 적용 — 현재는 단순 20% ÷ 12 월 환산
			long incomeTax = floor10(Math.round(income * 0.20 / 12.0));
			long localTax = floor10(Math.round(incomeTax * 0.1));
			return new long[] { incomeTax, localTax };
		}
		// TODO: 근로소득 간이세액표(PAY_TP 20/30) 연동 — 연동 전까지 0
		return new long[] { 0L, 0L };
	}

	private static long floor10(long v) {
		return v < 0 ? 0 : (v / 10) * 10;
	}

	/** 우측 폼 : 급여유형 설정 저장 */
	@Override
	@Transactional
	public int savePayType(Map<String, Object> saveData) {
		Map<String, Object> row = ErpUtil.convertSaveMap(saveData, "applyFrDt");   // 적용 시작일 문자열 → Date
		row.put("corpCd", SecurityUtils.getCorpCd());
		if (isEmpty(row.get("empNo"))) throw BusinessException.create("사원을 선택하세요.");
		if (isEmpty(row.get("payTp"))) throw BusinessException.create("급여 유형을 선택하세요.");
		if (isEmpty(row.get("applyFrDt"))) throw BusinessException.create("적용 시작일을 입력하세요.");

		String payTp = str(row.get("payTp"));
		boolean religious = "10".equals(payTp);
		if (isEmpty(row.get("taxMethodTp"))) row.put("taxMethodTp", religious ? "10" : "20");
		if (isEmpty(row.get("expenseRateTp"))) row.put("expenseRateTp", "10");
		if (isEmpty(row.get("simpleTaxYn"))) row.put("simpleTaxYn", "1");
		if (isEmpty(row.get("formTp"))) row.put("formTp", religious ? "10" : "20");
		if (isEmpty(row.get("yearEndTp"))) row.put("yearEndTp", religious ? "10" : "20");

		if (mapper.selectPayTypeOne(row) == null) {
			return mapper.insertPayType(row);
		}
		return mapper.updatePayType(row);
	}

	private static String payYm(Object o) {
		String s = o == null ? "" : String.valueOf(o).replaceAll("[^0-9]", "");
		if (s.length() < 6) throw BusinessException.create("귀속연월을 입력하세요. (yyyyMM)");
		return s.substring(0, 6);
	}

	private static long toLong(Object o) {
		if (o == null || String.valueOf(o).trim().isEmpty()) return 0L;
		try { return Math.round(Double.parseDouble(String.valueOf(o).replace(",", ""))); }
		catch (NumberFormatException e) { throw BusinessException.create("금액 형식을 확인하세요. [" + o + "]"); }
	}

	private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
	private static boolean isEmpty(Object o) { return o == null || String.valueOf(o).trim().isEmpty(); }

	/** 재계산 결과 미리보기용 (화면 외 호출 대비) */
	public static Map<String, Object> preview(String payTp, long payAmt, long nontaxAmt) {
		long[] t = calcTax(payTp, payAmt, nontaxAmt);
		Map<String, Object> m = new HashMap<String, Object>();
		m.put("incomeTaxAmt", t[0]);
		m.put("localTaxAmt", t[1]);
		return m;
	}
}
