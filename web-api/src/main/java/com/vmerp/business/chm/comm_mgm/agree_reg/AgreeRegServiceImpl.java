package com.vmerp.business.chm.comm_mgm.agree_reg;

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

/**
 * 수신동의·거부 관리 서비스.
 * 저장 시 교인별 현재값과 비교해 값이 바뀐 채널(10 알림톡/SMS, 20 광고성, 30 이메일)마다 CHM_AGREE_HIST 를 쌓는다.
 */
@Service
public class AgreeRegServiceImpl implements AgreeRegService {

	@Autowired AgreeRegMapper mapper;

	private static final String CH_RECV = "10";
	private static final String CH_AD = "20";
	private static final String CH_EMAIL = "30";

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectAgreeList(paramMap);
	}

	@Override
	public ErpMap querySummary(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectAgreeSummary(paramMap);
	}

	@Override
	public List<ErpMap> queryHist(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		if (isEmpty(paramMap.get("custCd"))) throw BusinessException.create("교인을 선택하세요.");
		return mapper.selectAgreeHistList(paramMap);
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

		Object remove = flexFormData.get("remove");
		if (remove instanceof List && !((List<?>) remove).isEmpty()) {
			throw BusinessException.create("수신동의 화면에서는 교인을 삭제할 수 없습니다.");
		}
		List<Map<String, Object>> rows = ErpUtil.unionList(
				(List<Map<String, Object>>) flexFormData.get("add"),
				(List<Map<String, Object>>) flexFormData.get("edit"));

		for (int i = 0, len = rows == null ? 0 : rows.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(rows.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (isEmpty(row.get("custCd"))) throw BusinessException.create("교인코드가 없는 행이 있습니다.");

			ErpMap cur = mapper.selectAgreeOne(row);
			if (cur == null) throw BusinessException.create("교인 확장 정보가 없습니다. 교인 등록에서 교회정보를 먼저 저장하세요. [" + row.get("custCd") + "]");

			String recv = yn(row.get("recvAgreeYn"), "1");
			String ad = yn(row.get("adAgreeYn"), "0");
			String email = yn(row.get("emailAgreeYn"), "1");
			row.put("recvAgreeYn", recv);
			row.put("adAgreeYn", ad);
			row.put("emailAgreeYn", email);

			boolean recvChg = !recv.equals(yn(cur.get("recvAgreeYn"), "1"));
			boolean adChg = !ad.equals(yn(cur.get("adAgreeYn"), "0"));
			boolean emailChg = !email.equals(yn(cur.get("emailAgreeYn"), "1"));

			// 동의일·거부일 자동 보정
			boolean anyAgree = (recvChg && "1".equals(recv)) || (adChg && "1".equals(ad)) || (emailChg && "1".equals(email));
			boolean anyRefuse = (recvChg && "0".equals(recv)) || (adChg && "0".equals(ad)) || (emailChg && "0".equals(email));
			if (anyAgree && isEmpty(row.get("agreeDt"))) row.put("agreeDt", new Date());
			if (anyRefuse && isEmpty(row.get("refuseDt"))) row.put("refuseDt", new Date());
			if (anyRefuse && isEmpty(row.get("agreeMethodTp"))) row.put("agreeMethodTp", "90");

			if (mapper.updateMemberAgree(row) != 1) throw BusinessException.create("수정 대상을 확인하세요. [" + row.get("custCd") + "]");

			if (recvChg) insertHist(row, CH_RECV, recv);
			if (adChg) insertHist(row, CH_AD, ad);
			if (emailChg) insertHist(row, CH_EMAIL, email);
			resultCount++;
		}
		return resultCount;
	}

	private void insertHist(Map<String, Object> row, String channelTp, String agreeYn) {
		Map<String, Object> h = ErpUtil.convertSaveMap(new HashMap<String, Object>());
		h.put("corpCd", row.get("corpCd"));
		h.put("custCd", row.get("custCd"));
		h.put("channelTp", channelTp);
		h.put("agreeYn", agreeYn);
		h.put("methodTp", isEmpty(row.get("agreeMethodTp")) ? "90" : row.get("agreeMethodTp"));
		h.put("remarkTxt", row.get("histRemarkTxt"));
		mapper.insertAgreeHist(h);
	}

	/** true/'1' → '1', false/'0' → '0', 공백 → 기본값 */
	private static String yn(Object o, String def) {
		if (o == null) return def;
		String s = String.valueOf(o).trim();
		if (s.isEmpty()) return def;
		return ("1".equals(s) || "true".equalsIgnoreCase(s) || "Y".equalsIgnoreCase(s)) ? "1" : "0";
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
