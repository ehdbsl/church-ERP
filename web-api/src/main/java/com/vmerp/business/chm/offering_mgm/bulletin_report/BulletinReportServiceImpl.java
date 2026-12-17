package com.vmerp.business.chm.offering_mgm.bulletin_report;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

@Service
public class BulletinReportServiceImpl implements BulletinReportService {

	@Autowired BulletinReportMapper mapper;

	@Override
	public List<Map<String, Object>> queryWeeks(Map<String, Object> paramMap) {
		String year = paramMap.get("closeYear") == null ? null : String.valueOf(paramMap.get("closeYear"));
		if (year == null || year.length() != 4) throw BusinessException.create("연도를 선택하세요.");
		return buildWeeks(Integer.parseInt(year));
	}

	@Override
	public Map<String, Object> query(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		paramMap.put("corpCd", corpCd);
		if (isEmpty(paramMap.get("closeYear")) || isEmpty(paramMap.get("closeWeek"))) throw BusinessException.create("주차를 선택하세요.");
		int year = Integer.parseInt(String.valueOf(paramMap.get("closeYear")));
		int week = (int) ErpUtil.convertDouble(paramMap.get("closeWeek"));
		boolean mask = !"0".equals(String.valueOf(paramMap.get("maskYn")));
		boolean compare = !"0".equals(String.valueOf(paramMap.get("compareYn")));
		String formTp = isEmpty(paramMap.get("formTp")) ? "A" : String.valueOf(paramMap.get("formTp"));
		paramMap.put("closeYear", String.valueOf(year));
		paramMap.put("closeWeek", week);
		paramMap.put("maskYn", mask ? "1" : "0");

		Map<String, Object> result = new HashMap<String, Object>();
		Map<String, Object> wk = findWeek(year, week);
		result.put("week", wk);

		// 종류별 합계 (이번 주)
		List<ErpMap> cur = mapper.selectWeekByType(paramMap);
		// 전주
		Map<String, Double> prevMap = new HashMap<String, Double>();
		double prevTotal = 0;
		if (compare) {
			Map<String, Object> pp = new HashMap<String, Object>(paramMap);
			int[] prev = prevWeek(year, week);
			pp.put("closeYear", String.valueOf(prev[0]));
			pp.put("closeWeek", prev[1]);
			for (ErpMap p : mapper.selectWeekByType(pp)) {
				double amt = ErpUtil.convertDouble(p.get("totalAmt"));
				prevMap.put(String.valueOf(p.get("offeringCd")), amt);
				prevTotal += amt;
			}
		}
		// 명단 (A형만)
		Map<String, List<String>> nameMap = new LinkedHashMap<String, List<String>>();
		Map<String, Integer> unsignedMap = new HashMap<String, Integer>();
		if ("A".equals(formTp)) {
			for (ErpMap n : mapper.selectWeekNameList(paramMap)) {
				String cd = String.valueOf(n.get("offeringCd"));
				if ("1".equals(String.valueOf(n.get("unsignedYn")))) {
					unsignedMap.put(cd, (unsignedMap.containsKey(cd) ? unsignedMap.get(cd) : 0) + 1);
					continue;
				}
				List<String> names = nameMap.get(cd);
				if (names == null) { names = new ArrayList<String>(); nameMap.put(cd, names); }
				String nm = String.valueOf(n.get("dispNm"));
				String memo = n.get("memoTxt") == null ? "" : String.valueOf(n.get("memoTxt")).trim();
				names.add(memo.isEmpty() ? nm : nm + "(" + memo + ")");
			}
		}

		List<Map<String, Object>> byType = new ArrayList<Map<String, Object>>();
		long totalCnt = 0;
		double totalAmt = 0;
		for (ErpMap c : cur) {
			Map<String, Object> r = new HashMap<String, Object>(c);
			String cd = String.valueOf(c.get("offeringCd"));
			double amt = ErpUtil.convertDouble(c.get("totalAmt"));
			totalCnt += (long) ErpUtil.convertDouble(c.get("rowCnt"));
			totalAmt += amt;
			Double prevAmt = prevMap.get(cd);
			r.put("prevAmt", prevAmt == null ? 0 : prevAmt);
			r.put("diffRate", rate(amt, prevAmt == null ? 0 : prevAmt));
			List<String> names = nameMap.get(cd);
			r.put("nameList", names == null ? new ArrayList<String>() : names);
			r.put("nameTxt", names == null ? "" : join(names, " "));
			int unsignedCnt = unsignedMap.containsKey(cd) ? unsignedMap.get(cd) : 0;
			r.put("unsignedCnt", unsignedCnt);
			r.put("unsignedTxt", unsignedCnt > 0 ? "무명 " + unsignedCnt + "건" : "");
			byType.add(r);
		}
		Map<String, Object> total = new HashMap<String, Object>();
		total.put("rowCnt", totalCnt);
		total.put("totalAmt", totalAmt);
		total.put("prevAmt", prevTotal);
		total.put("diffRate", rate(totalAmt, prevTotal));
		result.put("byType", byType);
		result.put("total", total);

		ErpMap cum = mapper.selectYearCum(paramMap);
		result.put("cumAmt", cum == null ? 0 : cum.get("cumAmt"));

		ErpMap profile = mapper.selectCorpProfile(paramMap);
		result.put("churchNm", profile == null ? "" : profile.get("churchNm"));
		result.put("telNo", profile == null ? "" : profile.get("telNo"));
		result.put("formTp", formTp);
		result.put("maskYn", mask ? "1" : "0");
		result.put("compareYn", compare ? "1" : "0");
		// TODO: PDF 생성(리포트 서버) + 주보 담당자 메일 발송 — 현재는 화면 미리보기 + window.print()
		return result;
	}

	/** 증감률 (%) 소수 1자리. 전주 0 이면 null */
	private static Object rate(double cur, double prev) {
		if (prev <= 0) return null;
		return Math.round((cur - prev) * 1000 / prev) / 10.0;
	}

	private static String join(List<String> list, String sep) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(sep);
			sb.append(list.get(i));
		}
		return sb.toString();
	}

	/** 연도의 주차 목록 (일요일 시작) — WeekCloseRegServiceImpl.queryWeeks 와 동일 규칙 */
	private static List<Map<String, Object>> buildWeeks(int y) {
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		Calendar c = Calendar.getInstance();
		c.clear();
		c.set(y, Calendar.JANUARY, 1);
		c.add(Calendar.DAY_OF_MONTH, -(c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY));
		int week = 1;
		while (c.get(Calendar.YEAR) <= y) {
			Date fr = c.getTime();
			Calendar t = (Calendar) c.clone();
			t.add(Calendar.DAY_OF_MONTH, 6);
			Map<String, Object> w = new HashMap<String, Object>();
			w.put("closeYear", String.valueOf(y));
			w.put("closeWeek", week);
			w.put("frDt", fr);
			w.put("toDt", t.getTime());
			w.put("weekNm", y + "년 " + week + "주차 (" + new java.text.SimpleDateFormat("MM/dd").format(fr) + ")");
			list.add(w);
			c.add(Calendar.DAY_OF_MONTH, 7);
			week++;
		}
		return list;
	}

	private static Map<String, Object> findWeek(int year, int week) {
		List<Map<String, Object>> weeks = buildWeeks(year);
		for (Map<String, Object> w : weeks) if ((Integer) w.get("closeWeek") == week) return w;
		throw BusinessException.create("존재하지 않는 주차입니다. [" + year + "년 " + week + "주차]");
	}

	private static int[] prevWeek(int year, int week) {
		if (week > 1) return new int[] { year, week - 1 };
		return new int[] { year - 1, buildWeeks(year - 1).size() };
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
