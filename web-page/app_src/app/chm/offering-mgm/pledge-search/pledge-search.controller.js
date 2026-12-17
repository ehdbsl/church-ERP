/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 작정(약정) 헌금 진척 조회 (교회 ERP)  DON-08 / REQ-DON-F-008
 * 상단 : CHM_PLEDGE 대비 납입 누계(FIM_SUPPORT_RECEIVE ∘ CHM_OFFERING) 진척 + KPI, 가족 합산
 * 하단 : 작정 등록 그리드 (add/edit/remove)
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('PledgeSearchController', PledgeSearchController);

	PledgeSearchController.$inject = ['HttpService', 'ContentsService'];

	function PledgeSearchController(HttpService, ContentsService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;   // 진척 조회 그리드
		vm.flexReg  = null;   // 작정 등록 그리드
		vm.years    = [];
		vm.kpi      = {};
		vm.encourageCustCdList = [];
		vm.popupOptionCustCd = { chkCustTp: ['41'] };   // 교인만
		//-------------------------------------------------------
		vm.initCond      = initCond;
		vm.query         = query;         // [조회] 진척
		vm.queryPledge   = queryPledge;   // 작정 등록 조회
		vm.addRow        = addRow;        // 작정 추가
		vm.deleteRow     = deleteRow;     // 작정 삭제
		vm.save          = save;          // 작정 저장
		vm.sendEncourage = sendEncourage; // 독려 알림톡

		function initCond() {
			var y = new Date().getFullYear();
			vm.years = [y + 1, y, y - 1, y - 2];
			vm.condData = { pledgeYear: y, offeringCd: '', parishCd: '', progressTp: '', familySumYn: '0' };
		}

		function cond() {
			var c = angular.copy(vm.condData);
			c.pledgeYear = String(c.pledgeYear);
			return c;
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.pledgeYear)) { alert('작정 연도를 선택하세요.'); return; }
			HttpService('/chm/pledgeSearch/query', cond()).then(function (response) {
				var data = response.data || {};
				vm.kpi = data.kpi || {};
				vm.encourageCustCdList = data.encourageCustCdList || [];
				vm.flex.setData(data.list || []);
			});
			queryPledge();
		}

		//작정 등록 조회
		function queryPledge() {
			if (vm.flexReg.hasChangeData() && !confirm('저장하지 않은 작정이 있습니다. 다시 조회하시겠습니까?')) return;
			vm.flexReg.query('/chm/pledgeSearch/queryPledge', cond()).then(function (response) {
				var rows = response.data || [];
				for (var i = 0; i < rows.length; i++) rows[i].familySumYn = rows[i].familySumYn === '1';
				vm.flexReg.setData(rows);
			});
		}

		//작정 추가
		function addRow() {
			vm.flexReg.addRow({
				corpCd: vmerp.corpCd(),
				pledgeYear: String(vm.condData.pledgeYear),
				offeringCd: vm.condData.offeringCd || '',
				pledgeDt: vmerp.getDate(),
				pledgeAmt: 0,
				payMethodTp: '20',   // 계좌 (SFI041) 가정
				familySumYn: false
			});
		}

		//작정 삭제
		function deleteRow() {
			vm.flexReg.deleteRow();
		}

		//작정 저장
		function save() {
			var flexFormData = vm.flexReg.getSaveData();
			if (!flexFormData) { alert('저장할 작정이 없습니다.'); return; }
			if (!vm.flexReg.vmValidate(flexFormData)) return;
			var rows = [].concat(flexFormData.add || [], flexFormData.edit || []);
			for (var i = 0; i < rows.length; i++) {
				var r = rows[i];
				r.familySumYn = (r.familySumYn === true || r.familySumYn === '1') ? '1' : '0';
				if (!(parseFloat(r.pledgeAmt) > 0)) { alert((i + 1) + '번째 행 : 작정 금액은 0보다 커야 합니다.'); return; }
			}
			HttpService('/chm/pledgeSearch/save', { flexFormData: flexFormData }).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		//독려 알림톡 : 50% 미만 교인 목록을 알림톡 발송 화면(COM-01)으로 전달
		function sendEncourage() {
			if (!vm.encourageCustCdList.length) { alert('독려 대상(진척 50% 미만)이 없습니다. 먼저 조회하세요.'); return; }
			if (!confirm('진척 50% 미만 ' + vm.encourageCustCdList.length + '명을 알림톡 발송 화면으로 전달합니다. 이동하시겠습니까?')) return;
			// TODO: COM-01 알림톡 발송 화면 경로 확정 (app/chm/comm-mgm/msg-send-reg) — 화면 측 setOpenWithCondData({custCdList, templateCd}) 로 수신
			ContentsService.openWithUrl('app/chm/comm-mgm/msg-send-reg/msg-send-reg.html', {
				custCdList: vm.encourageCustCdList,
				templateCd: 'PLEDGE_ENCOURAGE',
				title: vm.condData.pledgeYear + '년 작정헌금 독려'
			});
		}
	}
})();
