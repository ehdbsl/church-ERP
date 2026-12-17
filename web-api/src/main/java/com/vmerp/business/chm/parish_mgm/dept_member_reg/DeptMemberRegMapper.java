package com.vmerp.business.chm.parish_mgm.dept_member_reg;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import com.vmerp.common.util.ErpMap;

@Mapper
public interface DeptMemberRegMapper {

	/** 부서 트리 평면 목록 */
	List<ErpMap> selectDeptList(Map<String, Object> paramMap);

	Map<String, Object> selectDeptCheck(Map<String, Object> paramMap);

	int insertDept(Map<String, Object> saveData);
	int updateDept(Map<String, Object> saveData);
	int deleteDept(Map<String, Object> saveData);

	/** 하위 부서·소속 교인이 있으면 삭제 불가 */
	int selectChildCount(Map<String, Object> paramMap);
	int selectDeptMemberCount(Map<String, Object> paramMap);

	/** 소속 교인 (하위 포함, 기준연도·역할) */
	List<ErpMap> selectDeptMemberList(Map<String, Object> paramMap);

	Map<String, Object> selectDeptMemberCheck(Map<String, Object> paramMap);

	int insertDeptMember(Map<String, Object> saveData);
	int updateDeptMember(Map<String, Object> saveData);
	int deleteDeptMember(Map<String, Object> saveData);
}
