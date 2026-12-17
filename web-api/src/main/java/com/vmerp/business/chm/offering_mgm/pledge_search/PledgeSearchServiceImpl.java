package com.vmerp.business.chm.offering_mgm.pledge_search;

import java.util.ArrayList;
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
public class PledgeSearchServiceImpl implements PledgeSearchService {

	@Autowired PledgeSearchMapper mapper;

	/** 진척 목록 + KPI(작정 인원·총액·납입 누계·진척률·50% 미만 인원) + 독려 대상 교인코드 */
	@Override
	public Map<String, Object> query(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		if (isEmpty(paramMap.get("pledgeYear"))) throw BusinessException.create("작정 연도를 선택하세요.");
		String progressTp = paramMap.get("progressTp") == null ? "" : String.valueOf(paramMap.get("progressTp"));

		List<ErpMap> all = mapper.selectPledgeProgressList(paramMap);
		List<ErpMap> list = new ArrayList<ErpMap>();
		List<String> encourageList = new ArrayList<String>();
		double pledgeSum = 0, paidSum = 0;
		int underCnt = 0;
		for (ErpMap r : all) {
			double pledge = ErpUtil.convertDouble(r.get("pledgeAmt"));
			double paid = ErpUtil.convertDouble(r.get("paidAmt"));
			double rate = pledge <= 0 ? 0 : Math.floor(paid * 1000 / pledge) / 10;   // 소수 1자리
			if (rate > 100) rate = 100;
			r.put("progressRate", rate);
			r.put("balanceAmt", Math.max(pledge - paid, 0));
			String remark = rate >= 100 ? "완납" : (rate < 50 ? "독려 대상" : "");
			r.put("progressTxt", remark);
			pledgeSum += pledge;
			paidSum += paid;
			if (rate < 50) {
				underCnt++;
				if (!isEmpty(r.get("custCd"))) encourageList.add(String.valueOf(r.get("custCd")));
			}
			// 진척 필터 : 10 완납 / 20 진행(50~99%) / 30 50% 미만
			if ("10".equals(progressTp) && rate < 100) continue;
			if ("20".equals(progressTp) && (rate < 50 || rate >= 100)) continue;
			if ("30".equals(progressTp) && rate >= 50) continue;
			list.add(r);
		}
		Map<String, Object> kpi = new HashMap<String, Object>();
		kpi.put("pledgeCnt", all.size());
		kpi.put("pledgeAmt", pledgeSum);
		kpi.put("paidAmt", paidSum);
		kpi.put("paidRate", pledgeSum <= 0 ? 0 : Math.floor(paidSum * 1000 / pledgeSum) / 10);
		kpi.put("underCnt", underCnt);

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("list", list);
		result.put("kpi", kpi);
		result.put("encourageCustCdList", encourageList);
		return result;
	}

	@Override
	public List<ErpMap> queryPledge(Map<String, Object> paramMap) {
		paramMap.put("corpCd", SecurityUtils.getCorpCd());
		return mapper.selectPledgeList(paramMap);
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
			if (mapper.deletePledge(row) != 1) throw BusinessException.create("삭제 대상을 확인하세요.");
			resultCount++;
		}
		for (int i = 0, len = addList == null ? 0 : addList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(addList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			validate(row);
			if (mapper.selectPledgeCheck(row) != null) throw BusinessException.create("같은 연도·교인·헌금종류의 작정이 이미 있습니다. [" + row.get("custCd") + " / " + row.get("offeringCd") + "]");
			mapper.insertPledge(row);
			resultCount++;
		}
		for (int i = 0, len = editList == null ? 0 : editList.size(); i < len; i++) {
			Map<String, Object> row = ErpUtil.convertSaveMap(editList.get(i), columnTypes);
			row.put("corpCd", corpCd);
			validate(row);
			if (mapper.updatePledge(row) != 1) throw BusinessException.create("수정 대상을 확인하세요. (연도·교인·헌금종류는 변경할 수 없습니다)");
			resultCount++;
		}
		return resultCount;
	}

	private void validate(Map<String, Object> row) {
		if (isEmpty(row.get("pledgeYear"))) throw BusinessException.create("작정 연도를 입력하세요.");
		if (isEmpty(row.get("custCd"))) throw BusinessException.create("교인을 선택하세요.");
		if (isEmpty(row.get("offeringCd"))) throw BusinessException.create("헌금 종류를 선택하세요.");
		if (row.get("pledgeDt") == null) throw BusinessException.create("작정일을 입력하세요.");
		if (ErpUtil.convertDouble(row.get("pledgeAmt")) <= 0) throw BusinessException.create("작정 금액은 0보다 커야 합니다.");
		if (mapper.selectMemberCount(row) == 0) throw BusinessException.create("교인으로 등록되지 않은 코드입니다. [" + row.get("custCd") + "]");
		Object fs = row.get("familySumYn");
		row.put("familySumYn", fs != null && ("1".equals(String.valueOf(fs)) || "true".equalsIgnoreCase(String.valueOf(fs))) ? "1" : "0");
	}

	private static boolean isEmpty(Object o) {
		return o == null || String.valueOf(o).trim().isEmpty();
	}
}
