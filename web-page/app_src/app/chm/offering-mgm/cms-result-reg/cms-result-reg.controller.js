/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : CMS 출금 결과 → 헌금 자동 생성 (교회 ERP)  CMS-03 / REQ-CMS-F-003, REQ-CMS-F-004
 * 출금일·파일·상태 탭 조회 + KPI → 자동 매칭 → 헌금 생성. 미매칭은 그리드에서 교인·종류 지정 후 저장(수동매칭 '30')
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('CmsResultRegController', CmsResultRegController);

	CmsResultRegController.$inject = ['HttpService'];

	function CmsResultRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.files    = [];
		vm.kpi      = {};
		vm.popupOptionCustCd = { chkCustTp: ['41'] };   // 교인만
		//-------------------------------------------------------
		vm.initCond       = initCond;
		vm.query          = query;          // [조회]
		vm.setTab         = setTab;         // 상태 탭
		vm.addRow         = addRow;         // [추가] 수동 결과 행
		vm.deleteRow      = deleteRow;      // [삭제]
		vm.save           = save;           // [저장] 수동 처리
		vm.autoMatch      = autoMatch;      // 자동 매칭 실행
		vm.createOffering = createOffering; // 헌금 생성
		vm.uploadFile     = uploadFile;     // 결과 파일 업로드 (TODO)

		vm.flexInitialized = function (sender) {
			// 헌금 생성('50') 행은 수정 불가
			sender.beginningEdit.addHandler(function (s, e) {
				var item = s.rows[e.row].dataItem;
				if (item && item.matchSt === '50') e.cancel = true;
			});
		};

		function initCond() {
			vm.condData = { withdrawDt: vmerp.getDate(), fileNm: '', matchSt: '' };
		}

		function cond() {
			var c = angular.copy(vm.condData);
			c.withdrawDt = fmtDate(c.withdrawDt);
			return c;
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.withdrawDt)) { alert('출금일을 입력하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 수동 처리가 있습니다. 다시 조회하시겠습니까?')) return;
			var c = cond();
			vm.flex.query('/chm/cmsResultReg/query', c).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) {
					rows[i].supportSeqTxt = rows[i].supportSeq ? (fmtDate(new Date(rows[i].supportDt)) + '-' + rows[i].supportSeq) : '';
				}
				vm.flex.setData(rows);
			});
			HttpService('/chm/cmsResultReg/queryKpi', c).then(function (response) {
				vm.kpi = response.data || {};
			});
			HttpService('/chm/cmsResultReg/queryFiles', { withdrawDt: c.withdrawDt }).then(function (response) {
				vm.files = response.data || [];
			});
		}

		function setTab(st) {
			vm.condData.matchSt = st;
			query();
		}

		//[추가] : 결과 파일 파싱 전 수동 입력
		function addRow() {
			vm.flex.addRow({
				corpCd: vmerp.corpCd(),
				withdrawDt: vm.condData.withdrawDt,
				fileNm: vm.condData.fileNm || 'MANUAL',
				resultCd: '0000',
				withdrawAmt: 0,
				matchSt: '10'
			});
		}

		//[삭제]
		function deleteRow() {
			var ci = vm.flex.collectionView ? vm.flex.collectionView.currentItem : null;
			if (ci && ci.matchSt === '50') { alert('헌금이 생성된 행은 삭제할 수 없습니다. 헌금 빠른 입력에서 헌금을 먼저 삭제하세요.'); return; }
			vm.flex.deleteRow();
		}

		//[저장] 수동 처리 : 교인·종류 지정 → 서버에서 '30' 수동매칭
		function save() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) { alert('저장할 자료가 없습니다.'); return; }
			if (!vm.flex.vmValidate(flexFormData)) return;
			HttpService('/chm/cmsResultReg/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다. 매칭된 건은 [헌금 생성]으로 헌금을 만드세요.');
				query();
			});
		}

		//자동 매칭 실행
		function autoMatch() {
			if (vmerp.isEmpty(vm.condData.withdrawDt)) { alert('출금일을 입력하세요.'); return; }
			if (vm.flex.hasChangeData()) { alert('저장하지 않은 수동 처리가 있습니다. 먼저 저장하세요.'); return; }
			if (!confirm(fmtDate(vm.condData.withdrawDt) + ' 출금 결과를 약정 계좌로 자동 매칭합니다. 실행하시겠습니까?')) return;
			HttpService('/chm/cmsResultReg/autoMatch', cond()).then(function (response) {
				var r = response.data || {};
				alert('자동 매칭 완료 : 매칭 ' + (r.matchedCnt || 0) + '건, 미매칭 ' + (r.unmatchedCnt || 0) + '건, 출금 실패 ' + (r.failedCnt || 0) + '건');
				query();
			});
		}

		//헌금 생성
		function createOffering() {
			if (vmerp.isEmpty(vm.condData.withdrawDt)) { alert('출금일을 입력하세요.'); return; }
			if (vm.flex.hasChangeData()) { alert('저장하지 않은 수동 처리가 있습니다. 먼저 저장하세요.'); return; }
			if (!confirm('매칭 완료(자동·수동) 건을 헌금(FIM_SUPPORT_RECEIVE + CHM_OFFERING)으로 생성합니다. 실행하시겠습니까?')) return;
			HttpService('/chm/cmsResultReg/createOffering', cond()).then(function (response) {
				var r = response.data || {};
				alert('헌금 생성 완료 : ' + (r.createdCnt || 0) + '건, ' + (r.createdAmt || 0) + '원');
				query();
			});
		}

		//결과 파일 업로드
		function uploadFile() {
			// TODO: 은행 CMS 결과 파일(고정길이/CSV) 업로드 → 서버 파싱 → CHM_CMS_RESULT INSERT (ACCT_NO_ENC = AES 암호화). 현재는 [추가]로 수동 입력.
			alert('결과 파일 업로드·파싱은 추후 은행 포맷 확정 후 연동됩니다. [추가]로 행을 수동 입력하세요.');
		}

		function fmtDate(d) {
			if (!d) return null;
			if (!(d instanceof Date)) d = new Date(d);
			if (isNaN(d.getTime())) return null;
			var m = d.getMonth() + 1, day = d.getDate();
			return d.getFullYear() + '-' + (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day);
		}
	}
})();
