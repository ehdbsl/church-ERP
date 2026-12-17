package com.vmerp.business.chm.receipt_mgm.receipt_issue_reg;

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
public class ReceiptIssueRegServiceImpl implements ReceiptIssueRegService {

	@Autowired ReceiptIssueRegMapper mapper;

	@Override
	public List<ErpMap> queryTarget(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		if (isEmpty(paramMap.get("receiptYear"))) throw BusinessException.create("귀속연도를 선택하세요.");
		return mapper.selectReceiptTargetList(paramMap);
	}

	/** KPI : 필터 없이 연도 전체 기준 */
	@Override
	public Map<String, Object> queryKpi(Map<String, Object> paramMap) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("corpCd", SecurityUtils.getCorpCd());
		p.put("receiptYear", paramMap.get("receiptYear"));
		if (isEmpty(p.get("receiptYear"))) throw BusinessException.create("귀속연도를 선택하세요.");
		List<ErpMap> all = mapper.selectReceiptTargetList(p);
		int issued = 0, sent = 0, hold = 0, recv10 = 0, recv20 = 0, recv30 = 0, recv40 = 0;
		double totalAmt = 0;
		for (ErpMap r : all) {
			String st = String.valueOf(r.get("issueSt"));
			if ("20".equals(st) || "30".equals(st)) issued++;
			if ("30".equals(st)) sent++;
			if ("40".equals(st)) hold++;
			String rt = String.valueOf(r.get("recvTp"));
			if ("10".equals(rt)) recv10++; else if ("20".equals(rt)) recv20++; else if ("30".equals(rt)) recv30++; else recv40++;
			totalAmt += ErpUtil.convertDouble(r.get("totalAmt"));
		}
		Map<String, Object> kpi = new HashMap<String, Object>();
		kpi.put("targetCnt", all.size());
		kpi.put("totalAmt", totalAmt);
		kpi.put("issuedCnt", issued);
		kpi.put("sentCnt", sent);
		kpi.put("holdCnt", hold);
		kpi.put("recvTxt", "알림톡 " + recv10 + " · 메일 " + recv20 + " · 우편 " + recv30 + " · 직접 " + recv40);
		return kpi;
	}

	/** 선택 생성 : 합산 금액 재계산 → MERGE, 주민번호 없으면 '40' 보류 */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int issue(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		String receiptYear = paramMap.get("receiptYear") == null ? null : String.valueOf(paramMap.get("receiptYear"));
		List<String> custCdList = (List<String>) paramMap.get("custCdList");
		if (isEmpty(receiptYear)) throw BusinessException.create("귀속연도를 선택하세요.");
		if (custCdList == null || custCdList.isEmpty()) throw BusinessException.create("발급할 교인을 선택하세요.");

		int cnt = 0;
		for (String custCd : custCdList) {
			Map<String, Object> p = new HashMap<String, Object>();
			p.put("corpCd", corpCd);
			p.put("receiptYear", receiptYear);
			p.put("custCd", custCd);
			List<ErpMap> t = mapper.selectReceiptTargetList(p);
			if (t.isEmpty()) throw BusinessException.create("발급 대상이 아닙니다. (연간 헌금 없음) [" + custCd + "]");
			ErpMap row = t.get(0);
			if ("30".equals(String.valueOf(row.get("issueSt")))) continue;   // 이미 발송 완료
			Map<String, Object> s = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			s.put("corpCd", corpCd);
			s.put("receiptYear", receiptYear);
			s.put("custCd", custCd);
			s.put("totalAmt", row.get("totalAmt"));
			s.put("familyCustTxt", row.get("familyCustTxt"));
			s.put("recvTp", row.get("recvTp"));
			boolean noRrn = "0".equals(String.valueOf(row.get("bizregYn")));
			s.put("issueSt", noRrn ? "40" : "20");
			s.put("remarkTxt", noRrn ? "주민번호 미등록" : null);
			mapper.mergeReceipt(s);
			// TODO: PDF 생성(서식 41 종교단체 기부금영수증) → MinIO 저장 → CHM_RECEIPT.FILE_ID 갱신
			cnt++;
		}
		return cnt;
	}

	/** 발송 : 생성 완료('20') 건만 '30' 발송 완료 처리 */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int send(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		String receiptYear = paramMap.get("receiptYear") == null ? null : String.valueOf(paramMap.get("receiptYear"));
		List<String> custCdList = (List<String>) paramMap.get("custCdList");
		if (isEmpty(receiptYear)) throw BusinessException.create("귀속연도를 선택하세요.");
		if (custCdList == null || custCdList.isEmpty()) throw BusinessException.create("발송할 교인을 선택하세요.");
		int cnt = 0;
		for (String custCd : custCdList) {
			Map<String, Object> s = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			s.put("corpCd", corpCd);
			s.put("receiptYear", receiptYear);
			s.put("custCd", custCd);
			// TODO: 수령방식(RECV_TP)별 알림톡(템플릿 '기부금영수증 안내') / 메일 API 발송 후 SEND_RESULT_TXT 기록. 우편·직접은 상태만 변경.
			s.put("sendResultTxt", "발송 요청 (API 연동 전)");
			cnt += mapper.updateReceiptSent(s);
		}
		if (cnt == 0) throw BusinessException.create("발송 가능한(생성 완료) 영수증이 없습니다. 먼저 [선택 생성]을 실행하세요.");
		return cnt;
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
