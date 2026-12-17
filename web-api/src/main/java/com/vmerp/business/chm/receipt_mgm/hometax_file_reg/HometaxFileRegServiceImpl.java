package com.vmerp.business.chm.receipt_mgm.hometax_file_reg;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

@Service
public class HometaxFileRegServiceImpl implements HometaxFileRegService {

	private static final Logger log = LoggerFactory.getLogger(HometaxFileRegServiceImpl.class);

	/** 기부단체 유형 : 41 종교단체 */
	private static final String DONATION_TP = "41";

	@Autowired HometaxFileRegMapper mapper;

	/** 대상 + 검증 (주민번호 미등록 ✖ / 성명 불일치 TODO) */
	@Override
	public List<ErpMap> queryTarget(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		if (isEmpty(paramMap.get("receiptYear"))) throw BusinessException.create("귀속연도를 선택하세요.");
		List<ErpMap> list = mapper.selectHometaxTargetList(paramMap);
		for (ErpMap r : list) validateRow(r);
		return list;
	}

	private static void validateRow(ErpMap r) {
		r.put("donationTp", DONATION_TP);
		if ("0".equals(String.valueOf(r.get("bizregYn")))) {
			r.put("validSt", "30");          // 오류
			r.put("validTxt", "✖");
			r.put("errTxt", "주민번호 미등록");
		} else if (!"1".equals(String.valueOf(r.get("bizregLenOkYn")))) {
			r.put("validSt", "30");
			r.put("validTxt", "✖");
			r.put("errTxt", "주민번호 자릿수 오류");
		} else {
			// TODO: 성명 불일치(개명) 검증 — 국세청 실명 확인 연동 전까지 경고 없음
			r.put("validSt", "10");
			r.put("validTxt", "✔");
			r.put("errTxt", "");
		}
	}

	/** 제출 파일 생성 : 고정길이 텍스트 (레이아웃 임시) + CHM_HOMETAX_FILE 이력 */
	@Override
	@Transactional
	public Map<String, Object> generate(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		String receiptYear = paramMap.get("receiptYear") == null ? null : String.valueOf(paramMap.get("receiptYear"));
		if (isEmpty(receiptYear)) throw BusinessException.create("귀속연도를 선택하세요.");
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("corpCd", corpCd);
		p.put("receiptYear", receiptYear);

		ErpMap profile = mapper.selectCorpProfile(p);
		String orgRegNo = profile == null || profile.get("orgRegNo") == null ? null : String.valueOf(profile.get("orgRegNo"));
		if (isEmpty(orgRegNo)) throw BusinessException.create("교회 고유번호(CHM_CORP_PROFILE.ORG_REG_NO)가 등록되지 않았습니다. 교회 프로필을 먼저 등록하세요.");

		List<ErpMap> all = mapper.selectHometaxTargetList(p);
		List<ErpMap> valid = new ArrayList<ErpMap>();
		List<String> custCdList = new ArrayList<String>();
		int errCnt = 0;
		for (ErpMap r : all) {
			validateRow(r);
			if ("10".equals(String.valueOf(r.get("validSt")))) {
				valid.add(r);
				custCdList.add(String.valueOf(r.get("custCd")));
			} else {
				errCnt++;
			}
		}
		if (valid.isEmpty()) throw BusinessException.create("검증을 통과한 제출 대상이 없습니다.");

		// 주민번호 복호화 (파일 생성 시에만, 감사 로그)
		p.put("custCdList", custCdList);
		Map<String, String> rrnMap = new HashMap<String, String>();
		for (ErpMap d : mapper.selectBizregDecList(p)) {
			rrnMap.put(String.valueOf(d.get("custCd")), d.get("bizregNo") == null ? "" : String.valueOf(d.get("bizregNo")).replaceAll("[^0-9]", ""));
		}
		log.info("[HOMETAX] 주민번호 복호화 {}건 (귀속연도 {}, 회사 {}, 사용자 {})", rrnMap.size(), receiptYear, corpCd, SecurityUtils.getUserId());

		// TODO: 국세청 기부금 명세서 전자신고 서식(홈택스 제출 레이아웃) 확정 후 레코드 길이·항목 순서 교체. 아래는 임시 고정길이.
		// 헤더 : 'H' + 단체고유번호(13) + 기부유형(2) + 귀속연도(4) + 건수(7) + 총액(15)
		// 상세 : 'D' + 주민번호(13) + 성명(40byte) + 기부유형(2) + 금액(15) + 건수(7) + 교인번호(10)
		// 트레일러 : 'T' + 건수(7) + 총액(15)
		StringBuilder sb = new StringBuilder();
		long total = 0;
		StringBuilder body = new StringBuilder();
		for (ErpMap r : valid) {
			long amt = (long) ErpUtil.convertDouble(r.get("totalAmt"));
			total += amt;
			String custCd = String.valueOf(r.get("custCd"));
			String rrn = rrnMap.containsKey(custCd) ? rrnMap.get(custCd) : "";
			if (rrn.length() != 13) throw BusinessException.create("주민번호 자릿수 오류 [" + custCd + "]");
			body.append('D')
				.append(ErpUtil.subStringBytePadding(rrn, 13, ' '))
				.append(ErpUtil.subStringBytePadding(r.get("custNm") == null ? "" : String.valueOf(r.get("custNm")), 40, ' '))
				.append(DONATION_TP)
				.append(lpad(amt, 15))
				.append(lpad((long) ErpUtil.convertDouble(r.get("rowCnt")), 7))
				.append(ErpUtil.subStringBytePadding(String.valueOf(r.get("custCd")), 10, ' '))
				.append("\r\n");
		}
		sb.append('H')
			.append(ErpUtil.subStringBytePadding(orgRegNo.replaceAll("[^0-9]", ""), 13, ' '))
			.append(DONATION_TP)
			.append(receiptYear)
			.append(lpad(valid.size(), 7))
			.append(lpad(total, 15))
			.append("\r\n")
			.append(body)
			.append('T').append(lpad(valid.size(), 7)).append(lpad(total, 15)).append("\r\n");

		Map<String, Object> s = ErpUtil.convertSaveMap(new HashMap<String, Object>());
		s.put("corpCd", corpCd);
		s.put("receiptYear", receiptYear);
		s.put("rowCnt", valid.size());
		s.put("totalAmt", total);
		s.put("errCnt", errCnt);
		s.put("remarkTxt", paramMap.get("remarkTxt"));
		s.put("fileNm", "HOMETAX_" + receiptYear + ".txt");   // selectKey 로 submitSeq 채번 후 파일명 확정
		mapper.insertHometaxFile(s);
		String fileNm = "HOMETAX_" + receiptYear + "_" + s.get("submitSeq") + ".txt";
		// TODO: 생성 파일 MinIO 보관 → CHM_HOMETAX_FILE.FILE_ID 갱신

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("fileNm", fileNm);
		result.put("submitSeq", s.get("submitSeq"));
		result.put("rowCnt", valid.size());
		result.put("totalAmt", total);
		result.put("errCnt", errCnt);
		result.put("content", sb.toString());
		return result;
	}

	@Override
	public List<ErpMap> queryHistory(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectHometaxFileList(paramMap);
	}

	@Override
	@Transactional
	public int complete(Map<String, Object> paramMap) {
		Map<String, Object> p = ErpUtil.convertSaveMap(paramMap);
		p.put("corpCd", SecurityUtils.getCorpCd());
		if (isEmpty(p.get("receiptYear")) || isEmpty(p.get("submitSeq"))) throw BusinessException.create("제출 이력을 선택하세요.");
		if (mapper.updateHometaxFileSubmit(p) != 1) throw BusinessException.create("제출 완료 처리 대상을 확인하세요.");
		return 1;
	}

	private static String lpad(long n, int len) {
		String s = String.valueOf(n);
		StringBuilder sb = new StringBuilder();
		for (int i = s.length(); i < len; i++) sb.append('0');
		return sb.append(s).toString();
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
