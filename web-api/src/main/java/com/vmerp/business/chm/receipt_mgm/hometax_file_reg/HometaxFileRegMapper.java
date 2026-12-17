package com.vmerp.business.chm.receipt_mgm.hometax_file_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface HometaxFileRegMapper {

	/** 세대주 기준 합산 제출 대상 (주민번호 마스킹·유무, 가족) */
	List<ErpMap> selectHometaxTargetList(Map<String, Object> paramMap);

	/** 주민번호 복호화 (파일 생성 시에만, custCdList) */
	List<ErpMap> selectBizregDecList(Map<String, Object> paramMap);

	ErpMap selectCorpProfile(Map<String, Object> paramMap);

	int insertHometaxFile(Map<String, Object> saveData);

	List<ErpMap> selectHometaxFileList(Map<String, Object> paramMap);

	int updateHometaxFileSubmit(Map<String, Object> saveData);
}
