package com.vmerp.business.chm.member_mgm.member_reg;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.business.basic.code_mgm.cust_reg.CustRegService;
import com.vmerp.business.fim.spns_mgm.sponsor_reg.SponsorRegMapper;
import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

/**
 * 교인 등록 서비스.
 * 저장 순서 : CMM_CUST(거래처 공통 저장) → CMM_CUST_SPONSOR(후원자, SponsorRegMapper 재사용)
 *           → CHM_MEMBER_EXT(교인 확장) → CHM_POSITION_HIST(직분 이력) → 현재 직분 동기화
 */
@Service
public class MemberRegServiceImpl implements MemberRegService {

	@Autowired MemberRegMapper mapper;
	@Autowired SponsorRegMapper sponsorRegMapper;   // 후원자 INSERT/UPDATE 재사용
	@Autowired CustRegService custRegService;       // 거래처 공통 저장·채번 재사용

	private static final String CUST_DIV_SPONSOR = "41"; // 거래처분류-후원자(교인)
	private static final String SPONSOR_TP_MEMBER = "17"; // 후원자구분-교인 (SYS_CODE SFI037, 02_CHM_SEED_CODE.sql)

	@Override
	public ErpMap query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectMember(paramMap);
	}

	@Override
	public List<ErpMap> queryFamily(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectFamilyList(paramMap);
	}

	@Override
	public List<ErpMap> queryPosition(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectPositionHistList(paramMap);
	}

	@Override
	@Transactional
	@SuppressWarnings("unchecked")
	public int save(Map<String, Object> saveData) {
		int resultCount = 0;
		String corpCd = SecurityUtils.getCorpCd();

		// 1) 교인 기본 (거래처 + 후원자 + 확장) : 폼 1건
		Map<String, Object> flexFormData = (Map<String, Object>) saveData.get("flexFormData");
		if (flexFormData != null) {
			String columnTypes = (String) flexFormData.get("columnTypes");
			List<Map<String, Object>> addData = (List<Map<String, Object>>) flexFormData.get("add");
			List<Map<String, Object>> editData = (List<Map<String, Object>>) flexFormData.get("edit");

			Object remove = flexFormData.get("remove");
			if (remove != null && (!(remove instanceof List) || !((List<?>) remove).isEmpty())) {
				throw BusinessException.create("교인은 삭제할 수 없습니다. 교인상태를 이명·별세·탈퇴로 변경하세요.");
			}
			if (editData != null) {
				for (Map<String, Object> row : editData) {
					if (row == null) throw BusinessException.create("수정 대상을 확인하세요.");
					row.put("corpCd", corpCd);
					row.put("custDiv", CUST_DIV_SPONSOR);
					if (mapper.selectMember(row) == null) {
						throw BusinessException.create("교인으로 등록된 거래처만 수정할 수 있습니다.");
					}
				}
			}
			if (addData != null) {
				for (Map<String, Object> addMap : addData) {
					addMap.put("corpCd", corpCd);
					addMap.put("custTp", "10");      // 거래처구분
					addMap.put("custDiv", CUST_DIV_SPONSOR);
					addMap.put("custKd", "10");      // 거래처유형
					addMap.put("creditSt", "10");    // 신용상태
					addMap.put("creditTp", "10");    // 여신관리구분
					addMap.put("trSt", "10");        // 거래상태
					addMap.put("taxTp", "10");       // 세무구분
					addMap.put("useYn", "1");
					addMap.put("regTp", "10");       // 등록구분
					addMap.put("useStTp", "1");      // 사용상태구분
					// 후원자 필수값 기본치 (sponsor-reg 규칙)
					if (isEmpty(addMap.get("sponsorTp")))       addMap.put("sponsorTp", SPONSOR_TP_MEMBER);
					if (isEmpty(addMap.get("unsignedYn")))      addMap.put("unsignedYn", "0");
					if (isEmpty(addMap.get("fundRaiserTp")))    addMap.put("fundRaiserTp", "10");
					if (isEmpty(addMap.get("donationPartyTp"))) addMap.put("donationPartyTp", "41"); // 종교단체
					if (isEmpty(addMap.get("sponsorYn")))       addMap.put("sponsorYn", "1");
					if (isEmpty(addMap.get("volunteerYn")))     addMap.put("volunteerYn", "0");
					if (isEmpty(addMap.get("dropOutYn")))       addMap.put("dropOutYn", "0");
				}
			}

			// 거래처 공통 저장 (코드 중복 체크 포함)
			custRegService.save(flexFormData);

			// 후원자 + 교인 확장
			for (int i = 0, len = addData == null ? 0 : addData.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(addData.get(i), columnTypes);
				sponsorRegMapper.insertCmmCustSponsor(row);
				mapper.insertMemberExt(row);
				resultCount++;
			}
			for (int i = 0, len = editData == null ? 0 : editData.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(editData.get(i), columnTypes);
				syncDropOut(row);
				sponsorRegMapper.updateCmmCustSponsor(row);
				if (mapper.selectMemberExtCheck(row) == null) {
					mapper.insertMemberExt(row);   // 기존 후원자를 교인으로 전환하는 경우
				} else {
					mapper.updateMemberExt(row);
				}
				resultCount++;
			}
		}

		// 2) 직분 이력 그리드
		Map<String, Object> flexPosData = (Map<String, Object>) saveData.get("flexPosData");
		if (flexPosData != null) {
			String columnTypes = (String) flexPosData.get("columnTypes");
			List<Map<String, Object>> removeList = (List<Map<String, Object>>) flexPosData.get("remove");
			List<Map<String, Object>> addList = (List<Map<String, Object>>) flexPosData.get("add");
			List<Map<String, Object>> editList = (List<Map<String, Object>>) flexPosData.get("edit");
			String custCd = null;

			for (int i = 0, len = removeList == null ? 0 : removeList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(removeList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				custCd = (String) row.get("custCd");
				if (mapper.deletePositionHist(row) != 1) throw BusinessException.create("직분 이력 삭제 대상을 확인하세요.");
				resultCount++;
			}
			for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				custCd = (String) row.get("custCd");
				mapper.insertPositionHist(row);
				resultCount++;
			}
			for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
				Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
				row.put("corpCd", corpCd);
				custCd = (String) row.get("custCd");
				if (mapper.updatePositionHist(row) != 1) throw BusinessException.create("직분 이력 수정 대상을 확인하세요.");
				resultCount++;
			}
			// 현재 직분(종료일 없는 최근 임명) → CHM_MEMBER_EXT.POSITION_CD
			if (custCd != null) {
				Map<String, Object> p = ErpUtil.convertSaveMap(new java.util.HashMap<String, Object>());
				p.put("corpCd", corpCd);
				p.put("custCd", custCd);
				mapper.updateCurrentPosition(p);
			}
		}
		return resultCount;
	}

	/** 교인상태(이명·별세·탈퇴) ↔ 후원자 탈퇴여부 동기화 : 알림 대상 제외(REQ-MBR-F-007) */
	private void syncDropOut(Map<String, Object> row) {
		String st = String.valueOf(row.get("memberSt"));
		if ("30".equals(st) || "40".equals(st) || "50".equals(st)) {
			row.put("dropOutYn", "1");
			if (isEmpty(row.get("dropOutTp"))) {
				row.put("dropOutTp", "30".equals(st) ? "10" : "40".equals(st) ? "20" : "30");
			}
			if (isEmpty(row.get("dropOutDt"))) row.put("dropOutDt", new java.util.Date());
		} else {
			row.put("dropOutYn", "0");
			row.put("dropOutDt", null);
			row.put("dropOutTp", null);
		}
	}

	@Override
	public String getNewCustCd(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return custRegService.getNewCustCd(paramMap);
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
