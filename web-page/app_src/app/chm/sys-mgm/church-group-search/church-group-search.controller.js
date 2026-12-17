/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 노회·교단 다중 교회 조회 (교회 ERP)  SYS-06  REQ-SYS-F-006
 * 그룹 콤보(/queryGroups, combo-data) + 기준연도 → 교회별 요약 그리드(CHM_GROUP_SUMMARY × CHM_CORP_PROFILE) + KPI
 * 권한은 서버(ADMIN_USER_ID 또는 소속 회사)에서 검증. 우리 교회 요약 집계(/summarize)는 배치 대용.
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('ChurchGroupSearchController', ChurchGroupSearchController);

	ChurchGroupSearchController.$inject = ['HttpService'];

	function ChurchGroupSearchController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.summary  = {};
		vm.groupComboData = null;
		//-------------------------------------------------------
		vm.initCond    = initCond;
		vm.query       = query;       // [조회]
		vm.summarize   = summarize;   // 우리 교회 요약 집계
		vm.exportPdf   = exportPdf;
		vm.exportExcel = exportExcel;

		function initCond() {
			vm.condData = { groupCd: '', baseYear: String(new Date().getFullYear()) };
			vm.summary = {};
			if (!vm.groupComboData) loadGroups();
		}

		function loadGroups() {
			HttpService('/chm/churchGroupSearch/queryGroups', {}).then(function (response) {
				vm.groupComboData = response.data || [];
				if (vm.groupComboData.length === 1) vm.condData.groupCd = vm.groupComboData[0].code;
			});
		}

		function baseYear() {
			return String(vm.condData.baseYear || '').replace(/[^0-9]/g, '').substring(0, 4);
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.groupCd)) { alert('교회 그룹(노회)을 선택하세요.'); return; }
			if (baseYear().length < 4) { alert('기준연도를 입력하세요.'); return; }
			var cond = { groupCd: vm.condData.groupCd, baseYear: baseYear() };
			vm.flex.query('/chm/churchGroupSearch/query', cond).then(function (response) {
				vm.flex.setData(response.data || []);
			});
			HttpService('/chm/churchGroupSearch/querySummary', cond).then(function (response) {
				vm.summary = response.data || {};
			});
		}

		//우리 교회 당년 요약 집계 → CHM_GROUP_SUMMARY
		function summarize() {
			var y = baseYear();
			if (y.length < 4) { alert('기준연도를 입력하세요.'); return; }
			if (!confirm(y + '년 현재 교회(' + vmerp.corpNm() + ')의 교인·출석·헌금·영수증·결산 요약을 집계하여 노회에 공유하시겠습니까?')) return;
			HttpService('/chm/churchGroupSearch/summarize', { baseYear: y }).then(function (response) {
				var r = response.data || {};
				alert(r.message || '집계 완료');
				if (vmerp.isEmpty(vm.condData.groupCd) && r.groupCd) vm.condData.groupCd = r.groupCd;
				if (!vmerp.isEmpty(vm.condData.groupCd)) query();
			});
		}

		function exportPdf() {
			// TODO: 노회 취합 리포트(교회별 요약 + 합계) PDF 생성
			alert('취합 리포트 PDF 는 리포트 연동 후 제공됩니다.');
		}
		function exportExcel() {
			// TODO: 공통 엑셀 다운로드 연동
			alert('엑셀 다운로드는 공통 엑셀 연동 후 제공됩니다.');
		}
	}
})();
