/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 수입·지출 결산서 (공동의회 보고) (교회 ERP)  FIM-07  REQ-FIM-F-007
 * CHM_SETTLE_ITEM(서식별 과목) × CHM_SETTLE_AMT(예산·결산) → 수입부/지출부 그리드 + 합계 + 차기 이월금
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('SettleReportController', SettleReportController);

	SettleReportController.$inject = ['HttpService'];

	function SettleReportController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData  = null;
		vm.flexIn    = null;   // 수입부
		vm.flexEx    = null;   // 지출부
		vm.total     = {};
		vm.title     = '';
		vm.unitLabel = '원';
		vm.unitComboData = [
			{ code: '1', name: '원' },
			{ code: '1000', name: '천원' },
			{ code: '1000000', name: '백만원' }
		];
		//-------------------------------------------------------
		vm.initCond   = initCond;
		vm.query      = query;        // [조회]
		vm.save       = save;         // [저장]
		vm.aggregate  = aggregate;    // 결산액 집계
		vm.calcCarry  = calcCarry;
		vm.changeYear = changeYear;
		vm.print      = print;
		vm.exportPdf  = exportPdf;
		vm.exportExcel = exportExcel;
		vm.auditForm  = auditForm;
		vm.fmtChange  = fmtChange;

		vm.flexInInitialized = function (sender) { sender.cellEditEnded.addHandler(recalcRow); };
		vm.flexExInitialized = function (sender) { sender.cellEditEnded.addHandler(recalcRow); };

		function initCond() {
			var y = String(new Date().getFullYear());
			vm.condData = { fiscalYear: y, frDt: new Date(parseInt(y, 10), 0, 1), toDt: new Date(parseInt(y, 10), 11, 31), formTp: '10', unitDiv: '1', carryInAmt: 0 };
			vm.total = {};
		}

		function fiscalYear() {
			return String(vm.condData.fiscalYear || '').replace(/[^0-9]/g, '').substring(0, 4);
		}

		//회계연도 변경 → 기간 자동
		function changeYear() {
			var y = parseInt(fiscalYear(), 10);
			if (!y) return;
			vm.condData.frDt = new Date(y, 0, 1);
			vm.condData.toDt = new Date(y, 11, 31);
		}

		//[조회]
		function query() {
			var y = fiscalYear();
			if (y.length < 4) { alert('회계연도를 입력하세요.'); return; }
			if (vmerp.isEmpty(vm.condData.formTp)) { alert('서식을 선택하세요.'); return; }
			if ((vm.flexIn.hasChangeData() || vm.flexEx.hasChangeData()) && !confirm('저장하지 않은 금액이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			cond.fiscalYear = y;
			cond.carryInAmt = num(vm.condData.carryInAmt);
			return HttpService('/chm/settleReport/query', cond).then(function (response) {
				var data = response.data || {};
				vm.flexIn.setData(data.income || []);
				vm.flexEx.setData(data.expense || []);
				vm.total = data.total || {};
				vm.unitLabel = unitName();
				vm.title = y + '년 수입·지출 결산서';
				if (!data.itemCnt) alert('선택한 서식의 보고 과목(CHM_SETTLE_ITEM)이 없습니다. 과목을 먼저 등록하세요.');
				return data;
			});
		}

		//결산액 집계 (수입부 = 헌금 원장, 지출부 TODO)
		function aggregate() {
			var y = fiscalYear();
			if (y.length < 4 || vmerp.isEmpty(vm.condData.formTp)) { alert('회계연도·서식을 확인하세요.'); return; }
			if (vmerp.isEmpty(vm.condData.frDt) || vmerp.isEmpty(vm.condData.toDt)) { alert('집계 기간을 입력하세요.'); return; }
			if (!confirm(y + '년 수입부 결산액을 헌금 원장에서 집계하시겠습니까? (기존 수입 결산액은 덮어씁니다)')) return;
			var cond = angular.copy(vm.condData);
			cond.fiscalYear = y;
			HttpService('/chm/settleReport/aggregate', cond).then(function (response) {
				alert((response.data || {}).message || '집계 완료');
				query();
			});
		}

		//[저장] : 편집한 예산·결산
		function save() {
			var flexInData = vm.flexIn.getSaveData();
			var flexExData = vm.flexEx.getSaveData();
			if (!flexInData && !flexExData) { alert('변경된 금액이 없습니다.'); return; }
			if (!confirm('예산·결산 금액을 저장하시겠습니까?')) return;
			HttpService('/chm/settleReport/save', {
				fiscalYear: fiscalYear(), formTp: vm.condData.formTp, unitDiv: vm.condData.unitDiv,
				flexInData: flexInData, flexExData: flexExData
			}).then(function (response) {
				alert((response.data || 0) + '개 과목 저장 완료.');
				query();
			});
		}

		//셀 편집 → 집행률·증감·합계 즉시 재계산
		function recalcRow(s, e) {
			var item = s.rows[e.row].dataItem;
			if (!item) return;
			var b = num(item.budgetAmt), st = num(item.settleAmt), p = num(item.prevSettleAmt);
			item.execRate = b ? Math.round(st / b * 1000) / 10 : null;
			item.changeRate = p ? Math.round((st / p - 1) * 1000) / 10 : null;
			sumAll();
		}

		function sumAll() {
			var t = vm.total || {};
			var inRows = vm.flexIn.collectionView ? vm.flexIn.collectionView.sourceCollection : [];
			var exRows = vm.flexEx.collectionView ? vm.flexEx.collectionView.sourceCollection : [];
			t.inBudgetAmt = 0; t.inSettleAmt = 0; t.inPrevSettleAmt = 0;
			t.exBudgetAmt = 0; t.exSettleAmt = 0; t.exPrevSettleAmt = 0;
			for (var i = 0; i < inRows.length; i++) { t.inBudgetAmt += num(inRows[i].budgetAmt); t.inSettleAmt += num(inRows[i].settleAmt); t.inPrevSettleAmt += num(inRows[i].prevSettleAmt); }
			for (var j = 0; j < exRows.length; j++) { t.exBudgetAmt += num(exRows[j].budgetAmt); t.exSettleAmt += num(exRows[j].settleAmt); t.exPrevSettleAmt += num(exRows[j].prevSettleAmt); }
			t.inExecRate = t.inBudgetAmt ? Math.round(t.inSettleAmt / t.inBudgetAmt * 1000) / 10 : null;
			t.exExecRate = t.exBudgetAmt ? Math.round(t.exSettleAmt / t.exBudgetAmt * 1000) / 10 : null;
			t.inChangeRate = t.inPrevSettleAmt ? Math.round((t.inSettleAmt / t.inPrevSettleAmt - 1) * 1000) / 10 : null;
			t.exChangeRate = t.exPrevSettleAmt ? Math.round((t.exSettleAmt / t.exPrevSettleAmt - 1) * 1000) / 10 : null;
			vm.total = t;
			calcCarry();
		}

		//차기 이월금 = 전기이월 + 수입 − 지출
		function calcCarry() {
			var t = vm.total || {};
			t.carryInAmt = num(vm.condData.carryInAmt);
			t.carryOutAmt = t.carryInAmt + num(t.inSettleAmt) - num(t.exSettleAmt);
			vm.total = t;
		}

		function print() {
			window.print();
		}
		function exportPdf() {
			// TODO: 교단별 결산 보고 서식(CHM024) PDF 리포트 생성
			alert('PDF 출력은 결산 보고 서식 리포트 연동 후 제공됩니다. 인쇄 버튼을 이용하세요.');
		}
		function exportExcel() {
			// TODO: 공통 엑셀 다운로드 연동 (수입부·지출부 시트)
			alert('엑셀 다운로드는 공통 엑셀 연동 후 제공됩니다.');
		}
		function auditForm() {
			// TODO: 감사 보고서 양식(감사 위원·공동의회 일자 입력) 리포트
			alert('감사 보고서 양식은 리포트 연동 후 제공됩니다.');
		}

		function unitName() {
			for (var i = 0; i < vm.unitComboData.length; i++) {
				if (vm.unitComboData[i].code == vm.condData.unitDiv) return vm.unitComboData[i].name;
			}
			return '원';
		}
		function fmtChange(v) {
			if (v == null || v === '') return '-';
			return (v > 0 ? '+' : '') + v + '%';
		}
		function num(v) {
			if (v == null || v === '') return 0;
			var n = parseFloat(String(v).replace(/,/g, ''));
			return isNaN(n) ? 0 : n;
		}
	}
})();
