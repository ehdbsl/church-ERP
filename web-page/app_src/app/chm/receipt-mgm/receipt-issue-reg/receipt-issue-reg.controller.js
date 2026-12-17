/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 기부금영수증 발급·일괄 발급 (교회 ERP)  RCT-03 / REQ-RCT-F-001, REQ-RCT-F-003
 * 원본 : fim/spns-mgm/support-receipt-issue 의 체크 선택·발급 흐름. 세대주 기준 가족 합산, CHM_RECEIPT 상태 관리
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('ReceiptIssueRegController', ReceiptIssueRegController);

	ReceiptIssueRegController.$inject = ['HttpService'];

	function ReceiptIssueRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData = null;
		vm.flex     = null;
		vm.years    = [];
		vm.kpi      = {};
		//-------------------------------------------------------
		vm.initCond = initCond;
		vm.query    = query;   // [조회] 대상 조회
		vm.issue    = issue;   // 선택 생성 / 일괄 생성
		vm.send     = send;    // 알림톡·메일 발송

		function initCond() {
			var y = new Date().getFullYear();
			vm.years = [y, y - 1, y - 2];
			vm.condData = { receiptYear: y, parishCd: '', issueSt: '' };
		}

		function cond() {
			var c = angular.copy(vm.condData);
			c.receiptYear = String(c.receiptYear);
			return c;
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.receiptYear)) { alert('귀속연도를 선택하세요.'); return; }
			vm.flex.query('/chm/receiptIssueReg/queryTarget', cond()).then(function (response) {
				vm.flex.setData(response.data || []);
			});
			HttpService('/chm/receiptIssueReg/queryKpi', { receiptYear: String(vm.condData.receiptYear) }).then(function (response) {
				vm.kpi = response.data || {};
			});
		}

		//체크된 행 (all=true 면 조회된 전체)
		function targetRows(all) {
			var items = vm.flex.collectionView ? vm.flex.collectionView.items : [];
			if (all) return items;
			var checked = vm.flex.getCheckedData('check');
			return checked && checked.checkData ? checked.checkData : [];
		}

		//선택 생성 / 일괄 생성
		function issue(all) {
			var rows = targetRows(all);
			if (!rows.length) { alert(all ? '조회된 발급 대상이 없습니다.' : '생성할 교인을 선택하세요.'); return; }
			var custCdList = [], skip = 0;
			for (var i = 0; i < rows.length; i++) {
				if (rows[i].issueSt === '30') { skip++; continue; }   // 발송 완료 건 제외
				custCdList.push(rows[i].custCd);
			}
			if (!custCdList.length) { alert('이미 발송 완료된 건만 선택되었습니다.'); return; }
			if (!confirm((all ? '일괄 생성 ' : '선택 생성 ') + custCdList.length + '건' + (skip ? ' (발송 완료 ' + skip + '건 제외)' : '') + '을 실행하시겠습니까?\n주민번호 미등록 교인은 보류 처리됩니다.')) return;
			HttpService('/chm/receiptIssueReg/issue', { receiptYear: String(vm.condData.receiptYear), custCdList: custCdList }).then(function () {
				alert('영수증 생성 완료 되었습니다.');
				query();
			});
		}

		//알림톡·메일 발송 : 생성 완료 건만
		function send() {
			var rows = targetRows(false);
			if (!rows.length) { alert('발송할 교인을 선택하세요.'); return; }
			var custCdList = [];
			for (var i = 0; i < rows.length; i++) {
				if (rows[i].issueSt === '20') custCdList.push(rows[i].custCd);
			}
			if (!custCdList.length) { alert('생성 완료 상태의 영수증만 발송할 수 있습니다. 먼저 [선택 생성]을 실행하세요.'); return; }
			if (!confirm(custCdList.length + '건을 수령 방식(알림톡/메일)에 따라 발송하시겠습니까?')) return;
			HttpService('/chm/receiptIssueReg/send', { receiptYear: String(vm.condData.receiptYear), custCdList: custCdList }).then(function () {
				alert('발송 처리 완료 되었습니다. (알림톡·메일 API 연동 전 : 상태만 기록)');
				query();
			});
		}
	}
})();
