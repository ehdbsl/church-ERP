/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 심방·상담 일지 (교회 ERP)  ORG-04  REQ-ORG-F-004
 * 좌 목록 그리드(폼 바인딩) + 우 상세 폼. 비공개 일지 내용은 서버에서 마스킹(담당 교역자·목회실만 열람)
 * TODO: 인쇄
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('VisitRegController', VisitRegController);

	VisitRegController.$inject = ['HttpService'];

	function VisitRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;    // 일지 목록 (폼 바인딩)
		//-------------------------------------------------------
		vm.initCond  = initCond;
		vm.query     = query;      // [조회]
		vm.addRow    = addRow;     // [추가] 신규 일지
		vm.deleteRow = deleteRow;  // [삭제]
		vm.save      = save;       // [저장]
		vm.setOpenWithCondData = setOpenWithCondData;

		function initCond() {
			var d = new Date();
			vm.condData = {
				visitDtFr: new Date(d.getFullYear(), d.getMonth(), 1),   // 이번 달 1일
				visitDtTo: vmerp.getDate(),
				visitTp: '',
				pastorEmpNo: '',
				pastorEmpNm: '',
				custCd: '',
				custNm: '',
				followTp: ''
			};
		}

		//[조회]
		function query() {
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 일지가 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			vm.flex.query('/chm/visitReg/query', cond).then(function (response) {
				vm.flex.setData(response.data || []);
			});
		}

		//url로 메뉴이동 후 실행 (장기결석 화면 등에서 교인코드 전달)
		function setOpenWithCondData(param) {
			if (param) {
				angular.extend(vm.condData, param);
				query();
			}
		}

		//[추가] : 오늘, 심방, 담당=로그인 사번, 비공개
		function addRow() {
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				visitDt: vmerp.getDate(),
				visitTp: '10',               // 심방 (CHM013)
				pastorEmpNo: vmerp.empNo() || '',
				pastorEmpNm: vmerp.empNm() || '',
				custCd: vm.condData.custCd || '',
				custNm: vm.condData.custNm || '',
				followTp: '10',              // 없음 (CHM014)
				privateYn: '1',
				maskedYn: '0',
				readableYn: '1'
			});
		}

		//[삭제]
		function deleteRow() {
			var ci = vm.flex.collectionView.currentItem;
			if (!ci) return;
			if (ci.readableYn === '0') { alert('비공개 일지는 담당 교역자·목회실만 삭제할 수 있습니다.'); return; }
			vm.flex.deleteRow();
		}

		//[저장]
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('저장할 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				var r = rows[i];
				if (vmerp.isEmpty(r.pastorEmpNo)) { alert('담당 교역자를 선택하세요. [' + r.titleTxt + ']'); return; }
				if (r.readableYn === '0') { alert('비공개 일지는 담당 교역자·목회실만 수정할 수 있습니다. [' + r.titleTxt + ']'); return; }
			}
			var removeCnt = (flexFormData.remove || []).length;
			if (!confirm('신규/수정 ' + rows.length + '건, 삭제 ' + removeCnt + '건을 저장하시겠습니까?')) return;
			HttpService('/chm/visitReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}
	}
})();
