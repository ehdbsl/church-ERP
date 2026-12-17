package com.vmerp.business.chm.comm_mgm.msg_send_reg;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.DateUtil;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

/**
 * 알림톡·SMS 발송 서비스.
 * 제외 규칙(REQ-COM-F-004) : 수신거부(RECV_AGREE_YN='0') 제외(법정), 이명·별세·탈퇴(MEMBER_ST 30/40/50) 제외,
 *   휴대폰 없음은 발송 불가 목록으로 별도 count, 광고성 메시지는 광고 동의자(AD_AGREE_YN='1')만, 21~08시 광고성 발송 차단.
 */
@Service
public class MsgSendRegServiceImpl implements MsgSendRegService {

	@Autowired MsgSendRegMapper mapper;

	private static final String EXCLUDE_NONE = "";
	private static final String EXCLUDE_REFUSE = "REFUSE";     // 수신 거부
	private static final String EXCLUDE_NO_MOBILE = "NOMOBILE"; // 휴대폰 없음
	private static final String EXCLUDE_NO_AD = "NOAD";         // 광고 미동의

	@Override
	public List<ErpMap> queryDepts(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectDeptCombo(paramMap);
	}

	@Override
	public Map<String, Object> extractTarget(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		normalizeCond(paramMap);
		List<ErpMap> list = mapper.selectTargetList(paramMap);

		int targetCnt = 0, refuseCnt = 0, noMobileCnt = 0, noAdCnt = 0;
		for (ErpMap row : list) {
			String ex = String.valueOf(row.get("excludeTp") == null ? "" : row.get("excludeTp"));
			if (EXCLUDE_REFUSE.equals(ex)) refuseCnt++;
			else if (EXCLUDE_NO_MOBILE.equals(ex)) noMobileCnt++;
			else if (EXCLUDE_NO_AD.equals(ex)) noAdCnt++;
			else targetCnt++;
		}
		Map<String, Object> summary = new HashMap<String, Object>();
		summary.put("totalCnt", list.size());
		summary.put("targetCnt", targetCnt);
		summary.put("refuseCnt", refuseCnt);
		summary.put("noMobileCnt", noMobileCnt);
		summary.put("noAdCnt", noAdCnt);

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("list", list);
		result.put("summary", summary);
		return result;
	}

	/** 숫자 조건 정리 (빈 문자열 → null) */
	private void normalizeCond(Map<String, Object> p) {
		for (String key : new String[] { "absentWeeks", "ageFr", "ageTo" }) {
			Object v = p.get(key);
			if (v == null || String.valueOf(v).trim().isEmpty()) {
				p.put(key, null);
			} else {
				try { p.put(key, Integer.valueOf(String.valueOf(v).trim())); }
				catch (NumberFormatException e) { throw BusinessException.create("숫자 조건을 확인하세요. [" + key + "]"); }
			}
		}
		if (isEmpty(p.get("adYn"))) p.put("adYn", "0");
		if (isEmpty(p.get("excludeDropYn"))) p.put("excludeDropYn", "1");
	}

	/**
	 * 발송 등록.
	 * saveData : channelTp, templateCd, templateNm, senderNo, reserveDatetime(yyyy-MM-dd HH:mm), msgTxt, adYn,
	 *            testYn, testMobilNo, cond(대상 조건 Map), targets(대상 목록 List)
	 */
	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public Map<String, Object> send(Map<String, Object> saveData) {
		String corpCd = SecurityUtils.getCorpCd();
		String channelTp = str(saveData.get("channelTp"));
		String msgTxt = str(saveData.get("msgTxt"));
		String adYn = isEmpty(saveData.get("adYn")) ? "0" : str(saveData.get("adYn"));
		boolean test = "1".equals(str(saveData.get("testYn")));

		if (isEmpty(channelTp)) throw BusinessException.create("발송 채널을 선택하세요.");
		if (isEmpty(msgTxt)) throw BusinessException.create("메시지 내용을 입력하세요.");
		if (msgTxt.length() > 2000) throw BusinessException.create("메시지 내용은 2,000자 이내로 입력하세요.");

		Date reserve = parseDateTime(saveData.get("reserveDatetime"));
		if (reserve != null && reserve.before(new Date())) throw BusinessException.create("예약일시는 현재 이후여야 합니다.");
		if ("1".equals(adYn)) checkAdTime(reserve == null ? new Date() : reserve);

		// 대상
		List<Map<String, Object>> targets = new ArrayList<Map<String, Object>>();
		if (test) {
			String mobil = str(saveData.get("testMobilNo"));
			if (isEmpty(mobil)) throw BusinessException.create("테스트 발송 휴대폰 번호를 입력하세요.");
			Map<String, Object> t = new HashMap<String, Object>();
			t.put("custCd", "TEST");
			t.put("custNm", "테스트");
			t.put("parishNm", "");
			t.put("hoMobilNo", mobil);
			targets.add(t);
		} else {
			List<Map<String, Object>> src = (List<Map<String, Object>>) saveData.get("targets");
			for (int i = 0, len = src == null ? 0 : src.size(); i < len; i++) {
				Map<String, Object> r = src.get(i);
				if (r == null) continue;
				if (!isEmpty(r.get("excludeTp"))) continue;             // 제외 사유 있는 행은 발송 제외
				if (isEmpty(r.get("custCd")) || isEmpty(r.get("hoMobilNo"))) continue;
				targets.add(r);
			}
			if (targets.isEmpty()) throw BusinessException.create("발송 대상이 없습니다. 대상을 먼저 추출하세요.");
		}

		// 마스터
		Map<String, Object> send = ErpUtil.convertSaveMap(new HashMap<String, Object>());
		send.put("corpCd", corpCd);
		send.put("channelTp", channelTp);
		send.put("templateCd", saveData.get("templateCd"));
		send.put("templateNm", (test ? "[테스트] " : "") + str(saveData.get("templateNm")));
		send.put("senderNo", saveData.get("senderNo"));
		send.put("msgTxt", msgTxt);
		send.put("adYn", adYn);
		send.put("reserveDatetime", reserve);
		send.put("condTxt", toJson(saveData.get("cond")));
		send.put("targetCnt", targets.size());
		send.put("sendSt", "10");   // 대기
		mapper.insertMsgSend(send);
		int sendSeq = ((Number) send.get("sendSeq")).intValue();

		// 상세 : 치환 본문
		int dtlSeq = 0;
		for (Map<String, Object> t : targets) {
			Map<String, Object> d = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			d.put("corpCd", corpCd);
			d.put("sendSeq", sendSeq);
			d.put("dtlSeq", ++dtlSeq);
			d.put("custCd", t.get("custCd"));
			d.put("mobilNo", t.get("hoMobilNo"));
			d.put("msgTxt", replaceVars(msgTxt, t));
			mapper.insertMsgSendDtl(d);
		}

		// TODO: 알림톡 API 연동 후 SEND_ST(20 발송중→30 완료) / SUCCESS_CNT / FAIL_CNT / COST_AMT 및 DTL.RESULT_CD·RESULT_MSG·SEND_DATETIME 갱신
		//       예약 건(RESERVE_DATETIME)은 배치가 SEND_ST='10' 대기 건을 읽어 예약시각에 API 호출.
		//       CHANNEL_TP '30'(알림톡→SMS)은 알림톡 실패 시 SMS 재발송 분기.

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("sendSeq", sendSeq);
		result.put("targetCnt", targets.size());
		return result;
	}

	/** #{성명} #{교구} 치환 */
	private String replaceVars(String msg, Map<String, Object> t) {
		String s = msg;
		s = s.replace("#{성명}", nvl(t.get("custNm")));
		s = s.replace("#{교구}", nvl(t.get("parishNm")));
		s = s.replace("#{교인코드}", nvl(t.get("custCd")));
		return s.length() > 2000 ? s.substring(0, 2000) : s;
	}

	/** 광고성 메시지 21~08시 발송 차단 (정보통신망법) */
	private void checkAdTime(Date at) {
		Calendar c = Calendar.getInstance();
		c.setTime(at);
		int hour = c.get(Calendar.HOUR_OF_DAY);
		if (hour >= 21 || hour < 8) {
			throw BusinessException.create("광고성 메시지는 21시~08시에 발송(예약)할 수 없습니다. 예약 시간을 08시~21시 사이로 조정하세요.");
		}
	}

	private Date parseDateTime(Object v) {
		if (isEmpty(v)) return null;
		String s = String.valueOf(v).trim().replace('T', ' ');
		if (s.length() > 16) s = s.substring(0, 16);
		try {
			return new SimpleDateFormat("yyyy-MM-dd HH:mm").parse(s);
		} catch (ParseException e) {
			throw BusinessException.create("예약일시 형식을 확인하세요. (yyyy-MM-dd HH:mm)");
		}
	}

	private String toJson(Object cond) {
		if (cond == null) return null;
		try {
			String s = new ObjectMapper().writeValueAsString(cond);
			return s.length() > 1000 ? s.substring(0, 1000) : s;
		} catch (Exception e) {
			return null;
		}
	}

	@Override
	public List<ErpMap> queryHistory(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		// 조회 조건 날짜 문자열(yyyyMMdd / yyyy-MM-dd / ISO) → Date
		paramMap.put("histFrDt", isEmpty(paramMap.get("histFrDt")) ? null : DateUtil.parseDate(String.valueOf(paramMap.get("histFrDt"))));
		paramMap.put("histToDt", isEmpty(paramMap.get("histToDt")) ? null : DateUtil.parseDate(String.valueOf(paramMap.get("histToDt"))));
		return mapper.selectHistoryList(paramMap);
	}

	@Override
	public List<ErpMap> queryHistoryDtl(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		if (isEmpty(paramMap.get("sendSeq"))) throw BusinessException.create("발송 건을 선택하세요.");
		return mapper.selectHistoryDtlList(paramMap);
	}

	private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
	private static String nvl(Object o) { return o == null ? "" : String.valueOf(o); }
	private static boolean isEmpty(Object o) { return o == null || String.valueOf(o).trim().isEmpty(); }
}
