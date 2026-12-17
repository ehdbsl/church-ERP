/**
 * Template Name: VMERP
 * Version: 1.0.0
 * Author: church ERP
 * Date : 2026.12.17
 * ProgramName : 홈택스 연말정산 간소화 제출 파일 (교회 ERP)  RCT-04 / REQ-RCT-F-004, REQ-RCT-F-005
 * 대상 추출(세대주 합산)·검증 → 서버가 고정길이 텍스트를 문자열로 반환 → Blob 다운로드. 제출 이력 CHM_HOMETAX_FILE
 */
(function () {
	'use strict';

	angular
		.module('vmerpApp')
		.controller('HometaxFileRegController', HometaxFileRegController);

	HometaxFileRegController.$inject = ['HttpService'];

	function HometaxFileRegController(HttpService) {

		var vm = vmerp.createVm(this, initCond);
		//-------------------------------------------------------
		vm.condData  = null;
		vm.flex      = null;   // 제출 대상
		vm.flexHist  = null;   // 제출 이력
		vm.years     = [];
		vm.kpi       = {};
		vm.generated = null;   // 마지막 생성 결과 {fileNm, content}
		//-------------------------------------------------------
		vm.initCond     = initCond;
		vm.query        = query;        // [조회] 대상 추출 + 검증
		vm.generate     = generate;     // 제출 파일 생성
		vm.download     = download;     // 다운로드 (Blob)
		vm.queryHistory = queryHistory; // 제출 이력
		vm.complete     = complete;     // 제출 완료 처리

		function initCond() {
			var y = new Date().getFullYear();
			vm.years = [y, y - 1, y - 2];
			vm.condData = { receiptYear: y - (new Date().getMonth() < 2 ? 1 : 0), parishCd: '' };
			vm.generated = null;
		}

		function cond() {
			var c = angular.copy(vm.condData);
			c.receiptYear = String(c.receiptYear);
			return c;
		}

		//[조회]
		function query() {
			if (vmerp.isEmpty(vm.condData.receiptYear)) { alert('귀속연도를 선택하세요.'); return; }
			vm.generated = null;
			vm.flex.query('/chm/hometaxFileReg/queryTarget', cond()).then(function (response) {
				var rows = response.data || [];
				var totalAmt = 0, noRrn = 0, err = 0;
				for (var i = 0; i < rows.length; i++) {
					totalAmt += parseFloat(rows[i].totalAmt) || 0;
					if (rows[i].bizregYn === '0') noRrn++;
					if (rows[i].validSt === '30') err++;
				}
				vm.kpi = { targetCnt: rows.length, totalAmt: totalAmt, noRrnCnt: noRrn, errCnt: err };
				vm.flex.setData(rows);
			});
			queryHistory();
		}

		//제출 파일 생성
		function generate() {
			if (vmerp.isEmpty(vm.condData.receiptYear)) { alert('귀속연도를 선택하세요.'); return; }
			var items = vm.flex.collectionView ? vm.flex.collectionView.items : [];
			if (!items.length) { alert('먼저 [조회]로 제출 대상을 추출하세요.'); return; }
			var msg = vm.condData.receiptYear + '년 귀속 제출 파일을 생성합니다.\n검증 오류 ' + (vm.kpi.errCnt || 0) + '건은 제외됩니다. 주민번호가 복호화되어 파일에 포함됩니다. 계속하시겠습니까?';
			if (!confirm(msg)) return;
			HttpService('/chm/hometaxFileReg/generate', { receiptYear: String(vm.condData.receiptYear) }).then(function (response) {
				vm.generated = response.data || null;
				if (!vm.generated) return;
				alert('제출 파일 생성 완료 : ' + vm.generated.fileNm + ' (' + vm.generated.rowCnt + '건, ' + vm.generated.totalAmt + '원, 제외 ' + vm.generated.errCnt + '건)');
				download();
				queryHistory();
			});
		}

		//다운로드 : 서버가 반환한 문자열을 Blob 으로 저장 (EUC-KR 변환은 TODO : 국세청 서식 인코딩 확정 후)
		function download() {
			if (!vm.generated || !vm.generated.content) { alert('먼저 [제출 파일 생성]을 실행하세요.'); return; }
			var blob = new Blob([vm.generated.content], { type: 'text/plain;charset=utf-8' });
			if (window.navigator && window.navigator.msSaveOrOpenBlob) {
				window.navigator.msSaveOrOpenBlob(blob, vm.generated.fileNm);
				return;
			}
			var url = window.URL.createObjectURL(blob);
			var a = document.createElement('a');
			a.href = url;
			a.download = vm.generated.fileNm;
			document.body.appendChild(a);
			a.click();
			document.body.removeChild(a);
			setTimeout(function () { window.URL.revokeObjectURL(url); }, 1000);
		}

		//제출 이력
		function queryHistory() {
			vm.flexHist.query('/chm/hometaxFileReg/queryHistory', { receiptYear: String(vm.condData.receiptYear) }).then(function (response) {
				vm.flexHist.setData(response.data || []);
			});
		}

		//제출 완료 처리 (홈택스 업로드 후 수동 표시)
		function complete() {
			var ci = vm.flexHist.collectionView ? vm.flexHist.collectionView.currentItem : null;
			if (!ci) { alert('제출 이력을 선택하세요.'); return; }
			if (ci.submitSt === '20') { alert('이미 제출 완료된 이력입니다.'); return; }
			if (!confirm(ci.receiptYear + '년 ' + ci.submitSeq + '차 (' + ci.fileNm + ')를 홈택스 제출 완료로 표시하시겠습니까?')) return;
			HttpService('/chm/hometaxFileReg/complete', { receiptYear: ci.receiptYear, submitSeq: ci.submitSeq }).then(function () {
				alert('제출 완료 처리 되었습니다.');
				queryHistory();
			});
		}
	}
})();
