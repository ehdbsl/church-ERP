/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 종교인 소득 급여 유형 (교회 ERP)  HRM-02  REQ-HRM-F-002/005
 * 그리드 : 사원별 급여유형·월 급여·비과세·소득세·지방세 (PAY_AMT/NONTAX_AMT 편집 → 재계산 저장)
 * 우측 폼 : 선택 사원 급여유형 설정 (CHM_PAY_TYPE, 적용 시작일)
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('PayTypeRegController', PayTypeRegController);

	PayTypeRegController.$inject = ['HttpService'];

	function PayTypeRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData   = null;
		vm.flex       = null;
		vm.summary    = {};
		vm.payType    = {};
		vm.payYmLabel = '';
		vm.taxMethodComboData = [
			{ code: '10', name: '필요경비 공제(소득세법 §21)' },
			{ code: '20', name: '근로소득 간이세액' }
		];
		vm.expenseRateComboData = [
			{ code: '10', name: '구간별 (2천만 이하 80%)' }
		];
		vm.formComboData = [
			{ code: '10', name: '기타소득 원천징수영수증(종교인)' },
			{ code: '20', name: '근로소득 원천징수영수증' }
		];
		vm.yearEndComboData = [
			{ code: '10', name: '종교인 소득 연말정산' },
			{ code: '20', name: '근로소득 연말정산' }
		];
		//-------------------------------------------------------
		vm.initCond    = initCond;
		vm.query       = query;        // [조회]
		vm.save        = recalc;       // [저장] = 재계산 저장
		vm.recalc      = recalc;
		vm.savePayType = savePayType;
		vm.changePayTp = changePayTp;
		vm.previewForm = previewForm;

		vm.flexInitialized = function (sender) {
			sender.selectionChanged.addHandler(function (s) {
				var item = s.collectionView ? s.collectionView.currentItem : null;
				bindPayType(item);
			});
			// 금액 편집 시 화면에서 즉시 예상 세액 표시 (저장 시 서버가 확정 계산)
			sender.cellEditEnded.addHandler(function (s, e) {
				var binding = s.columns[e.col].binding;
				var item = s.rows[e.row].dataItem;
				if (!item || (binding !== 'payAmt' && binding !== 'nontaxAmt')) return;
				var t = calcTax(item.payTp, item.payAmt, item.nontaxAmt);
				item.incomeTaxAmt = t[0];
				item.localTaxAmt = t[1];
			});
		};

		function initCond() {
			vm.condData = { payYm: vmerp.getDay(), payTp: '', empNm: '', activeOnlyYn: '1' };
			vm.summary = {};
			vm.payType = {};
		}

		function payYm() {
			return String(vm.condData.payYm || '').replace(/[^0-9]/g, '').substring(0, 6);
		}

		//[조회]
		function query() {
			var ym = payYm();
			if (ym.length < 6) { alert('귀속연월을 선택하세요.'); return; }
			if (vm.flex.hasChangeData() && !confirm('저장하지 않은 금액이 있습니다. 다시 조회하시겠습니까?')) return;
			var cond = angular.copy(vm.condData);
			cond.payYm = ym;
			vm.payYmLabel = ym.substring(0, 4) + '년 ' + parseInt(ym.substring(4, 6), 10) + '월';
			vm.flex.query('/chm/payTypeReg/query', cond).then(function (response) {
				vm.flex.setData(response.data || []);
				vm.payType = {};
			});
			HttpService('/chm/payTypeReg/querySummary', cond).then(function (response) {
				vm.summary = response.data || {};
			});
		}

		//간이세액 재계산 저장 : 변경 행이 없으면 전체 행 재계산
		function recalc() {
			var flexFormData = vm.flex.getSaveData();
			if (!flexFormData) {
				var items = vm.flex.collectionView ? vm.flex.collectionView.sourceCollection : [];
				if (!items.length) { alert('조회된 대상자가 없습니다.'); return; }
				if (!confirm('변경된 금액이 없습니다. 조회된 ' + items.length + '명 전체를 현재 급여유형으로 재계산하시겠습니까?')) return;
				flexFormData = { columnTypes: '', add: [], edit: angular.copy(items), remove: [] };
			} else {
				if (!vm.flex.vmValidate(flexFormData)) return;
				if (!confirm('간이세액을 재계산하여 저장하시겠습니까?')) return;
			}
			HttpService('/chm/payTypeReg/recalc', { payYm: payYm(), flexFormData: flexFormData }).then(function (response) {
				alert((response.data || 0) + '명 재계산 완료.');
				query();
			});
		}

		//우측 폼 바인딩
		function bindPayType(item) {
			if (!item) { vm.payType = {}; return; }
			vm.payType = {
				empNo: item.empNo,
				empNm: item.empNm,
				payTp: item.payTp,
				taxMethodTp: item.taxMethodTp,
				expenseRateTp: item.expenseRateTp || '10',
				simpleTaxYn: item.simpleTaxYn || '1',
				formTp: item.formTp || (item.payTp == '10' ? '10' : '20'),
				yearEndTp: item.yearEndTp || (item.payTp == '10' ? '10' : '20'),
				applyFrDt: item.applyFrDt || firstDayOfPayYm(),
				remarkTxt: ''
			};
		}

		function changePayTp() {
			var religious = vm.payType.payTp == '10';
			vm.payType.taxMethodTp = religious ? '10' : '20';
			vm.payType.formTp = religious ? '10' : '20';
			vm.payType.yearEndTp = religious ? '10' : '20';
		}

		//급여 유형 저장
		function savePayType() {
			if (vmerp.isEmpty(vm.payType.empNo)) { alert('그리드에서 사원을 선택하세요.'); return; }
			if (vmerp.isEmpty(vm.payType.payTp)) { alert('급여 유형을 선택하세요.'); return; }
			if (vmerp.isEmpty(vm.payType.applyFrDt)) { alert('적용 시작일을 입력하세요.'); return; }
			if (!confirm(vm.payType.empNm + ' 의 급여 유형을 저장하시겠습니까?')) return;
			HttpService('/chm/payTypeReg/savePayType', angular.copy(vm.payType)).then(function () {
				alert('저장 완료 되었습니다.');
				query();
			});
		}

		//원천징수 서식 미리보기
		function previewForm() {
			// TODO: withholding-tax 기타소득(종교인)/근로소득 원천징수영수증 리포트 연동
			alert('원천징수 서식 미리보기는 원천세 리포트 연동 후 제공됩니다.');
		}

		//화면 예상 세액 (서버 PayTypeRegServiceImpl.calcTax 와 동일 공식, 10원 미만 절사)
		function calcTax(payTp, payAmt, nontaxAmt) {
			var taxable = Math.max(0, (parseFloat(payAmt) || 0) - (parseFloat(nontaxAmt) || 0));
			if (payTp != '10') return [0, 0];
			var annual = taxable * 12, expense;
			if (annual <= 20000000) expense = annual * 0.8;
			else if (annual <= 40000000) expense = 16000000 + (annual - 20000000) * 0.5;
			else if (annual <= 60000000) expense = 26000000 + (annual - 40000000) * 0.3;
			else expense = 32000000 + (annual - 60000000) * 0.2;
			var income = Math.max(0, annual - expense);
			var incomeTax = Math.floor(Math.round(income * 0.2 / 12) / 10) * 10;
			var localTax = Math.floor(Math.round(incomeTax * 0.1) / 10) * 10;
			return [incomeTax, localTax];
		}

		function firstDayOfPayYm() {
			var ym = payYm();
			if (ym.length < 6) return vmerp.getDate();
			return new Date(parseInt(ym.substring(0, 4), 10), parseInt(ym.substring(4, 6), 10) - 1, 1);
		}
	}
})();
