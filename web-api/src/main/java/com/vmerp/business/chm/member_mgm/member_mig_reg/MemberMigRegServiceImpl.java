package com.vmerp.business.chm.member_mgm.member_mig_reg;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vmerp.business.basic.code_mgm.cust_reg.CustRegService;
import com.vmerp.business.chm.member_mgm.member_reg.MemberRegMapper;
import com.vmerp.business.fim.spns_mgm.sponsor_reg.SponsorRegMapper;
import com.vmerp.common.exception.BusinessException;
import com.vmerp.common.util.ErpMap;
import com.vmerp.common.util.ErpUtil;
import com.vmerp.common.util.SecurityUtils;

/**
 * 교인 엑셀 이관.
 * 검증 규칙 : 교인번호 중복(기존 교인·회차 내), 성명·휴대폰 필수, 생년월일·휴대폰 형식 자동 보정(경고),
 *            교구명→PARISH_CD, 직분명→POSITION_CD(CHM002), 세대주관계명→FAMILY_REL_TP(CHM004), 성별(남/여→10/20)
 * 이관 : 신규 = CustRegService.save(add) + CMM_CUST_SPONSOR + CHM_MEMBER_EXT (MemberRegServiceImpl.save add 분기 기본값과 동일)
 *       중복 = DUP_ACTION_TP 10 덮어쓰기(CMM_CUST 기본항목 UPDATE + CHM_MEMBER_EXT MERGE), 20 건너뛰기
 */
@Service
public class MemberMigRegServiceImpl implements MemberMigRegService {

	@Autowired MemberMigRegMapper mapper;
	@Autowired CustRegService custRegService;       // 거래처 공통 저장·채번 재사용
	@Autowired SponsorRegMapper sponsorRegMapper;   // 후원자 INSERT 재사용
	@Autowired MemberRegMapper memberRegMapper;     // 교인 확장 INSERT 재사용

	private static final String CUST_DIV_SPONSOR = "41";
	private static final String SPONSOR_TP_MEMBER = "17";
	private static final String VALID_OK = "10", VALID_WARN = "20", VALID_ERR = "30", VALID_DONE = "40";

	@Override
	public List<ErpMap> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectMigList(paramMap);
	}

	@Override
	public ErpMap querySummary(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectMigSummary(paramMap);
	}

	@Override
	public int getNewMigSeq(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectNewMigSeq(paramMap);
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
			if (VALID_DONE.equals(row.get("validSt"))) throw BusinessException.create("이관 완료된 행은 삭제할 수 없습니다. [행 " + row.get("rowNo") + "]");
			if (mapper.deleteMig(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요. [행 " + row.get("rowNo") + "]");
			resultCount++;
		}
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (isEmpty(row.get("migSeq"))) throw BusinessException.create("이관 회차를 먼저 채번하세요.");
			if (isEmpty(row.get("rowNo"))) throw BusinessException.create("행 번호가 없는 행이 있습니다.");
			row.put("validSt", VALID_OK);
			row.put("errTxt", null);
			mapper.insertMig(row);
			resultCount++;
		}
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			if (VALID_DONE.equals(row.get("validSt"))) throw BusinessException.create("이관 완료된 행은 수정할 수 없습니다. [행 " + row.get("rowNo") + "]");
			row.put("validSt", VALID_OK);   // 수정하면 재검증 필요
			row.put("errTxt", null);
			if (mapper.updateMig(row) != 1) throw BusinessException.create("수정 대상을 확인하세요. [행 " + row.get("rowNo") + "]");
			resultCount++;
		}
		return resultCount;
	}

	// ------------------------------------------------------------------ 검증
	@Override
	@Transactional
	public ErpMap validate(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		if (isEmpty(paramMap.get("migSeq"))) throw BusinessException.create("이관 회차를 입력하세요.");
		String dupActionTp = isEmpty(paramMap.get("dupActionTp")) ? "10" : String.valueOf(paramMap.get("dupActionTp"));

		Map<String, Object> cond = new HashMap<String, Object>();
		cond.put("corpCd", corpCd);
		cond.put("migSeq", paramMap.get("migSeq"));
		List<ErpMap> rows = mapper.selectMigList(cond);

		int okCnt = 0, warnCnt = 0, errCnt = 0;
		for (ErpMap r : rows) {
			if (VALID_DONE.equals(r.get("validSt"))) continue;
			List<String> errs = new ArrayList<String>();
			List<String> warns = new ArrayList<String>();
			Map<String, Object> u = ErpUtil.convertSaveMap(new HashMap<String, Object>(r));
			u.put("corpCd", corpCd);

			// 성명·휴대폰 필수
			String custNm = trim(r.get("custNm"));
			if (custNm.isEmpty()) errs.add("성명 필수");
			String mobil = trim(r.get("mobilNoTxt"));
			if (mobil.isEmpty()) {
				errs.add("휴대폰 필수");
			} else {
				String fixed = formatMobile(mobil);
				if (fixed == null) errs.add("휴대폰 형식 오류(" + mobil + ")");
				else if (!fixed.equals(mobil)) { warns.add("휴대폰 형식 자동 보정"); u.put("mobilNoTxt", fixed); }
			}
			// 생년월일 / 등록일 형식
			String birth = trim(r.get("birthDtTxt"));
			if (!birth.isEmpty()) {
				String fixed = formatDate(birth);
				if (fixed == null) errs.add("생년월일 형식 오류(" + birth + ")");
				else if (!fixed.equals(birth)) { warns.add("생년월일 형식 자동 보정"); u.put("birthDtTxt", fixed); }
			}
			String entry = trim(r.get("entryDtTxt"));
			if (!entry.isEmpty()) {
				String fixed = formatDate(entry);
				if (fixed == null) errs.add("등록일 형식 오류(" + entry + ")");
				else if (!fixed.equals(entry)) { warns.add("등록일 형식 자동 보정"); u.put("entryDtTxt", fixed); }
			}
			// 성별
			String sex = trim(r.get("sexTp2"));
			if (!sex.isEmpty()) {
				String fixed = "남".equals(sex) || "M".equalsIgnoreCase(sex) || "10".equals(sex) ? "10"
						: "여".equals(sex) || "F".equalsIgnoreCase(sex) || "20".equals(sex) ? "20" : null;
				if (fixed == null) errs.add("성별 값 오류(" + sex + ")");
				else if (!fixed.equals(sex)) { warns.add("성별 코드 보정"); u.put("sexTp2", fixed); }
			}
			// 교인번호 : 공백이면 이관 시 자동채번, 기존 교인이면 중복 처리 방식 적용
			String custCd = trim(r.get("custCd")).replaceAll("\\s", "").toUpperCase();
			u.put("custCd", custCd.isEmpty() ? null : custCd);
			u.put("dupActionTp", null);
			if (custCd.isEmpty()) {
				warns.add("교인번호 없음 → 이관 시 자동채번");
			} else {
				if (!custCd.matches("^[A-Z0-9_-]+$")) errs.add("교인번호는 영문·숫자만 가능");
				Map<String, Object> dp = new HashMap<String, Object>(u);
				if (mapper.selectDupInMig(dp) > 0) errs.add("회차 내 교인번호 중복");
				if (mapper.selectCustCheck(dp) != null) {
					warns.add("교인번호 중복(기존 교인 존재) → " + ("20".equals(dupActionTp) ? "건너뛰기" : "덮어쓰기"));
					u.put("dupActionTp", dupActionTp);
				}
			}
			// 교구명 → 교구코드
			String parishNm = trim(r.get("parishNm"));
			u.put("parishCd", null);
			if (!parishNm.isEmpty()) {
				Map<String, Object> pp = new HashMap<String, Object>();
				pp.put("corpCd", corpCd);
				pp.put("parishNm", parishNm);
				String parishCd = mapper.selectParishCdByNm(pp);
				if (parishCd == null) errs.add("교구 코드 없음(" + parishNm + ") — 교구 먼저 등록");
				else u.put("parishCd", parishCd);
			}
			// 직분명 → 직분코드 (CHM002)
			String positionNm = trim(r.get("positionNm"));
			u.put("positionCd", null);
			if (!positionNm.isEmpty()) {
				String positionCd = findCode("CHM002", positionNm);
				if (positionCd == null) errs.add("직분 코드 없음(" + positionNm + ")");
				else u.put("positionCd", positionCd);
			}
			// 세대주 관계명 → CHM004 (없으면 경고, 기본 본인)
			String relNm = trim(r.get("familyRelNm"));
			u.put("familyRelTp", "10");
			if (!relNm.isEmpty()) {
				String relTp = findCode("CHM004", relNm);
				if (relTp == null) warns.add("관계 코드 없음(" + relNm + ") → 본인 처리");
				else u.put("familyRelTp", relTp);
			}

			String st = !errs.isEmpty() ? VALID_ERR : !warns.isEmpty() ? VALID_WARN : VALID_OK;
			List<String> msgs = new ArrayList<String>(errs);
			msgs.addAll(warns);
			u.put("validSt", st);
			u.put("errTxt", msgs.isEmpty() ? null : cut(join(msgs, "; "), 500));
			mapper.updateMigValid(u);
			if (VALID_ERR.equals(st)) errCnt++; else if (VALID_WARN.equals(st)) warnCnt++; else okCnt++;
		}
		ErpMap result = new ErpMap();
		result.put("okCnt", okCnt);
		result.put("warnCnt", warnCnt);
		result.put("errCnt", errCnt);
		return result;
	}

	// ------------------------------------------------------------------ 이관
	@Override
	@Transactional
	public ErpMap execute(Map<String, Object> paramMap) {
		String corpCd = SecurityUtils.getCorpCd();
		if (isEmpty(paramMap.get("migSeq"))) throw BusinessException.create("이관 회차를 입력하세요.");
		String dupActionTp = isEmpty(paramMap.get("dupActionTp")) ? "10" : String.valueOf(paramMap.get("dupActionTp"));

		Map<String, Object> cond = new HashMap<String, Object>();
		cond.put("corpCd", corpCd);
		cond.put("migSeq", paramMap.get("migSeq"));
		List<ErpMap> rows = mapper.selectMigList(cond);

		int insertCnt = 0, updateCnt = 0, skipCnt = 0;
		for (ErpMap r : rows) {
			String st = String.valueOf(r.get("validSt"));
			if (!VALID_OK.equals(st) && !VALID_WARN.equals(st)) continue;   // 오류·이관완료 제외
			if (isEmpty(r.get("parishCd")) && !isEmpty(r.get("parishNm"))) continue; // 미검증 행 보호
			if (trim(r.get("custNm")).isEmpty() || trim(r.get("mobilNoTxt")).isEmpty()) continue;

			Map<String, Object> m = ErpUtil.convertSaveMap(new HashMap<String, Object>());
			m.put("corpCd", corpCd);
			String custCd = trim(r.get("custCd"));
			if (custCd.isEmpty()) {
				Map<String, Object> np = new HashMap<String, Object>();
				np.put("corpCd", corpCd);
				custCd = custRegService.getNewCustCd(np);
				if (isEmpty(custCd)) throw BusinessException.create("교인번호 자동채번에 실패했습니다. [행 " + r.get("rowNo") + "]");
			}
			m.put("custCd", custCd);
			m.put("custNm", r.get("custNm"));
			m.put("firmNm", r.get("custNm"));
			m.put("sexTp2", isEmpty(r.get("sexTp2")) ? null : r.get("sexTp2"));
			m.put("hoMobilNo", formatMobile(trim(r.get("mobilNoTxt"))));
			m.put("hoEmailId", isEmpty(r.get("emailId")) ? null : r.get("emailId"));
			m.put("hoAddrH", isEmpty(r.get("addrTxt")) ? null : r.get("addrTxt"));
			m.put("birthDt", toDate(trim(r.get("birthDtTxt"))));
			m.put("entryDt", toDate(trim(r.get("entryDtTxt"))));
			m.put("regDt", m.get("entryDt") != null ? m.get("entryDt") : new Date());
			m.put("parishCd", isEmpty(r.get("parishCd")) ? null : r.get("parishCd"));
			m.put("positionCd", isEmpty(r.get("positionCd")) ? null : r.get("positionCd"));
			m.put("familyId", isEmpty(r.get("familyId")) ? custCd : trim(r.get("familyId")).toUpperCase());
			m.put("familyRelTp", isEmpty(r.get("familyRelTp")) ? "10" : r.get("familyRelTp"));
			m.put("headYn", custCd.equals(m.get("familyId")) ? "1" : "0");
			m.put("memberSt", "20");         // 이관 교인은 정식교인
			m.put("newcomerStep", null);
			m.put("recvAgreeYn", "1");
			m.put("adAgreeYn", "0");

			Map<String, Object> chk = new HashMap<String, Object>(m);
			boolean exists = mapper.selectCustCheck(chk) != null;
			if (exists) {
				String action = isEmpty(r.get("dupActionTp")) ? dupActionTp : String.valueOf(r.get("dupActionTp"));
				if ("20".equals(action)) {
					skipCnt++;
					Map<String, Object> u = ErpUtil.convertSaveMap(new HashMap<String, Object>(r));
					u.put("corpCd", corpCd);
					u.put("validSt", VALID_WARN);
					u.put("errTxt", cut("교인번호 중복 → 건너뜀 (" + nvl(r.get("errTxt")) + ")", 500));
					mapper.updateMigValid(u);
					continue;
				}
				// 덮어쓰기
				mapper.updateCustBasic(m);
				if (mapper.selectSponsorCheck(m) == null) {
					putSponsorDefault(m);
					sponsorRegMapper.insertCmmCustSponsor(m);
				}
				mapper.mergeMemberExt(m);
				updateCnt++;
			} else {
				// 신규 : 거래처 공통 저장 (MemberRegServiceImpl.save add 분기 기본값)
				m.put("custTp", "10");
				m.put("custDiv", CUST_DIV_SPONSOR);
				m.put("custKd", "10");
				m.put("creditSt", "10");
				m.put("creditTp", "10");
				m.put("trSt", "10");
				m.put("taxTp", "10");
				m.put("useYn", "1");
				m.put("regTp", "10");
				m.put("useStTp", "1");
				m.put("bizregNoTp", "1");    // 주민등록번호 구분 (번호는 미입력)
				putSponsorDefault(m);

				List<Map<String, Object>> addList = new ArrayList<Map<String, Object>>();
				addList.add(m);
				Map<String, Object> flexFormData = new HashMap<String, Object>();
				flexFormData.put("add", addList);
				flexFormData.put("columnTypes", "regDt,birthDt,entryDt");
				custRegService.save(flexFormData);

				sponsorRegMapper.insertCmmCustSponsor(m);
				memberRegMapper.insertMemberExt(m);
				insertCnt++;
			}
			Map<String, Object> d = ErpUtil.convertSaveMap(new HashMap<String, Object>(r));
			d.put("corpCd", corpCd);
			d.put("custCd", custCd);
			mapper.updateMigDone(d);
		}
		ErpMap result = new ErpMap();
		result.put("insertCnt", insertCnt);
		result.put("updateCnt", updateCnt);
		result.put("skipCnt", skipCnt);
		return result;
	}

	private void putSponsorDefault(Map<String, Object> m) {
		if (isEmpty(m.get("sponsorTp")))       m.put("sponsorTp", SPONSOR_TP_MEMBER);
		if (isEmpty(m.get("unsignedYn")))      m.put("unsignedYn", "0");
		if (isEmpty(m.get("fundRaiserTp")))    m.put("fundRaiserTp", "10");
		if (isEmpty(m.get("donationPartyTp"))) m.put("donationPartyTp", "41");
		if (isEmpty(m.get("sponsorYn")))       m.put("sponsorYn", "1");
		if (isEmpty(m.get("volunteerYn")))     m.put("volunteerYn", "0");
		if (isEmpty(m.get("dropOutYn")))       m.put("dropOutYn", "0");
	}

	private String findCode(String classCd, String comcdNm) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("classCd", classCd);
		p.put("comcdNm", comcdNm);
		return mapper.selectCodeByNm(p);
	}

	// ------------------------------------------------------------------ 형식 보정
	/** 숫자만 추출해 010-0000-0000 형태로. 10~11자리가 아니면 null */
	static String formatMobile(String s) {
		String d = s.replaceAll("[^0-9]", "");
		if (d.length() == 11) return d.substring(0, 3) + "-" + d.substring(3, 7) + "-" + d.substring(7);
		if (d.length() == 10) return d.substring(0, 3) + "-" + d.substring(3, 6) + "-" + d.substring(6);
		return null;
	}

	/** yyyy-MM-dd 로 정규화. yyyyMMdd / yyyy.MM.dd / yyyy/MM/dd 허용, 유효하지 않으면 null */
	static String formatDate(String s) {
		String d = s.replaceAll("[^0-9]", "");
		if (d.length() != 8) return null;
		String ymd = d.substring(0, 4) + "-" + d.substring(4, 6) + "-" + d.substring(6);
		return toDate(ymd) == null ? null : ymd;
	}

	static Date toDate(String ymd) {
		if (ymd == null || ymd.isEmpty()) return null;
		String d = ymd.replaceAll("[^0-9]", "");
		if (d.length() != 8) return null;
		SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd");
		f.setLenient(false);
		try {
			return f.parse(d);
		} catch (ParseException e) {
			return null;
		}
	}

	private static String join(List<String> list, String sep) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(sep);
			sb.append(list.get(i));
		}
		return sb.toString();
	}

	private static String cut(String s, int len) {
		return s == null || s.length() <= len ? s : s.substring(0, len);
	}

	private static String nvl(Object o) {
		return o == null ? "" : String.valueOf(o);
	}

	private static String trim(Object o) {
		return o == null ? "" : String.valueOf(o).trim();
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
