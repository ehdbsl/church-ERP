package com.vmerp.business.chm.comm_mgm.event_reg;

import java.util.Calendar;
import java.util.Date;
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
public class EventRegServiceImpl implements EventRegService {

	@Autowired EventRegMapper mapper;

	@Override
	public List<ErpMap> queryDepts(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectDeptCombo(paramMap);
	}

	/** baseYm(yyyyMM) → 해당 월 1일 ~ 말일 */
	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		String ym = digits(paramMap.get("baseYm"));
		if (ym.length() < 6) throw BusinessException.create("조회 월을 입력하세요. (yyyyMM)");
		ym = ym.substring(0, 6);
		Calendar c = Calendar.getInstance();
		c.clear();
		c.set(Integer.parseInt(ym.substring(0, 4)), Integer.parseInt(ym.substring(4, 6)) - 1, 1);
		paramMap.put("frDt", c.getTime());
		c.add(Calendar.MONTH, 1);
		c.add(Calendar.DATE, -1);
		paramMap.put("toDt", c.getTime());
		return mapper.selectEventList(paramMap);
	}

	/** 오늘이 속한 주 (일요일 ~ 토요일) */
	@Override
	public List<ErpMap> queryWeek(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		Calendar c = Calendar.getInstance();
		c.setTime(new Date());
		c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
		c.add(Calendar.DATE, -(c.get(Calendar.DAY_OF_WEEK) - 1));
		paramMap.put("frDt", c.getTime());
		c.add(Calendar.DATE, 6);
		paramMap.put("toDt", c.getTime());
		paramMap.remove("eventTp");
		paramMap.remove("chmDeptCd");
		paramMap.remove("mobileOnlyYn");
		return mapper.selectEventList(paramMap);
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

		for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (isEmpty(row.get("eventSeq"))) continue;
			if (mapper.deleteEvent(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요.");
			resultCount++;
		}
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			validate(row);
			mapper.insertEvent(row);
			resultCount++;
		}
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			validate(row);
			if (mapper.updateEvent(row) != 1) throw BusinessException.create("수정 대상을 확인하세요.");
			resultCount++;
		}
		// TODO: ALARM_YN='1' 일정은 D-1 배치가 CHM_MSG_SEND 에 알림톡 발송 건을 생성 (msg_send_reg 서비스 재사용)
		return resultCount;
	}

	private void validate(Map<String, Object> row) {
		if (isEmpty(row.get("eventDt"))) throw BusinessException.create("일자를 입력하세요.");
		if (isEmpty(row.get("eventTp"))) throw BusinessException.create("구분을 선택하세요.");
		if (isEmpty(row.get("titleTxt"))) throw BusinessException.create("제목을 입력하세요.");
		checkTime(row.get("frTime"));
		checkTime(row.get("toTime"));
		if (!isEmpty(row.get("frTime")) && !isEmpty(row.get("toTime"))
				&& String.valueOf(row.get("frTime")).compareTo(String.valueOf(row.get("toTime"))) > 0) {
			throw BusinessException.create("종료 시각이 시작 시각보다 빠릅니다.");
		}
		if (isEmpty(row.get("mobileYn"))) row.put("mobileYn", "1");
		if (isEmpty(row.get("bulletinYn"))) row.put("bulletinYn", "1");
		if (isEmpty(row.get("alarmYn"))) row.put("alarmYn", "0");
		if (isEmpty(row.get("chmDeptCd"))) row.put("chmDeptCd", null);
	}

	private void checkTime(Object t) {
		if (isEmpty(t)) return;
		if (!String.valueOf(t).matches("^([01][0-9]|2[0-3]):[0-5][0-9]$")) throw BusinessException.create("시각은 HH:MM 형식으로 입력하세요. [" + t + "]");
	}

	private static String digits(Object o) {
		return o == null ? "" : String.valueOf(o).replaceAll("[^0-9]", "");
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
